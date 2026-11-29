package io.github.caendeith.awakr.ui.ring

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.WindowManager
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import io.github.caendeith.awakr.AwakrApplication
import io.github.caendeith.awakr.alarm.AlarmIntents
import io.github.caendeith.awakr.alarm.AlarmRingService
import io.github.caendeith.awakr.core.alarm.Alarm
import io.github.caendeith.awakr.core.ui.theme.AwakrTheme
import io.github.caendeith.awakr.mission.EmergencyMission
import io.github.caendeith.awakr.mission.MissionChain
import io.github.caendeith.awakr.ui.format.parseMissionConfig

/**
 * Full screen alarm UI. It is launched by the full screen intent of the ringing
 * notification, on top of the lock screen, and it owns the dismiss/snooze actions.
 */
class RingActivity : AppCompatActivity() {

    /**
     * Alarm shown by this screen. It is state, not a plain intent read, so that a second alarm
     * that waited in the service queue updates the live screen through [onNewIntent] instead of
     * forcing a recreate (the ring session state lives in the service).
     */
    private val ringRequest = mutableStateOf(RingRequest(alarmId = 0L, snoozeCount = 0))

    /** Posts [bringBack] after the platform signalled that the user tried to leave the ring. */
    private val returnHandler = Handler(Looper.getMainLooper())
    private val bringBack = Runnable { launchRingAgain() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        showOverLockScreen()
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        // Back must never dismiss a ringing alarm: the dispatcher swallows both the button and
        // the predictive-back gesture (an onBackPressed override no longer receives the gesture
        // on API 36+).
        onBackPressedDispatcher.addCallback(
            this,
            object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() {
                    // Deliberately ignored: the mission is the only way out.
                }
            },
        )

        ringRequest.value = RingRequest.from(intent)
        val app = application as AwakrApplication

        setContent {
            AwakrTheme {
                val request = ringRequest.value
                val state by produceState<RingState>(initialValue = RingState.Loading, request) {
                    if (request.alarmId == 0L) {
                        value = RingState.Missing
                        return@produceState
                    }
                    val alarm = runCatching { app.data.alarms.get(request.alarmId) }.getOrNull()
                    value = if (alarm == null) RingState.Missing else RingState.Ready(alarm)
                }
                val current = (state as? RingState.Ready)?.alarm
                val steps = remember(current) {
                    current?.let { MissionChain.stepsOf(it) }.orEmpty()
                }
                // The chain is resolved once per alarm: each step becomes a mission instance with
                // its own config, and a disabled plugin is skipped instead of blocking the ring.
                val resolved by produceState<List<RingMission>?>(initialValue = null, current, steps) {
                    value = if (current == null) {
                        emptyList()
                    } else {
                        steps.mapNotNull { step ->
                            val mission = app.plugins.mission(step.kind) ?: return@mapNotNull null
                            val enabled = runCatching {
                                app.data.pluginStates.get(mission.manifest.id)?.enabled
                            }.getOrNull() ?: true
                            if (enabled) RingMission(mission, parseMissionConfig(step.config)) else null
                        }
                    }
                }
                val missions = resolved
                // The escape hatch: another chain of two tasks, picked when the assigned mission
                // cannot be done where the alarm caught the user (a QR code on the fridge while the
                // phone rings on the street). Built once per ring; the ring screen decides whether
                // to offer it and never offers it twice.
                val reserve by produceState<List<RingMission>>(
                    initialValue = emptyList(),
                    current,
                    missions,
                ) {
                    val used = missions.orEmpty().map { it.plugin.kind }.toSet()
                    value = emergencyReserve(used, app)
                }
                // Loading is a distinct state: rendering the ready screen with a null alarm would
                // flash the fallback mission ("mission unavailable") for a frame or two.
                if (state == RingState.Loading || missions == null) {
                    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {}
                } else {
                    RingScreen(
                        alarm = current,
                        missions = missions,
                        // The snooze allowance is per occurrence: after maxSnoozes the only way
                        // out is passing the mission.
                        showSnooze = current != null &&
                            current.snoozeEnabled &&
                            request.snoozeCount < current.maxSnoozes,
                        onDismiss = { finishWithAction(AlarmIntents.ACTION_DISMISS, missionPassed = true) },
                        onSnooze = { finishWithAction(AlarmIntents.ACTION_SNOOZE) },
                        onSilenceChanged = { silenced ->
                            AlarmRingService.setSilenced(this@RingActivity, silenced)
                        },
                        reserve = reserve,
                        snoozeCount = request.snoozeCount,
                    )
                }
            }
        }
    }

    /**
     * A queued alarm starts while this screen is alive: reuse it and swap the alarm instead of
     * recreating the activity in the middle of a ring.
     */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        // A ring screen that comes back from the background (notification tap, recents) must show
        // over the keyguard again instead of turning into a PIN prompt.
        showOverLockScreen()
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val request = RingRequest.from(intent)
        if (request.alarmId != 0L) ringRequest.value = request
    }

    override fun onResume() {
        super.onResume()
        // Some OEM builds drop the show-when-locked flags once the activity was stopped.
        showOverLockScreen()
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }

    /**
     * "Like Alarmy": a ringing alarm must not let you walk away.
     *
     * Home, recents and the notification shade are user-initiated departures, so the platform
     * calls this hook while the ring screen is still the visible activity - which is exactly the
     * moment where starting an activity again is allowed. The ring is brought back immediately;
     * solving the mission (or snoozing, when the alarm still allows it) stays the only way out.
     * A screen that goes dark, an incoming call or the system moving us away do not come through
     * this hook, so the alarm simply keeps ringing there instead of fighting the platform.
     */
    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (isFinishing) return
        Log.i(TAG, "leaving the ring is not allowed, bringing it back")
        returnHandler.removeCallbacks(bringBack)
        returnHandler.post(bringBack)
    }

    override fun onStop() {
        // Safety net for the mission timer: whenever the ring screen leaves the foreground (the
        // device was locked again, another app was opened, the system moved us away) the alarm
        // must be audible again rather than staying muted forever.
        if (!isChangingConfigurations) {
            AlarmRingService.setSilenced(this, silenced = false)
            // Keep the way back obvious even if the platform refused the re-launch: the ring
            // notification carries the full-screen intent and the dismiss/snooze actions.
            AlarmRingService.repostNotification(this)
        }
        super.onStop()
    }

    override fun onDestroy() {
        returnHandler.removeCallbacksAndMessages(null)
        super.onDestroy()
    }

    /** Re-opens the ring screen over whatever the user switched to. */
    private fun launchRingAgain() {
        if (isFinishing) return
        val request = ringRequest.value
        if (request.alarmId == 0L) return
        val intent = AlarmIntents.ringActivityIntent(this, request.alarmId, request.snoozeCount)
        runCatching { startActivity(intent) }
            .onFailure { Log.w(TAG, "could not bring the ring back", it) }
    }

    private data class RingRequest(val alarmId: Long, val snoozeCount: Int) {
        companion object {
            fun from(intent: Intent): RingRequest = RingRequest(
                alarmId = intent.getLongExtra(AlarmIntents.EXTRA_ALARM_ID, 0L),
                snoozeCount = intent.getIntExtra(AlarmIntents.EXTRA_SNOOZE_COUNT, 0),
            )
        }
    }

    private sealed interface RingState {
        data object Loading : RingState
        data object Missing : RingState
        data class Ready(val alarm: Alarm) : RingState
    }

    private fun finishWithAction(action: String, missionPassed: Boolean = false) {
        // Never leave the service muted after the ring was handled from here.
        AlarmRingService.setSilenced(this, silenced = false)
        AlarmRingService.sendAction(this, action, missionPassed)
        // The ring shares the app task, so removing the whole task would also close the user's
        // alarm list. Only a ring that owns its task should take the task down with it.
        if (isTaskRoot) finishAndRemoveTask() else finish()
    }

    private companion object {
        private const val TAG = "RingActivity"
    }

    /**
     * Draws the ring above the lock screen without asking for the device PIN or pattern.
     *
     * "Like Alarmy": the ring screen must be usable on a secure lock screen, so the keyguard is
     * deliberately not dismissed (a dismissal request turns the ring into an authentication
     * prompt). [setShowWhenLocked] keeps the activity visible above the keyguard; unlocking just
     * reveals the same activity instead of recreating it.
     */
    private fun showOverLockScreen() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            // Dismissing the keyguard would ask for the device PIN, which is exactly what the ring
            // screen must never do: show on top of it instead.
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON,
            )
        }
    }
}

/**
 * Builds the reserve chain offered by the ring screen's emergency button.
 *
 * Only plugins that are installed and enabled qualify, and [EmergencyMission.plan] leaves out the
 * kinds the alarm already asks for, so the button can never hand back the task it replaces.
 */
private suspend fun emergencyReserve(used: Set<String>, app: AwakrApplication): List<RingMission> {
    val available = app.plugins.missions.mapNotNull { mission ->
        val enabled = runCatching {
            app.data.pluginStates.get(mission.manifest.id)?.enabled
        }.getOrNull() ?: true
        if (enabled) mission.kind else null
    }
    return EmergencyMission.plan(used, available).mapNotNull { kind ->
        app.plugins.mission(kind)?.let { plugin ->
            RingMission(plugin, parseMissionConfig(EmergencyMission.configFor(kind)))
        }
    }
}

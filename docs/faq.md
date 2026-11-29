# FAQ and troubleshooting

Real questions from real users, with the fix. If your case is not here, open an issue:
<https://github.com/caendeith/awakr/issues>.

**Version note.** Entries marked **fixed in 1.2.1** need an update: the APK on
[GitHub Releases](https://github.com/caendeith/awakr/releases/latest) or the F-Droid repository (see
[Installing from F-Droid](#installing-from-f-droid)).

## The alarm asked for my PIN or pattern before I could dismiss it

**Fixed in 1.2.1.** In 1.2.0 the ring screen tried to *dismiss* the keyguard, so on a phone with a
secure lock screen Android showed the "enter your PIN/pattern" prompt first. Alarms must not ask for
the password: the ring screen is drawn *above* the keyguard, exactly like the system alarm clock.
From 1.2.1 the screen simply appears over the lock screen.

Until you update, the workaround is to unlock the phone: the alarm is already ringing, the prompt is
only the authentication dialog in front of it.

## The alarm played the system default sound, not the one I picked

**Fixed in 1.2.1.** 1.2.0 read a legacy field for the sound and therefore fell back to the phone's
default alarm sound for every alarm. From 1.2.1 the sound stored on the alarm (a built-in tone or a
file you imported) is the one that plays. If the file you imported is gone (you deleted it, or you
reinstalled the app), the alarm still rings: it falls back to the default sound instead of staying
silent.

## After I unlocked the phone, the alarm screen was gone and I had to open it from the notification

**Fixed in 1.2.1.** Same root cause as the PIN prompt: the ring activity was asking the keyguard to
go away and ended up behind it. From 1.2.1 the ring screen stays in front before and after unlocking,
and the full-screen intent brings it back if you leave it.

## The alarm rang, but the screen stayed black — there was nothing to tap

**Fixed in 1.4.1.** The ring notification was marked *silent* (the sound is played by Awakr's own
alarm player, so the notification itself keeps quiet). Android never opens a silent notification full
screen, so with the display off the alarm rang into a black screen and the only way in was the
notification shade — if you managed to find it. From 1.4.1 the ring notification is a normal alarm
notification again and the ring screen opens by itself over the lock screen, display off or not.

If the full screen ring still does not open on your phone, check Android's own switch for it:
**Settings → Apps → Awakr → Notifications → Full-screen notifications** (older builds: *Settings → Apps
→ Special access → Full screen notifications*). Some distributions default it to off for apps that
were not installed from a store. Awakr keeps ringing either way, and the notification on the lock
screen opens the ring screen when you tap it.

## The ring screen comes back when I press Home

That is on purpose. An alarm is dismissed by passing the mission or by snoozing, not by leaving the
screen — the same way the system alarm clock behaves. Since 1.4.1, Home and Recents bring the ring
screen straight back while the alarm is ringing.

## Why does the ring screen ask "Are you up?" before showing the task?

**Since 1.5.0.** A mission silences the alarm while you solve it, so a ring that jumped straight into
a task silenced itself within a second — easy to sleep through, loud bell or not. The ring now opens
on a gate screen: the alarm keeps ringing at full volume (and reaches the panic stage after 40
seconds) until you tap **I'm up** / **Я встаю**. Only then does the sound stop and the mission
appear, with its own 90 second budget. If the budget runs out the sound comes back and you get a
fresh task.

Snooze still works from the gate, without solving anything.

## The clock on the ring screen does not match my alarm

**Since 1.7.0** the big number is the time now, not the time the alarm was set for. Anything else is
misleading: at 06:52, after two snoozes of a 06:30 alarm, "06:30" on screen reads as if the phone
froze. The scheduled time is still there, small, under the clock — "Snoozed · was 06:30" — whenever
this ring came from a snooze, and the notification in the shade shows the current time as well.

## How many times can I snooze?

Per alarm: editor → Snooze → **Snooze up to N times** (Откладывать до N раз), 0 to 10, default 3. The
count is per occurrence, so a snooze never refunds itself: once it is used up the snooze button is
gone and the only way out is the mission. Set it to 0 for an alarm that cannot be postponed at all.

## I cannot do the mission where the alarm caught me

**Since 1.7.0.** On the ring screen, after the "Are you up?" gate, a low-key **Can't do this task**
(Не могу выполнить это задание) button sits under the task. Confirm it and the mission is swapped
for two others, picked from the mission plugins this alarm does not already use — so the swap never
hands back the same task — and configured harder than their defaults (the maths task runs on hard,
the memory task asks for five tiles). The alarm keeps ringing throughout.

The swap is offered **once per ring**: after it, those two tasks are the way out, whatever they are.
That is deliberate, otherwise the button would be a way to reroll tasks until an easy one shows up.
If no other mission plugin is installed and enabled, the button is not shown at all.
## The alarm only shows a banner while I am using the phone / "Access denied for this app" when I turn on "Display over other apps"

**Since 1.6.1** Awakr asks for **Display over other apps** (Поверх других приложений) at onboarding and
lists it in Settings → Permissions. Android 10+ refuses a background app the right to open a screen on
top of the app you are currently using unless it holds that permission; the system alarm clock is
exempt, third-party apps are not. With the permission granted, the ring screen takes over the display
whether the phone is locked, idle or in the middle of a chat. Without it the alarm still rings loudly
and the ring screen opens by itself when the display is off or on the lock screen, but while you are
actively using the phone you get only a heads-up banner — tap it to open the ring screen.

The permission is real but narrow: it lets Awakr draw over other apps, and Awakr only uses it to raise
the ring screen while an alarm is ringing.

If you turn the toggle on and Android answers "Access denied for this app" / «Доступ для приложения
запрещен», that is an Android 13+ protection, not an Awakr error. Apps installed outside a store (adb, a file
manager, F-Droid, our own repository) are put in *restricted settings*: sensitive toggles such as
"Display over other apps" (Поверх других приложений) cannot be switched on until you allow them
explicitly for that app. The dialog you get has only a "Close" button, and the text warns that the
app may "work incorrectly" without the access.

How to allow it:

1. Open **Settings → Apps → Awakr** (Настройки → Приложения → Awakr).
2. Tap the three-dot menu in the top right corner.
3. Choose **Allow restricted settings** (Разрешить ограниченные настройки) and confirm with your
   screen lock.
4. Go back to **Display over other apps** (Поверх других приложений) and switch the toggle on — it
   now works.

The menu entry only appears after you have tried to use the restricted capability once, and on some
vendor ROMs the path differs (Samsung: *Apps → Awakr → ⋮ → Allow restricted settings*; Xiaomi/HyperOS
keeps the same entry inside app info).

A build between 1.2.1 and 1.6.0 shipped without the permission: the manifest declared it but nothing
used it, so it was dropped. 1.6.1 brings it back, this time with a reason — see the section above.

## Nothing rings at all

Check in this order — each item is a real reason an alarm stays silent:

1. **Notifications are allowed** (Android 13+): *Settings → Apps → Awakr → Notifications*. Denied
   notifications also hide the fallback ring notification.
2. **Exact alarms are allowed** (Android 12+): *Settings → Apps → Awakr → Alarms & reminders*
   (Будильники и напоминания). Without it Android may delay the alarm until the phone wakes for
   something else. Awakr asks for this during onboarding.
3. **Battery optimisation is off for Awakr.** Most Chinese OEM ROMs (Xiaomi, realme, OPPO, vivo,
   OnePlus, Samsung "Sleeping apps") kill background apps aggressively. Set Awakr to *Unrestricted*
   (Без ограничений) in the app's battery settings; on MIUI also enable *Autostart*.
4. **The alarm volume is not at zero** and Do Not Disturb is not blocking alarms: *Settings → Sound →
   Do Not Disturb → Alarms* must be allowed (Awakr plays on the alarm stream, so a media-only mute
   does not silence it).
5. **The alarm is actually enabled** and its day mask includes today: the home screen shows the next
   ring time under the alarm time.

## The alarm rings late

Almost always the exact-alarm permission or battery optimisation — see the checklist above. Awakr
schedules with `setAlarmClock`, which the system treats as the highest-priority alarm and shows in
the status bar; if you do not see the alarm icon in the status bar, the alarm was not accepted by the
system and the permission list is the place to look.

## While I solve the mission the sound is silent — is that a bug?

No, that is the design (from 1.2.1). While a mission is on screen the alarm is muted and a countdown
shows how long you have. If you do not finish in time, the sound comes back, the task is replaced with
a new one and the countdown restarts — the same "you stalled, try again" loop Alarmy uses. Passing the
mission stops the sound completely.

## Can I use my own sound?

Yes. Editor → sound card → **Import** (Импорт), pick any audio file. The file is copied into Awakr's
private storage, so it keeps working after the original is deleted; uninstalling the app removes the
copy. The alarm always rings even if the copy is missing (default sound fallback).

## The preview keeps playing — how do I stop it?

Tap the same button again. The preview is a toggle (from 1.6.2): in the sound picker the play icon on
a row turns into a stop square while that sound is playing, and one more tap silences it. While any
preview runs, a bar under the sheet title shows the name and an **Остановить / Stop** button, so you
never have to scroll back to the row that started it. The **Прослушать / Preview** button in the
alarm editor works the same way, and closing the picker stops whatever was playing.

## Can I put a photo or a gradient behind the ringing alarm?

Yes (from 1.6.0). Two places: Settings → **Alarm screen → Background** sets the default, and the alarm
editor has its own *Background* row for a single alarm (the alarm's own choice wins over the default).
There are twelve built-in looks — eight gradients and four night scenes — and **My photos** lets you pick
any picture from the gallery. A picked photo is copied into Awakr's private storage and downscaled to
1600 px, so it survives deleting the original and costs no permission. *Darken background* (0–60 %)
controls how much the picture is dimmed behind the clock. When nothing is chosen the ring screen keeps
its plain dark look.

## How do I get sleep data from my watch?

Through **Health Connect**, not through a special watch app: your watch maker's app (Zepp for Amazfit,
Mi Fitness for Xiaomi, Samsung Health, …) writes sleep to Health Connect, and Awakr reads it back. Steps:

1. In the watch app, enable the Health Connect sync (Zepp: Profile → Add data → Health Connect).
2. Open Awakr → **Sleep** (home card or Settings → Health → Sleep) → **Allow access**.
3. Grant *Sleep*, *Heart rate* and *Oxygen saturation*; press **Check again**.

The sleep screen then shows the last night (bedtime, wake-up, duration, stage bar, hypnogram, heart
rate and SpO₂) and the last seven nights with the average and the streak. Awakr imports the last 14 days
every three hours in the background and keeps 90 days; the data stays in the app's database on the
phone and is never uploaded (Awakr has no internet permission at all).

If the screen says Health Connect is unavailable, install or re-enable the **Health Connect** app
(on GrapheneOS it is a system module — Settings → Apps → Health Connect). Awakr does not talk to the
watch directly: no vendor SDK is open, and a proprietary bridge would be a privacy problem.

## I see a plugin list but no button to add a plugin

By design. Missions are plugins in the source tree, not downloads: each one is a small Gradle
module compiled into the APK. Awakr deliberately has no way to load code at runtime — that would
need the `INTERNET` permission, would be rejected by Google Play, and could break the F-Droid
recipe. The Plugins screen therefore only lets you enable or disable what is already built in.

Writing your own mission is still supported and takes one module — the guide is in
[docs/plugins.md](plugins.md). Runtime-loaded plugins are on the roadmap for a later version.

## Can I put more than one mission on an alarm?
Yes. In the editor, under *Mission*, add up to three steps and reorder them with the arrows. The ring
screen plays them one after another ("Mission 1 of 3"): each step gets a new task and its own 90
second timer, and the alarm stops only when the last one is solved. Chains are stored per alarm and
travel in the JSON backup.

## The alarm rang again after I dismissed it — what was that?
That is the optional *wake-up check*. If you turn it on (Settings → Wake-up check), Awakr reminds you
100 seconds after you dismiss an alarm and keeps escalating until you confirm that you are really up.
It is off by default; set it to *Off* to get a plain alarm.

## Does Awakr need internet access?

No. The app has no `INTERNET` permission at all — CI fails the build if it ever appears in the merged
manifest. There are no analytics, no ads, no crash reporting, no accounts.

## Installing from F-Droid

Awakr publishes a self-hosted F-Droid repository:

1. Install the F-Droid client from <https://f-droid.org>.
2. *Settings → Repositories → Add repository* and paste
   `https://caendeith.github.io/awakr/fdroid/repo`.
3. Refresh, search for "Awakr" and install.

Updates then arrive through F-Droid. The official f-droid.org listing is a separate process (a merge
request against `fdroiddata`), see [docs/fdroid.md](fdroid.md).

## Can I update over an older install?

Only if both builds are signed with the same key. The APK on GitHub Releases and the one in our F-Droid
repository share the release key, so updates work. Debug builds (`.debug` suffix) are a separate app
and cannot be updated over a release build — uninstall one first.

## How do I know which version I have?

*Settings → About* (Настройки → О приложении) shows the version. The F-Droid repository and GitHub
Releases always carry the newest one.

## Something else is broken

Open an issue with:

- the version from *Settings → About*,
- the phone model and Android version,
- what the alarm did (rang late, did not ring, dismissed by itself, sound cut off),
- whether the alarm shows in the status bar as a scheduled `setAlarmClock` alarm,
- ideally a screen recording of the ring screen.

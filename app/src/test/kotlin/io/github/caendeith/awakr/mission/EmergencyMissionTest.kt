package io.github.caendeith.awakr.mission

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EmergencyMissionTest {

    private val all = listOf("code", "color", "math", "memory", "shake", "squat", "step", "typing")

    @Test
    fun `plan takes the preferred kinds first`() {
        assertEquals(listOf("math", "typing"), EmergencyMission.plan(emptySet(), all))
    }

    @Test
    fun `plan never repeats a kind that is already in the chain`() {
        val plan = EmergencyMission.plan(setOf("math"), all)
        assertEquals(listOf("typing", "memory"), plan)
        assertTrue(plan.none { it in setOf("math") })
    }

    @Test
    fun `plan skips kinds that are not available`() {
        assertEquals(
            listOf("memory", "shake"),
            EmergencyMission.plan(emptySet(), listOf("memory", "shake")),
        )
    }

    @Test
    fun `plan is empty when every kind is in the chain`() {
        assertTrue(EmergencyMission.plan(all.toSet(), all).isEmpty())
    }

    @Test
    fun `plan is empty when no mission plugin is enabled`() {
        assertTrue(EmergencyMission.plan(emptySet(), emptyList()).isEmpty())
    }

    @Test
    fun `plan never returns more than the chain size`() {
        assertTrue(EmergencyMission.plan(emptySet(), all).size <= EmergencyMission.CHAIN_SIZE)
    }

    @Test
    fun `the reserve math is not the easiest one`() {
        assertTrue(EmergencyMission.configFor("math").contains("\"hard\""))
        assertTrue(EmergencyMission.configFor("memory").contains("\"length\":5"))
        assertEquals("{}", EmergencyMission.configFor("shake"))
    }
}

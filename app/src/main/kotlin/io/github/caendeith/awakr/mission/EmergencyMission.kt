package io.github.caendeith.awakr.mission

/**
 * The missions offered by the "I can't do this task" button on the ring screen.
 *
 * The button exists for the moment the assigned mission cannot be done where the alarm caught the
 * user: a QR code on the fridge while the phone rings on the street. It must not turn into a way
 * to swap a task for an easier one, so it has two guards:
 *
 * - the replacement is a chain of [CHAIN_SIZE] missions, never a single tap;
 * - it never reuses a kind that is already in the alarm's chain, so the same easy task cannot be
 *   handed back, and typing comes second in the order because it demands the most attention.
 *
 * The reserve tasks are also configured harder than their defaults, so the escape hatch is a real
 * way out of the ringing rather than a free pass.
 */
object EmergencyMission {

    /** Kinds tried in this order; the first available and unused ones are taken. */
    val PREFERRED_KINDS: List<String> = listOf(
        "math",
        "typing",
        "memory",
        "shake",
        "color",
        "step",
        "squat",
        "code",
    )

    /** How many tasks the replacement chain holds. One task would be cheaper than the original. */
    const val CHAIN_SIZE: Int = 2

    /**
     * Picks the reserve chain.
     *
     * @param usedKinds kinds already in the alarm's chain; they are not repeated.
     * @param availableKinds kinds whose mission plugin is installed and enabled.
     * @return the kinds to solve instead, at most [CHAIN_SIZE]; empty when nothing is left, in
     *   which case the button is not offered at all.
     */
    fun plan(usedKinds: Set<String>, availableKinds: Collection<String>): List<String> {
        val available = availableKinds.toSet()
        return PREFERRED_KINDS
            .filter { it in available && it !in usedKinds }
            .take(CHAIN_SIZE)
    }

    /**
     * The config a reserve mission runs with. Deliberately above the plugin defaults: a sitter
     * could otherwise trade a QR code for a single easy sum.
     */
    fun configFor(kind: String): String = when (kind) {
        "math" -> """{"difficulty":"hard","count":2}"""
        "memory" -> """{"length":5}"""
        else -> "{}"
    }
}

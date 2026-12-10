package io.github.andrewtran1995.liftlog.ui.log

import io.github.andrewtran1995.liftlog.data.SetEntity

/** One tappable weight, with where it came from. */
data class WeightSuggestion(val label: String, val weight: Double)

/**
 * Weights worth one tap for the next set: what you just logged, the same set number last time
 * (or last time's final set if you've passed it), and last time's heaviest. Bodyweight sets have
 * no weight to suggest, and a weight that repeats keeps only its first label.
 */
fun weightSuggestions(logged: List<SetEntity>, previous: List<SetEntity>): List<WeightSuggestion> {
    val now = logged.sortedBy { it.position }
    val before = previous.sortedBy { it.position }
    val out = mutableListOf<WeightSuggestion>()
    fun add(label: String, weight: Double?) {
        if (weight != null && weight > 0.0 && out.none { it.weight == weight }) out += WeightSuggestion(label, weight)
    }
    add("just logged", now.lastOrNull()?.weight)
    val same = before.getOrNull(now.size)
    if (same != null) add("set ${now.size + 1} last time", same.weight)
    else add("final set last time", before.lastOrNull()?.weight)
    add("top last time", before.mapNotNull { it.weight }.maxOrNull())
    return out
}

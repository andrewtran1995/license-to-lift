package io.github.andrewtran1995.liftlog.ui.log

import io.github.andrewtran1995.liftlog.data.SetEntity
import org.junit.Assert.assertEquals
import org.junit.Test

class WeightSuggestionsTest {
    private fun sets(vararg w: Double?) = w.mapIndexed { i, x -> SetEntity("s$i", "e", i, x, 8) }
    private val lastTime = sets(90.0, 110.0, 130.0, 130.0, 150.0)

    @Test fun firstSetOffersSameSetAndTop() {
        val s = weightSuggestions(emptyList(), lastTime)
        assertEquals(listOf("set 1 last time" to 90.0, "top last time" to 150.0), s.map { it.label to it.weight })
    }

    @Test fun afterLoggingAddsJustLoggedAndDropsRepeats() {
        // Set 2 last time was also 110, so it keeps the first label only.
        val s = weightSuggestions(sets(110.0), lastTime)
        assertEquals(listOf("just logged" to 110.0, "top last time" to 150.0), s.map { it.label to it.weight })
    }

    @Test fun pastLastTimesSetCountUsesItsFinalSet() {
        val s = weightSuggestions(sets(90.0, 110.0, 130.0, 130.0, 150.0, 150.0), lastTime)
        assertEquals(listOf(150.0), s.map { it.weight })
    }

    @Test fun noHistoryAndBodyweightGiveNothing() {
        assertEquals(emptyList<WeightSuggestion>(), weightSuggestions(emptyList(), emptyList()))
        assertEquals(emptyList<WeightSuggestion>(), weightSuggestions(sets(null), sets(null, 0.0)))
    }
}

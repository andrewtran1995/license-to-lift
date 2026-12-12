package io.github.andrewtran1995.liftlog.data

import org.junit.Assert.assertEquals
import org.junit.Test

class NotificationTextTest {
    private fun set(id: String, ex: String, pos: Int, at: Long?) = SetEntity(id, ex, pos, 100.0, 8, at)
    private fun ex(id: String, name: String, pos: Int, vararg sets: SetEntity) =
        ExerciseWithSets(ExerciseEntity(id, "w", pos, name, null), sets.toList())
    private fun workout(name: String, vararg e: ExerciseWithSets) =
        WorkoutWithExercises(WorkoutEntity("w", "2026-12-11", name, "", "lb", 0L), e.toList())

    @Test fun namesTheLastLoggedExerciseAndCountsSets() {
        val w = workout(
            "Leg Day",
            ex("a", "Adductor", 0, set("1", "a", 0, 100L), set("2", "a", 1, 200L)),
            ex("b", "Leg Extension", 1, set("3", "b", 0, 300L)),
            ex("c", "Seated Row", 2),
        )
        assertEquals(NotificationText("leg day", "leg extension · 1 set · 3 total"), notificationText(w))
    }

    @Test fun falls_back_to_newest_exercise_without_sets() {
        val w = workout("", ex("a", "Adductor", 0), ex("b", "Pulldown", 1))
        assertEquals(NotificationText("Workout in Progress", "pulldown · 0 sets"), notificationText(w))
    }

    @Test fun noExercisesYet() {
        assertEquals("no exercises yet", notificationText(workout("arms")).text)
    }
}

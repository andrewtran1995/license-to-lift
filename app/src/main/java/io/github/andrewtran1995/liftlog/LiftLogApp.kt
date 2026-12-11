package io.github.andrewtran1995.liftlog

import android.app.Application
import io.github.andrewtran1995.liftlog.data.LiftLogDatabase
import io.github.andrewtran1995.liftlog.data.SessionStore
import io.github.andrewtran1995.liftlog.data.WorkoutNotifier
import kotlinx.coroutines.flow.MutableStateFlow

/** A notification asked for the Mission tab; [armFinish] when it was the FINISH button. [id] makes repeats distinct. */
data class MissionRequest(val id: Long, val armFinish: Boolean)

/** Holds app-wide singletons. Manual DI is plenty at this size; add Hilt or Koin if it grows. */
class LiftLogApp : Application() {
    val database: LiftLogDatabase by lazy { LiftLogDatabase.create(this) }
    val session: SessionStore by lazy { SessionStore(this) }
    val notifier: WorkoutNotifier by lazy { WorkoutNotifier(this, database.workoutDao(), session) }
    val missionRequest = MutableStateFlow<MissionRequest?>(null)

    override fun onCreate() {
        super.onCreate()
        notifier.start()
    }
}

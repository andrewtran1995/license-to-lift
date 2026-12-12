package io.github.andrewtran1995.liftlog.data

import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import io.github.andrewtran1995.liftlog.MainActivity
import io.github.andrewtran1995.liftlog.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch

/** What the ongoing notification says. */
data class NotificationText(val title: String, val text: String)

/**
 * Title: the operation name. Text: the exercise you last logged a set on (or the newest one),
 * how many sets it has, and the workout total when that differs.
 */
fun notificationText(w: WorkoutWithExercises): NotificationText {
    val title = w.workout.name.trim().lowercase().ifBlank { "Workout in Progress" }
    val exercises = w.exercises.sortedBy { it.exercise.position }
    val total = exercises.sumOf { it.sets.size }
    val lastLogged = exercises.maxByOrNull { e -> e.sets.maxOfOrNull { it.loggedAt ?: 0L } ?: 0L }
    val current = lastLogged?.takeIf { e -> e.sets.any { (it.loggedAt ?: 0L) > 0L } } ?: exercises.lastOrNull()
        ?: return NotificationText(title, "no exercises yet")
    val n = current.sets.size
    val sets = "$n ${if (n == 1) "set" else "sets"}"
    val text = buildString {
        append(current.exercise.name.lowercase()).append(" · ").append(sets)
        if (total != n) append(" · ").append(total).append(" total")
    }
    return NotificationText(title, text)
}

/**
 * Keeps one silent, ongoing notification in step with the workout in progress, so you can get
 * back to it from the shade. It is a plain notification, not a foreground service: nothing runs
 * in the background, and on Android 14+ you can swipe it away (it returns on the next set or when
 * the app opens). Tapping it opens the Mission tab; FINISH opens it with FINISH armed.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class WorkoutNotifier(private val context: Context, private val dao: WorkoutDao, private val store: SessionStore) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @Volatile private var latest: WorkoutWithExercises? = null

    fun start() {
        val nm = context.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL, "Active workout", NotificationManager.IMPORTANCE_LOW).apply {
                description = "Shows while a workout is in progress"
                setShowBadge(false)
                lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
            }
        )
        scope.launch {
            store.activeId
                .flatMapLatest { id -> if (id == null) flowOf(null) else dao.observeWorkout(id) }
                .collect { w ->
                    latest = w?.takeIf { !it.workout.deleted }
                    render()
                }
        }
    }

    /** Posts again, e.g. when the app opens or permission was just granted. */
    fun refresh() = render()

    @SuppressLint("MissingPermission") // areNotificationsEnabled() covers the Android 13+ permission
    private fun render() {
        val nm = NotificationManagerCompat.from(context)
        val w = latest
        if (w == null) { nm.cancel(ID); return }
        if (!nm.areNotificationsEnabled()) return
        val t = notificationText(w)
        nm.notify(
            ID,
            NotificationCompat.Builder(context, CHANNEL)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle(t.title)
                .setContentText(t.text)
                .setContentIntent(pending(MainActivity.ACTION_OPEN, 0))
                .addAction(0, "Finish", pending(MainActivity.ACTION_FINISH, 1))
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setSilent(true)
                .setShowWhen(false)
                .setCategory(NotificationCompat.CATEGORY_STATUS)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .build(),
        )
    }

    private fun pending(action: String, code: Int): PendingIntent = PendingIntent.getActivity(
        context, code,
        Intent(context, MainActivity::class.java).setAction(action),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    private companion object {
        const val CHANNEL = "workout"
        const val ID = 1
    }
}

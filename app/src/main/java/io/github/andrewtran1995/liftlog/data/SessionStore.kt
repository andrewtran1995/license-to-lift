package io.github.andrewtran1995.liftlog.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Remembers which workout is in progress, so a mission survives the app being closed or killed.
 * The workout itself lives in Room and is saved set by set; this only holds its id.
 */
class SessionStore(context: Context) {
    private val prefs = context.getSharedPreferences("session", Context.MODE_PRIVATE)
    private val _activeId = MutableStateFlow(prefs.getString(KEY, null))
    val activeId: StateFlow<String?> = _activeId.asStateFlow()

    fun set(id: String?) {
        prefs.edit().apply { if (id == null) remove(KEY) else putString(KEY, id) }.apply()
        _activeId.value = id
    }

    private val _suggestionsOpen = MutableStateFlow(prefs.getBoolean(SUGGESTIONS, true))
    /** Whether the weight suggestions row is expanded; kept across sets and sessions. */
    val suggestionsOpen: StateFlow<Boolean> = _suggestionsOpen.asStateFlow()

    fun setSuggestionsOpen(open: Boolean) {
        prefs.edit().putBoolean(SUGGESTIONS, open).apply()
        _suggestionsOpen.value = open
    }

    /** Whether the notification permission prompt has been shown; it is only ever asked once. */
    val askedNotifications: Boolean get() = prefs.getBoolean(ASKED, false)
    fun markAskedNotifications() = prefs.edit().putBoolean(ASKED, true).apply()

    private companion object {
        const val ASKED = "askedNotifications"
        const val KEY = "activeWorkoutId"
        const val SUGGESTIONS = "suggestionsOpen"
    }
}

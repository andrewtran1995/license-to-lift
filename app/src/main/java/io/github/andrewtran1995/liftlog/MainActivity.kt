package io.github.andrewtran1995.liftlog

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.result.contract.ActivityResultContracts
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import io.github.andrewtran1995.liftlog.data.SessionStore
import io.github.andrewtran1995.liftlog.data.WorkoutDao
import io.github.andrewtran1995.liftlog.ui.chrome.BlueprintBackdrop
import io.github.andrewtran1995.liftlog.ui.chrome.GlassNavBar
import io.github.andrewtran1995.liftlog.ui.chrome.NavItem
import io.github.andrewtran1995.liftlog.ui.history.HistoryScreen
import io.github.andrewtran1995.liftlog.ui.intel.IntelScreen
import io.github.andrewtran1995.liftlog.ui.log.LogScreen
import io.github.andrewtran1995.liftlog.ui.theme.Caption
import io.github.andrewtran1995.liftlog.ui.theme.LiftLogTheme
import io.github.andrewtran1995.liftlog.ui.theme.Spy

class MainActivity : ComponentActivity() {
    private val app get() = application as LiftLogApp

    private val askNotifications = registerForActivityResult(ActivityResultContracts.RequestPermission()) {
        app.notifier.refresh()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val dao = app.database.workoutDao()
        if (savedInstanceState == null) handle(intent)
        setContent { LiftLogTheme { LiftLogRoot(dao, app.session, app.missionRequest) } }

        // The first time a workout exists, ask once for permission to show its notification.
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                app.session.activeId.collect { if (it != null) askForNotificationsOnce() }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handle(intent)
    }

    override fun onStart() {
        super.onStart()
        app.notifier.refresh() // brings it back if it was swiped away
    }

    private fun handle(intent: Intent?) {
        val action = intent?.action ?: return
        if (action == ACTION_OPEN || action == ACTION_FINISH) {
            app.missionRequest.value = MissionRequest(System.nanoTime(), armFinish = action == ACTION_FINISH)
        }
    }

    private fun askForNotificationsOnce() {
        if (Build.VERSION.SDK_INT < 33 || app.session.askedNotifications) return
        if (checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) return
        app.session.markAskedNotifications()
        askNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
    }

    companion object {
        const val ACTION_OPEN = "io.github.andrewtran1995.liftlog.OPEN_MISSION"
        const val ACTION_FINISH = "io.github.andrewtran1995.liftlog.FINISH_MISSION"
    }
}

private val Tabs = listOf(
    NavItem("Mission", R.drawable.ic_add),
    NavItem("Dossier", R.drawable.ic_history),
    NavItem("Intel", R.drawable.ic_progress),
)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun LiftLogRoot(dao: WorkoutDao, store: SessionStore, requests: MutableStateFlow<MissionRequest?>) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var armFinish by remember { mutableStateOf(false) }
    // A notification tap lands on the Mission tab; its FINISH button also arms FINISH there.
    val request by requests.collectAsStateWithLifecycle()
    LaunchedEffect(request) {
        request?.let { tab = 0; armFinish = it.armFinish; requests.value = null }
    }
    val hazeState = rememberHazeState()
    val status = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val nav = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    // Screens scroll under the status bar and the floating glass bar, so they pad for both.
    val content = PaddingValues(start = 16.dp, end = 16.dp, top = status + 16.dp, bottom = nav + 110.dp)

    val fadeInSpec = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
    val fadeOutSpec = MaterialTheme.motionScheme.fastEffectsSpec<Float>()

    Box(Modifier.fillMaxSize()) {
        // Everything inside this box is what the glass bar refracts.
        Box(Modifier.fillMaxSize().hazeSource(hazeState)) {
            BlueprintBackdrop(Modifier.fillMaxSize())
            AnimatedContent(
                targetState = tab,
                transitionSpec = { fadeIn(fadeInSpec) togetherWith fadeOut(fadeOutSpec) },
                label = "tab",
            ) { t ->
                when (t) {
                    0 -> LogScreen(dao, store, content, onFinished = { tab = 1 }, armFinish = armFinish, onArmHandled = { armFinish = false })
                    1 -> HistoryScreen(dao, store, content, onEdit = { tab = 0 })
                    else -> IntelScreen(dao, content)
                }
            }
        }
        GlassNavBar(
            items = Tabs,
            selected = tab,
            onSelect = { tab = it },
            hazeState = hazeState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 20.dp, vertical = 14.dp),
        )
    }
}

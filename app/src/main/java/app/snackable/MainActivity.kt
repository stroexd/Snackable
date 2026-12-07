package app.snackable

import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.view.ViewGroup
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import app.snackable.extract.firstUrl
import app.snackable.ui.AddScreen
import app.snackable.ui.CookScreen
import app.snackable.ui.EditScreen
import app.snackable.ui.FillScreen
import app.snackable.ui.LibraryScreen
import app.snackable.ui.RecipeScreen
import app.snackable.ui.theme.Durations
import app.snackable.ui.theme.Sizes
import app.snackable.ui.theme.SnackableTheme
import app.snackable.ui.theme.Spacing

class MainActivity : ComponentActivity() {
    private val vm: SnackableViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        // Navigation bar fully transparent, also with 3-button navigation: every screen paints its own colour behind it
        // (cream, pastel hero, cook-mode yellow …) instead of Android's grey scrim. Icons follow light/dark.
        val clear = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT)
        enableEdgeToEdge(statusBarStyle = clear, navigationBarStyle = clear)
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= 29) window.isNavigationBarContrastEnforced = false
        if (savedInstanceState == null) handleShare(intent)
        setContent { SnackableTheme { App(vm) } }
        // Keyboard/D-pad launch (non-touch mode): the window's first focus would land in the search field and open the IME.
        // Let the content frame take that focus instead; Tab/arrows still move into the UI from there.
        findViewById<ViewGroup>(android.R.id.content).apply {
            isFocusable = true
            defaultFocusHighlightEnabled = false
            descendantFocusability = ViewGroup.FOCUS_BEFORE_DESCENDANTS
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleShare(intent)
    }

    private fun handleShare(intent: Intent?) {
        if (intent?.action != Intent.ACTION_SEND) return
        val url = intent.getStringExtra(Intent.EXTRA_TEXT)?.let(::firstUrl) ?: return
        vm.shared(url)
    }
}

@Composable
private fun App(vm: SnackableViewModel) {
    val recipes by vm.recipes.collectAsState()
    val snackbarHost = remember { SnackbarHostState() }
    LaunchedEffect(vm.snackbar) {
        // Show first, then clear: clearing changes this effect's key, which would cancel showSnackbar after a few frames.
        vm.snackbar?.let {
            snackbarHost.showSnackbar(it)
            vm.snackbar = null
        }
    }
    BackHandler(enabled = vm.stack.size > 1) {
        when (vm.stack.last()) {
            Screen.Add -> vm.closeAdd()
            is Screen.Fill -> vm.closeFill()
            else -> vm.back()
        }
    }

    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
        Box {
            AnimatedContent(
                targetState = vm.stack.last(),
                transitionSpec = { fadeIn(tween(Durations.MEDIUM)) togetherWith fadeOut(tween(Durations.SHORT)) },
                label = "screen",
            ) { screen ->
                fun find(id: Long) = recipes?.firstOrNull { it.id == id }
                when (screen) {
                    Screen.Library -> LibraryScreen(recipes, vm)
                    Screen.Add -> AddScreen(vm)
                    is Screen.Detail -> find(screen.id)?.let { RecipeScreen(it, vm) }
                    is Screen.Cook -> find(screen.id)?.let { CookScreen(it, vm) }
                    is Screen.Fill -> find(screen.id)?.let { FillScreen(it, vm) }
                    is Screen.Edit -> {
                        val draft = if (screen.id == null) (vm.addState as? AddState.Result)?.recipe
                            ?: (vm.addState as? AddState.Failed)?.draft else find(screen.id)
                        draft?.let { EditScreen(it, isNew = screen.id == null, vm = vm) }
                    }
                }
            }
            SnackbarHost(
                snackbarHost,
                // Above the FAB (56 dp + 16 dp margin), never on it: "Kochen" stays tappable while the snackbar shows.
                Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = Sizes.buttonHeight + Spacing.lg),
            )
        }
    }
}

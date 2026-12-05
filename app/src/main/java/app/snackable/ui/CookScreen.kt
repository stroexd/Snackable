package app.snackable.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import app.snackable.SnackableViewModel
import app.snackable.data.Recipe
import app.snackable.ui.theme.Durations
import app.snackable.ui.theme.Sizes
import app.snackable.ui.theme.Spacing
import app.snackable.ui.theme.cookStep
import app.snackable.ui.theme.cookStepNumber
import kotlinx.coroutines.launch

@Composable
fun CookScreen(r: Recipe, vm: SnackableViewModel) {
    val view = LocalView.current
    DisposableEffect(view) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }
    val n = r.steps.size.coerceAtLeast(1)
    val pager = rememberPagerState { r.steps.size }
    val scope = rememberCoroutineScope()
    val progress by animateFloatAsState((pager.currentPage + 1f) / n, tween(Durations.MEDIUM), label = "progress")
    val last = pager.currentPage == r.steps.lastIndex

    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(end = Spacing.lg), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = vm::back, Modifier.padding(start = Spacing.xs)) { Icon(Icons.Filled.Close, "Schließen") }
            Spacer(Modifier.weight(1f))
            Text("Schritt ${pager.currentPage + 1} von ${r.steps.size}", style = MaterialTheme.typography.labelLarge)
        }
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier.fillMaxWidth().padding(horizontal = Spacing.lg),
            trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
        )
        HorizontalPager(pager, Modifier.weight(1f).fillMaxWidth(), verticalAlignment = Alignment.Top) { page ->
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(Spacing.lg).widthIn(max = Sizes.contentMaxWidth),
            ) {
                Text("${page + 1}", style = MaterialTheme.typography.cookStepNumber, color = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(Spacing.xs))
                Text(r.steps[page], style = MaterialTheme.typography.cookStep)
            }
        }
        Row(Modifier.padding(Spacing.lg), horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            // On step 1 there is nothing to go back to: leave the slot empty instead of a low-contrast disabled button.
            if (pager.currentPage > 0) {
                FilledTonalButton(
                    onClick = { scope.launch { pager.animateScrollToPage(pager.currentPage - 1) } },
                    modifier = Modifier.weight(1f).height(Sizes.cookButtonHeight),
                ) { Text("Zurück") }
            } else {
                Spacer(Modifier.weight(1f))
            }
            Button(
                onClick = {
                    if (last) {
                        vm.back()
                        vm.snackbar = "Guten Appetit!"
                    } else {
                        scope.launch { pager.animateScrollToPage(pager.currentPage + 1) }
                    }
                },
                modifier = Modifier.weight(1f).height(Sizes.cookButtonHeight),
            ) { Text(if (last) "Fertig" else "Weiter") }
        }
    }
}

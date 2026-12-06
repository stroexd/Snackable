package app.snackable.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextOverflow
import app.snackable.SnackableViewModel
import app.snackable.data.Recipe
import app.snackable.ui.theme.Sizes
import app.snackable.ui.theme.Spacing
import app.snackable.ui.theme.cookStep
import app.snackable.ui.theme.cookStepNumber
import app.snackable.ui.theme.cookStepNumberCompact
import app.snackable.ui.theme.snack
import kotlinx.coroutines.launch

@Composable
fun CookScreen(r: Recipe, vm: SnackableViewModel) {
    val view = LocalView.current
    DisposableEffect(view) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }
    val pager = rememberPagerState { r.steps.size }
    val scope = rememberCoroutineScope()
    val last = pager.currentPage == r.steps.lastIndex

    // Landscape: a phone is only ~320 dp tall, so the numeral steps down a size to leave room for the step text.
    val compact = isShortScreen()
    Column(Modifier.fillMaxSize().background(MaterialTheme.snack.cook).windowInsetsPadding(SafeBars)) {
        Row(Modifier.fillMaxWidth().padding(end = Spacing.lg), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = vm::back, Modifier.padding(start = Spacing.xxs)) { Icon(Icons.Filled.Close, "Schließen") }
            Text(r.title, Modifier.weight(1f), style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        // The numeral is the progress: big enough to read from the stove.
        Row(
            Modifier
                .padding(start = Spacing.lg, end = Spacing.lg, top = Spacing.md)
                .clearAndSetSemantics { contentDescription = "Schritt ${pager.currentPage + 1} von ${r.steps.size}" },
            verticalAlignment = Alignment.Bottom,
        ) {
            Text(
                "${pager.currentPage + 1}",
                style = if (compact) MaterialTheme.typography.cookStepNumberCompact else MaterialTheme.typography.cookStepNumber, color = MaterialTheme.colorScheme.primary)
            Text(
                " von ${r.steps.size}",
                Modifier.padding(bottom = Spacing.sm),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        HorizontalPager(pager, Modifier.weight(1f).fillMaxWidth(), verticalAlignment = Alignment.Top) { page ->
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(Spacing.lg).widthIn(max = Sizes.contentMaxWidth),
            ) {
                Text(r.steps[page], style = MaterialTheme.typography.cookStep)
            }
        }
        BottomButtons(Modifier.padding(bottom = Spacing.xs)) {
            // On step 1 there is nothing to go back to: leave the slot empty instead of a low-contrast disabled button.
            if (pager.currentPage > 0) {
                Button(
                    onClick = { scope.launch { pager.animateScrollToPage(pager.currentPage - 1) } },
                    modifier = Modifier.weight(1f).height(Sizes.cookButtonHeight),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                    ),
                ) { Text("Zurück", style = MaterialTheme.typography.titleMedium) }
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
            ) { Text(if (last) "Fertig" else "Weiter", style = MaterialTheme.typography.titleMedium) }
        }
    }
}

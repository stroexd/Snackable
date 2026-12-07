package app.snackable.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.snackable.R
import app.snackable.SearchTarget
import app.snackable.SnackableViewModel
import app.snackable.instagramTag
import app.snackable.openInCustomTab
import app.snackable.placeholderSavePendingIntent
import app.snackable.searchUrl
import app.snackable.ui.theme.Pill
import app.snackable.ui.theme.Sizes
import app.snackable.ui.theme.Spacing

/** Left column in landscape (DESIGN.md §4.7): search field, three buttons and the Instagram note. */
private val LeftColumn = 400.dp

/** "Entdecken" (§4.7): a term, three platform buttons that open the search in a Custom Tab, and a short "So geht's". */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DiscoverScreen(vm: SnackableViewModel) {
    val wide = isShortScreen()
    Scaffold(
        contentWindowInsets = SafeBars,
        topBar = {
            TopAppBar(
                title = { Text("Entdecken", Modifier.semantics { heading() }) },
                navigationIcon = { IconButton(onClick = vm::back) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Zurück") } },
            )
        },
    ) { padding ->
        val body = Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding).imePadding()
            .verticalScroll(rememberScrollState()).padding(start = Spacing.md, end = Spacing.md, top = Spacing.xs)
        if (wide) {
            Row(body, horizontalArrangement = Arrangement.spacedBy(Spacing.lg)) {
                Column(Modifier.width(LeftColumn)) { SearchPart(vm) }
                Column(Modifier.weight(1f).widthIn(max = Sizes.contentMaxWidth)) { HowItWorks(Modifier) }
            }
        } else {
            Column(body) {
                SearchPart(vm)
                HowItWorks(Modifier.padding(top = Spacing.xl))
            }
        }
    }
}

@Composable
private fun SearchPart(vm: SnackableViewModel) {
    val context = LocalContext.current
    val term = vm.discoverQuery
    val tag = instagramTag(term)
    val enabled = searchUrl(SearchTarget.YOUTUBE, term) != null
    OutlinedTextField(
        value = term,
        onValueChange = { vm.discoverQuery = it },
        modifier = Modifier.fillMaxWidth(),
        label = { Text("Suchbegriff") },
        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
        trailingIcon = if (term.isNotEmpty()) {
            { IconButton(onClick = { vm.discoverQuery = "" }) { Icon(Icons.Filled.Close, "Suchbegriff löschen") } }
        } else null,
        singleLine = true,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done), // Done only closes the keyboard
        shape = Pill,
        colors = snackFieldColors(),
    )
    Column(Modifier.padding(top = Spacing.md), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        // Three equal targets: no filled button (a filled one would favour a platform), see DESIGN.md §4.7 / §7.
        listOf(
            SearchTarget.YOUTUBE to "Auf YouTube suchen",
            SearchTarget.TIKTOK to "Auf TikTok suchen",
            SearchTarget.INSTAGRAM to "Auf Instagram suchen",
        ).forEach { (target, label) ->
            FilledTonalButton(
                onClick = {
                    searchUrl(target, term)?.let { url ->
                        // TODO(Sprint 7 Integration): the one place that needs CODE-A's saveRecipePendingIntent(context).
                        val save = placeholderSavePendingIntent(context)
                        val _ = runCatching { openInCustomTab(context, url, save) }
                    }
                },
                enabled = enabled,
                modifier = Modifier.fillMaxWidth().heightIn(min = Sizes.buttonHeight),
                colors = ButtonDefaults.filledTonalButtonColors(disabledContentColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f)),
            ) { Text(label) }
        }
    }
    if (enabled) {
        Text(
            "Instagram sucht nach #$tag und braucht eine Anmeldung.",
            Modifier.padding(start = Spacing.xxs, top = Spacing.xs),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun HowItWorks(modifier: Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
        Text("So geht’s", style = MaterialTheme.typography.titleLarge, modifier = Modifier.semantics { heading() })
        Step(1, buildAnnotatedString { append("Wähle eine Plattform. Die Suche öffnet sich im Browser – scroll durch die Videos wie gewohnt.") })
        Step(
            2,
            buildAnnotatedString {
                append("Gefällt dir ein Rezept, tippe oben auf ")
                appendInlineContent("save", "Lesezeichen-Symbol")
                append(" „Rezept speichern“. Du kannst sofort weiterscrollen.")
            },
        )
        Step(
            3,
            buildAnnotatedString {
                append("Snackable lädt das Rezept im Hintergrund. Mit ")
                appendInlineContent("close", "Schließen-Symbol")
                append(" kommst du zurück – deine Videos stehen in der Bibliothek.")
            },
        )
    }
}

/** Same building block as the recipe's preparation steps; one node for TalkBack ("1, Wähle …"). Inline icons are 20 dp, in onSurface. */
@Composable
private fun Step(number: Int, text: androidx.compose.ui.text.AnnotatedString) {
    val icon = Placeholder(20.sp, 20.sp, PlaceholderVerticalAlign.TextCenter)
    val inline = mapOf(
        "save" to InlineTextContent(icon) { alt -> Icon(painterResource(R.drawable.ic_save_recipe), alt, tint = MaterialTheme.colorScheme.onSurface) },
        "close" to InlineTextContent(icon) { alt -> Icon(Icons.Filled.Close, alt, tint = MaterialTheme.colorScheme.onSurface) },
    )
    Row(Modifier.semantics(mergeDescendants = true) {}) {
        Text("$number", Modifier.width(Spacing.xl), style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
        Text(text, style = MaterialTheme.typography.bodyLarge, inlineContent = inline)
    }
}

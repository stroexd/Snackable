package app.snackable.ui

import android.content.ActivityNotFoundException
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import app.snackable.SnackableViewModel
import app.snackable.data.Recipe
import app.snackable.ui.theme.Sizes
import app.snackable.ui.theme.Spacing
import app.snackable.ui.theme.cookStep
import app.snackable.ui.theme.cookStepNumber
import app.snackable.ui.theme.snack
import java.io.File
import kotlinx.coroutines.launch

@Composable
fun CookScreen(r: Recipe, vm: SnackableViewModel) {
    val view = LocalView.current
    DisposableEffect(view) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }
    var finished by rememberSaveable { mutableStateOf(false) }
    // Landscape: a phone is only ~320 dp tall, so progress moves into a left column and the text gets the full height.
    val compact = isShortScreen()
    Column(Modifier.fillMaxSize().background(MaterialTheme.snack.cook).windowInsetsPadding(SafeBars)) {
        if (finished || !compact) {
            Row(Modifier.fillMaxWidth().padding(end = Spacing.lg), verticalAlignment = Alignment.CenterVertically) {
                CloseButton(vm)
                Text(r.title, Modifier.weight(1f), style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        if (finished) CookDone(r, vm, compact, Modifier.weight(1f))
        else CookSteps(r, vm, compact, onFinish = { finished = true }, Modifier.weight(1f))
    }
}

@Composable
private fun CloseButton(vm: SnackableViewModel) =
    IconButton(onClick = vm::back, Modifier.padding(start = Spacing.xxs)) { Icon(Icons.Filled.Close, "Schließen") }

/** One pager page: a whole step or one part of it. [start] is where the part begins in the step. */
private class CookPage(val step: Int, val part: Int, val parts: Int, val text: String, val start: Int)

/** Steps that fit whole stay whole; the others are split (DESIGN.md §4.4.5). A split step loses the room of the "Teil" line. */
private fun cookPages(steps: List<String>, fitsWhole: (String) -> Boolean, fitsPart: (String) -> Boolean): List<CookPage> =
    steps.flatMapIndexed { i, step ->
        val texts = if (fitsWhole(step.trim())) listOf(step.trim()) else stepPages(step, fitsPart)
        var from = 0
        texts.mapIndexed { k, text ->
            val start = step.indexOf(text, from).coerceAtLeast(0).also { from = it + text.length }
            CookPage(i, k + 1, texts.size, text, start)
        }
    }

/**
 * The step pages. The step text never scrolls: each page takes the largest size from 30 down to 24 sp that fits,
 * and a step that does not fit at 24 sp is split over several pages. The split is measured against the room the text
 * really gets, so everything with a height here is fixed (numeral row, buttons) and the pager takes the rest.
 */
@Composable
private fun CookSteps(r: Recipe, vm: SnackableViewModel, compact: Boolean, onFinish: () -> Unit, modifier: Modifier) {
    val scope = rememberCoroutineScope()
    val measurer = rememberTextMeasurer()
    val type = MaterialTheme.typography
    val stepStyle = type.cookStep.copy(color = MaterialTheme.colorScheme.onSurface)
    val numberStyle = type.cookStepNumber.copy(color = MaterialTheme.colorScheme.primary)
    val progressStyle = type.titleLarge.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
    // Rotation or a new font size re-splits the steps; this keeps the reader on the part with the same first sentence.
    var anchorStep by rememberSaveable { mutableIntStateOf(0) }
    var anchorAt by rememberSaveable { mutableIntStateOf(0) }

    BoxWithConstraints(modifier.fillMaxWidth()) {
        val density = LocalDensity.current
        val progressLine = measurer.measure("Teil", progressStyle).size.height
        val footer = with(density) { (Sizes.cookButtonHeight + Spacing.sm * 2 + Spacing.xs).roundToPx() }
        val gutter = with(density) { Spacing.lg.roundToPx() }
        val maxText = with(density) { Sizes.contentMaxWidth.roundToPx() }
        // Portrait: numeral row on top, the "Teil" line sits at the top of the page. Landscape: both in the left column.
        val numberRow = if (compact) 0 else with(density) { Spacing.md.roundToPx() } +
            maxOf(measurer.measure("0", numberStyle).size.height, progressLine + with(density) { Spacing.sm.roundToPx() })
        val textWidth: Int
        val textHeight: Int
        if (compact) {
            textWidth = minOf(constraints.maxWidth - with(density) { Sizes.cookRail.roundToPx() } - gutter, maxText)
            textHeight = constraints.maxHeight - footer - gutter
        } else {
            textWidth = minOf(constraints.maxWidth - 2 * gutter, maxText)
            textHeight = constraints.maxHeight - numberRow - footer - 2 * gutter
        }
        val partLine = if (compact) 0 else progressLine
        val pages = remember(r.steps, measurer, stepStyle, textWidth, textHeight, partLine) {
            val smallest = stepStyle.copy(fontSize = Sizes.cookStepMin)
            fun fits(height: Int) = { text: String ->
                !measurer.measure(text, smallest, constraints = Constraints(maxWidth = textWidth.coerceAtLeast(0), maxHeight = height.coerceAtLeast(0))).hasVisualOverflow
            }
            cookPages(r.steps, fits(textHeight), fits(textHeight - partLine))
        }
        val pager = rememberPagerState { pages.size }
        LaunchedEffect(pages) {
            val target = pages.indexOfLast { it.step == anchorStep && it.start <= anchorAt }
            if (target >= 0 && target != pager.currentPage) pager.scrollToPage(target)
            snapshotFlow { pager.currentPage }.collect { i -> pages.getOrNull(i)?.let { anchorStep = it.step; anchorAt = it.start } }
        }
        if (pages.isEmpty()) return@BoxWithConstraints
        // After a rotation the restored page can lie past the new, shorter list until the effect above has moved it.
        val current = pages[pager.currentPage.coerceAtMost(pages.lastIndex)]
        val stepNumber = "${current.step + 1}"
        val ofSteps = "von ${r.steps.size}"
        val partOf = if (current.parts > 1) "Teil ${current.part} von ${current.parts}" else null
        // TalkBack reads progress and text again after Weiter/Zurück: "Schritt 3 von 7, Teil 1 von 2".
        val progress = Modifier.clearAndSetSemantics {
            contentDescription = "Schritt $stepNumber $ofSteps" + (partOf?.let { ", $it" } ?: "")
            liveRegion = LiveRegionMode.Polite
        }
        // The numeral never wraps ("101 von 105" stays on one line); if it has to, it gets smaller.
        val numeral = @Composable { m: Modifier ->
            BasicText(stepNumber, m, style = numberStyle, maxLines = 1, autoSize = TextAutoSize.StepBased(maxFontSize = numberStyle.fontSize))
        }
        val stepText = @Composable { page: CookPage, m: Modifier ->
            BasicText(
                page.text,
                m.widthIn(max = Sizes.contentMaxWidth).semantics { liveRegion = LiveRegionMode.Polite },
                style = stepStyle,
                autoSize = TextAutoSize.StepBased(Sizes.cookStepMin, Sizes.cookStepMax, 0.25.sp),
            )
        }

        Column(Modifier.fillMaxSize()) {
            if (compact) {
                Row(Modifier.weight(1f)) {
                    Column(Modifier.width(Sizes.cookRail)) {
                        CloseButton(vm)
                        Column(Modifier.padding(horizontal = Spacing.lg).then(progress)) {
                            numeral(Modifier)
                            Text(ofSteps, style = progressStyle)
                            if (partOf != null) Text(partOf, style = progressStyle)
                        }
                    }
                    HorizontalPager(pager, Modifier.weight(1f).fillMaxHeight(), verticalAlignment = Alignment.Top) { i ->
                        stepText(pages[i], Modifier.padding(top = Spacing.lg, end = Spacing.lg))
                    }
                }
            } else {
                Row(
                    Modifier.padding(start = Spacing.lg, end = Spacing.lg, top = Spacing.md)
                        .height(with(density) { (numberRow - Spacing.md.roundToPx()).toDp() }).then(progress),
                    verticalAlignment = Alignment.Bottom,
                ) {
                    numeral(Modifier.weight(1f, fill = false))
                    Text(" $ofSteps", Modifier.padding(bottom = Spacing.sm), style = progressStyle, maxLines = 1, softWrap = false)
                }
                HorizontalPager(pager, Modifier.weight(1f).fillMaxWidth(), verticalAlignment = Alignment.Top) { i ->
                    val page = pages[i]
                    Column(Modifier.fillMaxSize().padding(horizontal = Spacing.lg)) {
                        // Directly under the numeral row; read out as part of the progress above.
                        if (page.parts > 1) {
                            Text("Teil ${page.part} von ${page.parts}", Modifier.clearAndSetSemantics {}, style = progressStyle, maxLines = 1, softWrap = false)
                        }
                        stepText(page, Modifier.padding(vertical = Spacing.lg))
                    }
                }
            }
            BottomButtons(Modifier.padding(bottom = Spacing.xs)) {
                // On the very first page there is nothing to go back to: leave the slot empty instead of a low-contrast disabled button.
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
                val last = pager.currentPage >= pages.lastIndex
                PrimaryButton(
                    onClick = { if (last) onFinish() else scope.launch { pager.animateScrollToPage(pager.currentPage + 1) } },
                    modifier = Modifier.weight(1f).height(Sizes.cookButtonHeight),
                ) { Text(if (last) "Fertig" else "Weiter", style = MaterialTheme.typography.titleMedium) }
            }
        }
    }
}

/**
 * Last page of cook mode. The food is on the table right now, so this is the moment to ask for a photo of it:
 * one tap to the camera, the picture becomes the recipe's sticker everywhere. Skipping is just as easy.
 */
@Composable
fun CookDone(r: Recipe, vm: SnackableViewModel, compact: Boolean, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var saved by rememberSaveable { mutableStateOf(false) }
    var failed by rememberSaveable { mutableStateOf(false) }
    // Built on tap, not during composition: the camera app writes the full-size photo here.
    fun shotUri(): Uri {
        val file = File(context.cacheDir, "camera/shot.jpg").apply { parentFile!!.mkdirs() }
        return FileProvider.getUriForFile(context, "${context.packageName}.photos", file)
    }
    fun use(uri: Uri, then: () -> Unit = {}) = scope.launch {
        val ok = vm.setOwnPhoto(r.id, uri)
        then()
        failed = !ok
        if (ok) saved = true
    }
    // The camera original (several MB, with location) is only needed until the sticker is made from it.
    fun dropShot() = File(context.cacheDir, "camera").listFiles()?.forEach { it.delete() }
    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri -> if (uri != null) use(uri) }
    fun pickFromGallery() = gallery.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok -> if (ok) use(shotUri(), ::dropShot) else dropShot() }
    fun takePhoto() = try {
        camera.launch(shotUri())
    } catch (_: ActivityNotFoundException) {
        pickFromGallery() // no camera app (tablet, work profile): the gallery still works
    }

    val stickerSize = if (compact) 120.dp else 200.dp
    Column(modifier.fillMaxWidth()) {
        Box(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(Spacing.lg),
            contentAlignment = Alignment.Center,
        ) {
            val sticker = @Composable {
                if (saved) PhotoSticker(thumbFile(context.filesDir, r.id), null, stickerSize, tilt = -6f)
                else PhotoSlot(stickerSize)
            }
            val text = @Composable { align: Alignment.Horizontal ->
                Column(Modifier.widthIn(max = Sizes.contentMaxWidth), horizontalAlignment = align) {
                    Text(
                        "Guten Appetit!",
                        Modifier.semantics { heading() },
                        style = MaterialTheme.typography.headlineMedium,
                    )
                    Text(
                        when {
                            failed -> "Das Foto konnte nicht gelesen werden."
                            saved -> "Dein Foto ist jetzt das Bild dieses Rezepts."
                            else -> "Wie ist es geworden? Ein Foto von deinem Teller wird das Bild dieses Rezepts."
                        },
                        Modifier.padding(top = Spacing.xs),
                        style = MaterialTheme.typography.bodyLarge,
                        color = if (failed) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = if (align == Alignment.CenterHorizontally) TextAlign.Center else TextAlign.Start,
                    )
                    TextButton(onClick = ::pickFromGallery) { Text(if (saved) "Anderes aus der Galerie" else "Aus der Galerie wählen") }
                }
            }
            // Landscape is only ~320 dp tall: sticker beside the text instead of above it.
            if (compact) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.xl)) {
                    sticker()
                    text(Alignment.Start)
                }
            } else {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.xl)) {
                    sticker()
                    text(Alignment.CenterHorizontally)
                }
            }
        }
        BottomButtons(Modifier.padding(bottom = Spacing.xs)) {
            val quiet = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                contentColor = MaterialTheme.colorScheme.onSurface,
            )
            val tall = Modifier.weight(1f).height(Sizes.cookButtonHeight)
            // Same places as Zurück/Weiter: left quiet, right primary. Before the photo the camera leads, after it "Fertig".
            if (saved) {
                Button(onClick = ::takePhoto, tall, colors = quiet) { CameraLabel("Neues Foto") }
                PrimaryButton(onClick = vm::back, tall) { Text("Fertig", style = MaterialTheme.typography.titleMedium) }
            } else {
                Button(onClick = vm::back, tall, colors = quiet) { Text("Fertig", style = MaterialTheme.typography.titleMedium) }
                PrimaryButton(onClick = ::takePhoto, tall) { CameraLabel("Foto machen") }
            }
        }
    }
}

@Composable
private fun CameraLabel(text: String) {
    Icon(CameraIcon, contentDescription = null, Modifier.size(24.dp))
    Text(text, Modifier.padding(start = Spacing.xs), style = MaterialTheme.typography.titleMedium)
}

/** The empty sticker spot: a dashed circle with a camera, waiting for the photo. */
@Composable
private fun PhotoSlot(size: Dp) {
    val line = MaterialTheme.colorScheme.outline
    Box(Modifier.size(size).rotate(-6f), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val w = 2.5.dp.toPx()
            drawCircle(
                line, radius = this.size.minDimension / 2 - w,
                style = Stroke(w, pathEffect = PathEffect.dashPathEffect(floatArrayOf(10.dp.toPx(), 8.dp.toPx()))),
            )
        }
        Icon(CameraIcon, contentDescription = null, Modifier.size(size / 4), tint = line)
    }
}

/** Material "photo_camera" (Apache 2.0); the core icon set has no camera and the extended set is ~10 MB. */
private val CameraIcon: ImageVector by lazy {
    ImageVector.Builder("PhotoCamera", 24.dp, 24.dp, 24f, 24f).addPath(
        addPathNodes(
            "M12,15.2a3.2,3.2 0,1 0,0 -6.4a3.2,3.2 0,1 0,0 6.4z" +
                "M9,2L7.17,4H4c-1.1,0 -2,0.9 -2,2v12c0,1.1 0.9,2 2,2h16c1.1,0 2,-0.9 2,-2V6c0,-1.1 -0.9,-2 -2,-2h-3.17L15,2H9z" +
                "M12,17c-2.76,0 -5,-2.24 -5,-5s2.24,-5 5,-5 5,2.24 5,5 -2.24,5 -5,5z",
        ),
        fill = SolidColor(androidx.compose.ui.graphics.Color.Black),
    ).build()
}

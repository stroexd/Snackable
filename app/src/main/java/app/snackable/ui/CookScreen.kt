package app.snackable.ui

import android.content.ActivityNotFoundException
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import app.snackable.ui.theme.cookStepNumberCompact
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
    val pager = rememberPagerState { r.steps.size }
    val scope = rememberCoroutineScope()
    val last = pager.currentPage == r.steps.lastIndex
    var finished by rememberSaveable { mutableStateOf(false) }

    // Landscape: a phone is only ~320 dp tall, so the numeral steps down a size to leave room for the step text.
    val compact = isShortScreen()
    Column(Modifier.fillMaxSize().background(MaterialTheme.snack.cook).windowInsetsPadding(SafeBars)) {
        Row(Modifier.fillMaxWidth().padding(end = Spacing.lg), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = vm::back, Modifier.padding(start = Spacing.xxs)) { Icon(Icons.Filled.Close, "Schließen") }
            Text(r.title, Modifier.weight(1f), style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (finished) {
            CookDone(r, vm, compact, Modifier.weight(1f))
            return@Column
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
                    if (last) finished = true else {
                        scope.launch { pager.animateScrollToPage(pager.currentPage + 1) }
                    }
                },
                modifier = Modifier.weight(1f).height(Sizes.cookButtonHeight),
            ) { Text(if (last) "Fertig" else "Weiter", style = MaterialTheme.typography.titleMedium) }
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
                Button(onClick = vm::back, tall) { Text("Fertig", style = MaterialTheme.typography.titleMedium) }
            } else {
                Button(onClick = vm::back, tall, colors = quiet) { Text("Fertig", style = MaterialTheme.typography.titleMedium) }
                Button(onClick = ::takePhoto, tall) { CameraLabel("Foto machen") }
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

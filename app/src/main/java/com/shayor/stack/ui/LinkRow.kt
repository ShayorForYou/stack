package com.shayor.stack.ui

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.shayor.stack.data.Package
import com.shayor.stack.data.PackageKind
import com.shayor.stack.data.linkTo
import com.shayor.stack.ui.kit.*
import kotlinx.coroutines.delay

/**
 * One package in a list. Tapping it opens the row in place: it lifts off the page, the others step back, and the
 * line to paste into a project appears together with the link.
 */
@Composable
fun PackageRow(kind: PackageKind, item: Package, open: Boolean, dimmed: Boolean, modifier: Modifier = Modifier, toggle: () -> Unit) {
    val lift = animateFloatAsState(if (open) 1f else 0f, Motion.soft(), label = "lift")
    val fade = animateFloatAsState(if (dimmed) 0.5f else 1f, tween(280), label = "fade")
    val view = remember { BringIntoViewRequester() }
    var size by remember { mutableStateOf(IntSize.Zero) }
    val room = with(LocalDensity.current) { 170.dp.toPx() }
    LaunchedEffect(open) {
        // Make room for the opened row right away instead of chasing it while it grows.
        if (open) view.bringIntoView(Rect(0f, 0f, size.width.toFloat(), size.height + room))
    }
    Box(modifier.bringIntoViewRequester(view).onSizeChanged { size = it }.graphicsLayer { alpha = fade.value }) {
        Box(Modifier.matchParentSize().outerShadow(Shapes.Tile, lift))
        Column(Modifier.fillMaxWidth().glass(Shapes.Tile, 0.9f)) {
            Row(
                Modifier.fillMaxWidth().pressable(Shapes.Tile, if (open) "Close" else "Show link", depth = 0.98f, onClick = toggle)
                    .semantics { stateDescription = if (open) "Expanded" else "Collapsed" }
                    .height(44.dp).padding(start = 14.dp, end = 11.dp),
                Arrangement.spacedBy(9.dp), Alignment.CenterVertically,
            ) {
                Label(if (kind == PackageKind.Maven) item.name.substringAfter(':') else item.name, Modifier.weight(1f))
                if (item.version != null) Label(item.version, style = Type.Meta.copy(fontSize = Type.Body.fontSize * 0.92f), color = Tone.GoldText)
                Glyph(Line.Down, Modifier.graphicsLayer { rotationZ = 180f * lift.value }, 13.dp, Tone.Faint)
            }
            Unfold(open) { Details(kind, item) }
        }
    }
}

private const val SNIPPET = 1
private const val LINK = 2

@Composable
private fun Unfolding.Details(kind: PackageKind, item: Package) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val link = remember(kind, item) { linkTo(kind, item) }
    var copied by remember { mutableIntStateOf(0) }
    LaunchedEffect(copied) {
        if (copied != 0) {
            delay(1700)
            copied = 0
        }
    }
    fun copy(what: Int, text: String) {
        context.copy(text)
        haptics.performHapticFeedback(HapticFeedbackType.Confirm)
        copied = what
    }
    Column(Modifier.fillMaxWidth().padding(start = 10.dp, end = 10.dp, bottom = 9.dp), Arrangement.spacedBy(3.dp)) {
        Row(
            Modifier.arrive(0).fillMaxWidth().pressable(Shapes.Snippet, "Copy") { copy(SNIPPET, link.snippet) }
                .semantics(mergeDescendants = true) { if (copied == SNIPPET) stateDescription = "Copied" }
                .height(40.dp).pillBackground(Shapes.Snippet) { Tone.Hair }.padding(start = 12.dp, end = 11.dp),
            Arrangement.spacedBy(8.dp), Alignment.CenterVertically,
        ) {
            Label(link.snippet, Modifier.weight(1f), Type.Meta, Tone.Muted)
            Tick(copied == SNIPPET, Line.Copy)
        }
        val url = link.url
        if (url != null) Row(Modifier.arrive(1), Arrangement.spacedBy(8.dp)) {
            LinkButton(if (copied == LINK) "Copied" else "Copy link", Modifier.weight(1f), { Tick(copied == LINK, Line.Copy) }) { copy(LINK, url) }
            LinkButton(url.toUri().host.orEmpty().removePrefix("www."), Modifier.weight(1f), { Glyph(Line.Open, size = 14.dp) }, "Open in the browser") { context.browse(url) }
        } else Label(
            if (kind == PackageKind.Dart) "Comes with the Flutter SDK, so it has no page on pub.dev" else "Unity assemblies have no page of their own",
            Modifier.arrive(1).padding(horizontal = 4.dp, vertical = 6.dp), Type.Meta, Tone.Muted, maxLines = 2,
        )
    }
}

/** The touch target is taller than the visible pill. */
@Composable
private fun LinkButton(text: String, modifier: Modifier, icon: @Composable () -> Unit, action: String? = null, onClick: () -> Unit) {
    Box(modifier.pressable(Shapes.Pill, action, depth = 0.94f, onClick = onClick).height(44.dp), Alignment.Center) {
        Row(
            Modifier.fillMaxWidth().height(34.dp).tile(Shapes.Pill, lift = 6.dp).padding(horizontal = 12.dp),
            Arrangement.spacedBy(7.dp, Alignment.CenterHorizontally), Alignment.CenterVertically,
        ) {
            icon()
            Box(Modifier.semantics { liveRegion = LiveRegionMode.Polite }) { RollingLabel(text, Type.Meta.copy(fontSize = Type.Body.fontSize * 0.88f)) }
        }
    }
}

/** An icon that turns into a tick for as long as [done]. */
@Composable
internal fun Tick(done: Boolean, icon: String) {
    AnimatedContent(done, transitionSpec = {
        (scaleIn(Motion.lively(), 0.4f) + fadeIn(tween(160))) togetherWith (scaleOut(tween(140), 0.4f) + fadeOut(tween(120)))
    }, contentAlignment = Alignment.Center, label = "tick") {
        Glyph(if (it) Line.Check else icon, size = 14.dp, color = if (it) Tone.GoldText else Tone.Ink, weight = if (it) 1.6.dp else 1.25.dp)
    }
}

private fun Context.copy(text: String) =
    getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText("Stack", text))

private fun Context.browse(url: String) {
    try {
        startActivity(Intent(Intent.ACTION_VIEW, url.toUri()).addCategory(Intent.CATEGORY_BROWSABLE))
    } catch (_: ActivityNotFoundException) {
        copy(url) // no browser at all: the link on the clipboard is the next best thing
    }
}

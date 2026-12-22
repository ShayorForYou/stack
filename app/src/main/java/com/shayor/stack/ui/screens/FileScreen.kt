package com.shayor.stack.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.shayor.stack.Opening
import com.shayor.stack.ui.kit.*

/** Shown while an APK file is being read, and when that fails. On success the app's own page takes its place. */
@Composable
fun FileScreen(opening: Opening?, choose: () -> Unit, back: () -> Unit) {
    val intro = rememberIntro()
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        TopBar("Open an APK", back, Modifier.enter(intro, 0))
        AnimatedContent(opening, Modifier.fillMaxSize(), transitionSpec = {
            (fadeIn(tween(300, 80)) + scaleIn(tween(420, easing = Motion.Out), 0.94f)) togetherWith fadeOut(tween(160))
        }, contentKey = { it is Opening.Failed }, contentAlignment = Alignment.Center, label = "file") { now ->
            Column(
                Modifier.fillMaxSize().padding(horizontal = 32.dp).padding(bottom = 60.dp).semantics(mergeDescendants = now !is Opening.Failed) { liveRegion = LiveRegionMode.Polite },
                Arrangement.Center, Alignment.CenterHorizontally,
            ) {
                if (now is Opening.Failed) {
                    Box(Modifier.size(68.dp).tile(Shapes.Card), Alignment.Center) { Glyph(Line.File, size = 26.dp) }
                    Label(now.error.title, Modifier.padding(top = 18.dp), Type.Title)
                    Label(now.error.note, Modifier.padding(top = 5.dp), Type.Meta, Tone.Muted, TextAlign.Center, 2)
                    Row(
                        Modifier.padding(top = 20.dp).pressable(Shapes.Pill, onClick = choose).height(44.dp).tile(Shapes.Pill).padding(horizontal = 22.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) { Label("Choose another file") }
                } else {
                    Box(contentAlignment = Alignment.Center) {
                        Orbit()
                        Box(Modifier.size(68.dp).tile(Shapes.Card), Alignment.Center) { ScanGlyph(true, size = 28.dp) }
                    }
                    Label((now as? Opening.Reading)?.name ?: "Reading", Modifier.padding(top = 20.dp), Type.Title, align = TextAlign.Center, maxLines = 2)
                    Label("Taking it apart", Modifier.padding(top = 5.dp), Type.Meta, Tone.Muted)
                }
            }
        }
    }
}

/** Two arcs circling at different speeds, in the two colours of the light. */
@Composable
private fun Orbit() {
    val spin = rememberInfiniteTransition(label = "orbit")
    val turn by spin.animateFloat(0f, 360f, infiniteRepeatable(tween(2600, easing = LinearEasing), RepeatMode.Restart), label = "turn")
    val breath by spin.animateFloat(40f, 110f, infiniteRepeatable(tween(1300, easing = Motion.InOut), RepeatMode.Reverse), label = "breath")
    Canvas(Modifier.size(150.dp)) {
        val inset = 4.dp.toPx()
        val stroke = Stroke(3.dp.toPx(), cap = StrokeCap.Round)
        val box = Size(size.width - inset * 2, size.height - inset * 2)
        drawCircle(Tone.Track, box.width / 2, style = Stroke(1.dp.toPx()))
        drawArc(Tone.Blue, turn, breath, false, Offset(inset, inset), box, style = stroke)
        drawArc(Tone.GoldLine, turn + 180f, 150f - breath, false, Offset(inset, inset), box, style = stroke)
    }
}

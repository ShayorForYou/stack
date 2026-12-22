package com.shayor.stack.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.shayor.stack.data.AppUpdate
import com.shayor.stack.data.Change
import com.shayor.stack.data.ChangeKind
import com.shayor.stack.ui.kit.*
import kotlin.math.abs

/** One update of an app. The row opens in place to list what came, went and moved to another version. */
@Composable
fun UpdateRow(
    update: AppUpdate, open: Boolean, title: String, modifier: Modifier = Modifier,
    openTech: (String) -> Unit, toggle: () -> Unit, tile: @Composable () -> Unit,
) {
    val turn = animateFloatAsState(if (open) 180f else 0f, Motion.soft(), label = "turn")
    Column(modifier.fillMaxWidth().glass(Shapes.Row, 0.9f)) {
        Row(
            Modifier.fillMaxWidth().pressable(Shapes.Row, if (open) "Close" else "Show changes", depth = 0.98f, onClick = toggle)
                .semantics { stateDescription = if (open) "Expanded" else "Collapsed" }.height(62.dp).padding(start = 12.dp, end = 14.dp),
            Arrangement.spacedBy(12.dp), Alignment.CenterVertically,
        ) {
            tile()
            Column(Modifier.weight(1f), Arrangement.spacedBy(2.dp)) {
                Label(title, style = Type.Body)
                Label(listOf(versions(update.from, update.to), ago(update.at)).filter { it.isNotEmpty() }.joinToString("  ·  "), style = Type.Meta, color = Tone.Muted)
            }
            Column(horizontalAlignment = Alignment.End) {
                // Without a change to its libraries, the size is all there is to say about an update.
                val count = update.changes.size
                Label(if (count > 0) "$count" else signed(update.growth), style = Type.Title)
                Label(if (count == 0) "size" else if (count == 1) "change" else "changes", style = Type.Meta, color = Tone.Muted)
            }
            Glyph(Line.Down, Modifier.graphicsLayer { rotationZ = turn.value }, 14.dp, Tone.Muted)
        }
        Unfold(open) { Box(Modifier.arrive(0)) { Changes(update, openTech) } }
    }
}

private const val FEW = 8

@Composable
private fun Changes(update: AppUpdate, openTech: (String) -> Unit) {
    var all by remember { mutableStateOf(false) }
    val shown = if (all) update.changes else update.changes.take(FEW)
    Column(Modifier.fillMaxWidth().padding(start = 8.dp, end = 8.dp, bottom = 10.dp)) {
        GoldChip(growth(update.growth), Modifier.padding(start = 8.dp, bottom = 6.dp))
        if (update.changes.isEmpty()) Label("Same libraries as before", Modifier.padding(horizontal = 8.dp, vertical = 5.dp), Type.Meta, Tone.Muted)
        shown.forEach { ChangeLine(it, openTech) }
        if (shown.size < update.changes.size) Box(Modifier.pressable(Shapes.Tile) { all = true }.height(40.dp).padding(horizontal = 8.dp), Alignment.CenterStart) {
            Label("Show ${update.changes.size - FEW} more", style = Type.Meta, color = Tone.BlueText)
        }
    }
}

@Composable
private fun ChangeLine(change: Change, openTech: (String) -> Unit) {
    val word = when (change.kind) {
        ChangeKind.Added -> "Added"
        ChangeKind.Updated -> if (change.stepsBack) "Moved back" else "Updated"
        ChangeKind.Removed -> "Removed"
    }
    val tap = change.tech?.let { id -> Modifier.pressable(Shapes.Tile, "Show library", depth = 0.97f) { openTech(id) } } ?: Modifier
    Row(
        tap.fillMaxWidth().semantics(mergeDescendants = true) { }.height(if (change.tech == null) 32.dp else 40.dp).padding(horizontal = 8.dp),
        Arrangement.spacedBy(9.dp), Alignment.CenterVertically,
    ) {
        val (icon, ink) = when (change.kind) {
            ChangeKind.Added -> Line.Plus to Tone.BlueText
            ChangeKind.Updated -> (if (change.stepsBack) Line.DownArrow else Line.Up) to Tone.GoldText
            ChangeKind.Removed -> Line.Minus to Tone.Faint
        }
        Box(Modifier.size(18.dp).semantics { contentDescription = word }, Alignment.Center) { Glyph(icon, size = 13.dp, color = ink, weight = 1.5.dp) }
        Label(change.name, Modifier.weight(1f), Type.Meta.copy(fontSize = Type.Body.fontSize * 0.94f), if (change.kind == ChangeKind.Removed) Tone.Muted else Tone.Ink)
        Label(versions(change.from, change.to), Modifier.widthIn(max = 150.dp), Type.Meta, Tone.Muted)
    }
}

/** "1.0 → 1.1", or just the one there is. */
internal fun versions(from: String?, to: String?): String {
    val a = from.orEmpty().substringBefore(' ')
    val b = to.orEmpty().substringBefore(' ')
    return if (a.isEmpty() || b.isEmpty() || a == b) b.ifEmpty { a } else "$a → $b"
}

private fun signed(delta: Long) = when {
    abs(delta) < 1024 -> "Same"
    delta > 0 -> "+${bytes(delta)}"
    else -> "−${bytes(-delta)}"
}

internal fun growth(delta: Long) = when {
    abs(delta) < 1024 -> "Same size"
    delta > 0 -> "${bytes(delta)} larger"
    else -> "${bytes(-delta)} smaller"
}

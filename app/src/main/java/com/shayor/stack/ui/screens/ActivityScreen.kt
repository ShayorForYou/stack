package com.shayor.stack.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.shayor.stack.StackState
import com.shayor.stack.data.Bucket
import com.shayor.stack.data.Span
import com.shayor.stack.data.Timeline
import com.shayor.stack.ui.Screen
import com.shayor.stack.ui.TechRow
import com.shayor.stack.ui.kit.*
import kotlin.math.roundToInt

private fun List<Bucket>.lastBusy() = indexOfLast { it.total > 0 }.takeIf { it >= 0 } ?: lastIndex

@Composable
fun ActivityScreen(state: StackState, open: (Screen) -> Unit, back: () -> Unit) {
    val intro = rememberIntro()
    var span by rememberSaveable { mutableStateOf(Timeline.bestSpan(state.apps)) }
    val buckets = remember(state.apps, span) { Timeline.of(state.apps, span) }
    var selected by rememberSaveable { mutableIntStateOf(buckets.lastBusy()) }
    val total = buckets.sumOf { it.total }
    val cross = buckets.sumOf { it.cross }
    val apps = state.apps.size.coerceAtLeast(1)

    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        TopBar("App updates", back, Modifier.enter(intro, 0))
        Column(Modifier.fillMaxSize().fadeEdges(top = 10.dp).verticalScroll(rememberScrollState()).navigationBarsPadding().padding(bottom = 20.dp)) {
            Column(Modifier.fillMaxWidth().padding(top = 14.dp).enter(intro, 1), horizontalAlignment = Alignment.CenterHorizontally) {
                RollingNumber(total)
                GoldChip(if (total == 0) "No updates" else "${percentOf(cross, total)}% cross-platform")
            }
            TrendChart(buckets, selected, { selected = it }, Modifier.padding(top = 6.dp).enter(intro, 2))
            Row(
                Modifier.fillMaxWidth().padding(top = 10.dp).enter(intro, 3),
                Arrangement.spacedBy(18.dp, Alignment.CenterHorizontally),
            ) {
                Key("Native", buckets[selected].native, Tone.Blue)
                Key("Cross-platform", buckets[selected].cross, Tone.GoldLine)
            }
            Segmented(Span.entries.map { it.label }, span.ordinal, Modifier.padding(horizontal = 48.dp).padding(top = 18.dp).fillMaxWidth().enter(intro, 4)) {
                span = Span.entries[it]
                selected = Timeline.of(state.apps, span).lastBusy()
            }
            Spacer(Modifier.height(24.dp))
            TitledPanel(Modifier.padding(horizontal = 14.dp).enter(intro, 5), pill = { Pill("Frameworks") }) {
                Column(Modifier.padding(start = 12.dp, end = 12.dp, top = 28.dp, bottom = 12.dp), Arrangement.spacedBy(8.dp)) {
                    state.stats.frameworks.forEachIndexed { i, usage ->
                        TechRow(usage.tech, "${share(usage.apps.size, apps)} of your apps", usage.apps.size, Modifier.enter(intro, 6 + i)) {
                            open(Screen.Technology(usage.tech.id))
                        }
                    }
                }
            }
        }
    }
}

internal fun percentOf(part: Int, whole: Int) = (part * 100f / whole.coerceAtLeast(1)).roundToInt()

internal fun share(part: Int, whole: Int): String {
    val percent = percentOf(part, whole)
    return if (percent == 0 && part > 0) "Under 1%" else "$percent%"
}

@Composable
private fun Key(text: String, value: Int, color: Color) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(10.dp, 3.dp).pillBackground { color })
        Label(text, style = Type.Meta, color = Tone.Muted)
        RollingLabel("$value", Type.Meta)
    }
}

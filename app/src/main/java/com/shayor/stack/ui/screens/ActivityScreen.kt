package com.shayor.stack.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.shayor.stack.StackState
import com.shayor.stack.data.Bucket
import com.shayor.stack.data.Span
import com.shayor.stack.data.Timeline
import com.shayor.stack.ui.Screen
import com.shayor.stack.ui.TechRow
import com.shayor.stack.ui.UpdateRow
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

    val chart: @Composable ColumnScope.() -> Unit = {
        Column(Modifier.fillMaxWidth().padding(top = if (LocalWide.current) 0.dp else 14.dp).enter(intro, 1).semantics(mergeDescendants = true) { }, horizontalAlignment = Alignment.CenterHorizontally) {
            RollingNumber(total, Modifier.semantics { contentDescription = if (total == 1) "1 update" else "$total updates" })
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
    }
    val panels: @Composable ColumnScope.() -> Unit = {
        WhatChanged(state, open, Modifier.enter(intro, 5))
        Spacer(Modifier.height(18.dp))
        TitledPanel(Modifier.enter(intro, 6), pill = { Pill("Frameworks") }) {
            Column(Modifier.padding(start = 12.dp, end = 12.dp, top = 28.dp, bottom = 12.dp), Arrangement.spacedBy(8.dp)) {
                state.stats.frameworks.forEachIndexed { i, usage ->
                    TechRow(usage.tech, "${share(usage.apps.size, apps)} of your apps", usage.apps.size, Modifier.enter(intro, 7 + i)) {
                        open(Screen.Technology(usage.tech.id))
                    }
                }
            }
        }
    }
    val bar = @Composable { TopBar("App updates", back, Modifier.enter(intro, 0)) }
    if (LocalWide.current) TwoPanes(bar, chart) {
        Column(
            Modifier.fillMaxSize().fadeEdges(top = 8.dp).verticalScroll(rememberScrollState()).navigationBarsPadding().padding(top = 8.dp, bottom = 16.dp, end = 14.dp),
            content = panels,
        )
    } else Column(Modifier.fillMaxSize().statusBarsPadding()) {
        bar()
        Column(Modifier.fillMaxSize().fadeEdges(top = 10.dp).verticalScroll(rememberScrollState()).navigationBarsPadding().padding(bottom = 20.dp)) {
            chart()
            Column(Modifier.padding(horizontal = 14.dp).padding(top = 24.dp), content = panels)
        }
    }
}

private const val PAGE = 6

@Composable
private fun WhatChanged(state: StackState, open: (Screen) -> Unit, modifier: Modifier) {
    val history = remember(state.history, state.apps) {
        val installed = state.apps.mapTo(HashSet()) { it.pkg }
        state.history.filter { it.pkg in installed }
    }
    var shown by rememberSaveable { mutableIntStateOf(PAGE) }
    var opened by rememberSaveable { mutableStateOf<String?>(null) }
    TitledPanel(modifier, pill = { Pill("What changed", strong = if (history.isEmpty()) null else "${history.size}") }) {
        Column(Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, top = 28.dp, bottom = 12.dp), Arrangement.spacedBy(8.dp)) {
            if (history.isEmpty()) Label(
                "The next time an app updates, the libraries it gained, lost or upgraded are listed here.",
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), Type.Meta, Tone.Muted, TextAlign.Center, 3,
            )
            history.take(shown).forEach { update ->
                val id = "${update.pkg}@${update.at}"
                key(id) {
                    UpdateRow(update, opened == id, update.label, openTech = { open(Screen.Technology(it)) }, toggle = { opened = if (opened == id) null else id }) {
                        AppIcon(update.pkg)
                    }
                }
            }
            if (history.size > shown) Box(
                Modifier.fillMaxWidth().pressable(Shapes.Row) { shown += PAGE }.height(44.dp), Alignment.Center,
            ) { Label("Show more", style = Type.Meta, color = Tone.BlueText) }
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
    Row(Modifier.semantics(mergeDescendants = true) { }, Arrangement.spacedBy(6.dp), Alignment.CenterVertically) {
        Box(Modifier.size(10.dp, 3.dp).pillBackground { color })
        Label(text, style = Type.Meta, color = Tone.Muted)
        RollingLabel("$value", Type.Meta)
    }
}

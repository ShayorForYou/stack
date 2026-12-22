package com.shayor.stack.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.shayor.stack.StackState
import com.shayor.stack.data.AppReport
import com.shayor.stack.data.ExportFormat
import com.shayor.stack.data.Stats
import com.shayor.stack.data.Tech
import com.shayor.stack.data.Timeline
import com.shayor.stack.ui.AppRow
import com.shayor.stack.ui.Screen
import com.shayor.stack.ui.Tick
import com.shayor.stack.ui.kit.*
import com.shayor.stack.ui.shared
import kotlinx.coroutines.delay
import java.time.LocalDate

@Composable
fun HomeScreen(
    state: StackState, open: (Screen) -> Unit, rescan: () -> Unit, choose: () -> Unit, export: (Uri, ExportFormat, (Boolean) -> Unit) -> Unit,
) {
    val intro = rememberIntro()
    val recent = remember(state.apps) { state.apps.sortedByDescending { it.updated }.take(6) }
    val statusBar = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val search = { open(Screen.Apps(focusSearch = true)) }
    if (LocalWide.current) return TwoPanes(
        left = {
            Column(Modifier.padding(horizontal = 14.dp), Arrangement.spacedBy(16.dp)) {
                Hero(state, search, Modifier.enter(intro, 0))
                Actions(state.scanning, open, rescan, Modifier.enter(intro, 2))
                Tools(state.apps.isNotEmpty(), choose, export, Modifier.enter(intro, 3))
            }
        },
        right = {
            Column(Modifier.fillMaxSize().fadeEdges(top = 8.dp).verticalScroll(rememberScrollState()).navigationBarsPadding().padding(top = 8.dp, bottom = 16.dp, end = 14.dp)) {
                YourStack(state, recent, intro, open)
            }
        },
    )
    Column(
        Modifier.fillMaxSize().fadeEdges(top = statusBar + 4.dp).verticalScroll(rememberScrollState()).statusBarsPadding().navigationBarsPadding()
            .padding(horizontal = 14.dp).padding(top = 6.dp, bottom = 20.dp),
    ) {
        Hero(state, search, Modifier.enter(intro, 0))
        Spacer(Modifier.height(16.dp))
        Actions(state.scanning, open, rescan, Modifier.enter(intro, 2))
        Spacer(Modifier.height(16.dp))
        YourStack(state, recent, intro, open)
        Spacer(Modifier.height(16.dp))
        Tools(state.apps.isNotEmpty(), choose, export, Modifier.enter(intro, 11))
    }
}

@Composable
private fun YourStack(state: StackState, recent: List<AppReport>, intro: Intro, open: (Screen) -> Unit) {
    TitledPanel(Modifier.enter(intro, 4), pill = { Pill("Your stack") }) {
        Column(Modifier.padding(start = 12.dp, end = 12.dp, top = 28.dp, bottom = 12.dp), Arrangement.spacedBy(8.dp)) {
            Overview(state, intro, open)
            Spacer(Modifier.height(2.dp))
            recent.forEachIndexed { i, app ->
                key(app.pkg) { AppRow(app, Modifier.enter(intro, 7 + i)) { open(Screen.App(app.pkg)) } }
            }
            if (recent.isEmpty()) {
                if (state.scanning) repeat(4) { Placeholder(Modifier.enter(intro, 7 + it)) }
                else EmptyNote("No apps to show", "Install an app with a launcher icon and scan again.")
            }
        }
    }
}

/** Opening a file and exporting. The choice of format takes the place of the buttons instead of covering the page. */
@Composable
private fun Tools(ready: Boolean, choose: () -> Unit, export: (Uri, ExportFormat, (Boolean) -> Unit) -> Unit, modifier: Modifier) {
    var choosing by rememberSaveable { mutableStateOf(false) }
    var result by remember { mutableStateOf<Boolean?>(null) }
    LaunchedEffect(result) {
        if (result != null) {
            delay(2400)
            result = null
        }
    }
    val savers = ExportFormat.entries.associateWith { format ->
        rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(format.mime)) { uri ->
            if (uri != null) export(uri, format) { result = it }
        }
    }
    AnimatedContent(choosing, modifier.fillMaxWidth(), transitionSpec = {
        (fadeIn(tween(260, 60)) + scaleIn(tween(420, easing = Motion.Out), 0.94f)) togetherWith fadeOut(tween(120))
    }, label = "tools") { formats ->
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
            if (formats) {
                ExportFormat.entries.forEach { format ->
                    Tool(format.label, Modifier.weight(1f)) {
                        choosing = false
                        savers.getValue(format).launch("stack-${LocalDate.now()}.${format.extension}")
                    }
                }
                Box(
                    Modifier.size(46.dp).pressable(Shapes.Pill, depth = 0.9f) { choosing = false }.glass(Shapes.Pill).semantics { contentDescription = "Cancel export" },
                    Alignment.Center,
                ) { Glyph(Line.Close, size = 15.dp) }
            } else {
                Tool("Open an APK", Modifier.weight(1f), { Glyph(Line.File, size = 15.dp) }, onClick = choose)
                Tool(
                    when (result) {
                        true -> "Saved"
                        false -> "Not saved"
                        null -> "Export"
                    },
                    Modifier.weight(1f), { Tick(result == true, Line.Export) }, ready,
                ) { choosing = true }
            }
        }
    }
}

@Composable
private fun Tool(text: String, modifier: Modifier, icon: @Composable () -> Unit = {}, enabled: Boolean = true, onClick: () -> Unit) {
    Row(
        modifier.pressable(Shapes.Pill, enabled = enabled, onClick = onClick).semantics { liveRegion = LiveRegionMode.Polite }.height(46.dp).glass(Shapes.Pill),
        Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), Alignment.CenterVertically,
    ) {
        icon()
        RollingLabel(text, Type.Body.copy(fontSize = Type.Body.fontSize * 0.94f))
    }
}

@Composable
private fun Hero(state: StackState, search: () -> Unit, modifier: Modifier) {
    val progress = animateFloatAsState(state.progress, tween(500, easing = Motion.Out), label = "progress")
    val trace = animateFloatAsState(if (state.scanning && state.total > 0) 1f else 0f, tween(500, if (state.scanning) 0 else 500), label = "trace")
    Box(modifier) {
        Column(
            Modifier.padding(bottom = PILL / 2).fillMaxWidth().glass(Shapes.Panel).tracedBy(progress, trace, Shapes.Panel).padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
                val greeting = remember(Tone.dark) {
                    buildAnnotatedString {
                        append("Stack ")
                        withStyle(SpanStyle(color = Tone.Muted)) { append("What your\napps are made of") }
                    }
                }
                androidx.compose.foundation.text.BasicText(greeting, Modifier.weight(1f).padding(start = 2.dp).semantics { heading() }, style = Type.Body.copy(color = Tone.Ink))
                IconButton(Line.Search, "Search apps", onClick = search)
                ThemeButton()
                Mark(state.scanning)
            }
            Spacer(Modifier.height(20.dp))
            GoldChip(
                when {
                    state.scanning && state.total == 0 -> "Looking for apps"
                    state.scanning -> "${state.done} of ${state.total} read"
                    else -> "${state.stats.nativePercent}% native"
                },
            )
            Spacer(Modifier.height(4.dp))
            Column(Modifier.semantics(mergeDescendants = true) { }, horizontalAlignment = Alignment.CenterHorizontally) {
                RollingNumber(state.apps.size)
                Label(if (state.apps.size == 1) "app analysed" else "apps analysed", style = Type.Meta, color = Tone.Muted)
            }
            Spacer(Modifier.height(24.dp))
        }
        Pill("Libraries found", Modifier.align(Alignment.BottomCenter), strong = "${state.stats.libraries.size}")
    }
}

@Composable
private fun Actions(scanning: Boolean, open: (Screen) -> Unit, rescan: () -> Unit, modifier: Modifier) {
    Row(modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
        Action(Line.Grid, "Apps", Modifier.weight(1f)) { open(Screen.Apps()) }
        Box(
            Modifier.size(66.dp).pressable(Shapes.Card, enabled = !scanning, depth = 0.9f, onClick = rescan).tile(Shapes.Card)
                .semantics { contentDescription = if (scanning) "Scanning" else "Scan again" },
            Alignment.Center,
        ) { ScanGlyph(scanning) }
        Action(Line.Layers, "Libraries", Modifier.weight(1f)) { open(Screen.Libraries) }
    }
}

@Composable
internal fun Action(icon: String, text: String, modifier: Modifier, onClick: () -> Unit) {
    Column(
        modifier.pressable(Shapes.Card, onClick = onClick).height(66.dp).glass(Shapes.Card),
        Arrangement.spacedBy(5.dp, Alignment.CenterVertically), Alignment.CenterHorizontally,
    ) {
        Glyph(icon, size = 17.dp)
        Label(text, style = Type.Body)
    }
}

/** Frameworks first; common libraries fill in when a phone has fewer than four. */
private fun Stats.highlights(): List<Tech> = (frameworks + libraries).take(4).map { it.tech }

@Composable
private fun Overview(state: StackState, intro: Intro, open: (Screen) -> Unit) {
    val tiles = remember(state.stats) { state.stats.highlights() }
    val span = remember(state.apps) { Timeline.bestSpan(state.apps) }
    val buckets = remember(state.apps, span) { Timeline.of(state.apps, span) }
    Row(Modifier.fillMaxWidth().height(116.dp), Arrangement.spacedBy(8.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            for (row in 0..1) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (column in 0..1) {
                    val i = row * 2 + column
                    val tech = tiles.getOrNull(i)
                    Box(Modifier.size(54.dp).enter(intro, 5 + i)) {
                        if (tech == null) Box(Modifier.fillMaxSize().glass(Shapes.Tile))
                        else key(tech.id) {
                            Box(
                                Modifier.pressable(Shapes.Tile, depth = 0.9f) { open(Screen.Technology(tech.id)) }
                                    .semantics { contentDescription = tech.name }.shared("tech-${tech.id}"),
                            ) { TechTile(tech, size = 54.dp) }
                        }
                    }
                }
            }
        }
        Column(
            Modifier.weight(1f).enter(intro, 6).pressable(Shapes.Row, "Open activity") { open(Screen.Activity) }.fillMaxSize().glass(Shapes.Row, 1.5f)
                .padding(vertical = 12.dp),
        ) {
            Label("App updates", Modifier.padding(horizontal = 14.dp), Type.Meta, Tone.Muted)
            MiniTrend(buckets, Modifier.fillMaxWidth().weight(1f).padding(vertical = 5.dp))
            Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                RollingNumber(buckets.sumOf { it.total }, style = Type.Large)
                GoldChip("7 ${span.label.lowercase()}")
            }
        }
    }
}

@Composable
private fun Placeholder(modifier: Modifier) {
    Row(modifier.fillMaxWidth().height(62.dp).glass(Shapes.Row, 0.7f).padding(horizontal = 12.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
        Box(Modifier.size(38.dp).glass(Shapes.Tile))
        Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Box(Modifier.size(104.dp, 9.dp).pillBackground { Tone.Hair })
            Box(Modifier.size(64.dp, 7.dp).pillBackground { Tone.Hair })
        }
    }
}

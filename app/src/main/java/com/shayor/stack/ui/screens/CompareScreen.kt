package com.shayor.stack.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.shayor.stack.StackState
import com.shayor.stack.data.AppReport
import com.shayor.stack.data.Catalog
import com.shayor.stack.data.Compared
import com.shayor.stack.data.Comparison
import com.shayor.stack.data.Search
import com.shayor.stack.data.fromFile
import com.shayor.stack.data.packageName
import com.shayor.stack.ui.AppRow
import com.shayor.stack.ui.Screen
import com.shayor.stack.ui.androidName
import com.shayor.stack.ui.bytes
import com.shayor.stack.ui.kit.*
import com.shayor.stack.ui.shared

/** Two apps face to face. Until the second one is chosen, the lower half of the page is the place to choose it. */
@Composable
fun CompareScreen(state: StackState, first: String, second: String?, open: (Screen) -> Unit, back: () -> Unit) {
    val latest = state.find(first)
    val a = remember(latest) { latest } ?: return Missing(back)
    var chosen by rememberSaveable { mutableStateOf(second) }
    val b = chosen?.let(state::find)
    var side by rememberSaveable { mutableIntStateOf(0) }
    val field = rememberTextFieldState()
    val intro = rememberIntro()
    val query = field.text.toString()
    val candidates = remember(state.apps, state.files, query, a) {
        // The installed copy of an opened file is the likeliest thing to compare it with.
        Search.apps((state.files + state.apps.sortedBy { it.label.lowercase() }).filter { it.pkg != a.pkg }, query)
            .sortedByDescending { it.app.packageName == a.packageName }
    }
    val result = remember(a, b) { b?.let { Comparison.of(a, it) } }
    val rows = result?.let { listOf(it.shared, it.onlyA, it.onlyB)[side] }.orEmpty()

    val bar = @Composable { TopBar("Compare", back, Modifier.enter(intro, 0)) }
    val heads = @Composable {
        Heads(a, b, Modifier.enter(intro, 1)) {
            chosen = null
            side = 0
        }
    }
    val chips = @Composable {
        if (result != null && b != null) Row(
            Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 18.dp), Arrangement.spacedBy(6.dp),
        ) {
            FilterChip("In both", result.shared.size, side == 0) { side = 0 }
            // Two versions of one app share their name, so say where each one comes from.
            fun name(app: AppReport) = if (a.label != b.label) app.label.take(16) else if (app.fromFile) "in ${app.version.take(12)}" else "installed"
            FilterChip("Only ${name(a)}", result.onlyA.size, side == 1) { side = 1 }
            FilterChip("Only ${name(b)}", result.onlyB.size, side == 2) { side = 2 }
        } else SearchBar(field, listOf("Compare with", "Search by name or library"), false, Modifier.padding(horizontal = 18.dp))
    }
    val items: LazyListScope.() -> Unit = {
        if (result == null) {
            itemsIndexed(candidates, key = { _, it -> it.app.pkg }) { i, found ->
                AppRow(found.app, Modifier.animateItem(fadeOutSpec = null).enter(intro, 4 + i)) { chosen = found.app.pkg }
            }
            if (candidates.isEmpty()) item { EmptyNote("Nothing matches", "Try a shorter name.") }
        } else {
            items(rows, key = { "$side-${it.tech}-${it.name}" }) { row ->
                ComparedRow(row, side, Modifier.animateItem(fadeOutSpec = null)) { row.tech?.let { open(Screen.Technology(it)) } }
            }
            if (rows.isEmpty()) item { EmptyNote(if (side == 0) "Nothing in common" else "Nothing of its own", "At least nothing that Stack knows about.") }
        }
    }
    val pill = @Composable { if (result == null) Pill("Choose an app") else Pill("Found", strong = "${rows.size}") }

    if (LocalWide.current) TwoPanes(
        bar,
        left = {
            heads()
            if (b != null) Measures(a, b, Modifier.padding(top = 14.dp))
            Box(Modifier.padding(top = 14.dp)) { chips() }
        },
        right = { ListPanel(Modifier.fillMaxSize().padding(end = 14.dp).enter(intro, 3, 40.dp), pill, items = items) },
    ) else Column(Modifier.fillMaxSize().statusBarsPadding()) {
        bar()
        heads()
        if (b != null) Measures(a, b, Modifier.padding(top = 14.dp))
        Box(Modifier.padding(top = 12.dp, bottom = 8.dp)) { chips() }
        ListPanel(Modifier.weight(1f).padding(horizontal = 14.dp).enter(intro, 3, 40.dp), pill, items = items)
    }
}

/** A list inside a titled panel that runs off the bottom of the screen. */
@Composable
internal fun ListPanel(
    modifier: Modifier, pill: @Composable () -> Unit,
    list: androidx.compose.foundation.lazy.LazyListState = androidx.compose.foundation.lazy.rememberLazyListState(), items: LazyListScope.() -> Unit,
) = TitledPanel(modifier, pill) {
    Box(Modifier.fillMaxSize().padding(top = 15.dp).imePadding().fadeEdges(top = 14.dp)) {
        LazyColumn(
            Modifier.fillMaxWidth(), list,
            PaddingValues(12.dp, 14.dp, 12.dp, 16.dp + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()),
            verticalArrangement = Arrangement.spacedBy(8.dp), content = items,
        )
    }
}

@Composable
private fun Heads(a: AppReport, b: AppReport?, modifier: Modifier, clear: () -> Unit) {
    Row(modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(top = 4.dp), verticalAlignment = Alignment.Top) {
        HeadOf(a, Tone.Blue, Modifier.weight(1f)) { AppIcon(a.pkg, Modifier.shared("app-${a.pkg}"), 62.dp) }
        Box(Modifier.height(62.dp), Alignment.Center) { Glyph(Line.Compare, size = 18.dp, color = Tone.Muted) }
        AnimatedContent(b, Modifier.weight(1f), transitionSpec = {
            (scaleIn(Motion.lively(), 0.7f) + fadeIn(tween(220))) togetherWith (scaleOut(tween(160), 0.8f) + fadeOut(tween(140)))
        }, contentAlignment = Alignment.TopCenter, contentKey = { it?.pkg }, label = "second") { app ->
            if (app == null) Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.size(62.dp).glass(Shapes.Card), Alignment.Center) { Glyph(Line.Plus, size = 18.dp, color = Tone.Muted) }
                Label("Choose one", Modifier.padding(top = 8.dp), Type.Meta, Tone.Muted)
            } else HeadOf(app, Tone.GoldLine, Modifier.pressable(Shapes.Card, "Choose another app", depth = 0.95f, onClick = clear)) { AppIcon(app.pkg, size = 62.dp) }
        }
    }
}

@Composable
private fun HeadOf(app: AppReport, color: Color, modifier: Modifier, icon: @Composable () -> Unit) {
    Column(modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        icon()
        Row(Modifier.padding(top = 8.dp), Arrangement.spacedBy(6.dp), Alignment.CenterVertically) {
            Box(Modifier.size(6.dp).pillBackground { color })
            Label(app.label)
        }
        Label(listOfNotNull(Catalog[app.framework]?.name, app.version.substringBefore(' ').take(12).ifEmpty { null }).joinToString("  "), style = Type.Meta, color = Tone.Muted)
    }
}

/** Sizes as bars that grow away from the middle, all on one scale, with the plain facts underneath. */
@Composable
private fun Measures(a: AppReport, b: AppReport, modifier: Modifier) {
    val sizes = listOf(
        Triple("Size", a.size.total, b.size.total), Triple("Code", a.size.code, b.size.code), Triple("Native", a.size.native, b.size.native),
        Triple("Assets", a.size.assets, b.size.assets), Triple("Resources", a.size.resources, b.size.resources),
    )
    val top = maxOf(a.size.total, b.size.total, 1).toFloat()
    val grow = remember(b.pkg) { Animatable(0f) }
    LaunchedEffect(b.pkg) { grow.animateTo(1f, tween(900, 80, Motion.Out)) }
    Column(modifier.fillMaxWidth().padding(horizontal = 24.dp), Arrangement.spacedBy(5.dp)) {
        sizes.forEach { (name, left, right) ->
            Against(name, bytes(left), bytes(right)) {
                val from = animateFloatAsState(left / top, Motion.soft(), label = "left")
                val to = animateFloatAsState(right / top, Motion.soft(), label = "right")
                Canvas(Modifier.fillMaxWidth().height(4.dp)) {
                    val gap = 1.dp.toPx()
                    val half = size.width / 2 - gap
                    val round = CornerRadius(size.height / 2)
                    drawRoundRect(Tone.Track, Offset(0f, 0f), Size(half, size.height), round)
                    drawRoundRect(Tone.Track, Offset(half + gap * 2, 0f), Size(half, size.height), round)
                    fun length(share: Float) = if (share <= 0f) 0f else (half * share * grow.value).coerceAtLeast(size.height)
                    val l = length(from.value)
                    drawRoundRect(Tone.Blue, Offset(half - l, 0f), Size(l, size.height), round)
                    drawRoundRect(Tone.GoldLine, Offset(half + gap * 2, 0f), Size(length(to.value), size.height), round)
                }
            }
        }
        Against("Libraries", "${a.libraryCount}", "${b.libraryCount}")
        if (a.minSdk > 0 && b.minSdk > 0) Against("Runs from", "Android ${androidName(a.minSdk)}", "Android ${androidName(b.minSdk)}")
    }
}

@Composable
private fun Against(name: String, left: String, right: String, bar: @Composable () -> Unit = {}) {
    Column(Modifier.fillMaxWidth().semantics(mergeDescendants = true) { contentDescription = "$name: $left, against $right" }) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Label(left, Modifier.weight(1f), Type.Meta)
            Label(name, style = Type.Meta, color = Tone.Muted)
            Label(right, Modifier.weight(1f), Type.Meta, align = TextAlign.End)
        }
        bar()
    }
}

@Composable
private fun ComparedRow(row: Compared, side: Int, modifier: Modifier, onClick: () -> Unit) {
    val tap = if (row.tech == null) Modifier else Modifier.pressable(Shapes.Tile, "Show library", depth = 0.98f, onClick = onClick)
    Row(
        modifier.fillMaxWidth().then(tap).height(42.dp).glass(Shapes.Tile, 0.9f).semantics(mergeDescendants = true) { }.padding(horizontal = 14.dp),
        Arrangement.spacedBy(12.dp), Alignment.CenterVertically,
    ) {
        Label(row.name, Modifier.weight(1f))
        val style = Type.Meta.copy(fontSize = Type.Body.fontSize * 0.92f)
        if (side == 0 && row.differs) {
            Version(row.a.orEmpty(), Tone.Blue)
            Version(row.b.orEmpty(), Tone.GoldLine)
        } else (row.a ?: row.b)?.let { Label(it, style = style, color = Tone.Muted) }
    }
}

@Composable
private fun Version(text: String, color: Color) = Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
    Box(Modifier.size(5.dp).pillBackground { color })
    Label(text.take(14), style = Type.Meta.copy(fontSize = Type.Body.fontSize * 0.92f))
}

package com.shayor.stack.ui.screens

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.shayor.stack.StackState
import com.shayor.stack.data.AppReport
import com.shayor.stack.data.Catalog
import com.shayor.stack.data.Category
import com.shayor.stack.data.Hit
import com.shayor.stack.data.PackageSet
import com.shayor.stack.data.Tech
import com.shayor.stack.data.fromFile
import com.shayor.stack.data.packageName
import com.shayor.stack.ui.AppRow
import com.shayor.stack.ui.Screen
import com.shayor.stack.ui.UpdateRow
import com.shayor.stack.ui.ago
import com.shayor.stack.ui.androidName
import com.shayor.stack.ui.bytes
import com.shayor.stack.ui.kit.*
import com.shayor.stack.ui.libs
import com.shayor.stack.ui.shared

@Composable
fun AppScreen(state: StackState, pkg: String, open: (Screen) -> Unit, back: () -> Unit) {
    // Hold on to the report, so uninstalling the app does not empty the page under the reader.
    val latest = state.find(pkg)
    val app = remember(latest) { latest } ?: return Missing(back)
    val intro = rememberIntro()
    val list = rememberLazyListState()
    val update = remember(state.history, pkg) { state.history.firstOrNull { it.pkg == pkg } }
    var updateOpen by rememberSaveable { mutableStateOf(false) }
    // An opened file is most interesting next to the copy that is already installed.
    val installed = if (app.fromFile) state.apps.find { it.pkg == app.packageName } else null

    val bar = @Composable {
        TopBar(app.label, back, Modifier.enter(intro, 0)) {
            IconButton(Line.Compare, "Compare with another app") { open(Screen.Compare(pkg, installed?.pkg)) }
        }
    }
    val changes = @Composable { modifier: Modifier ->
        if (update != null) UpdateRow(
            update, updateOpen, "What changed", modifier, openTech = { open(Screen.Technology(it)) }, toggle = { updateOpen = !updateOpen },
        ) { Box(Modifier.size(38.dp).tile(Shapes.Tile, lift = 8.dp), Alignment.Center) { Glyph(Line.Up, size = 17.dp) } }
    }
    val libraries = libraries(app, intro, open)
    if (LocalWide.current) TwoPanes(
        bar,
        left = {
            Column(Modifier.padding(horizontal = 14.dp), Arrangement.spacedBy(18.dp)) {
                Head(app, intro)
                AppActions(app, installed, open, Modifier.enter(intro, 4))
                Facts(app, Modifier.enter(intro, 5))
                changes(Modifier.enter(intro, 6))
            }
        },
        right = {
            TitledPanel(Modifier.fillMaxSize().padding(end = 14.dp).enter(intro, 3, 40.dp), pill = { Pill("Libraries", strong = "${app.libraryCount}") }) {
                Box(Modifier.fillMaxSize().padding(top = 15.dp).fadeEdges(top = 14.dp)) {
                    LazyColumn(contentPadding = PaddingValues(bottom = 16.dp + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()), content = libraries)
                }
            }
        },
    ) else Column(Modifier.fillMaxSize().statusBarsPadding()) {
        bar()
        LazyColumn(
            Modifier.fillMaxSize().padding(horizontal = 14.dp).fadeEdges(top = 10.dp).panelBehind(list, "panel", if (update == null) 3 else 4), list,
            PaddingValues(top = 10.dp, bottom = 20.dp + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()),
        ) {
            item("head") { Head(app, intro) }
            item("actions") { AppActions(app, installed, open, Modifier.padding(top = 20.dp).enter(intro, 4)) }
            item("facts") { Facts(app, Modifier.padding(top = 20.dp).enter(intro, 5)) }
            if (update != null) item("changes") { changes(Modifier.padding(top = 18.dp).enter(intro, 6)) }
            item("panel") {
                Box(Modifier.fillMaxWidth().padding(top = 20.dp).enter(intro, 6), Alignment.Center) {
                    Pill("Libraries", strong = "${app.libraryCount}")
                }
            }
            libraries()
            item("end") { Spacer(Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun AppActions(app: AppReport, installed: AppReport?, open: (Screen) -> Unit, modifier: Modifier) {
    val context = LocalContext.current
    Row(modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
        if (app.fromFile) Action(Line.Compare, "Compare", Modifier.weight(1f)) { open(Screen.Compare(app.pkg, installed?.pkg)) }
        else Action(Line.Open, "Open", Modifier.weight(1f)) { context.launchApp(app.pkg) }
        Box(
            Modifier.size(66.dp).pressable(Shapes.Card, depth = 0.9f) { context.shareReport(app) }.tile(Shapes.Card)
                .semantics { contentDescription = "Share report" },
            Alignment.Center,
        ) { Glyph(Line.Share, size = 20.dp) }
        if (!app.fromFile) Action(Line.Info, "App info", Modifier.weight(1f)) { context.appInfo(app.pkg) }
        else if (installed != null) Action(Line.Grid, "Installed copy", Modifier.weight(1f)) { open(Screen.App(installed.pkg)) }
    }
}

/** Everything inside the app, grouped by what it is for. */
@Composable
private fun libraries(app: AppReport, intro: Intro, open: (Screen) -> Unit): LazyListScope.() -> Unit {
    val groups = remember(app) {
        app.hits.mapNotNull { hit -> Catalog[hit.id]?.let { it to hit } }.groupBy { it.first.category }.toSortedMap()
    }
    return {
        var index = 7
        groups.forEach { (category, entries) ->
            val at = index++
            item("group-$category") { GroupTitle(category.label, Modifier.enter(intro, at)) }
            entries.forEachIndexed { i, (tech, hit) ->
                item("tech-${tech.id}") { HitRow(tech, hit, Modifier.enter(intro, at + i)) { open(Screen.Technology(tech.id)) } }
            }
            if (category == Category.Framework) app.packages?.let { set ->
                item("packages") { PackagesRow(set, Modifier.enter(intro, at + 1)) { open(Screen.Packages(app.pkg)) } }
            }
        }
        if (app.hits.isEmpty()) item("none") { EmptyNote("No known libraries", "This app is plain Android, or its code is fully obfuscated.") }
        app.moduleSet?.let { set ->
            item("modules-title") { GroupTitle("Everything with a version", Modifier.enter(intro, 11)) }
            item("modules") { PackagesRow(set, Modifier.enter(intro, 11)) { open(Screen.Packages(app.pkg, modules = true)) } }
        }
    }
}

/** Draws one glass panel behind every item from [firstKey] on, without nesting the rows in a non-lazy parent. */
private fun Modifier.panelBehind(list: LazyListState, firstKey: String, firstIndex: Int) = drawBehind {
    val items = list.layoutInfo.visibleItemsInfo
    val last = items.lastOrNull() ?: return@drawBehind
    val first = items.firstOrNull { it.key == firstKey }
    if (first == null && items.none { it.index > firstIndex }) return@drawBehind
    val origin = -list.layoutInfo.viewportStartOffset
    // The pill sits across the edge: 20dp gap plus half the pill.
    val top = first?.let { origin + it.offset + 35.dp.toPx() } ?: -60.dp.toPx()
    val bottom = if (last.key == "end") (origin + last.offset + last.size).toFloat() else size.height + 60.dp.toPx()
    val panel = Size(size.width, bottom - top)
    if (panel.height <= 0f) return@drawBehind
    val outline = Shapes.Panel.createOutline(panel, layoutDirection, this)
    val end = Offset(panel.width, panel.height)
    translate(0f, top) {
        drawOutline(outline, glassFill(1f, end))
        drawOutline(outline, glassRim(end), style = Stroke(1.dp.toPx()))
    }
}

@Composable
private fun Head(app: AppReport, intro: Intro) {
    val slices = remember(app, Tone.dark) {
        listOf(
            Slice("Code", app.size.code, Tone.Ink),
            Slice("Native", app.size.native, Tone.Blue),
            Slice("Assets", app.size.assets, Tone.GoldLine),
            Slice("Resources", app.size.resources, Tone.Mist),
        )
    }
    var focus by remember { mutableStateOf<Int?>(null) }
    val framework = Catalog[app.framework]
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        PartsRing(slices, focus, Modifier.enter(intro, 0)) { AppIcon(app.pkg, Modifier.shared("app-${app.pkg}"), 72.dp) }
        Column(Modifier.padding(top = 14.dp).enter(intro, 1), horizontalAlignment = Alignment.CenterHorizontally) {
            GoldChip(framework?.name.orEmpty())
            Label(
                listOf(app.version.substringBefore(' ').take(18), ago(app.updated)).filter { it.isNotEmpty() }.joinToString("  ·  "),
                Modifier.padding(top = 7.dp), Type.Meta, Tone.Muted,
            )
        }
        Row(Modifier.fillMaxWidth().padding(top = 14.dp).enter(intro, 2)) {
            slices.forEachIndexed { i, slice ->
                val dim by animateFloatAsState(if (focus == null || focus == i) 1f else 0.4f, tween(200), label = "dim")
                Column(
                    Modifier.weight(1f).pressable(Shapes.Tile, "Highlight", depth = 0.93f) { focus = if (focus == i) null else i }
                        .graphicsLayer { alpha = dim }.padding(vertical = 6.dp),
                    Arrangement.spacedBy(3.dp), Alignment.CenterHorizontally,
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(6.dp).pillBackground { slice.color })
                        Label(slice.label, style = Type.Meta, color = Tone.Muted)
                    }
                    Label(bytes(slice.value), style = Type.Body)
                }
            }
        }
    }
}

@Composable
private fun Facts(app: AppReport, modifier: Modifier) {
    val abi = when {
        app.abis.isEmpty() -> "Any"
        "arm64-v8a" in app.abis || "x86_64" in app.abis -> "64-bit"
        else -> "32-bit"
    }
    val facts = listOfNotNull(
        ("Runs from" to "Android ${androidName(app.minSdk)}").takeIf { app.minSdk > 0 },
        ("Built for" to "Android ${androidName(app.targetSdk)}").takeIf { app.targetSdk > 0 },
        "Processor" to abi,
        app.buildTool?.let { "Gradle plugin" to it.take(10) },
    )
    Row(modifier.fillMaxWidth().padding(horizontal = 4.dp)) {
        facts.forEach { (name, value) ->
            Column(Modifier.weight(1f).semantics(mergeDescendants = true) { }, Arrangement.spacedBy(2.dp), Alignment.CenterHorizontally) {
                Label(name, style = Type.Meta, color = Tone.Muted)
                Label(value, style = Type.Meta.copy(fontSize = Type.Body.fontSize * 0.92f))
            }
        }
    }
}

@Composable
private fun GroupTitle(text: String, modifier: Modifier) =
    Label(text, modifier.padding(start = 26.dp, top = 16.dp, bottom = 6.dp).semantics { heading() }, Type.Meta, Tone.Muted)

@Composable
private fun HitRow(tech: Tech, hit: Hit, modifier: Modifier, onClick: () -> Unit) {
    Row(
        modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 3.dp).pressable(Shapes.Row, onClick = onClick)
            .height(54.dp).glass(Shapes.Row, 0.9f).padding(start = 9.dp, end = 15.dp),
        Arrangement.spacedBy(11.dp), Alignment.CenterVertically,
    ) {
        Box(Modifier.shared("tech-${tech.id}")) { TechTile(tech, size = 36.dp) }
        Column(Modifier.weight(1f), Arrangement.spacedBy(1.dp)) {
            Label(tech.name, style = Type.Body)
            Label(hit.evidence, style = Type.Meta, color = Tone.Muted)
        }
        if (hit.version != null) Label(hit.version, style = Type.Meta.copy(fontSize = Type.Body.fontSize * 0.92f))
    }
}

@Composable
private fun PackagesRow(set: PackageSet, modifier: Modifier, onClick: () -> Unit) {
    Row(
        modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 3.dp).pressable(Shapes.Row, "Show packages", onClick = onClick)
            .height(54.dp).glass(Shapes.Row, 0.9f).padding(start = 9.dp, end = 11.dp),
        Arrangement.spacedBy(11.dp), Alignment.CenterVertically,
    ) {
        Box(Modifier.size(36.dp).tile(Shapes.Tile, Tone.Gold, 8.dp), Alignment.Center) { Glyph(Line.Box, size = 17.dp, color = Tone.OnGold) }
        Column(Modifier.weight(1f), Arrangement.spacedBy(1.dp)) {
            Label(set.kind.label, style = Type.Body)
            Label(if (set.versioned > 0) "${set.versioned} with exact versions" else "Names only", style = Type.Meta, color = Tone.Muted)
        }
        Label("${set.items.size}", style = Type.Title)
        Glyph(Line.Down, Modifier.graphicsLayer { rotationZ = -90f }, 14.dp, Tone.Muted)
    }
}

@Composable
fun TechScreen(state: StackState, id: String, open: (Screen) -> Unit, back: () -> Unit) {
    val tech = Catalog[id] ?: return Missing(back)
    // A framework page lists the apps built with it; a library page lists every app that contains it.
    val usages = if (tech.category == Category.Framework) state.stats.frameworks else state.stats.libraries
    val primary = usages.find { it.tech.id == id }?.apps.orEmpty()
    val apps = remember(state.apps, primary) {
        primary.ifEmpty { state.apps.filter { app -> app.hits.any { it.id == id } } }.sortedByDescending { it.updated }
    }
    val built = tech.category == Category.Framework && primary.isNotEmpty()
    val intro = rememberIntro()
    val list: LazyListScope.() -> Unit = {
        itemsIndexed(apps, key = { _, app -> app.pkg }) { i, app ->
            val version = app.hits.find { it.id == id }?.version
            AppRow(
                app, Modifier.enter(intro, 5 + i),
                value = version ?: "${app.libraryCount}", unit = if (version == null) libs(app) else null,
            ) { open(Screen.App(app.pkg)) }
        }
        if (apps.isEmpty()) item { EmptyNote("Not on this phone", "No installed app contains it.") }
    }
    val bar = @Composable { TopBar(tech.name, back, Modifier.enter(intro, 0)) }
    val pill = @Composable { Pill(if (built) "Built with it" else "Found in") }
    val head = @Composable {
        Column(Modifier.fillMaxWidth().padding(horizontal = 32.dp).padding(top = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.shared("tech-$id")) { TechTile(tech, size = 68.dp) }
            Label(tech.blurb, Modifier.padding(top = 14.dp).enter(intro, 1), Type.Meta, Tone.Muted, TextAlign.Center, maxLines = 2)
            Column(Modifier.semantics(mergeDescendants = true) { }, horizontalAlignment = Alignment.CenterHorizontally) {
                RollingNumber(apps.size, Modifier.padding(top = 4.dp).enter(intro, 1).semantics { contentDescription = if (apps.size == 1) "1 app" else "${apps.size} apps" })
                GoldChip("${share(apps.size, state.apps.size)} of your apps", Modifier.enter(intro, 2))
            }
            TickGauge(apps.size.toFloat() / state.apps.size.coerceAtLeast(1), Modifier.padding(top = 14.dp).enter(intro, 3))
        }
    }
    if (LocalWide.current) TwoPanes(bar, left = { head() }, right = {
        ListPanel(Modifier.fillMaxSize().padding(end = 14.dp).enter(intro, 4, 40.dp), pill, items = list)
    }) else Column(Modifier.fillMaxSize().statusBarsPadding()) {
        bar()
        head()
        Spacer(Modifier.height(14.dp))
        ListPanel(Modifier.weight(1f).padding(horizontal = 14.dp).enter(intro, 4, 40.dp), pill, items = list)
    }
}

@Composable
internal fun Missing(back: () -> Unit) {
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        TopBar("Not found", back)
        EmptyNote("This is no longer here", "The app may have been uninstalled or changed.")
    }
}

private fun Context.start(intent: Intent) {
    try {
        startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        // The app was removed or disabled a moment ago; the next refresh drops it from the list.
    }
}

private fun Context.launchApp(pkg: String) = packageManager.getLaunchIntentForPackage(pkg)?.let(::start) ?: Unit

private fun Context.appInfo(pkg: String) =
    start(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", pkg, null)))

private fun Context.shareReport(app: AppReport) {
    val text = buildString {
        appendLine("${app.label} ${app.version}")
        appendLine("Built with ${Catalog[app.framework]?.name}")
        appendLine()
        app.hits.forEach { hit -> appendLine(listOfNotNull(Catalog[hit.id]?.name, hit.version).joinToString(" ")) }
        app.packages?.let { set ->
            appendLine()
            appendLine(set.kind.label)
            set.items.forEach { appendLine(listOfNotNull(it.name, it.version).joinToString(" ")) }
        }
    }
    start(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text.trim()), null))
}

package com.shayor.stack.ui.screens

import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.shayor.stack.StackState
import com.shayor.stack.data.AppReport
import com.shayor.stack.data.Category
import com.shayor.stack.ui.AppRow
import com.shayor.stack.ui.Screen
import com.shayor.stack.ui.TechRow
import com.shayor.stack.ui.bytes
import com.shayor.stack.ui.kit.*
import com.shayor.stack.ui.libs
import kotlinx.coroutines.flow.drop

private enum class Order(val label: String) {
    Recent("Recently updated"), Name("By name"), Libraries("Most libraries"), Size("Largest first");

    fun sort(apps: List<AppReport>) = when (this) {
        Recent -> apps.sortedByDescending { it.updated }
        Name -> apps.sortedBy { it.label.lowercase() }
        Libraries -> apps.sortedByDescending { it.libraryCount }
        Size -> apps.sortedByDescending { it.size.total }
    }
}

@Composable
fun AppsScreen(state: StackState, focusSearch: Boolean, open: (Screen) -> Unit, back: () -> Unit) {
    val field = rememberTextFieldState()
    val query = field.text.toString()
    var framework by rememberSaveable { mutableStateOf<String?>(null) }
    var order by rememberSaveable { mutableStateOf(Order.Recent) }
    val shown = remember(state.apps, query, framework, order) {
        val q = query.trim()
        order.sort(state.apps.filter {
            (framework == null || it.framework == framework) &&
                (q.isEmpty() || it.label.contains(q, true) || it.pkg.contains(q, true))
        })
    }
    val intro = rememberIntro()
    Browse(
        title = "Apps", back = back, intro = intro, field = field,
        hints = listOf("Search apps", "Search by package name"), focusSearch = focusSearch,
        resetKey = Triple(query, framework, order),
        chips = {
            FilterChip("All", state.apps.size, framework == null) { framework = null }
            state.stats.frameworks.forEach { (tech, apps) ->
                FilterChip(tech.name, apps.size, framework == tech.id) { framework = if (framework == tech.id) null else tech.id }
            }
        },
        pill = {
            CyclePill(order.label, "Change order") { order = Order.entries[(order.ordinal + 1) % Order.entries.size] }
        },
    ) {
        itemsIndexed(shown, key = { _, app -> app.pkg }) { i, app ->
            AppRow(
                app, Modifier.animateItem(fadeOutSpec = null).enter(intro, 4 + i),
                value = if (order == Order.Size) bytes(app.size.total) else "${app.libraryCount}",
                unit = if (order == Order.Size) null else libs(app),
            ) { open(Screen.App(app.pkg)) }
        }
        if (shown.isEmpty()) item { EmptyNote("Nothing matches", "Try a shorter name or another framework.") }
    }
}

@Composable
fun LibrariesScreen(state: StackState, open: (Screen) -> Unit, back: () -> Unit) {
    val field = rememberTextFieldState()
    val query = field.text.toString()
    var category by rememberSaveable { mutableStateOf<Category?>(null) }
    val libraries = state.stats.libraries
    val shown = remember(libraries, query, category) {
        val q = query.trim()
        libraries.filter {
            (category == null || it.tech.category == category) &&
                (q.isEmpty() || it.tech.name.contains(q, true) || it.tech.blurb.contains(q, true))
        }
    }
    val counts = remember(libraries) { libraries.groupingBy { it.tech.category }.eachCount() }
    val intro = rememberIntro()
    Browse(
        title = "Libraries", back = back, intro = intro, field = field,
        hints = listOf("Search libraries", "Try images or crash"), focusSearch = false,
        resetKey = query to category,
        chips = {
            FilterChip("All", libraries.size, category == null) { category = null }
            Category.entries.filter { it in counts }.forEach {
                FilterChip(it.label, counts[it], category == it) { category = if (category == it) null else it }
            }
        },
        pill = { Pill("Most used first") },
    ) {
        itemsIndexed(shown, key = { _, usage -> usage.tech.id }) { i, usage ->
            TechRow(usage.tech, usage.tech.blurb, usage.apps.size, Modifier.animateItem(fadeOutSpec = null).enter(intro, 4 + i)) {
                open(Screen.Technology(usage.tech.id))
            }
        }
        if (shown.isEmpty()) item { EmptyNote("Nothing matches", "Try another word or category.") }
    }
}

/** Everything a framework's own package manager put into one app. */
@Composable
fun PackagesScreen(state: StackState, pkg: String, back: () -> Unit) {
    val latest = state.apps.find { it.pkg == pkg }?.packages
    val set = remember(latest) { latest } ?: return Missing(back)
    val field = rememberTextFieldState()
    val query = field.text.toString()
    var exactOnly by rememberSaveable { mutableStateOf(false) }
    val shown = remember(set, query, exactOnly) {
        val q = query.trim()
        set.items.filter { (!exactOnly || it.version != null) && (q.isEmpty() || it.name.contains(q, true)) }
    }
    val intro = rememberIntro()
    Browse(
        title = set.kind.label, back = back, intro = intro, field = field,
        hints = listOf("Search packages"), focusSearch = false, resetKey = query to exactOnly,
        chips = {
            FilterChip("All", set.items.size, !exactOnly) { exactOnly = false }
            if (set.versioned in 1 until set.items.size) FilterChip("With version", set.versioned, exactOnly) { exactOnly = true }
        },
        pill = { if (set.versioned > 0) Pill("Exact versions", strong = "${set.versioned}") else Pill("Names only") },
    ) {
        if (set.versioned == 0 && query.isEmpty()) item("note") {
            Label(set.kind.note, Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp).enter(intro, 4), Type.Meta, Tone.Muted, TextAlign.Center, 3)
        }
        itemsIndexed(shown, key = { _, item -> "p-${item.name}" }) { i, item ->
            Row(
                Modifier.animateItem(fadeOutSpec = null).enter(intro, 5 + i).fillMaxWidth().height(42.dp).glass(Shapes.Tile, 0.9f).padding(horizontal = 14.dp),
                Arrangement.spacedBy(12.dp), Alignment.CenterVertically,
            ) {
                Label(item.name, Modifier.weight(1f))
                if (item.version != null) Label(item.version, style = Type.Meta.copy(fontSize = Type.Body.fontSize * 0.92f), color = Tone.GoldText)
            }
        }
        if (shown.isEmpty()) item { EmptyNote("Nothing matches", "Try a shorter name.") }
    }
}

/** Shared frame: bar, search and chips stay put while the list scrolls inside a panel that runs off the screen. */
@Composable
private fun Browse(
    title: String, back: () -> Unit, intro: Intro, field: TextFieldState, hints: List<String>, focusSearch: Boolean,
    resetKey: Any, chips: @Composable () -> Unit, pill: @Composable () -> Unit, items: LazyListScope.() -> Unit,
) {
    val list = rememberLazyListState()
    val focus = LocalFocusManager.current
    val key by androidx.compose.runtime.rememberUpdatedState(resetKey)
    // Only a real change scrolls to the top; returning to the screen keeps its position.
    LaunchedEffect(list) { snapshotFlow { key }.drop(1).collect { list.scrollToItem(0) } }
    LaunchedEffect(list) { snapshotFlow { list.isScrollInProgress }.collect { if (it) focus.clearFocus() } }
    // Focus once, not again when coming back from a detail screen.
    var focusPending by rememberSaveable { mutableStateOf(focusSearch) }
    val autoFocus = remember { focusPending }
    LaunchedEffect(Unit) { focusPending = false }

    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        TopBar(title, back, Modifier.enter(intro, 0))
        SearchBar(field, hints, autoFocus, Modifier.padding(horizontal = 18.dp).padding(top = 6.dp).enter(intro, 1))
        Row(
            Modifier.enter(intro, 2).padding(top = 6.dp).horizontalScroll(rememberScrollState()).padding(horizontal = 18.dp),
            Arrangement.spacedBy(6.dp),
        ) { chips() }
        Spacer(Modifier.height(8.dp))
        TitledPanel(Modifier.weight(1f).padding(horizontal = 14.dp).enter(intro, 3, 40.dp), pill) {
            Box(Modifier.fillMaxSize().padding(top = 15.dp).imePadding().fadeEdges(top = 14.dp)) {
                LazyColumn(
                    Modifier.fillMaxWidth(), list,
                    PaddingValues(12.dp, 14.dp, 12.dp, 16.dp + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()),
                    verticalArrangement = Arrangement.spacedBy(8.dp), content = items,
                )
            }
        }
    }
}

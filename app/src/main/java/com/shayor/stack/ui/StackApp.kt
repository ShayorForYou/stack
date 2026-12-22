package com.shayor.stack.ui

import androidx.activity.compose.PredictiveBackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.ExperimentalTransitionApi
import androidx.compose.animation.core.SeekableTransitionState
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.rememberTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.dp
import com.shayor.stack.StackViewModel
import com.shayor.stack.ui.kit.Backdrop
import com.shayor.stack.ui.kit.LocalWide
import com.shayor.stack.ui.kit.Moods
import com.shayor.stack.ui.kit.Motion
import com.shayor.stack.ui.kit.ThemeHost
import com.shayor.stack.ui.kit.ThemeMode
import com.shayor.stack.ui.kit.isWide
import com.shayor.stack.ui.screens.ActivityScreen
import com.shayor.stack.ui.screens.AppScreen
import com.shayor.stack.ui.screens.AppsScreen
import com.shayor.stack.ui.screens.CompareScreen
import com.shayor.stack.ui.screens.FileScreen
import com.shayor.stack.ui.screens.HomeScreen
import com.shayor.stack.ui.screens.LibrariesScreen
import com.shayor.stack.ui.screens.PackagesScreen
import com.shayor.stack.ui.screens.TechScreen
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@OptIn(ExperimentalSharedTransitionApi::class)
private val LocalShared = staticCompositionLocalOf<SharedTransitionScope?> { null }
private val LocalPage = compositionLocalOf<AnimatedVisibilityScope?> { null }

/** Icons marked with the same key fly between screens. */
@OptIn(ExperimentalSharedTransitionApi::class)
fun Modifier.shared(key: String): Modifier = composed {
    val scope = LocalShared.current ?: return@composed this
    val page = LocalPage.current ?: return@composed this
    with(scope) {
        this@composed.sharedElement(
            rememberSharedContentState(key), page,
            boundsTransform = { _, _ -> spring(dampingRatio = 0.82f, stiffness = 300f) },
        )
    }
}

@Composable
fun StackApp(model: StackViewModel, theme: () -> ThemeMode, onTheme: (ThemeMode) -> Unit) = ThemeHost(theme, onTheme) {
    val window = LocalWindowInfo.current.containerSize
    val wide = with(LocalDensity.current) { isWide(window.width.toDp(), window.height.toDp()) }
    CompositionLocalProvider(LocalWide provides wide) { Screens(model) }
}

@OptIn(ExperimentalSharedTransitionApi::class, ExperimentalTransitionApi::class)
@Composable
private fun Screens(model: StackViewModel) {
    val navigator = model.navigator
    val top = navigator.top
    val seek = remember { SeekableTransitionState(top) }
    val transition = rememberTransition(seek, label = "screens")
    val saved = rememberSaveableStateHolder()
    var gesture by remember { mutableStateOf(false) }

    PredictiveBackHandler(enabled = navigator.stack.size > 1) { events ->
        val target = navigator.previous ?: return@PredictiveBackHandler
        try {
            events.collect {
                gesture = true
                seek.seekTo(it.progress * 0.6f, target)
            }
            navigator.back()
        } catch (e: CancellationException) {
            throw e
        } finally {
            gesture = false
        }
    }
    LaunchedEffect(top, gesture) {
        if (gesture) return@LaunchedEffect
        if (seek.currentState != top) {
            seek.animateTo(top)
        } else if (seek.targetState != top) {
            // The back swipe was abandoned: run the preview backwards to where it started.
            animate(seek.fraction, 0f, animationSpec = tween(220, easing = Motion.Out)) { value, _ ->
                launch { if (value > 0f) seek.seekTo(value) else seek.snapTo(top) }
            }
        }
    }
    // Forget the saved state of screens that have been closed.
    val known = remember { mutableSetOf<Int>() }
    LaunchedEffect(transition.currentState) {
        val open = navigator.stack.map { it.key }.toSet()
        (known - open).forEach(saved::removeState)
        known.clear()
        known += open
    }

    LaunchedEffect(top.screen) { if (top.screen != Screen.File) model.cancelOpening() }

    val mood = when (transition.targetState.screen) {
        Screen.Home -> Moods.Home
        is Screen.Apps, is Screen.Packages, Screen.Libraries, Screen.File -> Moods.Browse
        Screen.Activity -> Moods.Activity
        is Screen.App, is Screen.Technology, is Screen.Compare -> Moods.Detail
    }
    Box(Modifier.fillMaxSize()) {
        Backdrop(mood, model.state.scanning)
        SharedTransitionLayout(Modifier.fillMaxSize()) {
            CompositionLocalProvider(LocalShared provides this) {
                transition.AnimatedContent(
                    contentKey = { it.key },
                    transitionSpec = {
                        val forward = targetState.depth >= initialState.depth
                        val enter = fadeIn(tween(340, 70)) + scaleIn(tween(480, easing = Motion.Out), if (forward) 0.93f else 1.05f)
                        val exit = fadeOut(tween(170)) + scaleOut(tween(480, easing = Motion.Out), if (forward) 1.05f else 0.93f)
                        enter togetherWith exit using null
                    },
                ) { destination ->
                    CompositionLocalProvider(LocalPage provides this) {
                        saved.SaveableStateProvider(destination.key) {
                            Box(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)), Alignment.TopCenter) {
                                Box(Modifier.widthIn(max = if (LocalWide.current) 1080.dp else 520.dp).fillMaxWidth().fillMaxHeight()) {
                                    Page(destination.screen, model)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Page(screen: Screen, model: StackViewModel) {
    val state = model.state
    val open = model.navigator::open
    val back = model.navigator::back
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> uri?.let(model::openFile) }
    // File managers disagree on the type of .apks and .xapk files, so every file can be picked.
    val choose = { pick.launch(arrayOf("*/*")) }
    when (screen) {
        Screen.Home -> HomeScreen(state, open, model::rescan, choose, model::export)
        Screen.File -> FileScreen(state.opening, choose, back)
        is Screen.Compare -> CompareScreen(state, screen.first, screen.second, open, back)
        is Screen.Apps -> AppsScreen(state, screen.focusSearch, open, back)
        Screen.Libraries -> LibrariesScreen(state, open, back)
        Screen.Activity -> ActivityScreen(state, open, back)
        is Screen.App -> AppScreen(state, screen.pkg, open, back)
        is Screen.Packages -> PackagesScreen(state, screen.pkg, screen.modules, back)
        is Screen.Technology -> TechScreen(state, screen.id, open, back)
    }
}

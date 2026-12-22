package com.shayor.stack.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

sealed interface Screen {
    data object Home : Screen
    data class Apps(val focusSearch: Boolean = false) : Screen
    data object Libraries : Screen
    data object Activity : Screen
    data class App(val pkg: String) : Screen
    /** [modules] shows the Java library markers instead of the framework's own packages. */
    data class Packages(val pkg: String, val modules: Boolean = false) : Screen
    data class Compare(val first: String, val second: String? = null) : Screen
    /** An APK file on its way in. */
    data object File : Screen
    data class Technology(val id: String) : Screen
}

/** A screen at a position in the stack; [key] keeps saved state apart when the same screen appears twice. */
data class Destination(val screen: Screen, val depth: Int, val key: Int)

class Navigator {
    private var nextKey = 1
    var stack by mutableStateOf(listOf(Destination(Screen.Home, 0, 0)))
        private set

    val top get() = stack.last()
    val previous get() = stack.getOrNull(stack.size - 2)

    fun open(screen: Screen) {
        if (top.screen == screen) return // a double tap must not stack the same screen twice
        stack = stack + Destination(screen, stack.size, nextKey++)
    }

    /** Puts [screen] where the top one is, so going back skips the one it replaces. */
    fun replace(screen: Screen) {
        stack = stack.dropLast(1) + Destination(screen, top.depth, nextKey++)
    }

    fun back() {
        if (stack.size > 1) stack = stack.dropLast(1)
    }
}

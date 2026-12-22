package com.shayor.stack.ui.kit

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.shayor.stack.data.Category
import com.shayor.stack.data.Tech
import kotlin.math.abs

/** Hand-drawn line icons on a 24x24 grid. */
object Line {
    const val Back = "M14 6.5L8.5 12L14 17.5"
    const val Search = "M11 4.5a6.5 6.5 0 1 0 0 13a6.5 6.5 0 1 0 0-13M15.8 15.8L20 20"
    const val Close = "M7.5 7.5L16.5 16.5M16.5 7.5L7.5 16.5"
    const val Frame = "M4.500 9V8a3.500 3.500 0 0 1 3.500-3.500H9M15 4.500H16a3.500 3.500 0 0 1 3.500 3.500V9M19.500 15V16a3.500 3.500 0 0 1-3.500 3.500H15M9 19.500H8a3.500 3.500 0 0 1-3.500-3.500V15"
    const val Grid = "M7 4.5h1.5a2 2 0 0 1 2 2V8a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2V6.500a2 2 0 0 1 2-2zM15.500 4.500H17a2 2 0 0 1 2 2V8a2 2 0 0 1-2 2h-1.500a2 2 0 0 1-2-2V6.500a2 2 0 0 1 2-2zM7 13.500h1.500a2 2 0 0 1 2 2V17a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2v-1.500a2 2 0 0 1 2-2zM15.500 13.500H17a2 2 0 0 1 2 2V17a2 2 0 0 1-2 2h-1.500a2 2 0 0 1-2-2v-1.500a2 2 0 0 1 2-2z"
    const val Layers = "M12 4L20 8.250L12 12.500L4 8.250ZM4.500 12.250L12 16.250L19.500 12.250M4.500 16L12 20L19.500 16"
    const val Open = "M13.500 4.500H19.500V10.500M19.500 4.500L11.500 12.500M10.500 5.500H8.500a4 4 0 0 0-4 4v6a4 4 0 0 0 4 4h6a4 4 0 0 0 4-4V13.500"
    const val Info = "M12 4a8 8 0 1 0 0 16a8 8 0 1 0 0-16M12 11.250V15.500M12 8.250V8.350"
    const val Share = "M12 14.500V4.500M8 8.250L12 4.250L16 8.250M5 13v3a4 4 0 0 0 4 4h6a4 4 0 0 0 4-4V13"
    const val Box = "M12 4L19 8V16L12 20L5 16V8ZM5 8L12 12L19 8M12 12V20"
    const val Down = "M7.500 10L12 14.500L16.500 10"
    const val Copy = "M10.500 8.500h6a2.500 2.500 0 0 1 2.500 2.500v6a2.500 2.500 0 0 1-2.500 2.500h-6a2.500 2.500 0 0 1-2.500-2.500v-6a2.500 2.500 0 0 1 2.500-2.500M5 14.500V7.500A3 3 0 0 1 8 4.500H15"
    const val Check = "M5.500 12.500L10 17L18.500 7.500"
    const val Plus = "M12 6V18M6 12H18"
    const val Minus = "M6 12H18"
    const val Up = "M12 18V6.500M7 11L12 6L17 11"
    const val DownArrow = "M12 6V17.500M7 13L12 18L17 13"
    const val Compare = "M9.500 5H7.500A3 3 0 0 0 4.500 8V16A3 3 0 0 0 7.500 19H9.500M14.500 5H16.500A3 3 0 0 1 19.500 8V16A3 3 0 0 1 16.500 19H14.500M12 3.500V20.500"
    const val File = "M13 4.500H8.500A2.500 2.500 0 0 0 6 7V17A2.500 2.500 0 0 0 8.500 19.500H15.500A2.500 2.500 0 0 0 18 17V9.500ZM13 4.500V9.500H18"
    const val Export = "M12 5V15M8 11.250L12 15.250L16 11.250M5 15.500V16.500A3 3 0 0 0 8 19.500H16A3 3 0 0 0 19 16.500V15.500"

    /** Jetpack libraries have no marks of their own, so each gets a small drawing of what it does. */
    private val byId = mapOf(
        "appcompat" to "M9.500 4.500h5a2 2 0 0 1 2 2v11a2 2 0 0 1-2 2h-5a2 2 0 0 1-2-2v-11a2 2 0 0 1 2-2M11 17H13",
        "navigation" to "M19 5L13.500 19L11 13L5 10.500Z",
        "lifecycle" to "M18.500 10a7 7 0 0 0-12.500-2.500M5.500 14a7 7 0 0 0 12.500 2.500M6 4V7.500H9.500M18 20V16.500H14.500",
        "workmanager" to "M12 4.500a7.500 7.500 0 1 0 0 15a7.500 7.500 0 1 0 0-15M12 8V12L14.500 14",
        "datastore" to of(Category.Storage),
        "paging" to "M7 5H17M5 9.500H19M5 14H19M8 18.500H16",
        "camerax" to "M7 7.500H8.500L10 5.500H14L15.500 7.500H17a2.500 2.500 0 0 1 2.500 2.500V16a2.500 2.500 0 0 1-2.500 2.500H7a2.500 2.500 0 0 1-2.500-2.500V10a2.500 2.500 0 0 1 2.500-2.500M12 10a3 3 0 1 0 0 6a3 3 0 1 0 0-6",
        "biometric" to "M6 9.500a6.500 6.500 0 0 1 12 0M5.500 13.500a6.500 6.500 0 0 1 13 0V15M8.500 18V13.500a3.500 3.500 0 0 1 7 0V18.500M12 13.500V19.500",
        "glance" to "M7 4.500h10a2.500 2.500 0 0 1 2.500 2.500V17a2.500 2.500 0 0 1-2.500 2.500H7a2.500 2.500 0 0 1-2.500-2.500V7a2.500 2.500 0 0 1 2.500-2.500M4.500 11H19.500M12 11V19.500",
        "browser" to "M7 5.500h10a2.500 2.500 0 0 1 2.500 2.500V16a2.500 2.500 0 0 1-2.500 2.500H7a2.500 2.500 0 0 1-2.500-2.500V8a2.500 2.500 0 0 1 2.500-2.500M4.500 9.500H19.500M7 7.500v.1M9.250 7.500v.1",
        "webkit" to of(Category.Network),
        "splash" to "M13 4L6.500 13.500H11.500L11 20L17.500 10.500H12.500Z",
        "profileinstaller" to "M5.500 17a7.500 7.500 0 1 1 13 0M12 13.500L15.500 9",
    )

    fun of(tech: Tech) = byId[tech.id] ?: of(tech.category)

    private fun of(category: Category) = when (category) {
        Category.Framework -> Layers
        Category.Language -> "M9 7.500L4.500 12L9 16.500M15 7.500L19.500 12L15 16.500"
        Category.Interface -> "M12 4.500a7.500 7.500 0 1 0 0 15c1.500 0 1.500-1.500 1-2.250c-.75-1.250 0-2.750 1.500-2.750H17a2.500 2.500 0 0 0 2.500-2.500a7.500 7.500 0 0 0-7.500-7.500M8.500 11v.1M11 8v.1M15 8.750v.1"
        Category.Jetpack -> "M12 4c3 2.500 4 6 3.500 10h-7C8 10 9 6.500 12 4M8.500 11L5.500 14.500V17.500L8.500 16M15.500 11L18.500 14.500V17.500L15.500 16M12 17v3"
        Category.Network -> "M12 4a8 8 0 1 0 0 16a8 8 0 1 0 0-16M4 12H20M12 4c5 5 5 11 0 16M12 4c-5 5-5 11 0 16"
        Category.Storage -> "M5 7c0-3.300 14-3.300 14 0s-14 3.300-14 0V17c0 3.300 14 3.300 14 0V7M5 12c0 3.300 14 3.300 14 0"
        Category.Media -> "M8.500 5h7a3.500 3.500 0 0 1 3.500 3.500v7a3.500 3.500 0 0 1-3.500 3.500h-7a3.500 3.500 0 0 1-3.500-3.500v-7a3.500 3.500 0 0 1 3.500-3.500M5.500 16.500L10 12L16.500 18.500M14.500 9v.1"
        Category.Google -> "M8 18.500a4 4 0 0 1-.5-8a5 5 0 0 1 9.600 1a3.500 3.500 0 0 1-.6 7z"
        Category.Analytics -> "M5.500 19V13.500M10 19V8.500M14.500 19V11.500M19 19V5"
        Category.Ads -> "M5 10v4l9 4V6zM17.500 9.500c1.500 1.500 1.500 3.500 0 5M7.500 15.500V19"
        Category.Services -> "M7.500 9h9l1 8.500a2 2 0 0 1-2 2h-7a2 2 0 0 1-2-2zM9 11V8a3 3 0 0 1 6 0v3"
        Category.Utility -> "M5 8H13M17 8H19M15 6a2 2 0 1 0 0 4a2 2 0 1 0 0-4M5 16H7M11 16H19M9 14a2 2 0 1 0 0 4a2 2 0 1 0 0-4"
    }
}

private val parsed = HashMap<String, Path>()

/** Composition runs on the main thread, so a plain map is enough. */
private fun pathOf(data: String): Path = parsed.getOrPut(data) { PathParser().parsePathString(data).toPath() }

/** Draws a 24-grid path, stroked for line icons or filled for brand marks. */
@Composable
fun Glyph(data: String, modifier: Modifier = Modifier, size: Dp = 18.dp, color: Color = Tone.Ink, filled: Boolean = false, weight: Dp = 1.25.dp) {
    val path = remember(data) { pathOf(data) }
    Canvas(modifier.size(size)) {
        val s = this.size.minDimension / 24f
        scale(s, Offset.Zero) {
            drawPath(path, color, style = if (filled) Fill else Stroke(weight.toPx() / s, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}

/** Viewfinder corners around a line. While [active] the line sweeps and the corners breathe with it; then it glides back to centre. */
@Composable
fun ScanGlyph(active: Boolean, modifier: Modifier = Modifier, size: Dp = 22.dp) {
    val frame = remember { pathOf(Line.Frame) }
    val sweep = remember { Animatable(0f) }
    LaunchedEffect(active) {
        while (active) {
            sweep.animateTo(-1f, tween(620, easing = Motion.InOut))
            sweep.animateTo(1f, tween(620, easing = Motion.InOut))
        }
        sweep.animateTo(0f, Motion.soft())
    }
    Canvas(modifier.size(size)) {
        val s = this.size.minDimension / 24f
        val away = abs(sweep.value).coerceAtMost(1f)
        val stroke = 1.35.dp.toPx() / s
        scale(s, Offset.Zero) {
            scale(1f + 0.07f * away, Offset(12f, 12f)) {
                drawPath(frame, Tone.Ink, style = Stroke(stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
            val y = 12f + 4.5f * sweep.value
            val reach = 5.5f - 1.2f * away // shorter near the edges, where the corners curve in
            drawLine(Tone.Ink, Offset(12f - reach, y), Offset(12f + reach, y), stroke, StrokeCap.Round)
        }
    }
}

@Composable
fun TechGlyph(tech: Tech, size: Dp, color: Color = Tone.Ink) {
    val brand = tech.brand?.let(BrandPaths::get)
    if (brand != null) Glyph(brand, size = size, color = color, filled = true)
    else Glyph(Line.of(tech), size = size * 1.12f, color = color)
}

@Composable
fun TechTile(tech: Tech, modifier: Modifier = Modifier, size: Dp = 38.dp) {
    Box(modifier.size(size).tile(if (size > 60.dp) Shapes.Card else Shapes.Tile, lift = 8.dp), Alignment.Center) {
        TechGlyph(tech, size * 0.42f)
    }
}

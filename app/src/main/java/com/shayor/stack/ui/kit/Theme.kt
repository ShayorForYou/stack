package com.shayor.stack.ui.kit

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.spring
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.shayor.stack.R

object Tone {
    val Ink = Color(0xFF0B0B0D)
    val Muted = Color(0xFF5C626B)
    val Faint = Color(0xFF7B828C)
    val Hair = Color(0x140B0B0D)
    val Gold = Color(0xFFEDBE68)
    val GoldLine = Color(0xFFD9982A)
    val GoldText = Color(0xFF85590C)
    val Blue = Color(0xFF5B8BCB)
    val BlueText = Color(0xFF3A66A0)
    val Mist = Color(0xFFB9C3D0)
}

private fun outfit(weight: Int) =
    Font(R.font.outfit, FontWeight(weight), variationSettings = FontVariation.Settings(FontVariation.weight(weight)))

private val Outfit = FontFamily(outfit(300), outfit(400), outfit(500))

private fun type(size: Float, weight: Int = 400, tracking: Float = 0f, line: Float = 1.3f) = TextStyle(
    fontFamily = Outfit,
    fontSize = size.sp,
    fontWeight = FontWeight(weight),
    letterSpacing = tracking.em,
    lineHeight = line.em,
    lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
    color = Tone.Ink,
)

object Type {
    val Hero = type(50f, 400, -0.035f, 1.1f)
    val Large = type(17f, 400, -0.01f)
    val Title = type(14f)
    val Body = type(13f)
    val Meta = type(10.5f, 400, 0.005f)
    val Tiny = type(10f, 500, 0.01f)
}

object Motion {
    /** Fast start, long soft landing. Used for everything that enters. */
    val Out = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)
    val InOut = CubicBezierEasing(0.65f, 0f, 0.35f, 1f)
    fun <T> soft() = spring<T>(dampingRatio = 0.86f, stiffness = 260f)
    fun <T> lively() = spring<T>(dampingRatio = 0.62f, stiffness = 420f)
}

/** Rounded rectangle whose curvature eases in, like the panels in modern device hardware. */
class Squircle(private val radius: Dp) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val half = size.minDimension / 2
        val r = with(density) { radius.toPx() }.coerceAtMost(half)
        if (r <= 0f) return Outline.Rectangle(androidx.compose.ui.geometry.Rect(0f, 0f, size.width, size.height))
        val e = (r * 1.5f).coerceAtMost(half).coerceAtLeast(r) // where the straight edge ends
        // Control distance chosen so the curve passes through the same diagonal point as a circular corner.
        val c = e * ((8f * 0.29289f * r / e - 1f) / 3f)
        val w = size.width
        val h = size.height
        return Outline.Generic(Path().apply {
            moveTo(e, 0f)
            lineTo(w - e, 0f); cubicTo(w - c, 0f, w, c, w, e)
            lineTo(w, h - e); cubicTo(w, h - c, w - c, h, w - e, h)
            lineTo(e, h); cubicTo(c, h, 0f, h - c, 0f, h - e)
            lineTo(0f, e); cubicTo(0f, c, c, 0f, e, 0f)
            close()
        })
    }

    override fun equals(other: Any?) = other is Squircle && other.radius == radius
    override fun hashCode() = radius.hashCode()
}

object Shapes {
    val Panel = Squircle(30.dp)
    val Card = Squircle(22.dp)
    val Row = Squircle(20.dp)
    val Tile = Squircle(14.dp)
    val Pill = Squircle(100.dp)
    val Chip = Squircle(7.dp)
}

@Composable
fun Label(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = Type.Body,
    color: Color = Tone.Ink,
    align: TextAlign = TextAlign.Start,
    maxLines: Int = 1,
) {
    BasicText(
        text = text,
        modifier = modifier,
        style = style.copy(color = color, textAlign = align),
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
    )
}

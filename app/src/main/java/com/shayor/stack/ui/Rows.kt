package com.shayor.stack.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.shayor.stack.data.AppReport
import com.shayor.stack.data.Catalog
import com.shayor.stack.data.Found
import com.shayor.stack.data.Tech
import com.shayor.stack.ui.kit.AppIcon
import com.shayor.stack.ui.kit.Label
import com.shayor.stack.ui.kit.Shapes
import com.shayor.stack.ui.kit.TechTile
import com.shayor.stack.ui.kit.Tone
import com.shayor.stack.ui.kit.Type
import com.shayor.stack.ui.kit.glass
import com.shayor.stack.ui.kit.pressable
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

/** The one list row used across the app: tile, two lines, trailing value. */
@Composable
fun ListRow(
    title: String,
    meta: @Composable () -> Unit,
    value: String,
    modifier: Modifier = Modifier,
    unit: String? = null,
    onClick: () -> Unit,
    tile: @Composable () -> Unit,
) {
    Row(
        modifier.fillMaxWidth().pressable(Shapes.Row, onClick = onClick).height(62.dp).glass(Shapes.Row, 0.9f).padding(start = 12.dp, end = 16.dp),
        Arrangement.spacedBy(12.dp), Alignment.CenterVertically,
    ) {
        tile()
        Column(Modifier.weight(1f), Arrangement.spacedBy(2.dp)) {
            Label(title, style = Type.Body)
            meta()
        }
        Column(horizontalAlignment = Alignment.End) {
            Label(value, style = Type.Title)
            if (unit != null) Label(unit, style = Type.Meta, color = Tone.Muted)
        }
    }
}

@Composable
fun AppRow(app: AppReport, modifier: Modifier = Modifier, value: String = "${app.libraryCount}", unit: String? = libs(app), found: Found? = null, onClick: () -> Unit) {
    ListRow(
        title = app.label, value = value, unit = unit, modifier = modifier, onClick = onClick,
        meta = {
            if (found?.name != null) Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Label(found.name, Modifier.weight(1f, fill = false), Type.Meta)
                Label(found.version ?: "Found inside", style = Type.Meta, color = if (found.version == null) Tone.Muted else Tone.GoldText)
            } else Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Label(ago(app.updated), style = Type.Meta, color = Tone.Muted)
                Label(Catalog[app.framework]?.name.orEmpty(), style = Type.Meta, color = frameworkInk(app.framework))
            }
        },
    ) { AppIcon(app.pkg, Modifier.shared("app-${app.pkg}")) }
}

fun libs(app: AppReport) = if (app.libraryCount == 1) "lib" else "libs"

@Composable
fun TechRow(tech: Tech, note: String, count: Int, modifier: Modifier = Modifier, onClick: () -> Unit) {
    ListRow(
        title = tech.name, value = "$count", unit = if (count == 1) "app" else "apps", modifier = modifier, onClick = onClick,
        meta = { Label(note, style = Type.Meta, color = Tone.Muted) },
    ) { Box(Modifier.shared("tech-${tech.id}")) { TechTile(tech) } }
}

/** Matches the chart: blue for native, gold for cross-platform. */
fun frameworkInk(id: String) = if (Catalog.isNative(id)) Tone.BlueText else Tone.GoldText

private val dateFormat: DateTimeFormatter get() = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.getDefault())

fun ago(millis: Long): String {
    if (millis == 0L) return "From a file"
    val day = Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDate()
    return when (val days = ChronoUnit.DAYS.between(day, LocalDate.now())) {
        0L -> "Today"
        1L -> "Yesterday"
        in 2..6 -> "$days days ago"
        // Preinstalled apps carry a placeholder build date from 2009 or earlier.
        else -> if (day.year < 2010) "Preinstalled" else dateFormat.format(day)
    }
}

fun bytes(value: Long): String = when {
    value >= 1L shl 30 -> "%.1f GB".format(value / (1 shl 30).toDouble())
    value >= 10L shl 20 -> "${value shr 20} MB"
    value >= 1L shl 20 -> "%.1f MB".format(value / (1 shl 20).toDouble())
    value > 0 -> "${maxOf(1, value shr 10)} KB"
    else -> "0"
}

fun androidName(sdk: Int): String = when (sdk) {
    in 1..20 -> "4.x"
    21 -> "5.0"; 22 -> "5.1"; 23 -> "6"; 24 -> "7.0"; 25 -> "7.1"; 26 -> "8.0"; 27 -> "8.1"
    28 -> "9"; 29 -> "10"; 30 -> "11"; 31 -> "12"; 32 -> "12L"
    else -> "${sdk - 20}"
}

package com.shayor.stack.data

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.roundToInt

/** A technology together with the apps that use it. */
data class Usage(val tech: Tech, val apps: List<AppReport>)

data class Stats(
    /** Each app counted once, under the framework it is built with. */
    val frameworks: List<Usage> = emptyList(),
    val libraries: List<Usage> = emptyList(),
    val nativePercent: Int = 0,
) {
    companion object {
        fun of(apps: List<AppReport>): Stats {
            val byFramework = apps.groupBy { it.framework }
            val byLibrary = LinkedHashMap<String, MutableList<AppReport>>()
            apps.forEach { app -> app.hits.forEach { byLibrary.getOrPut(it.id) { mutableListOf() } += app } }
            val order = compareByDescending<Usage> { it.apps.size }.thenBy { it.tech.name }
            return Stats(
                frameworks = byFramework.mapNotNull { (id, list) -> Catalog[id]?.let { Usage(it, list) } }.sortedWith(order),
                libraries = byLibrary.mapNotNull { (id, list) ->
                    Catalog[id]?.takeIf { it.category != Category.Framework }?.let { Usage(it, list) }
                }.sortedWith(order),
                nativePercent = if (apps.isEmpty()) 0 else (apps.count { Catalog.isNative(it.framework) } * 100f / apps.size).roundToInt(),
            )
        }
    }
}

enum class Span(val label: String) { Days("Days"), Weeks("Weeks"), Months("Months") }

/** App updates inside one step of the timeline. [slots] splits the same total into seven equal slices of time. */
data class Bucket(val top: String, val bottom: String, val native: Int, val cross: Int, val slots: List<Int>) {
    val total get() = native + cross
}

object Timeline {
    const val BUCKETS = 7
    const val SLOTS = 7

    fun of(apps: List<AppReport>, span: Span, now: Instant = Instant.now(), zone: ZoneId = ZoneId.systemDefault()): List<Bucket> {
        val today = now.atZone(zone).toLocalDate()
        val starts: List<LocalDate> = (0..BUCKETS).map { i ->
            val back = (BUCKETS - 1 - i).toLong()
            when (span) {
                Span.Days -> today.minusDays(back)
                Span.Weeks -> today.minusDays(6).minusWeeks(back)
                Span.Months -> today.withDayOfMonth(1).minusMonths(back)
            }
        }
        val edges = starts.map { it.atStartOfDay(zone).toInstant().toEpochMilli() }
        return (0 until BUCKETS).map { i ->
            val from = edges[i]
            val length = edges[i + 1] - from
            val inside = apps.filter { it.updated in from until edges[i + 1] }
            val slots = MutableList(SLOTS) { 0 }
            inside.forEach { slots[((it.updated - from) * SLOTS / length).toInt()]++ }
            val native = inside.count { Catalog.isNative(it.framework) }
            val day = starts[i]
            val month = day.month.getDisplayName(TextStyle.SHORT, Locale.getDefault())
            Bucket(
                top = if (span == Span.Months) month else day.dayOfMonth.toString(),
                bottom = when (span) {
                    Span.Days -> day.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault())
                    Span.Weeks -> month
                    Span.Months -> day.year.toString()
                },
                native = native,
                cross = inside.size - native,
                slots = slots,
            )
        }
    }

    /** The closest view that has something to show. */
    fun bestSpan(apps: List<AppReport>, now: Instant = Instant.now(), zone: ZoneId = ZoneId.systemDefault()): Span =
        Span.entries.firstOrNull { span -> of(apps, span, now, zone).count { it.total > 0 } >= 3 } ?: Span.Months
}

package com.shayor.stack.data

import java.time.Instant

enum class ExportFormat(val label: String, val mime: String, val extension: String) {
    Csv("CSV", "text/csv", "csv"),
    Json("JSON", "application/json", "json"),
}

object Export {
    fun write(format: ExportFormat, apps: List<AppReport>, now: Instant = Instant.now()): String {
        val sorted = apps.sortedBy { it.label.lowercase() }
        return if (format == ExportFormat.Csv) csv(sorted) else json(sorted, now)
    }

    /** One line per thing found in an app, so a spreadsheet can filter by library as easily as by app. */
    private fun csv(apps: List<AppReport>) = buildString {
        fun line(vararg cells: Any?) = append(cells.joinToString(",") { cell(it?.toString().orEmpty()) }).append("\r\n")
        line("app", "package", "app_version", "updated", "framework", "size_bytes", "kind", "name", "version", "found_by")
        apps.forEach { app ->
            fun row(kind: String, name: String, version: String?, evidence: String? = null) = line(
                app.label, app.pkg, app.version, Instant.ofEpochMilli(app.updated), Catalog[app.framework]?.name, app.size.total, kind, name, version, evidence,
            )
            if (app.hits.isEmpty()) row("framework", Catalog[app.framework]?.name.orEmpty(), null)
            app.hits.forEach { hit ->
                val tech = Catalog[hit.id] ?: return@forEach
                row(if (tech.category == Category.Framework) "framework" else "library", tech.name, hit.version, hit.evidence)
            }
            app.packages?.let { set -> set.items.forEach { row(set.kind.name.lowercase(), it.name, it.version) } }
            app.moduleSet?.items?.forEach { row("maven", it.name, it.version) }
        }
    }

    private val PLAIN = Regex("[\\w@./+ -]*")

    /** App names come from strangers, so a cell that a spreadsheet could run as a formula is turned into text. */
    private fun cell(text: String): String {
        val safe = if (text.isNotEmpty() && text[0] in "=+-@\t\r" && !PLAIN.matches(text)) "'$text" else text
        return if (safe.any { it in ",\"\r\n" }) "\"${safe.replace("\"", "\"\"")}\"" else safe
    }

    private fun json(apps: List<AppReport>, now: Instant) = buildString {
        fun items(set: PackageSet?) = set?.items?.map { mapOf("name" to it.name, "version" to it.version) }.orEmpty()
        value(
            mapOf(
                "exported" to now.toString(),
                "apps" to apps.map { app ->
                    mapOf(
                        "name" to app.label, "package" to app.pkg, "version" to app.version,
                        "installed" to Instant.ofEpochMilli(app.installed).toString(), "updated" to Instant.ofEpochMilli(app.updated).toString(),
                        "minSdk" to app.minSdk, "targetSdk" to app.targetSdk, "framework" to Catalog[app.framework]?.name,
                        "gradlePlugin" to app.buildTool, "abis" to app.abis,
                        "size" to mapOf("code" to app.size.code, "native" to app.size.native, "assets" to app.size.assets, "resources" to app.size.resources),
                        "libraries" to app.hits.mapNotNull { hit ->
                            Catalog[hit.id]?.let {
                                mapOf("name" to it.name, "category" to it.category.label, "version" to hit.version, "foundBy" to hit.evidence)
                            }
                        },
                        "packageManager" to app.packages?.kind?.label, "packages" to items(app.packages), "modules" to items(app.moduleSet),
                    )
                },
            ),
            0,
        )
        append('\n')
    }

    private fun StringBuilder.value(value: Any?, depth: Int) {
        fun <T> block(open: Char, close: Char, items: Collection<T>, item: (T) -> Unit) {
            append(open)
            items.forEachIndexed { i, it ->
                append(if (i == 0) "\n" else ",\n").append("  ".repeat(depth + 1))
                item(it)
            }
            if (items.isNotEmpty()) append('\n').append("  ".repeat(depth))
            append(close)
        }
        when (value) {
            is Map<*, *> -> block('{', '}', value.entries) { (key, inner) -> text(key.toString()); append(": "); value(inner, depth + 1) }
            is List<*> -> block('[', ']', value) { value(it, depth + 1) }
            is Number -> append(value)
            null -> append("null")
            else -> text(value.toString())
        }
    }

    private fun StringBuilder.text(text: String) {
        append('"')
        text.forEach {
            when {
                it == '"' || it == '\\' -> append('\\').append(it)
                it < ' ' || it == '\u2028' || it == '\u2029' || it.isSurrogate() -> append("\\u%04x".format(it.code))
                else -> append(it)
            }
        }
        append('"')
    }
}

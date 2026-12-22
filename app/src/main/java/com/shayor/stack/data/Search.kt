package com.shayor.stack.data

/** An app that answers a search. [name] is what matched inside it, or null when the app itself did. */
data class Found(val app: AppReport, val rank: Int, val name: String? = null, val version: String? = null)

object Search {
    /** Looks at app names first, then at everything inside the apps. Keeps the order of [apps] within equally good matches. */
    fun apps(apps: List<AppReport>, query: String): List<Found> {
        val q = query.trim()
        if (q.isEmpty()) return apps.map { Found(it, 0) }
        return apps.mapNotNull { find(it, q) }.sortedBy { it.rank }
    }

    private fun find(app: AppReport, q: String): Found? {
        if (app.label.startsWith(q, true) || app.label.contains(" $q", true)) return Found(app, 0)
        val inside = if (q.length < 2) null else inside(app, q)
        if (inside != null && inside.rank < CONTAINS) return inside
        if (app.label.contains(q, true) || app.pkg.contains(q, true)) return Found(app, 3)
        return inside
    }

    private fun inside(app: AppReport, q: String): Found? {
        var best: Found? = null
        fun offer(name: String, version: String?) {
            val rank = when {
                name.equals(q, true) -> 1
                name.startsWith(q, true) -> 2
                name.contains(q, true) -> CONTAINS
                else -> return
            }
            val now = best
            // Between equally good names, one with a version tells the reader more.
            if (now == null || rank < now.rank || (rank == now.rank && now.version == null && version != null)) best = Found(app, rank, name, version)
        }
        app.hits.forEach { hit -> Catalog[hit.id]?.let { offer(it.name, hit.version) } }
        app.packages?.items?.forEach { offer(it.name, it.version) }
        app.moduleSet?.items?.forEach { offer(it.name.substringAfter(':'), it.version) }
        return best
    }

    private const val CONTAINS = 4
}

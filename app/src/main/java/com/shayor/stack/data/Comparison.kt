package com.shayor.stack.data

/** Something at least one of two apps contains, with the version each of them has. */
data class Compared(val name: String, val a: String?, val b: String?, val tech: String? = null) {
    val differs get() = a != null && b != null && a != b
}

data class Comparison(val shared: List<Compared>, val onlyA: List<Compared>, val onlyB: List<Compared>) {
    companion object {
        fun of(a: AppReport, b: AppReport): Comparison {
            val left = contents(a)
            val right = contents(b)
            // Different versions are what the reader came for, so they lead.
            val shared = left.keys.filter { it in right }.map { Compared(it.name, left[it], right[it], it.tech) }.sortedByDescending { it.differs }
            return Comparison(
                shared = shared,
                onlyA = left.keys.filter { it !in right }.map { Compared(it.name, left[it], null, it.tech) },
                onlyB = right.keys.filter { it !in left }.map { Compared(it.name, null, right[it], it.tech) },
            )
        }

        private data class Key(val name: String, val tech: String?)

        /** Libraries, then packages; a package that is also a known library keeps to its library. */
        private fun contents(app: AppReport): Map<Key, String?> = buildMap {
            app.hits.forEach { hit -> Catalog[hit.id]?.let { put(Key(it.name, it.id), hit.version) } }
            app.packages?.items?.forEach { put(Key(it.name, null), it.version) }
        }
    }
}

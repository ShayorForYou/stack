package com.shayor.stack.data

import java.io.File

enum class ChangeKind { Added, Updated, Removed }

/** One difference between two versions of an app. [tech] is the catalog id when the thing has a page of its own. */
data class Change(val kind: ChangeKind, val name: String, val from: String?, val to: String?, val tech: String? = null) {
    /** Some updates return to an earlier version of a library. */
    val stepsBack get() = kind == ChangeKind.Updated && from != null && to != null && compareVersions(to, from) < 0
}

/** Compares the numbers in two versions; with equal numbers a pre-release comes before the release. */
internal fun compareVersions(a: String, b: String): Int {
    fun numbers(text: String) = text.substringBefore('-').substringBefore('+').split('.').map { part -> part.takeWhile(Char::isDigit).toLongOrNull() ?: 0 }
    val x = numbers(a)
    val y = numbers(b)
    for (i in 0 until maxOf(x.size, y.size)) {
        val order = (x.getOrNull(i) ?: 0).compareTo(y.getOrNull(i) ?: 0)
        if (order != 0) return order
    }
    val early = '-' in a
    return when {
        early == '-' in b -> a.compareTo(b)
        early -> -1
        else -> 1
    }
}

/** What one update did to an app. */
data class AppUpdate(
    val pkg: String,
    val label: String,
    val from: String,
    val to: String,
    val at: Long,
    val sizeBefore: Long,
    val sizeAfter: Long,
    val changes: List<Change>,
) {
    val growth get() = sizeAfter - sizeBefore

    companion object {
        /** Null when [new] is not an update of [old], or the same version built again. */
        fun between(old: AppReport, new: AppReport): AppUpdate? {
            if (old.pkg != new.pkg || new.updated <= old.updated) return null
            val changes = libraries(old, new) + packages(old.packages, new.packages)
            if (changes.isEmpty() && old.version == new.version) return null
            return AppUpdate(new.pkg, new.label, old.version, new.version, new.updated, old.size.total, new.size.total, changes.sortedBy { it.kind })
        }

        private fun libraries(old: AppReport, new: AppReport) =
            diff(old.hits.associate { it.id to it.version }, new.hits.associate { it.id to it.version }) { kind, id, from, to ->
                Catalog[id]?.let { Change(kind, it.name, from, to, id) }
            }

        private fun packages(old: PackageSet?, new: PackageSet?): List<Change> {
            // A debug build lists its packages differently from a release build, so comparing the two proves nothing.
            if (old == null || new == null || old.kind != new.kind || (old.versioned == 0) != (new.versioned == 0)) return emptyList()
            return diff(old.items.associate { it.name to it.version }, new.items.associate { it.name to it.version }) { kind, name, from, to ->
                Change(kind, name, from, to)
            }
        }

        private inline fun diff(
            old: Map<String, String?>, new: Map<String, String?>, change: (ChangeKind, String, String?, String?) -> Change?,
        ): List<Change> = buildList {
            new.forEach { (key, to) ->
                val from = old[key]
                when {
                    key !in old -> change(ChangeKind.Added, key, null, to)?.let(::add)
                    // A version that appears or disappears says more about the build than about the library.
                    from != null && to != null && from != to -> change(ChangeKind.Updated, key, from, to)?.let(::add)
                }
            }
            old.forEach { (key, from) -> if (key !in new) change(ChangeKind.Removed, key, from, null)?.let(::add) }
        }
    }
}

/** The updates seen so far, newest first. */
class UpdateHistory(file: File) {
    private val disk = DiskList(
        file, listOf(1),
        read = {
            AppUpdate(
                readUTF(), readUTF(), readUTF(), readUTF(), readLong(), readLong(), readLong(),
                list { Change(ChangeKind.valueOf(readUTF()), readUTF(), optional(), optional(), optional()) },
            )
        },
        write = { u ->
            writeUTF(u.pkg); writeUTF(u.label); writeUTF(u.from); writeUTF(u.to)
            writeLong(u.at); writeLong(u.sizeBefore); writeLong(u.sizeAfter)
            list(u.changes) { writeUTF(it.kind.name); writeUTF(it.name); optional(it.from); optional(it.to); optional(it.tech) }
        },
    )

    fun load(): List<AppUpdate> = disk.load()

    fun add(old: List<AppUpdate>, new: List<AppUpdate>): List<AppUpdate> {
        if (new.isEmpty()) return old
        return (new + old).distinctBy { it.pkg to it.at }.sortedByDescending { it.at }.take(LIMIT).also(disk::save)
    }

    private companion object {
        const val LIMIT = 150
    }
}

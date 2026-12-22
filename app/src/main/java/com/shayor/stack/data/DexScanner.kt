package com.shayor.stack.data

/**
 * Finds which catalog prefixes are present among the classes a dex file *defines*. Only the type table and the
 * class table are walked, so a full app takes milliseconds. Referenced-but-absent classes are ignored on
 * purpose: libraries often probe for each other and that must not count as usage.
 */
class DexScanner(prefixes: Map<String, List<String>>) {

    private class Node {
        val next = arrayOfNulls<Node>(128)
        var ids: MutableList<String>? = null
        var prefix: String = ""
    }

    private val root = Node()

    init {
        prefixes.forEach { (id, list) ->
            list.forEach { prefix ->
                var node = root
                prefix.forEach { c -> node = node.next[c.code] ?: Node().also { node.next[c.code] = it } }
                node.prefix = prefix
                (node.ids ?: mutableListOf<String>().also { node.ids = it }) += id
            }
        }
    }

    /** Adds `id -> matched prefix` to [found]. Malformed input is ignored rather than thrown. */
    fun scan(dex: ByteArray, found: MutableMap<String, String>) {
        var base = 0
        // Dex 041 packs several dex files into one container, one header after another.
        while (base + HEADER <= dex.size && dex[base] == 'd'.code.toByte() && dex[base + 1] == 'e'.code.toByte()) {
            try {
                scanOne(dex, base, found)
            } catch (_: IndexOutOfBoundsException) {
                return
            }
            val size = dex.int(base + 0x20)
            if (size <= 0 || size > dex.size - base) return
            base += size
        }
    }

    private fun scanOne(d: ByteArray, base: Int, found: MutableMap<String, String>) {
        val stringIds = base + d.int(base + 0x3C)
        val typeIds = base + d.int(base + 0x44)
        val classCount = d.int(base + 0x60)
        val classDefs = base + d.int(base + 0x64)
        for (i in 0 until classCount) {
            val type = d.int(classDefs + i * 32)
            val string = d.int(typeIds + type * 4)
            var p = d.int(stringIds + string * 4)
            while (d[p] < 0) p++ // the uleb128 length ends at the first byte without the high bit
            p++
            if (d[p++] != 'L'.code.toByte()) continue
            var node = root
            while (true) {
                val c = d[p++].toInt()
                node = (if (c > 0) node.next[c] else null) ?: break
                node.ids?.forEach { id -> if (id !in found) found[id] = node.prefix }
            }
        }
    }

    private companion object {
        const val HEADER = 0x70
    }
}

internal fun ByteArray.int(at: Int): Int =
    (this[at].toInt() and 0xFF) or
        ((this[at + 1].toInt() and 0xFF) shl 8) or
        ((this[at + 2].toInt() and 0xFF) shl 16) or
        ((this[at + 3].toInt() and 0xFF) shl 24)

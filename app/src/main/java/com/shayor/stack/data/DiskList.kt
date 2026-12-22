package com.shayor.stack.data

import android.util.AtomicFile
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.File
import java.io.IOException

/** A list on disk that is always replaced as a whole. The [stamp] in front rejects files from another format. */
internal class DiskList<T>(
    file: File,
    private val stamp: List<Int>,
    private val read: DataInputStream.() -> T,
    private val write: DataOutputStream.(T) -> Unit,
) {
    private val file = AtomicFile(file)

    /** Missing, damaged and outdated files all count as empty. */
    fun load(): List<T> = try {
        DataInputStream(ByteArrayInputStream(file.readFully())).use { input ->
            if (stamp.any { it != input.readInt() }) emptyList() else input.list { read(input) }
        }
    } catch (_: IOException) {
        emptyList()
    } catch (_: IllegalArgumentException) {
        emptyList()
    }

    fun save(items: List<T>) {
        val bytes = ByteArrayOutputStream().also { buffer ->
            DataOutputStream(buffer).use { out ->
                stamp.forEach(out::writeInt)
                out.list(items) { write(out, it) }
            }
        }.toByteArray()
        val stream = try {
            file.startWrite()
        } catch (_: IOException) {
            return // a full disk only costs another scan
        }
        try {
            stream.write(bytes)
            file.finishWrite(stream)
        } catch (_: IOException) {
            file.failWrite(stream)
        }
    }
}

internal inline fun <T> DataInputStream.list(item: () -> T): List<T> = List(readInt()) { item() }
internal fun DataInputStream.optional(): String? = readUTF().ifEmpty { null }
internal inline fun <T> DataOutputStream.list(items: List<T>, item: (T) -> Unit) {
    writeInt(items.size)
    items.forEach(item)
}
internal fun DataOutputStream.optional(value: String?) = writeUTF(value.orEmpty())

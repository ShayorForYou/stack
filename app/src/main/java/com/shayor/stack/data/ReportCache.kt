package com.shayor.stack.data

import android.util.AtomicFile
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.File
import java.io.IOException

/** Finished reports on disk, so only new or updated apps are read again on the next launch. */
class ReportCache(file: File) {
    private val file = AtomicFile(file)

    fun load(): List<AppReport> = try {
        DataInputStream(ByteArrayInputStream(file.readFully())).use { it.reports() }
    } catch (_: IOException) {
        emptyList() // missing or from an older format: everything is simply scanned again
    }

    fun save(reports: List<AppReport>) {
        val bytes = ByteArrayOutputStream().also { DataOutputStream(it).use { out -> out.reports(reports) } }.toByteArray()
        val stream = try {
            file.startWrite()
        } catch (_: IOException) {
            return // the cache is an optimisation; a full disk only costs a rescan
        }
        try {
            stream.write(bytes)
            file.finishWrite(stream)
        } catch (_: IOException) {
            file.failWrite(stream)
        }
    }

    private fun DataInputStream.reports(): List<AppReport> {
        if (readInt() != FORMAT || readInt() != Catalog.VERSION) return emptyList()
        return list {
            AppReport(
                pkg = readUTF(), label = readUTF(), version = readUTF(), installed = readLong(), updated = readLong(),
                minSdk = readInt(), targetSdk = readInt(), framework = readUTF(),
                hits = list { Hit(readUTF(), optional(), readUTF()) },
                modules = list { Module(readUTF(), readUTF()) },
                size = SizeSplit(readLong(), readLong(), readLong(), readLong()),
                abis = list { readUTF() }, buildTool = optional(),
                packages = optional()?.let { kind -> PackageSet(PackageKind.valueOf(kind), list { Package(readUTF(), optional()) }) },
            )
        }
    }

    private fun DataOutputStream.reports(reports: List<AppReport>) {
        writeInt(FORMAT)
        writeInt(Catalog.VERSION)
        list(reports) { r ->
            writeUTF(r.pkg); writeUTF(r.label); writeUTF(r.version); writeLong(r.installed); writeLong(r.updated)
            writeInt(r.minSdk); writeInt(r.targetSdk); writeUTF(r.framework)
            list(r.hits) { writeUTF(it.id); optional(it.version); writeUTF(it.evidence) }
            list(r.modules) { writeUTF(it.name); writeUTF(it.version) }
            writeLong(r.size.code); writeLong(r.size.native); writeLong(r.size.assets); writeLong(r.size.resources)
            list(r.abis) { writeUTF(it) }
            optional(r.buildTool)
            optional(r.packages?.kind?.name)
            r.packages?.let { set -> list(set.items) { writeUTF(it.name); optional(it.version) } }
        }
    }

    private inline fun <T> DataInputStream.list(item: () -> T): List<T> = List(readInt()) { item() }
    private fun DataInputStream.optional(): String? = readUTF().ifEmpty { null }
    private inline fun <T> DataOutputStream.list(items: List<T>, item: (T) -> Unit) {
        writeInt(items.size)
        items.forEach(item)
    }
    private fun DataOutputStream.optional(value: String?) = writeUTF(value.orEmpty())

    private companion object {
        const val FORMAT = 2
    }
}

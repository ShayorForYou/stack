package com.shayor.stack.data

import java.io.File

/** Finished reports on disk, so only new or updated apps are read again on the next launch. */
class ReportCache(file: File) {
    private val disk = DiskList(
        file, listOf(FORMAT, Catalog.VERSION),
        read = {
            AppReport(
                pkg = readUTF(), label = readUTF(), version = readUTF(), installed = readLong(), updated = readLong(),
                minSdk = readInt(), targetSdk = readInt(), framework = readUTF(),
                hits = list { Hit(readUTF(), optional(), readUTF()) },
                modules = list { Module(readUTF(), readUTF()) },
                size = SizeSplit(readLong(), readLong(), readLong(), readLong()),
                abis = list { readUTF() }, buildTool = optional(),
                packages = optional()?.let { kind -> PackageSet(PackageKind.valueOf(kind), list { Package(readUTF(), optional()) }) },
            )
        },
        write = { r ->
            writeUTF(r.pkg); writeUTF(r.label); writeUTF(r.version); writeLong(r.installed); writeLong(r.updated)
            writeInt(r.minSdk); writeInt(r.targetSdk); writeUTF(r.framework)
            list(r.hits) { writeUTF(it.id); optional(it.version); writeUTF(it.evidence) }
            list(r.modules) { writeUTF(it.name); writeUTF(it.version) }
            writeLong(r.size.code); writeLong(r.size.native); writeLong(r.size.assets); writeLong(r.size.resources)
            list(r.abis) { writeUTF(it) }
            optional(r.buildTool)
            optional(r.packages?.kind?.name)
            r.packages?.let { set -> list(set.items) { writeUTF(it.name); optional(it.version) } }
        },
    )

    fun load(): List<AppReport> = disk.load()

    fun save(reports: List<AppReport>) = disk.save(reports)

    private companion object {
        const val FORMAT = 2
    }
}

package com.shayor.stack.data

import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipFile

/** What a set of APK files (base plus splits) reveals about how an app was built. */
data class ApkFindings(
    val framework: String,
    val hits: List<Hit>,
    val modules: List<Module>,
    val size: SizeSplit,
    val abis: List<String>,
    val buildTool: String?,
    val packages: PackageSet?,
)

/** Pure JVM code: takes files, returns findings. No Android types, so it is unit tested directly. */
class ApkAnalyzer(private val catalog: List<Tech> = Catalog.all) {

    private val dexScanner = DexScanner(catalog.filter { it.dex.isNotEmpty() }.associate { it.id to it.dex } + PackageReader.NPM_CLASSES.mapKeys { NPM + it.key })
    private val exactSo = HashMap<String, MutableList<String>>()
    private val prefixSo = ArrayList<Pair<String, String>>()
    private val filePrefixes = catalog.flatMap { t -> t.files.map { it to t.id } }
    private val modulePrefixes = catalog.flatMap { t -> t.modules.map { it to t.id } }

    init {
        catalog.forEach { t ->
            t.so.forEach {
                if (it.endsWith('*')) prefixSo += it.dropLast(1) to t.id else exactSo.getOrPut(it) { mutableListOf() } += t.id
            }
        }
    }

    /**
     * [trustedWebApp] says whether the launcher activity points at a website. The helper library alone proves
     * nothing: large native apps bundle it for a single screen.
     */
    fun analyze(apks: List<File>, trustedWebApp: Boolean = false): ApkFindings {
        val evidence = LinkedHashMap<String, String>()
        val dexFound = LinkedHashMap<String, String>()
        val versions = HashMap<String, MutableList<String>>()
        val exact = HashMap<String, String>()
        val modules = sortedMapOf<String, String>()
        val abis = sortedSetOf<String>()
        var code = 0L
        var native = 0L
        var assets = 0L
        var resources = 0L
        var buildTool: String? = null
        val packages = PackageReader()

        apks.forEach { apk ->
            ZipFile(apk).use { zip ->
                for (entry in zip.entries()) {
                    val name = entry.name
                    val bytes = entry.compressedSize.coerceAtLeast(0)
                    when {
                        name.startsWith("lib/") && name.endsWith(".so") -> {
                            native += bytes
                            abis += name.substringAfter('/').substringBefore('/')
                            matchNative(name.substringAfterLast('/'), evidence)
                        }
                        name.endsWith(".dex") -> {
                            code += bytes
                            if ('/' !in name && entry.size in 1..MAX_DEX) dexScanner.scan(zip.bytes(entry), dexFound)
                        }
                        name.startsWith("assets/") -> assets += bytes
                        else -> resources += bytes
                    }
                    packages.visit(zip, entry)
                    if (name == AGP) {
                        buildTool = VERSION_LINE.find(zip.text(entry))?.groupValues?.get(1)
                    }
                    moduleOf(name)?.let { module ->
                        val version = parseVersion(zip.text(entry))
                        if (version != null) modules[module] = version
                        modulePrefixes.forEach { (prefix, id) ->
                            if (module == prefix || module.startsWith(prefix + "_")) {
                                evidence.putIfAbsent(id, if ('.' in prefix) prefix.replaceFirst('_', ':') else prefix)
                                if (version != null) {
                                    versions.getOrPut(id) { mutableListOf() } += version
                                    if (module == prefix) exact.putIfAbsent(id, version)
                                }
                            }
                        }
                    }
                    filePrefixes.forEach { (prefix, id) -> if (name.startsWith(prefix)) evidence.putIfAbsent(id, prefix) }
                }
            }
        }
        val (npm, known) = dexFound.entries.partition { it.key.startsWith(NPM) }
        packages.nativeModules(npm.map { it.key.removePrefix(NPM) })
        known.forEach { (id, prefix) -> evidence.putIfAbsent(id, prefix.trimEnd('/').replace('/', '.')) }

        if (!trustedWebApp) evidence -= Catalog.TWA

        // Artifacts of one group can be released separately; without an exact marker the commonest version speaks for it.
        fun version(id: String) = exact[id] ?: versions[id]?.groupingBy { it }?.eachCount()?.maxBy { it.value }?.key

        val framework = catalog.firstOrNull { it.category == Category.Framework && it.id in evidence }?.id ?: Catalog.VIEWS
        val hits = catalog.filter { it.id in evidence }.map { Hit(it.id, packages.runtimes[it.id] ?: version(it.id), evidence.getValue(it.id)) }
        return ApkFindings(
            framework = framework,
            hits = hits,
            modules = modules.map { Module(it.key, it.value) },
            size = SizeSplit(code, native, assets, resources),
            abis = abis.toList(),
            buildTool = buildTool,
            packages = packages.result(framework),
        )
    }

    private fun matchNative(file: String, evidence: MutableMap<String, String>) {
        val bare = file.removePrefix("lib").removeSuffix(".so")
        exactSo[bare]?.forEach { evidence.putIfAbsent(it, file) }
        prefixSo.forEach { (prefix, id) -> if (bare.startsWith(prefix)) evidence.putIfAbsent(id, file) }
    }

    private fun moduleOf(name: String): String? = when {
        name.startsWith("META-INF/") && name.endsWith(".version") && name.count { it == '/' } == 1 ->
            name.substring(9, name.length - 8)
        '/' !in name && name.endsWith(".properties") -> name.dropLast(11)
        else -> null
    }

    private fun ZipFile.text(entry: ZipEntry) = if (entry.size > 8192) "" else bytes(entry).decodeToString()

    companion object {
        private const val NPM = "npm:"
        private const val AGP = "META-INF/com/android/build/gradle/app-metadata.properties"
        private const val MAX_DEX = 64L * 1024 * 1024
        private val VERSION_LINE = Regex("androidGradlePluginVersion=(\\S+)")
        private val PROPERTY = Regex("(?m)^version=(\\S+)")
        private val PLAIN = Regex("[0-9][\\w.+-]*")

        /** Handles both plain `.version` files and `version=` properties; some builds leave junk in there. */
        fun parseVersion(text: String): String? {
            val candidate = PROPERTY.find(text)?.groupValues?.get(1) ?: text.trim()
            return candidate.takeIf { it.length < 40 && PLAIN.matches(it) }
        }
    }
}

package com.shayor.stack.data

enum class Category(val label: String) {
    Framework("Frameworks"),
    Language("Language & async"),
    Interface("Interface"),
    Jetpack("Jetpack"),
    Network("Networking"),
    Storage("Storage"),
    Media("Media & images"),
    Google("Google & Firebase"),
    Analytics("Analytics & crash"),
    Ads("Ads & attribution"),
    Services("Services & payments"),
    Utility("Utilities"),
}

/** One detectable technology plus the fingerprints that give it away inside an APK. */
data class Tech(
    val id: String,
    val name: String,
    val category: Category,
    val blurb: String,
    val brand: String? = null,
    /** Class descriptor prefixes, slash separated, matched against classes the app defines. */
    val dex: List<String> = emptyList(),
    /** Native library file names without `lib` and `.so`; a trailing `*` matches any suffix. */
    val so: List<String> = emptyList(),
    /** Zip entry path prefixes. */
    val files: List<String> = emptyList(),
    /**
     * Markers that carry versions: `META-INF/<group>_<artifact>.version` or root `<artifact>.properties`.
     * An androidx group on its own covers all of its artifacts.
     */
    val modules: List<String> = emptyList(),
)

data class Hit(val id: String, val version: String?, val evidence: String)

data class Module(val name: String, val version: String)

/** Compressed bytes by role. */
data class SizeSplit(val code: Long, val native: Long, val assets: Long, val resources: Long) {
    val total get() = code + native + assets + resources
}

data class AppReport(
    val pkg: String,
    val label: String,
    val version: String,
    val installed: Long,
    val updated: Long,
    val minSdk: Int,
    val targetSdk: Int,
    val framework: String,
    val hits: List<Hit>,
    val modules: List<Module>,
    val size: SizeSplit,
    val abis: List<String>,
    val buildTool: String?,
    val packages: PackageSet? = null,
) {
    /** Libraries only; the framework itself is reported separately. */
    val libraryCount get() = hits.count { Catalog[it.id]?.category != Category.Framework }

    /** The version markers as Maven coordinates, in the same form as any other package list. */
    val moduleSet: PackageSet? by lazy {
        modules.map { Package(coordinates(it.name), it.version) }.distinctBy { it.name }.ifEmpty { null }?.let { PackageSet(PackageKind.Maven, it) }
    }
}

package com.shayor.stack

import com.shayor.stack.data.ApkOpener
import com.shayor.stack.data.AppReport
import com.shayor.stack.data.AppUpdate
import com.shayor.stack.data.Change
import com.shayor.stack.data.ChangeKind
import com.shayor.stack.data.Comparison
import com.shayor.stack.data.Export
import com.shayor.stack.data.ExportFormat
import com.shayor.stack.data.Hit
import com.shayor.stack.data.Module
import com.shayor.stack.data.Package
import com.shayor.stack.data.PackageKind
import com.shayor.stack.data.PackageSet
import com.shayor.stack.data.Search
import com.shayor.stack.data.SizeSplit
import com.shayor.stack.data.coordinates
import com.shayor.stack.data.fromFile
import com.shayor.stack.data.linkTo
import com.shayor.stack.data.packageName
import com.shayor.stack.ui.growth
import com.shayor.stack.ui.kit.isWide
import com.shayor.stack.ui.versions
import androidx.compose.ui.unit.dp
import com.shayor.stack.ui.kit.ThemeMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files
import java.time.Instant
import java.util.zip.ZipEntry
import java.util.zip.ZipException
import java.util.zip.ZipOutputStream

class FeaturesTest {
    private fun app(
        label: String, pkg: String = "com.${label.lowercase().replace(' ', '.')}", version: String = "1.0", updated: Long = 1,
        hits: List<Hit> = emptyList(), packages: PackageSet? = null, modules: List<Module> = emptyList(), code: Long = 1000,
    ) = AppReport(pkg, label, version, 1, updated, 26, 37, "views", hits, modules, SizeSplit(code, 0, 0, 0), emptyList(), null, packages)

    private fun dart(vararg items: Pair<String, String?>) = PackageSet(PackageKind.Dart, items.map { Package(it.first, it.second) })

    // ---- what changed

    @Test fun updateListsAddedUpdatedAndRemoved() {
        val old = app("Mail", hits = listOf(Hit("compose", "1.11.0", ""), Hit("glide", null, "")), packages = dart("dio" to "5.8.0", "http" to "1.0.0"))
        val new = app("Mail", version = "1.1", updated = 2, code = 5000, hits = listOf(Hit("compose", "1.12.0", ""), Hit("lottie", "6.0", "")), packages = dart("dio" to "5.9.0", "path" to "1.9.0"))
        val update = AppUpdate.between(old, new)!!
        assertEquals(
            listOf("Added Lottie", "Added path", "Updated Jetpack Compose", "Updated dio", "Removed Glide", "Removed http"),
            update.changes.map { "${it.kind} ${it.name}" },
        )
        assertEquals("1.11.0" to "1.12.0", update.changes.first { it.tech == "compose" }.let { it.from to it.to })
        assertEquals(4000, update.growth)
    }

    @Test fun sameOrOlderInstallIsNoUpdate() {
        assertNull(AppUpdate.between(app("Mail"), app("Mail", version = "2.0")))
        assertNull("reinstall without any difference", AppUpdate.between(app("Mail"), app("Mail", updated = 5)))
        assertNull(AppUpdate.between(app("Mail"), app("Maps", updated = 5)))
        assertNotNull("a new version counts even when nothing inside is different", AppUpdate.between(app("Mail"), app("Mail", version = "1.1", updated = 5)))
    }

    @Test fun switchingBetweenDebugAndReleaseIsNotAChangeOfPackages() {
        val debug = app("Mail", packages = dart("dio" to "5.9.0", "test" to "1.0.0"))
        val release = app("Mail", version = "1.1", updated = 2, packages = dart("dio" to null))
        assertTrue(AppUpdate.between(debug, release)!!.changes.isEmpty())
    }

    @Test fun aVersionThatOnlyAppearsIsNotAnUpgrade() {
        val update = AppUpdate.between(app("Mail", hits = listOf(Hit("okhttp", null, ""))), app("Mail", version = "2", updated = 2, hits = listOf(Hit("okhttp", "4.0", ""))))!!
        assertTrue(update.changes.isEmpty())
    }

    @Test fun steppingBackIsRecognised() {
        fun back(from: String, to: String) = Change(ChangeKind.Updated, "x", from, to).stepsBack
        assertTrue(back("2.9.7", "2.8.5"))
        assertTrue(back("1.0.0", "1.0.0-beta1"))
        assertFalse(back("1.9.0", "1.10.0"))
        assertFalse(back("1.0", "1.0.1"))
        assertFalse(back("1.0.0-alpha01", "1.0.0-alpha02"))
        assertFalse(Change(ChangeKind.Added, "x", null, "1.0").stepsBack)
    }

    // ---- search

    private val shelf = listOf(
        app("Radio One"), app("Shop", packages = dart("dio" to "5.9.0")), app("Bank", packages = dart("dio_cookie" to null)),
        app("Dior"), app("Notes", modules = listOf(Module("androidx.room_room-runtime", "2.6.1"))), app("Chat", hits = listOf(Hit("okhttp", "4.12.0", ""))),
    )

    @Test fun searchFindsPackagesAndRanksThem() {
        val found = Search.apps(shelf, "dio")
        assertEquals(listOf("Dior", "Shop", "Bank", "Radio One"), found.map { it.app.label })
        assertEquals("dio" to "5.9.0", found[1].let { it.name to it.version })
        assertNull("an app found by its own name says so", found[0].name)
    }

    @Test fun searchCoversLibrariesAndModules() {
        assertEquals("room-runtime" to "2.6.1", Search.apps(shelf, "room").single().let { it.name to it.version })
        assertEquals("OkHttp", Search.apps(shelf, "OKHTTP ").single().name)
        assertEquals(shelf.size, Search.apps(shelf, "  ").size)
        assertTrue(Search.apps(shelf, "nothing like it").isEmpty())
    }

    @Test fun oneLetterOnlySearchesNames() = assertTrue(Search.apps(shelf, "d").all { it.name == null })

    // ---- compare

    @Test fun comparisonSplitsInThree() {
        val a = app("A", hits = listOf(Hit("okhttp", "4.0", ""), Hit("compose", "1.11", ""), Hit("glide", null, "")), packages = dart("dio" to "5.8.0"))
        val b = app("B", hits = listOf(Hit("okhttp", "4.0", ""), Hit("compose", "1.12", "")), packages = dart("dio" to "5.8.0", "path" to "1.9.0"))
        val result = Comparison.of(a, b)
        assertEquals(listOf("Jetpack Compose", "OkHttp", "dio"), result.shared.map { it.name }.let { listOf(it[0]) + it.drop(1).sorted() })
        assertTrue(result.shared.first().differs)
        assertEquals(listOf("Glide"), result.onlyA.map { it.name })
        assertEquals(listOf("path"), result.onlyB.map { it.name })
        val self = Comparison.of(a, a)
        assertTrue(self.onlyA.isEmpty() && self.onlyB.isEmpty() && self.shared.none { it.differs })
    }

    // ---- links

    @Test fun linksPointAtTheRightRegistry() {
        fun url(kind: PackageKind, name: String, version: String? = null) = linkTo(kind, Package(name, version)).url
        assertEquals("https://pub.dev/packages/dio", url(PackageKind.Dart, "dio", "5.9.0"))
        assertNull(url(PackageKind.Dart, "flutter_localizations"))
        assertEquals("https://www.npmjs.com/package/@react-native-async-storage/async-storage", url(PackageKind.Npm, "@react-native-async-storage/async-storage"))
        assertEquals("https://www.npmjs.com/package/cordova-plugin-camera", url(PackageKind.Cordova, "cordova-plugin-camera"))
        assertEquals("https://www.nuget.org/packages/Serilog", url(PackageKind.NuGet, "Serilog", "4.0"))
        assertEquals("https://www.nuget.org/packages?q=MyApp.Core", url(PackageKind.NuGet, "MyApp.Core"))
        assertNull(url(PackageKind.Unity, "Assembly-CSharp"))
        assertEquals("https://maven.google.com/web/index.html#androidx.room:room-runtime:2.6.1", url(PackageKind.Maven, "androidx.room:room-runtime", "2.6.1"))
        assertEquals("https://central.sonatype.com/artifact/org.jetbrains.kotlinx/kotlinx-coroutines-core", url(PackageKind.Maven, "org.jetbrains.kotlinx:kotlinx-coroutines-core", "1.9.0"))
        assertEquals("https://central.sonatype.com/search?q=okio", url(PackageKind.Maven, "okio"))
    }

    @Test fun snippetsCanBePastedIntoAProject() {
        fun snippet(kind: PackageKind, name: String, version: String?) = linkTo(kind, Package(name, version)).snippet
        assertEquals("dio: 5.9.0", snippet(PackageKind.Dart, "dio", "5.9.0"))
        assertEquals("dio", snippet(PackageKind.Dart, "dio", null))
        assertEquals("axios@1.7.2", snippet(PackageKind.Npm, "axios", "1.7.2"))
        assertEquals("androidx.room:room-runtime:2.6.1", snippet(PackageKind.Maven, "androidx.room:room-runtime", "2.6.1"))
    }

    @Test fun markersBecomeCoordinates() {
        assertEquals("androidx.compose.ui:ui-text", coordinates("androidx.compose.ui_ui-text"))
        assertEquals("com.google.android.material:material", coordinates("com.google.android.material_material"))
        assertEquals("org.jetbrains.kotlinx:kotlinx-coroutines-core", coordinates("kotlinx_coroutines_core"))
        assertEquals("com.google.android.gms:play-services-ads", coordinates("play-services-ads"))
        assertEquals("com.google.firebase:firebase-common", coordinates("firebase-common"))
        assertEquals("something", coordinates("something"))
    }

    // ---- export

    @Test fun csvQuotesAndDefusesNames() {
        val csv = Export.write(ExportFormat.Csv, listOf(app("=HYPERLINK(\"x\"), Inc", "com.evil", packages = PackageSet(PackageKind.Npm, listOf(Package("@scope/name", "1.0"))))))
        val lines = csv.trim().split("\r\n")
        assertEquals(3, lines.size)
        assertTrue(lines[1].startsWith("\"'=HYPERLINK(\"\"x\"\"), Inc\",com.evil,"))
        assertTrue("a scoped npm name is harmless and stays as it is", lines[2].contains(",npm,@scope/name,1.0,"))
        assertTrue(lines.all { it.isNotEmpty() })
    }

    @Test fun jsonEscapesAndHoldsEverything() {
        val json = Export.write(
            ExportFormat.Json,
            listOf(app("Quote \" slash \\ line\n 🎈", hits = listOf(Hit("okhttp", "4.12.0", "okhttp3")), packages = dart("dio" to null))),
            Instant.parse("2026-01-02T03:04:05Z"),
        )
        assertTrue(json.contains("\"exported\": \"2026-01-02T03:04:05Z\""))
        assertTrue(json.contains("\"name\": \"Quote \\\" slash \\\\ line\\u000a \\ud83c\\udf88\""))
        assertTrue(json.contains("\"version\": \"4.12.0\"") && json.contains("\"version\": null") && json.contains("\"modules\": []"))
        // Written out so a real parser can check it too.
        System.getProperty("stack.export")?.let { File(it).writeText(json) }
    }

    // ---- opening files

    private fun zip(vararg entries: Pair<String, ByteArray>): File = File.createTempFile("stack", ".zip").apply {
        deleteOnExit()
        ZipOutputStream(outputStream()).use { out -> entries.forEach { (name, data) -> out.putNextEntry(ZipEntry(name)); out.write(data); out.closeEntry() } }
    }

    private fun unpack(file: File): List<String> {
        val dir = Files.createTempDirectory("stack").toFile()
        return try {
            ApkOpener.unpack(file, dir).map { if (it == file) "self" else it.readText() }
                .also { assertTrue("nothing may land outside the folder", dir.walk().drop(1).all { f -> f.name.matches(Regex("\\d+\\.apk")) }) }
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test fun bundlesAreUnpackedBaseFirst() {
        assertEquals(listOf("self"), unpack(zip("AndroidManifest.xml" to ByteArray(1), "assets/other.apk" to ByteArray(3))))
        assertEquals(listOf("base", "arm"), unpack(zip("config.arm64_v8a.apk" to "arm".toByteArray(), "com.app.apk" to "base".toByteArray(), "manifest.json" to ByteArray(2))))
        assertEquals(
            "complete copies for old devices are left out",
            listOf("base", "de"),
            unpack(zip("splits/base-de.apk" to "de".toByteArray(), "splits/base-master.apk" to "base".toByteArray(), "standalones/x86.apk" to "all".toByteArray())),
        )
        assertEquals(listOf("x"), unpack(zip("../../evil.apk" to "x".toByteArray())))
        assertTrue(unpack(zip("readme.txt" to ByteArray(4))).isEmpty())
    }

    @Test(expected = ZipException::class) fun otherFilesAreRefused() {
        unpack(File.createTempFile("stack", ".txt").apply { deleteOnExit(); writeText("not a zip") })
    }

    @Test fun fileReportsKeepTheirPackageName() {
        val file = app("Mail", pkg = "file:com.mail@1.0@beta")
        assertTrue(file.fromFile)
        assertEquals("com.mail", file.packageName)
        assertEquals("com.mail", app("Mail", pkg = "file:com.mail@1.0").packageName)
        assertFalse(app("Mail").fromFile)
    }

    // ---- wording and layout

    @Test fun wording() {
        assertEquals("1.0 → 1.1", versions("1.0 (12)", "1.1 (13)"))
        assertEquals("1.0", versions("1.0", "1.0"))
        assertEquals("2.0", versions(null, "2.0"))
        assertEquals("4.0 MB larger", growth(4L shl 20))
        assertEquals("300 KB smaller", growth(-300L shl 10))
        assertEquals("Same size", growth(12))
    }

    @Test fun wideMeansRoomForTwoColumns() {
        assertFalse(isWide(411.dp, 914.dp))
        assertTrue(isWide(914.dp, 411.dp))
        assertFalse("a small tablet held upright", isWide(600.dp, 960.dp))
        assertTrue(isWide(840.dp, 1200.dp))
    }

    @Test
    fun `the theme is light until something else is chosen`() {
        assertEquals(ThemeMode.Light, ThemeMode.of(null))
        assertEquals(ThemeMode.Light, ThemeMode.of("something old"))
        ThemeMode.entries.forEach { assertEquals(it, ThemeMode.of(it.name)) }
        assertEquals(listOf(ThemeMode.Dark, ThemeMode.Auto, ThemeMode.Light), ThemeMode.entries.map { it.next })
        assertEquals(listOf(false, true, false), ThemeMode.entries.map { it.isDark(system = false) })
        assertEquals(listOf(false, true, true), ThemeMode.entries.map { it.isDark(system = true) })
    }
}

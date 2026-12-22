package com.shayor.stack

import com.shayor.stack.data.ApkAnalyzer
import com.shayor.stack.data.AppReport
import com.shayor.stack.data.Catalog
import com.shayor.stack.data.DexScanner
import com.shayor.stack.data.Hit
import com.shayor.stack.data.SizeSplit
import com.shayor.stack.data.Span
import com.shayor.stack.data.Stats
import com.shayor.stack.data.Timeline
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.time.LocalDateTime
import java.time.ZoneOffset
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class AnalyzerTest {
    private fun apk(vararg entries: Pair<String, ByteArray>): File = File.createTempFile("stack", ".apk").apply {
        deleteOnExit()
        ZipOutputStream(outputStream()).use { zip ->
            entries.forEach { (name, data) -> zip.putNextEntry(ZipEntry(name)); zip.write(data); zip.closeEntry() }
        }
    }

    /** Smallest dex the scanner can walk: [defined] classes get a class_def, [referenced] ones only a type. */
    private fun dex(defined: List<String>, referenced: List<String> = emptyList()): ByteArray {
        val types = defined + referenced
        val strings = 0x70
        val typeIds = strings + types.size * 4
        val classDefs = typeIds + types.size * 4
        val dataStart = classDefs + defined.size * 32
        val data = ByteArrayOutputStream()
        val offsets = types.map { t -> (dataStart + data.size()).also { data.write(t.length); data.write(t.toByteArray()); data.write(0) } }
        return ByteBuffer.allocate(dataStart + data.size()).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("dex\n035\u0000".toByteArray())
            putInt(0x20, capacity()); putInt(0x3C, strings); putInt(0x44, typeIds); putInt(0x60, defined.size); putInt(0x64, classDefs)
            offsets.forEachIndexed { i, o -> putInt(strings + i * 4, o); putInt(typeIds + i * 4, i) }
            defined.indices.forEach { putInt(classDefs + it * 32, it) }
            position(dataStart)
            put(data.toByteArray())
        }.array()
    }

    private fun ids(vararg entries: Pair<String, ByteArray>) = ApkAnalyzer().analyze(listOf(apk(*entries))).hits.map { it.id }

    @Test fun flutterWinsOverCompose() {
        val found = ApkAnalyzer().analyze(listOf(
            apk("classes.dex" to dex(listOf("Landroidx/compose/ui/Modifier;"))),
            apk("lib/arm64-v8a/libflutter.so" to ByteArray(9)),
        ))
        assertEquals("flutter", found.framework)
        assertEquals(listOf("arm64-v8a"), found.abis)
        assertTrue(found.hits.any { it.id == "compose" })
    }

    @Test fun plainAppFallsBackToViews() =
        assertEquals(Catalog.VIEWS, ApkAnalyzer().analyze(listOf(apk("classes.dex" to dex(listOf("Lcom/me/Main;"))))).framework)

    @Test fun referencedClassesDoNotCount() {
        val found = ids("classes.dex" to dex(listOf("Lokhttp3/Call;"), referenced = listOf("Lorg/conscrypt/Conscrypt;")))
        assertEquals(listOf("okhttp"), found)
    }

    @Test fun prefixesStopAtPackageBoundaries() =
        assertTrue(ids("classes.dex" to dex(listOf("Lcoilx/Fake;", "Lokiox/Fake;"))).isEmpty())

    @Test fun nativeNamesMatchWhole() =
        assertTrue(ids("lib/arm64-v8a/libunityfoo.so" to ByteArray(1), "lib/arm64-v8a/libsslx.so" to ByteArray(1)).isEmpty())

    @Test fun versionsComeFromMarkers() {
        val found = ApkAnalyzer().analyze(listOf(apk(
            "META-INF/androidx.room_room-common.version" to "2.6.0\n".toByteArray(),
            "META-INF/androidx.compose.ui_ui.version" to "1.9.0".toByteArray(),
            "META-INF/androidx.compose.ui_ui-text.version" to "1.8.0".toByteArray(),
            "firebase-messaging.properties" to "version=24.1.0\nclient=firebase-messaging\n".toByteArray(),
            "META-INF/com/android/build/gradle/app-metadata.properties" to "appMetadataVersion=1.1\nandroidGradlePluginVersion=8.5.1\n".toByteArray(),
        )))
        val versions = found.hits.associate { it.id to it.version }
        assertEquals("2.6.0", versions["room"])
        assertEquals("1.9.0", versions["compose"])
        assertEquals("24.1.0", versions["fcm"])
        assertEquals("8.5.1", found.buildTool)
        assertNull(ApkAnalyzer.parseVersion("task ':core:writeVersionFile' property 'version'"))
    }

    @Test fun bundledHelpersAreNotFrameworksOrAds() {
        val files = listOf(apk(
            "classes.dex" to dex(listOf(
                "Lcom/google/androidbrowserhelper/trusted/TwaLauncher;",
                "Lcom/google/android/gms/ads/identifier/AdvertisingIdClient;",
                "Lcom/google/firebase/encoders/Encoder;",
            )),
            "play-services-ads-identifier.properties" to "version=18.0.0\n".toByteArray(),
        ))
        assertEquals(Catalog.VIEWS, ApkAnalyzer().analyze(files).framework)
        assertTrue(ApkAnalyzer().analyze(files).hits.isEmpty())
        assertEquals(Catalog.TWA, ApkAnalyzer().analyze(files, trustedWebApp = true).framework)
    }

    @Test fun groupVersionIsTheCommonestOne() {
        val hit = ApkAnalyzer().analyze(listOf(apk(
            "META-INF/androidx.camera.viewfinder_viewfinder-core.version" to "1.5.0".toByteArray(),
            "META-INF/androidx.camera_camera-core.version" to "1.4.2".toByteArray(),
            "META-INF/androidx.camera_camera-lifecycle.version" to "1.4.2".toByteArray(),
            "META-INF/androidx.camera_camera-mlkit-vision.version" to "1.3.0".toByteArray(),
        ))).hits.single()
        assertEquals(Hit("camerax", "1.4.2", "androidx.camera"), hit)
    }

    @Test fun damagedDexIsIgnored() {
        val whole = dex(listOf("Lokhttp3/Call;"))
        for (length in whole.indices) DexScanner(mapOf("a" to listOf("okhttp3/"))).scan(whole.copyOf(length), mutableMapOf())
    }

    @Test fun catalogIsConsistent() {
        assertEquals(Catalog.all.size, Catalog.all.map { it.id }.toSet().size)
        Catalog.all.flatMap { it.dex }.forEach { p -> assertTrue(p, p.all { it.code < 128 }) }
    }

    private fun report(pkg: String, framework: String, day: LocalDateTime) = AppReport(
        pkg, pkg, "1", 0, day.toInstant(ZoneOffset.UTC).toEpochMilli(), 26, 37, framework,
        listOf(Hit(framework, null, ""), Hit("okhttp", null, "")), emptyList(), SizeSplit(1, 1, 1, 1), emptyList(), null,
    )

    @Test fun timelineCountsEachUpdateOnce() {
        val now = LocalDateTime.of(2026, 12, 22, 12, 0).toInstant(ZoneOffset.UTC)
        val apps = listOf(
            report("a", "compose", LocalDateTime.of(2026, 12, 22, 0, 0)),
            report("b", "flutter", LocalDateTime.of(2026, 12, 21, 23, 59)),
            report("c", "views", LocalDateTime.of(2026, 12, 16, 8, 0)),
            report("d", "views", LocalDateTime.of(2026, 12, 15, 23, 59)),
        )
        val days = Timeline.of(apps, Span.Days, now, ZoneOffset.UTC)
        assertEquals(listOf(1, 0, 0, 0, 0, 1, 1), days.map { it.total })
        assertEquals(1, days[5].cross)
        days.forEach { assertEquals(it.total, it.slots.sum()) }
        assertEquals(listOf(0, 0, 0, 0, 0, 1, 3), Timeline.of(apps, Span.Weeks, now, ZoneOffset.UTC).map { it.total })
        assertEquals("Jun", Timeline.of(apps, Span.Months, now, ZoneOffset.UTC).first().top)

        val stats = Stats.of(apps)
        assertEquals(75, stats.nativePercent)
        assertEquals(listOf("okhttp"), stats.libraries.map { it.tech.id })
    }

    private fun packages(vararg entries: Pair<String, ByteArray>) =
        ApkAnalyzer().analyze(listOf(apk(*entries))).packages!!.items.associate { it.name to it.version }

    @Test fun debugFlutterGivesExactVersions() {
        val kernel = "x file:///Users/me/.pub-cache/hosted/pub.dev/dio-5.9.0/lib/dio.dart\u0000" +
            "file:///c/hosted/pub.dev/camera_android_camerax-0.7.6%2B4/lib/a.dart\u0000/.pub-cache/git/my_fork-0a1b2c/lib/a.dart package:noise/a.dart"
        val found = packages(
            "assets/flutter_assets/kernel_blob.bin" to kernel.toByteArray(),
            "lib/arm64-v8a/libflutter.so" to "\u00003.14.0 (stable) (Wed Nov 4) on".toByteArray(),
        )
        assertEquals(mapOf("camera_android_camerax" to "0.7.6+4", "dio" to "5.9.0", "my_fork" to null), found)
    }

    @Test fun releaseFlutterGivesNamesAndDartVersion() {
        val found = ApkAnalyzer().analyze(listOf(apk(
            "lib/arm64-v8a/libapp.so" to "\u0001package:dio/dio.dart\u0000package:Bad/x".toByteArray(),
            "lib/arm64-v8a/libflutter.so" to "\u00003.14.0 (stable) (Wed Nov 4) on".toByteArray(),
        )))
        assertEquals(listOf("dio" to null), found.packages!!.items.map { it.name to it.version })
        assertEquals("Dart 3.14.0", found.hits.first { it.id == "flutter" }.version)
    }

    @Test fun cordovaManifestIsExact() {
        val js = """[{"pluginId": "cordova-plugin-old"}]; module.exports.metadata = {"cordova-plugin-camera": "8.0.0"};"""
        assertEquals(
            mapOf("cordova-plugin-camera" to "8.0.0", "cordova-plugin-old" to null),
            packages("assets/www/cordova.js" to ByteArray(0), "assets/www/cordova_plugins.js" to js.toByteArray()),
        )
    }

    @Test fun unityReadsAssembliesAndEngine() {
        val found = ApkAnalyzer().analyze(listOf(apk(
            "assets/bin/Data/ScriptingAssemblies.json" to """{"names":["UnityEngine.dll","Unity.TextMeshPro.dll","DOTween.dll"]}""".toByteArray(),
            "assets/bin/Data/data.unity3d" to "UnityFS\u0000\u00005.x.x\u00002022.3.10f1\u0000".toByteArray(),
        )))
        assertEquals(listOf("DOTween", "Unity.TextMeshPro"), found.packages!!.items.map { it.name })
        assertEquals("2022.3.10f1", found.hits.first { it.id == "unity" }.version)
    }

    @Test fun scanFindsMatchesAcrossWindows() {
        for (lead in 700..1100) {
            val seen = HashSet<Int>()
            var last = ""
            com.shayor.stack.data.scan(("z".repeat(lead) + "package:dio/").byteInputStream(), listOf("package:"), window = 256) { _, bytes, at ->
                last = String(bytes, at, minOf(4, bytes.size - at)); seen += at
            }
            assertEquals("lead $lead", "dio/", last)
        }
    }

    @Test fun lz4RunsAndGarbage() {
        val block = byteArrayOf(0x35, 'a'.code.toByte(), 'b'.code.toByte(), 'c'.code.toByte(), 3, 0, 0x10, 'z'.code.toByte())
        assertEquals("abcabcabcabcz", String(com.shayor.stack.data.Lz4.decode(block, 0, 13)!!))
        assertNull(com.shayor.stack.data.Lz4.decode(byteArrayOf(0x0F, 9, 0, 1), 0, 50))
    }
}

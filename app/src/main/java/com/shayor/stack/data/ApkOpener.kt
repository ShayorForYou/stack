package com.shayor.stack.data

import android.content.ContentResolver
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.net.Uri
import android.provider.OpenableColumns
import java.io.File
import java.io.IOException
import java.util.zip.ZipFile

enum class OpenError(val title: String, val note: String) {
    NotAnApp("This is not an Android app", "Stack reads .apk files and .apks or .xapk bundles."),
    Unreadable("The file could not be read", "It may have been moved, or it is damaged."),
    NoSpace("Not enough free space", "Stack needs room for a temporary copy of the file."),
}

sealed interface Opened {
    data class Done(val report: AppReport, val icon: Drawable?) : Opened
    data class Failed(val error: OpenError) : Opened
}

/** Analyses an APK that is not installed. The copy it works on is gone again before [open] returns. */
class ApkOpener(private val context: Context, private val analyzer: ApkAnalyzer) {
    fun nameOf(uri: Uri): String = try {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { if (it.moveToFirst()) it.getString(0) else null }
    } catch (_: RuntimeException) {
        null // providers are other people's code
    } ?: uri.lastPathSegment?.substringAfterLast('/') ?: "file"

    fun open(uri: Uri, name: String): Opened {
        if (uri.scheme != ContentResolver.SCHEME_CONTENT) return Opened.Failed(OpenError.Unreadable)
        val dir = File(context.cacheDir, "opened")
        dir.deleteRecursively()
        dir.mkdirs()
        try {
            val copy = File(dir, "file")
            val input = context.contentResolver.openInputStream(uri) ?: return Opened.Failed(OpenError.Unreadable)
            input.use { from -> copy.outputStream().use(from::copyTo) }
            val apks = unpack(copy, dir)
            if (apks.isEmpty()) return Opened.Failed(OpenError.NotAnApp)
            return report(apks, name)
        } catch (_: java.util.zip.ZipException) {
            return Opened.Failed(OpenError.NotAnApp)
        } catch (_: IOException) {
            return Opened.Failed(if (dir.usableSpace < LOW_SPACE) OpenError.NoSpace else OpenError.Unreadable)
        } catch (_: SecurityException) {
            return Opened.Failed(OpenError.Unreadable)
        } finally {
            dir.deleteRecursively()
        }
    }

    private fun report(apks: List<File>, name: String): Opened {
        val pm = context.packageManager
        val base = apks.first().path
        // Null for apps that need a newer Android than this one; their files can still be read.
        val info = pm.getPackageArchiveInfo(base, PackageManager.GET_ACTIVITIES or PackageManager.GET_META_DATA)
        val app = info?.applicationInfo?.apply { sourceDir = base; publicSourceDir = base }
        val found = analyzer.analyze(apks, info?.activities.orEmpty().any { it.metaData?.containsKey(AppRepository.TRUSTED_URL) == true })
        val pkg = info?.packageName ?: name
        return Opened.Done(
            AppReport(
                pkg = "$FILE$pkg@${info?.versionName.orEmpty()}",
                label = app?.loadLabel(pm)?.toString() ?: name,
                version = info?.versionName.orEmpty(), installed = 0, updated = 0,
                minSdk = app?.minSdkVersion ?: 0, targetSdk = app?.targetSdkVersion ?: 0,
                framework = found.framework, hits = found.hits, modules = found.modules, size = found.size,
                abis = found.abis, buildTool = found.buildTool, packages = found.packages,
            ),
            app?.loadIcon(pm),
        )
    }

    companion object {
        const val FILE = "file:"
        private const val LOW_SPACE = 32L * 1024 * 1024
        private const val MAX_PARTS = 300

        /** The APKs inside [file], base first: the file itself, or the parts of a bundle. Empty when it is neither. */
        internal fun unpack(file: File, dir: File): List<File> = ZipFile(file).use { zip ->
            if (zip.getEntry("AndroidManifest.xml") != null) return listOf(file)
            val all = zip.entries().asSequence().filter { !it.isDirectory && it.name.endsWith(".apk", true) }.take(MAX_PARTS).toList()
            // Bundletool archives also hold complete copies for old devices, which would count everything twice.
            val parts = all.filter { it.name.startsWith("splits/") }.ifEmpty { all }
            val base = parts.find { it.name.endsWith("base.apk") || it.name.endsWith("base-master.apk") }
                ?: parts.filterNot { "config." in it.name }.maxByOrNull { it.size } ?: return emptyList()
            // Names inside the archive are never used as paths.
            (listOf(base) + (parts - base)).mapIndexed { i, entry ->
                File(dir, "$i.apk").also { out -> zip.getInputStream(entry).use { input -> out.outputStream().use(input::copyTo) } }
            }
        }
    }
}

/** True for a report made from a file instead of an installed app. */
val AppReport.fromFile get() = pkg.startsWith(ApkOpener.FILE)

/** The real package name, also for a report made from a file. */
val AppReport.packageName get() = if (fromFile) pkg.removePrefix(ApkOpener.FILE).substringBefore('@') else pkg

package com.shayor.stack.data

import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import java.io.File
import java.io.IOException

data class ScanUpdate(
    val reports: List<AppReport>,
    val done: Int,
    val total: Int,
    val current: String?,
    /** Apps whose files the system would not let us read. */
    val skipped: Int,
    val finished: Boolean,
)

class AppRepository(private val context: Context) {
    private val pm: PackageManager = context.packageManager
    private val cache = ReportCache(File(context.filesDir, "reports.bin"))
    private val analyzer by lazy { ApkAnalyzer() }

    /** Emits cached apps at once, then one update per freshly read app. [fresh] ignores the cache. */
    fun scan(fresh: Boolean): Flow<ScanUpdate> = channelFlow {
        val packages = launchable()
        val cached = if (fresh) emptyMap() else cache.load().associateBy { it.pkg }
        val reports = LinkedHashMap<String, AppReport>()
        val pending = ArrayList<PackageInfo>()
        packages.forEach { info ->
            val hit = cached[info.packageName]
            if (hit != null && hit.updated == info.lastUpdateTime) reports[hit.pkg] = hit else pending += info
        }
        val total = packages.size
        var skipped = 0
        send(ScanUpdate(reports.values.toList(), reports.size, total, null, 0, false))

        val gate = Semaphore(PARALLEL) // each worker may hold a whole dex file in memory
        val lock = Any()
        val jobs = pending.map { info ->
            launch {
                gate.withPermit {
                    val report = read(info)
                    val update = synchronized(lock) {
                        if (report != null) reports[report.pkg] = report else skipped++
                        ScanUpdate(reports.values.toList(), reports.size + skipped, total, report?.label, skipped, false)
                    }
                    send(update)
                }
            }
        }
        jobs.forEach { it.join() }
        val all = reports.values.toList()
        if (pending.isNotEmpty() || cached.size != all.size) cache.save(all)
        send(ScanUpdate(all, total, total, null, skipped, true))
    }.flowOn(Dispatchers.IO)

    private fun launchable(): List<PackageInfo> =
        pm.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0)
            .map { it.activityInfo.packageName }
            .distinct()
            .mapNotNull {
                try {
                    pm.getPackageInfo(it, 0)
                } catch (_: PackageManager.NameNotFoundException) {
                    null // uninstalled between the two calls
                }
            }

    private fun read(info: PackageInfo): AppReport? {
        val app = info.applicationInfo ?: return null
        val files = listOf(app.sourceDir) + app.splitSourceDirs.orEmpty()
        val found = try {
            analyzer.analyze(files.map(::File), opensWebsite(info.packageName))
        } catch (e: CancellationException) {
            throw e
        } catch (_: IOException) {
            return null
        } catch (_: SecurityException) {
            return null
        }
        return AppReport(
            pkg = info.packageName,
            label = app.loadLabel(pm).toString(),
            version = info.versionName.orEmpty(),
            installed = info.firstInstallTime,
            updated = info.lastUpdateTime,
            minSdk = app.minSdkVersion,
            targetSdk = app.targetSdkVersion,
            framework = found.framework,
            hits = found.hits,
            modules = found.modules,
            size = found.size,
            abis = found.abis,
            buildTool = found.buildTool,
            packages = found.packages,
        )
    }

    private fun opensWebsite(pkg: String): Boolean {
        val component = pm.getLaunchIntentForPackage(pkg)?.component ?: return false
        return try {
            pm.getActivityInfo(component, PackageManager.GET_META_DATA).metaData?.containsKey(TRUSTED_URL) == true
        } catch (_: PackageManager.NameNotFoundException) {
            false
        }
    }

    private companion object {
        const val TRUSTED_URL = "android.support.customtabs.trusted.DEFAULT_URL"
        const val PARALLEL = 3
    }
}

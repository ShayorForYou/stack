package com.shayor.stack

import android.app.Application
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.shayor.stack.data.AppReport
import com.shayor.stack.data.AppRepository
import com.shayor.stack.data.AppUpdate
import com.shayor.stack.data.Export
import com.shayor.stack.data.ExportFormat
import com.shayor.stack.data.OpenError
import com.shayor.stack.data.Opened
import com.shayor.stack.data.Stats
import com.shayor.stack.ui.Navigator
import com.shayor.stack.ui.Screen
import com.shayor.stack.ui.kit.keepIcon
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException

sealed interface Opening {
    data class Reading(val name: String) : Opening
    data class Failed(val error: OpenError) : Opening
}

data class StackState(
    val apps: List<AppReport> = emptyList(),
    val stats: Stats = Stats(),
    val done: Int = 0,
    val total: Int = 0,
    val current: String? = null,
    val skipped: Int = 0,
    val scanning: Boolean = true,
    /** What past updates changed, newest first. */
    val history: List<AppUpdate> = emptyList(),
    /** Apps read from files, kept until Stack is closed. */
    val files: List<AppReport> = emptyList(),
    val opening: Opening? = null,
) {
    fun find(pkg: String) = apps.find { it.pkg == pkg } ?: files.find { it.pkg == pkg }

    val progress get() = if (total == 0) 0f else done.toFloat() / total
}

class StackViewModel(app: Application) : AndroidViewModel(app) {
    private val repository = AppRepository(app)
    private var job: Job? = null
    private var fileJob: Job? = null

    val navigator = Navigator()
    var state by mutableStateOf(StackState())
        private set

    init {
        scan(fresh = false)
    }

    fun rescan() {
        if (!state.scanning) scan(fresh = true)
    }

    /** Picks up installs, updates and removals that happened while we were away. */
    fun refresh() {
        if (!state.scanning) scan(fresh = false)
    }

    /** Reads an APK file and shows it like any other app. */
    fun openFile(uri: Uri) {
        val before = fileJob
        state = state.copy(opening = Opening.Reading(""))
        if (navigator.top.screen != Screen.File) navigator.open(Screen.File)
        fileJob = viewModelScope.launch {
            before?.cancelAndJoin() // both would use the same temporary folder
            val name = withContext(Dispatchers.IO) { repository.opener.nameOf(uri) }
            state = state.copy(opening = Opening.Reading(name))
            when (val opened = withContext(Dispatchers.IO) { repository.opener.open(uri, name) }) {
                is Opened.Failed -> state = state.copy(opening = Opening.Failed(opened.error))
                is Opened.Done -> {
                    val report = opened.report
                    opened.icon?.let { withContext(Dispatchers.Default) { keepIcon(report.pkg, it) } }
                    state = state.copy(files = listOf(report) + state.files.filter { it.pkg != report.pkg }, opening = null)
                    navigator.replace(Screen.App(report.pkg))
                }
            }
        }
    }

    /** The reader left the page before the file was done. */
    fun cancelOpening() {
        if (state.opening == null) return
        fileJob?.cancel()
        state = state.copy(opening = null)
    }

    /** Writes every report to a file the reader chose. [done] tells whether it worked. */
    fun export(uri: Uri, format: ExportFormat, done: (Boolean) -> Unit) {
        val apps = state.apps
        viewModelScope.launch {
            done(withContext(Dispatchers.IO) {
                try {
                    getApplication<Application>().contentResolver.openOutputStream(uri, "wt")
                        ?.use { it.write(Export.write(format, apps).toByteArray()) } != null
                } catch (_: IOException) {
                    false
                } catch (_: SecurityException) {
                    false
                }
            })
        }
    }

    private fun scan(fresh: Boolean) {
        job?.cancel()
        // A forced rescan keeps the old results on screen until the new ones are complete.
        val keep = state.apps.takeIf { fresh && it.isNotEmpty() }
        job = viewModelScope.launch {
            var best = 0
            repository.scan(fresh)
                .conflate()
                .map { it to Stats.of(it.reports) }
                .flowOn(Dispatchers.Default)
                .collect { (update, stats) ->
                    if (update.done < best) return@collect // workers may report slightly out of order
                    best = update.done
                    val old = state
                    val hold = keep != null && !update.finished
                    state = old.copy(
                        apps = if (hold) old.apps else update.reports,
                        stats = if (hold) old.stats else stats,
                        done = update.done,
                        total = update.total,
                        current = update.current,
                        skipped = update.skipped,
                        scanning = !update.finished,
                        history = update.history,
                    )
                }
        }
    }
}

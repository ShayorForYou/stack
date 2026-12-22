package com.shayor.stack

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.shayor.stack.data.AppReport
import com.shayor.stack.data.AppRepository
import com.shayor.stack.data.Stats
import com.shayor.stack.ui.Navigator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

data class StackState(
    val apps: List<AppReport> = emptyList(),
    val stats: Stats = Stats(),
    val done: Int = 0,
    val total: Int = 0,
    val current: String? = null,
    val skipped: Int = 0,
    val scanning: Boolean = true,
) {
    val progress get() = if (total == 0) 0f else done.toFloat() / total
}

class StackViewModel(app: Application) : AndroidViewModel(app) {
    private val repository = AppRepository(app)
    private var job: Job? = null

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
                    state = StackState(
                        apps = if (hold) old.apps else update.reports,
                        stats = if (hold) old.stats else stats,
                        done = update.done,
                        total = update.total,
                        current = update.current,
                        skipped = update.skipped,
                        scanning = !update.finished,
                    )
                }
        }
    }
}

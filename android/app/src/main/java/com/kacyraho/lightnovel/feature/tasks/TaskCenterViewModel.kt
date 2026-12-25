package com.kacyraho.lightnovel.feature.tasks

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kacyraho.lightnovel.data.local.ChapterTaskRow
import com.kacyraho.lightnovel.data.local.LibraryDao
import com.kacyraho.lightnovel.core.settings.TaskIgnoreStore
import com.kacyraho.lightnovel.data.translation.ReadingTranslationCoordinator
import com.kacyraho.lightnovel.data.translation.ReadingTranslationQueueState
import com.kacyraho.lightnovel.data.translation.TranslationService
import com.kacyraho.lightnovel.data.translation.TranslationTaskRegistry
import com.kacyraho.lightnovel.data.translation.TranslationTaskSnapshot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.stateIn

enum class TaskFilter(val label: String) {
    ALL("全部"),
    FAILED("失败"),
    PARTIAL("未译全"),
    TRANSLATING("进行中"),
}

data class TaskGroup(
    val bookId: String,
    val title: String,
    val tasks: List<ChapterTaskRow>,
)

data class TaskCenterUiState(
    val groups: List<TaskGroup> = emptyList(),
    val filter: TaskFilter = TaskFilter.ALL,
    val total: Int = 0,
    val failed: Int = 0,
    val partial: Int = 0,
    val translating: Int = 0,
    val queues: Map<String, ReadingTranslationQueueState> = emptyMap(),
    val progress: Map<String, TranslationTaskSnapshot> = emptyMap(),
)

class TaskCenterViewModel(
    private val dao: LibraryDao,
    private val translationService: TranslationService,
    private val taskRegistry: TranslationTaskRegistry,
    private val ignoreStore: TaskIgnoreStore? = null,
    private val coordinator: ReadingTranslationCoordinator? = null,
) : ViewModel() {
    private val filter = MutableStateFlow(TaskFilter.ALL)
    private val ignored = MutableStateFlow(ignoreStore?.load().orEmpty())

    val state: StateFlow<TaskCenterUiState> = combine(
        dao.observeActiveTasks(),
        filter,
        ignored,
        coordinator?.states ?: flowOf(emptyMap()),
        taskRegistry.active,
    ) { tasks, selected, ignoredKeys, queues, progress ->
        val visible = tasks.filterNot { "${it.bookId}/${it.idx}" in ignoredKeys }
        TaskCenterUiState(
            groups = TaskGrouping.group(visible, selected),
            filter = selected,
            total = visible.size,
            failed = visible.count { it.status == "failed" },
            partial = visible.count { it.status == "partial" },
            translating = visible.count { it.status == "translating" },
            queues = queues.filterValues { it.active || it.paused },
            progress = progress,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TaskCenterUiState(),
    )

    fun setFilter(value: TaskFilter) {
        filter.value = value
    }

    fun ignore(task: ChapterTaskRow) {
        ignored.value = ignoreStore?.ignore(task.bookId, task.idx)
            ?: (ignored.value + "${task.bookId}/${task.idx}")
    }

    fun unignore(task: ChapterTaskRow) {
        ignored.value = ignoreStore?.clear(task.bookId, task.idx)
            ?: (ignored.value - "${task.bookId}/${task.idx}")
    }

    fun retry(task: ChapterTaskRow) {
        viewModelScope.launch {
            val book = dao.book(task.bookId) ?: return@launch
            if (coordinator != null) {
                coordinator.enqueue(book, listOf(task.idx))
            } else {
                translationService.translate(book, task.idx)
            }
        }
    }

    fun retryAllFailed() {
        viewModelScope.launch {
            val tasks = retryableRows(
                dao.observeActiveTasks().first(),
                ignored.value,
            )
            tasks.groupBy { it.bookId }.forEach { (bookId, rows) ->
                val book = dao.book(bookId) ?: return@forEach
                val indices = rows.map { it.idx }
                if (coordinator != null) {
                    coordinator.enqueue(book, indices)
                } else {
                    indices.forEach { translationService.translate(book, it) }
                }
            }
        }
    }

    fun stopBook(bookId: String) {
        coordinator?.stop(bookId)
        taskRegistry.cancelBook(bookId)
    }

    fun cancel(task: ChapterTaskRow) {
        viewModelScope.launch(Dispatchers.IO) {
            taskRegistry.cancel(task.bookId, task.idx)
            val book = dao.book(task.bookId) ?: return@launch
            translationService.markCancelled(book, task.idx)
        }
    }
}

internal fun retryableRows(
    tasks: List<ChapterTaskRow>,
    ignoredKeys: Set<String>,
): List<ChapterTaskRow> = tasks.filter {
    (it.status == "failed" || it.status == "partial") &&
        "${it.bookId}/${it.idx}" !in ignoredKeys
}

object TaskGrouping {
    fun group(tasks: List<ChapterTaskRow>, filter: TaskFilter): List<TaskGroup> {
        val visible = when (filter) {
            TaskFilter.ALL -> tasks
            TaskFilter.FAILED -> tasks.filter { it.status == "failed" }
            TaskFilter.PARTIAL -> tasks.filter { it.status == "partial" }
            TaskFilter.TRANSLATING -> tasks.filter { it.status == "translating" }
        }
        return visible
            .groupBy { it.bookId }
            .map { (bookId, rows) ->
                TaskGroup(
                    bookId = bookId,
                    title = rows.first().bookTitleZh ?: rows.first().bookTitle,
                    tasks = rows.sortedBy { it.idx },
                )
            }
            .sortedByDescending { it.tasks.maxOfOrNull { task -> task.updatedAt.orEmpty() } }
    }
}

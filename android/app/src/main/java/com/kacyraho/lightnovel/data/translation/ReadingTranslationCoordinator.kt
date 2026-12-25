package com.kacyraho.lightnovel.data.translation

import com.kacyraho.lightnovel.core.storage.ContentStore
import com.kacyraho.lightnovel.core.util.runCatchingCancellable
import com.kacyraho.lightnovel.data.local.BookEntity
import com.kacyraho.lightnovel.data.local.ChapterEntity
import com.kacyraho.lightnovel.data.local.LibraryDao
import com.kacyraho.lightnovel.data.source.ChapterFetcher
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlin.coroutines.coroutineContext

data class ReadingTranslationQueueState(
    val bookId: String,
    val runningIndex: Int? = null,
    val pending: List<Int> = emptyList(),
    val completed: Int = 0,
    val failed: Int = 0,
    val paused: Boolean = false,
    val lastError: String? = null,
) {
    val active: Boolean
        get() = runningIndex != null || pending.isNotEmpty()

    val nextIndex: Int?
        get() = runningIndex ?: pending.firstOrNull()

    val remaining: Int
        get() = pending.size + if (runningIndex != null) 1 else 0
}

data class ChapterTranslatedEvent(
    val bookId: String,
    val chapterIndex: Int,
    val success: Boolean = true,
)

object ReadingTranslationPlanner {
    fun plan(
        currentIndex: Int,
        chapters: List<ChapterEntity>,
        ahead: Int,
        backfill: Int,
    ): List<Int> {
        if (chapters.isEmpty()) return emptyList()
        val byIndex = chapters.associateBy { it.idx }
        val targets = linkedSetOf<Int>()
        val maxAhead = ahead.coerceIn(0, 10)
        val maxBackfill = backfill.coerceIn(0, 10)
        for (offset in 1..maxAhead) {
            val index = currentIndex + offset
            val chapter = byIndex[index] ?: break
            if (needsTranslation(chapter)) targets += index
        }
        var gap = 0
        var index = currentIndex - 1
        while (gap < maxBackfill && index >= 1) {
            val chapter = byIndex[index] ?: break
            if (chapter.status in TRANSLATED_STATUSES) break
            if (needsTranslation(chapter)) targets += index
            gap++
            index--
        }
        return targets.toList()
    }

    fun needsTranslation(chapter: ChapterEntity): Boolean =
        chapter.status in setOf("online", "raw", "failed", "partial")

    private val TRANSLATED_STATUSES = setOf("complete", "translated")
}

/**
 * 队列级重试策略：只重试「可重试」错误，且每章最多自动重试一次。
 */
internal fun shouldRetryAfterFailure(
    index: Int,
    retried: Set<Int>,
    retryable: Boolean,
): Boolean = retryable && index !in retried

/**
 * 手动加入的章节优先于自动预译；自动预译在手动队列清空后继续。
 */
internal fun pickNextIndex(
    manual: Collection<Int>,
    auto: Collection<Int>,
): Int? = manual.firstOrNull() ?: auto.firstOrNull()

/** A zh file with a non-partial sidecar is a finished translation. */
internal fun hasFinalTranslation(sidecarStatus: String?): Boolean =
    sidecarStatus != "partial"

internal enum class TargetDisposition {
    COMPLETED,
    RETRY,
    FAILED,
    SKIPPED,
}

internal fun dispositionOf(
    success: Boolean,
    skipped: Boolean,
    retryable: Boolean,
    alreadyRetried: Boolean,
): TargetDisposition = when {
    success -> TargetDisposition.COMPLETED
    skipped -> TargetDisposition.SKIPPED
    retryable && !alreadyRetried -> TargetDisposition.RETRY
    else -> TargetDisposition.FAILED
}

private data class TargetResult(
    val success: Boolean,
    val retryable: Boolean = false,
    val skipped: Boolean = false,
)

class ReadingTranslationCoordinator(
    private val scope: CoroutineScope,
    private val translationService: TranslationService,
    private val taskRegistry: TranslationTaskRegistry,
    private val contentStore: ContentStore,
    private val dao: LibraryDao,
    private val chapterFetcher: ChapterFetcher? = null,
) {
    private class BookQueue {
        val autoTargets = linkedSetOf<Int>()
        val manualTargets = linkedSetOf<Int>()
        val retriedTargets = mutableSetOf<Int>()
        var runningIndex: Int? = null
        var runningManual: Boolean = false
        var completed: Int = 0
        var failed: Int = 0
        var paused: Boolean = false
        var lastError: String? = null
        var stopRequested: Boolean = false
        var worker: Job? = null
        var book: BookEntity? = null
    }

    private val lock = Any()
    private val queues = ConcurrentHashMap<String, BookQueue>()
    private val _states = MutableStateFlow<Map<String, ReadingTranslationQueueState>>(emptyMap())
    val states: StateFlow<Map<String, ReadingTranslationQueueState>> = _states.asStateFlow()

    private val _translated = MutableSharedFlow<ChapterTranslatedEvent>(extraBufferCapacity = 32)
    val translated: SharedFlow<ChapterTranslatedEvent> = _translated.asSharedFlow()

    fun observe(bookId: String) = states.map { it[bookId] }

    fun request(
        book: BookEntity,
        currentIndex: Int,
        chapters: List<ChapterEntity>,
        ahead: Int,
        backfill: Int,
    ) {
        val targets = ReadingTranslationPlanner.plan(currentIndex, chapters, ahead, backfill)
        synchronized(lock) {
            val queue = queues.getOrPut(book.id) { BookQueue() }
            queue.book = book
            queue.autoTargets.clear()
            queue.autoTargets.addAll(targets)
            queue.stopRequested = false
            queue.lastError = null
            publishLocked()
            ensureWorkerLocked(queue)
        }
    }

    fun enqueue(book: BookEntity, chapterIndices: List<Int>) {
        if (chapterIndices.isEmpty()) return
        synchronized(lock) {
            val queue = queues.getOrPut(book.id) { BookQueue() }
            queue.book = book
            queue.manualTargets.addAll(chapterIndices.filter { it > 0 })
            queue.paused = false
            queue.stopRequested = false
            queue.lastError = null
            publishLocked()
            ensureWorkerLocked(queue)
        }
    }

    fun pause(bookId: String) {
        synchronized(lock) {
            val queue = queues[bookId] ?: return
            queue.paused = true
            queue.runningIndex?.let { running ->
                if (queue.runningManual) queue.manualTargets.add(running)
                else queue.autoTargets.add(running)
            }
            queue.runningIndex = null
            queue.runningManual = false
            queue.worker?.cancel()
            queue.worker = null
            publishLocked()
        }
    }

    fun resume(bookId: String) {
        synchronized(lock) {
            val queue = queues[bookId] ?: return
            queue.paused = false
            queue.stopRequested = false
            publishLocked()
            ensureWorkerLocked(queue)
        }
    }

    fun stop(bookId: String) {
        synchronized(lock) {
            val queue = queues[bookId] ?: return
            queue.autoTargets.clear()
            queue.manualTargets.clear()
            queue.retriedTargets.clear()
            queue.stopRequested = true
            queue.paused = false
            queue.worker?.cancel()
            queue.worker = null
            queue.runningIndex = null
            queue.runningManual = false
            queue.completed = 0
            queue.failed = 0
            queue.lastError = null
            publishLocked()
        }
    }

    private fun ensureWorkerLocked(queue: BookQueue) {
        if (queue.paused || queue.stopRequested) return
        if (queue.worker?.isActive == true) return
        if (queue.manualTargets.isEmpty() && queue.autoTargets.isEmpty()) return
        val worker = scope.launch(start = CoroutineStart.LAZY) { runWorker(queue) }
        queue.worker = worker
        worker.start()
    }

    private suspend fun runWorker(queue: BookQueue) {
        val self = coroutineContext[Job]
        try {
            while (true) {
                val picked = synchronized(lock) {
                    if (queue.paused || queue.stopRequested) {
                        null
                    } else {
                        pickNextIndex(queue.manualTargets, queue.autoTargets)?.let { target ->
                            target to (target in queue.manualTargets)
                        }
                    }
                } ?: break
                val (target, fromManual) = picked
                synchronized(lock) {
                    queue.autoTargets.remove(target)
                    queue.manualTargets.remove(target)
                    queue.runningIndex = target
                    queue.runningManual = fromManual
                    publishLocked()
                }
                val result = try {
                    translateTarget(queue, target)
                } catch (error: CancellationException) {
                    throw error
                } catch (_: Exception) {
                    synchronized(lock) { queue.lastError = "第 $target 话翻译异常" }
                    TargetResult(success = false, retryable = true)
                }
                var waitBeforeNext = false
                synchronized(lock) {
                    queue.runningIndex = null
                    queue.runningManual = false
                    when (
                        dispositionOf(
                            success = result.success,
                            skipped = result.skipped,
                            retryable = result.retryable,
                            alreadyRetried = target in queue.retriedTargets,
                        )
                    ) {
                        TargetDisposition.COMPLETED -> queue.completed++
                        TargetDisposition.RETRY -> {
                            queue.retriedTargets += target
                            if (fromManual) queue.manualTargets += target
                            else queue.autoTargets += target
                        }
                        TargetDisposition.FAILED -> queue.failed++
                        TargetDisposition.SKIPPED -> {
                            // Another surface is running this chapter or its slot
                            // is still winding down after cancel; keep it queued.
                            if (fromManual) queue.manualTargets += target
                            else queue.autoTargets += target
                            waitBeforeNext = true
                        }
                    }
                    publishLocked()
                }
                if (waitBeforeNext) delay(300)
            }
        } finally {
            synchronized(lock) {
                if (queue.worker === self) {
                    queue.runningIndex = null
                    queue.runningManual = false
                    queue.worker = null
                    val shouldRestart = !queue.paused &&
                        !queue.stopRequested &&
                        (queue.autoTargets.isNotEmpty() || queue.manualTargets.isNotEmpty())
                    publishLocked()
                    if (shouldRestart) ensureWorkerLocked(queue)
                }
            }
        }
    }

    private suspend fun translateTarget(queue: BookQueue, index: Int): TargetResult {
        val book = queue.book ?: return TargetResult(false)
        if (dao.readState(book.id)?.hidden == true) {
            synchronized(lock) {
                queue.stopRequested = true
                queue.autoTargets.clear()
                queue.manualTargets.clear()
            }
            return TargetResult(false)
        }
        val existingZh = contentStore.readZh(book.storageDir, index)
        if (existingZh != null) {
            val sidecar = runCatching {
                contentStore.readSidecar(book.storageDir, index)
            }.getOrNull()
            // A partial chapter has a zh file but still needs translation.
            if (hasFinalTranslation(sidecar?.status)) return TargetResult(true)
        }
        if (contentStore.readRaw(book.storageDir, index) == null && !book.local) {
            val fetched = runCatchingCancellable {
                chapterFetcher?.ensureChapter(book, index)
            }.getOrNull() == true
            if (!fetched) {
                synchronized(lock) { queue.lastError = "第 $index 话原文下载失败" }
                _translated.tryEmit(ChapterTranslatedEvent(book.id, index, success = false))
                return TargetResult(false, retryable = true)
            }
        }
        if (contentStore.readRaw(book.storageDir, index) == null) {
            synchronized(lock) { queue.lastError = "第 $index 话缺少原文" }
            _translated.tryEmit(ChapterTranslatedEvent(book.id, index, success = false))
            return TargetResult(false)
        }
        if (taskRegistry.isRunning(book.id, index)) {
            // Another surface (reader, chapter list) is already translating this
            // chapter. It is not our completion; do not count it as done.
            return TargetResult(success = false, skipped = true)
        }

        val outcome = coroutineScope {
            var result: TranslationOutcome? = null
            val child = launch(start = CoroutineStart.LAZY) {
                result = translationService.translate(book, index) { done, total ->
                    taskRegistry.reportProgress(book.id, index, done, total)
                }
            }
            if (!taskRegistry.register(book.id, index, child)) {
                child.cancel()
                return@coroutineScope null
            }
            child.start()
            child.join()
            result
        }
        return when (outcome) {
            is TranslationOutcome.Complete -> {
                synchronized(lock) { queue.lastError = null }
                _translated.tryEmit(ChapterTranslatedEvent(book.id, index))
                TargetResult(true)
            }
            is TranslationOutcome.Partial -> {
                synchronized(lock) { queue.lastError = null }
                _translated.tryEmit(ChapterTranslatedEvent(book.id, index))
                TargetResult(true)
            }
            is TranslationOutcome.Failed -> {
                synchronized(lock) { queue.lastError = outcome.reason }
                _translated.tryEmit(ChapterTranslatedEvent(book.id, index, success = false))
                TargetResult(false, retryable = outcome.retryable)
            }
            null -> TargetResult(success = false, skipped = true)
        }
    }

    private fun publishLocked() {
        _states.value = queues.mapValues { (bookId, queue) ->
            ReadingTranslationQueueState(
                bookId = bookId,
                runningIndex = queue.runningIndex,
                pending = (queue.autoTargets + queue.manualTargets).sorted(),
                completed = queue.completed,
                failed = queue.failed,
                paused = queue.paused,
                lastError = queue.lastError,
            )
        }
    }
}

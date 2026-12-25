package com.kacyraho.lightnovel.feature.reader

import android.text.TextPaint
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kacyraho.lightnovel.core.model.ReaderAnchor
import com.kacyraho.lightnovel.core.settings.AppSettings
import com.kacyraho.lightnovel.core.settings.SettingsStore
import com.kacyraho.lightnovel.core.settings.TranslationMode
import com.kacyraho.lightnovel.core.storage.ContentStore
import com.kacyraho.lightnovel.core.text.Paragraphs
import com.kacyraho.lightnovel.core.util.runCatchingCancellable
import com.kacyraho.lightnovel.data.glossary.GlossaryEntry
import com.kacyraho.lightnovel.data.knowledge.DisplayAnchor
import com.kacyraho.lightnovel.data.knowledge.EntityCard
import com.kacyraho.lightnovel.data.knowledge.FactAnchor
import com.kacyraho.lightnovel.data.knowledge.FactAnchorMapper
import com.kacyraho.lightnovel.data.knowledge.KnowledgeExtractionService
import com.kacyraho.lightnovel.data.knowledge.KnowledgeFile
import com.kacyraho.lightnovel.data.knowledge.KnowledgeQueryService
import com.kacyraho.lightnovel.data.knowledge.KnowledgeStatus
import com.kacyraho.lightnovel.data.knowledge.KnowledgeStore
import com.kacyraho.lightnovel.data.knowledge.QueryEntry
import com.kacyraho.lightnovel.data.local.BookEntity
import com.kacyraho.lightnovel.data.local.BookmarkEntity
import com.kacyraho.lightnovel.data.local.ChapterEntity
import com.kacyraho.lightnovel.data.source.ChapterFetcher
import com.kacyraho.lightnovel.data.repository.LibraryRepository
import com.kacyraho.lightnovel.data.story.StoryMemory
import com.kacyraho.lightnovel.data.story.StoryMemoryService
import com.kacyraho.lightnovel.data.story.StoryMemoryStore
import com.kacyraho.lightnovel.data.translation.Hashes
import com.kacyraho.lightnovel.data.translation.TranslationConfig
import com.kacyraho.lightnovel.data.translation.toTranslationConfig
import com.kacyraho.lightnovel.data.translation.TranslationOutcome
import com.kacyraho.lightnovel.data.translation.TranslationService
import com.kacyraho.lightnovel.data.translation.ReadingTranslationCoordinator
import com.kacyraho.lightnovel.data.translation.TranslationTaskEvent
import com.kacyraho.lightnovel.data.translation.TranslationTaskRegistry
import com.kacyraho.lightnovel.data.translation.TranslationVersionStore
import com.kacyraho.lightnovel.data.worldline.Intervention
import com.kacyraho.lightnovel.data.worldline.WorldlineService
import com.kacyraho.lightnovel.reader.engine.MonoPaginator
import com.kacyraho.lightnovel.reader.engine.MonoStyle
import com.kacyraho.lightnovel.reader.engine.ReaderBlock
import com.kacyraho.lightnovel.reader.engine.ReaderChapter
import com.kacyraho.lightnovel.reader.engine.ReaderChapterCache
import com.kacyraho.lightnovel.reader.engine.ReaderLayout
import com.kacyraho.lightnovel.reader.engine.Viewport
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext

data class ReaderUiState(
    val loading: Boolean = true,
    val error: String? = null,
    val bookTitle: String = "",
    val chapterTitle: String = "",
    val chapterIndex: Int,
    val chapterCount: Int = 0,
    val chapterPosition: Int = 0,
    val prevChapterIndex: Int? = null,
    val nextChapterIndex: Int? = null,
    val textKind: String = "raw",
    val fontSizeSp: Float = 18f,
    val lineHeight: Float = 1.7f,
    val marginDp: Float = 16f,
    val paragraphSpacing: Float = 8f,
    val fontFamily: String = "serif",
    val keepScreenOn: Boolean = false,
    val theme: String = "paper",
    val displayMode: String = "translated",
    val readerMode: String = "page",
    val chapterText: String = "",
    val chapterBlocks: List<String> = emptyList(),
    val scrollParagraph: Int = 0,
    val layout: ReaderLayout? = null,
    val pageIndex: Int = 0,
    val revision: Int = 0,
    val translationStatus: TranslationStatus = TranslationStatus.UNTRANSLATED,
    val staleReasons: Set<StaleReason> = emptySet(),
    val staleBannerReason: StaleBannerReason? = null,
    val chapterInfo: ReaderChapterInfo? = null,
    val hasTranslation: Boolean = false,
    val autoTranslateEnabled: Boolean = true,
    val glossaryEntries: List<GlossaryEntry> = emptyList(),
    val glossaryImpact: GlossaryImpact? = null,
    val queryEntries: List<QueryEntry> = emptyList(),
    val knowledgeStatus: KnowledgeStatus? = null,
    val entityCard: EntityCard? = null,
    val queryMode: Boolean = false,
    val queryNames: Map<String, String> = emptyMap(),
    val queryHint: String? = null,
    val paragraphs: List<ReaderParagraph> = emptyList(),
)

data class ReaderTranslationState(
    val running: Boolean = false,
    val message: String? = null,
    val error: String? = null,
    val partial: Boolean = false,
)

data class ReaderWorldlineState(
    val running: Boolean = false,
    val message: String? = null,
    val error: String? = null,
    val createdId: String? = null,
    val createdTitle: String? = null,
)

class ReaderViewModel(
    private val repository: LibraryRepository,
    private val contentStore: ContentStore,
    private val translationService: TranslationService,
    private val settingsStore: SettingsStore,
    private val chapterCache: ReaderChapterCache,
    private val storyMemoryStore: StoryMemoryStore? = null,
    private val storyMemoryService: StoryMemoryService? = null,
    private val knowledgeStore: KnowledgeStore? = null,
    private val knowledgeExtractionService: KnowledgeExtractionService? = null,
    private val knowledgeQueryService: KnowledgeQueryService? = null,
    private val versionStore: TranslationVersionStore? = null,
    private val onlineBookService: ChapterFetcher? = null,
    private val taskRegistry: TranslationTaskRegistry? = null,
    private val readingTranslationCoordinator: ReadingTranslationCoordinator? = null,
    private val translationScope: CoroutineScope? = null,
    private val worldlineService: WorldlineService? = null,
    private val bookId: String,
    private val chapterIndex: Int,
) : ViewModel() {
    private val _state = MutableStateFlow(ReaderUiState(chapterIndex = chapterIndex))
    val state: StateFlow<ReaderUiState> = _state.asStateFlow()

    private val _translationState = MutableStateFlow(ReaderTranslationState())
    val translationState: StateFlow<ReaderTranslationState> = _translationState.asStateFlow()

    private val _worldlineState = MutableStateFlow(ReaderWorldlineState())
    val worldlineState: StateFlow<ReaderWorldlineState> = _worldlineState.asStateFlow()

    private var readerChapter: ReaderChapter? = null
    private var bookEntity: BookEntity? = null
    private var chapterList: List<ChapterEntity> = emptyList()
    private var rawText: String? = null
    private var anchorToRestore: ReaderAnchor? = null
    private var paginationJob: Job? = null
    private var saveJob: Job? = null
    private var loadJob: Job? = null
    private var scrollStateJob: Job? = null
    private var translationJob: Job? = null
    private var extractionJob: Job? = null
    private var knowledgeStatusJob: Job? = null
    private var settingsJob: Job? = null
    private var worldlineJob: Job? = null
    private var glossaryImpactJob: Job? = null
    private var glossaryImpactVersion = 0
    private var autoTranslationAttemptKey: String? = null
    private var retryAction: (() -> Unit)? = null
    private var lastKey: String? = null
    private var currentConfigHash: String? = null
    private var currentLegacyConfigHash: String? = null
    private var currentTranslationConfig: TranslationConfig? = null
    private var currentGlossaryRevision: String = ""
    private var currentGlossaryHash: String = ""
    private var currentStoryMemory: StoryMemory? = null
    private var currentKnowledge: KnowledgeFile? = null
    private var currentReadAnchor: FactAnchor? = null
    private var translatedThroughCache: Int = 0
    private var currentSettings: AppSettings? = null

    private val taskKey: String = "$bookId/$chapterIndex"

    init {
        viewModelScope.launch {
            taskRegistry?.events?.collect { event ->
                if (event.bookId == bookId) {
                    chapterCache.clearBook(bookId)
                    if (event.chapterIndex == chapterIndex) {
                        if (event is TranslationTaskEvent.Cancelled) {
                            autoTranslationAttemptKey = taskKey
                            _translationState.value = ReaderTranslationState(message = "已取消")
                        }
                        load()
                    }
                }
            }
        }
        viewModelScope.launch {
            var loaded = false
            settingsStore.settings.collect { settings ->
                val previous = currentSettings
                currentSettings = settings
                if (!loaded) {
                    loaded = true
                    _state.value = _state.value.copy(
                        fontSizeSp = settings.readerFontSizeSp,
                        lineHeight = settings.readerLineHeight,
                        marginDp = settings.readerMarginDp,
                        paragraphSpacing = settings.readerParagraphSpacing,
                        fontFamily = settings.readerFontFamily,
                        keepScreenOn = settings.readerKeepScreenOn,
                        theme = settings.readerTheme,
                        displayMode = settings.readerDisplayMode,
                        readerMode = settings.readerMode,
                        autoTranslateEnabled = settings.autoTranslateWhileReading,
                    )
                    load()
                } else if (previous != null) {
                    _state.value = _state.value.copy(
                        autoTranslateEnabled = settings.autoTranslateWhileReading,
                    )
                    if (previous.autoTranslateWhileReading && !settings.autoTranslateWhileReading) {
                        readingTranslationCoordinator?.pause(bookId)
                    } else if (!previous.autoTranslateWhileReading && settings.autoTranslateWhileReading) {
                        autoTranslationAttemptKey = null
                        readingTranslationCoordinator?.resume(bookId)
                        load()
                    }
                    if (previous.translateAheadChapters != settings.translateAheadChapters ||
                        previous.translateBackfillChapters != settings.translateBackfillChapters
                    ) {
                        bookEntity?.let { book ->
                            readingTranslationCoordinator?.request(
                                book = book,
                                currentIndex = chapterIndex,
                                chapters = chapterList,
                                ahead = settings.translateAheadChapters,
                                backfill = settings.translateBackfillChapters,
                            )
                        }
                    }
                }
            }
        }
    }

    fun resetTypography() {
        setFontSize(18f)
        setLineHeight(1.7f)
        setReaderMargin(16f)
        setParagraphSpacing(8f)
    }

    private fun captureAnchorForRepagination() {
        if (anchorToRestore == null) {
            anchorToRestore = currentAnchor()
        }
    }

    fun setFontSize(sizeSp: Float) {
        captureAnchorForRepagination()
        val value = sizeSp.coerceIn(12f, 30f)
        _state.value = _state.value.copy(fontSizeSp = value)
        persistSettings()
    }

    fun setLineHeight(lineHeight: Float) {
        captureAnchorForRepagination()
        val value = lineHeight.coerceIn(1.2f, 2.4f)
        _state.value = _state.value.copy(lineHeight = value)
        persistSettings()
    }

    fun setTheme(theme: String) {
        _state.value = _state.value.copy(theme = theme)
        persistSettings()
    }

    fun setReaderMargin(value: Float) {
        captureAnchorForRepagination()
        _state.value = _state.value.copy(marginDp = value.coerceIn(8f, 48f))
        persistSettings()
    }

    fun setParagraphSpacing(value: Float) {
        captureAnchorForRepagination()
        _state.value = _state.value.copy(paragraphSpacing = value.coerceIn(0f, 32f))
        persistSettings()
    }

    fun setFontFamily(value: String) {
        if (value !in setOf("serif", "sans", "mono")) return
        captureAnchorForRepagination()
        _state.value = _state.value.copy(fontFamily = value)
        lastKey = null
        persistSettings()
    }

    fun setKeepScreenOn(value: Boolean) {
        _state.value = _state.value.copy(keepScreenOn = value)
        persistSettings()
    }

    fun setReaderMode(mode: String) {
        if (mode == _state.value.readerMode) return
        if (mode == "page") {
            anchorToRestore = ReaderAnchor(
                chapterIndex = chapterIndex,
                paragraphId = currentParagraphIndex(),
                charOffset = 0,
            )
            lastKey = null
        } else {
            val pageAnchor = currentAnchor()
            if (pageAnchor != null) {
                _state.value = _state.value.copy(
                    scrollParagraph = lineForParagraph(
                        _state.value.paragraphs,
                        _state.value.displayMode,
                        pageAnchor.paragraphId,
                    ),
                )
            }
        }
        _state.value = _state.value.copy(
            readerMode = mode,
            revision = _state.value.revision + 1,
        )
        persistSettings()
    }

    fun setDisplayMode(mode: String) {
        if (mode == _state.value.displayMode) return
        val currentAnchor = currentAnchor()
            ?: if (_state.value.readerMode == "scroll") {
                ReaderAnchor(chapterIndex, _state.value.scrollParagraph, 0)
            } else {
                null
            }
        _state.value = _state.value.copy(displayMode = mode)
        persistSettings()
        if (mode == "raw") {
            readingTranslationCoordinator?.pause(bookId)
        } else if (currentSettings?.autoTranslateWhileReading == true) {
            readingTranslationCoordinator?.resume(bookId)
        }
        anchorToRestore = currentAnchor
        load()
    }

    val bookmarks: StateFlow<List<BookmarkEntity>> = repository
        .observeBookmarks(bookId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _bookmarkNotice = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val bookmarkNotice: SharedFlow<String> = _bookmarkNotice.asSharedFlow()

    private var searchJob: Job? = null
    private var searchGeneration = 0
    private val _searchResults = MutableStateFlow<List<BookSearchHit>>(emptyList())
    val searchResults: StateFlow<List<BookSearchHit>> = _searchResults.asStateFlow()
    private val _searching = MutableStateFlow(false)
    val searching: StateFlow<Boolean> = _searching.asStateFlow()

    fun searchBook(query: String) {
        searchJob?.cancel()
        val generation = ++searchGeneration
        if (query.isBlank()) {
            _searchResults.value = emptyList()
            _searching.value = false
            return
        }
        val book = bookEntity ?: return
        searchJob = viewModelScope.launch {
            _searching.value = true
            try {
                val hits = BookSearchService(contentStore).search(
                    book = book,
                    chapters = chapterList,
                    query = query,
                    preferTranslated = _state.value.displayMode != "raw",
                )
                if (generation == searchGeneration) {
                    _searchResults.value = hits
                }
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                if (generation == searchGeneration) {
                    _searchResults.value = emptyList()
                }
            } finally {
                if (generation == searchGeneration) {
                    _searching.value = false
                }
            }
        }
    }

    fun clearSearch() {
        searchJob?.cancel()
        searchGeneration++
        _searchResults.value = emptyList()
        _searching.value = false
    }

    fun addBookmark() {
        val anchor = currentAnchor()
            ?: if (_state.value.readerMode == "scroll") {
                ReaderAnchor(chapterIndex, currentParagraphIndex(), 0)
            } else {
                null
            }
            ?: return
        val paragraph = _state.value.paragraphs.getOrNull(anchor.paragraphId)
        val text = if (_state.value.displayMode == "raw") {
            paragraph?.source
        } else {
            paragraph?.translated ?: paragraph?.source
        }
        val preview = text.orEmpty().trim().take(40)
        viewModelScope.launch {
            repository.upsertBookmark(
                BookmarkEntity(
                    bookId = bookId,
                    chapterIdx = chapterIndex,
                    paragraphId = anchor.paragraphId,
                    charOffset = anchor.charOffset,
                    preview = preview.ifBlank { "第 ${anchor.paragraphId + 1} 段" },
                    createdAt = java.time.Instant.now().toString(),
                ),
            )
            _bookmarkNotice.emit("已添加书签")
        }
    }

    fun removeBookmark(bookmark: BookmarkEntity) {
        viewModelScope.launch {
            repository.deleteBookmark(bookmark.bookId, bookmark.chapterIdx, bookmark.paragraphId)
        }
    }

    fun jumpToAnchor(anchor: ReaderAnchor) {
        viewModelScope.launch {
            repository.updateProgress(bookId, anchor)
            anchorToRestore = anchor
            lastKey = null
            load()
        }
    }

    fun onViewportChanged(
        viewport: Viewport,
        paint: TextPaint,
        fontSizeSp: Float,
        lineHeight: Float,
    ) {        val chapter = readerChapter ?: return
        val key = "${viewport.widthPx}x${viewport.heightPx}:$fontSizeSp:$lineHeight:" +
            "${paint.typeface}:${paint.color}:${chapter.text.hashCode()}:" +
            _state.value.queryNames.hashCode()
        if (key == lastKey) return
        lastKey = key
        paginationJob?.cancel()
        paginationJob = viewModelScope.launch {
            val layout = withContext(Dispatchers.Default) {
                MonoPaginator().paginate(
                    chapter = chapter,
                    viewport = viewport,
                    paint = paint,
                    style = MonoStyle(fontSizeSp, lineHeight),
                    highlights = _state.value.queryNames,
                )
            }
            val target = anchorToRestore?.let { anchor ->
                pageForAnchor(layout, anchor)
            } ?: _state.value.pageIndex.coerceIn(0, layout.pages.lastIndex)
            anchorToRestore = null
            _state.value = _state.value.copy(layout = layout, pageIndex = target)
        }
    }

    fun translateChapter() {
        if (_translationState.value.running) return
        if (taskRegistry?.isRunning(bookId, chapterIndex) == true) {
            _translationState.value = ReaderTranslationState(
                message = "本章已有翻译任务，等待完成",
            )
            return
        }
        retryAction = null
        val book = bookEntity ?: return
        val raw = rawText
        if (raw.isNullOrBlank()) {
            _translationState.value = ReaderTranslationState(
                error = "本章原文还没下载，先下载本章再翻译",
            )
            return
        }
        _translationState.value = ReaderTranslationState(
            running = true,
            message = "准备翻译",
        )
        _state.value = _state.value.copy(translationStatus = TranslationStatus.TRANSLATING)
        val job = (translationScope ?: viewModelScope).launch(start = CoroutineStart.LAZY) {
            try {
                val currentAnchor = _state.value.layout
                    ?.pages
                    ?.getOrNull(_state.value.pageIndex)
                    ?.startAnchor
                    ?: if (_state.value.readerMode == "scroll") {
                        ReaderAnchor(chapterIndex, currentParagraphIndex(), 0)
                    } else {
                        null
                    }
                val outcome = translationService.translate(book, chapterIndex) { done, total ->
                    taskRegistry?.reportProgress(bookId, chapterIndex, done, total)
                    _translationState.value = ReaderTranslationState(
                        running = true,
                        message = "翻译中 $done/$total",
                    )
                }
                when (outcome) {
                    is TranslationOutcome.Complete -> {
                        _translationState.value = ReaderTranslationState(
                            running = true,
                            message = "翻译完成，正在更新故事记忆…",
                        )
                        updateMemoryAfterTranslation(book)
                        _translationState.value = ReaderTranslationState(
                            message = summary("翻译完成", outcome.sidecar),
                        )
                        chapterCache.clearBook(bookId)
                        anchorToRestore = currentAnchor
                        load()
                    }

                    is TranslationOutcome.Partial -> {
                        _translationState.value = ReaderTranslationState(
                            running = true,
                            message = "翻译完成，正在更新故事记忆…",
                        )
                        updateMemoryAfterTranslation(book)
                        _translationState.value = ReaderTranslationState(
                            message = summary(
                                "部分完成：${outcome.sidecar.incompleteParagraphs.size} 段保留原文",
                                outcome.sidecar,
                            ),
                            partial = true,
                        )
                        chapterCache.clearBook(bookId)
                        anchorToRestore = currentAnchor
                        load()
                    }

                    is TranslationOutcome.Failed -> {
                        _translationState.value = ReaderTranslationState(
                            error = outcome.reason,
                        )
                        retryAction = { translateChapter() }
                        load()
                    }
                }
            } catch (error: CancellationException) {
                retryAction = null
                if (_translationState.value.running) {
                    _translationState.value = ReaderTranslationState(message = "已取消翻译")
                }
                chapterCache.clearBook(bookId)
                load()
                throw error
            } catch (error: Exception) {
                retryAction = { translateChapter() }
                _translationState.value = ReaderTranslationState(
                    error = "翻译异常：${error.message?.take(120) ?: "未知错误"}",
                )
                chapterCache.clearBook(bookId)
                load()
            }
        }
        translationJob = job
        if (taskRegistry?.register(bookId, chapterIndex, job) == false) {
            translationJob = null
            _translationState.value = ReaderTranslationState(message = "本章已有翻译任务在运行")
            load()
            return
        }
        job.start()
    }

    fun retryTranslation() {
        val retry = retryAction
        retryAction = null
        if (retry != null) {
            retry()
            return
        }
        autoTranslationAttemptKey = null
        translateChapter()
    }

    fun dismissTranslationNotice() {
        if (_translationState.value.running) return
        _translationState.value = ReaderTranslationState()
    }

    private suspend fun updateMemoryAfterTranslation(book: BookEntity) {
        try {
            knowledgeExtractionService?.extractChapter(book, chapterIndex)
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
        }
        try {
            storyMemoryService?.generateSummary(book, chapterIndex)
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
        }
        syncSidecarRevision(book)
    }

    private fun syncSidecarRevision(book: BookEntity) {
        val settings = currentSettings ?: return
        val store = storyMemoryStore ?: return
        val memory = store.load(book.storageDir, book.id, book.title)
        val revision = memory.revision
        if (revision.isBlank()) return
        val previousTail = if (chapterIndex > 1) {
            contentStore.readZh(book.storageDir, chapterIndex - 1)?.takeLast(400).orEmpty()
        } else {
            ""
        }
        val config = settings.toTranslationConfig(memory, previousTail)
        val sidecar = runCatching {
            contentStore.readSidecar(book.storageDir, chapterIndex)
        }.getOrNull() ?: return
        if (sidecar.storyRevision == revision &&
            sidecar.glossaryRevision == revision &&
            sidecar.translationConfigHash == config.cacheKey()
        ) {
            return
        }
        runCatching {
            contentStore.writeSidecar(
                book.storageDir,
                chapterIndex,
                sidecar.copy(
                    translationConfigHash = config.cacheKey(),
                    storyRevision = revision,
                ),
            )
        }
    }

    fun retranslateParagraph(paragraphIndex: Int) {
        if (_translationState.value.running) return
        if (taskRegistry?.isRunning(bookId, chapterIndex) == true) return
        val book = bookEntity ?: return
        if (paragraphIndex < 0) return
        retryAction = null
        _translationState.value = ReaderTranslationState(
            running = true,
            message = "正在重译第 ${paragraphIndex + 1} 段",
        )
        _state.value = _state.value.copy(translationStatus = TranslationStatus.TRANSLATING)
        val job = (translationScope ?: viewModelScope).launch(start = CoroutineStart.LAZY) {
            try {
                val outcome =
                    translationService.retranslateParagraph(book, chapterIndex, paragraphIndex)
                when (outcome) {
                    is TranslationOutcome.Complete -> {
                        _translationState.value = ReaderTranslationState(
                            message = summary("段落重译完成", outcome.sidecar),
                        )
                        chapterCache.clearBook(bookId)
                        load()
                    }

                    is TranslationOutcome.Partial -> {
                        _translationState.value = ReaderTranslationState(
                            message = summary("段落重译完成，但本章仍不完整", outcome.sidecar),
                            partial = true,
                        )
                        chapterCache.clearBook(bookId)
                        load()
                    }

                    is TranslationOutcome.Failed -> {
                        _translationState.value = ReaderTranslationState(error = outcome.reason)
                        retryAction = { retranslateParagraph(paragraphIndex) }
                        load()
                    }
                }
            } catch (error: CancellationException) {
                retryAction = null
                if (_translationState.value.running) {
                    _translationState.value = ReaderTranslationState(message = "已取消段落重译")
                }
                load()
                throw error
            } catch (error: Exception) {
                retryAction = { retranslateParagraph(paragraphIndex) }
                _translationState.value = ReaderTranslationState(
                    error = "段落重译异常：${error.message?.take(120) ?: "未知错误"}",
                )
                load()
            }
        }
        translationJob = job
        if (taskRegistry?.register(bookId, chapterIndex, job) == false) {
            translationJob = null
            _translationState.value = ReaderTranslationState(message = "已有翻译任务在运行")
            load()
            return
        }
        job.start()
    }

    fun clearGlossaryImpact() {
        glossaryImpactJob?.cancel()
        glossaryImpactJob = null
        glossaryImpactVersion++
        if (_state.value.glossaryImpact != null) {
            _state.value = _state.value.copy(glossaryImpact = null)
        }
    }

    fun estimateGlossaryImpact(source: String, aliases: List<String>) {
        val book = bookEntity ?: return
        val terms = (listOf(source) + aliases).map(String::trim).filter(String::isNotBlank)
        glossaryImpactJob?.cancel()
        glossaryImpactJob = null
        val version = ++glossaryImpactVersion
        if (terms.isEmpty()) {
            _state.value = _state.value.copy(glossaryImpact = GlossaryImpact(0, 0, 0.0))
            return
        }
        _state.value = _state.value.copy(glossaryImpact = null)
        glossaryImpactJob = viewModelScope.launch(Dispatchers.IO) {
            var chapters = 0
            var characters = 0
            chapterList.forEach { chapter ->
                val raw = contentStore.readRaw(book.storageDir, chapter.idx) ?: return@forEach
                if (terms.any { it in raw }) {
                    chapters++
                    characters += raw.length
                }
            }
            if (version != glossaryImpactVersion) return@launch
            val tokensIn = characters * 0.65
            val tokensOut = characters * 0.80
            val cost = tokensIn / 1_000_000.0 * 2.0 + tokensOut / 1_000_000.0 * 8.0
            _state.value = _state.value.copy(
                glossaryImpact = GlossaryImpact(chapters, characters, cost),
            )
        }
    }

    fun saveGlossary(entry: GlossaryEntry) {
        val book = bookEntity ?: return
        val store = storyMemoryStore ?: return
        clearGlossaryImpact()
        viewModelScope.launch(Dispatchers.IO) {
            val memory = store.load(book.storageDir, book.id, book.title)
            val updated = memory.glossary
                .filterNot { it.id == entry.id || it.source == entry.source } + entry
            val saved = store.save(book.storageDir, memory.copy(glossary = updated))
            applyMemory(book, saved)
            _state.value = _state.value.copy(glossaryEntries = saved.glossary)
            load()
        }
    }

    fun deleteGlossary(id: String) {
        val book = bookEntity ?: return
        val store = storyMemoryStore ?: return
        clearGlossaryImpact()
        viewModelScope.launch(Dispatchers.IO) {
            val memory = store.load(book.storageDir, book.id, book.title)
            val saved = store.save(
                book.storageDir,
                memory.copy(glossary = memory.glossary.filterNot { it.id == id }),
            )
            applyMemory(book, saved)
            _state.value = _state.value.copy(glossaryEntries = saved.glossary)
            load()
        }
    }

    private fun applyMemory(book: BookEntity, memory: StoryMemory) {
        currentStoryMemory = memory
        currentGlossaryRevision = memory.revision
        currentGlossaryHash = StoryMemoryStore.glossaryRevision(memory)
        val settings = currentSettings ?: return
        val previousTail = if (chapterIndex > 1) {
            contentStore.readZh(book.storageDir, chapterIndex - 1)?.takeLast(400).orEmpty()
        } else {
            ""
        }
        val config = settings.toTranslationConfig(memory, previousTail)
        currentTranslationConfig = config
        currentConfigHash = config.cacheKey()
        currentLegacyConfigHash = config.legacyCacheKey()
    }

    fun polishChapter() {
        if (_translationState.value.running) return
        if (taskRegistry?.isRunning(bookId, chapterIndex) == true) return
        val book = bookEntity ?: return
        retryAction = null
        _translationState.value = ReaderTranslationState(
            running = true,
            message = "正在润色本章",
        )
        _state.value = _state.value.copy(translationStatus = TranslationStatus.TRANSLATING)
        val job = (translationScope ?: viewModelScope).launch(start = CoroutineStart.LAZY) {
            try {
                val outcome = translationService.polishChapter(book, chapterIndex)
                when (outcome) {
                    is TranslationOutcome.Complete -> {
                        _translationState.value = ReaderTranslationState(
                            message = summary("润色完成", outcome.sidecar),
                        )
                        chapterCache.clearBook(bookId)
                        load()
                    }
                    is TranslationOutcome.Partial -> {
                        _translationState.value = ReaderTranslationState(
                            message = summary("润色完成，但本章仍不完整", outcome.sidecar),
                            partial = true,
                        )
                        chapterCache.clearBook(bookId)
                        load()
                    }
                    is TranslationOutcome.Failed -> {
                        _translationState.value = ReaderTranslationState(error = outcome.reason)
                        retryAction = { polishChapter() }
                        load()
                    }
                }
            } catch (error: CancellationException) {
                retryAction = null
                if (_translationState.value.running) {
                    _translationState.value = ReaderTranslationState(message = "已取消润色")
                }
                load()
                throw error
            } catch (error: Exception) {
                retryAction = { polishChapter() }
                _translationState.value = ReaderTranslationState(
                    error = "润色异常：${error.message?.take(120) ?: "未知错误"}",
                )
                load()
            }
        }
        translationJob = job
        if (taskRegistry?.register(bookId, chapterIndex, job) == false) {
            translationJob = null
            _translationState.value = ReaderTranslationState(message = "已有翻译任务在运行")
            load()
            return
        }
        job.start()
    }

    fun cancelTranslation() {
        retryAction = null
        if (extractionJob?.isActive == true) {
            extractionJob?.cancel()
            extractionJob = null
            _translationState.value = ReaderTranslationState(message = "已取消资料更新")
            return
        }
        autoTranslationAttemptKey = taskKey
        taskRegistry?.cancel(bookId, chapterIndex)
        translationJob?.cancel()
        translationJob = null
        _translationState.value = ReaderTranslationState(message = "已取消")
        val book = bookEntity
        if (book != null) {
            (translationScope ?: viewModelScope).launch {
                translationService.markCancelled(book, chapterIndex)
                load()
            }
        } else {
            load()
        }
    }

    fun createWorldline(editedText: String) {
        if (_worldlineState.value.running) return
        val book = bookEntity ?: return
        val service = worldlineService ?: run {
            _worldlineState.value = ReaderWorldlineState(error = "世界线服务不可用")
            return
        }
        val text = editedText.trim()
        if (text.isBlank()) {
            _worldlineState.value = ReaderWorldlineState(error = "正文不能为空")
            return
        }
        val forkParagraph = currentParagraphIndex()
        _worldlineState.value = ReaderWorldlineState(
            running = true,
            message = "正在按修改生成…",
        )
        worldlineJob = viewModelScope.launch(Dispatchers.IO) {
            service.createBranch(
                book = book,
                title = "",
                forkChapter = chapterIndex,
                forkParagraph = forkParagraph,
                intervention = Intervention(),
                mode = "exploration",
                forkText = text,
            ).onSuccess { branch ->
                _worldlineState.value = ReaderWorldlineState(
                    message = "已生成：${branch.title}",
                    createdId = branch.id,
                    createdTitle = branch.title,
                )
            }.onFailure {
                _worldlineState.value = ReaderWorldlineState(
                    error = it.message?.take(240) ?: "生成失败",
                )
            }
        }
    }

    fun cancelWorldline() {
        worldlineJob?.cancel()
        worldlineJob = null
        if (_worldlineState.value.running) {
            _worldlineState.value = ReaderWorldlineState(error = "已取消生成")
        }
    }

    fun consumeWorldlineResult() {
        if (_worldlineState.value.running) return
        _worldlineState.value = ReaderWorldlineState()
    }

    fun onPageChanged(pageIndex: Int) {
        val layout = _state.value.layout ?: return
        if (pageIndex !in layout.pages.indices) return
        _state.value = _state.value.copy(pageIndex = pageIndex)
        refreshKnowledgeStatus()
        val anchor = layout.pages[pageIndex].startAnchor
        saveJob?.cancel()
        saveJob = viewModelScope.launch(start = CoroutineStart.UNDISPATCHED) {
            withContext(NonCancellable) {
                repository.updateProgress(bookId, anchor)
            }
        }
    }

    private fun load() {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            withContext(Dispatchers.IO) {
                val loaded = runCatchingCancellable {
                    val book = repository.book(bookId) ?: error("书不存在")
                    val chapters = repository.observeChapters(bookId).first()
                    val chapter = chapters.firstOrNull { it.idx == chapterIndex }
                        ?: error("章节不存在")
                    if (!book.local &&
                        contentStore.readRaw(book.storageDir, chapterIndex) == null &&
                        contentStore.readZh(book.storageDir, chapterIndex) == null
                    ) {
                        _state.value = _state.value.copy(loading = true, error = null)
                        onlineBookService?.ensureChapter(book, chapterIndex)
                    }
                    val readState = repository.readState(bookId)
                    val displayMode = _state.value.displayMode
                    val actualZh = contentStore.readZh(book.storageDir, chapterIndex)
                    val cached = chapterCache.get(bookId, chapterIndex, displayMode)
                    val readerChapter = cached
                        ?.takeIf { cacheMatches(it, actualZh, displayMode) }
                        ?: buildChapter(book, chapter, displayMode).also {
                            chapterCache.put(bookId, chapterIndex, displayMode, it)
                        }
                    val restore = if (readState?.progressIdx == chapterIndex) {
                        ReaderAnchor(
                            chapterIndex = chapterIndex,
                            paragraphId = readState.progressBlock,
                            charOffset = readState.progressChar,
                        )
                    } else {
                        null
                    }
                    Triple(book, readerChapter, chapters) to restore
                }

                loaded.onSuccess { (payload, restore) ->
                    ensureActive()
                    val (book, readerChapter, chapters) = payload
                    anchorToRestore = anchorToRestore ?: restore
                    bookEntity = book
                    chapterList = chapters
                    refreshStoryMemory(book)
                    refreshKnowledge(book)
                    val raw = contentStore.readRaw(book.storageDir, chapterIndex)
                    val zh = contentStore.readZh(book.storageDir, chapterIndex)
                    rawText = raw
                    val sidecar = runCatching {
                        contentStore.readSidecar(book.storageDir, chapterIndex)
                    }.getOrNull()
                    val stale = staleReasons(raw, sidecar, _state.value.displayMode)
                    val previous = versionStore?.latest(book.storageDir, chapterIndex)
                    val changedParagraphs = if (previous != null && zh != null) {
                        versionStore?.diffParagraphs(previous.text, zh) ?: 0
                    } else {
                        0
                    }
                    this@ReaderViewModel.readerChapter = readerChapter
                    lastKey = null
                    val loadedParagraphs = buildParagraphs(
                        raw,
                        zh,
                        sidecar?.incompleteParagraphs.orEmpty().toSet(),
                    )
                    val navigation = chapterNeighbors(chapters.map { it.idx }, chapterIndex)
                    val restoredLine = if (_state.value.readerMode == "scroll") {
                        restore?.let {
                            lineForParagraph(
                                loadedParagraphs,
                                _state.value.displayMode,
                                it.paragraphId,
                            )
                        } ?: 0
                    } else {
                        restore?.paragraphId ?: 0
                    }
                    _state.value = _state.value.copy(
                        loading = false,
                        error = null,
                        bookTitle = book.titleZh ?: book.title,
                        chapterTitle = readerChapter.title,
                        chapterCount = chapters.size,
                        chapterPosition = navigation.position,
                        prevChapterIndex = navigation.previous,
                        nextChapterIndex = navigation.next,
                        textKind = readerChapter.textKind,
                        chapterText = readerChapter.text,
                        chapterBlocks = readerScrollBlocks(
                            readerChapter.blocks,
                            readerChapter.text,
                        ),
                        scrollParagraph = restoredLine,
                        revision = _state.value.revision + 1,
                        translationStatus = statusFor(
                            zh = zh,
                            sidecar = sidecar,
                            stale = stale,
                            chapterStatus = chapters.firstOrNull { it.idx == chapterIndex }?.status,
                            externalRunning = taskRegistry?.isRunning(bookId, chapterIndex) == true,
                        ),
                        hasTranslation = zh != null,
                        staleReasons = stale,
                        staleBannerReason = staleBannerReason(stale),
                        chapterInfo = sidecar?.let {
                            ReaderChapterInfo(
                                model = it.modelId,
                                translatedAt = it.translatedAt,
                                tokensIn = it.tokens.input,
                                tokensOut = it.tokens.output,
                                costCny = it.cost.amount,
                                incompleteParagraphs = it.incompleteParagraphs.size,
                                cacheKey = it.contentSha256.take(12),
                                oldVersionAvailable = previous != null,
                                oldTranslatedAt = previous?.sidecar?.translatedAt,
                                changedParagraphs = changedParagraphs,
                            )
                        },
                        glossaryEntries = currentStoryMemory?.glossary.orEmpty(),
                        knowledgeStatus = _state.value.knowledgeStatus,
                        paragraphs = loadedParagraphs,
                    )
                    prefetchAdjacent(book, chapters, _state.value.displayMode)
                    maybeStartTranslationWindow(book, chapters, zh)
                }.onFailure { error ->
                    _state.value = _state.value.copy(
                        loading = false,
                        error = error.message ?: "加载失败",
                    )
                }
            }
        }
    }

    private fun refreshStoryMemory(book: BookEntity) {
        val memory = storyMemoryStore?.load(book.storageDir, book.id, book.title)
        currentStoryMemory = memory
        currentGlossaryRevision = memory?.revision.orEmpty()
        currentGlossaryHash = memory?.let(StoryMemoryStore::glossaryRevision).orEmpty()
        val settings = currentSettings ?: return
        val previousTail = if (chapterIndex > 1) {
            contentStore.readZh(book.storageDir, chapterIndex - 1)?.takeLast(400).orEmpty()
        } else {
            ""
        }
        val config = settings.toTranslationConfig(memory, previousTail)
        currentTranslationConfig = config
        currentConfigHash = config.cacheKey()
        currentLegacyConfigHash = config.legacyCacheKey()
    }

    private fun refreshKnowledge(book: BookEntity) {
        val knowledge = knowledgeStore?.load(book.storageDir, book.id, book.title) ?: return
        currentKnowledge = knowledge
        refreshKnowledgeStatus(knowledge)
        viewModelScope.launch(Dispatchers.IO) {
            val through = translatedThrough(book)
            withContext(Dispatchers.Main) {
                translatedThroughCache = through
                refreshKnowledgeStatus(knowledge)
            }
        }
    }

    private fun refreshKnowledgeStatus(knowledge: KnowledgeFile? = currentKnowledge) {
        val service = knowledgeQueryService ?: return
        val current = knowledge ?: return
        val degraded = currentTranslationConfig?.mode == TranslationMode.SAKURA
        val paragraph = currentParagraphIndex()
        val read = FactAnchorMapper.readAnchor(chapterIndex, paragraph, degraded)
        val display = DisplayAnchor(
            chapter = chapterIndex,
            paragraph = paragraph,
            charOffset = 0,
            quoteHash = "",
        )
        val translated = translatedThroughCache
        currentReadAnchor = read
        val queryMode = _state.value.queryMode
        val names = if (queryMode) service.visibleNames(current, read) else emptyMap()
        val namesChanged = names != _state.value.queryNames
        _state.value = _state.value.copy(
            knowledgeStatus = service.status(
                knowledge = current,
                readAnchor = read,
                displayAnchor = display,
                translatedThrough = translated,
                locationDegraded = degraded,
            ),
            queryNames = names,
            queryHint = if (queryMode && names.isEmpty()) {
                "本章还没有可查询资料"
            } else {
                null
            },
            revision = if (namesChanged) {
                _state.value.revision + 1
            } else {
                _state.value.revision
            },
        )
    }

    private fun scheduleKnowledgeStatusRefresh() {
        knowledgeStatusJob?.cancel()
        knowledgeStatusJob = viewModelScope.launch {
            delay(120)
            refreshKnowledgeStatus()
        }
    }

    private fun translatedThrough(book: BookEntity): Int {
        var value = 0
        chapterList.forEach { chapter ->
            if (chapter.idx <= chapterIndex &&
                contentStore.readZh(book.storageDir, chapter.idx) != null
            ) {
                value = maxOf(value, chapter.idx)
            }
        }
        return value
    }

    private fun currentParagraphIndex(): Int {
        val state = _state.value
        if (state.readerMode == "scroll") {
            return paragraphIndexForLine(state.paragraphs, state.displayMode, state.scrollParagraph)
        }
        return state.layout?.pages?.getOrNull(state.pageIndex)
            ?.startAnchor?.paragraphId
            ?: state.scrollParagraph
    }

    private fun paragraphIndexForScrollLine(state: ReaderUiState, line: Int): Int =
        paragraphIndexForLine(state.paragraphs, state.displayMode, line)

    fun openQuery() {
        refreshQueryEntries()
    }

    fun toggleQueryMode() {
        val enabled = !_state.value.queryMode
        val names = if (enabled) {
            val knowledge = currentKnowledge
            val anchor = currentReadAnchor
            if (knowledge != null && anchor != null) {
                knowledgeQueryService?.visibleNames(knowledge, anchor).orEmpty()
            } else {
                emptyMap()
            }
        } else {
            emptyMap()
        }
        _state.value = _state.value.copy(
            queryMode = enabled,
            queryNames = names,
            queryHint = if (enabled && names.isEmpty()) {
                "本章还没有可查询资料"
            } else {
                null
            },
            revision = _state.value.revision + 1,
        )
        if (enabled) {
            bookEntity?.let { book ->
                viewModelScope.launch(Dispatchers.IO) {
                    knowledgeExtractionService?.pruneGenericGlossary(book)
                }
            }
        }
        if (enabled && currentKnowledge?.extractedChapters?.contains(chapterIndex) != true &&
            !_translationState.value.running
        ) {
            extractCurrentChapter()
        }
    }

    fun selectEntity(entityId: String) {
        val knowledge = currentKnowledge ?: return
        val anchor = currentReadAnchor ?: return
        val status = _state.value.knowledgeStatus ?: return
        _state.value = _state.value.copy(
            entityCard = knowledgeQueryService?.entityCard(
                knowledge = knowledge,
                entityId = entityId,
                readAnchor = anchor,
                status = status,
            ),
        )
    }

    fun closeEntity() {
        _state.value = _state.value.copy(entityCard = null)
    }

    fun extractCurrentChapter() {
        val book = bookEntity ?: return
        val service = knowledgeExtractionService ?: return
        retryAction = null
        if (_translationState.value.running) return
        extractionJob?.cancel()
        extractionJob = viewModelScope.launch(Dispatchers.IO) {
            try {
                _translationState.value = ReaderTranslationState(
                    running = true,
                    message = "正在更新本章资料。",
                )
                val result = service.extractChapter(book, chapterIndex)
                result.onSuccess {
                    retryAction = null
                    currentKnowledge = it
                    refreshKnowledgeStatus(it)
                    refreshQueryEntries()
                    _translationState.value = ReaderTranslationState(message = "本章资料已更新")
                }.onFailure {
                    retryAction = { extractCurrentChapter() }
                    _translationState.value = ReaderTranslationState(
                        error = "资料更新失败：${it.message}",
                    )
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                retryAction = { extractCurrentChapter() }
                _translationState.value = ReaderTranslationState(
                    error = "资料更新异常：${error.message?.take(120) ?: "未知错误"}",
                )
            } finally {
                extractionJob = null
            }
        }
    }

    private fun refreshQueryEntries() {
        val knowledge = currentKnowledge ?: return
        val anchor = currentReadAnchor ?: return
        val service = knowledgeQueryService ?: return
        val paragraphs = _state.value.paragraphs
        val index = currentParagraphIndex()
        val texts = ((index - 1)..(index + 1)).mapNotNull { i ->
            paragraphs.getOrNull(i)?.let { paragraph ->
                listOfNotNull(paragraph.source, paragraph.translated).joinToString("\n")
            }
        }
        _state.value = _state.value.copy(
            queryEntries = service.queryEntries(knowledge, anchor, texts),
        )
    }

    private fun cacheMatches(
        chapter: ReaderChapter,
        zh: String?,
        displayMode: String,
    ): Boolean {
        if (displayMode == "raw") return true
        return if (zh == null) {
            chapter.textKind == "raw" || chapter.textKind == "missing"
        } else {
            chapter.textKind in setOf("complete", "translated", "partial")
        }
    }

    private fun buildChapter(
        book: BookEntity,
        chapter: ChapterEntity,
        displayMode: String,
    ): ReaderChapter {
        val zh = contentStore.readZh(book.storageDir, chapter.idx)
        val raw = contentStore.readRaw(book.storageDir, chapter.idx)
        val sidecar = runCatching {
            contentStore.readSidecar(book.storageDir, chapter.idx)
        }.getOrNull()
        val textKind = when {
            zh != null && sidecar?.status == "partial" -> "partial"
            zh != null && sidecar?.status == "complete" -> "complete"
            zh != null -> "translated"
            raw != null -> "raw"
            else -> "missing"
        }
        val text = when (displayMode) {
            "raw" -> raw ?: zh
            "bilingual" -> bilingualText(
                raw,
                zh,
                sidecar?.incompleteParagraphs.orEmpty().toSet(),
            )
            else -> zh ?: raw
        } ?: "（本章暂无正文）"
        val normalized = text.replace("\r\n", "\n")
        return ReaderChapter(
            bookId = book.id,
            idx = chapter.idx,
            title = chapter.titleZh ?: chapter.title ?: "第 ${chapter.idx} 章",
            blocks = Paragraphs.split(normalized).mapIndexed { index, value ->
                ReaderBlock(index, value)
            },
            text = normalized,
            textKind = textKind,
        )
    }

    private fun staleReasons(
        raw: String?,
        sidecar: com.kacyraho.lightnovel.core.storage.ChapterSidecar?,
        displayMode: String,
    ): Set<StaleReason> {
        if (sidecar == null) return emptySet()
        return buildSet {
            if (raw != null && sidecar.sourceSha256 != Hashes.sha256(raw)) {
                add(StaleReason.SOURCE)
                if (displayMode == "raw") add(StaleReason.ORIGINAL_REFRESH)
            }
            val sidecarRevision = sidecar.storyRevision ?: sidecar.glossaryRevision
            val glossaryChanged = glossaryOutdated(
                sidecarGlossaryHash = sidecar.glossaryHash,
                sidecarRevision = sidecarRevision,
                currentGlossaryHash = currentGlossaryHash,
                currentCombinedRevision = currentGlossaryRevision,
            )
            if (glossaryChanged) {
                add(StaleReason.GLOSSARY)
            } else {
                val configHash = currentConfigHash
                val legacyConfigHash = currentLegacyConfigHash
                val legacyPrompt = sidecar.promptVersion == "android-a2-v2" &&
                    sidecar.modelId == currentTranslationConfig?.model
                if (configHash != null &&
                    sidecar.translationConfigHash != configHash &&
                    sidecar.translationConfigHash != legacyConfigHash &&
                    !legacyPrompt
                ) {
                    add(StaleReason.MODEL_PROMPT)
                }
            }
        }
    }

    private fun statusFor(
        zh: String?,
        sidecar: com.kacyraho.lightnovel.core.storage.ChapterSidecar?,
        stale: Set<StaleReason>,
        chapterStatus: String?,
        externalRunning: Boolean,
    ): TranslationStatus {
        if (zh == null) {
            return when {
                externalRunning -> TranslationStatus.TRANSLATING
                sidecar?.status == "partial" -> TranslationStatus.FAILED
                chapterStatus == "failed" -> TranslationStatus.FAILED
                else -> TranslationStatus.UNTRANSLATED
            }
        }
        if (stale.isNotEmpty()) return TranslationStatus.STALE
        return when (sidecar?.status) {
            "partial" -> TranslationStatus.FAILED
            else -> TranslationStatus.TRANSLATED
        }
    }

    private fun buildParagraphs(
        raw: String?,
        zh: String?,
        incomplete: Set<Int> = emptySet(),
    ): List<ReaderParagraph> {
        val sources = raw?.let(Paragraphs::split).orEmpty()
        val translated = zh?.let(Paragraphs::split).orEmpty()
        val size = maxOf(sources.size, translated.size)
        return (0 until size).map { index ->
            ReaderParagraph(
                id = index,
                source = sources.getOrNull(index).orEmpty(),
                translated = if (index in incomplete) {
                    null
                } else {
                    translated.getOrNull(index)?.takeIf { it.isNotBlank() }
                },
            )
        }
    }

    private fun bilingualText(
        raw: String?,
        zh: String?,
        incomplete: Set<Int> = emptySet(),
    ): String? {
        if (raw == null) return zh
        if (zh == null) return raw
        val rawParagraphs = Paragraphs.split(raw)
        val zhParagraphs = Paragraphs.split(zh)
        val size = maxOf(rawParagraphs.size, zhParagraphs.size)
        return (0 until size).joinToString("\n\n") { index ->
            listOfNotNull(
                rawParagraphs.getOrNull(index)?.takeIf { it.isNotBlank() },
                zhParagraphs.getOrNull(index)
                    ?.takeIf { it.isNotBlank() && index !in incomplete },
            ).joinToString("\n")
        }
    }

    private fun maybeStartTranslationWindow(
        book: BookEntity,
        chapters: List<ChapterEntity>,
        zh: String?,
    ) {
        val settings = currentSettings ?: return
        if (!settings.autoTranslateWhileReading) return
        if (_state.value.displayMode == "raw") return
        if (zh == null) {
            if (_translationState.value.running) return
            if (taskRegistry?.isRunning(bookId, chapterIndex) == true) return
            if (autoTranslationAttemptKey == taskKey) return
            autoTranslationAttemptKey = taskKey
            translateChapter()
        } else {
            readingTranslationCoordinator?.request(
                book = book,
                currentIndex = chapterIndex,
                chapters = chapters,
                ahead = settings.translateAheadChapters,
                backfill = settings.translateBackfillChapters,
            )
        }
    }

    private fun prefetchAdjacent(
        book: BookEntity,
        chapters: List<ChapterEntity>,
        displayMode: String,
    ) {
        if (!book.local) return
        for (idx in listOf(chapterIndex - 1, chapterIndex + 1)) {
            val chapter = chapters.firstOrNull { it.idx == idx } ?: continue
            if (chapterCache.get(bookId, idx, displayMode) != null) continue
            viewModelScope.launch(Dispatchers.IO) {
                runCatching {
                    chapterCache.put(
                        bookId,
                        idx,
                        displayMode,
                        buildChapter(book, chapter, displayMode),
                    )
                }
            }
        }
    }

    fun onScrollParagraphChanged(paragraphId: Int) {
        val safe = paragraphId.coerceAtLeast(0)
        if (safe == _state.value.scrollParagraph) return
        scrollStateJob?.cancel()
        scrollStateJob = viewModelScope.launch {
            delay(120)
            if (safe == _state.value.scrollParagraph) return@launch
            _state.value = _state.value.copy(scrollParagraph = safe, pageIndex = 0)
            scheduleKnowledgeStatusRefresh()
            val state = _state.value
            saveJob?.cancel()
            saveJob = viewModelScope.launch(start = CoroutineStart.UNDISPATCHED) {
                withContext(NonCancellable) {
                    repository.updateProgress(
                        bookId,
                        ReaderAnchor(
                            chapterIndex = chapterIndex,
                            paragraphId = paragraphIndexForLine(
                                state.paragraphs,
                                state.displayMode,
                                safe,
                            ),
                            charOffset = 0,
                        ),
                    )
                }
            }
        }
    }

    private fun currentAnchor(): ReaderAnchor? {
        val state = _state.value
        if (state.readerMode == "scroll") {
            return ReaderAnchor(chapterIndex, currentParagraphIndex(), 0)
        }
        return state.layout?.pages?.getOrNull(state.pageIndex)?.startAnchor
    }

    private fun persistSettings() {
        settingsJob?.cancel()
        settingsJob = (translationScope ?: viewModelScope).launch {
            delay(300)
            val current = _state.value
            settingsStore.update {
                it.copy(
                    readerFontSizeSp = current.fontSizeSp,
                    readerLineHeight = current.lineHeight,
                    readerMarginDp = current.marginDp,
                    readerParagraphSpacing = current.paragraphSpacing,
                    readerFontFamily = current.fontFamily,
                    readerKeepScreenOn = current.keepScreenOn,
                    readerTheme = current.theme,
                    readerDisplayMode = current.displayMode,
                    readerMode = current.readerMode,
                )
            }
        }
    }

    private fun summary(prefix: String, sidecar: com.kacyraho.lightnovel.core.storage.ChapterSidecar): String {
        val cost = String.format(java.util.Locale.US, "%.4f", sidecar.cost.amount)
        return "$prefix · ${sidecar.tokens.input}/${sidecar.tokens.output} tok · ¥$cost"
    }

    private fun pageForAnchor(layout: ReaderLayout, anchor: ReaderAnchor): Int {
        val index = layout.pages.indexOfFirst { page ->
            compare(page.startAnchor, anchor) <= 0 && compare(anchor, page.endAnchor) < 0
        }
        return if (index >= 0) index else 0
    }

    private fun compare(a: ReaderAnchor, b: ReaderAnchor): Int {
        val chapter = a.chapterIndex.compareTo(b.chapterIndex)
        if (chapter != 0) return chapter
        val paragraph = a.paragraphId.compareTo(b.paragraphId)
        if (paragraph != 0) return paragraph
        return a.charOffset.compareTo(b.charOffset)
    }
}

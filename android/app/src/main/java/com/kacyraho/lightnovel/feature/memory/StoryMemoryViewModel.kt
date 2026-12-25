package com.kacyraho.lightnovel.feature.memory

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kacyraho.lightnovel.core.util.runCatchingCancellable
import com.kacyraho.lightnovel.data.glossary.GlossaryEntry
import com.kacyraho.lightnovel.data.glossary.GlossaryStore
import com.kacyraho.lightnovel.data.local.BookEntity
import com.kacyraho.lightnovel.data.local.ChapterEntity
import com.kacyraho.lightnovel.data.knowledge.KnowledgeExtractionService
import com.kacyraho.lightnovel.data.repository.LibraryRepository
import com.kacyraho.lightnovel.data.story.CharacterCard
import com.kacyraho.lightnovel.data.story.NameSuggestion
import com.kacyraho.lightnovel.data.story.StoryMemory
import com.kacyraho.lightnovel.data.story.StoryMemoryService
import com.kacyraho.lightnovel.data.story.StoryMemoryStore
import com.kacyraho.lightnovel.data.story.StoryStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

data class StoryMemoryUiState(
    val loading: Boolean = true,
    val book: BookEntity? = null,
    val memory: StoryMemory = StoryMemory(),
    val chapters: List<ChapterEntity> = emptyList(),
    val legacyGlossaryCount: Int = 0,
    val busy: Boolean = false,
    val message: String? = null,
    val error: String? = null,
    val suggestions: List<NameSuggestion> = emptyList(),
)

class StoryMemoryViewModel(
    private val repository: LibraryRepository,
    private val storyStore: StoryMemoryStore,
    private val storyService: StoryMemoryService,
    private val knowledgeExtractionService: KnowledgeExtractionService? = null,
    private val legacyGlossaryStore: GlossaryStore? = null,
    private val bookId: String,
) : ViewModel() {
    private val _state = MutableStateFlow(StoryMemoryUiState())
    val state: StateFlow<StoryMemoryUiState> = _state.asStateFlow()
    private val saveMutex = Mutex()

    init {
        viewModelScope.launch(Dispatchers.IO) { load() }
    }

    fun refresh() {
        viewModelScope.launch(Dispatchers.IO) { load() }
    }

    private suspend fun load() {
        saveMutex.withLock {
            val book = repository.book(bookId)
            if (book == null) {
                _state.value = _state.value.copy(loading = false, error = "书不存在")
                return
            }
            knowledgeExtractionService?.pruneGenericGlossary(book)
            val chapters = repository.observeChapters(bookId).first()
            val memory = storyStore.load(book.storageDir, book.id, book.title)
            val legacy = legacyGlossaryStore?.load()?.entries.orEmpty()
            _state.value = _state.value.copy(
                loading = false,
                book = book,
                chapters = chapters,
                memory = memory,
                legacyGlossaryCount = legacy.size,
                error = null,
            )
        }
    }

    fun saveGlossary(source: String, target: String, aliases: List<String>) {
        if (source.isBlank() || target.isBlank()) return
        val entry = GlossaryEntry(
            id = source.trim(),
            source = source.trim(),
            target = target.trim(),
            aliases = aliases.map(String::trim).filter(String::isNotBlank),
        )
        persist { memory ->
            memory.copy(
                glossary = memory.glossary
                    .filterNot { it.id == entry.id || it.source == entry.source } + entry,
            )
        }
    }

    fun deleteGlossary(id: String) {
        persist { memory ->
            memory.copy(glossary = memory.glossary.filterNot { it.id == id })
        }
    }

    fun saveCharacter(card: CharacterCard) {
        if (card.source.isBlank() || card.target.isBlank()) return
        val clean = card.copy(
            id = card.id.ifBlank { card.source.trim() },
            source = card.source.trim(),
            target = card.target.trim(),
        )
        persist { memory ->
            val updated = memory.characters.filterNot {
                it.id == clean.id || it.source == clean.source
            } + clean
            memory.copy(characters = updated)
        }
    }

    fun deleteCharacter(id: String) {
        persist { memory ->
            memory.copy(characters = memory.characters.filterNot { it.id == id })
        }
    }

    fun saveStyle(style: StoryStyle) {
        persist { memory -> memory.copy(style = style) }
    }

    fun addLesson(text: String) {
        if (text.isBlank()) return
        persist { memory ->
            memory.copy(lessons = (memory.lessons + text.trim()).distinct())
        }
    }

    fun deleteLesson(text: String) {
        persist { memory ->
            memory.copy(lessons = memory.lessons.filterNot { it == text })
        }
    }

    fun importLegacyGlossary() {
        val book = _state.value.book ?: return
        val legacy = legacyGlossaryStore?.load() ?: return
        if (legacy.entries.isEmpty()) {
            _state.value = _state.value.copy(error = "旧全局术语表是空的")
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            saveMutex.withLock {
                val saved = storyStore.importLegacy(book.storageDir, book.id, book.title, legacy)
                _state.value = _state.value.copy(
                    memory = saved,
                    message = "已导入 ${legacy.entries.size} 条旧术语（仅本书）",
                    error = null,
                )
            }
        }
    }

    fun rebuildKnowledge() {
        val book = _state.value.book ?: return
        val service = knowledgeExtractionService ?: return
        if (_state.value.busy) return
        viewModelScope.launch(Dispatchers.IO) {
            _state.value = _state.value.copy(
                busy = true,
                message = "正在重建已译章节资料…",
                error = null,
            )
            service.extractAll(book, _state.value.chapters) { done, total ->
                _state.value = _state.value.copy(
                    message = "资料重建 $done/$total",
                )
            }.onSuccess { count ->
                _state.value = _state.value.copy(
                    busy = false,
                    message = "资料重建完成：$count 章",
                )
            }.onFailure {
                _state.value = _state.value.copy(
                    busy = false,
                    error = it.message ?: "资料重建失败",
                )
            }
        }
    }

    fun scanCharacters() {
        val book = _state.value.book ?: return
        if (_state.value.busy) return
        viewModelScope.launch(Dispatchers.IO) {
            _state.value = _state.value.copy(
                busy = true,
                message = "正在扫描人物…",
                error = null,
            )
            val found = runCatchingCancellable {
                storyService.extractCharacters(book, _state.value.chapters)
            }.getOrElse {
                _state.value = _state.value.copy(
                    busy = false,
                    error = it.message ?: "扫描人物失败",
                )
                return@launch
            }
            val memory = storyStore.load(book.storageDir, book.id, book.title)
            _state.value = _state.value.copy(
                busy = false,
                memory = memory,
                message = if (found.isEmpty()) "没有发现新人物" else "已更新 ${found.size} 个人物",
            )
        }
    }

    fun scanNames() {
        val book = _state.value.book ?: return
        if (_state.value.busy) return
        viewModelScope.launch(Dispatchers.IO) {
            _state.value = _state.value.copy(
                busy = true,
                message = "正在检查译名…",
                error = null,
                suggestions = emptyList(),
            )
            val found = runCatchingCancellable {
                storyService.scanNames(book, _state.value.chapters)
            }.getOrElse {
                _state.value = _state.value.copy(
                    busy = false,
                    error = it.message ?: "检查译名失败",
                )
                return@launch
            }
            _state.value = _state.value.copy(
                busy = false,
                suggestions = found,
                message = if (found.isEmpty()) "没有发现明显不一致" else "发现 ${found.size} 组候选",
            )
        }
    }

    fun applySuggestions() {
        val book = _state.value.book ?: return
        val suggestions = _state.value.suggestions
        if (suggestions.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            saveMutex.withLock {
                val memory = storyService.applySuggestions(book, suggestions)
                _state.value = _state.value.copy(
                    memory = memory,
                    suggestions = emptyList(),
                    message = "已写入术语表/人物卡；相关译文会标记为过期",
                )
            }
        }
    }

    fun regenerateSummary(index: Int) {
        val book = _state.value.book ?: return
        if (_state.value.busy) return
        viewModelScope.launch(Dispatchers.IO) {
            _state.value = _state.value.copy(busy = true, message = "正在生成第 $index 话梗概…")
            val summary = runCatchingCancellable {
                storyService.generateSummary(book, index, force = true)
            }.getOrNull()
            val memory = storyStore.load(book.storageDir, book.id, book.title)
            _state.value = _state.value.copy(
                busy = false,
                memory = memory,
                message = if (summary == null) "梗概生成失败" else "第 $index 话梗概已更新",
                error = if (summary == null) "模型没有返回可用梗概" else null,
            )
        }
    }

    fun consumeMessage() {
        _state.value = _state.value.copy(message = null, error = null)
    }

    private fun persist(transform: (StoryMemory) -> StoryMemory) {
        val book = _state.value.book ?: return
        viewModelScope.launch(Dispatchers.IO) {
            saveMutex.withLock {
                val current = storyStore.load(book.storageDir, book.id, book.title)
                val saved = storyStore.save(book.storageDir, transform(current))
                _state.value = _state.value.copy(
                    memory = saved,
                    message = "已保存",
                    error = null,
                )
            }
        }
    }
}

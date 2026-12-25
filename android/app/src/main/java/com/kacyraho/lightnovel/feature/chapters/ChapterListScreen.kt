package com.kacyraho.lightnovel.feature.chapters

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Tab
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kacyraho.lightnovel.AppContainer
import com.kacyraho.lightnovel.data.local.BookEntity
import com.kacyraho.lightnovel.data.local.BookTags
import com.kacyraho.lightnovel.data.local.ChapterEntity
import com.kacyraho.lightnovel.data.source.SourceDetail
import com.kacyraho.lightnovel.data.translation.DEFAULT_PRICE_IN_CNY_PER_MILLION
import com.kacyraho.lightnovel.data.translation.DEFAULT_PRICE_OUT_CNY_PER_MILLION
import com.kacyraho.lightnovel.data.translation.ReadingTranslationQueueState
import com.kacyraho.lightnovel.feature.reader.estimateTranslationCost
import com.kacyraho.lightnovel.feature.reader.formatCostRange
import com.kacyraho.lightnovel.ui.components.BookCover
import com.kacyraho.lightnovel.ui.components.BookCoverSize
import com.kacyraho.lightnovel.ui.components.BrandFilterChip
import com.kacyraho.lightnovel.ui.components.LnTag
import com.kacyraho.lightnovel.ui.components.LnTagKind
import com.kacyraho.lightnovel.ui.components.SourceBadge
import com.kacyraho.lightnovel.ui.components.StatusBadge
import com.kacyraho.lightnovel.ui.components.StatusTone

private const val TAB_INTRO = "intro"
private const val TAB_CATALOG = "catalog"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChapterListRoute(
    container: AppContainer,
    bookId: String,
    onBack: () -> Unit,
    onOpenChapter: (Int) -> Unit,
    onSearchAuthor: (String) -> Unit,
    onSearchTag: (String) -> Unit,
    onOpenMemory: (() -> Unit)? = null,
    onOpenWorldlines: (() -> Unit)? = null,
) {
    val viewModel: ChapterListViewModel = viewModel(key = "chapters-$bookId") {
        ChapterListViewModel(
            repository = container.libraryRepository,
            epubExporter = container.epubExporter,
            onlineBookService = container.directLibraryService,
            metadataService = container.metadataTranslationService,
            downloadScheduler = container.bookDownloadScheduler,
            translationService = container.translationService,
            taskRegistry = container.translationTaskRegistry,
            readingTranslationCoordinator = container.readingTranslationCoordinator,
            bookId = bookId,
        )
    }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/epub+zip"),
    ) { uri ->
        uri?.let { viewModel.exportEpub(it, context.contentResolver) }
    }

    LaunchedEffect(state.message, state.error) {
        val text = state.error ?: state.message ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(text)
        viewModel.consumeMessage()
    }

    ChapterListScreen(
        state = state,
        snackbarHostState = snackbarHostState,
        onBack = onBack,
        onOpenChapter = onOpenChapter,
        onToggleFavorite = viewModel::toggleFavorite,
        onDownloadAll = viewModel::downloadAll,
        onTranslateBatch = viewModel::translateChapters,
        onStopTranslation = viewModel::stopTranslationQueue,
        onExport = {
            val title = state.book?.titleZh ?: state.book?.title ?: "lightnovel"
            launcher.launch("$title.epub")
        },
        onSearchAuthor = onSearchAuthor,
        onSearchTag = onSearchTag,
        onOpenMemory = onOpenMemory,
        onOpenWorldlines = onOpenWorldlines,
        onCatalogQueryChange = viewModel::setCatalogQuery,
        onToggleCatalogSort = viewModel::toggleCatalogSort,
        onCatalogStatusChange = viewModel::setCatalogStatus,
        onOpenSource = {
            val book = state.book
            val url = book?.let(::sourceUrl)
            if (url == null) {
                Toast.makeText(context, "没有可用的源站链接", Toast.LENGTH_SHORT).show()
            } else {
                try {
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                } catch (_: ActivityNotFoundException) {
                    Toast.makeText(context, "没有可用浏览器", Toast.LENGTH_SHORT).show()
                }
            }
        },
        onRefresh = viewModel::refresh,
        onSyncCatalog = viewModel::syncCatalog,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChapterListScreen(
    state: ChapterListUiState,
    snackbarHostState: SnackbarHostState,
    onBack: () -> Unit,
    onOpenChapter: (Int) -> Unit,
    onToggleFavorite: () -> Unit,
    onDownloadAll: () -> Unit,
    onTranslateBatch: (TranslationBatchScope, Int) -> Unit,
    onStopTranslation: () -> Unit,
    onExport: () -> Unit,
    onSearchAuthor: (String) -> Unit,
    onSearchTag: (String) -> Unit,
    onCatalogQueryChange: (String) -> Unit,
    onToggleCatalogSort: () -> Unit,
    onCatalogStatusChange: (String) -> Unit,
    onOpenSource: () -> Unit,
    onOpenMemory: (() -> Unit)?,
    onOpenWorldlines: (() -> Unit)?,
    onRefresh: () -> Unit,
    onSyncCatalog: () -> Unit,
) {
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { onRefresh() }
    var menuOpen by remember { mutableStateOf(false) }
    var showTranslateDialog by rememberSaveable(state.book?.id) { mutableStateOf(false) }
    var selectedTab by rememberSaveable(state.book?.id) { mutableStateOf(TAB_INTRO) }
    var tabTouched by rememberSaveable(state.book?.id) { mutableStateOf(false) }
    var introExpanded by rememberSaveable(state.book?.id) { mutableStateOf(false) }
    val detailListState = rememberLazyListState()

    LaunchedEffect(state.readState?.progressIdx) {
        if (!tabTouched && (state.readState?.progressIdx ?: 0) > 0) {
            selectedTab = TAB_CATALOG
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = state.book?.titleZh ?: state.book?.title ?: "书籍详情",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (state.book != null) {
                            Text(
                                text = "${state.chapters.size} 话",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                },
                navigationIcon = {
                    TextButton(onClick = onBack) { Text("返回") }
                },
                actions = {
                    TextButton(onClick = onToggleFavorite) {
                        Text(if (state.favorite) "★" else "☆")
                    }
                    Box {
                        TextButton(onClick = { menuOpen = true }) { Text("更多") }
                        DropdownMenu(
                            expanded = menuOpen,
                            onDismissRequest = { menuOpen = false },
                        ) {
                            if (state.book?.local == false) {
                                DropdownMenuItem(
                                    text = { Text(if (state.syncing) "同步中…" else "同步目录") },
                                    enabled = !state.syncing,
                                    onClick = {
                                        menuOpen = false
                                        onSyncCatalog()
                                    },
                                )
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            if (state.downloading) {
                                                "下载中 ${state.downloadProgress.orEmpty()}"
                                            } else {
                                                "下载全部"
                                            },
                                        )
                                    },
                                    enabled = !state.downloading,
                                    onClick = {
                                        menuOpen = false
                                        onDownloadAll()
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text("打开源站") },
                                    onClick = {
                                        menuOpen = false
                                        onOpenSource()
                                    },
                                )
                            }
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        if (state.translating ||
                                            state.translationQueue?.active == true
                                        ) {
                                            "翻译队列…"
                                        } else {
                                            "翻译章节…"
                                        },
                                    )
                                },
                                enabled = !state.translating && state.chapters.isNotEmpty(),
                                onClick = {
                                    menuOpen = false
                                    showTranslateDialog = true
                                },
                            )
                            DropdownMenuItem(
                                text = { Text(if (state.exporting) "导出中…" else "导出 EPUB") },
                                enabled = !state.exporting,
                                onClick = {
                                    menuOpen = false
                                    onExport()
                                },
                            )
                            if (onOpenMemory != null) {
                                DropdownMenuItem(
                                    text = { Text("本书设定 / 故事记忆") },
                                    onClick = {
                                        menuOpen = false
                                        onOpenMemory()
                                    },
                                )
                            }
                            if (onOpenWorldlines != null) {
                                DropdownMenuItem(
                                    text = { Text("世界线管理") },
                                    onClick = {
                                        menuOpen = false
                                        onOpenWorldlines()
                                    },
                                )
                            }
                        }
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        modifier = Modifier.testTag("chapter-list-screen"),
    ) { padding ->
        when {
            state.loading -> Box(
                Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator()
            }

            state.error != null && state.book == null -> Box(
                Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text("加载失败：${state.error}")
            }

            state.book == null -> Box(
                Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text("找不到这本书")
            }

            else -> Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
            ) {
                state.translationQueue
                    ?.takeIf { it.active || it.paused || it.lastError != null }
                    ?.let { queue ->
                        TranslationQueueCard(queue = queue, onStop = onStopTranslation)
                    }
                if (state.downloading) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }
                val filteredChapters = remember(
                    state.chapters,
                    state.catalogQuery,
                    state.catalogSortDesc,
                    state.catalogStatus,
                ) {
                    filterChapters(state)
                }
                LazyColumn(
                    state = detailListState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 20.dp),
                ) {
                    item {
                        Hero(
                            book = state.book,
                            detail = state.detail,
                            favorite = state.favorite,
                            progressIdx = state.readState?.progressIdx ?: 0,
                            onToggleFavorite = onToggleFavorite,
                            onContinue = {
                                onOpenChapter(
                                    continueChapterIndex(
                                        state.chapters,
                                        state.readState?.progressIdx ?: 0,
                                    ),
                                )
                            },
                            onSearchAuthor = onSearchAuthor,
                            onSearchTag = onSearchTag,
                        )
                    }
                    item {
                        PrimaryTabRow(selectedTabIndex = if (selectedTab == TAB_INTRO) 0 else 1) {
                            Tab(
                                selected = selectedTab == TAB_INTRO,
                                onClick = {
                                    selectedTab = TAB_INTRO
                                    tabTouched = true
                                },
                                text = { Text("简介") },
                            )
                            Tab(
                                selected = selectedTab == TAB_CATALOG,
                                onClick = {
                                    selectedTab = TAB_CATALOG
                                    tabTouched = true
                                },
                                text = { Text("目录 · ${state.chapters.size}") },
                            )
                        }
                    }
                    if (selectedTab == TAB_INTRO) {
                        item {
                            IntroContent(
                                state = state,
                                expanded = introExpanded,
                                onExpand = { introExpanded = true },
                                onSearchAuthor = onSearchAuthor,
                                onSearchTag = onSearchTag,
                            )
                        }
                    } else {
                        item {
                            CatalogHeader(
                                state = state,
                                filteredEmpty = filteredChapters.isEmpty(),
                                onQueryChange = onCatalogQueryChange,
                                onToggleSort = onToggleCatalogSort,
                                onStatusChange = onCatalogStatusChange,
                            )
                        }
                        items(filteredChapters, key = { it.idx }) { chapter ->
                            ChapterRow(
                                chapter = chapter,
                                current = state.readState?.progressIdx == chapter.idx,
                                onClick = { onOpenChapter(chapter.idx) },
                            )
                        }
                    }
                }
            }
        }
    }

    if (showTranslateDialog) {
        TranslationBatchDialog(
            state = state,
            onDismiss = { showTranslateDialog = false },
            onStart = { scope, ahead ->
                showTranslateDialog = false
                onTranslateBatch(scope, ahead)
            },
        )
    }
}

@Composable
private fun TranslationBatchDialog(
    state: ChapterListUiState,
    onDismiss: () -> Unit,
    onStart: (TranslationBatchScope, Int) -> Unit,
) {
    var scope by rememberSaveable { mutableStateOf(TranslationBatchScope.CURRENT) }
    var ahead by rememberSaveable { mutableIntStateOf(3) }
    val current = continueChapterIndex(
        state.chapters,
        state.readState?.progressIdx ?: 0,
    )
    val allUntranslated = state.chapters.count {
        it.status != "translating" &&
            it.status != "complete" &&
            it.status != "translated"
    }
    val aheadCount = state.chapters.count {
        it.idx >= current && it.idx <= current + ahead &&
            it.status != "translating" &&
            it.status != "complete" &&
            it.status != "translated"
    }
    val count = when (scope) {
        TranslationBatchScope.CURRENT -> if (
            state.chapters.firstOrNull { it.idx == current }?.status in
            setOf("complete", "translated", "translating")
        ) {
            0
        } else {
            1
        }
        TranslationBatchScope.AHEAD -> aheadCount
        TranslationBatchScope.ALL -> allUntranslated
    }
    val perThousandCny = formatCostRange(
        estimateTranslationCost(
            charCount = 1_000,
            priceInCnyPerMillion = DEFAULT_PRICE_IN_CNY_PER_MILLION,
            priceOutCnyPerMillion = DEFAULT_PRICE_OUT_CNY_PER_MILLION,
        ),
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("翻译章节") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "当前阅读：第 $current 话",
                    style = MaterialTheme.typography.bodyMedium,
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(
                        TranslationBatchScope.CURRENT to "当前章",
                        TranslationBatchScope.AHEAD to "后续章节",
                        TranslationBatchScope.ALL to "全书未译",
                    ).forEach { (id, label) ->
                        BrandFilterChip(
                            selected = scope == id,
                            onClick = { scope = id },
                            label = { Text(label) },
                        )
                    }
                }
                if (scope == TranslationBatchScope.AHEAD) {
                    Text("当前章后续预译", style = MaterialTheme.typography.titleSmall)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        listOf(1, 3, 5, 10).forEach { count ->
                            BrandFilterChip(
                                selected = ahead == count,
                                onClick = { ahead = count },
                                label = { Text("$count 章") },
                            )
                        }
                    }
                }
                Text(
                    when {
                        count == 0 -> "没有待翻译的章节。"
                        scope == TranslationBatchScope.ALL ->
                            "将翻译全书 $count 章未译章节，可能产生 API 费用。"
                        scope == TranslationBatchScope.AHEAD ->
                            "将翻译当前章及后续 $ahead 章，共 $count 章，可能产生 API 费用。"
                        else -> "将翻译 $count 章，可能产生 API 费用。"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    "按每千字约 $perThousandCny 估算，实际以 token 计费。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onStart(scope, ahead) },
                enabled = count > 0,
            ) {
                Text(if (scope == TranslationBatchScope.ALL) "开始翻译" else "开始")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        },
    )
}

@Composable
private fun TranslationQueueCard(
    queue: ReadingTranslationQueueState,
    onStop: () -> Unit,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp),
    ) {
        Row(
            modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    when {
                        queue.paused -> "翻译队列已暂停"
                        queue.active -> "正在翻译"
                        else -> "翻译没有全部完成"
                    },
                    style = MaterialTheme.typography.titleSmall,
                )
                val index = queue.runningIndex ?: queue.nextIndex
                Text(
                    buildString {
                        if (index != null) append("第 $index 话")
                        append(" · 已完成 ${queue.completed} 章")
                        if (queue.failed > 0) append(" · 失败 ${queue.failed} 章")
                        if (queue.remaining > 0) append(" · 剩余 ${queue.remaining} 章")
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                queue.lastError?.let { error ->
                    Text(
                        error,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
            TextButton(onClick = onStop) {
                Text(if (queue.active || queue.paused) "停止" else "关闭")
            }
        }
    }
}

@Composable
private fun Hero(
    book: BookEntity,
    detail: SourceDetail?,
    favorite: Boolean,
    progressIdx: Int,
    onToggleFavorite: () -> Unit,
    onContinue: () -> Unit,
    onSearchAuthor: (String) -> Unit,
    onSearchTag: (String) -> Unit,
) {
    val title = detail?.book?.titleZh ?: book.titleZh
        ?: detail?.book?.title?.ifBlank { book.title } ?: book.title
    val original = detail?.book?.title?.ifBlank { book.title } ?: book.title
    val author = detail?.book?.author?.takeIf { it.isNotBlank() } ?: book.author
    val tags = tagsOf(book, detail)
    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            BookCover(
                title = title,
                modifier = Modifier.size(width = 82.dp, height = 112.dp),
                size = BookCoverSize.MEDIUM,
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (title != original) {
                    Text(
                        text = original,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (!author.isNullOrBlank()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "作者：",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = author,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .weight(1f, fill = false)
                                .defaultMinSize(minHeight = 44.dp)
                                .clickable(role = androidx.compose.ui.semantics.Role.Button) {
                                    onSearchAuthor(author)
                                },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SourceBadge(sourceLabel(book.source))
                    Text(
                        text = if (book.local) "本地导入" else "${book.episodes} 话",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        if (tags.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            TagFlow(tags = tags.take(6), onSearchTag = onSearchTag)
        }
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Button(
                onClick = onContinue,
                modifier = Modifier.weight(1f),
                enabled = progressIdx > 0 || book.episodes > 0,
            ) {
                Text(if (progressIdx > 0) "继续阅读 · 第 $progressIdx 话" else "开始阅读")
            }
            TextButton(onClick = onToggleFavorite) {
                Text(if (favorite) "已收藏" else "收藏")
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TagFlow(
    tags: List<Pair<String, String>>,
    onSearchTag: (String) -> Unit,
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        tags.forEach { (original, localized) ->
            LnTag(
                text = localized,
                kind = LnTagKind.TYPE,
                onClick = { onSearchTag(original) },
            )
        }
    }
}

@Composable
private fun IntroContent(
    state: ChapterListUiState,
    expanded: Boolean,
    onExpand: () -> Unit,
    onSearchAuthor: (String) -> Unit,
    onSearchTag: (String) -> Unit,
) {
    val book = state.book ?: return
    val detail = state.detail
    val tags = tagsOf(book, detail)
    val synopsis = detail?.book?.synopsisZh
        ?: detail?.synopsis?.takeIf { it.isNotBlank() }
        ?: detail?.book?.synopsis
        ?: "暂无简介"
    val author = detail?.book?.author?.takeIf { it.isNotBlank() } ?: book.author
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        SectionCard(title = "简介") {
            Text(
                text = synopsis,
                style = MaterialTheme.typography.bodyLarge,
                maxLines = if (expanded) Int.MAX_VALUE else 6,
                overflow = TextOverflow.Ellipsis,
            )
            if (!expanded && synopsis.length > 120) {
                TextButton(onClick = onExpand) { Text("展开全部简介") }
            }
        }
        if (tags.isNotEmpty()) {
            SectionCard(title = "标签") {
                TagFlow(tags = tags, onSearchTag = onSearchTag)
            }
        }
        SectionCard(title = "信息") {
            InfoRow("作者", author.orEmpty(), onClick = author?.let {
                { onSearchAuthor(it) }
            })
            InfoRow("来源", sourceLabel(book.source))
            InfoRow("章节", "${state.chapters.size}")
            InfoRow("类型", if (book.local) "本地导入" else "在线来源")
        }
    }
}

private fun filterChapters(state: ChapterListUiState): List<ChapterEntity> {
    val query = state.catalogQuery.trim()
    return state.chapters
        .filter { chapter ->
            (query.isEmpty() ||
                chapter.title.orEmpty().contains(query, ignoreCase = true) ||
                chapter.titleZh.orEmpty().contains(query, ignoreCase = true)) &&
                when (state.catalogStatus) {
                    "translated" -> chapter.status in setOf("complete", "translated")
                    "untranslated" -> chapter.status in setOf("online", "raw", "translating")
                    "failed" -> chapter.status in setOf("failed", "missing", "partial")
                    else -> true
                }
        }
        .let { if (state.catalogSortDesc) it.reversed() else it }
}

@Composable
private fun CatalogHeader(
    state: ChapterListUiState,
    filteredEmpty: Boolean,
    onQueryChange: (String) -> Unit,
    onToggleSort: () -> Unit,
    onStatusChange: (String) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        OutlinedTextField(
            value = state.catalogQuery,
            onValueChange = onQueryChange,
            modifier = Modifier.fillMaxWidth(),
            label = { Text("搜索章节") },
            singleLine = true,
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(onClick = onToggleSort) {
                Text(if (state.catalogSortDesc) "降序" else "升序")
            }
            BrandFilterChip(
                selected = state.catalogStatus == "all",
                onClick = { onStatusChange("all") },
                label = { Text("全部") },
            )
            BrandFilterChip(
                selected = state.catalogStatus == "translated",
                onClick = { onStatusChange("translated") },
                label = { Text("已译") },
            )
            BrandFilterChip(
                selected = state.catalogStatus == "untranslated",
                onClick = { onStatusChange("untranslated") },
                label = { Text("未译") },
            )
            BrandFilterChip(
                selected = state.catalogStatus == "failed",
                onClick = { onStatusChange("failed") },
                label = { Text("失败/未译全") },
            )
        }
        if (filteredEmpty) {
            Text(
                "没有匹配的章节",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 24.dp),
            )
        }
    }
}

@Composable
private fun SectionCard(
    title: String,
    content: @Composable () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.medium) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            content()
        }
    }
}

@Composable
private fun InfoRow(
    label: String,
    value: String,
    onClick: (() -> Unit)? = null,
) {
    if (value.isBlank()) return
    Row(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            modifier = Modifier.width(56.dp),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            color = if (onClick != null) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier
                .weight(1f)
                .then(
                    if (onClick != null) {
                        Modifier
                            .defaultMinSize(minHeight = 44.dp)
                            .clickable(
                                role = androidx.compose.ui.semantics.Role.Button,
                                onClick = onClick,
                            )
                    } else {
                        Modifier
                    },
                ),
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun ChapterRow(
    chapter: ChapterEntity,
    current: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = chapter.idx.toString(),
            modifier = Modifier.width(36.dp),
            style = MaterialTheme.typography.labelSmall,
            color = if (current) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = chapter.titleZh ?: chapter.title ?: "第 ${chapter.idx} 话",
                style = MaterialTheme.typography.bodyLarge,
                color = if (current) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (current) {
                Text(
                    "正在读",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
        val label = statusLabel(chapter.status)
        val tone = statusTone(chapter.status)
        if (label.isNotBlank()) {
            if (chapter.status in setOf("complete", "translated", "raw", "online")) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                StatusBadge(text = label, tone = tone)
            }
        }
    }
}

private fun tagsOf(book: BookEntity, detail: SourceDetail?): List<Pair<String, String>> {
    val source = detail?.book
    val original = source?.tags.orEmpty().ifEmpty { BookTags.decode(book.tagsJson) }
    val localized = source?.tagsZh.orEmpty()
    val translated = if (localized.size == original.size) localized else emptyList()
    return original.mapIndexed { index, tag ->
        tag to (translated.getOrNull(index)?.takeIf(String::isNotBlank) ?: tag)
    }
}

private fun sourceLabel(source: String): String = when (source) {
    "kakuyomu" -> "Kakuyomu"
    "syosetu" -> "成为小说家吧"
    "local" -> "本地"
    else -> source
}

private fun sourceUrl(book: BookEntity): String? = when (book.source) {
    "kakuyomu" -> "https://kakuyomu.jp/works/${book.sourceId}"
    "syosetu" -> "https://ncode.syosetu.com/${book.sourceId.lowercase()}/"
    else -> null
}

private fun statusLabel(status: String?): String = when (status) {
    "complete" -> "已译"
    "translated" -> "有译文"
    "partial" -> "未译全"
    "failed" -> "翻译失败"
    "translating" -> "翻译中"
    "raw", "online" -> "生肉"
    "missing" -> "缺文件"
    else -> ""
}

private fun statusTone(status: String?): StatusTone = when (status) {
    "complete", "translated" -> StatusTone.SUCCESS
    "translating" -> StatusTone.INFO
    "partial" -> StatusTone.WARNING
    "failed", "missing" -> StatusTone.ERROR
    else -> StatusTone.NEUTRAL
}

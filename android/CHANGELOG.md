# Changelog

本项目从 `1.0.2` 起使用签名 Release。`main` 只维护 Android App；
旧 Web/Python 实现保存在远端 `archive/web`，不再参与构建与发布。

## 1.10.0 — 2026-12-25

### 修复

- 操作反馈提示不再被 `consume()` 提前取消，章节/设定/世界线/发现页提示可见；
  发现页「已加入书架 · 查看」可以打开新书。
- 翻页模式单击正文可进入/退出沉浸；查询模式实体点击仍优先。
- 章节编号不连续时「上一章/下一章」按真实相邻章节跳转，首尾正确禁用；
  底栏显示「第 x 章 · 共 y 章」。
- 翻译失败保留真实原因（如 HTTP 401、缺少段落）；端点异常、润色/单段重译异常
  不再让阅读器永久停在「正在翻译」。
- 翻译中删除书籍不再写入孤儿原文/译文；重启后中断任务提示「上次翻译被中断，可以重试」。
- 暂停/恢复翻译队列不丢进行中的章节；跳过或重试的目标回到原队列。
- 源站临时少章时重新加入书架不缩短 `episodes`、不删除本地旧章节。
- 设置页修改 Base URL 只在密钥作用域变化时解密 Keystore。
- 术语表估算影响在改词/重开/保存时清空，旧估算不再误导。
- 元数据翻译加载态在最后一个请求结束后复位；旧搜索返回不再悬挂加载态。
- 发现页/目录页元数据并发不重复计费；摘要缓存随源站标题/简介/标签变化刷新。
- 长章节朗读按句/段切成 ≤3000 字符分块；启动失败恢复按钮并给出原因。
- 备份导入为已有章节补全缺失路径并只升级状态，不把完整译文降回原文。

### 优化

- 共享 OkHttpClient 连接池；翻译/元数据/知识/世界线不再每次新建客户端。
- 文件读写、JSON、哈希移出主线程（本书设定、世界线、阅读器术语与资料更新、
  任务取消、目录/发现元数据）；目录标签解析缓存并后台计算。
- 阅读进度条触控高度提升到 44dp；作者名与可点信息行补 44dp 与按钮语义。
- 阅读器底栏改为两行信息层级；原文/译文类型移到顶部副标题；发现页作者名
  改用次要文字色；章节普通状态改用次要文字，只为异常/进行中保留徽章。
- 下载章节锁按书隔离；删除书后网络返回不再写文件；本地导入失败清理新目录；
  SafStager 失败清理半成品。
- 取消语义补齐：翻译校准、发现/目录/设定/目录缓存等挂起调用改用
  `runCatchingCancellable`；书籍搜索可取消。

### 工程

- 新增 `ReaderNavigation.kt`、`speechChunks`、`chapterStatusRank`。
- 新增 `ReaderPageViewTest`、`ReaderNavigationTest`、`ReaderTtsChunkTest` 及相关回归；
  无 DB schema 迁移（保持 DB v6）。
- `versionCode 71` / `versionName 1.10.0`。

## 1.9.6 — 2026-11-22

### 新增

- 打开在线书目录时自动同步源站目录，只追加本地缺失的章节；
  「更多 → 同步目录」可手动重试。
- 新增章节提示「目录已更新：新增 N 话」；无变化时手动同步提示「已是最新」。
- 任务中心显示翻译失败原因与章内段落进度（`已译 12/34 段`）。

### 修复

- 完整译文遇到部分重译保护时，任务卡不再永久停在「正在翻译」，
  会回到「失败」并保留原因。
- 源站减少章节时不再缩短本地书；已下载章节、进度、译文、书签保持原样。
- 同步失败不影响已有目录阅读，只提示原因。
- 人物名点击改为链接语义，读屏可识别；目录/发现弹层顶角统一 20dp。

### 工程

- 新增 `CatalogSync.kt` 纯函数；`DirectLibraryService.detail(force)` 与
  `syncCatalog()`，事务内只补缺失 idx。
- DB v6：`chapters.last_error`；`MIGRATION_5_6` 与 `6.json`。
- `LibraryDao.markChapterFailure`；`updateChapterTranslation` 清空旧原因。
- 任务中心合并 `taskRegistry.active`，进度只在有 total 时显示。
- `versionCode 70` / `versionName 1.9.6`。

## 1.9.5 — 2026-11-22

### 修复

- 章节号不连续时，「继续阅读」按真实 idx 打开，不再回退到第 1 话并覆盖进度。
- 完整译文遇到部分重译失败时保留原完整译文，不再降级为「未译全」。
- 导入按 `import_hash` / `source+sourceId` / `slug` 匹配现有书，
  章节、进度、书签重映射到现有 id，不再产生孤儿数据。
- 旧备份没有章节元数据时，在线书按 `episodes` 合成占位章节，目录可浏览。
- 润色/单段重译成功后清掉该章翻译缓存，下次整章翻译不会拼回旧段落。
- 「已移出」+ 搜索无结果时，清除筛选只清有值的条件，保留「已移出」。
- 打开另一本书的预览时清空上一本的错误；加书取消会向上传播。

### 工程

- 新增 `continueChapterIndex` 纯函数。
- `TranslationService.commit` 保护 complete 旧译文；`TranslationStore.invalidate`。
- `ImportPlan.remapBookIds` 与 `ImportCoordinator` 多键匹配。
- `apply` 对旧备份合成 `online` 占位章节（上限 5000）。
- `versionCode 69` / `versionName 1.9.5`。

## 1.9.4 — 2026-11-22

### 修复

- 备份增加章节元数据：恢复后在线书保留完整目录，本地书保留章节标题。
- 同一本书的备份目录与数据库目录不一致时，文件写入数据库现有目录。
- 润色/单段重译/资料更新失败后，横幅「重试」重试原操作，不再整章翻译。
- 设置页持续跟随设置变化：阅读器改字号/纸色后不再显示旧值。
- 「已移出」+ 搜索无结果显示正确的空态，清除筛选后仍停留在已移出。
- 发现页预览弹层内显示加书失败原因。
- 从目录选章后返回不再经过旧章节阅读器。

### 工程

- 新增 `BackupChapter` 与 `data/chapters.json`，导入按现有优先合并章节。
- `LibraryCommitter.commit` 支持 `storageDirOverrides`；`ImportCoordinator` 查询本机目录。
- `ReaderViewModel` 增加 `retryAction`，`retranslateParagraph` 补取消处理。
- `SettingsViewModel` 改为 collect `settingsStore.settings`。
- `emptyShelfCopy` 先判断 `hasFilter`；预览增加 `previewError`。
- `versionCode 68` / `versionName 1.9.4`。

## 1.9.3 — 2026-11-22

### 修复

- 导入旧备份不再把本机阅读进度重置为第 1 话：备份缺少状态文件时保留现有状态。
- 备份/EPUB 导出失败或取消时删除刚创建的目标文件，不再留下半成品。
- 任务中心取消翻译后，阅读器横幅回到「已取消翻译」，翻译按钮恢复可用。
- `.txt` 的 EPUB 按 ZIP 文件头识别；EPUB spine 同时支持单双引号。
- 停止下载 worker 时取消不再被吞掉。
- 队列不再把其他入口正在翻译的章节计入「已完成」。
- 取消后立即重试不再与旧任务的清理竞争。
- 旧备份里字段不全的 sidecar 不再让「润色本章」崩溃，只提示无法安全写回。
- 书签随备份导出/恢复，按章节与段落去重；旧备份没有书签文件也能正常导入。
- 只加入书架、从未下载的书在恢复后保留书与阅读状态，章节按需下载。
- 「未译全」章节在任务中心/章节页重试时真正重新翻译，不再被已有译文短路。
- 滚动模式下搜索、书签、翻页/滚动切换的位置与段落对齐，不再偏移。
- 备份合并复制改为临时文件 + 原子移动，中断不再留下截断章节。

### 工程

- `BackupImportService` 拆分 `plannedState` / `defaultState`。
- 新增 `core/util/SafDocuments.kt`；两个导出 ViewModel 改用 try/catch。
- `TranslationTaskRegistry` 保留 job 到完成，注册仅接受空槽位。
- 新增 `BackupBookmark` 与 `data/bookmarks.json`；DAO 增加书签批量查询/写入。
- `ImportPlanner` 恢复 `missing_dir` 书；`LibraryCommitter` 跳过缺失目录。
- `readerScrollBlocks` 统一滚动列表与 `Paragraphs.split` 段模型。
- `versionCode 67` / `versionName 1.9.3`。

## 1.9.2 — 2026-11-21

### 视觉

- 夜间纸色改为暖灰黑 `#171614`，正文降到 `#B8B3A8`，长时间阅读更柔和。
- 纸白改暖白 `#F8F5EE`，护眼降低绿色饱和，米黄略加深；正文统一暖黑。
- 阅读器过期警告条从纸色派生，不再是一块硬编码亮橙；圆角 8dp。
- 阅读器内 9 个 BottomSheet 顶角统一 20dp，与全局形状尺度一致。

### 工程

- `ReaderTheme` 四套纸色更新，`AUTO` 占位同步。
- `StaleBanner` 用 `lerp(theme.background, warning, 0.16/0.12)`。
- `ReaderComponents` / `ReaderMenuSheet` / `QuerySheet` / `TypographySheet` /
  `ParagraphSheet` / `BookmarkSheet` / `BookSearchSheet` / `GlossarySheet`
  加 20dp 顶角。
- `versionCode 66` / `versionName 1.9.2`。

## 1.9.1 — 2026-11-21

### 视觉

- 书架改为无卡片书单：行间淡分隔线，封面 48×72，进度改 2dp 细线。
- 推荐卡封面 140×210、搜索结果封面 60×90，统一 2:3 比例。
- 搜索结果标签最多 2 个，其余显示 `+N`，减少横向拥挤。
- 设置分组去掉描边卡片，改为分组标题 + 行内容；备份提醒用浅色底。

### 工程

- `BookRow` 移除 `Card`，使用 `HorizontalDivider` 与自绘进度线。
- `LibraryScreen` 列表改为垂直 8dp padding、0 间距。
- `SettingsGroup` 用 `Column` + `background` + `labelLarge` 标题。
- `versionCode 65` / `versionName 1.9.1`。

## 1.9.0 — 2026-11-21

### 视觉

- 全 App 使用统一的中文排版尺度：20sp 标题、16sp/26sp 正文、13sp 辅助、12sp 标签。
- 圆角收敛为 4/8/12/16/20 五档；卡片 12、封面 8、标签 6、Sheet 20。
- 列表卡片描边从 0.6 降到 0.35，设置分组降到 0.5，减少「描边卡片海」。

### 工程

- 新增 `LnTypography` / `LnShapes`，注入 `LightnovelTheme`。
- 替换 `BookCover`、`BrandChips`、`SettingsScreen`、`ChapterListScreen`、
  `QuerySheet`、`ReaderRoute` 的硬编码圆角。
- 新增 `ThemeTokensTest`。
- `versionCode 64` / `versionName 1.9.0`。

## 1.8.4 — 2026-11-21

### 修复

- 取消翻译/退出阅读器后，章节摘要、人物提取与知识抽取不再继续写入。
- 切换搜索或离开发现页后，旧的卡片元数据翻译请求会结束，不再继续等待与写缓存。
- 取消世界线生成时，差异报告/知识抽取不再把取消当成普通失败继续保存。
- 章节下载/搜索源请求的取消会正确向上传播。

### 工程

- 新增 `runCatchingCancellable`：让 `CancellationException` 透传，普通异常仍返回 `Result.failure`。
- `StoryMemoryService` 3 处、`MetadataTranslationService` 5 处、`WorldlineService` 1 处、
  `KakuyomuSource` / `SyosetuSource` 的挂起调用改用该函数。
- `KnowledgeExtractionService` 在 `catch (Exception)` 前显式重抛取消。
- `versionCode 63` / `versionName 1.8.4`。

## 1.8.3 — 2026-11-21

### 修复

- 任务中心「重试全部失败」不再受当前筛选影响，任何筛选下都能重试全部失败/未译全章节。
- 快速连续搜索时，旧搜索的卡片翻译不再提前关闭新搜索的加载提示。
- 清空搜索会让进行中的翻译请求失效，旧结果不再写回已清空的列表。
- 世界线「重新生成最后一章」保存失败时恢复旧知识，避免正文与知识不一致。

### 工程

- 新增 `retryableRows(tasks, ignoredKeys)`；`retryAllFailed` 从 DAO 取全部任务。
- `DiscoverViewModel.translateCards` 旧 token 分支不修改 `metadataLoading`；
  `clearSearch` 递增 `searchToken`。
- `WorldlineService.regenerateLastChapter` 保存失败/取消时恢复旧知识。
- `versionCode 62` / `versionName 1.8.3`。

## 1.8.2 — 2026-11-21

### 修复

- 滚动模式下添加书签、切换原文/译文，位置不再跳回切换前的页。
- 滚动与翻页模式互相切换时按行/段映射换算，落在同一段而不是末页。
- 备份写入本地导入哈希；恢复后再导入同一个本地文件会提示「已在书架」。

### 工程

- `currentAnchor()` 滚动模式优先返回当前滚动位置（行→段）。
- `setReaderMode` 两个方向使用 `currentParagraphIndex()` / `lineForParagraph()`。
- `CatalogItem` / `PlannedBook` 新增 `importHash`；`BackupExporter` 写 `import_hash`；
  `mergeBook` 现有为空时用备份补齐。
- `versionCode 61` / `versionName 1.8.2`。

## 1.8.1 — 2026-11-21

### 修复

- 单段重译不再把整章标成「已应用新术语/新配置」；过期提示保留到整章重译。
- EPUB 导入移除 `<rt>` / `<rp>` 注音节点，正文不再夹带假名与注音括号。
- 备份导出跳过路径中的 `.bak-*` 旧目录与 `cache` 目录，备份体积更小。

### 工程

- 新增 `retranslatedParagraphSidecar`：只更新正文 hash、token、费用、时间与未完成段。
- `LocalTextParser.stripHtml` 先移除注音节点，改为 `internal` 便于测试。
- 新增 `isExportableRelativePath` 纯函数，`BackupExporter.filesUnder` 使用。
- `versionCode 60` / `versionName 1.8.1`。

## 1.8.0 — 2026-11-21

### 修复

- 重复导入备份时，已存在的书保留现有中文标题、作者、标签与导入去重哈希。
- 重复导入备份时，阅读进度按更新时间取较新的一方，不再回退到旧备份。
- 重复导入备份时，已存在的章节保留中文标题、token 统计与模型信息；只补缺失章节。

### 工程

- 新增 `ImportMerge.kt`：`mergeBook` / `mergeReadState` / `missingChapters` 纯函数。
- `BackupImportService.apply` 先查询现有行，合并后再 upsert。
- `ImportCoordinatorTest` 增加重复导入的真实回归断言。
- `versionCode 59` / `versionName 1.8.0`。

## 1.7.2 — 2026-11-21

### 修复

- 生成章节摘要、更新人物或风格后，旧章节不再被误报「术语已更新，需要重译」。
- 翻译期间修改术语表，完成后该章仍会提示术语过期，不再被事后追平掩盖。
- 书籍已有中文标题但简介为空时，再次进入详情页会补翻简介。

### 工程

- `StoryMemoryStore.glossaryRevision(memory)`：只对术语原文/译名/别名做 hash。
- `ChapterSidecar` 新增 `glossary_hash`；新译文记录翻译时实际使用的术语版本。
- `syncSidecarRevision` 不再覆盖术语字段，只追平上下文版本。
- `staleReasons` 用 `glossaryOutdated` 优先比较术语 hash，旧数据回退综合 revision。
- `MetadataTranslationService.translateBook` 缓存要求源简介非空时译文简介也非空。
- `versionCode 58` / `versionName 1.7.2`。

## 1.7.1 — 2026-11-21

### 修复

- 手动加入的翻译章节优先于自动预译，点「翻译全书/本卷」后不再被插队。
- 同一章已在翻译时，队列把它记为「跳过」，不再计入失败数。
- 点「暂停」立即取消当前请求并停止计费；已翻译段落保留，恢复后继续。

### 工程

- 新增 `pickNextIndex(manual, auto)` 与 `TargetDisposition` / `dispositionOf`。
- `runWorker` 按手动优先出队，`SKIPPED` 不更新完成/失败计数。
- `pause` 总是取消 worker；`finally` 的 `worker === self` 保护保持不变。
- `versionCode 57` / `versionName 1.7.1`。

## 1.7.0 — 2026-11-21

### 修复

- 翻译过程中出现非接口类异常时，章节不再永久停留在「翻译中」，会标记失败并允许重试。
- 阅读器「重译本段」只替换目标段落文字，不再把单换行章节改成空行分隔。
- 单段重译遇到不可重试错误（如 401/402）时立即失败，不再空转重试。

### 工程

- `TranslationService.translate` 增加非取消异常兜底：`NonCancellable` 写 `failed` 并返回可读原因。
- `retranslateParagraph` 使用 `Paragraphs.startOffset` + `replaceRange` 保留原分隔符。
- `ChapterTranslator.translateOne` 尊重 `TranslationException.retryable`。
- `versionCode 56` / `versionName 1.7.0`。

## 1.6.2 — 2026-11-20

### 修复

- 翻页后立即退出阅读器，最后一页的进度也会写入（不再丢一页）。
- 书架下拉切换只更新一次筛选状态，不再出现中间态闪烁。
- 同一进程内书架只请求一次书名翻译，避免重复请求同一批书。

### 工程

- `onPageChanged` / `onScrollParagraphChanged` 的写入改为
  `launch(UNDISPATCHED) { withContext(NonCancellable) { ... } }`。
- `LibraryViewModel.applyShelfFilter` 一次 copy；书架下拉只调用一次。
- `MetadataTranslationService.translateTitles` 加 `Mutex.tryLock`；
  `LibraryViewModel` 记录 `metadataTitlesRequested`。
- `versionCode 55` / `versionName 1.6.2`。

## 1.6.1 — 2026-11-20

### 修复

- 快速切换原文/译文/双语时，旧加载请求会被取消，最终内容与最后一次选择一致。
- 跨章书签/搜索结果会在目标章加载完成后自动定位到段落，不再只到章首。
- 连续添加书签时，新提示立即替换旧提示，不再排队延迟。

### 工程

- `ReaderViewModel` 增加 `loadJob`，`load()` 取消旧请求并在写状态前 `ensureActive()`。
- 新增 `PendingReaderJump`（内存一次性锚点），挂到 `AppContainer`；
  `ReaderRoute` 跨章写入、目标章加载后消费。
- 书签提示改用 `collectLatest`。
- 新增 `PendingReaderJumpTest`；`versionCode 54` / `versionName 1.6.1`。

## 1.6.0 — 2026-11-20

### 修复

- 滚动模式与翻页模式的阅读进度不再错位：滚动模式保存段号，恢复时换算成起始行号。
- 滚动模式添加书签使用当前段落（不再把行号当段号），预览与跳转正确。
- 滚动模式下点击书签/搜索结果，列表会滚动到目标行（已在目标行时不重复滚动）。

### 工程

- 新增 `ReaderScrollMapping.kt`：`paragraphIndexForLine` / `lineForParagraph` 纯函数。
- `ReaderViewModel` 的进度写入、恢复、书签与翻译锚点统一使用段号。
- `ReaderScrollMappingTest` 覆盖多段多行、bilingual、越界与往返。
- `versionCode 53` / `versionName 1.6.0`。

## 1.5.2 — 2026-11-20

### 用户可见

- 书架筛选行从 7 个控件减到 4 个：书架（全部/在读/想读/读完）、收藏、已移出、排序。
- 阅读器「更多」改为底部 Sheet：分组标题完整、内容可滚动、点击一项立即关闭。
- 功能与顺序不变，禁用条件不变。

### 工程

- `LibraryScreen` 用书架下拉替代三个状态 chip，切换时清收藏/已移除（与旧「全部」一致）。
- 新增 `ReaderMenuSheet`（ModalBottomSheet + 70% 高度），`TranslationMenu` 不再用 DropdownMenu。
- `ReaderTopBar`/`TranslationMenu` 增加 `backgroundColor` 以匹配纸色。
- `versionCode 52` / `versionName 1.5.2`。

## 1.5.1 — 2026-11-20

### 用户可见

- 「本书设定 → 术语」新增搜索：按原文、译名、别名过滤；显示「共 N 条 / N / 总数」。
- 输入已存在的原文时提示「已存在同名术语，保存会覆盖译名」。
- 删除术语前二次确认，说明「相关章节会标记过期，译名不再锁定」。

### 工程

- 新增 `filterGlossary(entries, query)` 纯函数与 `GlossaryFilterTest`。
- `TermsTab` 增加搜索状态、空态区分、覆盖提示与删除确认。
- `versionCode 51` / `versionName 1.5.1`。

## 1.5.0 — 2026-11-20

### 用户可见

- 沉浸阅读现在是真全屏：隐藏系统状态栏与导航栏，从屏幕边缘上滑可临时唤出。
- 阅读页常驻行只保留「语言」与「朗读」；滚动/翻页切换收进「更多 → 阅读」。
- 菜单移除重复的「字号减小/增大」，字号统一在「更多 → 排版」调整。
- 沉浸提示与退出按钮保留 12dp 底部间距，不贴屏幕边缘。

### 工程

- `DisposableEffect(immersive)` 控制 `WindowInsetsCompat.Type.systemBars()`，
  `onDispose` 恢复；系统栏图标颜色仍由纸色 effect 管理。
- `ReaderMenuAction` 移除 `FONT_DECREASE/FONT_INCREASE`，新增 `TOGGLE_READER_MODE`。
- `ReaderMenuTest` 更新为 16 项（无故事记忆时 15 项）。
- `versionCode 50` / `versionName 1.5.0`。

## 1.4.2 — 2026-11-20

### 用户可见

- 阅读器「更多 → 排版」：字号、行距、左右边距、段落间距四个滑块，即时生效。
- 「恢复默认」一键回到 18 / 1.7 / 16 / 8，并持久化。
- 翻页模式底栏进度可拖动：拖动时显示「第 x / y 页」，松手跳转。
- 调整排版时按当前页锚点恢复，尽量不丢阅读位置。

### 工程

- `ReaderProgress` 增加 `progressToPage` / `pageToProgress` 与测试。
- ViewModel 排版 setter 分页前捕获锚点；新增 `resetTypography()`。
- 新增 `TypographySheet`；`ReaderBottomBar` 增加可拖进度。
- `versionCode 49` / `versionName 1.4.2`。

## 1.4.1 — 2026-11-20

### 用户可见

- 阅读器「更多 → 资料」新增「搜索本书」：在当前书正文中搜索关键词。
- 结果包含章节、前后文与关键词高亮；同章点击定位到命中段落，跨章跳到目标章。
- 搜索范围随显示模式：译文模式搜译文、原文模式搜原文，缺失自动回退。
- 输入 300ms 防抖；每章最多 3 条、总数 30 条；关闭即取消。

### 工程

- 新增 `findHits(...)` 纯函数与 `BookSearchService`（逐章 IO，不整本入内存）。
- `ReaderViewModel` 增加 `searchResults/searching/searchBook/clearSearch`。
- 新增 `BookSearchSheet` 与 `BookSearchTest`。
- `versionCode 48` / `versionName 1.4.1`。

## 1.4.0 — 2026-11-20

### 用户可见

- 阅读器「更多」新增「添加书签」与「书签列表」：记录章节、段落、40 字预览。
- 同一段重复添加是幂等的；列表可跳转、可删除，空态给出添加路径。
- 同章书签点击直接回到原段落；跨章书签先跳到目标章（V1 限制）。

### 工程

- 数据库 v5：`bookmarks` 表 + `MIGRATION_4_5` + `schemas/5.json`。
- DAO/Repository 增加书签观察、upsert、删除、查询。
- `ReaderViewModel` 增加 `bookmarks`、`addBookmark`、`removeBookmark`、`jumpToAnchor`。
- 新增 `BookmarkSheet`、`relativeTime(...)` 与 `BookmarkTimeTest`。
- `versionCode 47` / `versionName 1.4.0`。

## 1.3.2 — 2026-11-20

### 用户可见

- 「已移出」视图新增「删除本地数据…」：二次确认后删除正文、译文、世界线、资料库与进度。
  在读/想读/读完视图不显示该入口。
- 删除前自动停止下载、翻译与预译队列；删除成功有 Snackbar，失败会提示原因。

### 工程

- `ContentStore.deleteBook(storageDir)` 递归删除 `novels/<storageDir>`，幂等且拒绝空目录名。
- DAO 增加 `deleteChapters/deleteReadState/deleteBook`；`LibraryRepository.deleteBook` 事务删除。
- `LibraryViewModel.messages` SharedFlow 驱动 Snackbar；`onBookRemoved` 停止预译队列。
- 新增 `ContentStoreTest.deleteBookRemovesOnlyThatDirectory`、`LibraryDaoTest.deleteBookRemovesChaptersAndReadState`。
- `versionCode 46` / `versionName 1.3.2`。

## 1.3.1 — 2026-11-20

### 用户可见

- 单段重译后会写入当前模型/提示词指纹，不再误报「译文过期」。
- 翻译章节确认框显示每千字费用区间（按当前模型价格估算，实际以 token 计费）。
- 阅读器「翻译本章」显示当前章字数与预估费用区间。
- 可重试的翻译失败（429 / 超时 / 503）会在队列里自动再试一次。
- 任务页最多显示 300 条（原 100 条），旧失败不再被挤出。

### 工程

- `retranslateParagraph` 的 sidecar 补齐 `translationConfigHash/modelProvider/modelId/promptVersion/storyRevision`。
- 新增 `CostEstimator`（`estimateTranslationCost` / `formatCostRange`）与测试。
- `ReadingTranslationCoordinator` 返回 `TargetResult(success, retryable)`；
  `shouldRetryAfterFailure(...)` 每章最多重试一次。
- `versionCode 45` / `versionName 1.3.1`。

## 1.3.0 — 2026-11-20

### 用户可见

- 本地 TXT / EPUB 重复导入不再新增一本书：按文件内容识别，已存在时提示
  「已在书架，没有重复添加」；曾移出的书会恢复到原位置，进度与译文保留。
- 书架新增排序：标题 / 最近阅读 / 最近添加，选择会记住。

### 工程

- 数据库 v4：`books.import_hash` + 唯一索引，新增 `MIGRATION_3_4`。
- 本地导入先算 SHA-256 再解析；`LocalDocumentImporter.Result(existing, restored)`。
- 新增 `LibrarySort` 与 `sortLibrary(...)` 纯函数；`SettingsStore.librarySort` 持久化。
- 新增 `LibrarySortTest`，补迁移、DAO 去重与默认排序测试。
- `versionCode 44` / `versionName 1.3.0`。

## 1.2.2 — 2026-11-20

### 用户可见

- 阅读时单击正文即可隐藏/显示顶栏与底栏；查询模式下点词优先，不会误触。
- 底栏新增 2dp 本章阅读进度线，翻页与滚动模式都随进度变化。
- 书架「继续阅读」卡补进度线，与列表卡信息一致。
- 第一次进入沉浸时提示「单击正文或点下方按钮退出沉浸」，3 秒后消失。

### 工程

- 新增 `readerChapterProgress(...)`、`shelfProgress(...)` 纯函数与 `ReaderProgressTest`。
- `ReaderPageView` 增加 `onCenterTap`；普通模式点击空白切换沉浸。
- `versionCode 43` / `versionName 1.2.2`。

## 1.2.1 — 2026-11-20

### 用户可见

- 深色模式下作者、进度、说明等次要文字整体调暗，主次更清楚，夜里不刺眼。
- 深色标签容器降低饱和度，题材/关键词/来源不再像荧光贴纸。
- 书架卡片与任务卡统一容器色，描边减淡，列表不再被一圈圈亮框包围。

### 工程

- 8 套深色主题的 `onSurfaceVariant` 与 `surfaceVariant` 同步调整，保持 7–10:1。
- 容器混合抽 `DARK_CONTAINER_MIX = 0.24f` / `LIGHT_CONTAINER_MIX = 0.14f`。
- 新增 `ThemeContrastTest`：8 套深色的次要文字、主文字、标签文字对比度。
- `versionCode 42` / `versionName 1.2.1`。

## 1.2.0 — 2026-11-20

### 用户可见

- 阅读纸色新增「跟随系统」，并作为新安装默认：系统深色时自动用夜间纸色，
  浅色时用纸白；已手动选过纸色的用户保持原选择。
- 未翻译章节不再常驻「本章还没翻译」横幅；只有翻译进行中、失败、预译队列
  运行/暂停/出错时才显示。
- 夜间纸色正文调暗为 `#BDBAB2`，长时间关灯阅读不再觉得字在发光。

### 工程

- `ReaderTheme` 增加 `AUTO` 与 `resolve(dark)`；渲染前统一解析，偏好与显示分离。
- 新增 `shouldShowTranslationBanner(...)`、`contrastRatio(...)` 纯函数。
- 新增 `ReaderThemeTest`、`ReaderBannerTest`，补 `SettingsStoreTest` 纸色默认值。
- `versionCode 41` / `versionName 1.2.0`。

## 1.1.1 — 2026-11-18

### 用户可见

- 平板与横屏阅读：正文最大宽度 680dp 并居中，长行不再横跨整块屏幕；手机竖屏不变。
- 系统字体放大时，任务卡动作行与书架空态入口自动换行，不再挤压或截断。
- 阅读器「翻译本章」显示当前章规模（约 N 字 / 约 X.X 千字），
  0 字或加载中不显示。
- 超大章节首次打开超过 300ms 时显示「正在排版长章节…」，不再像卡死。

### 工程

- 新增 `ReaderViewportTest`（手机 / 临界 680 / 平板 / 零边距 / 极端边距）。
- 排版宽度抽为 `readerContentWidthDp(...)`；字数格式化抽为 `formatCharCount(...)`，
  `ReaderMenuTest` 补 0 / 800 / 1200 三档。
- `TabRow` 替换为 `PrimaryTabRow`（章节列表、本书设定）。
- 任务卡动作行与空态入口改用 `FlowRow`。

### 版本

- `versionName = "1.1.1"`，`versionCode = 40`。

## 1.1.0 — 2026-11-18

### 用户可见

- 空书架改为两条明确路径：「第一次用 → 去发现」是唯一主按钮；
  「导入备份 / 导入 TXT / EPUB」降为次级入口，不再与主路径抢注意力。
- 书架备份提醒的「去设置」直达「数据」分组，并高亮 2 秒，不再要求用户自己滚动寻找。
- 阅读器「更多」菜单按「阅读 / 翻译 / 资料 / 世界线」四组排列；功能一个不少，查找更快。
- 任务页筛选标签直接显示数量（失败 3、未译全 2、进行中 1），点数字即筛选。

### 工程

- 新增 `LibraryEmptyStateTest`、`SettingsFocusTest`、`ReaderMenuTest`，
  覆盖空态分支、设置深链白名单、菜单分组与禁用条件。
- 空态文案与动作抽成 `emptyShelfCopy(...)` 纯函数；阅读器菜单抽成
  `readerMenuItems(...)`，渲染层不再硬编码 13 个菜单项。
- `TaskGroupingTest` 补筛选一致性断言。

### 版本

- `versionName = "1.1.0"`，`versionCode = 39`。

## 1.0.4 — 2026-11-18

### 用户可见

- 任务页「忽略」现在可撤销：忽略后出现 Snackbar，点「撤销」即恢复原任务，
  不再出现「点错就永远找不到」。
- 阅读器每页补页码无障碍描述（「第 x 页，共 y 页」），TalkBack 不再只读到一块空白画布。
- 备份提醒写清路径：去设置 → 数据 → 导出备份。

### 工程

- `ReaderPageView` 在未滑动点击时调用 `performClick()`，消除
  `ClickableViewAccessibility` lint 警告。
- 清理 `ObsoleteSdkInt`（合并 `mipmap-anydpi-v26`）与 3 处
  `AutoboxingStateCreation`（改用 `mutableIntStateOf` / `mutableFloatStateOf`）。
- 新增 `TaskIgnoreStoreTest`：写入、去重、清除、空值、损坏分隔符。
- 新增 `docs/upgrade/` 三轮升级档案与 `CHANGELOG.md`；补齐 `04-final.md` 的
  1.0.2–1.0.4 记录。

### 版本

- `versionName = "1.0.4"`，`versionCode = 38`。

## 1.0.3 — 2026-11-06

- 对齐 Android 版本号与签名发布流程。
- Web 归档分支修复首启、导入、书架、详情、设置与阅读器路径；`main` 不包含
  Web/Python 运行时。
- Android 侧无用户可见功能变化。

## 1.0.2 — 2026-11-05

- 首个签名 Release（versionCode 36）。
- Release 构建强制校验 `LIGHTNOVEL_RELEASE_*` 四项签名变量，缺少任意一项直接失败，
  不再悄悄产出未签名 APK。
- CI 增加签名 APK 校验与产物上传。

## 1.0.1 — 2026-11-04

- 阅读翻译队列按书合并，切换章节不再取消正在进行的任务。
- 阅读器状态条显示当前进度、后台预译、失败原因，可暂停/继续/停止。
- 详情页「更多 → 翻译章节…」支持当前章、后续 N 章、全书未译，带费用确认。
- 在线章节先拉正文再翻译；任务中心支持原地重试、重试全部失败、停止本书。
- 全部分块失败不再写成 partial 原文；缓存与实际译文不一致时自动重建。
- 书架移出只隐藏，保留离线正文、译文、世界线和阅读进度，可恢复、可撤销。

## 1.0.0 — 2026-11-04

- 阅读时自动翻译当前章并预译后续章节；跳章回补有限章节。
- 发现页与作品详情页改为整页滚动。
- 世界线、查询模式、故事记忆、备份导入导出沿用 0.9.x 能力。

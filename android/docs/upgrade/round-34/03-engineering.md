# Round 34 · 工程师视角指南（v1.10.0）

> 基线：1.9.6 / versionCode 70 / DB v6 / 348 JVM tests。
> 本轮为全面自检：不新增数据库迁移，不改表结构；重点是状态正确性、取消语义、
> 数据安全、主线程 IO 与界面反馈。

## 1. 反馈与交互修复

### 1.1 Snackbar 被 `consume()` 取消（P1）

`ChapterListScreen`、`StoryMemoryScreen`、`WorldlineScreen` 先 `consumeMessage()` 再挂起
`showSnackbar`，key 变化导致 `LaunchedEffect` 取消；`DiscoverScreen` 的
`consumeAddedBook()` 同样让「查看」动作永远点不到。

修复：先 `showSnackbar`（发现页用 try/finally），结束后再消费状态。

### 1.2 翻页模式单击沉浸失效（P2）

`ReaderPageView.onTouchEvent` 只在 `onEntityClick != null` 时处理触摸；非查询模式下
`onCenterTap` 永远不可达。改为两个回调都为空才交给父类；补充 Robolectric 测试覆盖
普通点击、滑动、查询实体优先级。

### 1.3 稀疏章节导航（P2）

新增纯函数 `chapterNeighbors(chapterIndices, current)` 返回真实 previous/next 与
1-based 位置；`ReaderUiState` 增加 `chapterPosition/prevChapterIndex/nextChapterIndex`；
底栏按邻章启用/跳转，显示「第 x 章 · 共 y 章」。新增 `ReaderNavigationTest`。

### 1.4 TTS 分块与主线程回调（P2）

`ReaderTtsController`：
- 新增 `speechChunks(text, maxChars=3000)`，按句末标点/换行分段，超长句硬切；
- `speak()` 用 `QUEUE_FLUSH` + `QUEUE_ADD` 顺序排队，检查 `speak()` 返回值；
- 回调通过 `Handler(Looper.getMainLooper())` 回到主线程，并用 session id 忽略旧回调；
- 待播块计数归零才结束 `speaking`。
新增 `ReaderTtsChunkTest`。

### 1.5 触控与设置输入

- `ReaderSeekBar` Slider 高度 20dp → 44dp。
- 章节页作者、可点信息行、发现页作者/预览作者增加 `defaultMinSize(minHeight=44.dp)`
  与 `Role.Button`。
- `SettingsViewModel.setBaseUrl` 仅在 `keyScope` 变化时查询 Keystore，避免每个字符解密。
- 术语表 `GlossaryCorrectionSheet` 增加 `onClearImpact`，输入变化/关闭/保存时清空估算。

## 2. 翻译与队列

### 2.1 真实失败原因（P2）

- `ChapterTranslator`：`translateChunk` 非重试错误分支带回 `lastError`；
  `translateBatch` / `translateSakura` 记录最后错误，全部失败时返回
  `本章翻译失败：<原因>`，保留「没有成功翻译段落」兜底。
- `TranslationService.translate`：把 `clientFactory` 与 `ChapterTranslator` 构造放进 try，
  unsafe endpoint 等异常不再留下永久 `translating`。
- `polishChapter` / `retranslateParagraph`：包装为内部实现 + 外层兜底，
  `CancellationException` 透传，其他异常返回 `Failed("润色异常/段落重译异常：…")`。
- `ReaderViewModel` 三个翻译任务补 `catch (Exception)`，失败后回到可重试状态；
  `extractCurrentChapter` 也补异常与取消处理。
- `resetInterruptedTranslations(updatedAt, lastError)` 写入
  「上次翻译被中断，可以重试」；`LightnovelApp` 改用 `container.appScope`。

### 2.2 取消语义与并发去重

- `TranslationCalibrator` 捕获 `CancellationException` 并重抛，只捕获 `Exception`。
- `DiscoverViewModel` 全部 `runCatching` 替换为 `runCatchingCancellable`；
  `ChapterListViewModel`、`StoryMemoryViewModel`、`LibraryViewModel`、`CatalogViewModel`
  同样替换挂起调用；`BookSearchService` 每章 `ensureActive()`。
- `ReadingTranslationCoordinator`：
  - `BookQueue` 记录 `runningManual`；`pause()` 把进行中的目标放回原队列；
  - 跳过（其他界面正在翻译/旧任务尚未注销）的目标重新入队并延迟 300ms，不再丢失；
  - 重试按原队列归属放回（自动任务不抢占手动队列）。
- `MetadataTranslationService`：
  - `translateSummary` 缓存判断对齐 `translateBook`（比较 `sourceHash`、`promptVersion`、
    缺简介重试）；
  - `translateCards` 加 `cardsMutex` 串行并 `withContext(Dispatchers.IO)`，并发/重复调用
    不会对同一批卡片重复计费；测试覆盖并发只请求一次。
- `DiscoverViewModel.metadataLoading` 改为计数 + `finally`，过期 token 返回也会复位。
- `ReaderViewModel.searchBook` 增加异常/取消处理与 generation 防覆盖。

## 3. 数据与存储安全

- `DirectLibraryService.addToShelf` / `OnlineBookService.addToShelf`：
  `episodes = maxOf(旧 episodes, 旧章节最大 idx, 源站章节数)`，源站临时少章不缩短本地。
- 下载章节改为按书 `ConcurrentHashMap<String, Mutex>` 锁，不同书互不阻塞；
  `ensureChapter` 网络返回后、写文件前检查书是否仍存在，已删除书不写孤儿文件。
- `TranslationService.commit` 写入前检查书仍存在；不存在返回失败不落盘。
- `BackupImportService.apply` 已有章节除补标题外，补缺失 raw/zh 路径，并按
  `chapterStatusRank` 只升级不降级（online/raw → translated/partial/complete），
  不把 complete 降回 raw。
- `LocalDocumentImporter`：章节文件写入与 DB 事务包在 try/catch 中，
  任何失败/取消清理新建书目录。
- `SafStager.stage` 失败时删除未完成的缓存文件。
- `DeepSeekClient` 默认使用共享 `OkHttpClient`（共享连接池/Dispatcher），
  不再每次翻译/元数据/知识/世界线请求新建客户端。
- `CatalogViewModel` combine 加 `flowOn(Dispatchers.Default)`，标签解析按
  `key + tagsHash` 缓存。
- `StoryMemoryViewModel`：文件操作与网络操作迁到 `Dispatchers.IO`，写入经
  `saveMutex` 串行并从磁盘最新内容合并；`WorldlineViewModel` 三个长任务迁到 IO；
  `ReaderViewModel` 术语保存/删除、资料更新、世界线创建迁到 IO；
  `TaskCenterViewModel.cancel` 迁到 IO。

## 4. 新增/扩展测试

- `ReaderPageViewTest`：普通单击触发沉浸、滑动不触发、查询模式实体优先。
- `ReaderNavigationTest`：稀疏章节前后邻章与缺失章节。
- `ReaderTtsChunkTest`：短文本、长章节切块、超长句硬切、空文本。
- `TranslationCalibratorTest`：BATCH/SAKURA 校准取消透传。
- `ChapterTranslatorTest`：全部块失败带真实原因、Sakura 失败原因、校验失败原因。
- `MetadataTranslationServiceTest`：摘要缺简介重试 + 源变化刷新；并发布局只请求一次。
- `DirectLibraryServiceSyncTest`：源站少章重新加架不缩短 episodes、保留旧章节。
- `LibraryDaoTest`：重置中断翻译写入原因且不影响其他章节。
- `ImportCoordinatorTest`：已有章节状态只升不降并补路径。

## 5. 验证命令

```powershell
chcp 65001 | Out-Null
$env:ANDROID_HOME="D:\Android\Sdk"
$env:ANDROID_SDK_ROOT="D:\Android\Sdk"
$env:ANDROID_USER_HOME="D:\Android\.android"
$env:GRADLE_USER_HOME="D:\Android\gradle-user-home"
cd .tmp/android-main/android
& "D:\Android\gradle-user-home\wrapper\dists\gradle-8.13-bin\ap7pdhvhnjtc6mxtzz89gkh0c\gradle-8.13\bin\gradle.bat" `
  --offline --no-daemon :app:testDebugUnitTest :app:lintDebug :app:assembleDebug :app:compileDebugAndroidTestKotlin
```

基线预期：新增 16 个测试后 364 tests / 0 failures / 1 skipped（实测 364 / 0 / 1）；
lint 0 errors / 离线 16 warnings（联网基线 22，其中 6 条为依赖版本可更新检查）。

## 6. 风险与未处理项

- 无真机：视觉/无障碍/TalkBack 未实测；Compose 布局改动仅靠编译与代码审查。
- 知识库/故事记忆跨页面并发写仍可能用旧快照覆盖：本轮在 `StoryMemoryViewModel` 内部
  串行，但 `KnowledgeExtractionService` 与 `ReaderViewModel` 之间的跨服务合并尚未统一加锁。
- 大库（>24 张卡片）失败卡片无负缓存，刷新仍可能再次请求；本轮只解决并发重复请求。
- OkHttp 已发出的同步请求仍无法中断；取消语义只阻止后续写入。
- `data/chapters.json` 8MB 上限、旧备份无 import_hash、源站重排 idx 漂移保持已知限制。

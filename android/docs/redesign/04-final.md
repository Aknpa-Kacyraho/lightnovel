# Ka小说家 0.8 改造最终方案

> 合并来源：`01-information-architecture.md`、`02-visual-system.md`、`03-product-engineering.md`、`review-round1.md`。
> 裁决原则：先解决用户看得到、摸得到的痛点；不为“架构正确”增加页面和返回栈；保留现有数据/备份/测试兼容；允许底层重构，但每一阶段可验证、可回退。
> 参考：`auto-novel` 只吸收信息层级、标签语义、继续阅读、简介折叠、设置分组等交互思想；不复制 GPL 代码、Vue/CSS/资产，不引入登录、Wenku、评论、论坛、远端同步。

## 0. 用户反馈与最终取舍

| 用户反馈 | 最终处理 |
| --- | --- |
| 标签颜色和主题对不上 | 统一 `LnTag`，四类标签全部从当前 `ColorScheme` 派生；禁止页面硬编码颜色。 |
| 简介和章节排在一起不美观 | 保留一个书籍详情路由，改为 Hero + 吸顶“简介 / 目录”双 Tab；两者不共享滚动流。 |
| 标签、作者不能点 | 类型/关键词/来源标签可点，作者可点；统一跳到发现搜索，传原始日文标签/作者名。状态标签不可点。 |
| 参考 auto-novel | 吸收“继续阅读优先、作者/标签可搜索、简介折叠、操作主次、设置分组、发现分节”；不复制代码。 |
| 外观太少、不喜欢现有三套 | 扩展到 8 套明显不同色相的主题，新装默认 `amber`；旧 `teal/lavender/sakura` id 继续可用。 |
| 功能杂乱、没有归类 | 发现升为底栏一级；书架降噪；设置改分组卡片；低频操作进 overflow/高级折叠；任务 Tab 保留。 |
| 高质量 App | 统一 token、空态/错误态、加载态、点击区、对比度、状态徽标；不靠堆功能。 |
| 先写 3 份文档、自查、合并再动手 | 已完成 01/02/03、第一轮交叉评审和本最终版；实施前再做一次最终文档审计。 |
| 允许底层重构 | 导航壳、主题系统、标签组件、详情页结构可重构；Room/备份/翻译管线不推倒重来。 |

## 1. 目标 / 非目标

### 目标

- 底栏：**书架 / 发现 / 任务 / 设置**。发现是独立一级入口，不再藏在书架右上角。
- 书籍详情：一个路由、两个 Tab；简介与目录彻底分开；继续阅读、收藏、下载、导出、源站入口有明确位置。
- 实体可点：作者、类型/关键词/来源标签可点；统一进入发现搜索；传原始日文值，显示中文译文。
- 视觉：8 套主题、统一标签/状态/来源徽标、统一卡片/间距/圆角；标签颜色随主题变化。
- 书架：最近阅读横栏、筛选、导入/备份收进 overflow；移除每行常驻收藏星。
- 发现：首屏只留一个搜索入口；“从链接添加”进 Sheet；加书后停留原页；单源失败不清空其他结果。
- 设置：外观/阅读/翻译/数据/关于分组；高级端点/模型折叠；暴露边距、段距、常亮等已有能力；危险操作确认。
- 数据前提：在线加书写入原始 `tags_json`；最近阅读兼容导入书缺失 `updated_at`；主题默认/回退改 `amber`。

### 非目标

- 不做“我的”新页面、设置子页、账号、云同步、Wenku、评论、论坛、后台翻译/通知。
- 本轮不拆“详情/目录”双路由；不做跨 Tab 多返回栈；不做平板双栏、动态取色、搜索历史、任务重试/取消/忽略。
- 不重写阅读器分页、翻译管线、导入/备份格式；不新增 Room 必填列。
- 不复制 GPL 代码；不把 auto-novel 的桌面侧栏/复杂筛选矩阵搬进手机。

## 2. 信息架构与导航

### 2.1 底栏（4 Tab）

| 顺序 | 名称 | 图标 | 职责 |
| --- | --- | --- | --- |
| 1 | 书架 | `ic_nav_library` | 最近阅读、全部书籍、本地搜索/筛选、导入入口。 |
| 2 | 发现 | 新增 `ic_nav_discover` | 搜索、周榜推荐、热门标签、链接加书、来源预览。 |
| 3 | 任务 | `ic_nav_tasks` | 翻译进行中/失败/未译全；保留现有入口。 |
| 4 | 设置 | `ic_nav_settings` | 外观/阅读/翻译/数据/关于；高级折叠。 |

- 不新建“我的”空壳；不删除任务 Tab。用户要求的是“发现升为一级”，不是“删除任务”。
- 书架顶栏不再放“发现”按钮；发现只从底栏进入。
- 详情/阅读器/任务/设置是否显示底栏：详情保留底栏（仍属浏览层）；阅读器隐藏；任务/设置为 Tab 根，显示。`showBottomBar` 用显式白名单：顶层四个 route + `chapters/{bookId}` + `discover?...`；详情页固定选中书架 Tab，避免“四个都不选中”。
- 详情路由从书架进入时书架 Tab 高亮；从发现进入时发现 Tab 高亮。实现上通过 `currentBackStackEntry` 的 `savedStateHandle["originTab"]` 传递来源，缺省为书架。
- 图标新增两个 vector drawable；底栏选中色用 `primary`，未选用 `onSurfaceVariant`。

### 2.2 路由

| 路由 | 入口 | 底栏 | 返回/状态 |
| --- | --- | --- | --- |
| `library` | 启动/底栏 | 显示 | 书架根；搜索/筛选保留。 |
| `discover?q={q}&mode={mode}` | 底栏/标签/作者 | 显示 | 同一发现目的地；`q/mode` 可选；清空 query 回推荐。 |
| `tasks` | 底栏 | 显示 | 任务根。 |
| `settings` | 底栏 | 显示 | 设置根。 |
| `chapters/{bookId}` | 书架/发现 | 显示 | 书籍详情 + 简介/目录 Tab；保留旧 `chapter-list-screen` tag。 |
| `reader/{bookId}/{idx}` | 继续阅读/目录/任务 | 隐藏 | 换章替换当前条目，不按章累积返回栈。 |

- 作者/标签点击：在当前栈 push `discover?q=...&mode=tag|author`；返回回到详情。跨 Tab 恢复来源栈是 P1，不在本轮做“魔法”。
- 动态参数用 `Uri.encode`；`q` 走 query 参数，避免作者名中的 `/`；`mode` 白名单。
- 发现加书成功不自动跳转；卡片原位变“已加入”，Snackbar 提供“查看”。
- 阅读器换章：`popUpTo(reader 目的地 id) { inclusive = true }` + `launchSingleTop`。

## 3. 书籍详情页

### 3.1 结构

```
TopAppBar：返回 / 书名 / 收藏 / 更多
Column
├─ 固定 Hero：封面、中文书名、日文书名、可点作者、来源/话数、主操作
├─ 继续阅读卡（有进度才显示）
├─ 固定 TabRow：简介 / 目录
├─ 简介 Tab：独立 LazyColumn（简介卡、标签卡、信息卡）
└─ 目录 Tab：独立 LazyColumn（目录工具 + 章节列表）
```

两个 Tab 必须是两个兄弟 `LazyColumn`，各自 `LazyListState`，不得共用一个 `LazyColumn`；否则切换 Tab 会继承对方的滚动位置，重新变成“简介和章节混在一起”。Hero 可随 Tab 内容一起滚动，但两个 Tab 的列表状态必须隔离。

### 3.2 交互

- **Hero**：文字封面（无封面字段）；书名最多 2 行；作者可点；来源徽标可点（跳发现按来源过滤，P1）；主按钮“继续阅读 第 X 章 / 开始阅读”。
- **继续阅读**：`progressIdx` 在 `1..chapters.size` 用它；0/null 用第 1 章；越界回退最后一章；无章节禁用。
- **收藏**：详情主操作星标；写 `read_state.favorite`；失败 Snackbar 回滚。
- **更多**：下载全部、导出 EPUB、打开源站；下载显示 X/Y 进度；单章失败不终止整本，结束汇总成功/失败。低频操作不占顶栏。
- **简介**：默认 6 行 + 渐隐 + “展开全部”；中文优先，缺失回落原文；空简介显示“暂无简介”并保留标签/信息。
- **标签**：`LnTag` FlowRow；中文译文优先，点击传原始日文标签；最多 10 个 + 展开；不再用 `/` 拼接纯文本。
- **目录**：搜索、正/倒序、状态筛选（全部/已译/未译/失败/缺文件）；当前章高亮；进入自动定位当前章，用户手动滚动后不再抢夺；行高 56dp，点击进阅读器。
- **默认 Tab**：有进度默认目录，无进度默认简介；用户手动切换后不再自动覆盖。
- **本地书**：显示“本地导入”；隐藏下载/源站；保留收藏、继续、导出、目录。
- **在线书**：显示平台徽标、话数、源站入口、翻译覆盖（P1）。
- **状态**：加载用骨架/局部进度；源站失败保留本地缓存信息并内联重试；目录空显示“源站可能变更/重新导入”。

## 4. 标签与主题

### 4.1 标签系统

新增 `LnTagKind`：`TYPE / KEYWORD / SOURCE / STATUS`；统一组件 `LnTag(kind, text, onClick?)`。

| 类型 | 容器 | 文字 | 可点 | 落点 |
| --- | --- | --- | --- | --- |
| 类型 | `secondaryContainer` | `onSecondaryContainer` | 是 | 发现 `mode=tag`，原始日文 |
| 关键词 | `surfaceVariant` | `onSurfaceVariant` | 是 | 同上 |
| 来源 | `surface` + outline | `onSurfaceVariant` | 是 | 发现按来源过滤（P1；本轮可只搜索） |
| 状态 | 状态色 12% + 状态色文字 | 同左 | 否 | 失败任务单独“重试” |

- 状态色：已译 `primary`、进行中 `secondary`、未译全 `tertiary`、失败/缺文件 `error`、生肉 `onSurfaceVariant`。
- 标签数据用 `TagRef(original, localized?)` 配对；只有 `tags.size == tagsZh.size` 时才按索引配对，否则整组只显示原文，禁止错位配对。译文缺失显示原文，点击仍传原文。`MetadataTranslationService` 的缓存继续保存两个数组，但 UI 必须先经过 `TagRef` 校验。
- `BrandFilterChip` 保留；新增 `LnTag`、`StatusBadge`、`BookCover`、`SectionHeader`。
- 业务页面禁止 `Color(0xFF...)`/`Color.Blue` 等硬编码；阅读器状态点也改从 `MaterialTheme.colorScheme` 取。

### 4.2 主题（8 套）

保留 `teal/lavender/sakura` id，新增 `matcha/amber/indigo/slate/ember`；新装默认 `amber`，未知/空 id 回退 `amber`。旧 id 用户会看到重画后的同 id 配色，这是有意变更。

| id | 名称 | 气质 |
| --- | --- | --- |
| `teal` | 青灯 | 冷青 + 铜色，清透纸感 |
| `lavender` | 紫夜 | 灰紫 + 苔绿，低饱和夜色 |
| `sakura` | 樱纸 | 绯粉 + 墨绿，柔和和纸 |
| `matcha` | 苔庭 | 苔绿 + 雾蓝，自然安静 |
| `amber` | 琥珀 | 琥珀 + 松绿，旧书暖光（默认） |
| `indigo` | 靛蓝 | 靛蓝 + 珊瑚，深夜强对比 |
| `slate` | 墨灰 | 石墨 + 铁锈，克制工具感 |
| `ember` | 枫烬 | 砖红 + 橄榄，戏剧性 |

- 每套 light/dark 必须成对定义 `primary/onPrimary/primaryContainer/onPrimaryContainer/secondary/onSecondary/secondaryContainer/onSecondaryContainer/tertiary/onTertiary/tertiaryContainer/onTertiaryContainer/background/onBackground/surface/onSurface/surfaceVariant/onSurfaceVariant/outline/outlineVariant/error/onError/errorContainer/onErrorContainer`。
- 容器色由主色与 surface 混合生成；`on*Container` 用主色/深色安全值；不用 Material 默认紫色 errorContainer。
- 主题选择器改为 2 列预览卡（色块 + `Aa` + 名称），不再一排 FilterChip；点击即应用。
- 深色模式本轮继续跟随系统；手动覆盖 P1。
- 新增 `ThemePaletteTest` 遍历 8×2，断言关键角色齐全、文本对比度 ≥ 4.5:1；更新 `AppThemeTest`（unknown→AMBER）与 `SettingsStoreTest`（默认 amber）。

## 5. 书架 / 发现 / 任务 / 设置

### 5.1 书架

- 顶栏：`书架` + 搜索 + overflow（导入备份）；移除发现按钮。
- 最近阅读：1–5 本横向卡，显示书名、第 X 章、进度；只显示 `progressIdx > 0`；无数据整段隐藏。
- 筛选：全部/在读/想读/读完/收藏；收藏在内存过滤；搜索标题/作者/标签（标签用 `tagsJson`）。
- 书籍行：封面、标题、作者、进度、本地/在线徽标；移除每行常驻收藏星；点击进详情。
- 备份提醒：仅“有书且从未备份”显示一条可关闭提示；不每次进书架都顶一条警告。
- 空态：无书 →“导入备份”+“去发现”；筛选空 →“清除筛选”；搜索空 →“清除关键词”。
- 导入：overflow + 空态；成功后留在书架并提示备份。

### 5.2 发现

- 首屏：`发现` 顶栏 + 一个搜索框 + “从链接添加”TextButton；不再常驻两组输入框。
- 推荐：横向卡片（封面/标题/作者/来源），最多 12 条；点击打开预览 Sheet；加入按钮在 Sheet 内。
- 热门标签：FlowRow，点击直接搜索；标签来自主题色。
- 搜索结果：纵向卡片（封面 72×96、标题、作者可点、来源、简介 2 行、最多 3 个标签 + `+N`、加入按钮）；整卡点击预览。
- 链接加书：`ModalBottomSheet` 单输入框 + 粘贴 + 示例；支持 Kakuyomu / ncode / 数字 ID；错误就地提示，不关闭。
- 加书：成功停留原页，卡片/预览变“已加入”，Snackbar “查看”；不再自动跳转。
- 状态：首次骨架、搜索中旧结果 + 顶部进度、单源失败只替换该源、全失败可重试、无结果给建议、翻译中不阻塞。
- 搜索/翻译竞态：`requestId` 或查询 token；迟到结果不覆盖新查询。

### 5.3 任务

- 本轮保留现有任务列表与空态；不新增重试/取消/忽略、按书分组、失败角标。
- 任务页增加顶部状态摘要（进行中/失败/未译全）和返回设置/底栏行为；不把已完成成功任务当长期归档。
- 后续 P1 再上按书分组、重试、忽略。

### 5.4 设置

- 一页 5 组卡片：外观、阅读、翻译、数据、关于；不建设置子页。
- 外观：8 套主题预览网格；跟随系统。
- 阅读：阅读纸色（纸白/米黄/护眼/夜间）、字号/行距/边距/段距滑杆、字体/显示模式/翻页模式分段按钮、常亮开关。暴露现有 ViewModel 已有但 UI 缺失的项。
- 翻译：Key 状态、Key 输入、模型、保存；Base URL 收进“高级设置”折叠区。
- 数据：上次备份、导出备份、缓存大小/清理（AlertDialog 确认“只清缓存，不删书/进度/Key”）。
- 关于：应用名、版本、本地优先说明、源站说明；不放登录/Wenku/论坛。
- 危险操作二次确认；取消不执行。

## 6. 数据与工程

### 6.1 数据前提

| 变更 | 内容 | 迁移 |
| --- | --- | --- |
| `tags_json` | `DirectLibraryService` / `OnlineBookService` 加书写入原始标签 JSON；`BookTags` 容错解析；详情/搜索/本地书复用；`BackupExporter` 增可选 `tags` 字段，`BackupImportService` / `CatalogAdapter` 读取；旧在线书首次打开详情回填 | 零迁移，备份只加可选字段 |
| 导入 `updated_at` | `BackupExporter` 增可选 `updated_at`；`ReadStatePlanner`/`BackupImportService` 读取并写入；旧备份缺失时用导入时间兜底；最近阅读排序 `updatedAt ?: openedAt ?: finishedAt ?: createdAt ?: importNow` | 零迁移，备份只加可选字段 |
| 主题默认 | `AppSettings.appTheme`、`LightnovelTheme` 默认、`SettingsUiState` 默认改 `amber`；fallback amber | 设置兼容 |
| 收藏 | 详情写 `read_state.favorite`；书架收藏筛选内存过滤 | 零迁移 |
| 下载 | 逐章结果汇总，单章失败不终止整本；复用 `DirectLibraryService.ensureChapter` | 零迁移 |

- P0 不新增 Room 列、不改 `format=1` 必填字段；P1 的 `last_read_at/error_message/task_ignored_at` 必须 `MIGRATION_2_3` + 测试。
- `MetadataTranslationService` 的 `tagsZh` 与原始 `tags` 通过 `TagRef` 配对；不保证等长时缺失回落原文。

### 6.2 文件影响

| 模块 | 文件 |
| --- | --- |
| 导航 | `navigation/LightnovelNavHost.kt`；新增 `res/drawable/ic_nav_discover.xml`、`ic_nav_me.xml`（若最终用 4 Tab 则不需要 me） |
| 主题 | `ui/theme/Theme.kt`；新增 `ui/theme/LnColors.kt`（`LnExtendedColors`、`ThemePreview`） |
| 组件 | `ui/components/BrandChips.kt`、新增 `BookCover.kt`、`SectionHeader.kt` |
| 详情 | `feature/chapters/ChapterListScreen.kt`、`ChapterListViewModel.kt`（重写为 Hero + 双 Tab） |
| 发现 | `feature/discover/DiscoverScreen.kt`、`DiscoverViewModel.kt` |
| 书架 | `feature/library/LibraryScreen.kt`、`LibraryViewModel.kt` |
| 设置 | `feature/settings/SettingsScreen.kt`、`SettingsViewModel.kt` |
| 数据 | `data/source/DirectLibraryService.kt`、`data/online/OnlineBookService.kt`、新增 `data/local/BookTags.kt`、`data/export/BackupExporter.kt`、`data/import/BackupImportService.kt`、`data/import/ReadStatePlanner.kt`、`data/catalog/CatalogAdapter.kt`、`core/settings/SettingsStore.kt` |
| 测试 | `AppThemeTest`、`SettingsStoreTest`、`MetadataTranslationServiceTest`、新增 `ThemePaletteTest`、`TagRefTest`、`ContinueTargetTest`、`BookTagsTest`、`RouteArgsTest`、`BottomBarTest`、`BackupCompatibilityTest`；修 `MainActivityTest` / `ReaderScreenTest` 的“轻小说”断言 |

### 6.3 实施顺序

1. **数据/主题地基**：`BookTags`、`tags_json` 写入、主题 8 套 + `LnExtendedColors`、测试更新。
2. **导航壳**：4 Tab、发现一级、移除书架发现按钮、阅读器换章替换。
3. **详情双 Tab**：Hero、继续阅读、收藏、简介/目录、目录搜索/排序/筛选。
4. **发现降噪**：单搜索、链接 Sheet、加书停留、预览 Sheet、标签/作者点击。
5. **书架/设置**：最近阅读、筛选、设置分组、主题网格、滑杆、高级折叠。
6. **收尾**：Snackbar/错误态、空态、无障碍、真机冒烟、全量测试/lint。

## 7. 验收

- [ ] 底栏为书架/发现/任务/设置；发现 1 击可达；书架无发现按钮。
- [ ] 详情为 Hero + 继续阅读 + 收藏 + 简介/目录双 Tab；简介与目录不共享滚动流。
- [ ] 作者/标签可点；点击进入发现搜索；返回详情；状态标签不可点。
- [ ] 发现首屏只有一个搜索入口；链接加书在 Sheet；加书后停留；单源失败保留其他结果。
- [ ] 书架有最近阅读、收藏筛选；行内无收藏星；导入/备份收进 overflow。
- [ ] 设置 5 组；主题 8 套预览卡；字号/行距/边距/段距/常亮可达；高级端点折叠；清缓存确认。
- [ ] 8 套主题浅/深色标签/状态/正文对比度通过；业务页面无硬编码颜色。
- [ ] 最近阅读不漏导入书；`tags_json` 对在线书/本地书可解析；主题默认/回退 amber。
- [x] 当前 168 tests 全绿（0 failures / 1 skipped）；新增主题/标签/继续阅读/大书库/性能/标签汉化/段落锚点/翻译队列测试全绿；`lintDebug` 0 errors。
- [ ] 真机：4 Tab、详情 Tab、标签/作者跳转、加书、最近阅读、8 主题切换、深色、返回栈无异常。


## 8. 实施补充（2026-10-31）

- 当前构建：`1.0.1`（versionCode 35）。发布：[Release v1.0.1](https://github.com/Aknpa-Kacyraho/lightnovel/releases/tag/v1.0.1)。
- 0.9.5 返修：书架卡片 `⋮ → 移出书架`（只写 `hidden=1`，保留 DB/文件/译文/进度，可在「已移出」恢复）；查询 Sheet 按类型分组、字号分层；世界线编辑器初始定位当前段；plan JSON 容忍 `beats` 对象并重试；普通技能/概念不再进查询和自动术语表。
- 0.9.6 审查优化：任务页导航图补全、网络异常不再闪退、Python 0 基章号备份兼容、书架移出可撤销、主题 surface 角色与系统栏图标、阅读器顶栏精简、输入框跟随纸色、任务卡/目录预览重排、阅读进度立即保存、世界线分叉章号校验、Web skill 删除。
- 世界线返修：真实模型常返回 `content` 而非 `text`，解析已兼容并补标题/梗概/状态/偏离；plan 兼容根数组与对象 beats；503/超时退避重试；Writer 增加分叉前原文节选；实测 DeepSeek 官方 `deepseek-flash` 生成 2713 字、OpenCode Go `deepseek-v4.1-flash` 生成 3915 字分支均成功。
- 0.9.7 酒馆式续写：分支存长度档位（短/标准/长）、创作强度（稳定/均衡/放开）、作者备注和章节状态；Writer 带前情摘要 + 最近两章正文 + 角色知情边界；支持连续续写 1/3/5 章、重写最后一章；实测 DeepSeek 短档创建 1375 字、续写 1981/1726 字、重写 2200 字。
- 0.9.8 交互收尾：连续续写的进度改为内联文本，不再每条进度弹 Snackbar；完成后才弹结果提示，避免批量续写时提示刷屏。
- 0.9.9 长篇上下文收尾：前情摘要保留最近 20 章、最近两章正文取结尾 3000 字；Writer JSON 明确要求 80–150 字梗概与 state/divergence，减少长线续写漂移。
- 0.9.10 子 agent 审查返修：滚动模式按段落而不是行号计算分叉点；Reader 编辑正文只把当前段及之前送入 Planner/Writer；分叉前事实严格排除当前段；连续续写进度条/文案不再被顶栏遮挡；生成可取消；列表/删除移到 IO 线程；旧 worldline 缺 chapterStates 自动对齐；校验器 canProceed=false 会触发重写；世界线 id 拒绝 `..` 路径穿越。
- 1.0.0：阅读时自动翻译当前章 + 超前 X 章（默认 3），跳章时回补当前章前最多 N 章（默认 5）；设置页可开关、调超前/回补；详情页「翻译当前章」手动入口；发现页与作品详情页改为整页滚动，顶部搜索/Hero/Tab 随内容滚走，不再只滚下半屏。当前 168 JVM tests。
- 1.0.1 翻译体验返修：预译队列按书合并，不再互相取消，可暂停/停止；阅读器独立状态条显示当前进度/后台预译/失败原因/重试；详情页支持当前章、当前章及后续 N 章、全书未译三种范围，带费用确认；在线章节先拉 raw 再译；任务中心支持原地重试、重试全部失败和停止本书；全部分块失败不再写成 partial 原文；缓存与实际译文不一致时自动重建。详见 `11-translation-ux.md`。
- 大书库：发现页搜索/推荐/翻译元数据持久化到 Room `catalog_books`；发现页顶栏「大书库」支持本地搜索、来源/状态/标签多选（同时满足）、最近爬取/更新/话数/字数/书名排序；标签用 `TagLocalizer` 本地汉化，未知标签保留原文；加入书架复用 `DirectLibraryService`。
- 发现池：目录不足 200 本时从 Kakuyomu/Syosetu 排行榜各抓 10 页写入目录，再随机抽 24 本；`(provider, source_id)` 主键去重，`catalogCrawlAt` 记录成功扩充时间，7 天内不重复爬，提供「换一批」。
- 阅读性能：翻页视图按页构建 `StaticLayout`，不再每帧绘制整章；滚动段落知识状态 120ms 防抖，`translatedThrough` 与正文/边车读取移到 IO 线程。实测翻页 janky 1/988（0.10%），发现页 3/1040（0.29%）。
- 封面文字：`BookCoverLabel` 清掉前导括号/首尾标点；`BookCoverSize` 按 46/52/64/82/148dp 宽度显示 8/10/14/20/30 个字符，书架小封面能显示完整短书名。
- 阅读器内世界线：更多菜单「从这里开世界线」自动以当前章/段为分叉点，填写角色/行动/约束并确认后调用 `WorldlineService.createBranch`；生成中/成功/失败都在 Sheet 内显示，可跳到世界线页。
- 查询模式无词条时自动打开本页词条 Sheet 并提示更新本章资料；「本章信息」无 sidecar 时显示占位说明，不再点了没反应。
- 翻译自检：`retranslateParagraph` 在边车仍为 partial 时返回 `Partial`，不再误报完成。
- 任务中心按书分组，支持状态筛选（全部/失败/未译全/进行中）；1.0.1 起失败/未译全可原地重试，并支持重试全部失败与停止本书。
- 从标签/作者进入发现搜索时，搜索页提供返回箭头；仍保留当前栈 push 语义，完整多 Tab 栈恢复未做。
- 新增 `TaskGroupingTest`、`BookTagsTest`、`ThemePaletteTest`、`TranslationProvidersTest`、`TranslationCalibratorTest`、`StoryMemoryStoreTest`、`TranslationPromptsTest`、`StoryMemoryServiceTest`、`KnowledgeStoreTest`、`KnowledgeExtractionServiceTest`、`KnowledgeQueryServiceTest`、`EntityHighlighterTest`、`WorldlineStoreTest`、`WorldlineServiceTest`、`BranchKnowledgeExtractorTest`、`WorldlineContextBuilderTest`；当前 168 tests / 0 failures / 1 skipped。
- 翻译设置支持 OpenAI 兼容供应商预设与自定义端点；首次保存自动校准 batch/sakura 协议和安全块大小，结果按端点+模型缓存，可手动重测。
- 故事记忆按书存 `story.json`：术语/人物卡/梗概/风格/经验；翻译只注入本段相关记忆，自动生成章节梗概；「本书设定」可编辑与扫描人物/检查译名；阅读器支持「润色本章」。
- 事实级知识库按书存 `knowledge.json`：Entity/Fact/Relation/VoiceFact/Secret，带原文 quote 与锚点；翻译后增量抽取；阅读器查询模式支持正文下划线、点词卡片、章节出处和「资料更新中」状态。
- 完整世界线：从指定章分叉、用户介入角色行动；plan → Writer → Validator → 分支知识抽取 → branchCursor/branchExtractedThrough；CharacterView 只含分叉前已知 + 分支实际经历，Writer 永不看 reveal_content；对照型生成差异报告。
- 真机回归：0.9.2 已验证 4 Tab、大书库搜索/标签筛选/排序、翻页/滚动阅读与查询模式翻页按钮；0.9.3 已构建，待设备重新连接后复测大书库多选、发现池与阅读器世界线。

- 参考官方 Novelia 客户端：发现页增加最近搜索、来源筛选；结果行改为紧凑行（封面/标题/作者/话数/更新时间/标签/加入）。只借鉴信息层级，不复制 GPL 代码。

- 本地导入：库顶部“更多”与空态加入 TXT / EPUB；TXT 按章标题分章，EPUB 按 OPF/spine 抽正文；中文文本写入译文轨，日文文本保留原文轨。
- 主题模式：外观页可选跟随系统/浅色/深色，与 8 套主题独立。
- 成为小说家吧：`api.syosetu.com` 不可达时自动回退 `yomou.syosetu.com` 搜索与周榜 HTML，直连章节页仍可用。

- 导航：每个 Tab 使用独立 NavHost + saveable state；详情、搜索、阅读器在各自 Tab 栈内，切 Tab 后可恢复。
- 后台下载：WorkManager 按书入队，逐章缓存、已有章节跳过、中断后可续。
- 任务取消：全局 TranslationTaskRegistry 记录运行中任务；任务页取消会终止对应 Job 并回写状态。
- 高级筛选：发现结果支持来源、连载状态、字数区间；支持保存当前搜索组合。
- 元数据：先请求书名/简介/标签并立即刷新，章节标题后续并行补全，减少首屏等待。

- 任务忽略：任务页可忽略失败/未译全任务，忽略键持久化在本机。

### 8.1 1.0.2 – 1.0.4 记录

- 1.0.2：首个签名 Release（versionCode 36）。`assembleRelease` 强制读取
  `LIGHTNOVEL_RELEASE_STORE_FILE` / `STORE_PASSWORD` / `KEY_ALIAS` / `KEY_PASSWORD`，
  缺一项即失败；CI 增加签名产物校验。
- 1.0.3：主分支收敛为 Android-only，旧 Web/Python 移入远端 `archive/web`；
  同步版本号，Android 侧无用户可见功能变化。
- 1.0.4（versionCode 38）：
  - 任务页「忽略」可撤销：忽略后出现 4 秒 Snackbar，点「撤销」恢复任务；
    「取消」与「忽略」补 TalkBack 语义，说明「取消=停止翻译」「忽略=只隐藏不删译文」。
  - 阅读器每页补 `contentDescription`（「第 x 页，共 y 页」），未滑动点击调用
    `performClick()`，消除 `ClickableViewAccessibility`。
  - 备份提醒改为「设置 → 数据 → 导出备份」，降低首次备份迷路成本。
  - 清理 `ObsoleteSdkInt`（合并 `mipmap-anydpi-v26`）与 3 处
    `AutoboxingStateCreation`；新增 `TaskIgnoreStoreTest` 覆盖忽略键持久化。
  - 新增 `android/CHANGELOG.md` 与 `android/docs/upgrade/` 三轮升级档案。
- 1.1.0（versionCode 39）：
  - 空书架改为两条路径：「第一次用」去发现、「有旧备份」导入备份；唯一主按钮是「去发现」。
  - 书架备份提醒直达设置「数据」分组并高亮 2 秒。
  - 阅读器「更多」菜单分四组（阅读 / 翻译 / 资料 / 世界线），功能集合不变。
  - 任务筛选标签显示数量，点击即筛选。
  - 新增 `LibraryEmptyStateTest`、`SettingsFocusTest`、`ReaderMenuTest`。
- 1.1.1（versionCode 40）：
  - 翻页阅读正文最大宽度 680dp 并居中，平板/横屏不再出现超长行；手机竖屏不变。
  - 任务卡动作行与书架空态入口改 `FlowRow`，系统字体放大时自动换行。
  - 阅读器「翻译本章」显示当前章规模（约 N 字 / 约 X.X 千字）。
  - 超大章节排版超过 300ms 显示「正在排版长章节…」。
  - `TabRow` 替换为 `PrimaryTabRow`；新增 `ReaderViewportTest`。
- 1.2.0（versionCode 41）：
  - 阅读纸色新增「跟随系统」（`ReaderTheme.AUTO`），新安装默认跟随；系统深色落到夜间纸色。
  - 未翻译章节不再常驻「本章还没翻译」横幅；只在翻译中/失败/预译队列时显示。
  - 夜间正文调暗为 `#BDBAB2`，并加 `contrastRatio` 回归断言（正文 ≥7:1）。
  - 新增 `ReaderThemeTest`、`ReaderBannerTest`。
- 1.2.1（versionCode 42）：
  - 8 套深色主题的 `onSurfaceVariant` 降亮到 7–10:1，`surfaceVariant` 同步加深，
    保持标签文字 ≥4.5:1。
  - 深色容器混合 0.30 → 0.24，抽 `DARK_CONTAINER_MIX` / `LIGHT_CONTAINER_MIX`。
  - 书架 `ContinueCard`、`BookRow` 与任务卡统一 `surfaceContainerLow` +
    `outlineVariant` 0.6 alpha 描边。
  - 新增 `ThemeContrastTest`。
- 1.2.2（versionCode 43）：
  - 单击正文切换沉浸；查询模式点词优先，横向滑动只翻页。
  - 底栏 2dp 本章进度线；书架「继续阅读」卡补进度线。
  - 首次进入沉浸 3 秒提示退出方式。
  - 新增 `ReaderProgressTest`（翻页/滚动/空章/越界/书架）。
- 1.3.0（versionCode 44）：
  - 本地导入按 SHA-256 去重（`books.import_hash` 唯一索引，DB v4 + `MIGRATION_3_4`）；
    重复导入提示「已在书架」，已移出的书会恢复。
  - 书架排序：标题 / 最近阅读 / 最近添加，`SettingsStore.librarySort` 持久化。
  - 新增 `LibrarySort` / `sortLibrary(...)` 与 `LibrarySortTest`。
- 1.3.1（versionCode 45）：
  - 单段重译 sidecar 写入 `translationConfigHash/modelProvider/modelId/promptVersion`。
  - 新增 `CostEstimator`，阅读器「翻译本章」与批量确认显示费用区间。
  - 队列 `TargetResult(success, retryable)`，可重试失败每章自动再试一次。
  - 任务页上限 100 → 300。
- 1.3.2（versionCode 46）：
  - 「已移出」视图可删除本地数据（二次确认，列出删除范围）。
  - `ContentStore.deleteBook` + DAO 级联删除；删除前停 WorkManager/翻译/预译。
  - `LibraryViewModel.messages` 驱动 Snackbar。
- 1.4.0（versionCode 47）：
  - 数据库 v5 新增 `bookmarks`（book/chapter/paragraph 主键 + preview + createdAt）。
  - 阅读器菜单「添加书签 / 书签列表」；同章跳转写进度并定位，跨章到章首。
  - 新增 `BookmarkSheet` 与 `relativeTime(...)`。
- 1.4.1（versionCode 48）：
  - 阅读器「搜索本书」：`findHits` + `BookSearchService` 逐章扫描。
  - 结果含章节、上下文、关键词高亮；同章 `jumpToAnchor`，跨章到章首。
  - 每章 3 条、总数 30，输入 300ms 防抖，关闭即取消。
- 1.4.2（versionCode 49）：
  - 阅读器「排版」BottomSheet：字号/行距/边距/段距；恢复默认。
  - 翻页模式底栏可拖进度（2dp 轨道 + 8dp thumb），拖动显示页码。
  - 分页前捕获锚点，调整排版尽量不丢位置。
- 1.5.0（versionCode 50）：
  - 沉浸隐藏系统栏与导航栏，`onDispose` 恢复；底部 12dp 间距。
  - 模式行只留语言/朗读；滚动切换进菜单。
  - 菜单移除字号 ±（排版 Sheet 统一调整）。
- 1.5.1（versionCode 51）：
  - 术语表搜索（原文/译名/别名）、条数统计、空态区分。
  - 同名原文覆盖提示；删除术语二次确认（说明过期影响）。
  - 新增 `filterGlossary` 纯函数与 `GlossaryFilterTest`。
- 1.5.2（versionCode 52）：
  - 书架筛选：书架下拉（全部/在读/想读/读完）+ 收藏 + 已移出 + 排序。
  - 阅读器「更多」改为 `ReaderMenuSheet`（70% 高、可滚动、分组完整）。
- 1.6.0（versionCode 53）：
  - 修复滚动模式进度存行号导致的跨模式错位；统一 `progress_block` 为段号。
  - 滚动书签/翻译锚点改用当前段；滚动列表响应跳转。
  - 新增 `ReaderScrollMapping` 与测试。
- 1.6.1（versionCode 54）：
  - `load()` 取消旧请求并 `ensureActive`，修复快速切模式错乱。
  - `PendingReaderJump` 支持跨章书签/搜索定位到段落。
  - 书签提示改 `collectLatest`，不再排队。
- 1.6.2（versionCode 55）：
  - 进度写入改为 `UNDISPATCHED + NonCancellable`，退出不丢最后一页。
  - `applyShelfFilter` 一次 copy，书架下拉不再三连更新。
  - 书名翻译 `Mutex.tryLock` + 进程内只请求一次。
- 1.7.0（versionCode 56）：
  - 翻译异常兜底为 `failed`，不再永久停留「翻译中」。
  - 重译本段按字符区间替换，保留原文分隔符与空行。
  - 单段重译尊重 `retryable`，不可重试错误立即失败。
- 1.7.1（versionCode 57）：
  - 手动翻译优先于自动预译；自动计划在手动队列清空后继续。
  - 重复任务归为跳过，不计完成/失败。
  - 暂停立即取消当前请求，已缓存段落保留。
- 1.7.2（versionCode 58）：
  - 术语版本从综合 revision 拆出，摘要/人物变化不再误报过期。
  - sidecar 记录翻译时实际使用的术语 hash；完成后不再追平术语字段。
  - 元数据翻译在源简介非空时要求译文简介也非空。
- 1.8.0（versionCode 59）：
  - `mergeBook` 现有非空优先，重复导入不退化书名/标签。
  - `mergeReadState` 按 `updated_at` 取新，收藏并集，hidden 保留。
  - `missingChapters` 只补缺失章节，保留标题与 token 统计。
- 1.8.1（versionCode 60）：
  - 单段重译保留整章的配置/术语版本，过期提示不被掩盖。
  - `stripHtml` 移除 `<rt>/<rp>` 注音，EPUB 正文更干净。
  - 备份导出跳过 `.bak-*` 与 `cache` 路径。
- 1.8.2（versionCode 61）：
  - `currentAnchor()` 滚动模式优先，书签/切语言不跳回旧页。
  - `setReaderMode` 双向行/段映射，跨模式位置一致。
  - 备份写入 `import_hash`，恢复后本地导入去重仍有效。
- 1.8.3（versionCode 62）：
  - 「重试全部失败」从 DAO 取全部任务，不受筛选影响。
  - 旧搜索翻译不关闭新搜索加载；清空搜索递增 token。
  - 世界线重新生成失败时恢复旧知识。
- 1.8.4（versionCode 63）：
  - `runCatchingCancellable` 让取消透传；替换 6 个模块的挂起调用。
  - `KnowledgeExtractionService` 显式重抛取消。
  - 取消后不再写摘要、人物、知识或卡片缓存。
- 1.9.0（versionCode 64）：
  - 统一中文排版：20sp 标题、16/26 正文、13 辅助、12 标签。
  - 圆角收敛为 4/8/12/16/20；卡片 12、封面 8、标签 6、Sheet 20。
  - 列表卡片描边 0.6 → 0.35，设置分组 0.5。
- 1.9.1（versionCode 65）：
  - 书架去卡片：细分隔线、2dp 进度、封面 48×72。
  - 推荐/结果封面统一 2:3；结果标签 2 个 + `+N`。
  - 设置分组改为标题 + 行，不再是大描边卡片。
- 1.9.2（versionCode 66）：
  - 夜间纸色 `#171614` / 正文 `#B8B3A8`，降低夜间对比。
  - 纸白暖化、护眼降饱和；警告条从纸色派生。
  - 阅读器 9 个 Sheet 顶角统一 20dp。
- 1.9.3（versionCode 67）：
  - 备份无状态文件时保留本机进度；重复导入幂等。
  - 导出失败/取消删除新建 URI，不留半成品。
  - 外部取消翻译后阅读器状态复位；旧任务清理完成前拒绝新注册。
  - EPUB 按 ZIP 头识别；spine 支持单双引号；下载取消穿透。
- 1.9.4（versionCode 68）：
  - 备份章节元数据，恢复后目录完整、本地书标题保留。
  - 文件写入数据库现有 storageDir，避免目录分叉。
  - 失败重试回到原操作；设置页跟随 store；空态与预览错误修正。
  - 目录选章替换旧 reader，返回栈不再残留。
- 1.9.5（versionCode 69）：
  - 非连续章节号按真实 idx 打开，进度不再回退。
  - 完整译文不被部分重译降级；润色后翻译缓存失效。
  - 同 hash/source/slug 备份合并到现有书；旧备份按话数补章节。
  - 清除筛选保留已移出；预览错误不串书。
- 1.9.6（versionCode 70）：
  - 打开在线书目录自动拉取源站，只追加缺失章节，不删不改不重排。
  - 源站少章时本地保持原长度；新增章节按需下载，不自动耗额度。
  - 任务中心显示翻译失败原因与段落进度；partial 保护不再卡在「正在翻译」。
  - 人物名改为链接语义；目录/发现弹层顶角统一 20dp。
- 1.10.0（versionCode 71）：
  - 修复 Snackbar 被提前消费、翻页单击沉浸、稀疏章节上一章/下一章。
  - 翻译保留真实失败原因；润色/单段重译/端点异常不再卡在「正在翻译」；
    删除书后不写孤儿文件；中断任务重启带回原因。
  - 队列暂停/恢复不丢目标、跳过不丢目标；元数据卡片并发去重；摘要随源刷新。
  - TTS 分块朗读；进度条与作者名 44dp；底栏两行信息层级；作者/状态降低主色噪声。
  - 共享 OkHttp、共享连接池；文件 IO/标签计算移出主线程；Base URL 输入不重复解密。
  - 备份导入只升级章节状态；本地导入失败清理文件；无 DB schema 变更。

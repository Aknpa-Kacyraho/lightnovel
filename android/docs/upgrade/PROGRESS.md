# Android 升级进度

> 基线：`main` Android-only。升级分四批：
> 1.0.4–1.1.1 可用性；1.2.0–1.2.2 视觉疲劳；1.3.0–1.3.2 翻译与书库；
> 1.4.0–1.4.2 阅读功能（书签、书内搜索、排版与跳页）。

## 轮次总览

| 轮次 | 版本 | 主题 | 指南 | 自检 | 发布 |
| --- | --- | --- | --- | --- | --- |
| Round 1 | 1.0.4（38） | 误触可撤销、阅读器无障碍、lint 清理 | ✅ | ✅ | ✅ [v1.0.4](https://github.com/Aknpa-Kacyraho/lightnovel/releases/tag/v1.0.4) |
| Round 2 | 1.1.0（39） | 空态主次、设置深链、菜单分组 | ✅ | ✅ | ✅ [v1.1.0](https://github.com/Aknpa-Kacyraho/lightnovel/releases/tag/v1.1.0) |
| Round 3 | 1.1.1（40） | 横屏限宽、大字体换行、翻译字数、长章节提示 | ✅ | ✅ | ✅ [v1.1.1](https://github.com/Aknpa-Kacyraho/lightnovel/releases/tag/v1.1.1) |
| Round 4 | 1.2.0（41） | 纸色跟随系统、未翻译横幅降噪、夜间调光 | ✅ | ✅ | ✅ [v1.2.0](https://github.com/Aknpa-Kacyraho/lightnovel/releases/tag/v1.2.0) |
| Round 5 | 1.2.1（42） | 深色次要文字降亮、标签降饱和、卡片去亮框 | ✅ | ✅ | ✅ [v1.2.1](https://github.com/Aknpa-Kacyraho/lightnovel/releases/tag/v1.2.1) |
| Round 6 | 1.2.2（43） | 单击正文沉浸、底栏进度线、继续阅读进度 | ✅ | ✅ | ✅ [v1.2.2](https://github.com/Aknpa-Kacyraho/lightnovel/releases/tag/v1.2.2) |
| Round 7 | 1.3.0（44） | 本地导入去重、书架排序、数据库 v4 | ✅ | ✅ | ✅ [v1.3.0](https://github.com/Aknpa-Kacyraho/lightnovel/releases/tag/v1.3.0) |
| Round 8 | 1.3.1（45） | 单段重译指纹、费用预估、队列重试 | ✅ | ✅ | ✅ [v1.3.1](https://github.com/Aknpa-Kacyraho/lightnovel/releases/tag/v1.3.1) |
| Round 9 | 1.3.2（46） | 已移出书彻底删除、删除前停后台 | ✅ | ✅ | ✅ [v1.3.2](https://github.com/Aknpa-Kacyraho/lightnovel/releases/tag/v1.3.2) |
| Round 10 | 1.4.0（47） | 阅读书签：添加、列表、同章定位 | ✅ | ✅ | ✅ [v1.4.0](https://github.com/Aknpa-Kacyraho/lightnovel/releases/tag/v1.4.0) |
| Round 11 | 1.4.1（48） | 书内搜索：逐章扫描、上下文、跳转 | ✅ | ✅ | ✅ [v1.4.1](https://github.com/Aknpa-Kacyraho/lightnovel/releases/tag/v1.4.1) |
| Round 12 | 1.4.2（49） | 排版 Sheet、可拖进度 | ✅ | ✅ | ✅ [v1.4.2](https://github.com/Aknpa-Kacyraho/lightnovel/releases/tag/v1.4.2) |
| Round 13 | 1.5.0（50） | 真沉浸、模式行精简、菜单去重 | ✅ | ✅ | ✅ [v1.5.0](https://github.com/Aknpa-Kacyraho/lightnovel/releases/tag/v1.5.0) |
| Round 14 | 1.5.1（51） | 术语表搜索、覆盖提示、删除确认 | ✅ | ✅ | ✅ [v1.5.1](https://github.com/Aknpa-Kacyraho/lightnovel/releases/tag/v1.5.1) |
| Round 15 | 1.5.2（52） | 书架筛选折叠、阅读器菜单 Sheet | ✅ | ✅ | ✅ [v1.5.2](https://github.com/Aknpa-Kacyraho/lightnovel/releases/tag/v1.5.2) |
| Round 16 | 1.6.0（53） | 行/段位置统一、滚动书签与跳转 | ✅ | ✅ | ✅ [v1.6.0](https://github.com/Aknpa-Kacyraho/lightnovel/releases/tag/v1.6.0) |
| Round 17 | 1.6.1（54） | 加载竞态、跨章定位、提示替换 | ✅ | ✅ | ✅ [v1.6.1](https://github.com/Aknpa-Kacyraho/lightnovel/releases/tag/v1.6.1) |
| Round 18 | 1.6.2（55） | 进度抗取消、筛选合并、标题去重 | ✅ | ✅ | ✅ [v1.6.2](https://github.com/Aknpa-Kacyraho/lightnovel/releases/tag/v1.6.2) |
| Round 19 | 1.7.0（56） | 翻译异常出口、重译本段布局、重试策略 | ✅ | ✅ | ✅ [v1.7.0](https://github.com/Aknpa-Kacyraho/lightnovel/releases/tag/v1.7.0) |
| Round 20 | 1.7.1（57） | 手动优先、跳过统计、暂停立即生效 | ✅ | ✅ | ✅ [v1.7.1](https://github.com/Aknpa-Kacyraho/lightnovel/releases/tag/v1.7.1) |
| Round 21 | 1.7.2（58） | 术语过期检测、sidecar 记录、简介补翻 | ✅ | ✅ | ✅ [v1.7.2](https://github.com/Aknpa-Kacyraho/lightnovel/releases/tag/v1.7.2) |
| Round 22 | 1.8.0（59） | 备份导入合并、进度保护、章节只补缺失 | ✅ | ✅ | ⏳ |
| Round 23 | 1.8.1（60） | 单段重译版本、EPUB 注音、备份路径 | ✅ | ✅ | ⏳ |
| Round 24 | 1.8.2（61） | 滚动锚点、模式切换、导入哈希备份 | ✅ | ✅ | ⏳ |
| Round 25 | 1.8.3（62） | 批量重试范围、搜索加载、世界线回滚 | ✅ | ✅ | ✅ [v1.8.3](https://github.com/Aknpa-Kacyraho/lightnovel/releases/tag/v1.8.3) |
| Round 26 | 1.8.4（63） | 取消透传、挂起调用、知识清理 | ✅ | ✅ | ✅ [v1.8.4](https://github.com/Aknpa-Kacyraho/lightnovel/releases/tag/v1.8.4) |
| Round 27 | 1.9.0（64） | 中文排版、五档圆角、描边减淡 | ✅ | ✅ | ✅ [v1.9.0](https://github.com/Aknpa-Kacyraho/lightnovel/releases/tag/v1.9.0) |
| Round 28 | 1.9.1（65） | 书架书单、封面比例、设置分组 | ✅ | ✅ | ✅ [v1.9.1](https://github.com/Aknpa-Kacyraho/lightnovel/releases/tag/v1.9.1) |
| Round 29 | 1.9.2（66） | 纸色、夜间对比、警告条、Sheet 圆角 | ✅ | ✅ | ✅ [v1.9.2](https://github.com/Aknpa-Kacyraho/lightnovel/releases/tag/v1.9.2) |
| Round 30 | 1.9.3（67） | 导入恢复、书签备份、崩溃与取消语义 | ✅ | ✅ | ✅ [v1.9.3](https://github.com/Aknpa-Kacyraho/lightnovel/releases/tag/v1.9.3) |
| Round 31 | 1.9.4（68） | 章节元数据、目录一致性、重试与状态同步 | ✅ | ✅ | ✅ [v1.9.4](https://github.com/Aknpa-Kacyraho/lightnovel/releases/tag/v1.9.4) |
| Round 32 | 1.9.5（69） | 进度锚点、译文保护、身份合并、旧备份目录 | ✅ | ✅ | ✅ [v1.9.5](https://github.com/Aknpa-Kacyraho/lightnovel/releases/tag/v1.9.5) |
| Round 33 | 1.9.6（70） | 目录同步、失败原因、任务进度、链接语义 | ✅ | ✅ | ✅ [v1.9.6](https://github.com/Aknpa-Kacyraho/lightnovel/releases/tag/v1.9.6) |
| Round 34 | 1.10.0（71） | 全面自检：Snackbar、沉浸点击、稀疏章节、翻译状态与主线程 IO | ✅ | ✅ | ✅ [v1.10.0](https://github.com/Aknpa-Kacyraho/lightnovel/releases/tag/v1.10.0) |

## 约束

- `main` 只维护 Android App，不重新引入 `lightnovel/`、Python 服务或 Web。
- 每个版本使用新的 `versionCode` / `versionName`；不改写既有 Release。
- 面向用户文案使用简体中文；触控目标 ≥44dp；深浅色与 8 套主题都不写死颜色。
- 用户资产（书籍、译文、术语、世界线、进度、备份）不因升级丢失。
- 每轮验证：

```powershell
cd android
.\gradlew.bat --no-daemon :app:testDebugUnitTest :app:lintDebug :app:assembleDebug
```

## 历史摘要（Round 1–9）

- 1.0.4：任务忽略可撤销、阅读器页码语义、lint 三件套。
- 1.1.0：空态两条路径、备份提醒直达数据分组、菜单四组。
- 1.1.1：横屏 680dp、FlowRow、翻译字数、长章节提示。
- 1.2.0：纸色跟随系统、未翻译横幅降噪、夜间正文 `#BDBAB2`。
- 1.2.1：8 套深色 `onSurfaceVariant` 7–10:1、卡片去亮框。
- 1.2.2：单击正文沉浸、阅读进度线。
- 1.3.0：本地导入 SHA-256 去重（DB v4）、书架排序。
- 1.3.1：单段重译指纹、费用预估、队列重试。
- 1.3.2：已移出书删除本地数据（DB 级联 + 文件清理）。

## Round 10（已发布）

- 指南：`round-10/`；自检：`round-10/SELF-REVIEW.md`
- 版本：1.4.0 / 47
- 变更：
  - 数据库 v5 `bookmarks`（book/chapter/paragraph 主键 + preview + createdAt）。
  - 阅读器菜单「添加书签 / 书签列表」；同章跳转写进度并定位，跨章到章首。
  - 新增 `BookmarkSheet`、`relativeTime(...)`；删除书时级联删除书签。
- 验证：249 tests / 0 failures / 1 skipped；lint 0 errors / 22 warnings。

## Round 11（已发布）

- 指南：`round-11/`；自检：`round-11/SELF-REVIEW.md`
- 版本：1.4.1 / 48
- 变更：
  - 阅读器「搜索本书」：`findHits` + `BookSearchService` 逐章扫描。
  - 结果含章节、上下文、关键词高亮；同章 `jumpToAnchor`，跨章到章首。
  - 每章 3 条、总数 30，输入 300ms 防抖，关闭即取消。
- 验证：255 tests / 0 failures / 1 skipped；lint 0 errors / 22 warnings。

## Round 12（已发布）

- 指南：`round-12/`；自检：`round-12/SELF-REVIEW.md`
- 版本：1.4.2 / 49
- 变更：
  - 阅读器「排版」BottomSheet：字号/行距/边距/段距；恢复默认。
  - 翻页模式底栏可拖进度（2dp 轨道 + 8dp thumb），拖动显示页码。
  - 分页前捕获锚点，调整排版尽量不丢位置。
- 验证：258 tests / 0 failures / 1 skipped；lint 0 errors / 22 warnings。

## Round 13（已发布）

- 指南：`round-13/`；自检：`round-13/SELF-REVIEW.md`
- 版本：1.5.0 / 50
- 变更：
  - 沉浸隐藏系统栏/导航栏，`onDispose` 恢复；底部 12dp 间距。
  - 模式行只留语言/朗读；滚动切换进菜单。
  - 菜单移除字号 ±（排版 Sheet 统一调整）。
- 验证：258 tests / 0 failures / 1 skipped；lint 0 errors / 22 warnings。

## Round 14（已发布）

- 指南：`round-14/`；自检：`round-14/SELF-REVIEW.md`
- 版本：1.5.1 / 51
- 变更：
  - 术语表搜索（原文/译名/别名）、条数统计、空态区分。
  - 同名原文覆盖提示；删除术语二次确认（说明过期影响）。
  - 新增 `filterGlossary` 纯函数与 `GlossaryFilterTest`。
- 验证：264 tests / 0 failures / 1 skipped；lint 0 errors / 22 warnings。

## Round 15（已发布）

- 指南：`round-15/`；自检：`round-15/SELF-REVIEW.md`
- 版本：1.5.2 / 52
- 变更：
  - 书架筛选：书架下拉（全部/在读/想读/读完）+ 收藏 + 已移出 + 排序。
  - 阅读器「更多」改为 `ReaderMenuSheet`（70% 高、可滚动、分组完整）。
- 验证：264 tests / 0 failures / 1 skipped；lint 0 errors / 22 warnings。


## Round 16（已发布）

- 指南：`round-16/`；自检：`round-16/SELF-REVIEW.md`
- 版本：1.6.0 / 53
- 变更：
  - 滚动模式进度保存段号；恢复时换算起始行号。
  - 滚动书签/翻译锚点用当前段；滚动列表响应跳转。
  - 新增 `ReaderScrollMapping` 与测试。
- 验证：270 tests / 0 failures / 1 skipped；lint 0 errors / 22 warnings。

## Round 17（已发布）

- 指南：`round-17/`；自检：`round-17/SELF-REVIEW.md`
- 版本：1.6.1 / 54
- 变更：
  - `load()` 取消旧请求并 `ensureActive`。
  - `PendingReaderJump` 跨章定位到段落。
  - 书签提示改 `collectLatest`。
- 验证：274 tests / 0 failures / 1 skipped；lint 0 errors / 22 warnings。

## Round 18（已发布）

- 指南：`round-18/`；自检：`round-18/SELF-REVIEW.md`
- 版本：1.6.2 / 55
- 变更：
  - 进度写入改为 `UNDISPATCHED + NonCancellable`，退出不丢最后一页。
  - `applyShelfFilter` 一次 copy，书架下拉不再三连更新。
  - 书名翻译 `Mutex.tryLock` + 进程内只请求一次。
- 验证：274 tests / 0 failures / 1 skipped；lint 0 errors / 22 warnings。

## Round 19（已发布）

- 指南：`round-19/`；自检：`round-19/SELF-REVIEW.md`
- 版本：1.7.0 / 56
- 变更：
  - 翻译异常兜底为 `failed`，不再永久停留「翻译中」。
  - 重译本段按字符区间替换，保留原分隔符与空行。
  - 单段重译尊重 `retryable`，不可重试错误立即失败。
- 验证：277 tests / 0 failures / 1 skipped；lint 0 errors / 22 warnings。

## Round 20（已发布）

- 指南：`round-20/`；自检：`round-20/SELF-REVIEW.md`
- 版本：1.7.1 / 57
- 变更：
  - 手动翻译优先于自动预译。
  - 重复任务归为跳过，不计完成/失败。
  - 暂停立即取消当前请求。
- 验证：284 tests / 0 failures / 1 skipped；lint 0 errors / 22 warnings。

## Round 21（已发布）

- 指南：`round-21/`；自检：`round-21/SELF-REVIEW.md`
- 版本：1.7.2 / 58
- 变更：
  - 纯术语 `glossaryRevision`，摘要/人物变化不再误报过期。
  - sidecar 记录 `glossary_hash`；翻译完成不覆盖术语字段。
  - 元数据翻译在源简介非空时要求译文简介非空。
- 验证：见 `round-21/SELF-REVIEW.md`。

## Round 22（进行中）

- 指南：`round-22/`
- 版本：1.8.0 / 59
- 范围：重复导入备份时保护书名/标签、阅读进度与章节元数据。

## Round 23（进行中）

- 指南：`round-23/`
- 版本：1.8.1 / 60
- 范围：单段重译不掩盖过期、EPUB 注音清理、备份路径过滤。

## Round 24（进行中）

- 指南：`round-24/`
- 版本：1.8.2 / 61
- 范围：滚动锚点、跨模式坐标、备份导入哈希。

## Round 25（进行中）

- 指南：`round-25/`
- 版本：1.8.3 / 62
- 范围：批量重试范围、搜索加载状态、世界线保存失败回滚。

## Round 26（已发布）

- 指南：`round-26/`；自检：`round-26/SELF-REVIEW.md`
- 版本：1.8.4 / 63
- 变更：
  - `runCatchingCancellable` 让取消透传，替换 6 个模块的挂起模型调用。
  - `KnowledgeExtractionService` 显式重抛取消。
  - 取消后不再写摘要、人物、知识或卡片缓存。
- 验证：313 tests / 0 failures / 1 skipped；lint 0 errors / 22 warnings。

## Round 27（已发布）

- 指南：`round-27/`；自检：`round-27/SELF-REVIEW.md`
- 版本：1.9.0 / 64
- 变更：
  - `LnTypography`：20sp 标题、16/26 正文、13 辅助、12 标签。
  - `LnShapes`：4/8/12/16/20；卡片 12、封面 8、标签 6、Sheet 20。
  - 列表描边 0.6 → 0.35，设置分组 0.5。
- 验证：316 tests / 0 failures / 1 skipped；lint 0 errors / 22 warnings。

## Round 28（已发布）

- 指南：`round-28/`；自检：`round-28/SELF-REVIEW.md`
- 版本：1.9.1 / 65
- 变更：
  - 书架去卡片，细分隔线，2dp 进度线，封面 48×72。
  - 推荐/结果封面统一 2:3，标签 2 个 + `+N`。
  - 设置分组改为标题 + 行，不再是大描边卡片。
- 验证：316 tests / 0 failures / 1 skipped；lint 0 errors / 22 warnings。

## Round 29（已发布）

- 指南：`round-29/`；自检：`round-29/SELF-REVIEW.md`
- 版本：1.9.2 / 66
- 变更：
  - 夜间 `#171614` / 正文 `#B8B3A8`；纸白/护眼/米黄重定。
  - `StaleBanner` 从纸色派生，不再硬编码亮橙。
  - 阅读器 9 个 Sheet 顶角 20dp。
- 验证：316 tests / 0 failures / 1 skipped；lint 0 errors / 22 warnings。

## Round 30（已发布）

- 指南：`round-30/`；自检：`round-30/SELF-REVIEW.md`
- 版本：1.9.3 / 67
- 变更：
  - 导入无状态文件时保留本机进度；书签随备份恢复；未下载的书不再消失。
  - 坏 sidecar 只报错不崩溃；`partial` 章节真正重试；滚动定位与段落对齐。
  - 导出失败删除目标；取消透传；队列与注册竞态修复；合并复制原子化。
- 验证：325 tests / 0 failures / 1 skipped；lint 0 errors / 22 warnings。

## Round 31（已发布）

- 指南：`round-31/`
- 版本：1.9.4 / 68
- 范围：章节元数据备份、storageDir 一致性、原操作重试、设置同步、空态/预览/返回栈。

## Round 32（已发布）

- 指南：`round-32/`；自检：`round-32/SELF-REVIEW.md`
- 版本：1.9.5 / 69
- 变更：
  - 非连续章节号按真实 idx 打开；完整译文不被 partial 重译降级。
  - 导入按 import_hash/source/slug 合并到现有书；旧备份按 episodes 补章节。
  - 润色/单段后缓存失效；清除筛选保留已移出；预览错误不串书。
- 验证：334 tests / 0 failures / 1 skipped；lint 0 errors / 22 warnings。

## Round 33（已发布）

- 指南：`round-33/`；自检：`round-33/SELF-REVIEW.md`
- 版本：1.9.6 / 70
- 变更：
  - 在线书打开目录自动同步源站，只补齐缺失 idx；手动「同步目录」入口。
  - 源站少章不缩短本地；已下载章节、进度、译文、书签不动。
  - 翻译失败原因写入 `chapters.last_error`，任务卡显示并可跨重启保留。
  - 任务中心显示章内段落进度；队列最后错误可见。
  - partial 保护触发时正确结束「正在翻译」，不再永久卡住。
  - 人物名改为 LinkAnnotation 链接语义；目录/发现弹层 20dp。
- 验证：364 tests / 0 failures / 1 skipped；lint 0 errors / 离线 16 warnings（联网基线 22）；DB v6。

## Round 34（已发布）

- 指南：`round-34/`；自检：`round-34/SELF-REVIEW.md`；审美讨论：`round-34/gpt-aesthetic-*`
- 版本：1.10.0 / 71（无 DB schema 变更，保持 v6）
- 范围：全面自检：反馈与沉浸、稀疏章节导航、TTS 分块、翻译错误/取消/队列、
  主线程 IO、备份与导入恢复、元数据并发与偏好输入。
- 变更：
  - Snackbar 先展示后消费；发现页「查看」可打开新书。
  - 翻页单击沉浸恢复；底部进度条与作者名 44dp；底栏两行信息层级，类型移到顶部。
  - 稀疏章节按真实邻章跳转；底栏显示「第 x 章 · 共 y 章」。
  - 翻译保留真实失败原因；异常不再卡在翻译中；删书后不写孤儿文件；重启中断带原因。
  - 队列暂停/恢复不丢目标、跳过目标重入队；卡片并发翻译只请求一次；摘要随源刷新。
  - 共享 OkHttpClient；文件 IO/标签计算移出主线程；Base URL 输入不重复解密 Keystore。
  - 备份导入只升级章节状态并补路径；本地导入失败清理目录；SafStager 清理半成品。
- 验证：364 tests / 0 failures / 1 skipped；lint 0 errors / 离线 16 warnings；签名 APK 11,471,452 字节，
  SHA-256 `8749a99f077aa40d86c47a7e7e8d4be3a6a2a3af176e5f98bcdb4b3419c82707`。

## Bug 审计（1.9.x，2026-11-22）

四轮 bug 修复（1.9.3–1.9.6）后复查：

- 数据恢复：书、阅读状态、书签、章节元数据、未下载书、同文件不同 id、
  旧备份无章节元数据，均有对应修复与测试。
- 翻译：partial 不再覆盖 complete；外部取消复位；队列不误计完成；
  注册竞态、缓存回滚已修。
- 翻译任务：失败原因持久化；partial 保护触发后不再永久停在「正在翻译」。
- 目录：源站新增章节按位置补齐，本地已有行与进度不变。
- 阅读器：非连续 idx、滚动行号/段号、目录返回栈、设置同步已修。
- 导出：失败/取消删除新建 URI；合并复制原子化。

剩余为 P2/P3，不再影响核心数据：

- 源站中间插入/重排/下架导致的 idx 漂移不处理；只保证末尾追加正确。
- 本地旧备份的章节标题无法恢复（备份本身没有该字段）。
- `data/chapters.json` 上限 8MB；超大书库忽略该文件。
- 部分 SAF provider 不支持删除；旧 storageDir 的历史文件不迁移。
- 无 `adb`：真机恢复、TalkBack、截图验证未执行。

结论：未发现新的 P0/P1 可复现 bug；Round 33 额外修复了 partial 保护卡住
「正在翻译」的 P1 状态泄漏。

## 视觉审计（1.9.x，2026-11-21）

三轮视觉升级后复查：

- 硬编码颜色只剩 `StaleBanner` 的 warning（从纸色派生，有意固定）。
- 硬编码圆角只剩标签 6dp、主题预览色块 6dp、阅读器 Sheet 20dp
  （与 `LnShapes.extraLarge` 同值）；业务页面不再有 9/10/14/16 混用。
- 书架、发现、设置均已完成信息层级调整；书架无卡片，设置无描边卡片海。
- 四套纸色 / 8 套主题的对比度测试通过；夜间不再纯黑，正文不再纯白。

剩余为设计权衡/P3，不再单独发版：

- 主题选择器的色块 6dp 是预览元素，不做全局 token。
- 最近阅读 `ContinueCard` 保留卡片（它是首页重点入口）。
- 无 `adb`：真机截图、8 套主题 × 4 套纸色目测未执行。

结论：没有发现新的突兀视觉设计，视觉线收敛。

## 审计结论（2026-11-21）

无已知 P0/P1/P2 可复现 bug。本批 5 轮（1.8.0–1.8.4）已修：

- 备份导入覆盖书名/进度/章节/文件（R22）。
- 单段重译版本、EPUB 注音、备份路径（R23）。
- 阅读器滚动锚点、模式切换、导入哈希备份（R24）。
- 批量重试范围、搜索加载、世界线保存回滚（R25）。
- 取消语义：摘要/人物/知识/卡片翻译不再吞取消（R26）。

剩余仅 P3 与设计权衡：

- 下载 worker、本地导入、章节抓取仍用 `runCatching` 包裹挂起调用；
  取消后可能多跑一小段，不影响最终数据。
- 已发出的 OkHttp 同步请求无法中途打断；取消只阻止后续写入。
- 旧备份没有 `import_hash`，恢复后首次重新导入可能重复一次。
- bilingual 模式下源/译行数不同，行↔段映射是近似。
- 备份导出失败可能在目标 URI 留下半成品文件。
- 无 `adb`：真机 UI、TalkBack、截图验证未执行。

- 术语变更后的「影响章节」批量重译入口。
- 导入完成摘要（书 N 本、进度 M 条、译文 K 章）。

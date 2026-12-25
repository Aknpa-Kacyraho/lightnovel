# Round 34 · 统一升级指南（v1.10.0）

> 合并：`01-user.md`、`02-design.md`、`03-engineering.md`。
> 裁决原则：操作反馈必须可见、状态不能卡死、删除不产生幽灵文件、阅读界面安静克制、
> 主线程不做文件 IO。

## 1. 合并结果

| 来源 | 主张 | 裁决 | 理由 |
| --- | --- | --- | --- |
| U1 + E1.1 | Snackbar 被提前清掉 | **采纳，P1** | 先展示后消费 |
| U2 + D4 + E1.2 | 翻页单击沉浸失效 | **采纳，P2** | 放开 onTouchEvent + 测试 |
| U3 + D1 + E1.3 | 稀疏章节上下章跳错 | **采纳，P2** | `chapterNeighbors` 真实邻章 |
| U4 + E2.1/2.2 | 失败原因不具体/异常卡翻译中 | **采纳，P2** | 错误透传 + 异常兜底 |
| U5 + D1/2/3 + E1.5 | 底栏拥挤、作者/徽章抢眼 | **采纳，P2/P3** | 两行层级、主色降噪 |
| U6 + E1.4 | 长章节 TTS 无声/卡住 | **采纳，P2** | 3000 字分块 + 主线程回调 |
| U7 + D4 | 进度条/作者名触控过小 | **采纳，P3** | 44dp 触控，视觉不动 |
| U8 + E2.3 + E3 | 主线程 IO、重复计费、估算残留 | **采纳，P2/P3** | IO 调度 + 并发去重 + 清状态 |
| GPT 审美 P4/P5 | 任务卡重排、设置间距/主题微预览 | **暂缓** | 缺真机截图，留下轮 |

## 2. 实施清单

### 2.1 反馈与阅读交互

- [x] 4 个 `LaunchedEffect` 先 `showSnackbar` 后 `consume*()`。
- [x] `ReaderPageView` 非查询模式也处理触摸；滑动不触发点击。
- [x] `ReaderNavigation` 真实邻章与位置；底栏启用/显示修正。
- [x] 阅读器底栏两行居中；类型移入顶部副标题。
- [x] `ReaderSeekBar` 44dp；作者名/信息行 44dp + `Role.Button`。
- [x] 发现页作者名 `onSurfaceVariant`；任务队列错误改次要色；章节普通状态去徽章。

### 2.2 翻译、队列与元数据

- [x] `ChapterTranslator` 返回真实最后一次失败原因。
- [x] `TranslationService` 客户端构造进入 try；润色/单段重译包装兜底；commit 检查书存在。
- [x] `ReaderViewModel` 三个翻译任务异常兜底；`extractCurrentChapter` 异常/取消兜底。
- [x] `TranslationCalibrator` 重抛 `CancellationException`。
- [x] `ReadingTranslationCoordinator` 暂停保留运行目标、跳过重入队、重试回原队列。
- [x] `MetadataTranslationService` 摘要缓存校验 `sourceHash/promptVersion/缺简介`；
      `translateCards` Mutex + IO + 并发测试。
- [x] `DiscoverViewModel` `metadataPending` 计数 + finally；全部挂起 `runCatchingCancellable`。
- [x] `ReaderViewModel.searchBook` 异常/取消/代际保护；`BookSearchService.ensureActive()`。

### 2.3 数据安全与性能

- [x] `addToShelf` episodes 只增不减（Direct + Online）。
- [x] 章节下载按书锁；网络返回后检查书存在再写文件。
- [x] 备份导入已有章节补路径、状态只升不降。
- [x] 本地导入失败清理新书目录；`SafStager.stage` 失败清理半成品。
- [x] `DeepSeekClient` 共享 OkHttpClient 连接池。
- [x] 主线程 IO 迁移：StoryMemory、Worldline、Reader 术语/资料/世界线、
      TaskCenter 取消、元数据标题/摘要/卡片、目录标签计算后台 + 缓存。
- [x] `resetInterruptedTranslations` 写入中断原因；`SettingsViewModel.setBaseUrl` 同 scope 不查 Key。
- [x] 术语估算版本号 + 清空时机（输入/重开/关闭/保存）。

### 2.4 版本与文档

- [x] `versionCode = 71`，`versionName = "1.10.0"`。
- [x] `CHANGELOG.md`、`README.md`、`04-final.md` §8.1、`PROGRESS.md`。
- [x] `round-34/` 文档与 GPT 审美讨论记录。
- [x] tag `v1.10.0` + push + CI artifact + Release `lightnovel-1.10.0-release.apk`。

## 3. 非目标

- 不新增 DB 迁移（保持 v6）。
- 不重做主题/圆角/字体体系，不重构任务卡与设置页布局。
- 不解决知识库/故事记忆跨服务并发合并、失败卡片负缓存、OkHttp 已发请求中断。
- 不处理源站重排 idx 漂移、旧备份 import_hash、8MB `chapters.json` 上限。

## 4. 验收

| 项 | 标准 |
| --- | --- |
| 测试 | 全量 JVM 单测 364 tests / 0 failures / 1 skipped（+16） |
| lint | 0 errors；离线 16 warnings（联网基线 22，无新增代码告警） |
| 构建 | `assembleDebug` 成功，aapt2 核对 versionCode 71 / 1.10.0 |
| AndroidTest | `compileDebugAndroidTestKotlin` 成功 |
| 数据 | DB v6；备份导入、删除 guard、本地导入回滚有测试 |
| 视觉 | 非阅读器 Sheet/圆角不变；无新增硬编码颜色/字号；真机视觉未验证 |
| 发布 | 已推送 tag `v1.10.0`；签名 Release 成功并创建 Release 资产 `lightnovel-1.10.0-release.apk` |

## 5. 回滚

- 代码：纯 Kotlin 改动，无 schema 迁移；回退本轮提交即可，DB v6 可直接沿用。
- 配置：`SharedPreferences`/DataStore 键未变；停止或降级不影响既有数据。
- 发布后不覆盖既有 Release 资产；新版本使用新 `versionCode`。

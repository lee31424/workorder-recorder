# 工单助手 · 离线版 (Work Order Recorder — Offline)

> **本仓库 = 离线版**：Android 单机运行，不需要网络、不需要账号，数据只存在手机上。
>
> **在线版（多端 / 云端同步）**：请移步 → <https://github.com/lee31424/workorder-recorder-online>

完全离线、单机运行的安卓工单工具。从微信群复制/分享一段报修文本 → 自动解析成多条工单 → 人工确认修改 → 保存追踪。

- 仓库：`lee31424/workorder-recorder-offline`
- 包名：`com.heating.repair.offline`（安装标识；代码 namespace 仍为 `com.heating.repair`）
- 版本：1.1.3（versionCode 9，正式版）
- 最低系统：Android 8.0（minSdk 26）
- **零权限**：不申请网络 / 存储 / 通讯录 / 电话权限
- **不做任何备份**（`allowBackup=false`，无备份恢复功能）

---

## 一、快速开始

```bash
cd HeatingRepairAssistant

# 解析器测试（35 条：23 条解析 + 12 条剪贴板判定）
./gradlew :app:testDebugUnitTest

# 打包
./gradlew :app:assembleDebug
# 产物：app/build/outputs/apk/debug/app-debug.apk
```

Android Studio 直接 `Open` 本目录即可（wrapper、SDK 路径、镜像都已配好）。

依赖走阿里云镜像；Gradle 发行版走腾讯云镜像（`gradle/wrapper/gradle-wrapper.properties`）。

---

## 二、功能

| 功能 | 说明 |
|---|---|
| 微信分享导入 | 微信里「分享」文本到本应用，直接进确认页并自动解析 |
| 回到前台读剪贴板 | 每次回到前台读一次；**内容像报修信息且与上次读取不同**才自动弹确认页 |
| 粘贴导入 | 首屏「＋」→ 粘贴或从剪贴板一键读取 |
| 解析确认 | 逐条列出，字段全部可改，低置信高亮，重复检测 |
| 工单列表 | 搜索 + 状态/小区筛选；页签顺序：**未完成 · 已完成 · 全部 · 更早工单** |
| 状态 | 只有 **未完成 / 已完成**，默认未完成；卡片角标可点开直接改 |
| 联系备注 | 有备注时显示在卡片下方 |
| 详情页 | 全字段编辑、状态切换、拨号、操作历史时间线 |
| 左滑删除（二次确认） | 左滑一次只"上膛"（4 秒内有效），再左滑一次才删除，防止误触 |
| 批量删除 | 长按卡片进入多选，顶栏批量删除 |
| 最近删除 | 恢复 / 永久删除 / 批量删除；保留 14 天后自动清理 |
| 更早工单 | 创建超过 4 个月的工单自动归档，不再出现在「全部」里 |
| 小区名单 | 设置 → 小区名单（二级页），可增删 |
| 陌生小区自动入库 | 解析到名单外小区时自动加入名单 |
| 深色模式 | 设置里三选一：跟随系统 / 浅色 / 深色 |
| CSV 导出 | UTF-8 + BOM，Excel 直接打开 |
| 空字段 | 允许为空（解析失败时先存下来，后续补） |

## 三、NAS 同步

多设备同步协议设计见 [docs/sync-protocol.md](docs/sync-protocol.md)：
服务端游标增量、`baseRev` 冲突判定、字段级三方合并、墓碑删除、幂等推送。
客户端 `rev / deviceId / syncState / deletedAt` 字段已就位，接入时不需要改表结构。

---

## 四、技术栈

| 项 | 版本 |
|---|---|
| Kotlin | 2.2.20 |
| AGP / Gradle | 8.9.3 / 8.11.1 |
| compileSdk / targetSdk / minSdk | 36 / 36 / 26 |
| Compose BOM | 2026.06.01（Material 3） |
| Room | 2.8.5（KSP） |
| Navigation Compose | 2.9.8 |
| DataStore | 1.2.1 |

---

## 五、目录结构

```
app/src/main/java/com/heating/repair/
├─ HeatingApp.kt            Application + 依赖容器 AppGraph
├─ MainActivity.kt          入口；ACTION_SEND 分享文本；主题
├─ model/TicketStatus.kt    状态/来源/历史/主题枚举
├─ data/
│  ├─ entity/               TicketEntity、HistoryEntity（含同步预留字段）
│  ├─ dao/                  TicketDao、HistoryDao
│  ├─ db/                   AppDatabase（v2 + MIGRATION_1_2）
│  ├─ repo/                 TicketRepository：唯一写入口
│  └─ settings/             SettingsRepository（DataStore）、ThemeController
├─ parse/                   规范化 / 分段 / 字段抽取 / 置信度
├─ export/                  CsvExporter、SafIo
└─ ui/
   ├─ list/      列表：搜索、四页签、左滑删除、多选、状态角标菜单
   ├─ imports/   粘贴/分享 → 解析 → 确认 → 保存
   ├─ detail/    全字段编辑 + 状态 + 拨号 + 历史
   ├─ settings/  设置 + 小区名单（二级页）
   └─ trash/     最近删除
```

---

## 六、数据模型

`tickets` 除业务字段外预留给 NAS 同步：`rev`（版本号）、`deviceId`、`syncState`、`deletedAt`（软删除）。

`ticket_history` 记录字段级变更（字段名 + 前后值 + 设备 + 时间）。

数据库版本 **2**：
- `1 → 2`：旧状态「已联系」统一并入「未完成」（`MIGRATION_1_2`）

---

## 七、解析器

流水线：规范化 → 分段 → 字段抽取 → 置信度。

支持：
- 三种地址写法：`18号楼1单元102`、`18号楼604`、`3-1-301室`
- 「层-室」房号：`19-01`
- 手机（允许空格/横线）+ 座机；多个号码进 `phone2`
- 姓名在电话前 / 电话后 / 带「女士」后缀 / 紧贴电话无分隔
- 小区简称与错别字别名：`翰辰府 → 汇成翰辰府`、`龙慧春天 → 龙惠春天`
- 名单外小区按后缀通用识别（小区/家园/花园/家属区/苑/府/城/春天）
- 描述不会被整行丢弃

---

## 八、测试

- `app/src/test/java/com/heating/repair/parse/TicketParserTest.kt` — 23 条解析用例，其中 17 条为现场真实消息（已脱敏）
- `app/src/test/java/com/heating/repair/ui/nav/ClipboardImportTest.kt` — 12 条剪贴板判定用例（格式识别 + 去重）

---

## 九、已知限制

- 同一行塞两户人家的信息只切一条（需人工改）
- 语音转文字 / 方言描述靠人工
- 无电话工单可保存，标低置信
- 更早工单的判定依据是「创建时间 > 4 个月」

## 版本约定

每次需求变更都递增版本号：改 `app/build.gradle.kts` 里的 `versionCode` 与 `versionName`，
「关于」页通过 `BuildConfig.VERSION_NAME` 自动显示，不再手写。

| 版本 | versionCode | 内容 |
|---|---|---|
| 1.1.3 | 9 | 包名改为 `com.heating.repair.offline`，与联网版彻底区分（可与旧包共存，但旧包数据不会自动迁移） |
| 1.1.2 | 8 | 首页默认页签由「全部」改为「未完成」；忽略 .kotlin 构建产物 |
| 1.1.1 | 7 | 仓库更名为 offline；README 增加在线版入口 |
| 1.1.0 | 6 | 正式版：最近删除支持批量删除；回收站 14 天自动清理 |
| 1.0.5 | 5 | 移除开屏页；剪贴板改为每次回前台预读（格式判断 + 与上次比对）；版本号改为自动读取 |
| 1.0.0 | 1 | 首个完整版本：离线工单、微信解析、状态/多选/最近删除/更早工单、深色模式、CSV 导出 |

---

## 相关仓库

| 仓库 | 说明 |
|---|---|
| [workorder-recorder-offline](https://github.com/lee31424/workorder-recorder-offline) | **本仓库**：离线版，Android 单机，数据只存本地 |
| [workorder-recorder-online](https://github.com/lee31424/workorder-recorder-online) | 在线版，多端 / 云端同步 |
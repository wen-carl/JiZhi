# JiZhi 数据层

**目录**: `core/data/src/main/kotlin/com/jizhi/core/data/`

## OVERVIEW

数据层负责本地存储（Room）、远程 API 调用（Retrofit）、设置持久化（DataStore）、
配色派生（HCT）与依赖注入（Hilt）。所有存储细节止步于此 —— 上层只认 `core:model` 的领域模型。

## 代码结构

```
core/data/src/main/kotlin/com/jizhi/core/data/
├── DataConstants.kt      # API 基础地址
├── db/           # Room
│   ├── SentenceEntity.kt      # 实体（列表字段以 JSON 落库）
│   ├── SentenceDao.kt         # DAO
│   ├── JiZhiDatabase.kt       # 数据库（version 2，显式迁移）
│   ├── Migrations.kt          # v1 → v2 迁移
│   ├── Converters.kt          # List<String> ↔ JSON
│   └── SentenceMappers.kt     # 实体 ↔ 领域模型
├── prefs/        # DataStore
│   ├── DataStoreManager.kt    # 全部读写入口
│   ├── WidgetPreferences.kt   # 用户设置（接口）
│   ├── DefaultWidgetPreferences.kt  # 用户设置（DataStore 实现）
│   ├── WidgetCache.kt         # 当前诗指针与 Token
│   └── WidgetSnapshot.kt      # 小组件渲染的配置快照
├── remote/       # Retrofit
│   ├── SentenceResponse.kt    # DTO（@Serializable）+ toDomain() + isSuccess/successData
│   ├── JinrishiciApiService.kt
│   ├── GitHubReleaseApiService.kt  # 检查更新的 Release 接口 + Release/Asset DTO
│   └── VersionComparator.kt   # 版本号比较与归一化
├── repo/         # 仓库
│   ├── SentenceRepository.kt  # 接口
│   ├── DefaultSentenceRepository.kt
│   └── HistoryCleaner.kt      # 按保留条数裁剪历史
├── theme/        # 配色
│   └── TonalSchemeBuilder.kt  # HCT 派生全套 ColorRole
└── di/           # Hilt 模块
    ├── DatabaseModule.kt
    ├── NetworkModule.kt
    ├── PreferencesModule.kt
    ├── RepositoryModule.kt
    └── Dispatchers.kt         # @IoDispatcher 限定符
```

## WHERE TO LOOK

| 任务 | 文件 |
|------|------|
| 诗词数据实体 | `db/SentenceEntity.kt` |
| 数据库操作 | `db/SentenceDao.kt` |
| 数据库实例 | `db/JiZhiDatabase.kt` |
| v1→v2 迁移 | `db/Migrations.kt` |
| 领域模型映射 | `db/SentenceMappers.kt` |
| 本地缓存读写 | `prefs/DataStoreManager.kt` |
| 用户设置（接口） | `prefs/WidgetPreferences.kt` |
| 用户设置（实现） | `prefs/DefaultWidgetPreferences.kt` |
| 当前诗指针 | `prefs/WidgetCache.kt` |
| API 响应模型 | `remote/SentenceResponse.kt` |
| Retrofit 接口 | `remote/JinrishiciApiService.kt` |
| 检查更新的 Release 接口 | `remote/GitHubReleaseApiService.kt` |
| 版本号比较 | `remote/VersionComparator.kt` |
| 网络客户端配置 | `di/NetworkModule.kt` |
| 仓库接口 | `repo/SentenceRepository.kt` |
| 仓库实现 | `repo/DefaultSentenceRepository.kt` |
| 历史裁剪 | `repo/HistoryCleaner.kt` |
| HCT 配色派生 | `theme/TonalSchemeBuilder.kt` |
| IO 调度器注入 | `di/Dispatchers.kt` |

## CONVENTIONS

### 领域模型是唯一出口
对外一律使用 `core:model` 的 `Sentence`。Room 实体与网络 DTO 只在本层出现，
映射只发生在 `SentenceMappers.kt` 与 `SentenceResponse.toDomain()`。

### Room 实体规范
- 实体类使用 `@Entity(tableName = "xxx")`
- 主键使用 `@PrimaryKey`，类型为 `String`（API 返回的 ID）
- 列表字段用 `List<String>` + `@TypeConverter`（JSON 编码）
- Schema 导出到 `core/data/schemas/`，随结构变更一并提交

### 迁移必须保住用户数据
`MIGRATION_1_2` 把 v1 的 `|||` 分隔串逐行转成 JSON 数组。
**收藏标记（`isFavorite`）与历史记录（`createdAt`）无法从网络重新获取** ——
绝不能退回 `fallbackToDestructiveMigration()`，那等于让 v1 用户升级即丢数据。
迁移有 Robolectric 单测（`Migration1To2Test`）覆盖。

### DataStore 缓存
- 全部读写经 `DataStoreManager`，键名集中在该文件顶部
- 当前诗指针与用户设置在同一个 `jizhi_widget_prefs` 文件
- Token 单独放在 `jizhi_token_prefs`
- **诗的正文与收藏状态只在 Room 里**，DataStore 只存「当前诗」的 id 指针 ——
  小组件与首页都按这个指针去库里取，两边显示的自然是同一首

### API 错误处理
- 判断成功统一走 `SentenceResponse.isSuccess` / `TokenResponse.isSuccess`，
  取数据走 `SentenceResponse.successData`（失败时统一返回 null）；
  **禁止**在业务代码里直接比较 `status` 字面量
- 网络异常捕获后返回 `Result.failure`，由 UI 层处理 Loading/Error 状态
- `SentenceRequestException` 只携带服务端原文，**不含本地化文案**

### 序列化
- 使用 kotlinx.serialization，DTO 标 `@Serializable`
- 字段名与 JSON key 一致，因此**不需要** `@SerialName`
- `Json` 配置 `ignoreUnknownKeys = true`：接口新增字段不应导致解析失败

### 写库前先取旧行
`insert` 是 REPLACE 语义，会先删旧行再插新行。因此写库前必须取出旧行，
把 `isFavorite` 与原 `createdAt` 带过来 —— 否则会抹掉收藏、把旧记录挤出保留窗口。

### 依赖注入
- 一切经 Hilt 提供；`@IoDispatcher` 把 `Dispatchers.IO` 从代码里移出
- `WidgetPreferences` 是**接口**，实现为 `DefaultWidgetPreferences`，
  单元测试换成内存版假实现（`app/src/sharedTest/`），彻底不碰真实 IO
- 少数以 `object` 提供的能力（如 `HistoryCleaner`）也改为注入 DAO 与调度器的普通类

## ANTI-PATTERNS

1. **禁止** 在 data 层直接使用 `Context`（应通过 Repository 层注入）
2. **禁止** 在 data 层处理 UI 状态（返回原始数据，由 ViewModel 转换）
3. **禁止** 在 Entity 中存储非持久化字段（Room 无法管理）
4. **禁止** 直接在 Widget 中创建 Repository（无法注入，使用 Database 单例）
5. **禁止** 忽略 API 错误码（`errCode` 非零时必须处理）
6. **禁止** 用 `as` / `as?` 做类型转换（改用 `getSystemService(Class)` 等安全写法）
7. **禁止** 让实体或 DTO 类型越过本层边界
8. **禁止** 在本层写面向用户的显示文案
9. **禁止** 在任何 git 操作里添加 AI 署名（提交信息、PR 描述、评论中的
   `Co-Authored-By: ...`、`Generated with [Claude Code]` 等共同作者或生成标记）

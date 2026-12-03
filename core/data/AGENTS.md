# JiZhi 数据层

**目录**: `core/data/src/main/kotlin/com/jizhi/core/data/`

## OVERVIEW

数据层负责本地存储（Room）、远程 API 调用（Retrofit）、设置持久化（DataStore）与依赖注入（Hilt）。

## 代码结构

```
core/data/src/main/kotlin/com/jizhi/core/data/
├── db/           # Room
│   ├── SentenceEntity.kt      # 实体（列表字段以 JSON 落库）
│   ├── SentenceDao.kt         # DAO
│   ├── JiZhiDatabase.kt       # 数据库（version 2，destructive migration）
│   └── Converters.kt          # List<String> ↔ JSON
├── prefs/        # DataStore
│   ├── DataStoreManager.kt    # 全部读写入口
│   ├── WidgetPreferences.kt   # 用户设置（@Inject）
│   └── WidgetCache.kt         # 小组件缓存与 Token（@Inject）
├── remote/       # Retrofit
│   ├── SentenceResponse.kt    # DTO（@Serializable）+ toEntity()
│   └── JinrishiciApiService.kt
├── repo/         # 仓库
│   ├── SentenceRepository.kt  # 接口
│   ├── DefaultSentenceRepository.kt
│   └── HistoryCleaner.kt      # 按保留条数裁剪历史
└── di/           # Hilt 模块
    ├── DatabaseModule.kt
    ├── NetworkModule.kt
    └── RepositoryModule.kt
```

## WHERE TO LOOK

| 任务 | 文件 |
|------|------|
| 诗词数据实体 | `db/SentenceEntity.kt` |
| 数据库操作 | `db/SentenceDao.kt` |
| 数据库实例 | `db/JiZhiDatabase.kt` |
| 本地缓存读写 | `prefs/DataStoreManager.kt` |
| 用户设置 | `prefs/WidgetPreferences.kt` |
| 小组件缓存 | `prefs/WidgetCache.kt` |
| API 响应模型 | `remote/SentenceResponse.kt` |
| Retrofit 接口 | `remote/JinrishiciApiService.kt` |
| 网络客户端配置 | `di/NetworkModule.kt` |
| 仓库实现 | `repo/DefaultSentenceRepository.kt` |
| 历史裁剪 | `repo/HistoryCleaner.kt` |

## CONVENTIONS

### Room 实体规范
- 实体类使用 `@Entity(tableName = "xxx")`
- 主键使用 `@PrimaryKey`，类型为 `String`（API 返回的 ID）
- 列表字段用 `List<String>` + `@TypeConverter`（JSON 编码）

### DataStore 缓存
- 全部读写经 `DataStoreManager`，键名集中在该文件顶部
- 小组件缓存与用户设置在同一个 `jizhi_widget_prefs` 文件
- Token 单独放在 `jizhi_token_prefs`

### API 错误处理
- `SentenceResponse.status == "success"` 表示成功
- 网络异常捕获后返回 `Result.failure`，由 UI 层处理 Loading/Error 状态

### 序列化
- 使用 kotlinx.serialization，DTO 标 `@Serializable`
- 字段名与 JSON key 一致，因此**不需要** `@SerialName`
- `Json` 配置 `ignoreUnknownKeys = true`：接口新增字段不应导致解析失败

## ANTI-PATTERNS

1. **禁止** 在 data 层直接使用 `Context`（应通过 Repository 层注入）
2. **禁止** 在 data 层处理 UI 状态（返回原始数据，由 ViewModel 转换）
3. **禁止** 在 Entity 中存储非持久化字段（Room 无法管理）
4. **禁止** 直接在 Widget 中创建 Repository（无法注入，使用 Database 单例）
5. **禁止** 忽略 API 错误码（`errCode` 非零时必须处理）
6. **禁止** 用 `as` / `as?` 做类型转换（改用 `getSystemService(Class)` 等安全写法）

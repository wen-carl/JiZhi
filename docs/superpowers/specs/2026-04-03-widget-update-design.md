# 桌面小组件定时更新修复方案

**日期**: 2026-04-03
**状态**: 已批准
**分支**: feature_version

## 背景

用户报告桌面小组件添加后无法根据配置的时间周期自动刷新内容。经分析，发现当前 WorkManager 实现存在多个问题。

## 核心问题

| 问题 | 位置 | 影响 |
|------|------|------|
| Worker 不保存缓存 | `SentenceUpdateWorker.doWork()` | Widget 读不到数据，始终显示旧数据 |
| 存储不一致 | `SettingActivity` vs `JiZhiApplication` | 设置更新周期不生效 |
| Widget 添加时未调度 | `SentenceWidgetProvider.onEnabled()` | 首次添加桌面后无法自动更新 |

## 修复后流程

### 有网时 (Online)

```
WorkManager 触发 → Worker.doWork()
  → API 获取诗词
  → DataStoreManager.saveTodaySentenceForWidget() 保存缓存
  → Room 保存历史 (离线备用)
  → 发送 ACTION_UPDATE_ALL 广播
  → WidgetProvider.onReceive()
  → updateAppWidget() 读缓存 → 更新 UI
```

### 无网时 (Offline)

```
WorkManager 触发 → Worker.doWork()
  → 检测无网络
  → Room 随机读取一条历史
  → 发送 ACTION_UPDATE_ALL 广播
  → WidgetProvider.onReceive()
  → updateAppWidget() 使用离线数据 → 更新 UI
```

## 改动文件

| 文件 | 改动内容 |
|------|----------|
| `SentenceUpdateWorker.kt` | 添加缓存保存、离线 fallback、Room 写入 |
| `SettingActivity.kt` | 统一使用 `DataStoreManager.saveUpdateIntervalHours()` |
| `SentenceWidgetProvider.kt` | `onEnabled()` 时调度 WorkManager |
| `JiZhiApplication.kt` | 简化初始化逻辑 |

## 详细设计

### 1. SentenceUpdateWorker.kt

**变更 1: 保存缓存到 DataStore**

```kotlin
override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
    try {
        var token = JinrishiciClient.getSavedToken(context)

        if (token.isEmpty()) {
            val tokenResponse = apiService.getToken()
            if (tokenResponse.status == "success") {
                token = tokenResponse.data
                JinrishiciClient.saveToken(context, token)
            } else {
                return@withContext Result.retry()
            }
        }

        val response = apiService.getSentence(token)
        if (response.status == "success" && response.data != null) {
            val data = response.data
            val origin = data.origin
            
            // 保存到 DataStore 缓存
            val cleanDynasty = (origin?.dynasty ?: "-").removeSuffix("代")
            JinrishiciClient.saveTodaySentenceForWidget(
                context,
                id = data.id,
                content = data.content,
                originContentList = origin?.content ?: emptyList(),
                title = origin?.title ?: "诗词",
                dynasty = cleanDynasty,
                author = origin?.author ?: "未知"
            )
            
            // 保存到 Room 历史 (离线备用)
            saveSentenceToHistory(data)
            
            // 发广播更新所有小组件
            sendWidgetUpdateBroadcast(context)

            Result.success()
        } else {
            Result.retry()
        }
    } catch (e: Exception) {
        // 离线时从 Room 读取
        handleOfflineCase()
    }
}
```

**变更 2: 离线保底逻辑**

```kotlin
private suspend fun handleOfflineCase(): Result {
    // 尝试最多 3 次
    if (runAttemptCount < 3) {
        val offlineSentence = getRandomSentenceFromRoom()
        if (offlineSentence != null) {
            // 离线数据也保存到 DataStore 显示
            JinrishiciClient.saveTodaySentenceForWidget(
                context,
                id = offlineSentence.id,
                content = offlineSentence.content,
                originContentList = offlineSentence.origin?.content ?: emptyList(),
                title = offlineSentence.origin?.title ?: "诗词",
                dynasty = offlineSentence.origin?.dynasty?.removeSuffix("代") ?: "-",
                author = offlineSentence.origin?.author ?: "未知"
            )
            sendWidgetUpdateBroadcast(context)
            return Result.success()
        }
    }
    return Result.retry()
}
```

**变更 3: 添加辅助方法**

```kotlin
private suspend fun saveSentenceToHistory(data: SentenceData) {
    // 使用 Repository 保存到 Room (需要绕过 Hilt)
    val database = JiZhiDatabase.getInstance(context)
    val dao = database.sentenceDao()
    val entity = SentenceEntity(
        id = data.id,
        content = data.content,
        title = data.origin?.title ?: "",
        dynasty = data.origin?.dynasty ?: "",
        author = data.origin?.author ?: "",
        originContent = data.origin?.content?.joinToString("\n") ?: "",
        translate = data.origin?.translate?.joinToString("\n") ?: "",
        isFavorite = false,
        likedAt = System.currentTimeMillis()
    )
    dao.insert(entity)
}

private suspend fun getRandomSentenceFromRoom(): SentenceData? {
    val database = JiZhiDatabase.getInstance(context)
    val dao = database.sentenceDao()
    val allSentences = dao.getAllSentences()
    val randomSentence = allSentences.randomOrNull() ?: return null
    
    return SentenceData(
        id = randomSentence.id,
        content = randomSentence.content,
        origin = SentenceOrigin(
            title = randomSentence.title,
            dynasty = randomSentence.dynasty,
            author = randomSentence.author,
            content = randomSentence.originContent.split("\n"),
            translate = randomSentence.translate.split("\n")
        )
    )
}

private fun sendWidgetUpdateBroadcast(context: Context) {
    val intent = Intent(context, SentenceWidgetProvider::class.java).apply {
        action = Constants.ACTION_UPDATE_ALL
    }
    context.sendBroadcast(intent)
}
```

### 2. SettingActivity.kt

统一存储接口，修改更新周期保存逻辑：

```kotlin
// 修改前
widgetPreferences.saveUpdateInterval(0, hours)

// 修改后
scope.launch {
    DataStoreManager.saveUpdateIntervalHours(context, hours)
}
SentenceUpdateWorker.scheduleUpdate(context, hours)
```

### 3. SentenceWidgetProvider.kt

Widget 首次添加到桌面时调度 WorkManager：

```kotlin
override fun onEnabled(context: Context) {
    // 小组件首次添加到桌面时调用
    CoroutineScope(Dispatchers.IO).launch {
        val interval = DataStoreManager.getUpdateIntervalHours(context)
        if (interval > 0) {
            SentenceUpdateWorker.scheduleUpdate(context, interval)
        }
    }
}

override fun onDisabled(context: Context) {
    // 最后一个小组件从桌面移除时调用
    SentenceUpdateWorker.cancelUpdate(context)
}
```

### 4. JiZhiApplication.kt

简化初始化，依赖统一的 DataStoreManager：

```kotlin
private fun schedulePeriodicWork() {
    CoroutineScope(Dispatchers.IO).launch {
        val intervalHours = DataStoreManager.getUpdateIntervalHours(this@JiZhiApplication)
        if (intervalHours > 0) {
            SentenceUpdateWorker.scheduleUpdate(this@JiZhiApplication, intervalHours)
        }
    }
}
```

## 测试场景

| 场景 | 预期行为 |
|------|----------|
| 有网 + 定时触发 | 获取 API → 保存缓存 → 更新 Widget |
| 有网 + 定时触发 + API 失败 | 重试最多 3 次 |
| 无网 + 定时触发 | 从 Room 读取 → 保存缓存 → 更新 Widget |
| 无网 + 无历史数据 | 重试，失败后放弃 |
| 首次添加 Widget | 自动调度 WorkManager |
| 移除所有 Widget | 取消 WorkManager |
| 修改更新周期 | 重新调度 WorkManager |

## 风险评估

- **低风险**: 主要修复 Worker 不保存缓存的问题
- **向后兼容**: 不改变现有 API 和存储接口
- **离线健壮性**: 增强离线场景处理

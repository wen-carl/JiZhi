# 桌面小组件定时更新修复 - 实施计划

**设计文档**: `docs/superpowers/specs/2026-04-03-widget-update-design.md`
**分支**: feature_version

## 改动范围

| 文件 | 改动类型 |
|------|----------|
| `worker/SentenceUpdateWorker.kt` | 修改 |
| `ui/setting/SettingActivity.kt` | 修改 |
| `widget/SentenceWidgetProvider.kt` | 修改 |
| `JiZhiApplication.kt` | 修改 |

## 实施步骤

### Step 1: 修改 SentenceUpdateWorker.kt

**目标**: 添加缓存保存、离线 fallback、Room 历史写入

1. 添加辅助方法 `saveSentenceToHistory()`
2. 添加辅助方法 `getRandomSentenceFromRoom()`
3. 添加辅助方法 `sendWidgetUpdateBroadcast()`
4. 修改 `doWork()` 逻辑:
   - API 调用成功后调用 `saveSentenceToHistory()`
   - 异常处理中添加离线保底逻辑
   - 移除原来的 `context.sendBroadcast()` 改用 `sendWidgetUpdateBroadcast()`

### Step 2: 修改 SettingActivity.kt

**目标**: 统一使用 `DataStoreManager.saveUpdateIntervalHours()`

1. 找到更新周期选择的点击处理 (约第 293-298 行)
2. 将 `widgetPreferences.saveUpdateInterval(0, hours)` 改为 `DataStoreManager.saveUpdateIntervalHours(context, hours)`

### Step 3: 修改 SentenceWidgetProvider.kt

**目标**: 在 Widget 添加/移除时调度/取消 WorkManager

1. 在 `onEnabled()` 中添加 WorkManager 调度逻辑
2. 在 `onDisabled()` 中添加取消 WorkManager 逻辑

### Step 4: 验证 JiZhiApplication.kt

**目标**: 确认初始化逻辑正确

1. 检查 `schedulePeriodicWork()` 是否正确调用 `DataStoreManager.getUpdateIntervalHours()`
2. 如有需要，简化代码

## 验证清单

- [ ] `./gradlew assembleDebug` 构建成功
- [ ] `lsp_diagnostics` 无新增错误
- [ ] 代码遵循现有命名规范
- [ ] 无空 catch 块
- [ ] 无类型转换抑制

## 依赖关系

```
Step 1 (Worker) → Step 2 (Setting) → Step 3 (Widget) → Step 4 (App)
```

Step 1 是基础，Step 2 和 Step 3 可并行。

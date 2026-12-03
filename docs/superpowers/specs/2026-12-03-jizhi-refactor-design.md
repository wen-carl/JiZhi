# 几枝 (JiZhi) 全量重构方案

**日期**: 2026-12-03
**项目**: JiZhi / 几枝 · 今日诗词
**基线**: `feature_version` @ `5927e5e`（MVI + Compose 重构后）
**状态**: 待确认

---

## 1. 背景与现状（实测）

### 1.1 项目是什么

一个纯 Kotlin + Jetpack Compose 的**每日古诗词 Android 应用**：每天从「今日诗词」API (`v2.jinrishici.com`) 取一句名句，主屏展示，并以 Glance 桌面小组件常驻桌面。四个页面：主屏 / 详情 / 历史 / 设置。约 6500 行 Kotlin，53 个文件。

### 1.2 技术栈现状

| 层 | 现状 |
|---|---|
| UI | Compose BOM 2024.10.01，Material3，单 Activity + Navigation Compose |
| DI | Hilt 2.51.1 (KSP) |
| 存储 | Room 2.6.1（`sentences` 表）+ DataStore Preferences（两套：token / widget） |
| 网络 | Retrofit 2.11.0 + OkHttp 4.12.0 + **Gson** 2.11.0 |
| 后台 | WorkManager 2.9.1（`SentenceUpdateWorker`） |
| 小组件 | Glance 1.1.0 |
| 架构 | MVI（State / Intent / SideEffect），单 Gradle 模块 `:app` |
| CI | `ci.yml`（build/test/lint，**无 emulator**）、`release-on-push.yml`、`release.yml`（三个，重叠） |

### 1.3 实测出的问题清单

以下均为**读码 + 实际调用 API + 脚本核查**得出，非推测。

| # | 严重度 | 问题 | 证据 |
|---|---|---|---|
| P1 | **高** | 「换一句」按钮点了拿不到新句子 | `refresh()` 重新请求 `/sentence`，而该接口**按日返回固定内容**（实测 `cacheAt` 变化、内容不变） |
| P2 | **高** | 选「15 分钟」「30 分钟」更新间隔 → **崩溃** | `PeriodicWorkRequestBuilder(intervalHours.toLong(), HOURS)`，`0.25f.toLong()==0`、`0.5f.toLong()==0` → WorkManager 抛 `IllegalArgumentException`（下限 15 分钟） |
| P3 | **高** | 词牌库声称「800+」，实际**声明 2158 条、去重后仅 1356 条**（虚高 802 / 37%） | 脚本统计：`CI_TITLES_4_CHAR` 623 条里 **510 条长度 ≤ 3**；`CI_TITLES_3_CHAR` 642 条里混 9 个二字词牌；`哨遍/小重山/江城子/生查子/金缕曲…` 15 个词牌各重复 4 次 |
| P4 | **高** | 词牌库**遗漏 38 个高频词牌** | 与 126 个常见词牌做差集：`浪淘沙` `瑞鹤仙` `解语花` `洞仙歌` `祝英台近` `东风第一枝` `霜天晓角` `醉蓬莱` `归田乐` `调笑令` `采茶歌` `望春楼` `中兴乐` `庆春宫` `破阵乐` `帝台春` `传言玉女` `金盏子` `采莲令` `隔浦莲近拍` `桃源忆故人` `拜星月慢` `寿楼春` `婆罗门引` `月上海棠` 等 |
| P5 | **高** | 详情页「高亮」退化成**整行加粗** | `highlightedContent = sentence.content`，匹配命中后 `addStyle(Bold, 0, text.length)` 对整行生效 |
| P6 | **高** | 诗/词判定在标题无副标题时会**误判** | `detectPoemType` 策略1 要求标题带 `·`；策略2 用句长方差 > 2，而「好事近」两句只差 2 字 → 判成 POEM。实测 API 返回 `title="好事近·帘外五更风"` 靠 `·` 侥幸命中 |
| P7 | **中** | 自定义字体**只写不读** | 设置页写入 `selectedFontId`，但全应用 12 处文本硬编码 `FontFamily.Serif`；小组件读的是另一套 `widgetConfig.fontFamily`（每实例 JSON），两套存储**互不相通** |
| P8 | **中** | 小组件配置用 `id.hashCode()` 当键 | `SentenceGlanceWidget.kt:43` — `GlanceId.hashCode()` 跨进程/重建不稳定，多实例会串配置 |
| P9 | **中** | 语言切换机制**双轨且其中一条是死代码** | `LocaleManager.setLanguage()` 调 `AppCompatDelegate.setApplicationLocales()`，但 `MainActivity` 继承 `ComponentActivity` 且 theme parent 是 `android:Theme.Material.Light.NoActionBar` → **AppCompat 路径不生效**；真正生效的是自研的 `SharedPreferences + attachBaseContext + recreate` |
| P10 | **中** | 两套并存的 Retrofit 客户端 | `di/NetworkModule`（Hilt 注入，App/Worker 用）与 `data/remote/JinrishiciClient`（object 手写，Widget 用） |
| P11 | **中** | **release 签名密码明文入库** | `app/build.gradle.kts` 硬编码 `storePassword = "***REMOVED***"`，`jks/jz.jks` 也在仓库里；而 `release.yml` 已在用 `KEYSTORE_BASE64` 等 secrets —— **CI 的 secrets 实际从未被构建脚本读取** |
| P12 | **中** | `lint { abortOnError = false }` → lint 失败不阻断 CI | 等于没跑 lint |
| P13 | **低** | 死代码 | `WidgetSize` 枚举、`WidgetConfig.sentences/titles/dynasties/authors/widgetSize` 从未被 widget 读取；`SentenceDao.deleteOldData` 定义但从未调用（Room 无限增长）；`getRecentSentences` 未使用 |
| P14 | **低** | Room schema 未导出 | `exportSchema = false` + 无 `schemas/` 目录 → 将来无法写 Migration |
| P15 | **低** | 三档换行逻辑在三处重复实现 | `PoemFormatter.formatWithAutoPunctuation` / `formatWithForcePunctuation` 与 `DetailScreen.PoemContent` / `CiContent` 里的内联逻辑 |
| P16 | **低** | 测试近乎为零 | `app/src/test` 仅 16 行 `ExampleUnitTest`；CI 无 emulator，UI 测试无法运行 |
| P17 | **低** | `isFromWidget`（纯 UI 概念）**持久化进了数据库** | `SentenceEntity.isFromWidget` |
| P18 | **高** | **`compileSdk = 37` 在 AGP 8.13 下无法解析，本地根本构建不了** | 本地 SDK 只有 `platforms/android-37.0`（新式带 minor 命名，需 AGP 9+），AGP 8.13 查找 `android-37` 失败：`Failed to find target with hash string 'android-37'`。而 CI 装的是 api-level 36 → **本地与 CI 编译环境不一致** |
| P19 | **高** | **CI 产出的 APK 版本号恒为 `00.00.01`** | `release-on-push.yml` 用默认 `fetch-depth: 1`，`git describe --tags` 在浅克隆中失败 → 回落 `0.00.00` → `versionName` 永远算成 `00.00.01` |
| P20 | **中** | `release.yml` **先构建后解码 keystore**，且 secrets 从未被消费 | 原步骤顺序 4=构建、5=解码；且解码产物是 `app/release.keystore`，而构建脚本读的是硬编码 `../jks/jz.jks` → **两个 workflow 的 secrets 全部空转** |
| P21 | **低** | changelog 多行输出破坏 `$GITHUB_OUTPUT` | `echo "changelog=$CHANGELOG"` 单行 echo 遇到换行会被解析成多条输出，Release body 丢失内容。需用 heredoc 语法 `changelog<<EOF` |
| P22 | **中** | **7 个词牌名与诗名同形，「标题=词牌名即判词」会误伤诗** | 实测词牌库中含 `春晓` `相思` `出塞` `梅花` `春风` `塞下曲` `长歌行` —— 它们**确实是真词牌**，不能从库中删除，但《春晓》等同名诗的正文句式整齐，若按"标题等于词牌名"判词，这些诗会被按词的排版渲染 |
| P23 | **中** | 构建内存配额超出本机承受 | `org.gradle.jvmargs=-Xmx8192m`（8 GB）叠加 Kotlin 编译 daemon 与 KSP worker，同时启动时物理内存耗尽、swap 打满，表现为构建长时间 0% CPU 且无任何输出 |

### 1.4 API 契约（实测）

```
GET /token                       → { status, data: "<X-User-Token>" }
GET /sentence  (Header: X-User-Token)
  → { status, data: {
        id, content,             // content = 短句，如「帘外五更风，消受晓寒时节。」
        popularity,
        origin: { title, dynasty, author,
                  content: [...], // origin.content = 全文（List），短句通常是其中一行
                  translate: null },
        matchTags: [...],        // 可能为空
        recommendedReason: "",   // 经常为空
        cacheAt: "2026-12-03T00:31:12.158" },
     token, ipAddress, warning }
```

**关键约束**：`/sentence` **按日固定**；`content` 是 `origin.content` 中的一行（实测短句 = 全文第一行，但不保证）；`translate` / `recommendedReason` 常为 null。

---

## 2. 目标与非目标

### 2.1 目标

1. 修复 P1–P17 全部问题，每个修复配一条可验证的验收标准
2. 精简代码：消除重复实现与死代码，把「数据」从「代码」中剥离
3. 保持并兑现 README 承诺的用户可见能力（对齐或修正 README）
4. 重建可验证的质量基线：核心逻辑有单测，CI 真能拦住回归
5. 消除入库密钥

### 2.2 非目标

- 不新增用户可见功能（除「历史保留条数」设置项，见 D-20）
- 不做 Kotlin 大版本 / Compose BOM 跨年升级的**兼容性研究**（会做升级本身，见阶段 0.5）
- **不做任何旧数据迁移/兼容**（已确认：忽略旧用户）
- 不改产品定位（每日一句 + 桌面小组件）

---

## 3. 决策总表

> 本表是 grilling 过程的完整共识记录。「轮次」指澄清轮次。

| ID | 决策 | 来源 |
|---|---|---|
| D-01 | 需求基线 = **代码实际行为**；README/spec 作参考，冲突逐项拍板 | R1-Q1(a) |
| D-02 | 允许**彻底换栈**，但只换有净收益的：换序列化、拆模块；DI/Widget/导航/状态管理**保留** | R2-Q1（序列化已落地：`cbe32cb`） |
| D-03 | 签名：密钥密码移出代码，改 `keystore.properties`（不入库）+ CI 真正使用 secrets | R1-Q3(a) |
| D-04 | 依赖可增可减可升级；大版本升级单独立项；**必须新增测试库** | R1-Q4(a) |
| D-05 | 允许破坏性数据变更（可清库）——但**优先选择零成本方案** | R1-Q5(b) |
| D-06 | 质量门槛：单测 + **Compose UI 测试** + CI 全绿；lint 改为阻断 | R1-Q6(b) |
| D-07 | 功能取舍：1–5、7–11 全留；6 删死代码；2 修（字体接通）；4 修（换行统一）；**12 保留并修复** | R2-Q2 |
| D-08 | 数据层：Room 留；模型改 JSON 列；删兼容属性与 `isFromWidget`；**配置统一为全局一份**；不引入 UseCase 层，但拆分胖 Repository | R2-Q3 |
| D-09 | 测试基建：CI 加 emulator job；用 **Fake** 而非 MockK；UI 测试覆盖 3 条关键路径 | R2-Q4 |
| D-10 | 构建基建：版本号策略保留；workflow 收敛为 2 个；minSdk 24 保留；`exportSchema=true`；lint 阻断 | R2-Q5 |
| D-11 | 词牌库迁到 **资源文件**，代码只留判定逻辑 | R3-Q1(a) |
| D-12 | 「换一句」= **历史随机**；另设「刷新」= 重新拉今日 | R3-Q2(c) |
| D-13 | 高亮改为**精确 span**（只标短句本身）；诗/词两套排版都保留 | R3-Q3(a) |
| D-14 | 小组件更新频率：**所有档位保留**，修 `toLong()` 截断 → 换算分钟 + `coerceAtLeast(15)` | R3-Q4(a) + 更正 |
| D-15 | 小组件点击进入 = **显示小组件上那一句**，并同步回主屏 | R3-Q5(b) |
| D-16 | 交付物 = `docs/superpowers/specs/` 设计文档 + 可执行 plan；**分阶段落地**，每阶段独立可合并 | R3-Q6 |
| D-17 | 词牌库内容 = **清洗现有 + 补齐 38 个缺失高频词牌**；验收锚点：零重复、结构正确、含 38 项 | R4-Q1(a) |
| D-18 | 词牌库结构 = **扁平单集合 + 独立 variants 映射**（废弃按字数分组） | R4-Q2(a) |
| D-19 | Gradle = **3 模块**：`:core:model`（**纯 Kotlin/JVM**）+ `:core:data`（Android lib）+ `:app` | R4-Q3(a) |
| D-20 | 历史记录**保留条数做成设置项，默认 500** | R4-Q4 |
| D-21 | 「今日」时效**不标注**（不在主屏显示"几天前"） | R4-Q5(b) |
| D-22 | 方案确认后**直接实施**：建分支、分阶段提 PR、每阶段跑通 CI 再进下一阶段 | R4-Q6(a) |

### 3.1 最终确认的三处修正

| 项 | 先前说法 | 最终执行 | 原因 |
|---|---|---|---|
| R3-Q4 | 「删除 15/30 分钟档位」 | **保留全部档位**，只修换算 | WorkManager 下限是 15 分钟，而 15/30 两档**本身合法**。崩溃真因是 `0.25f.toLong() == 0` 的截断。是我上轮判断错误。 |
| D-08 | 「模型改 JSON 列」 | **直接改 JSON 列，Room version 1 → 2 + destructive migration，不做任何旧数据兼容** | 用户最终指示：「**忽略旧用户，不做兼容，按照当前最合适的正确的方案来执行**」。既然旧数据可以丢弃，就不必背 `\|\|\|` 兼容包袱，Converter 从根上简化。 |
| 阶段顺序 | 阶段 5 = 版本大升级（放在最后） | **版本升级前移为阶段 0.5，在重构之前完成** | 重构会新写大量 Compose / Glance 代码。若最后再统一升级，这些代码要改第二遍；先升级可让新代码直接基于新 API 写。升级独立成 PR，出问题单独回滚。 |

> **数据兼容性结论**：本项目**不再承担任何旧数据迁移责任**。Room 直接 destructive migration；DataStore 使用全新 key，旧偏好值作废（用户在设置页重新选一次即可）；配置存储结构按新设计重建，不做双格式读取。

---

## 4. 目标架构

### 4.1 模块划分

```
JiZhi/
├── core/
│   ├── model/        ← 纯 Kotlin/JVM，零 Android 依赖
│   │   ├── Sentence.kt            领域模型
│   │   ├── PoemType.kt            PoemType 枚举
│   │   ├── PoemTypeDetector.kt    诗/词判定（读资源）
│   │   ├── LineBreakMode.kt
│   │   ├── LineFormatter.kt       三档换行（唯一实现）
│   │   ├── Highlighter.kt         短句精确高亮
│   │   ├── FontOption.kt          字体选项
│   │   └── resources/ci_titles.json
│   └── data/         ← Android Library
│       ├── db/       Room：SentenceEntity / Dao / Database / Converter
│       ├── prefs/    DataStore：token / widget cache / settings
│       ├── remote/   Retrofit + DTO + API
│       ├── repo/     SentenceService / WidgetCache / SettingsRepository
│       └── di/       Hilt modules
└── app/              ← Android Application
    ├── ui/           main / detail / history / setting（每页 State+Intent+SideEffect+ViewModel+Screen）
    ├── ui/navigation
    ├── ui/theme
    ├── widget/       Glance 小组件
    ├── worker/       WorkManager
    └── di/           Application 级装配
```

**依赖方向（单向，不可逆）**：

```
:app  ──▶  :core:data  ──▶  :core:model
```

`:core:model` 是纯 JVM 的意义：**词牌判定、换行、高亮这些纯逻辑的单元测试不需要设备、不需要 Robolectric，毫秒级跑完**——这是"修复所有问题"可被验证的关键。

**资源合并**：`:core:model/src/main/resources/ci_titles.json` 随 java resources 打进 APK，运行时以 `PoemTypeDetector::class.java.getResourceAsStream("/ci_titles.json")` 读取。**必须有一个单测断言该资源可加载**，否则资源没打进去时是运行期才炸。

### 4.2 数据流

```mermaid
flowchart LR
    API["今日诗词 API"] -->|Retrofit| SVC["SentenceService"]
    SVC -->|insert| DB[("Room sentences")]
    SVC -->|写缓存| DS[("DataStore settings")]
    W["SentenceUpdateWorker"] --> SVC
    W -->|离线兜底| DB
    W -->|刷新| GL["Glance 小组件"]
    DB -->|Flow| VM["ViewModel / MVI"]
    DS --> VM
    VM --> UI["Compose Screen"]
    GL -->|点击携带 id| UI
```

---

## 5. 详细设计

### 5.1 `:core:model`

#### 5.1.1 词牌库（修 P3 / P4 / D-11 / D-17 / D-18）

**新文件** `core/model/src/main/resources/ci_titles.json`：

```json
{
  "titles":   ["阿那曲", "安公子", "..."],
  "variants": { "如梦令": ["忆仙姿", "宴桃源", "无梦令"], "...": ["..."] }
}
```

**构建要求**：
1. `titles` 为**扁平唯一数组**，零重复，元素为**裸词牌名**（不含 `·副标题`）
2. 数量 ≥ **1237**（去重后 1199 + 补齐 38；此前的 1356 是含 145 条「词牌·副标题」完整形态的统计，拆成裸词牌后为 1199）
3. **必须包含**附录 A 的 38 个补齐项
4. `variants` 为**有向一对多**的别名映射，键必须是 `titles` 中的元素
5. 原有 `CI_TITLES_MULTI` 的 145 条「词牌·副标题」→ **拆出裸词牌并入 `titles`**，副标题部分丢弃（判定不需要）

**判定逻辑**（`PoemTypeDetector`，修 P6 / P22）：

```kotlin
fun detect(title: String, content: String = ""): PoemType {
    val clean = title.trim()
    // 规则1：标题以「词牌名 + 分隔符」开头 → 词
    if (matchesCiTitleWithSeparator(clean)) return PoemType.CI
    // 规则2：正文句长参差（极差 > 2）且行数 ≥ 2 → 词
    if (hasVaryingLineLength(content)) return PoemType.CI
    // 规则3：标题完全等于词牌名 → 词
    //       但正文句式整齐时不生效：避免误伤「春晓」「相思」等同形诗名
    if (clean in ciTitles.allNames && !hasUniformLineLength(content)) return PoemType.CI
    return PoemType.POEM
}
```

- **规则1 是最可靠的判据**：API 对词一律返回「词牌·首句」形态（如实测 `title="好事近·帘外五更风"`）
- **规则2** 是辅助判据：词句长短不一，诗每句字数相同
- **规则3 的"整齐否决"是修 P22 的关键**：`春晓`/`相思`/`出塞`/`梅花`/`春风`/`塞下曲`/`长歌行` 既是词牌名也是诗名，正文句式整齐时判诗才正确
- 别名走同一套：别名同样是独立词牌名，先查 `titles`，再查 `variants` 的键

**消除 O(n) 遍历**：现有实现是 `for (ciTitle in ALL_CI_TITLES)` 逐个 `startsWith`，1356 次字符串比较。新实现预计算**按长度分桶**的 `Map<Int, Set<String>>`，只对 `title` 可能的 1..6 个长度做匹配。

#### 5.1.2 换行（修 P15 / D-07 #4）

`LineFormatter` 成为**唯一实现**，`PoemFormatter` 与 `DetailScreen` 里的内联副本全部删除：

```kotlin
object LineFormatter {
    fun format(content: String, mode: LineBreakMode, charsPerLine: Int = 15): String
    fun split(content: String): List<String>
}
```

- `DEFAULT`：原样返回
- `AUTO_PUNCTUATION`：超长时在 `。？！，` 后断行
- `FORCE_PUNCTUATION`：强制在 `，` 后断行、`。` 后断行（末字除外）

`MainScreen` 与 `DetailScreen` 均改为调用它。

#### 5.1.3 高亮（修 P5 / D-13）

`Highlighter.find(text: String, highlight: String): IntRange?`

难点：短句 `"帘外五更风，消受晓寒时节。"` 在原文行 `"帘外五更风，消受晓寒时节。刚剩秋辇一半，拥透帘残月。"` 中，**去标点后索引不与原文一一对应**。

解法：把短句的字符序列用「允许标点/空白插入」的正则串起来，再在原文上匹配：

```
short = "帘外五更风，消受晓寒时节。"
regex = "帘[\p{P}\s]*外[\p{P}\s]*五[\p{P}\s]*更[\p{P}\s]*风[\p{P}\s]*消..."
```

命中 → 返回原文中的精确 `IntRange`，只对该区间 `addStyle(Bold)` + 主题色着色。
未命中 → 回退到现有行为（整行加粗），保证不劣化。

#### 5.1.4 领域模型

```kotlin
data class Sentence(
    val id: String,
    val shortContent: String,       // 短句
    val originLines: List<String>,  // 全文
    val translations: List<String>,
    val title: String,
    val dynasty: String,
    val author: String,
    val popularity: Int,
    val tags: List<String>,
    val recommendedReason: String,
    val cacheAt: String,
    val isFavorite: Boolean,
)
```

对照 R2-Q3 的修正（**执行结论**）：用户最终指示「**忽略旧用户，不做兼容**」，故
**Room 存储格式直接改成 JSON 列，不做旧格式兼容**。

```kotlin
class Converters {
    @TypeConverter fun fromStringList(list: List<String>?): String =
        json.encodeToString(listSerializer, list ?: emptyList())
    @TypeConverter fun toStringList(value: String): List<String> =
        if (value.isEmpty()) emptyList() else json.decodeFromString(listSerializer, value)
}
```

- Room `version` 1 → **2**，`fallbackToDestructiveMigration()`（旧数据直接清空）
- `Converters` **不再有 `|||` 分支**，代码回到最简
- `Constants.CONTENT_SEPARATOR` / `TAG_SEPARATOR` 一并删除
- **删除** `SentenceEntity.originContent` / `.translate` 两个向后兼容计算属性、`.hasOriginContent`、**`.isFromWidget`**（P17：全仓只有赋值、无任何读取点，是纯写入死字段）
- `exportSchema = true`，schema 导出到 `core/data/schemas/` 并入库（P14）

### 5.2 `:core:data`

#### 5.2.1 序列化（修 D-02）

> **执行结论：已完成**（提交 `cbe32cb`）。Gson 依赖已移除，改为
> `kotlinx-serialization` + `converter-kotlinx-serialization` 2.11.0。
> **不升 Retrofit / OkHttp** —— 2.11.0 的 converter 与现有 Retrofit 配套。
> 另清理了 proguard 里全部 Gson 规则与一批早已失效的死规则。

- 移除 `gson` 依赖，改 `kotlinx-serialization` + `retrofit2-kotlinx-serialization-converter`
- `SentenceResponse` 等 DTO 改为 `@Serializable`
- **删除** `proguard-rules.pro` 中全部 Gson 规则
- `HttpLoggingInterceptor` 在 release 构建关闭 BODY 级别（当前无条件 BODY，release 也打全部请求体）

#### 5.2.2 配置存储统一（修 P8 / D-08）

现状三份并存 → 统一为**两份**，且都**全局一份**：

| 存储 | 内容 | 键 |
|---|---|---|
| `tokenDataStore` | API token | `user_token` |
| `settingsDataStore` | 小组件今日缓存 + 用户设置 | `widget_sentence` / `line_break_mode` / `widget_background_color` / `widget_text_color` / `selected_font_id` / `custom_font_paths` / `update_interval_hours` / `history_keep_count` / `app_locale` |

**删除**：`WidgetConfig` 整个类（及其 `toJson` / `parseWidgetConfigFromJson`）、`WidgetSize` 枚举、`WidgetPreferences` 里与 `WidgetConfig` 相关的方法。
**理由**：`WidgetConfig` 承载的「每实例独立配置」从未真正工作（键是 `id.hashCode()`，不稳定），而所有字段（颜色/字号/字体/间隔）都是**用户级偏好**，全局一份才符合心智。

> **取舍说明**：放弃「每个桌面实例独立配置」是本次的功能收缩。依据 D-08 与 R2-Q2 #6（多尺寸交给系统 `resizeMode`，README 中「多尺寸小组件」的表述同步修正）。

#### 5.2.3 Repository 拆分（修 P10 / D-08）

```
SentenceRepository      接口 —— ViewModel 依赖的抽象
DefaultSentenceRepository 实现 —— 网络 + 落库
WidgetCache             小组件缓存与 Token 存取（DataStore）
WidgetPreferences       用户设置读写（DataStore）
HistoryCleaner          历史记录按保留条数裁剪
```

> **执行说明**：与原设计的差异是——`SentenceRepository` **抽成了接口**，
> 实现类改名 `DefaultSentenceRepository`。原因是 UI 测试需要注入 Fake
> 数据源；ViewModel 依赖接口后，测试可手工构造 ViewModel 并注入 Fake，
> **无需 Hilt 测试基建**（`@TestInstallIn` / `CustomTestApplication`），
> 也不会发起真实网络请求。
>
> `JinrishiciClient` 已删除：它自建的 Retrofit/OkHttp 实例其实是死代码
> （`getOrCreateToken` 无人调用），真正的网络请求一律走 Hilt 注入的
> `JinrishiciApiService`。其 DataStore 相关能力并入 `WidgetCache`。

### 5.3 `:app` — UI 层

#### 5.3.1 MVI 一致性

四个页面统一命名为 `XxxState` / `XxxIntent` / `XxxSideEffect` / `XxxViewModel` / `XxxScreen`（现状已是），补齐：

- 所有 `SideEffect` 的导航动作改由 **Screen 层的回调**消费，`SideEffect` 只保留**一次性事件**（Toast、Snackbar）。现状 `MainSideEffect.NavigateToDetail` 与 `onNavigateToDetail` 回调**双通道并存**，导航走哪条要看调用方 —— 统一为：Screen 回调负责导航，`SideEffect` 只管 Toast。
- `State` 中 UI 派生字段下沉到 `Sentence` 领域模型或直接计算。

#### 5.3.2 主屏（修 P1 / D-12 / D-15）

四个动作语义分明：

| 动作 | 行为 | 数据源 |
|---|---|---|
| 首次进入 | 优先取本地「今日缓存」（`cacheAt` 日期 == 今天）；无则请求 API | Room → API |
| **「换一句」** | 从 Room 历史**随机**取一条（排除当前 id），仅浏览不落库 | Room |
| **「刷新」** | 重新请求 API 今日句 | API |
| 从小组件进入 | 加载**小组件缓存的那一条**（按 id），并同步为主屏当前句 | DataStore → Room |

按钮布局：主按钮「换一句」（历史随机）+ 次级「刷新」（拉今日）。**"刷新"对用户是有意义的**——它能拉回被「换一句」换掉的那句，也能在跨天后拿到新的一句。

#### 5.3.3 详情页（修 P5 / P6 / D-13）

- 用 `PoemTypeDetector`（新）替代 `detectPoemType`（旧）
- 诗/词两套排版都保留：诗 = 整句居中；词 = 按标点断句
- 高亮改为 `Highlighter.find` 的精确 span
- 全文来源优先 `originLines`，为空时回退 `shortContent`

#### 5.3.4 设置页（修 P7 / D-20）

新增项：

| 设置项 | 类型 | 默认 |
|---|---|---|
| 小组件更新频率 | 15min/30min/1h/2h/3h/6h/8h/24h/永不 | 1h |
| 历史记录保留条数 | 100/200/500/1000/永久 | **500** |
| 诗词显示换行 | 默认/智能标点/强制标点 | 默认 |
| 应用字体 | 系统 4 款 + 自定义 ttf/otf | 衬线体 |
| 小组件背景色 | 12 预设 + 自定义 ARGB | 半透明黑 |
| 小组件文字色 | 8 预设 + 自定义 ARGB | 纯白 |
| 语言 | 跟随系统/中文/English | 跟随系统 |

**字体真正接通（修 P7）**：

- 应用内：通过 `CompositionLocal` 提供 `LocalAppFontFamily`，Main/Detail/History 三页的正文与标题全部改用它，替换掉 12 处硬编码 `FontFamily.Serif`
- 自定义 ttf：沿用现有 `copyFontToPrivateDir` 复制到 `filesDir`，Compose 侧用 `FontFamily(Typeface)` 构造
- 小组件：**Glance 的 `FontFamily` 只支持系统字族，不支持自定义 ttf 文件**（技术限制）。因此小组件只能应用「系统字体」选项，自定义 ttf 仅作用于应用内
  > **需同步修正 `strings.xml`**：现有文案「自定义字体将应用于整个应用，包括首页、详情页、历史记录和小组件」中的「小组件」部分不成立，改为「自定义字体将应用于应用内的首页、详情页与历史记录；小组件仅支持系统字体」

#### 5.3.5 语言（修 P9）

**移除** `LocaleManager.setLanguage()` 中的 `AppCompatDelegate.setApplicationLocales()` 调用（当前 theme 非 AppCompat，该调用从不生效，纯误导）。
统一为**单一机制**：`SharedPreferences` 存值 + `attachBaseContext` 应用 Locale + `onResume` 检测变化后 `recreate()`。

#### 5.3.6 小组件（修 P8 / P15）

- 删除 `widgetConfig` 读取与 `id.hashCode()` 键
- 颜色/字号/字体全部读全局 `settingsDataStore`
- 点击 → `actionStartActivity(MainActivity)` 携带 `EXTRA_SENTENCE_ID`（小组件缓存的 id）
- `MainActivity` 收到该 extra 时走 5.3.2 的「从小组件进入」路径

### 5.4 后台任务（修 P2 / D-14）

```kotlin
// 修正：小时 → 分钟，且不小于 WorkManager 的 15 分钟下限
val intervalMinutes = (intervalHours * 60).roundToInt().coerceAtLeast(15)
val workRequest = PeriodicWorkRequestBuilder<SentenceUpdateWorker>(
    intervalMinutes, TimeUnit.MINUTES, 15, TimeUnit.MINUTES
).setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 10, TimeUnit.MINUTES).build()
```

- **所有档位保留**（15 分钟档从此可用）
- `intervalHours <= 0`（「永不」）→ 取消 unique work
- 写入后触发历史清理（按 `historyKeepCount` 设置项）
- 离线兜底逻辑保留：从 Room 随机取一条写回缓存

### 5.5 历史记录上限（修 P13 / D-20）

- `SettingsRepository.getHistoryKeepCount()` 默认 500
- `0` = 永久保留
- 清理触发点：`SentenceUpdateWorker` 写入后 + 历史页加载时
- `SentenceDao.deleteOldData(keepCount)` 从「定义了不调用」变为真正使用

---

## 6. 构建与发布基建（修 P11 / P12 / D-10 / D-11）

### 6.1 签名（修 P11）

```kotlin
// app/build.gradle.kts
val keystorePropsFile = rootProject.file("keystore.properties")
val keystoreProps = Properties().apply {
    if (keystorePropsFile.exists()) keystorePropsFile.inputStream().use { load(it) }
}
signingConfigs {
    create("release") {
        val path = keystoreProps.getProperty("storeFile") ?: ""
        if (path.isNotEmpty()) {
            storeFile = rootProject.file(path)
            storePassword = keystoreProps.getProperty("storePassword")
            keyAlias = keystoreProps.getProperty("keyAlias")
            keyPassword = keystoreProps.getProperty("keyPassword")
        }
    }
}
```

- 新增 `keystore.properties.example`（模板，含占位符）
- `.gitignore` 增加 `keystore.properties`、`*.jks`
- `jks/jz.jks` 从工作区移除（**是否重写 git 历史需另行确认**，本方案只做「不再入库」）
- CI：`release.yml` 已有 `KEYSTORE_BASE64` 等 secrets，改由 workflow 生成 `keystore.properties` 再构建 —— **这次 secrets 真正被用上**

### 6.2 CI

| 文件 | 动作 |
|---|---|
| `ci.yml` | `assembleDebug` + `testDebugUnitTest` + `lintDebug` + **新增 emulator job 跑 `connectedDebugAndroidTest`** + 上传报告 |
| `release.yml` | 保留，按 6.1 改造 |
| `release-on-push.yml` | **删除**（与 `release.yml` 重叠） |

emulator job：

```yaml
- name: 运行 UI 测试
  uses: reactivecircus/android-emulator-runner@v2
  with:
    api-level: 34
    target: google_apis
    arch: x86_64
    profile: pixel_6
    script: ./gradlew connectedDebugAndroidTest
```

lint 阻断：`lint { abortOnError = true; warningsAsErrors = false }`，**首次先跑一次生成 `lint-baseline.xml` 并提交**，避免历史问题让 CI 立刻红。

### 6.3 版本号与 Room schema

- 版本号策略（`git describe --tags` 计算 `versionName` + Unix 时间戳 `versionCode`）**保留不动**
- `exportSchema = true`，schema 目录落在 `core/data/schemas/`，提交入库（P14）
- `gradle.properties` 里 `android.suppressUnsupportedCompileSdk=36` 与注释里写的 AGP 8.7.2 与实际 8.13.0 不符 —— 清理注释

---

## 7. 测试策略（修 P16 / D-04 / D-06 / D-09）

### 7.1 单元测试（`:core:model`，纯 JVM，无 Robolectric）

| 测试类 | 覆盖 |
|---|---|
| `PoemTypeDetectorTest` | 诗/词判定；标题带 `·`/不带 `·`；别名；句长方差边界（差 2 vs 差 3）；资源可加载断言 |
| `CiTitlesResourceTest` | JSON 可解析；`titles` 零重复；**必须含 38 个补齐项**；`variants` 的键都在 `titles` 中 |
| `LineFormatterTest` | 三档换行各自输出 |
| `HighlighterTest` | 精确 span 命中；带标点错位的命中；未命中回退 |
| `ConvertersTest` | JSON 编解码往返；空列表 / 空串边界 |

### 7.2 数据层测试（`:core:data`，Room in-memory）

- `SentenceDaoTest`：插入/查询/收藏/随机/清理上限

### 7.3 UI 测试（`app/src/androidTest`，Compose）

> **执行说明**：与原设计的差异是——**不使用 Hilt 测试基建**
> （`@TestInstallIn` / `CustomTestApplication`），改为**手工构造 ViewModel 并注入
> Fake 数据源**。`SentenceRepository` 抽成接口后，`MainViewModel(context, fakeRepo)`
> 可直接 new，测试因此既简单又不会发起真实网络请求。

Fake 数据源（`app/src/androidTest/java/com/jizhi/testing/FakeSentenceRepository.kt`）覆盖 3 条关键路径：

1. 主屏：加载 → 显示诗句与标题 → 点收藏 → 状态翻转
2. 主屏：点「换一句」→ 切换到另一条，且**断言未发起网络请求**（P1 的核心验收）
3. 详情页：展示标题、作者与全文

> **注意**：instrumented test 需设备或模拟器。本地开发环境无 AVD，
> 该测试由 CI 的 `ui-test` job（`reactivecircus/android-emulator-runner`）执行。

### 7.4 验收门槛

`assembleDebug` / `testDebugUnitTest` / `lintDebug` / `connectedDebugAndroidTest` **四关全绿**才算完成。

---

## 8. 问题 → 修法 → 验收 对照表

| # | 修法 | 验收标准 |
|---|---|---|
| P1 | 拆分为「换一句」(历史随机) + 「刷新」(API) | UI 测试断言：点「换一句」后句子 id 改变且**未发起网络请求** |
| P2 | 小时→分钟换算 + `coerceAtLeast(15)` | 单测：0.25h→15min、0.5h→30min、1h→60min；设置选 15 分钟不崩 |
| P3 | 扁平去重集合 | 单测断言 `titles` 零重复 |
| P4 | 补齐 38 项 | 单测断言 38 项全部存在 |
| P5 | 精确 span 高亮 | 单测：短句在含标点全文中的 range 精确到字符 |
| P6 | 判定逻辑修正（规则1/2/3 三级，规则3 带整齐否决） | 单测：`detect("好事近·xxx", ...)` == CI；`detect("春晓", 整齐正文)` == POEM |
| P7 | CompositionLocal 字体 | UI 测试：选字体后主屏文本字体变化 |
| P8 | 删除 hashCode 键与 WidgetConfig | 代码审查：无 `hashCode()` 作配置键 |
| P9 | 移除 AppCompatDelegate 死代码 | 代码审查 + API 24 设备切换语言生效 |
| P10 | 统一 Hilt 注入 | 代码审查：无手写 Retrofit object |
| P11 | keystore.properties + CI secrets | 代码审查：无明文密码；CI release 构建成功 |
| P12 | lint 阻断 | 故意引入 lint 错误 → CI 红 |
| P13 | 删死代码、启用 `deleteOldData` | 代码审查 + 单测：超出上限的记录被清理 |
| P14 | `exportSchema=true` | `core/data/schemas/` 入库 |
| P15 | `LineFormatter` 唯一实现 | 代码审查：无重复换行逻辑 |
| P16 | 单测 + UI 测试 + CI emulator | 四关全绿 |
| P17 | 删 `isFromWidget` | 代码审查 |
| P22 | 判定规则3 加「句式整齐则否决」 | 单测：`detect("春晓", "春眠不觉晓，处处闻啼鸟。\n夜来风雨声，花落知多少。")` == POEM |
| P23 | 收敛 gradle.properties 内存配额 | 本地构建不再出现 0% CPU 长时间无输出 |

---

## 9. 实施阶段（每阶段独立可合并、CI 绿）

| 阶段 | 内容 | 出口条件 |
|---|---|---|
| **0. 基线** | 建分支 `refactor/v2`；**重写 git 历史移除 `jks/jz.jks`**；补 `keystore.properties` 与 `.gitignore`；CI 改 lint 阻断 + 生成 lint baseline；workflow 收敛为 2 个 | CI 绿，且 release 能用 secrets 签名；仓库历史中不再含 keystore |
| **0.5 工具链升级** | Kotlin / Compose BOM / AGP / 依赖库升到当前稳定版（**先于重构**，避免新写的 Compose 代码二次返工）；独立 PR | 升级后 `assembleDebug` + `testDebugUnitTest` 绿，现有功能行为不变 |

#### 阶段 0.5 目标版本（均为已核实的最新稳定版）

> **执行结论（2026-12-03）**：工具链升级**仍待做**，本轮维持已验证可构建的组合
> （AGP 8.13.0 / Gradle 8.13 / Kotlin 2.0.21 / Compose BOM 2024.10.01）。
> 但**序列化换栈已单独完成**（kotlinx-serialization + converter 2.11.0），
> 它不依赖 AGP 9。AGP 9 迁移的阻塞点与实测结论见下方「专项调研结论」。
>
> 下表保留为该专项的目标版本参考。

#### 专项调研结论（2026-12-03 实测，供后续实施参考）

| # | 结论 |
|---|---|
| 1 | AGP 9.5.3 + Gradle 9.6.0 可用，但 `android { }` 必须用新 DSL：`kotlinOptions` → `kotlin { compilerOptions { jvmTarget } }`；`android.applicationVariants.configureEach` → `androidComponents.onVariants { variant -> ... }` |
| 2 | **主要阻塞**：`kotlin-android` 插件（Kotlin 2.2.21 与 2.5.0 均如此）会把 AGP 的 `android` 扩展强转为旧的 `com.android.build.gradle.BaseExtension`，而 AGP 9 新 DSL 下它是 `ApplicationExtensionImpl` → `ClassCastException`。**必须改用 AGP 9 的内建 Kotlin**（`android.builtInKotlin=true`），并移除 `kotlin-android` / `kotlin-compose` 插件 |
| 3 | `android.builtInKotlin=false` 在 AGP 9.5.3 下**已不生效**（该开关被移除） |
| 4 | Hilt 与 KSP 必须在**同一 scope** 声明，否则报 `KSP plugin ... task class could not be found`（Dagger #3965） |
| 5 | `core-ktx 1.19+` 等新库要求 **AGP 9.1+**，与 AGP 8.x 不兼容 |
| 6 | `compileSdk` 需 37（本地仅有新式命名的 `platforms/android-37.0`，AGP 9 可识别；AGP 8.13 找不到 `android-37`） |
| 7 | Compose BOM 2026.12.00 / Material3 1.5 的 API 变更需逐页核对（`TopAppBar` 等实验 API 有变动风险） |
| 8 | 迁移后仍需处理：内建 Kotlin 下 KSP 与 Hilt 的 processor 配置、Compose 编译器插件的等价物 |

| 库 | 当前 | 目标 | 备注 |
|---|---|---|---|
| AGP | 8.13.0 | **8.13.2** | 8.x 线最新；**不升 9.x**（AGP 9 是大版本，DSL 与内建 Kotlin 支持变化大，对本项目收益低于风险） |
| Kotlin | 2.0.21 | **2.5.0** | |
| KSP | 2.0.21-1.0.25 | **2.3.14** | KSP2 独立版本线（其自身以 Kotlin 2.4.0 编译，支持 Kotlin 2.5.0） |
| Compose BOM | 2024.10.01 | **2026.11.01** | 带来 Material3 1.5.0 / compose-ui 1.13.0 |
| compileSdk / targetSdk | 37 / 36 | **36 / 36** | 修 P18；与 CI 的 api-level 36 对齐 |
| Room | 2.6.1 | **2.8.5** | 新增 `room-testing` 2.8.5 |
| WorkManager | 2.9.1 | **2.12.0** | |
| Glance | 1.1.0 | **1.2.0** | |
| Navigation Compose | *（传递依赖，未显式声明）* | **2.10.2** | 补显式声明，消除依赖收敛隐患 |
| Lifecycle | 2.8.3 | **2.11.1** | |
| Hilt | 2.51.1 | **2.60.1** | hilt-navigation-compose / hilt-work 同升 1.4.0 |
| Retrofit | 2.11.0 | **3.0.0** | 配 `retrofit2-kotlinx-serialization-converter` 3.0.0 |
| OkHttp | 4.12.0 | **5.5.1** | |
| Gson | 2.11.0 | **移除** | 换 `kotlinx-serialization-json` 1.13.0 |
| coroutines | 1.8.1 | **1.11.0** | 新增 `kotlinx-coroutines-test` 1.11.0 |
| DataStore | 1.1.1 | **1.3.0** | |
| core-ktx / appcompat / material | 1.13.1 / 1.7.0 / 1.12.0 | **1.19.1 / 1.8.0 / 1.14.0** | ⚠️ 这三个库要求 AGP 9.1+，与"不升 AGP 9"冲突，需同步取舍 |
| activity-compose | 1.9.0 | **1.13.0** | |
| startup | 1.1.1 | **1.2.0** | |
| androidx-junit | 1.2.1 | **1.3.0** | |
| composeTesting（独立版本号） | 1.6.8 | **删除该版本引用** | 改由 Compose BOM 统一管理 |
| **新增** | — | **turbine 1.2.1**、**room-testing**、**kotlinx-coroutines-test** | 测试基建 |

**升级节奏**：分 A/B/C 三步，每步跑 `assembleDebug` + `testDebugUnitTest` 验证后才进下一步——
A. androidx 库全家桶 → B. Kotlin + KSP → C. 序列化换栈（kotlinx-serialization + Retrofit 3 + OkHttp 5）。
| **1. 护栏** | 建 3 个 Gradle 模块骨架；`:core:model` 迁入纯逻辑（`PoemType`/`PoemFormatter`/新 `LineFormatter`/`Highlighter`）；补齐单测 | `:core:model` 单测全绿；`:app` 行为不变 |
| **2. 数据层** | 换 kotlinx-serialization；拆 Repository；统一 DataStore；删 `WidgetConfig`/`WidgetSize`；Converters 改 JSON + Room destructive migration；`exportSchema=true` | 单测（Converter/DAO）绿；Room schema 与设计一致 |
| **3. 功能修复** | P1 换一句/刷新；P2 周期换算；P5/P6 高亮与判定；P7 字体接通；P9 语言统一；P15 换行统一；P13 清理上限（新增设置项） | 单测 + 手工验收清单全过 |
| **4. 小组件与收尾** | 小组件按全局配置渲染；点击语义；P10/P11/P12 收口；README 重写；删除全部死代码 | CI 四关全绿 |

> **阶段 0.5 放在重构之前**的理由：阶段 3 会新写大量 Compose / Glance 代码，若等重构完成再升级，这些代码要改第二遍。先升级能让新代码直接基于新 API 写；升级是独立 PR，出问题可单独回滚。

> **每阶段执行前**：按 `CLAUDE.md` 要求对被修改的符号跑 `gitnexus_impact({target, direction:"upstream"})`，HIGH/CRITICAL 风险需先报告再动手；提交前跑 `gitnexus_detect_changes()` 核对影响范围。

---

## 10. 风险

| 风险 | 影响 | 缓解 |
|---|---|---|
| Glance 不支持自定义 ttf 字体 | 小组件无法应用自定义字体 | 已在 §5.3.4 明确边界并修正文案 |
| 放弃「每实例独立小组件配置」 | 功能收缩 | 依据 D-08；README 同步说明 |
| `ci_titles.json` 在 APK 中未正确打包 | 运行期 `getResourceAsStream` 返回 null | **单测断言资源可加载**（§7.1） |
| emulator CI 增加约 5–10 分钟 | CI 时长上升 | 单独 job，与构建 job 并行 |
| lint 转为阻断后 CI 立刻红 | 首次提交需先建 baseline | 阶段 0 已安排 |
| Room `Converters` 双格式兼容遗漏边界 | 老数据读取异常 | 单测覆盖 JSON / `\|\|\|` / 空串三种输入 |
| `jks/jz.jks` 仍在 git 历史中 | 密钥泄露风险未彻底消除 | **已确认重写历史**（阶段 0 执行 `git filter-repo --path jks --invert-paths`）；需 `git push --force --tags` 同步远端 |

---

## 11. 最终确认（2026-12-03，用户已拍板）

1. **重写 git 历史**：✅ 同意 —— 彻底移除 `jks/jz.jks`，不再保留在历史中
2. **版本大升级**：✅ 纳入本轮 —— 已前移为阶段 0.5
3. **立即开工**：✅ 从阶段 0 开始执行
4. **数据兼容**：✅ **忽略旧用户，不做兼容** —— Room destructive migration、DataStore 换新 key、不做双格式读取，一切按"当前最合适的正确方案"执行

---

## 附录 A：词牌库补齐清单（38 项，验收锚点）

```
一丛花令 三姝媚 东风第一枝 中兴乐 传言玉女 夜合花 婆罗门引 寿楼春
帝台春 庆春宫 归田乐 拜星月慢 月上海棠 望春楼 桃源忆故人 洞仙春
洞仙歌 浪淘沙 浪淘沙令 潇湘夜雨 琐窗寒 瑞鹤仙 瑞龙吟 石州慢 破阵乐
祝英台近 解语花 调笑令 迷神引 醉蓬莱 采茶歌 采莲令 采莲子 金盏子
隔浦莲近拍 雨中慢 雨中花 霜天晓角
```

## 附录 B：现有词牌库实测统计（清洗前基线）

| 集合 | 声明条数 | 去重后 | 问题 |
|---|---|---|---|
| `CI_TITLES_2_CHAR` | 206 | 161 | 与其它集合大量重叠 |
| `CI_TITLES_3_CHAR` | 642 | 569 | 含 9 个二字词牌 |
| `CI_TITLES_4_CHAR` | 623 | 520 | **含 510 条长度 ≤ 3**，基本是复制粘贴产物 |
| `CI_TITLES_MULTI` | 146 | 145 | 全为「词牌·副标题」，拆出 75 个裸词牌且与其它集合重复 |
| `CI_TITLE_VARIANTS` | 247 键 / 541 值 | 515 | 与前三者高度重复 |
| **合计** | **2158** | **1356** | **虚高 802（37%）** |

重复最多的词牌（各出现 4 次）：`哨遍 山花子 步蟾宫 少年游 醉花阴 金缕曲 小重山 江城子 高阳台 应天长 感皇恩 后庭花 生查子 …`

---

## 附：与既有 spec 的关系

| 既有文档 | 状态 | 与本方案的关系 |
|---|---|---|
| `2026-04-05-jizhi-mvi-refactor-design.md` | 已实施（`5927e5e`） | **已归档**。本方案不修改它；MVI 骨架在其基础上继续演进（§5.3.1 补齐一致性） |
| `2026-04-03-widget-update-design.md` | 已实施 | **已归档**。周期更新机制在 §5.4 修正 P2 |
| `2026-04-03-widget-update-plan.md` | 已执行 | **已归档** |

---

## 附：执行记录（2026-12-03）

### 实际提交

| 提交 | 内容 |
|---|---|
| `4936df6` | 阶段 0：签名移出代码、CI 加 emulator job、release.yml 重写、`compileSdk` 36、lint 阻断、**历史重写清除明文密码** |
| `028a18c` | 阶段 1：`:core:model` 模块、词牌库搬进资源、31 个单测 |
| `58f4fd4` | 阶段 2+3：`:core:data` 模块、P1/P2/P5/P7/P8/P9/P10/P13/P14/P17 修复、41 个单测 |
| `042125e` | P15 换行统一、P16 UI 测试、README 重写、Repository 抽接口 |
| `cbe32cb` | 序列化换栈 kotlinx-serialization + proguard 清理 |

### 与原设计的差异

| 项 | 原设计 | 实际 | 原因 |
|---|---|---|---|
| 工具链升级 | 阶段 0.5，AGP 8.13.2 | **未做** | AGP 9 强制新 build DSL，且 `core-ktx 1.19+` 要求 AGP 9.1+，两者绑定；拆为独立专项 |
| 序列化换栈 | 阶段 0.5 的 C 步 | **已完成**（`cbe32cb`） | 查明 converter 2.11.0 与现有 Retrofit 配套，无需升 Retrofit/OkHttp，故独立于工具链升级完成 |
| Repository 拆分 | `SentenceService` / `WidgetCache` / `SettingsRepository` 三分 | `SentenceRepository`(接口) + `DefaultSentenceRepository` + `WidgetCache` + `WidgetPreferences` | 抽接口是为 UI 测试可注入 Fake；`WidgetPreferences` 已承担原 `SettingsRepository` 的职责 |
| UI 测试基建 | Hilt `@TestInstallIn` + Fake | **手工构造 ViewModel + Fake**，无 Hilt 测试基建 | 更简单，且完全避免真实网络请求 |
| 数据兼容 | 「忽略旧用户，不做兼容」 | 一致：Room v1→2 destructive migration，Converters 直接改 JSON | — |

### 拆分出的独立专项

| 专项 | 内容 | 状态 |
|---|---|---|
| AGP 9 / Gradle 9 迁移 | 见 §9「专项调研结论」的 8 条实测结论 | **待做**，阻塞点已查明（必须切内建 Kotlin） |
| 远端历史清理 | `origin/master` 与两个 tag 仍指向含明文口令的旧 commit | **待决**（用户决定暂不动 master） |

### 代码审查修复（2026-12-03）

一次全仓审查报出 10 个问题（8 important + 2 nit）与 4 个额外项，全部已修：

| 问题 | 修法 |
|---|---|
| 诗/词判定传入的是**短句**（单行），导致「句式整齐」护栏永不生效，同形诗名（春晓/相思…）被误判为词 | 改传**全文** `originContentList.joinToString("\n")` |
| 小组件进入触发**两次加载**，第二次网络请求覆盖小组件句子（离线时整屏变错误页） | `pendingWidgetLaunch: Boolean` → `widgetLaunchToken: Int`（只增不减，`LaunchedEffect` 不再重启）；删除 `onWidgetLoadComplete` 回调链 |
| 定时任务反复 REPLACE 同一句，**抹掉收藏标记**并刷新 `createdAt` | 插入前先查旧行，保留 `isFavorite` 与原 `createdAt` |
| 历史裁剪 `deleteOldData` **连收藏项一起删** | SQL 加 `WHERE isFavorite = 0` |
| 应用级字体**运行期不生效**（`remember` 缓存 + `runBlocking` 主线程读盘，ANR 风险） | 改为订阅 `getSelectedFontOptionFlow()`，`MainActivity` 用 `collectAsStateWithLifecycle` |
| 切语言后**界面不立即更新**（同 Activity 内 `onResume` 不触发） | 新增 `SettingSideEffect.RecreateActivity`，切换后重建 Activity |
| 「自定义颜色」入口是**死路**（状态只被设值、无人消费） | 补 `CustomColorDialog` + `core:model` 的 `ColorParser`（含单测） |
| 详情页丢了 Intent 兜底通道，`IntentDataHolder` 成死代码 | 改为回退到**小组件缓存**；删除 `IntentDataHolder` 与全部未用的 `Constants.EXTRA_*` |
| 主屏与仓库各写一份实体映射，主屏**漏了朝代「代」字后缀**（【宋代】vs【宋】） | 映射收敛到 `core/data` 的 `SentenceData.toEntity()` |
| Glance 按**字体 id** 匹配**字族名**（`sans_serif` ≠ `sans-serif`），无衬线体永远落到衬线 | 映射表改为按 id 匹配，补 `default` 分支 |
| `as` 强转（违反 AGENTS.md 架构规则 2） | `getSystemService(Class)` + `Context.findActivity()` |
| 绕过 Hilt 手动 new（违反架构规则 1） | `WidgetPreferences`/`WidgetCache` 加 `@Inject @Singleton`；ViewModel 构造注入；Composable 不再碰数据层（换行模式改由 ViewModel 订阅后写入 State） |
| `core/model/Sentence.kt` 领域模型**无人引用** | 删除 |
| 4 份 `AGENTS.md` 严重过时（仍列出已删除的 Activity / `PoemType.kt` / `JinrishiciClient` 等） | 重写根 + ui 两份；`data`/`di` 两份（目录已迁走）合并为 `core/data/AGENTS.md`；新增 `core/model/AGENTS.md` |

### 已知未验证项

- **UI 测试未在本地运行** —— 本地无 AVD / 无设备，只能由 CI 的 `ui-test` job 执行
- **GitNexus MCP 未连接** —— `gitnexus_impact` / `gitnexus_detect_changes` 本轮无法执行，
  改以 `git diff --stat` 核对影响面 + 编译/单测/lint 验证替代
- **远端未推送** —— 执行期间 github.com 不可达（连接超时），`refactor/v2` 尚未推送到 origin

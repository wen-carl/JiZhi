package com.jizhi.widget.glance

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.padding
import androidx.glance.text.FontFamily
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.jizhi.LocaleManager
import com.jizhi.R
import com.jizhi.core.data.db.JiZhiDatabase
import com.jizhi.core.data.db.toDomain
import com.jizhi.core.data.prefs.DefaultWidgetPreferences
import com.jizhi.core.data.prefs.WidgetSnapshot
import com.jizhi.core.model.FontId
import com.jizhi.core.model.LineFormatter
import com.jizhi.ui.SentenceText
import com.jizhi.ui.main.DefaultSentences
import com.jizhi.ui.main.MainActivity
import com.jizhi.ui.theme.Spacing
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class SentenceGlanceWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val preferences = DefaultWidgetPreferences(context)

        // 小组件不在 Activity 里，拿不到 attachBaseContext 改过的 locale ——
        // 这里按应用内设置的语言重新包一层，取文案才不会串语言
        val localizedContext = LocaleManager.updateLocaleContext(context)

        // 所有配置均为全局一份 —— 不按 GlanceId 分实例存储
        // （GlanceId.hashCode() 跨进程/重建不稳定，会导致多实例互相串配置）
        //
        // 一次快照读完小组件要用的全部配置：5 项设置 + 当前诗的 id
        // 都在同一份存储里，读一遍就够；而且这些值来自同一时刻，
        // 不会渲染出「新字体 + 旧颜色」的新旧混搭。
        val snapshot = preferences.getWidgetSnapshot()

        val widgetData = loadWidgetData(localizedContext, snapshot)

        provideContent {
            GlanceTheme {
                SentenceWidgetContent(
                    context = localizedContext,
                    widgetData = widgetData,
                    textColor = snapshot.textColor,
                    backgroundColor = snapshot.backgroundColor,
                    textSize = snapshot.textSize,
                    fontFamily = snapshot.fontId
                )
            }
        }
    }

    /**
     * 取要渲染的那首诗
     *
     * 诗与收藏状态一律以 Room 为准 —— 这里只按快照里的 id 去库里取，
     * 小组件与 App 内看到的因此永远是同一首。
     *
     * Glance 无法使用 Hilt 注入，走 `JiZhiDatabase.getInstance()` 拿单例
     * （与 DI 图里注入的是同一份）。查询放在 IO 线程 —— Room 不许在主线程查库。
     */
    private suspend fun loadWidgetData(context: Context, snapshot: WidgetSnapshot): WidgetData {
        val sentence = withContext(Dispatchers.IO) {
            val id = snapshot.currentSentenceId
            if (id.isEmpty()) {
                null
            } else {
                JiZhiDatabase.getInstance(context).sentenceDao().getSentenceById(id)?.toDomain()
            }
        }

        if (sentence != null) {
            return WidgetData(
                content = LineFormatter.format(
                    sentence.content,
                    snapshot.lineBreakMode,
                    estimateCharsPerLine(snapshot.textSize)
                ),
                title = SentenceText.title(context, sentence.title),
                dynastyAuthor = SentenceText.dynastyAuthor(context, sentence.dynasty, sentence.author)
            )
        }

        // 没有当前诗（首次安装、还没落过库）—— 先给内置的一句
        val default = DefaultSentences.withInfo(context).random()
        return WidgetData(
            content = default.content,
            title = default.title,
            dynastyAuthor = SentenceText.dynastyAuthor(context, default.dynasty, default.author)
        )
    }
}

@Composable
private fun SentenceWidgetContent(
    context: Context,
    widgetData: WidgetData,
    textColor: Int,
    backgroundColor: Int,
    textSize: Int,
    fontFamily: String
) {
    val bg = Color(backgroundColor)
    val contentColor = Color(textColor)
    val metaColor = Color(textColor).copy(alpha = 0.65f)
    // 传入的是字体 **id**（default / sans_serif / serif / monospace / custom_N），
    // 不是字族名。自定义 ttf 不被 Glance 支持，退回衬线。
    val fontFamilyGlance: FontFamily = when (fontFamily) {
        FontId.SANS_SERIF -> FontFamily.SansSerif
        FontId.MONOSPACE -> FontFamily.Monospace
        FontId.SERIF -> FontFamily.Serif
        FontId.DEFAULT -> FontFamily.SansSerif
        else -> FontFamily.Serif
    }

    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(bg)
            .cornerRadius(16.dp)
            .clickable(
                actionStartActivity(
                    Intent(context, MainActivity::class.java)
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = Spacing.md),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = widgetData.content,
                style = TextStyle(
                    color = ColorProvider(contentColor),
                    fontSize = (textSize + 2).sp,
                    fontFamily = fontFamilyGlance,
                    textAlign = TextAlign.Center
                )
            )

            Spacer(modifier = GlanceModifier.padding(vertical = 10.dp))

            Text(
                text = context.getString(R.string.format_title_poem, widgetData.title),
                style = TextStyle(
                    color = ColorProvider(metaColor),
                    fontSize = (textSize - 1).sp,
                    fontFamily = fontFamilyGlance
                )
            )

            Text(
                text = "${widgetData.dynastyAuthor}",
                style = TextStyle(
                    color = ColorProvider(metaColor.copy(alpha = 0.5f)),
                    fontSize = (textSize - 3).sp,
                    fontFamily = fontFamilyGlance
                )
            )
        }
    }
}

private data class WidgetData(
    val content: String,
    val title: String,
    val dynastyAuthor: String
)

/**
 * 小组件正文可用的宽度（dp）
 *
 * 小组件宽度由桌面决定（`widget_glance_info.xml` 里 minWidth 110dp、
 * maxWidth 530dp），Glance 侧拿不到当前实际宽度，只能按常见的中等宽度估算。
 */
private const val WIDGET_CONTENT_WIDTH_DP = 150

/**
 * 估算一行能放下几个字
 *
 * 小组件跑在 Glance 里，没有 Compose 的文本测量能力，量不到真实像素宽度，
 * 只能按「宽度 ÷ 字号」估算。字号是设置项、会被用户改大改小，
 * 所以估算必须跟着字号走 —— 此前固定写死 15，字号调大后每行就放不下了。
 *
 * @param textSize 用户设置的正文基准字号，正文实际字号是它 +2
 */
private fun estimateCharsPerLine(textSize: Int): Int =
    (WIDGET_CONTENT_WIDTH_DP / (textSize + 2)).coerceIn(4, 12)

class SentenceGlanceWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = SentenceGlanceWidget()
}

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
import com.jizhi.Constants
import com.jizhi.LocaleManager
import com.jizhi.R
import com.jizhi.core.data.prefs.DataStoreManager
import com.jizhi.core.data.prefs.DefaultWidgetPreferences
import com.jizhi.core.model.LineBreakMode
import com.jizhi.core.model.LineFormatter
import com.jizhi.ui.SentenceText
import com.jizhi.ui.main.DefaultSentences
import com.jizhi.ui.main.MainActivity

class SentenceGlanceWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val preferences = DefaultWidgetPreferences(context)

        // 小组件不在 Activity 里，拿不到 attachBaseContext 改过的 locale ——
        // 这里按应用内设置的语言重新包一层，取文案才不会串语言
        val localizedContext = LocaleManager.updateLocaleContext(context)

        // 所有配置均为全局一份 —— 不按 GlanceId 分实例存储
        // （GlanceId.hashCode() 跨进程/重建不稳定，会导致多实例互相串配置）
        val textColor = preferences.getWidgetTextColor()
        val backgroundColor = preferences.getWidgetBackgroundColor()
        val lineBreakMode = preferences.getLineBreakMode()
        val textSize = preferences.getWidgetTextSize()
        val fontFamily = preferences.getSelectedFontId()

        val widgetData = loadWidgetData(localizedContext, lineBreakMode)

        provideContent {
            GlanceTheme {
                SentenceWidgetContent(
                    context = localizedContext,
                    widgetData = widgetData,
                    textColor = textColor,
                    backgroundColor = backgroundColor,
                    textSize = textSize,
                    fontFamily = fontFamily
                )
            }
        }
    }

    private suspend fun loadWidgetData(context: Context, lineBreakMode: LineBreakMode): WidgetData {
        val cachedData = DataStoreManager.getWidgetCacheData(context)

        return if (cachedData.content.isNotEmpty()) {
            WidgetData(
                content = LineFormatter.format(cachedData.content, lineBreakMode, 15),
                title = SentenceText.title(context, cachedData.title),
                dynastyAuthor = SentenceText.dynastyAuthor(context, cachedData.dynasty, cachedData.author)
            )
        } else {
            val default = DefaultSentences.withInfo(context).random()
            WidgetData(
                content = default.content,
                title = default.title,
                dynastyAuthor = SentenceText.dynastyAuthor(context, default.dynasty, default.author)
            )
        }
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
        "sans_serif", "sans-serif" -> FontFamily.SansSerif
        "monospace" -> FontFamily.Monospace
        "serif" -> FontFamily.Serif
        "default" -> FontFamily.SansSerif
        else -> FontFamily.Serif
    }

    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(bg)
            .cornerRadius(16.dp)
            .clickable(
                actionStartActivity(
                    Intent(context, MainActivity::class.java).apply {
                        putExtra(Constants.EXTRA_FROM_WIDGET, true)
                    }
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 16.dp),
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

class SentenceGlanceWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = SentenceGlanceWidget()
}

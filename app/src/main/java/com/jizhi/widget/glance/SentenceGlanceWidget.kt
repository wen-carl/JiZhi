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
import com.jizhi.data.LineBreakMode
import com.jizhi.data.PoemFormatter
import com.jizhi.data.WidgetPreferences
import com.jizhi.data.getDefaultSentencesWithInfo
import com.jizhi.data.local.DataStoreManager
import com.jizhi.ui.main.MainActivity

class SentenceGlanceWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val preferences = WidgetPreferences(context)

        val widgetConfig = preferences.getWidgetConfig(id.hashCode())
        val textColor = preferences.getWidgetTextColor()
        val backgroundColor = preferences.getWidgetBackgroundColor()
        val lineBreakMode = preferences.getLineBreakMode()

        val widgetData = loadWidgetData(context, lineBreakMode)

        provideContent {
            GlanceTheme {
                SentenceWidgetContent(
                    context = context,
                    widgetData = widgetData,
                    textColor = textColor,
                    backgroundColor = backgroundColor,
                    textSize = widgetConfig?.textSize ?: 16,
                    fontFamily = widgetConfig?.fontFamily ?: "default"
                )
            }
        }
    }

    private suspend fun loadWidgetData(context: Context, lineBreakMode: LineBreakMode): WidgetData {
        val cachedData = DataStoreManager.getWidgetCacheData(context)

        return if (cachedData.content.isNotEmpty()) {
            WidgetData(
                content = PoemFormatter.format(cachedData.content, lineBreakMode, 15),
                title = cachedData.title.ifEmpty { "诗词" },
                dynastyAuthor = "【${cachedData.dynasty.ifEmpty { "未知" }}】${cachedData.author.ifEmpty { "未知" }}"
            )
        } else {
            val default = getDefaultSentencesWithInfo().random()
            WidgetData(
                content = default.content,
                title = default.title,
                dynastyAuthor = "【${default.dynasty}】${default.author}"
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
    val fontFamilyGlance: FontFamily = when (fontFamily) {
        "serif" -> FontFamily.Serif
        "monospace" -> FontFamily.Monospace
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
                text = "《${widgetData.title}》",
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

package com.jizhi.ui.main

import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.rememberNavController
import com.jizhi.LocaleManager
import com.jizhi.core.data.prefs.WidgetPreferences
import com.jizhi.ui.navigation.JiZhiNavGraph
import com.jizhi.ui.navigation.NavRoutes
import com.jizhi.ui.theme.JiZhiTheme
import com.jizhi.ui.theme.ThemeManager
import com.jizhi.ui.theme.rememberAppFontFamily
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private var lastLanguage: String? = null

    @Inject
    lateinit var widgetPreferences: WidgetPreferences

    override fun attachBaseContext(newBase: Context) {
        val locale = LocaleManager.getLocale(newBase)
        val config = Configuration(newBase.resources.configuration)
        config.setLocale(locale)
        val context = newBase.createConfigurationContext(config)
        super.attachBaseContext(context)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        lastLanguage = LocaleManager.getLanguageSetting(this)

        setContent {
            // 应用级字体：订阅设置里选定的字体，换字体后立即生效
            val fontOption by widgetPreferences.getSelectedFontOptionFlow()
                .collectAsStateWithLifecycle(initialValue = null)
            val themeConfig by ThemeManager.config.collectAsStateWithLifecycle()

            JiZhiTheme(
                themeConfig = themeConfig,
                fontFamily = rememberAppFontFamily(fontOption)
            ) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    val navController = rememberNavController()
                    JiZhiNavGraph(
                        navController = navController,
                        startDestination = NavRoutes.MAIN
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        val currentLanguage = LocaleManager.getLanguageSetting(this)
        if (lastLanguage != null && lastLanguage != currentLanguage) {
            lastLanguage = currentLanguage
            recreate()
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        lastLanguage = LocaleManager.getLanguageSetting(this)
    }
}

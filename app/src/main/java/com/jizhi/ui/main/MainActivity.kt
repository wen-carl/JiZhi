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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.navigation.compose.rememberNavController
import com.jizhi.Constants
import com.jizhi.LocaleManager
import com.jizhi.ui.navigation.JiZhiNavGraph
import com.jizhi.ui.navigation.NavRoutes
import com.jizhi.ui.theme.JiZhiTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private var lastLanguage: String? = null

    var pendingWidgetLaunch by mutableStateOf(false)
        private set

    fun resetWidgetLaunch() {
        pendingWidgetLaunch = false
    }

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

        val fromWidget = intent.getBooleanExtra(Constants.EXTRA_FROM_WIDGET, false)
        if (fromWidget) {
            pendingWidgetLaunch = true
        }

        setContent {
            JiZhiTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    val navController = rememberNavController()
                    JiZhiNavGraph(
                        navController = navController,
                        startDestination = NavRoutes.MAIN,
                        mainActivity = this@MainActivity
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
        val fromWidget = intent.getBooleanExtra(Constants.EXTRA_FROM_WIDGET, false)
        if (fromWidget) {
            pendingWidgetLaunch = true
        }
    }
}

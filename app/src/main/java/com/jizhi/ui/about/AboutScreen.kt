package com.jizhi.ui.about

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import android.widget.Toast
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jizhi.R
import com.jizhi.ui.findActivity
import kotlinx.coroutines.flow.collectLatest

/**
 * 关于页
 *
 * 页面结构在 [AboutContent]，这里只做装配：
 * 订阅状态、收副作用、摆顶栏。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutScreen(
    viewModel: AboutViewModel,
    onNavigateBack: () -> Unit = {}
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        viewModel.sideEffect.collectLatest { effect ->
            when (effect) {
                is AboutSideEffect.OpenUrl -> context.openExternalUrl(effect.url)
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.about_title)) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent
                ),
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.content_description_back_alt)
                        )
                    }
                }
            )
        }
    ) { paddingValues ->
        AboutContent(
            state = state,
            onIntent = viewModel::processIntent,
            modifier = Modifier.padding(paddingValues)
        )
    }
}

/**
 * 用浏览器打开外部链接
 *
 * 设备上可能一个能处理 ACTION_VIEW 的应用都没有 —— 提示一句，别让 App 崩在这。
 */
private fun Context.openExternalUrl(url: String) {
    // 白名单外的链接一律不打开 —— 下载链接来自接口响应，
    // 直接派发等于让远端决定唤起哪个 App（见 [ExternalUrl]）
    if (!ExternalUrl.isAllowed(url)) {
        Log.w("AboutScreen", "拒绝打开不在白名单里的链接：$url")
        Toast.makeText(this, R.string.error_open_link_failed, Toast.LENGTH_SHORT).show()
        return
    }
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
    try {
        val activity = findActivity()
        if (activity != null) {
            activity.startActivity(intent)
        } else {
            startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    } catch (e: ActivityNotFoundException) {
        // 设备上没有任何能处理 ACTION_VIEW 的应用 ——
        // 记一笔日志并提示一句，别让 App 崩在这
        Log.w("AboutScreen", "没有可打开链接的应用：${e.message}", e)
        Toast.makeText(this, R.string.error_open_link_failed, Toast.LENGTH_SHORT).show()
    }
}

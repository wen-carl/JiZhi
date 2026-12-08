package com.jizhi.ui.about

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.jizhi.R
import com.jizhi.core.data.DataConstants
import com.jizhi.ui.components.AppCard
import com.jizhi.ui.components.GroupDivider
import com.jizhi.ui.components.SectionHeader
import com.jizhi.ui.components.SettingRow
import com.jizhi.ui.theme.AppShapes
import com.jizhi.ui.theme.Spacing

/**
 * 关于页正文
 *
 * 页头给应用图标与版本信息，下面分两块：
 *
 * - **链接**：介绍页、源代码、开源许可 —— 三行同属一组，装进一张卡片
 * - **检查更新**：独立成卡，副标题与尾部控件按 [UpdateState] 切换
 *
 * 隐私声明不入卡片，也不跟列表一起滚 —— 单独钉在页面底部，水平居中。
 */
@Composable
fun AboutContent(
    state: AboutState,
    onIntent: (AboutIntent) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = Spacing.md, vertical = Spacing.sm)
        ) {
            item { AboutHeader(versionName = state.versionName, buildDate = state.buildDate) }

            item { SectionHeader(stringResource(R.string.about_group_links)) }
            item {
                AppCard {
                    SettingRow(
                        title = stringResource(R.string.about_learn_more),
                        icon = Icons.Filled.Public,
                        trailing = { EndChevron() },
                        onClick = { onIntent(AboutIntent.OpenUrl(DataConstants.GITHUB_PAGES_URL)) }
                    )
                    GroupDivider()
                    SettingRow(
                        title = stringResource(R.string.about_source_code),
                        icon = Icons.Filled.Code,
                        trailing = { EndChevron() },
                        onClick = { onIntent(AboutIntent.OpenUrl(DataConstants.GITHUB_REPO_URL)) }
                    )
                    GroupDivider()
                    SettingRow(
                        title = stringResource(R.string.about_license),
                        icon = Icons.Filled.Description,
                        trailing = { LicenseValue() },
                        onClick = { onIntent(AboutIntent.OpenUrl(DataConstants.GITHUB_LICENSE_URL)) }
                    )
                }
            }

            // 「检查更新」这一组没有组标题（就一个行，加标题反而啰嗦），
            // 但组与组之间仍要留白 —— 否则两张卡片会贴在一起
            item { Spacer(Modifier.height(Spacing.lg)) }
            item {
                AppCard {
                    SettingRow(
                        title = stringResource(R.string.about_check_update),
                        icon = Icons.Filled.SystemUpdate,
                        subtitle = updateSubtitle(state.updateState),
                        trailing = { UpdateTrailing(state = state.updateState, onIntent = onIntent) },
                        // 整行可点 = 重新检查。检查中禁用。
                        // 尾部的「下载」按钮自带点击，会消费掉事件，不会触发这一层。
                        enabled = state.updateState !is UpdateState.Checking,
                        onClick = {
                            onIntent(AboutIntent.CheckUpdate)
                        }
                    )
                }
            }
        }

        // 隐私声明钉在页面底部、水平居中 ——
        // 放在列表里会跟着内容高度走，页面内容一多它就被挤到折线以下。
        //
        // 居中交给外层 Column 的 horizontalAlignment，不给 Text 铺满宽 ——
        // 铺满宽时节点宽度恒等于整行宽，测不出到底左对齐还是居中。
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.md, vertical = Spacing.md),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = stringResource(R.string.about_privacy_statement),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/**
 * 页头 —— 应用图标、名称、版本与一句介绍
 *
 * 图标是纯装饰（名称就在正下方），因此不给它描述文案。
 */
@Composable
private fun AboutHeader(versionName: String, buildDate: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = Spacing.md),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        AppIcon()
        Spacer(Modifier.height(Spacing.sm))
        Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.headlineMedium
        )
        Spacer(Modifier.height(Spacing.sm))
        Text(
            text = stringResource(R.string.about_version_format, versionName, buildDate),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(Spacing.md))
        Text(
            text = stringResource(R.string.about_intro),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/**
 * 应用图标
 *
 * `R.mipmap.ic_launcher` 在 API 26+ 是自适应图标（`<adaptive-icon>`），
 * Compose 的 `painterResource` 只认矢量图与位图，用它会直接抛异常 ——
 * 所以这里按自适应图标的两层自己拼：底 + 面。
 */
@Composable
private fun AppIcon() {
    Box(
        modifier = Modifier
            .size(96.dp)
            .clip(AppShapes.control)
    ) {
        Image(
            painter = painterResource(R.drawable.ic_launcher_background),
            contentDescription = null,
            modifier = Modifier.fillMaxSize()
        )
        Image(
            painter = painterResource(R.drawable.ic_launcher_foreground),
            contentDescription = null,
            modifier = Modifier.fillMaxSize()
        )
    }
}

/**
 * 许可行的尾部 —— 许可证名与右箭头合成一个控件
 *
 * [SettingRow] 的 `value` 与 `trailing` 二者只用其一，
 * 两个都占行的右侧，会把标题挤掉。
 */
@Composable
private fun LicenseValue() {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = LICENSE_NAME,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.width(Spacing.sm))
        EndChevron()
    }
}

/** 检查更新行的副标题 —— 没有状态可讲时不显示 */
@Composable
private fun updateSubtitle(state: UpdateState): String? = when (state) {
    UpdateState.Idle -> null
    UpdateState.Checking -> stringResource(R.string.check_update_checking)
    is UpdateState.Latest -> stringResource(R.string.check_update_latest)
    is UpdateState.Available -> stringResource(R.string.check_update_new_version, state.version)
    is UpdateState.Failed -> stringResource(R.string.check_update_failed)
}

/**
 * 检查更新行的尾部
 *
 * 有新版本时给「下载」按钮，其余时候给一个刷新图标 —— 检查中不可点。
 */
@Composable
private fun UpdateTrailing(state: UpdateState, onIntent: (AboutIntent) -> Unit) {
    if (state is UpdateState.Available) {
        TextButton(onClick = { onIntent(AboutIntent.OpenUrl(state.downloadUrl)) }) {
            Text(stringResource(R.string.update_download))
        }
    } else {
        // 纯装饰：整行已经可点，图标自己不再带点击，
        // 否则两处都能触发「检查更新」，语义重复。
        //
        // 不加额外的右侧内边距 —— SettingRow 把 trailing 贴在行的右边缘，
        // 加了就会比上面几行的右箭头更靠右，两张卡片对不齐。
        Icon(
            imageVector = Icons.Filled.Refresh,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/** 会换页的行尾部的右箭头 */
@Composable
private fun EndChevron() {
    Icon(
        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

/** 许可证名 —— 是许可证标识符，不随语言变化 */
private const val LICENSE_NAME = "Apache-2.0"

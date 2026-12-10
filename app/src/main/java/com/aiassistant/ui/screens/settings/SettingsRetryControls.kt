@file:OptIn(ExperimentalMaterial3Api::class)

package com.aiassistant.ui.screens.settings

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.aiassistant.data.remote.ClientIdentityMode
import com.aiassistant.domain.model.RetryErrorType
import com.aiassistant.domain.model.RetryPolicy
import com.aiassistant.domain.model.RetryRule
import com.aiassistant.ui.components.EchoSwitch
import com.aiassistant.ui.components.EchoSwitchSize
import com.aiassistant.ui.components.EchoSettingRow
import com.aiassistant.ui.components.echoSegmentedButtonBorder
import com.aiassistant.ui.components.echoSegmentedButtonColors
import com.aiassistant.utils.EchoPromptCacheTtl
import com.aiassistant.utils.PersonalizationManager

@Composable
internal fun SettingsRetryControls(manager: PersonalizationManager) {
    // 这是设置页中的可展开面板，必须保存到配置页生命周期，切换子页或重组时不能自动展开。
    var expanded by rememberSaveable { mutableStateOf(true) }
    var streamingEnabled by remember { mutableStateOf(manager.isStreamingEnabled()) }
    var streamingSaveFailed by remember { mutableStateOf(false) }
    var retryEnabled by remember { mutableStateOf(manager.isModelRetryEnabled()) }
    var policy by remember { mutableStateOf(manager.getRetryPolicy()) }
    var backupKeyFallback by remember { mutableStateOf(manager.isBackupKeyFallbackEnabled()) }
    Text("模型连接与错误重试", style = MaterialTheme.typography.titleMedium)
    EchoSettingRow(title = "流式输出", subtitle = "开启后逐步显示回复；关闭后等待完整回复，适用于不支持流式的服务商。对新请求生效。", contentPaddingHorizontal = 0.dp) {
        EchoSwitch(checked = streamingEnabled, onCheckedChange = { enabled ->
            val saved = runCatching { manager.setStreamingEnabled(enabled) }.getOrDefault(false)
            if (saved) streamingEnabled = enabled
            streamingSaveFailed = !saved
        })
    }
    if (streamingSaveFailed) {
        Text("流式输出设置保存失败，请重试。", style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error)
    }
    // 用户可自定义等待首个正文/思考内容的时间，替代固定的 120 秒。
    var timeoutText by rememberSaveable { mutableStateOf(manager.getConnectionTimeoutSeconds().toString()) }
    var timeoutSaveFailed by remember { mutableStateOf(false) }
    val timeoutValue = timeoutText.toIntOrNull()
    val timeoutValid = timeoutValue != null &&
        timeoutValue in PersonalizationManager.MIN_CONNECTION_TIMEOUT_SECONDS..PersonalizationManager.MAX_CONNECTION_TIMEOUT_SECONDS
    EchoSettingRow(
        title = "模型连接超时",
        subtitle = "等待首个正文或思考内容的最长时间：" +
            "${PersonalizationManager.MIN_CONNECTION_TIMEOUT_SECONDS}–${PersonalizationManager.MAX_CONNECTION_TIMEOUT_SECONDS} 秒，" +
            "默认 ${PersonalizationManager.DEFAULT_CONNECTION_TIMEOUT_SECONDS} 秒；超时后按下方重试设置处理，对新请求生效。",
        contentPaddingHorizontal = 0.dp
    ) {
        val fontScale = LocalDensity.current.fontScale
        OutlinedTextField(
            value = timeoutText,
            onValueChange = { value ->
                timeoutText = value.filter(Char::isDigit).take(3)
                timeoutText.toIntOrNull()?.takeIf {
                    it in PersonalizationManager.MIN_CONNECTION_TIMEOUT_SECONDS..PersonalizationManager.MAX_CONNECTION_TIMEOUT_SECONDS
                }?.let { seconds ->
                    val saved = runCatching { manager.setConnectionTimeoutSeconds(seconds) }.getOrDefault(false)
                    timeoutSaveFailed = !saved
                }
            },
            label = { Text("秒", style = MaterialTheme.typography.labelSmall) },
            isError = !timeoutValid,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.width((88 * fontScale.coerceAtLeast(1f)).dp)
        )
    }
    if (!timeoutValid) {
        Text(
            "请输入 ${PersonalizationManager.MIN_CONNECTION_TIMEOUT_SECONDS}–${PersonalizationManager.MAX_CONNECTION_TIMEOUT_SECONDS} 之间的秒数。",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error
        )
    } else if (timeoutSaveFailed) {
        Text("连接超时设置保存失败，请重试。", style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error)
    }
    var promptCachingEnabled by remember { mutableStateOf(manager.isPromptCachingEnabled()) }
    var promptCachingSaveFailed by remember { mutableStateOf(false) }
    var promptCacheTtl by remember { mutableStateOf(manager.getPromptCacheTtl()) }
    EchoSettingRow(
        title = "提示词前缀缓存优化",
        subtitle = "开启后为 Anthropic 发送三断点缓存标记、为 OpenAI/OpenRouter 附带会话路由键，并保持系统前缀稳定以提升命中率；遇不兼容中转可关闭。",
        contentPaddingHorizontal = 0.dp
    ) {
        EchoSwitch(checked = promptCachingEnabled, onCheckedChange = { enabled ->
            val saved = runCatching { manager.setPromptCachingEnabled(enabled) }.getOrDefault(false)
            if (saved) promptCachingEnabled = enabled
            promptCachingSaveFailed = !saved
        })
    }
    if (promptCachingSaveFailed) {
        Text("提示词缓存设置保存失败，请重试。", style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error)
    }
    if (promptCachingEnabled) {
        EchoSettingRow(
            title = "Claude 缓存保留时长",
            subtitle = "默认 5 分钟适合常规连续对话；1 小时适合间歇长篇创作（仅对支持扩展 TTL 的 Claude 接口生效）。",
            contentPaddingHorizontal = 0.dp
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(
                    EchoPromptCacheTtl.FIVE_MINUTES to "5 分钟",
                    EchoPromptCacheTtl.ONE_HOUR to "1 小时"
                ).forEach { (value, label) ->
                    FilterChip(
                        selected = promptCacheTtl == value,
                        onClick = {
                            val saved = runCatching { manager.setPromptCacheTtl(value) }.getOrDefault(false)
                            if (saved) promptCacheTtl = value
                        },
                        label = { Text(label, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }
        }
    }
    var clientIdentityMode by remember { mutableStateOf(manager.getClientIdentityMode()) }
    var clientIdentitySaveFailed by remember { mutableStateOf(false) }
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text("客户端请求标识", style = MaterialTheme.typography.titleSmall)
        Text(
            clientIdentityMode.description + "。对新请求生效，切换时自动释放旧空闲连接。",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            ClientIdentityMode.entries.forEachIndexed { index, mode ->
                val selected = clientIdentityMode == mode
                SegmentedButton(
                    selected = selected,
                    onClick = {
                        val saved = runCatching { manager.setClientIdentityMode(mode) }.getOrDefault(false)
                        if (saved) clientIdentityMode = mode
                        clientIdentitySaveFailed = !saved
                    },
                    shape = SegmentedButtonDefaults.itemShape(
                        index = index,
                        count = ClientIdentityMode.entries.size
                    ),
                    colors = echoSegmentedButtonColors(),
                    border = echoSegmentedButtonBorder(selected)
                ) {
                    Text(mode.label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
        Text(
            "当前发送特征：${clientIdentityMode.previewSummary}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (clientIdentitySaveFailed) {
            Text(
                "客户端请求标识保存失败，请重试。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error
            )
        }
    }
    EchoSettingRow(title = "模型失败后自动重试", subtitle = "总开关：关闭后不自动重连、不自动切换备用 Key；首次失败立即显示原因", contentPaddingHorizontal = 0.dp) {
        EchoSwitch(checked = retryEnabled, onCheckedChange = {
            retryEnabled = it
            manager.setModelRetryEnabled(it)
            policy = manager.getRetryPolicy()
            backupKeyFallback = manager.isBackupKeyFallbackEnabled()
        })
    }
    Text(
        "对话、角色回复及辅助模型共用。次数是首次请求之外的额外尝试；已收到内容或手动停止时不会重发。",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    EchoSettingRow(title = "失败后尝试备用 Key", subtitle = "关闭后只使用第一个已启用 Key；分类开关控制同一 Key 的重试", contentPaddingHorizontal = 0.dp) {
        EchoSwitch(checked = backupKeyFallback, enabled = retryEnabled, onCheckedChange = {
            backupKeyFallback = it
            manager.setBackupKeyFallbackEnabled(it)
        })
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text("按错误类型设置", style = MaterialTheme.typography.titleSmall)
            Text(
                if (expanded) "每个 Key 的额外次数：0–${RetryPolicy.MAX_RETRIES}" else "已折叠；${RetryErrorType.entries.count { policy.rule(it).enabled }} 类错误已开启",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        TextButton(
            onClick = { expanded = !expanded },
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
        ) {
            Text(if (expanded) "收起" else "展开")
        }
    }
    if (expanded && retryEnabled) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            RetryErrorType.entries.forEach { type ->
                RetryRuleCard(
                    modifier = Modifier.fillMaxWidth(),
                    type = type,
                    rule = policy.rule(type),
                    manager = manager,
                    onPolicyChanged = { policy = manager.getRetryPolicy() }
                )
            }
        }
    }
}

@Composable
private fun RetryRuleCard(
    modifier: Modifier,
    type: RetryErrorType,
    rule: RetryRule,
    manager: PersonalizationManager,
    onPolicyChanged: () -> Unit
) {
    var count by rememberSaveable(type) { mutableStateOf(rule.maxRetries.toString()) }
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
        border = androidx.compose.foundation.BorderStroke(
            0.8.dp,
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.42f)
        )
    ) {
        val fontScale = LocalDensity.current.fontScale
        val countField = @Composable {
            OutlinedTextField(
                value = count,
                onValueChange = { value ->
                    count = value.filter(Char::isDigit).take(2)
                    count.toIntOrNull()?.takeIf { it in 0..RetryPolicy.MAX_RETRIES }?.let {
                        manager.saveRetryRule(type, rule.copy(maxRetries = it))
                        onPolicyChanged()
                    }
                },
                label = { Text("次数", style = MaterialTheme.typography.labelSmall) },
                enabled = rule.enabled,
                isError = count.toIntOrNull() !in 0..RetryPolicy.MAX_RETRIES,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.width((76 * fontScale.coerceAtLeast(1f)).dp)
            )
        }
        val toggle = @Composable {
            EchoSwitch(
                checked = rule.enabled,
                size = EchoSwitchSize.Compact,
                onCheckedChange = { enabled ->
                    manager.saveRetryRule(type, rule.copy(enabled = enabled))
                    onPolicyChanged()
                }
            )
        }
        BoxWithConstraints(Modifier.padding(horizontal = 10.dp, vertical = 4.dp)) {
            // 两个控件有稳定的操作宽度；窄屏或大字体时将次数移到下一行。
            if (maxWidth < (280 * fontScale).dp) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(type.label, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                        toggle()
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("额外重试次数", Modifier.weight(1f), style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                        countField()
                    }
                }
            } else {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(type.label, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                    toggle()
                    countField()
                }
            }
        }
    }
}

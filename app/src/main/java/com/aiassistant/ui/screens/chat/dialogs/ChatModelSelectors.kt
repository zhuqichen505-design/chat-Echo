@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)

package com.aiassistant.ui.screens.chat

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.aiassistant.domain.model.ChatModelOption
import com.aiassistant.ui.components.EchoCompactUnifiedDropdownSelector
import com.aiassistant.ui.components.EchoGlassSubPanelShape
import com.aiassistant.ui.components.EchoUnifiedDropdownOptionRow
import com.aiassistant.ui.components.EchoUnifiedDropdownSelector

@Composable
fun ModelSelector(
    currentModel: String,
    availableModels: List<String>,
    onModelSelected: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    EchoCompactUnifiedDropdownSelector(
        expanded = expanded,
        onExpandedChange = { expanded = it },
        modifier = Modifier.padding(top = 2.dp),
        collapsedShape = EchoGlassSubPanelShape,
        expandedShape = EchoGlassSubPanelShape,
        collapsedColor = MaterialTheme.colorScheme.secondaryContainer,
        collapsedContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        collapsedBorder = null,
        headerPadding = PaddingValues(horizontal = 10.dp, vertical = 3.dp),
        minMenuWidth = 220.dp,
        maxMenuHeight = 280.dp,
        header = {
            Icon(
                Icons.Default.AutoAwesome,
                contentDescription = null,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = com.aiassistant.domain.model.ModelDisplayName.format(currentModel).ifBlank { "未选择模型" },
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    ) {
        if (availableModels.isEmpty()) {
            EchoUnifiedDropdownOptionRow(
                selected = true,
                onClick = { expanded = false }
            ) {
                Text(
                    text = com.aiassistant.domain.model.ModelDisplayName.format(currentModel),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        } else {
            availableModels.forEach { model ->
                val isSelected = model == currentModel
                EchoUnifiedDropdownOptionRow(
                    selected = isSelected,
                    onClick = {
                        onModelSelected(model)
                        expanded = false
                    }
                ) {
                    Text(
                        text = com.aiassistant.domain.model.ModelDisplayName.format(model),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Composable
fun ModelSelector(
    currentOption: ChatModelOption?,
    fallbackModel: String,
    availableOptions: List<ChatModelOption>,
    onModelSelected: (ChatModelOption) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val options = remember(currentOption, fallbackModel, availableOptions) {
        val fallback = currentOption ?: ChatModelOption(
            apiConfigId = 0,
            configName = "",
            provider = "",
            apiType = "",
            modelName = fallbackModel
        )
        (availableOptions + fallback)
            .filter { it.modelName.isNotBlank() }
            .distinctBy { "${it.apiConfigId}:${it.modelName}" }
    }
    val currentLabel = currentOption?.modelName ?: fallbackModel

    EchoCompactUnifiedDropdownSelector(
        expanded = expanded,
        onExpandedChange = { expanded = it },
        modifier = Modifier.padding(top = 2.dp),
        collapsedShape = EchoGlassSubPanelShape,
        expandedShape = EchoGlassSubPanelShape,
        collapsedColor = MaterialTheme.colorScheme.secondaryContainer,
        collapsedContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        collapsedBorder = null,
        headerPadding = PaddingValues(horizontal = 10.dp, vertical = 3.dp),
        minMenuWidth = 240.dp,
        maxMenuHeight = 280.dp,
        header = {
            Icon(
                Icons.Default.AutoAwesome,
                contentDescription = null,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = currentLabel.shortModelLabel(),
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    ) {
        if (options.isEmpty()) {
            EchoUnifiedDropdownOptionRow(
                selected = false,
                showSelectionIndicator = false,
                onClick = { expanded = false }
            ) {
                Text("暂无可切换模型", style = MaterialTheme.typography.bodySmall)
            }
        } else {
            options.forEach { option ->
                val isSelected = option.sameModelOption(currentOption, currentLabel)
                EchoUnifiedDropdownOptionRow(
                    selected = isSelected,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 5.dp),
                    onClick = {
                        onModelSelected(option)
                        expanded = false
                    }
                ) {
                    ModelOptionText(
                        option = option,
                        selected = isSelected
                    )
                }
            }
        }
    }
}

data class ThinkingEffortOption(
    val value: String,
    val label: String
)

data class ChatTuningProfile(
    val modelLabel: String,
    val temperatureMax: Float,
    val temperatureEnabled: Boolean,
    val thinkingEfforts: List<ThinkingEffortOption>,
    val noThinkingEffortReason: String? = null,
    val forcedThinking: Boolean = false,
    val thinkingToggleEnabled: Boolean = true
)

internal fun chatTuningProfile(
    currentOption: ChatModelOption?,
    fallbackModel: String,
    enableThinking: Boolean
): ChatTuningProfile {
    val modelName = currentOption?.modelName?.ifBlank { null } ?: fallbackModel
    val provider = currentOption?.provider.orEmpty()
    val cap = com.aiassistant.domain.model.ModelCapabilityEngine.resolveCapabilities(modelName, provider)

    val label = when (cap.reasoningProviderType) {
        "deepseek_fixed" -> "DeepSeek 推理"
        "openai" -> "OpenAI 推理"
        "anthropic" -> "Claude 思考"
        else -> if (provider.isNotBlank()) provider else "当前模型"
    }

    val evidence = currentOption?.reasoningCapability
    val apiType = currentOption?.apiType ?: "openai"
    val reasoningPolicy = com.aiassistant.domain.model.ReasoningControls.policy(modelName, evidence)
    val efforts = com.aiassistant.domain.model.ReasoningControls.options(modelName, apiType, evidence)
        .filter { it.enabled }.map { ThinkingEffortOption(it.value, it.label) }

    val reason: String? = null

    val isClaude = apiType.equals("anthropic", ignoreCase = true) || cap.reasoningProviderType == "anthropic" || modelName.lowercase().contains("claude")
    val tempMax = if (isClaude) 1f else 2f
    val tempEnabled = !(enableThinking && (cap.reasoningProviderType == "openai" || cap.reasoningProviderType == "deepseek_fixed"))

    return ChatTuningProfile(
        modelLabel = label,
        temperatureMax = tempMax,
        temperatureEnabled = tempEnabled,
        thinkingEfforts = efforts,
        noThinkingEffortReason = reason,
        forcedThinking = reasoningPolicy.alwaysThinking,
        thinkingToggleEnabled = com.aiassistant.domain.model.ReasoningControls.canToggle(modelName, apiType, evidence)
    )
}

/** Preserve API-config order from availableOptions; append currentOption only as trailing fallback if missing. */
internal fun chatSettingsModelOptions(
    currentOption: ChatModelOption?,
    availableOptions: List<ChatModelOption>
): List<ChatModelOption> = (availableOptions + listOfNotNull(currentOption))
    .filter { it.modelName.isNotBlank() }
    .distinctBy { "${it.apiConfigId}:${it.modelName}" }

@Composable
internal fun ChatSettingsModelSelector(
    currentOption: ChatModelOption?,
    fallbackModel: String,
    availableOptions: List<ChatModelOption>,
    contentColor: Color,
    secondaryColor: Color,
    onModelSelected: (ChatModelOption) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val currentLabel = currentOption?.modelName ?: fallbackModel
    val options = remember(currentOption, availableOptions) {
        chatSettingsModelOptions(currentOption, availableOptions)
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        val cap = remember(currentLabel) {
            com.aiassistant.domain.model.ModelCapabilityEngine.evaluateModel(currentLabel)
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("模型", style = MaterialTheme.typography.titleSmall, color = contentColor)
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (cap.contextWindowDisplay.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                    ) {
                        Text(
                            text = "窗口: ${cap.contextWindowDisplay}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                if (cap.supportsVision) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
                    ) {
                        Text(
                            text = "🖼️ 视觉",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                if (cap.supportsTools) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.7f)
                    ) {
                        Text(
                            text = "🛠️ 工具",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                if (cap.supportsReasoning) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f)
                    ) {
                        Text(
                            text = "🧠 思考",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }
        EchoUnifiedDropdownSelector(
            expanded = expanded,
            onExpandedChange = { expanded = it },
            modifier = Modifier.fillMaxWidth(),
            shape = EchoGlassSubPanelShape,
            maxMenuHeight = 280.dp,
            arrowTint = secondaryColor,
            headerPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
            itemSpacing = 1.dp,
            header = {
                Icon(
                    Icons.Default.AutoAwesome,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = currentLabel.displayModelShortName().ifBlank { "未选择模型" },
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = contentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }
        ) {
            if (options.isEmpty()) {
                EchoUnifiedDropdownOptionRow(
                    selected = false,
                    showSelectionIndicator = false,
                    onClick = { expanded = false }
                ) {
                    Text(
                        text = "暂无可切换模型",
                        style = MaterialTheme.typography.bodySmall,
                        color = secondaryColor
                    )
                }
            } else {
                val compactTitleStyle = MaterialTheme.typography.bodyMedium.copy(
                    lineHeight = MaterialTheme.typography.bodyMedium.fontSize * 1.25f
                )
                val compactSubtitleStyle = MaterialTheme.typography.labelSmall.copy(
                    lineHeight = MaterialTheme.typography.labelSmall.fontSize * 1.25f
                )
                options.forEach { option ->
                    val isSelected = option.sameModelOption(currentOption, currentLabel)
                    EchoUnifiedDropdownOptionRow(
                        selected = isSelected,
                        enabled = option.apiConfigId > 0,
                        showSelectionIndicator = true,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        onClick = {
                            onModelSelected(option)
                            expanded = false
                        }
                    ) {
                        ModelOptionText(
                            option = option,
                            selected = isSelected,
                            titleStyle = compactTitleStyle,
                            subtitleStyle = compactSubtitleStyle
                        )
                    }
                }
            }
        }
    }
}

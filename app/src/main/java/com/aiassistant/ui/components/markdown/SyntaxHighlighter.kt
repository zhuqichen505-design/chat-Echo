package com.aiassistant.ui.components.markdown

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aiassistant.ui.components.EchoGlassSubPanelShape
import com.aiassistant.ui.components.echoThemeHardShadow
import com.aiassistant.ui.theme.EchoCodeSyntaxStyle
import com.aiassistant.ui.theme.LocalEchoThemeStyle
import com.aiassistant.ui.theme.echoPaperTexture

/** 主题协调的语法高亮调色板（兼顾浅深模式 ≥ 4.5:1 可读性与墨白纯黑白秩序）。 */
internal data class CodeSyntaxPalette(
    val keyword: Color,
    val string: Color,
    val number: Color,
    val comment: Color,
    val type: Color,
    val default: Color,
    val italicStrings: Boolean = false
)

internal fun codeSyntaxPaletteFor(style: EchoCodeSyntaxStyle, isDark: Boolean): CodeSyntaxPalette =
    if (isDark) when (style) {
        EchoCodeSyntaxStyle.Glass -> CodeSyntaxPalette(
            keyword = Color(0xFFC4B5FD),
            string = Color(0xFF6EE7B7),
            number = Color(0xFFFDBA74),
            comment = Color(0xFF94A3B8),
            type = Color(0xFF7DD3FC),
            default = Color(0xFFE2E8F0)
        )
        EchoCodeSyntaxStyle.Sky -> CodeSyntaxPalette(
            keyword = Color(0xFF9CC4FF),
            string = Color(0xFF7CE8D6),
            number = Color(0xFFFCD38A),
            comment = Color(0xFF9EB4C8),
            type = Color(0xFF83D3F0),
            default = Color(0xFFE4EDF6)
        )
        EchoCodeSyntaxStyle.Nautical -> CodeSyntaxPalette(
            keyword = Color(0xFFE4CA92),
            string = Color(0xFFA5D6B2),
            number = Color(0xFFF2B68C),
            comment = Color(0xFFA2B6A6),
            type = Color(0xFFA8D3DA),
            default = Color(0xFFECEDE2)
        )
        EchoCodeSyntaxStyle.Archival -> CodeSyntaxPalette(
            keyword = Color(0xFFF2AE96),
            string = Color(0xFFC9D49E),
            number = Color(0xFFEBC88A),
            comment = Color(0xFFBBA998),
            type = Color(0xFFD8C6B0),
            default = Color(0xFFF1E8DE)
        )
        EchoCodeSyntaxStyle.Mono -> CodeSyntaxPalette(
            keyword = Color(0xFFFAFAFA),
            string = Color(0xFFC8C8C8),
            number = Color(0xFFF0F0F0),
            comment = Color(0xFFA8A8A8),
            type = Color(0xFFE0E0E0),
            default = Color(0xFFEAEAEA),
            italicStrings = true
        )
        EchoCodeSyntaxStyle.Literary -> CodeSyntaxPalette(
            keyword = Color(0xFFF0B09A),
            string = Color(0xFFC8D69E),
            number = Color(0xFFE5C496),
            comment = Color(0xFFC2AE95),
            type = Color(0xFFEBD6B8),
            default = Color(0xFFF7EAD4)
        )
        EchoCodeSyntaxStyle.Botanical -> CodeSyntaxPalette(
            keyword = Color(0xFFA4D2E6),
            string = Color(0xFFB5D8BC),
            number = Color(0xFFE2C9A2),
            comment = Color(0xFFA4B8B8),
            type = Color(0xFFC2DCDA),
            default = Color(0xFFE8F1EF)
        )
        EchoCodeSyntaxStyle.Folio -> CodeSyntaxPalette(
            keyword = Color(0xFFEDBCC6),
            string = Color(0xFFAED4C6),
            number = Color(0xFFE4C696),
            comment = Color(0xFFBEA993),
            type = Color(0xFFE4D2B8),
            default = Color(0xFFF0E6D4)
        )
        EchoCodeSyntaxStyle.Sonar -> CodeSyntaxPalette(
            keyword = Color(0xFF63F5D2),
            string = Color(0xFFC0DF96),
            number = Color(0xFFF6CF7E),
            comment = Color(0xFF93B3A8),
            type = Color(0xFF82D7E8),
            default = Color(0xFFD8EAE3)
        )
        EchoCodeSyntaxStyle.Bauhaus -> CodeSyntaxPalette(
            keyword = Color(0xFFFF8A7D),
            string = Color(0xFFFFDC6E),
            number = Color(0xFF8CC5FF),
            comment = Color(0xFFC2B8A6),
            type = Color(0xFF9CD0FF),
            default = Color(0xFFF2EBDD)
        )
        EchoCodeSyntaxStyle.Celadon -> CodeSyntaxPalette(
            keyword = Color(0xFF8CD6C8),
            string = Color(0xFFA8D2B0),
            number = Color(0xFFE2C28A),
            comment = Color(0xFF9DB5AF),
            type = Color(0xFFB4DDD6),
            default = Color(0xFFE3EFEA)
        )
        EchoCodeSyntaxStyle.Blueprint -> CodeSyntaxPalette(
            keyword = Color(0xFF82C4FF),
            string = Color(0xFFF5A48C),
            number = Color(0xFFF2CF88),
            comment = Color(0xFF9BB4D0),
            type = Color(0xFF94DCF0),
            default = Color(0xFFE5F0FA)
        )
        EchoCodeSyntaxStyle.Lacquer -> CodeSyntaxPalette(
            keyword = Color(0xFFEAC278),
            string = Color(0xFFF49D8C),
            number = Color(0xFFF6D698),
            comment = Color(0xFFBCA996),
            type = Color(0xFF92CCC2),
            default = Color(0xFFF3E8D8)
        )
        EchoCodeSyntaxStyle.Editorial -> CodeSyntaxPalette(
            keyword = Color(0xFFEA8474),
            string = Color(0xFFD4CA90),
            number = Color(0xFFE8B47E),
            comment = Color(0xFFB3AA99),
            type = Color(0xFFAEC6CA),
            default = Color(0xFFEFE7D7)
        )
        EchoCodeSyntaxStyle.Cinema -> CodeSyntaxPalette(
            keyword = Color(0xFFE87E72),
            string = Color(0xFFD6C496),
            number = Color(0xFFF2B880),
            comment = Color(0xFFA8A194),
            type = Color(0xFF98BBD0),
            default = Color(0xFFF3EDDF)
        )
    } else when (style) {
        EchoCodeSyntaxStyle.Glass -> CodeSyntaxPalette(
            keyword = Color(0xFF6D28D9),
            string = Color(0xFF046C4E),
            number = Color(0xFFA8360A),
            comment = Color(0xFF475569),
            type = Color(0xFF0369A1),
            default = Color(0xFF1E293B)
        )
        EchoCodeSyntaxStyle.Sky -> CodeSyntaxPalette(
            keyword = Color(0xFF1D5A9A),
            string = Color(0xFF0D6E6E),
            number = Color(0xFF9A4E16),
            comment = Color(0xFF475D70),
            type = Color(0xFF3E5296),
            default = Color(0xFF1B3045)
        )
        EchoCodeSyntaxStyle.Nautical -> CodeSyntaxPalette(
            keyword = Color(0xFF2E5443),
            string = Color(0xFF6B4E16),
            number = Color(0xFF8C3E24),
            comment = Color(0xFF475A4C),
            type = Color(0xFF28555A),
            default = Color(0xFF1C3028)
        )
        EchoCodeSyntaxStyle.Archival -> CodeSyntaxPalette(
            keyword = Color(0xFF943924),
            string = Color(0xFF4B5430),
            number = Color(0xFF7D4B1C),
            comment = Color(0xFF5A5045),
            type = Color(0xFF4D473C),
            default = Color(0xFF2B2723)
        )
        EchoCodeSyntaxStyle.Mono -> CodeSyntaxPalette(
            keyword = Color(0xFF111111),
            string = Color(0xFF3E3E3E),
            number = Color(0xFF1A1A1A),
            comment = Color(0xFF565656),
            type = Color(0xFF282828),
            default = Color(0xFF222222),
            italicStrings = true
        )
        EchoCodeSyntaxStyle.Literary -> CodeSyntaxPalette(
            keyword = Color(0xFF7A3122),
            string = Color(0xFF3F4E2E),
            number = Color(0xFF6E4722),
            comment = Color(0xFF564738),
            type = Color(0xFF4E3B2B),
            default = Color(0xFF30261D)
        )
        EchoCodeSyntaxStyle.Botanical -> CodeSyntaxPalette(
            keyword = Color(0xFF284C5E),
            string = Color(0xFF385A42),
            number = Color(0xFF6E4D2A),
            comment = Color(0xFF4B5C5E),
            type = Color(0xFF3A5255),
            default = Color(0xFF243033)
        )
        EchoCodeSyntaxStyle.Folio -> CodeSyntaxPalette(
            keyword = Color(0xFF65283A),
            string = Color(0xFF2A504C),
            number = Color(0xFF6A4E28),
            comment = Color(0xFF574E42),
            type = Color(0xFF4D3A2C),
            default = Color(0xFF2A2622)
        )
        EchoCodeSyntaxStyle.Sonar -> CodeSyntaxPalette(
            keyword = Color(0xFF006454),
            string = Color(0xFF3E562C),
            number = Color(0xFF7A4E14),
            comment = Color(0xFF3E564F),
            type = Color(0xFF1B5263),
            default = Color(0xFF102420)
        )
        EchoCodeSyntaxStyle.Bauhaus -> CodeSyntaxPalette(
            keyword = Color(0xFFA82C20),
            string = Color(0xFF6E4E00),
            number = Color(0xFF105294),
            comment = Color(0xFF4E4A42),
            type = Color(0xFF104F8C),
            default = Color(0xFF1D1D1A)
        )
        EchoCodeSyntaxStyle.Celadon -> CodeSyntaxPalette(
            keyword = Color(0xFF1E5750),
            string = Color(0xFF34563D),
            number = Color(0xFF6E4D22),
            comment = Color(0xFF3F5550),
            type = Color(0xFF2A5258),
            default = Color(0xFF182A27)
        )
        EchoCodeSyntaxStyle.Blueprint -> CodeSyntaxPalette(
            keyword = Color(0xFF124388),
            string = Color(0xFF8E2E1E),
            number = Color(0xFF6A4816),
            comment = Color(0xFF3B4F68),
            type = Color(0xFF234D69),
            default = Color(0xFF112236)
        )
        EchoCodeSyntaxStyle.Lacquer -> CodeSyntaxPalette(
            keyword = Color(0xFF882018),
            string = Color(0xFF6A4810),
            number = Color(0xFF7A3818),
            comment = Color(0xFF524338),
            type = Color(0xFF224552),
            default = Color(0xFF231915)
        )
        EchoCodeSyntaxStyle.Editorial -> CodeSyntaxPalette(
            keyword = Color(0xFF8E2B1E),
            string = Color(0xFF274248),
            number = Color(0xFF5C5422),
            comment = Color(0xFF524B3E),
            type = Color(0xFF2E474E),
            default = Color(0xFF1A1916)
        )
        EchoCodeSyntaxStyle.Cinema -> CodeSyntaxPalette(
            keyword = Color(0xFF861E2A),
            string = Color(0xFF5A441C),
            number = Color(0xFF7A3820),
            comment = Color(0xFF444A56),
            type = Color(0xFF27485A),
            default = Color(0xFF15181E)
        )
    }

internal fun formatCodeBlockHeaderLabel(language: String, syntaxStyle: EchoCodeSyntaxStyle): String {
    val lang = language.ifBlank { "code" }
    return when (syntaxStyle) {
        EchoCodeSyntaxStyle.Blueprint -> "// ${lang.uppercase()}"
        EchoCodeSyntaxStyle.Sonar -> "[${lang.uppercase()}]"
        EchoCodeSyntaxStyle.Cinema -> "REEL // ${lang.uppercase()}"
        EchoCodeSyntaxStyle.Archival -> "CAT · $lang"
        EchoCodeSyntaxStyle.Nautical -> "LOG · $lang"
        EchoCodeSyntaxStyle.Editorial -> "PRESS · $lang"
        EchoCodeSyntaxStyle.Mono -> "00 / ${lang.uppercase()}"
        EchoCodeSyntaxStyle.Folio -> "§ $lang"
        EchoCodeSyntaxStyle.Literary -> "— $lang —"
        EchoCodeSyntaxStyle.Lacquer -> "◆ $lang"
        EchoCodeSyntaxStyle.Celadon -> "○ $lang"
        EchoCodeSyntaxStyle.Botanical -> "· $lang"
        EchoCodeSyntaxStyle.Bauhaus -> "■ ${lang.uppercase()}"
        EchoCodeSyntaxStyle.Sky -> "◦ $lang"
        EchoCodeSyntaxStyle.Glass -> lang
    }
}

/**
 * 代码块组件（支持主题协调语法高亮、特色标头与一键复制）
 */
@Composable
fun CodeBlock(
    code: String,
    language: String = "",
    modifier: Modifier = Modifier
) {
    val clipboardManager = LocalClipboardManager.current
    val themeStyle = LocalEchoThemeStyle.current
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val syntaxStyle = themeStyle.codeSyntaxStyle
    val highlightedCode = remember(code, language, isDark, syntaxStyle) {
        highlightSyntax(code, language, isDark, syntaxStyle)
    }
    val headerLabel = remember(language, syntaxStyle) {
        formatCodeBlockHeaderLabel(language, syntaxStyle)
    }
    val useMonoHeader = syntaxStyle in listOf(
        EchoCodeSyntaxStyle.Blueprint, EchoCodeSyntaxStyle.Sonar, EchoCodeSyntaxStyle.Cinema,
        EchoCodeSyntaxStyle.Archival, EchoCodeSyntaxStyle.Nautical, EchoCodeSyntaxStyle.Editorial,
        EchoCodeSyntaxStyle.Mono
    )
    val shape = EchoGlassSubPanelShape

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .echoThemeHardShadow(offset = 2.dp, shape = shape),
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(
            if (themeStyle.strongOutline) 1.6.dp else 1.dp,
            if (themeStyle.strongOutline) MaterialTheme.colorScheme.outline.copy(alpha = .75f)
            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = .72f)
        )
    ) {
        Column(modifier = Modifier.echoPaperTexture()) {
            // 顶部栏：主题专属语言标识与复制按钮
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    when (syntaxStyle) {
                        EchoCodeSyntaxStyle.Bauhaus -> {
                            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                Box(Modifier.size(5.dp).background(MaterialTheme.colorScheme.primary))
                                Box(Modifier.size(5.dp).background(MaterialTheme.colorScheme.secondary))
                                Box(Modifier.size(5.dp).background(MaterialTheme.colorScheme.tertiary))
                            }
                        }
                        EchoCodeSyntaxStyle.Sonar -> {
                            Box(Modifier.size(6.dp).clip(CutCornerShape(2.dp)).background(MaterialTheme.colorScheme.primary))
                        }
                        EchoCodeSyntaxStyle.Blueprint -> {
                            Box(Modifier.size(5.dp).clip(CircleShape).background(MaterialTheme.colorScheme.secondary))
                        }
                        EchoCodeSyntaxStyle.Cinema -> {
                            Box(Modifier.size(width = 3.dp, height = 10.dp).background(MaterialTheme.colorScheme.secondary))
                        }
                        else -> Unit
                    }
                    Text(
                        text = headerLabel,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = if (useMonoHeader) FontFamily.Monospace else MaterialTheme.typography.labelSmall.fontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                IconButton(
                    onClick = { clipboardManager.setText(AnnotatedString(code)) },
                    modifier = Modifier.size(24.dp)
                ) {
                    Icon(
                        Icons.Default.ContentCopy,
                        contentDescription = "复制代码",
                        modifier = Modifier.size(15.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (syntaxStyle == EchoCodeSyntaxStyle.Lacquer || syntaxStyle == EchoCodeSyntaxStyle.Editorial || syntaxStyle == EchoCodeSyntaxStyle.Archival) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(0.8.dp)
                        .background(
                            if (syntaxStyle == EchoCodeSyntaxStyle.Lacquer) MaterialTheme.colorScheme.secondary.copy(alpha = .55f)
                            else MaterialTheme.colorScheme.primary.copy(alpha = .42f)
                        )
                )
            }

            // 代码内容高亮展示
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(12.dp)
            ) {
                Text(
                    text = highlightedCode,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontFamily = FontFamily.Monospace,
                        fontSize = 13.sp,
                        lineHeight = 20.sp
                    ),
                    softWrap = false,
                    maxLines = Int.MAX_VALUE,
                    overflow = TextOverflow.Visible
                )
            }
        }
    }
}

/**
 * 现代轻量语法高亮引擎（保留默认三参签名兼容调用方）
 */
fun highlightSyntax(code: String, language: String, isDark: Boolean): AnnotatedString =
    highlightSyntax(code, language, isDark, EchoCodeSyntaxStyle.Glass)

fun highlightSyntax(
    code: String,
    language: String,
    isDark: Boolean,
    syntaxStyle: EchoCodeSyntaxStyle
): AnnotatedString {
    val palette = codeSyntaxPaletteFor(syntaxStyle, isDark)
    val keywordColor = palette.keyword
    val stringColor = palette.string
    val numberColor = palette.number
    val commentColor = palette.comment
    val typeColor = palette.type
    val defaultColor = palette.default

    val keywords = setOf(
        "fun", "val", "var", "class", "interface", "object", "import", "package",
        "return", "if", "else", "while", "for", "in", "is", "as", "try", "catch",
        "finally", "throw", "when", "def", "from", "const", "let", "function",
        "async", "await", "struct", "impl", "enum", "public", "private", "protected",
        "static", "void", "select", "update", "delete", "insert", "where", "case",
        "switch", "break", "continue", "default", "true", "false", "null", "nil"
    )

    return buildAnnotatedString {
        var i = 0
        while (i < code.length) {
            when {
                // 单行注释 // 或 #
                code.startsWith("//", i) || (language.lowercase() in listOf("python", "py", "bash", "sh", "yaml", "yml", "dockerfile") && code[i] == '#') -> {
                    val end = code.indexOf('\n', i)
                    val commentText = if (end != -1) code.substring(i, end) else code.substring(i)
                    withStyle(SpanStyle(color = commentColor, fontStyle = FontStyle.Italic)) {
                        append(commentText)
                    }
                    i += commentText.length
                }

                // 块注释 /* ... */
                code.startsWith("/*", i) -> {
                    val end = code.indexOf("*/", i + 2)
                    val commentText = if (end != -1) code.substring(i, end + 2) else code.substring(i)
                    withStyle(SpanStyle(color = commentColor, fontStyle = FontStyle.Italic)) {
                        append(commentText)
                    }
                    i += commentText.length
                }

                // 字符串 "..." 或 '...' 或 `...`
                code[i] == '"' || code[i] == '\'' || code[i] == '`' -> {
                    val quote = code[i]
                    var end = i + 1
                    while (end < code.length) {
                        if (code[end] == '\\') {
                            end += 2
                        } else if (code[end] == quote) {
                            end++
                            break
                        } else {
                            end++
                        }
                    }
                    val strText = code.substring(i, end.coerceAtMost(code.length))
                    withStyle(SpanStyle(color = stringColor, fontStyle = if (palette.italicStrings) FontStyle.Italic else FontStyle.Normal)) {
                        append(strText)
                    }
                    i = end
                }

                // 标识符或关键词
                code[i].isLetter() || code[i] == '_' || code[i] == '@' -> {
                    var end = i
                    while (end < code.length && (code[end].isLetterOrDigit() || code[end] == '_')) {
                        end++
                    }
                    val word = code.substring(i, end)
                    val style = when {
                        word in keywords -> SpanStyle(color = keywordColor, fontWeight = FontWeight.Bold)
                        word.startsWith("@") -> SpanStyle(color = numberColor)
                        word.isNotEmpty() && word[0].isUpperCase() -> SpanStyle(color = typeColor, fontWeight = FontWeight.SemiBold)
                        else -> SpanStyle(color = defaultColor)
                    }
                    withStyle(style) {
                        append(word)
                    }
                    i = end
                }

                // 数字
                code[i].isDigit() -> {
                    var end = i
                    while (end < code.length && (code[end].isDigit() || code[end] == '.' || code[end] in "xXaAbBcCdDeEfF")) {
                        end++
                    }
                    val num = code.substring(i, end)
                    withStyle(SpanStyle(color = numberColor, fontWeight = if (palette.italicStrings) FontWeight.Medium else FontWeight.Normal)) {
                        append(num)
                    }
                    i = end
                }

                else -> {
                    withStyle(SpanStyle(color = defaultColor)) {
                        append(code[i])
                    }
                    i++
                }
            }
        }
    }
}

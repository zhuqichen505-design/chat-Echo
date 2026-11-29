package com.aiassistant.utils

import com.aiassistant.domain.model.Message
import com.aiassistant.domain.model.StoryChapter
import java.io.ByteArrayOutputStream
import java.util.UUID
import java.util.zip.CRC32
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * P2-1 作品分章导出引擎：
 * - 支持按 StoryChapter 边界将作品导出为结构化 Markdown（.md）或标准 EPUB 3（.epub）电子书；
 * - 若尚未手动分章，自动按全书正文单章无损导出。
 */
object StoryExportHelper {

    data class RenderedChapter(
        val index: Int,
        val title: String,
        val outline: String,
        val paragraphs: List<String>
    )

    fun resolveChaptersForExport(
        bookTitle: String,
        chapters: List<StoryChapter>,
        messages: List<Message>,
        includeUserPrompts: Boolean = false
    ): List<RenderedChapter> {
        val storyMessages = messages.filter {
            !it.isExcluded && it.content.isNotBlank() &&
                (it.role == "assistant" || (includeUserPrompts && it.role == "user"))
        }.sortedWith(compareBy<Message> { it.createdAt }.thenBy { it.id })

        if (chapters.isEmpty()) {
            val body = storyMessages.map { formatMessageForBook(it) }
            return listOf(
                RenderedChapter(
                    index = 1,
                    title = bookTitle.ifBlank { "正文" },
                    outline = "",
                    paragraphs = body.ifEmpty { listOf("（暂无正文内容）") }
                )
            )
        }

        val ordered = chapters.sortedWith(compareBy<StoryChapter> { it.chapterIndex }.thenBy { it.id })
        val claimedIds = mutableSetOf<Long>()
        val rendered = mutableListOf<RenderedChapter>()

        for ((idx, ch) in ordered.withIndex()) {
            val slice = when {
                ch.startMessageId != null && ch.endMessageId != null -> {
                    val sIdx = storyMessages.indexOfFirst { it.id == ch.startMessageId }
                    val eIdx = storyMessages.indexOfLast { it.id == ch.endMessageId }
                    if (sIdx >= 0 && eIdx >= sIdx) storyMessages.subList(sIdx, eIdx + 1) else emptyList()
                }
                ch.startMessageId != null -> {
                    val sIdx = storyMessages.indexOfFirst { it.id == ch.startMessageId }
                    val nextStartId = ordered.getOrNull(idx + 1)?.startMessageId
                    val nextIdx = nextStartId?.let { nid -> storyMessages.indexOfFirst { it.id == nid } }?.takeIf { it > sIdx }
                    if (sIdx >= 0) storyMessages.subList(sIdx, nextIdx ?: storyMessages.size) else emptyList()
                }
                else -> emptyList()
            }
            slice.forEach { claimedIds += it.id }
            val paragraphs = slice.map { formatMessageForBook(it) }.ifEmpty {
                listOfNotNull(ch.summary.takeIf { it.isNotBlank() } ?: ch.outline.takeIf { it.isNotBlank() })
            }
            rendered += RenderedChapter(
                index = ch.chapterIndex.coerceAtLeast(idx + 1),
                title = ch.title.ifBlank { "第 ${ch.chapterIndex.coerceAtLeast(idx + 1)} 章" },
                outline = ch.outline,
                paragraphs = paragraphs.ifEmpty { listOf("（本章尚无正文）") }
            )
        }

        val unclaimed = storyMessages.filter { it.id !in claimedIds }
        if (unclaimed.isNotEmpty()) {
            rendered += RenderedChapter(
                index = rendered.size + 1,
                title = "未归章正文",
                outline = "",
                paragraphs = unclaimed.map { formatMessageForBook(it) }
            )
        }
        return rendered
    }

    fun exportMarkdown(
        bookTitle: String,
        author: String = "Echo 创作工作台",
        chapters: List<StoryChapter>,
        messages: List<Message>,
        includeOutlines: Boolean = false,
        includeUserPrompts: Boolean = false
    ): String {
        val rendered = resolveChaptersForExport(bookTitle, chapters, messages, includeUserPrompts)
        return buildString {
            append("# ").append(bookTitle.ifBlank { "未命名作品" }).append("\n\n")
            if (author.isNotBlank()) {
                append("> 作者：").append(author).append("\n\n")
            }
            for (ch in rendered) {
                append("## 第 ").append(ch.index).append(" 章 ").append(ch.title).append("\n\n")
                if (includeOutlines && ch.outline.isNotBlank()) {
                    append("> 细纲：").append(ch.outline.trim().replace("\n", "\n> ")).append("\n\n")
                }
                ch.paragraphs.forEach { para ->
                    append(para.trim()).append("\n\n")
                }
            }
        }.trimEnd() + "\n"
    }

    /** 生成符合 EPUB 3.0 规范的 .epub 二进制字节数组（首条目为未压缩 STORED mimetype）。 */
    fun exportEpubBytes(
        bookTitle: String,
        author: String = "Echo 创作工作台",
        chapters: List<StoryChapter>,
        messages: List<Message>,
        includeUserPrompts: Boolean = false
    ): ByteArray {
        val safeTitle = bookTitle.ifBlank { "未命名作品" }
        val bookUuid = "urn:uuid:${UUID.randomUUID()}"
        val rendered = resolveChaptersForExport(safeTitle, chapters, messages, includeUserPrompts)
        val out = ByteArrayOutputStream()

        ZipOutputStream(out).use { zos ->
            // 1. EPUB 规范要求第一个文件必须是未压缩 (STORED) 的 mimetype
            val mimeBytes = "application/epub+zip".toByteArray(Charsets.US_ASCII)
            val crc = CRC32().apply { update(mimeBytes) }
            val mimeEntry = ZipEntry("mimetype").apply {
                method = ZipEntry.STORED
                size = mimeBytes.size.toLong()
                compressedSize = mimeBytes.size.toLong()
                this.crc = crc.value
            }
            zos.putNextEntry(mimeEntry)
            zos.write(mimeBytes)
            zos.closeEntry()

            // 2. META-INF/container.xml
            writeUtf8Entry(
                zos,
                "META-INF/container.xml",
                """
                <?xml version="1.0" encoding="UTF-8"?>
                <container version="1.0" xmlns="urn:oasis:names:tc:opendocument:xmlns:container">
                  <rootfiles>
                    <rootfile full-path="OEBPS/content.opf" media-type="application/oebps-package+xml"/>
                  </rootfiles>
                </container>
                """.trimIndent()
            )

            // 3. 样式表
            writeUtf8Entry(
                zos,
                "OEBPS/style.css",
                """
                body { font-family: serif; line-height: 1.8; margin: 1.2em; }
                h1 { font-size: 1.4em; margin-bottom: 1em; }
                p { text-indent: 2em; margin: 0.6em 0; }
                """.trimIndent()
            )

            // 4. 各章节 XHTML
            rendered.forEachIndexed { idx, ch ->
                val fileName = "chapter_${idx + 1}.xhtml"
                val heading = "第 ${ch.index} 章 ${ch.title}"
                val bodyHtml = ch.paragraphs.flatMap { block ->
                    block.split(Regex("\n+")).map { it.trim() }.filter { it.isNotEmpty() }
                }.joinToString("\n") { line ->
                    "  <p>${escapeXml(line)}</p>"
                }
                writeUtf8Entry(
                    zos,
                    "OEBPS/$fileName",
                    """
                    <?xml version="1.0" encoding="UTF-8"?>
                    <!DOCTYPE html>
                    <html xmlns="http://www.w3.org/1999/xhtml" xml:lang="zh-CN">
                    <head>
                      <title>${escapeXml(heading)}</title>
                      <link rel="stylesheet" type="text/css" href="style.css"/>
                    </head>
                    <body>
                      <h1>${escapeXml(heading)}</h1>
                    $bodyHtml
                    </body>
                    </html>
                    """.trimIndent()
                )
            }

            // 5. 目录 nav.xhtml
            val navItems = rendered.mapIndexed { idx, ch ->
                """    <li><a href="chapter_${idx + 1}.xhtml">${escapeXml("第 ${ch.index} 章 ${ch.title}")}</a></li>"""
            }.joinToString("\n")
            writeUtf8Entry(
                zos,
                "OEBPS/nav.xhtml",
                """
                <?xml version="1.0" encoding="UTF-8"?>
                <!DOCTYPE html>
                <html xmlns="http://www.w3.org/1999/xhtml" xmlns:epub="http://www.idpf.org/2007/ops" xml:lang="zh-CN">
                <head><title>目录</title></head>
                <body>
                  <nav epub:type="toc" id="toc">
                    <h1>目录</h1>
                    <ol>
                $navItems
                    </ol>
                  </nav>
                </body>
                </html>
                """.trimIndent()
            )

            // 6. 包清单 content.opf
            val manifestItems = rendered.indices.joinToString("\n") { idx ->
                """    <item id="ch${idx + 1}" href="chapter_${idx + 1}.xhtml" media-type="application/xhtml+xml"/>"""
            }
            val spineItems = rendered.indices.joinToString("\n") { idx ->
                """    <itemref idref="ch${idx + 1}"/>"""
            }
            writeUtf8Entry(
                zos,
                "OEBPS/content.opf",
                """
                <?xml version="1.0" encoding="UTF-8"?>
                <package xmlns="http://www.idpf.org/2007/opf" version="3.0" unique-identifier="BookId">
                  <metadata xmlns:dc="http://purl.org/dc/elements/1.1/">
                    <dc:identifier id="BookId">$bookUuid</dc:identifier>
                    <dc:title>${escapeXml(safeTitle)}</dc:title>
                    <dc:creator>${escapeXml(author.ifBlank { "Echo" })}</dc:creator>
                    <dc:language>zh-CN</dc:language>
                  </metadata>
                  <manifest>
                    <item id="nav" href="nav.xhtml" media-type="application/xhtml+xml" properties="nav"/>
                    <item id="css" href="style.css" media-type="text/css"/>
                $manifestItems
                  </manifest>
                  <spine>
                $spineItems
                  </spine>
                </package>
                """.trimIndent()
            )
        }
        return out.toByteArray()
    }

    private fun writeUtf8Entry(zos: ZipOutputStream, name: String, content: String) {
        zos.putNextEntry(ZipEntry(name))
        zos.write(content.toByteArray(Charsets.UTF_8))
        zos.closeEntry()
    }

    private fun formatMessageForBook(message: Message): String =
        if (message.role == "user") "【写作指令】${message.content.trim()}" else message.content.trim()

    private fun escapeXml(text: String): String = text
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "&apos;")
}

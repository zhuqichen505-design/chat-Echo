package com.aiassistant.tools.search

import com.aiassistant.data.remote.RetrofitClient
import com.aiassistant.utils.WebSearchBundle
import com.aiassistant.utils.WebSearchDocument
import com.google.gson.Gson
import com.google.gson.JsonObject
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit

class ExaSearchEngine(
    initialApiKey: String = ""
) : WebSearchProvider {

    @Volatile
    private var customApiKey: String = initialApiKey.trim()

    override val engineType: SearchEngineType = SearchEngineType.EXA

    private val httpClient = RetrofitClient.restHttpClient.newBuilder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .build()

    private val gson = Gson()

    fun updateApiKey(key: String) {
        customApiKey = key.trim()
    }

    override fun isReady(): Boolean = true // Exa 免 Key 即可使用

    override fun search(query: String, maxResults: Int): Result<WebSearchBundle> {
        val cleanQuery = query.trim()
        if (cleanQuery.isBlank()) {
            return Result.failure(IllegalArgumentException("搜索关键词为空"))
        }

        val limit = maxResults.coerceIn(1, SearchLimits.MAX_REQUESTED)
        val requestPayload = buildSearchPayload(cleanQuery, limit)

        val requestBuilder = Request.Builder()
            .url(EXA_MCP_URL)
            .addHeader("Content-Type", "application/json")
            .addHeader("Accept", "application/json, text/event-stream")
            .post(requestPayload.toString().toRequestBody("application/json".toMediaType()))

        val key = customApiKey
        if (key.isNotBlank()) requestBuilder.addHeader("x-api-key", key)

        return try {
            httpClient.newCall(requestBuilder.build()).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) return Result.failure(Exception("Exa HTTP ${response.code}: ${body.trim().take(300)}"))
                val documents = parseExaResponse(body).take(limit)
                if (documents.isEmpty()) return Result.failure(Exception("Exa 未检索到相关结果"))
                Result.success(WebSearchBundle(cleanQuery, null, documents))
            }
        } catch (e: Exception) {
            Result.failure(Exception("Exa 网络连接异常: ${e.message}", e))
        }
    }

    companion object {
        const val EXA_MCP_URL = "https://mcp.exa.ai/mcp"

        fun buildSearchPayload(query: String, maxResults: Int): JsonObject = JsonObject().apply {
            addProperty("jsonrpc", "2.0")
            addProperty("method", "tools/call")
            add("params", JsonObject().apply {
                addProperty("name", "web_search_exa")
                add("arguments", JsonObject().apply {
                    addProperty("query", query.trim())
                    addProperty("numResults", maxResults.coerceIn(1, SearchLimits.MAX_REQUESTED))
                })
            })
            addProperty("id", 1)
        }

        fun parseExaResponse(rawBody: String): List<WebSearchDocument> {
            val trimmed = rawBody.trim()
            val jsonText = if (trimmed.contains("data:")) {
                trimmed.lines()
                    .firstOrNull { it.trim().startsWith("data:") }
                    ?.substringAfter("data:")
                    ?.trim()
                    ?: trimmed
            } else {
                trimmed
            }

            return try {
                val root = Gson().fromJson(jsonText, JsonObject::class.java) ?: return parseExaResultText(rawBody)
                val resultObj = root.get("result")?.takeIf { it.isJsonObject }?.asJsonObject
                val contentArray = resultObj?.get("content")?.takeIf { it.isJsonArray }?.asJsonArray
                val textBuilder = StringBuilder()
                contentArray?.forEach { elem ->
                    val obj = elem.takeIf { it.isJsonObject }?.asJsonObject ?: return@forEach
                    val type = obj.get("type")?.takeIf { it.isJsonPrimitive }?.asString
                    if (type == "text") {
                        textBuilder.append(obj.get("text")?.takeIf { it.isJsonPrimitive }?.asString.orEmpty()).append("\n")
                    }
                }
                parseExaResultText(textBuilder.toString())
            } catch (_: Exception) {
                // 回退：直接从文本中提取
                parseExaResultText(rawBody)
            }
        }

        fun parseExaResultText(rawText: String): List<WebSearchDocument> {
            val items = rawText.split(Regex("(?m)^---\\s*$"))
            val docs = mutableListOf<WebSearchDocument>()
            for (item in items) {
                val trimmed = item.trim()
                if (trimmed.isBlank()) continue
                var title = ""
                var url = ""
                val highlights = StringBuilder()
                var inHighlights = false

                for (line in trimmed.lines()) {
                    val lineTrim = line.trim()
                    when {
                        lineTrim.startsWith("Title:", ignoreCase = true) -> {
                            title = lineTrim.substringAfter(":").trim()
                            inHighlights = false
                        }
                        lineTrim.startsWith("URL:", ignoreCase = true) -> {
                            url = lineTrim.substringAfter(":").trim()
                            inHighlights = false
                        }
                        lineTrim.startsWith("Highlights:", ignoreCase = true) -> {
                            inHighlights = true
                            val after = lineTrim.substringAfter(":").trim()
                            if (after.isNotBlank()) highlights.append(after).append("\n")
                        }
                        lineTrim.startsWith("Author:", ignoreCase = true) || lineTrim.startsWith("Published:", ignoreCase = true) -> {
                            inHighlights = false
                        }
                        inHighlights -> {
                            highlights.append(line).append("\n")
                        }
                    }
                }
                val content = highlights.toString().trim().ifBlank { title }
                if (title.isNotBlank() || url.isNotBlank()) {
                    docs.add(
                        WebSearchDocument(
                            title = title.ifBlank { "网页参考资料" },
                            url = url,
                            content = content.take(1500)
                        )
                    )
                }
            }
            return docs
        }
    }
}

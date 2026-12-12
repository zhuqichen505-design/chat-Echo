package com.aiassistant.tools.search

import com.aiassistant.data.remote.RetrofitClient
import com.aiassistant.utils.WebSearchBundle
import com.aiassistant.utils.WebSearchDocument
import com.google.gson.JsonArray
import com.google.gson.JsonParser
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.Request
import java.util.concurrent.TimeUnit

/** Public, key-free independent index. Coverage and result counts depend on its index. */
class MwmblSearchEngine : WebSearchProvider {
    override val engineType = SearchEngineType.MWMBL
    override fun isReady() = true
    private val client = RetrofitClient.restHttpClient.newBuilder()
        .connectTimeout(15, TimeUnit.SECONDS).readTimeout(20, TimeUnit.SECONDS).build()

    override fun search(query: String, maxResults: Int): Result<WebSearchBundle> = runCatching {
        require(query.isNotBlank()) { "搜索关键词为空" }
        val url = "https://api.mwmbl.org/search/".toHttpUrl().newBuilder()
            .addQueryParameter("s", query.trim()).build()
        client.newCall(Request.Builder().url(url).header("Accept", "application/json").build()).execute().use { response ->
            check(response.isSuccessful) { "Mwmbl 搜索失败 (HTTP ${response.code})" }
            val docs = parseResults(response.body?.string().orEmpty()).take(maxResults.coerceIn(1, SearchLimits.MAX_REQUESTED))
            check(docs.isNotEmpty()) { "Mwmbl 未检索到结果；其独立索引覆盖有限，可切换其他搜索引擎" }
            WebSearchBundle(query.trim(), null, docs)
        }
    }

    companion object {
        fun parseResults(body: String): List<WebSearchDocument> {
            fun text(parts: JsonArray?): String = parts?.joinToString("") { el ->
                el.takeIf { it.isJsonObject }?.asJsonObject?.get("value")
                    ?.takeIf { it.isJsonPrimitive }?.asString.orEmpty()
            }.orEmpty()
            val root = runCatching { JsonParser.parseString(body) }.getOrNull() ?: return emptyList()
            if (!root.isJsonArray) return emptyList()
            return root.asJsonArray.mapNotNull { item ->
                val obj = item.takeIf { it.isJsonObject }?.asJsonObject ?: return@mapNotNull null
                val url = obj.get("url")?.takeIf { it.isJsonPrimitive }?.asString.orEmpty()
                if (!url.startsWith("https://") && !url.startsWith("http://")) return@mapNotNull null
                val titleArr = obj.get("title")?.takeIf { it.isJsonArray }?.asJsonArray
                val extractArr = obj.get("extract")?.takeIf { it.isJsonArray }?.asJsonArray
                val title = text(titleArr).ifBlank { url }
                WebSearchDocument(title, url, text(extractArr).take(1500).ifBlank { title })
            }.distinctBy { it.url }
        }
    }
}

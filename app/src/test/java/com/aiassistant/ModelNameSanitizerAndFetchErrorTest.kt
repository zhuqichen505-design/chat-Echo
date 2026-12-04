package com.aiassistant

import com.aiassistant.data.remote.HttpAccessDeniedException
import com.aiassistant.data.repository.ApiException
import com.aiassistant.data.repository.helpers.ModelFetchErrorFormatter
import com.aiassistant.domain.model.ModelNameSanitizer
import com.aiassistant.ui.screens.settings.cleanModelName
import com.aiassistant.ui.screens.settings.cleanModelNames
import com.aiassistant.ui.screens.settings.parseModelList
import com.aiassistant.utils.ApiKeyCoolingDownException
import com.google.gson.JsonSyntaxException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.EOFException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import javax.net.ssl.SSLHandshakeException
import javax.net.ssl.SSLPeerUnverifiedException

class ModelNameSanitizerAndFetchErrorTest {

    @Test
    fun sanitizerAllowsBracketPrefixedAndSuffixedRelayModelIds() {
        val valid = listOf(
            "[叶胜sp]gemini-2.5-pro",
            "[酒德亚纪sr]gemini-3.8-flash",
            "[量-恺撒]claude-opus-4-6",
            "[VIP][线路1]deepseek-r1",
            "gemini-2.5-pro[free]",
            "[VIP]gpt-5[high]",
            "vendor/Exact-ID",
            "openai/gpt-4o:free"
        )
        valid.forEach { id ->
            assertEquals(id, ModelNameSanitizer.sanitize("  $id  "))
            assertEquals(id, cleanModelName("  $id  "))
        }
        assertEquals(valid, cleanModelNames(valid + valid.first()))
    }

    @Test
    fun sanitizerRejectsMalformedJsonFragmentsQuotesControlsAndUnbalancedBrackets() {
        val invalid = listOf(
            "",
            "   ",
            "\"gpt-4\"",
            "'gpt-4'",
            "`gpt-4`",
            "\\gpt-4",
            "gpt-4\\",
            "[\"gpt-4\"",
            "[\"gpt-4\"]",
            "['gpt-4']",
            "gpt-4\"]",
            "[{\"id\":\"gpt-4\"}]",
            "[gpt-4",
            "gpt-4]",
            "]gpt-4",
            "gpt-4[",
            "]gpt-4[",
            "[a]gpt-4[",
            "[]",
            "[ ]gpt-4",
            "[[]]",
            "[",
            "]",
            "gpt-\u00004"
        )
        invalid.forEach { raw ->
            assertNull("Expected null for: $raw", ModelNameSanitizer.sanitize(raw))
            assertNull("Expected cleanModelName null for: $raw", cleanModelName(raw))
        }
    }

    @Test
    fun parseModelListSupportsJsonAndCommaFallbackWithBracketPrefixedModels() {
        val json = """["[叶胜sp]gemini-2.5-pro","[量-恺撒]claude-opus-4-6","gpt-5.5"]"""
        assertEquals(
            listOf("[叶胜sp]gemini-2.5-pro", "[量-恺撒]claude-opus-4-6", "gpt-5.5"),
            parseModelList(json)
        )

        val commaFallback = "[叶胜sp]gemini-2.5-pro, [量-恺撒]claude-opus-4-6"
        assertEquals(
            listOf("[叶胜sp]gemini-2.5-pro", "[量-恺撒]claude-opus-4-6"),
            parseModelList(commaFallback)
        )

        val brokenJson = """["gpt-4", "claude-3""""
        assertEquals(emptyList<String>(), parseModelList(brokenJson))
    }

    @Test
    fun formatterDistinguishesDnsTimeoutTlsConnectHttpJsonAndPolicyErrors() {
        val dnsAndroid = ModelFetchErrorFormatter.format(
            UnknownHostException("""Unable to resolve host "api.example.com": No address associated with hostname""")
        )
        assertTrue(dnsAndroid, dnsAndroid.contains("域名解析失败") && dnsAndroid.contains("api.example.com"))

        val dnsJvm = ModelFetchErrorFormatter.format(UnknownHostException("不知道这样的主机。 (api.example.com)"))
        assertTrue(dnsJvm, dnsJvm.contains("域名解析失败") && dnsJvm.contains("api.example.com"))

        val timeout = ModelFetchErrorFormatter.format(SocketTimeoutException("connect timed out"))
        assertTrue(timeout, timeout.contains("超时"))

        val tlsPeer = ModelFetchErrorFormatter.format(SSLPeerUnverifiedException("Hostname mismatch"))
        assertTrue(tlsPeer, tlsPeer.contains("HTTPS") && tlsPeer.contains("域名"))

        val tlsHandshake = ModelFetchErrorFormatter.format(SSLHandshakeException("Handshake failed"))
        assertTrue(tlsHandshake, tlsHandshake.contains("HTTPS") && tlsHandshake.contains("TLS"))

        val refused = ModelFetchErrorFormatter.format(ConnectException("Connection refused"))
        assertTrue(refused, refused.contains("连接被拒绝"))

        val eof = ModelFetchErrorFormatter.format(EOFException("unexpected end of stream"))
        assertTrue(eof, eof.contains("连接提前关闭"))

        val nonJson = ModelFetchErrorFormatter.format(JsonSyntaxException("Expected BEGIN_OBJECT but was STRING"))
        assertTrue(nonJson, nonJson.contains("不是有效的 JSON"))

        val httpDenied = ModelFetchErrorFormatter.format(HttpAccessDeniedException("HTTP 访问已关闭"))
        assertEquals("HTTP 访问已关闭", httpDenied)

        val cooling = ModelFetchErrorFormatter.format(ApiKeyCoolingDownException(30))
        assertTrue(cooling, cooling.contains("冷却中"))

        val emptyCatalogue = ModelFetchErrorFormatter.format(IllegalStateException("API 未返回有效的模型清单，请检查接口或手动输入模型名称"))
        assertEquals("API 未返回有效的模型清单，请检查接口或手动输入模型名称", emptyCatalogue)
    }

    @Test
    fun formatterExtractsJsonOrHtmlDetailAndRedactsEchoedSecrets() {
        val authErr = ModelFetchErrorFormatter.format(
            ApiException(
                401,
                "获取模型列表失败 (HTTP 401): raw",
                """{"error":{"message":"Invalid key sk-1234567890abcdef and Bearer secretToken999"}}"""
            )
        )
        assertTrue(authErr, authErr.contains("HTTP 401"))
        assertFalse(authErr, authErr.contains("sk-1234567890abcdef"))
        assertFalse(authErr, authErr.contains("secretToken999"))
        assertTrue(authErr, authErr.contains("[已隐藏密钥]") && authErr.contains("Bearer [已隐藏]"))

        val html502 = ModelFetchErrorFormatter.format(
            ApiException(
                502,
                "获取模型列表失败 (HTTP 502): html",
                "<!DOCTYPE html><html><head><title>502 Bad Gateway</title></head><body><h1>502</h1></body></html>"
            )
        )
        assertTrue(html502, html502.contains("HTTP 502") && html502.contains("502 Bad Gateway"))
        assertFalse(html502, html502.contains("<html>"))
    }
}

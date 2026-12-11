package dev.aaa1115910.biliapi.http

import dev.aaa1115910.biliapi.entity.sponsorblock.SponsorSegment
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.HttpRequestRetry
import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.compression.ContentEncoding
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpStatusCode
import io.ktor.http.isSuccess
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import kotlin.time.TimeSource

/**
 * BilibiliSponsorBlock API 客户端
 * 服务端项目: https://github.com/BilibiliSponsorBlock/server
 */
object SponsorBlockHttpApi {
    const val DEFAULT_HOST = "bsb.prts.cc"
    private const val API_PATH = "/api"
    private const val SERVER_LIST_URL =
        "https://raw.githubusercontent.com/BilibiliSponsorBlock/server_list/main/data/servers.json"

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }

    private val client = HttpClient(OkHttp) {
        install(ContentEncoding) {
            deflate(1.0F)
            gzip(0.9F)
        }
        install(HttpRequestRetry) {
            retryOnException(maxRetries = 2)
        }
    }

    private val statusClient = HttpClient(OkHttp) {
        install(HttpTimeout) { requestTimeoutMillis = 5_000 }
    }

    fun serverBaseUrl(address: String): String {
        val value = address.trim().ifBlank { DEFAULT_HOST }
        val url = if ("://" in value) value else "https://$value"
        return (url.toHttpUrlOrNull()?.toString() ?: url).trimEnd('/')
    }

    fun parseServerList(contents: String): List<SponsorBlockServer> =
        json.decodeFromString<SponsorBlockDirectory>(contents).servers
            .filter { it.url.toHttpUrlOrNull()?.isHttps == true }
            .map { it.copy(url = serverBaseUrl(it.url)) }
            .distinctBy { it.url }

    suspend fun getServerList(): List<SponsorBlockServer> {
        val response = statusClient.get(SERVER_LIST_URL)
        check(response.status.isSuccess()) { "HTTP ${response.status.value}" }
        return parseServerList(response.bodyAsText()).also { check(it.isNotEmpty()) }
    }

    /**
     * 获取视频的跳过片段
     * @param bvid 视频BV号
     * @param cid 视频CID
     * @param categories 需要查询的类别列表，默认查询所有
     * @return 片段列表，404时返回空列表
     */
    suspend fun getSkipSegments(
        bvid: String,
        cid: Long,
        categories: List<String>? = null,
        server: String = DEFAULT_HOST
    ): Result<List<SponsorSegment>> = runCatching {
        val response = client.get("${serverBaseUrl(server)}$API_PATH/skipSegments") {
            parameter("videoID", bvid)
            parameter("cid", cid.toString())

            categories?.forEach { category ->
                parameter("category", category)
            }
        }

        if (response.status == HttpStatusCode.NotFound) {
            emptyList()  // 没有片段数据时返回空列表
        } else {
            val responseText = response.bodyAsText()
            json.decodeFromString<List<SponsorSegment>>(responseText)
        }
    }

    /**
     * 检测服务器连通状态
     * 延迟包含连接和读取 /api/ready 响应所需时间。
     */
    suspend fun checkServerStatus(server: String): ServerStatus = try {
        val start = TimeSource.Monotonic.markNow()
        val response = statusClient.get("${serverBaseUrl(server)}$API_PATH/ready")
        if (response.status.isSuccess()) {
            response.bodyAsText()
            ServerStatus.Connected(start.elapsedNow().inWholeMilliseconds)
        } else {
            ServerStatus.Error("HTTP ${response.status.value}")
        }
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (error: Exception) {
        when (error) {
            is UnknownHostException -> ServerStatus.Error("无法解析主机名")
            is SocketTimeoutException, is HttpRequestTimeoutException -> ServerStatus.Error("连接超时")
            else -> ServerStatus.Error(error.message ?: "未知错误")
        }
    }
}

@Serializable
private data class SponsorBlockDirectory(val servers: List<SponsorBlockServer>)

@Serializable
data class SponsorBlockServer(val url: String, val region: String = "", val role: String = "")

sealed class ServerStatus {
    data class Connected(val latencyMs: Long) : ServerStatus()
    data class Error(val message: String) : ServerStatus()
    data object Checking : ServerStatus()
}

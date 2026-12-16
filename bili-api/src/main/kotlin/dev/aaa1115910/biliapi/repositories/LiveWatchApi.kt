package dev.aaa1115910.biliapi.repositories

import dev.aaa1115910.biliapi.BiliApiConstants
import dev.aaa1115910.biliapi.http.entity.BiliResponse
import dev.aaa1115910.biliapi.http.util.encWbi
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.*
import io.ktor.http.HttpHeaders
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.*
import java.util.UUID
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

data class WatchRoom(val id: Int, val anchor: Long, val parentArea: Int, val area: Int) {
    val valid get() = id > 0 && anchor > 0 && parentArea > 0 && area > 0
}

@Serializable
class WatchChallenge(
    val timestamp: Long,
    @SerialName("heartbeat_interval") val interval: Int = 60,
    @SerialName("secret_key") val key: String,
    @SerialName("secret_rule") val rules: List<Int>
) {
    init {
        require(timestamp > 0 && interval > 0 && key.isNotBlank())
        require(rules.isNotEmpty() && rules.all { it in 0..5 })
    }
}

internal fun liveDeviceCookie(headers: List<String>): String? = headers.asSequence()
    .flatMap { it.splitToSequence(';') }
    .map { it.trim() }
    .firstOrNull { it.startsWith("LIVE_BUVID=") && it.length > "LIVE_BUVID=".length }
    ?.substringAfter('=')?.takeIf { it.none(Char::isWhitespace) }

class LiveWatchSession(
    val room: WatchRoom, val device: String, private val uuid: String = UUID.randomUUID().toString()
) {
    init { require(room.valid && device.isNotBlank() && uuid.isNotBlank()) }

    private fun signature(sequence: Int, challenge: WatchChallenge, now: Long): String {
        val algorithms = listOf("HmacMD5", "HmacSHA1", "HmacSHA256", "HmacSHA224", "HmacSHA512", "HmacSHA384")
        val payload = buildJsonObject {
            put("platform", "web")
            put("parent_id", room.parentArea)
            put("area_id", room.area)
            put("seq_id", sequence)
            put("room_id", room.id)
            put("buvid", device)
            put("uuid", uuid)
            put("ets", challenge.timestamp)
            put("time", challenge.interval)
            put("ts", now)
        }
        // Each round signs the preceding lower-case hexadecimal string.
        return challenge.rules.fold(payload.toString()) { text, rule ->
            val algorithm = algorithms[rule]
            val mac = Mac.getInstance(algorithm)
            mac.init(SecretKeySpec(challenge.key.toByteArray(), algorithm))
            mac.doFinal(text.toByteArray()).joinToString("") { "%02x".format(it) }
        }
    }

    internal fun fields(sequence: Int, challenge: WatchChallenge?, now: Long): Map<String, String> {
        require(sequence >= 0 && (sequence == 0) == (challenge == null))
        return buildMap {
            put("id", "[${room.parentArea},${room.area},$sequence,${room.id}]")
            put("device", buildJsonArray { add(device); add(uuid) }.toString())
            put("ruid", room.anchor.toString())
            put("ts", now.toString())
            put("web_location", "444.8")
            put("ua", BiliApiConstants.USER_AGENT_WEB)
            if (challenge == null) {
                put("is_patch", "0")
                put("heart_beat", "[]")
            } else {
                put("s", signature(sequence, challenge, now))
                put("ets", challenge.timestamp.toString())
                put("benchmark", challenge.key)
                put("time", challenge.interval.toString())
                put("trackid", "-99998")
            }
        }
    }
}

object LiveWatchApi {
    // Do not send signed requests through URL logging interceptors.
    private val client by lazy {
        HttpClient(OkHttp) {
            followRedirects = false
            install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true }) }
        }
    }

    suspend fun deviceForRoom(id: Int): String? {
        require(id > 0)
        return client.prepareGet("https://live.bilibili.com/$id") {
            header(HttpHeaders.UserAgent, BiliApiConstants.USER_AGENT_WEB)
        }.execute { response ->
            liveDeviceCookie(response.headers.getAll(HttpHeaders.SetCookie).orEmpty())
        }
    }

    suspend fun report(
        account: LiveAccount, session: LiveWatchSession, sequence: Int, previous: WatchChallenge?
    ): WatchChallenge {
        require(account.csrf.isNotBlank())
        val step = if (sequence == 0) "E" else "X"
        val fields = session.fields(sequence, previous, System.currentTimeMillis())
        return client.post("https://live-trace.bilibili.com/xlive/data-interface/v1/x25Kn/$step") {
            header(HttpHeaders.UserAgent, BiliApiConstants.USER_AGENT_WEB)
            header(HttpHeaders.Cookie, "${account.cookie()}; LIVE_BUVID=${session.device}")
            header("Referer", "https://live.bilibili.com/${session.room.id}")
            header("Origin", "https://live.bilibili.com")
            fields.forEach { (key, value) -> parameter(key, value) }
            parameter("csrf", account.csrf)
            encWbi()
        }.body<BiliResponse<WatchChallenge>>().getResponseData()
    }
}

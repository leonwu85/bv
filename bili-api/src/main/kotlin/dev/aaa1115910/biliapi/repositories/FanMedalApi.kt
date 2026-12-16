package dev.aaa1115910.biliapi.repositories

import dev.aaa1115910.biliapi.http.entity.BiliResponse
import dev.aaa1115910.biliapi.http.entity.BiliResponseWithoutData
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.*
import io.ktor.client.request.forms.FormDataContent
import io.ktor.http.Parameters
import kotlinx.serialization.json.*

class LiveAccount(val uid: Long, val session: String, val csrf: String) {
    init { require(uid > 0 && session.isNotBlank()) }
    internal fun cookie() = "SESSDATA=$session; DedeUserID=$uid; bili_jct=$csrf"
}

data class FanMedal(
    val id: Long, val owner: Long, val anchor: String, val name: String, val level: Int,
    val wearing: Boolean, val intimacy: Int = 0, val next: Int = 0
)

data class FanMedalPage(val medals: List<FanMedal>, val hasMore: Boolean)
data class MedalVisibility(val space: Boolean, val wall: Boolean)

private fun JsonObject.number(key: String) = (get(key) as? JsonPrimitive)?.longOrNull ?: 0
private fun JsonObject.text(key: String) = (get(key) as? JsonPrimitive)?.contentOrNull.orEmpty()
private fun JsonObject.obj(key: String) = get(key) as? JsonObject ?: JsonObject(emptyMap())

internal fun parseMedals(data: JsonObject): FanMedalPage {
    val entries = listOf("special_list", "list").flatMap { (data[it] as? JsonArray).orEmpty() }
    val items = entries.mapNotNull { raw ->
        val item = raw as? JsonObject ?: return@mapNotNull null
        val info = item.obj("uinfo_medal")
        val medal = item.obj("medal")
        val anchor = item.obj("anchor_info")
        val owner = listOf(info.number("ruid"), medal.number("target_id"), anchor.number("uid"))
            .firstOrNull { it > 0 } ?: return@mapNotNull null
        FanMedal(
            info.number("id").takeIf { it > 0 } ?: medal.number("medal_id"),
            owner, anchor.text("nick_name").ifBlank { "UID $owner" },
            info.text("name").ifBlank { medal.text("medal_name") },
            (info.number("level").takeIf { it > 0 } ?: medal.number("level")).toInt(),
            medal.number("wearing_status") == 1L,
            medal.number("intimacy").toInt(), medal.number("next_intimacy").toInt()
        )
    }
    return FanMedalPage(items.groupBy { it.owner }.values.map { list ->
        val best = list.firstOrNull { it.id > 0 } ?: list.first()
        best.copy(wearing = list.any { it.wearing })
    }, data.obj("page_info").text("has_more") in setOf("true", "1"))
}

internal fun parseVisibility(data: JsonObject): MedalVisibility {
    val configs = data.obj("configs")
    fun enabled(key: String) = when (configs.obj(key).text("status")) {
        "1" -> true
        "0" -> false
        else -> error("展示设置不可用")
    }
    return MedalVisibility(!enabled("close_space_medal"), !enabled("only_show_wearing"))
}

internal fun lookupMedal(data: JsonObject, owner: Long): FanMedal? {
    val lookup = data.obj("lookup_v2")
    if (owner <= 0 || lookup.number("ruid") != owner || lookup.number("id") <= 0) return null
    return FanMedal(lookup.number("id"), owner, "", lookup.text("name"),
        lookup.number("level").toInt(), data.obj("curr_weared_v2").number("ruid") == owner)
}

class FanMedalApi internal constructor(private val client: HttpClient) {
    private val panel = "https://api.live.bilibili.com/xlive/app-ucenter/v1/fansMedal"
    private val labs = "https://api.live.bilibili.com/xlive/web-ucenter/v1/labs"

    private suspend fun get(account: LiveAccount, url: String, vararg params: Pair<String, Any>) =
        client.get(url) {
            header("Cookie", account.cookie())
            params.forEach { (name, value) -> parameter(name, value) }
        }.body<BiliResponse<JsonObject>>().getResponseData()

    private suspend fun post(account: LiveAccount, url: String, vararg fields: Pair<String, String>) {
        require(account.csrf.isNotBlank()) { "请重新登录" }
        client.post(url) {
            header("Cookie", account.cookie())
            setBody(FormDataContent(Parameters.build {
                fields.forEach { (key, value) -> append(key, value) }
                append("csrf", account.csrf)
                append("csrf_token", account.csrf)
            }))
        }.body<BiliResponseWithoutData>().requireSuccess()
    }

    suspend fun page(account: LiveAccount, page: Int) =
        parseMedals(get(account, "$panel/panel", "page" to page, "page_size" to 20))

    suspend fun lookup(account: LiveAccount, owner: Long) = lookupMedal(
        get(account, "$panel/user_medal_info", "uid" to account.uid, "up_uid" to owner), owner
    )

    suspend fun wear(account: LiveAccount, id: Long) {
        require(id > 0)
        post(account, "$panel/wear", "medal_id" to id.toString(), "room_id" to "0", "target_id" to "0")
    }

    suspend fun takeOff(account: LiveAccount) =
        post(account, "$panel/take_off", "room_id" to "0", "target_id" to "0")

    suspend fun delete(account: LiveAccount, id: Long) {
        require(id > 0)
        post(account, "$panel/web_room/del_medal", "medal_id" to id.toString())
    }

    suspend fun visibility(account: LiveAccount) = parseVisibility(get(account, "$labs/ConfigPlugs"))

    suspend fun setVisibility(account: LiveAccount, wall: Boolean, visible: Boolean) =
        post(account, "$labs/EditPlugs", "key" to if (wall) "only_show_wearing" else "close_space_medal",
            "status" to if (visible) "0" else "1")
}

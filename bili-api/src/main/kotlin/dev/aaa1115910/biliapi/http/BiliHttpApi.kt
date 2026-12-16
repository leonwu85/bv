package dev.aaa1115910.biliapi.http

import com.tfowl.ktor.client.plugins.JsoupPlugin
import dev.aaa1115910.biliapi.entity.user.DynamicImageDraft
import dev.aaa1115910.biliapi.entity.pgc.PgcType
import dev.aaa1115910.biliapi.entity.message.MessageFeedType
import dev.aaa1115910.biliapi.http.BiliHttpApi.getRegionDynamic
import dev.aaa1115910.biliapi.BiliApiConstants.USER_AGENT_APP
import dev.aaa1115910.biliapi.BiliApiConstants.USER_AGENT_WEB
import dev.aaa1115910.biliapi.entity.video.VideoHighEnergy
import dev.aaa1115910.biliapi.http.entity.BiliResponse
import dev.aaa1115910.biliapi.http.entity.BiliResponseWithoutData
import dev.aaa1115910.biliapi.http.entity.VVoucherException
import dev.aaa1115910.biliapi.http.entity.danmaku.DanmakuData
import dev.aaa1115910.biliapi.http.entity.danmaku.DanmakuPostData
import dev.aaa1115910.biliapi.http.entity.danmaku.DanmakuResponse
import dev.aaa1115910.biliapi.http.entity.dynamic.DynamicData
import dev.aaa1115910.biliapi.http.entity.dynamic.CreateDynamicData
import dev.aaa1115910.biliapi.http.entity.dynamic.CreateReserveData
import dev.aaa1115910.biliapi.http.entity.dynamic.CreateVoteData
import dev.aaa1115910.biliapi.http.entity.dynamic.DynamicDetailData
import dev.aaa1115910.biliapi.http.entity.dynamic.DynamicEmotePanelData
import dev.aaa1115910.biliapi.http.entity.dynamic.DynamicEntranceData
import dev.aaa1115910.biliapi.http.entity.dynamic.DynamicFollowUpData
import dev.aaa1115910.biliapi.http.entity.dynamic.DynamicImageUploadData
import dev.aaa1115910.biliapi.http.entity.dynamic.DynamicMentionData
import dev.aaa1115910.biliapi.http.entity.dynamic.DynamicReserveInfoData
import dev.aaa1115910.biliapi.http.entity.dynamic.DynamicTopicListData
import dev.aaa1115910.biliapi.http.entity.dynamic.DynamicTopicFeedResponse
import dev.aaa1115910.biliapi.http.entity.dynamic.DynamicUpListData
import dev.aaa1115910.biliapi.http.entity.dynamic.DynamicVoteInfoData
import dev.aaa1115910.biliapi.http.entity.dynamic.DynamicVoteResultData
import dev.aaa1115910.biliapi.http.entity.dynamic.ArticleViewData
import dev.aaa1115910.biliapi.http.entity.dynamic.OpusDetailData
import dev.aaa1115910.biliapi.http.entity.history.HistoryData
import dev.aaa1115910.biliapi.http.entity.home.RcmdIndexData
import dev.aaa1115910.biliapi.http.entity.home.RcmdTopData
import dev.aaa1115910.biliapi.http.entity.index.IndexResultData
import dev.aaa1115910.biliapi.http.entity.pgc.PgcFeedData
import dev.aaa1115910.biliapi.http.entity.pgc.PgcFeedV3Data
import dev.aaa1115910.biliapi.http.entity.pgc.PgcWebInitialStateData
import dev.aaa1115910.biliapi.entity.pgc.index.PgcIndexConditionData
import dev.aaa1115910.biliapi.http.entity.region.RegionBanner
import dev.aaa1115910.biliapi.http.entity.region.RegionDynamic
import dev.aaa1115910.biliapi.http.entity.region.RegionDynamicList
import dev.aaa1115910.biliapi.http.entity.region.RegionFeedRcmd
import dev.aaa1115910.biliapi.http.entity.region.RegionLocs
import dev.aaa1115910.biliapi.http.entity.reply.CommentData
import dev.aaa1115910.biliapi.http.entity.reply.CommentReplyData
import dev.aaa1115910.biliapi.http.entity.search.AppSearchSquareData
import dev.aaa1115910.biliapi.http.entity.search.KeywordSuggest
import dev.aaa1115910.biliapi.http.entity.search.SearchRecommendData
import dev.aaa1115910.biliapi.http.entity.search.SearchResultData
import dev.aaa1115910.biliapi.http.entity.search.SearchTendingData
import dev.aaa1115910.biliapi.http.entity.search.WebSearchSquareData
import dev.aaa1115910.biliapi.http.entity.season.AppSeasonData
import dev.aaa1115910.biliapi.http.entity.season.FollowingSeasonAppData
import dev.aaa1115910.biliapi.http.entity.season.FollowingSeasonWebData
import dev.aaa1115910.biliapi.http.entity.season.SeasonFollowData
import dev.aaa1115910.biliapi.http.entity.season.WebSeasonData
import dev.aaa1115910.biliapi.http.entity.toview.ToViewData
import dev.aaa1115910.biliapi.http.entity.user.AppSpaceVideoData
import dev.aaa1115910.biliapi.http.entity.user.AppUserSpaceData
import dev.aaa1115910.biliapi.http.entity.user.FollowAction
import dev.aaa1115910.biliapi.http.entity.user.FollowActionSource
import dev.aaa1115910.biliapi.http.entity.user.MyInfoData
import dev.aaa1115910.biliapi.http.entity.user.RelationData
import dev.aaa1115910.biliapi.http.entity.user.RelationStat
import dev.aaa1115910.biliapi.http.entity.user.UserCardData
import dev.aaa1115910.biliapi.http.entity.user.UserFollowData
import dev.aaa1115910.biliapi.http.entity.user.UserInfoData
import dev.aaa1115910.biliapi.http.entity.user.UserNavStatData
import dev.aaa1115910.biliapi.http.entity.user.WebSpaceVideoData
import dev.aaa1115910.biliapi.http.entity.user.favorite.FavoriteFolderInfo
import dev.aaa1115910.biliapi.http.entity.user.favorite.FavoriteFolderInfoListData
import dev.aaa1115910.biliapi.http.entity.user.favorite.FavoriteItemIdListResponse
import dev.aaa1115910.biliapi.http.entity.user.favorite.SpaceFavoriteData
import dev.aaa1115910.biliapi.http.entity.user.favorite.SpaceFavoriteFolderListData
import dev.aaa1115910.biliapi.http.entity.user.favorite.UserFavoriteFoldersData
import dev.aaa1115910.biliapi.http.entity.user.garb.Equip
import dev.aaa1115910.biliapi.http.entity.user.garb.EquipPart
import dev.aaa1115910.biliapi.http.entity.video.AddCoin
import dev.aaa1115910.biliapi.http.entity.video.ArchiveRelation
import dev.aaa1115910.biliapi.http.entity.video.CheckSentCoin
import dev.aaa1115910.biliapi.http.entity.video.CheckVideoFavoured
import dev.aaa1115910.biliapi.http.entity.video.GaiaVgateRegisterData
import dev.aaa1115910.biliapi.http.entity.video.GaiaVgateValidateData
import dev.aaa1115910.biliapi.http.entity.video.InteractiveEdgeInfo
import dev.aaa1115910.biliapi.http.entity.video.PlayUrlData
import dev.aaa1115910.biliapi.http.entity.video.PlayUrlV2Data
import dev.aaa1115910.biliapi.http.entity.video.PopularVideoData
import dev.aaa1115910.biliapi.http.entity.video.RankVideoData
import dev.aaa1115910.biliapi.http.entity.video.RelatedVideosResponse
import dev.aaa1115910.biliapi.http.entity.video.SetVideoFavorite
import dev.aaa1115910.biliapi.http.entity.video.Tag
import dev.aaa1115910.biliapi.http.entity.video.TagDetail
import dev.aaa1115910.biliapi.http.entity.video.TagTopVideosResponse
import dev.aaa1115910.biliapi.http.entity.video.Timeline
import dev.aaa1115910.biliapi.http.entity.video.TimelineAppData
import dev.aaa1115910.biliapi.http.entity.video.VideoDetail
import dev.aaa1115910.biliapi.http.entity.video.VideoInfo
import dev.aaa1115910.biliapi.http.entity.video.VideoMoreInfo
import dev.aaa1115910.biliapi.http.entity.video.VideoPlayerInfo
import dev.aaa1115910.biliapi.http.entity.video.VideoOnlineTotal
import dev.aaa1115910.biliapi.http.entity.video.VideoShot
import dev.aaa1115910.biliapi.http.entity.web.NavResponseData
import dev.aaa1115910.biliapi.http.plugins.BiliUserAgent
import dev.aaa1115910.biliapi.http.util.BiliAppConf
import dev.aaa1115910.biliapi.http.util.WebDeviceCookies
import dev.aaa1115910.biliapi.http.util.encAppGet
import dev.aaa1115910.biliapi.http.util.encWbi
import dev.aaa1115910.biliapi.http.util.encApiSign
import dev.aaa1115910.biliapi.http.util.signWbi
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.retry
import io.ktor.client.plugins.HttpRequestRetry
import io.ktor.client.plugins.UserAgent
import io.ktor.client.plugins.compression.ContentEncoding
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.forms.FormDataContent
import io.ktor.client.request.forms.MultiPartFormDataContent
import io.ktor.client.request.forms.formData
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsChannel
import io.ktor.client.statement.bodyAsText
import io.ktor.client.statement.readRawBytes
import io.ktor.http.ContentType
import io.ktor.http.Headers
import io.ktor.http.HttpHeaders
import io.ktor.http.Parameters
import io.ktor.http.URLProtocol
import io.ktor.http.contentType
import io.ktor.serialization.kotlinx.json.json
import io.ktor.utils.io.InternalAPI
import io.ktor.utils.io.jvm.javaio.toInputStream
import kotlinx.coroutines.CoroutineScope
import bilibili.community.service.dm.v1.DmSegMobileReply
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import org.jsoup.nodes.Document
import java.util.concurrent.ConcurrentHashMap
import javax.xml.parsers.DocumentBuilderFactory
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi
import kotlin.random.Random

@Suppress("SpellCheckingInspection")
object BiliHttpApi {
    private const val VIDEO_MORE_INFO_CACHE_TTL_MILLIS = 30_000L

    private var endPoint: String = "api.bilibili.com"
    private lateinit var client: HttpClient

    // 用于获取 sessData 的提供者，由应用层设置
    var sessDataProvider: () -> String = { "" }
    // 用于获取 buvid3 的提供者，由应用层设置
    var buvid3Provider: () -> String? = { null }
    var webDeviceCookiesProvider: () -> WebDeviceCookies? = { null }

    private val json = Json {
        coerceInputValues = true
        ignoreUnknownKeys = true
        prettyPrint = true
    }

    var wbiImgKey: String? = null
    var wbiSubKey: String? = null
    private var wbiLastRefreshDate = 0L

    // 缓存相关变量
    private data class CacheEntry<T>(
        val data: T,
        var expireTime: Long
    )

    private val videoMoreInfoCache = ConcurrentHashMap<String, CacheEntry<BiliResponse<VideoMoreInfo>>>()

    init {
        createClient()
        CoroutineScope(Dispatchers.IO).launch {
            updateWbi()
        }
    }

    private fun createClient() {
        client = HttpClient(OkHttp) {
            install(UserAgent) {
                agent = USER_AGENT_WEB
            }
            install(ContentNegotiation) {
                json(json)
            }
            install(ContentEncoding) {
                deflate(1.0F)
                gzip(0.9F)
            }
            install(HttpRequestRetry) {
                retryOnException(maxRetries = 2)
            }
            install(JsoupPlugin)
            defaultRequest {
                url {
                    host = endPoint
                    protocol = URLProtocol.HTTPS
                }
            }
        }.apply {
            encApiSign()
        }
    }

    private fun HttpRequestBuilder.appendWebCookie(
        sessData: String? = null,
        dedeUserID: Long? = null,
        buvid3: String? = null,
        dedeUserIDCkMd5: String? = null,
        biliJct: String? = null,
        sid: String? = null,
        gaiaVtoken: String? = null
    ) {
        val cookieParts = mutableListOf<String>()
        sessData?.takeIf { it.isNotBlank() }?.let { cookieParts.add("SESSDATA=$it") }
        dedeUserID?.let { cookieParts.add("DedeUserID=$it") }
        dedeUserIDCkMd5?.takeIf { it.isNotBlank() }?.let { cookieParts.add("DedeUserID__ckMd5=$it") }
        biliJct?.takeIf { it.isNotBlank() }?.let { cookieParts.add("bili_jct=$it") }
        sid?.takeIf { it.isNotBlank() }?.let { cookieParts.add("sid=$it") }
        buvid3?.takeIf { it.isNotBlank() }?.let { cookieParts.add("buvid3=$it") }
        gaiaVtoken?.takeIf { it.isNotBlank() }?.let { cookieParts.add("x-bili-gaia-vtoken=$it") }
        if (cookieParts.isNotEmpty()) {
            header("Cookie", cookieParts.joinToString("; "))
        }
    }

    /**
     * 检查响应体是否包含风控 v_voucher。
     *
     * 当 API 返回 `{"code":0| -352,"data":{"v_voucher":"voucher_xxx"}}` 时，
     * 表示触发了风控，需要通过 Geetest 验证，此方法会抛出 [VVoucherException]。
     */
    private fun checkForVVoucher(bodyText: String) {
        runCatching {
            val root = json.parseToJsonElement(bodyText).jsonObject
            val data = root["data"]?.jsonObject ?: root["result"]?.jsonObject ?: return
            val vVoucher = data["v_voucher"]?.jsonPrimitive?.contentOrNull
            if (!vVoucher.isNullOrBlank()) {
                throw VVoucherException(vVoucher)
            }
        }.onFailure {
            if (it is VVoucherException) throw it
            // JSON 解析失败不影响正常流程
        }
    }

    suspend fun getMessageFeedData(
        type: MessageFeedType,
        cursorId: Long? = null,
        cursorTime: Long? = null,
        sessData: String? = null,
        dedeUserID: Long? = null,
        buvid3: String? = null
    ): JsonObject {
        val path = when (type) {
            MessageFeedType.Reply -> "/x/msgfeed/reply"
            MessageFeedType.At -> "/x/msgfeed/at"
            MessageFeedType.Like -> "/x/msgfeed/like"
            MessageFeedType.System -> error("系统通知使用 getSystemMessageFeedData")
        }
        val timeKey = when (type) {
            MessageFeedType.Reply -> "reply_time"
            MessageFeedType.At -> "at_time"
            MessageFeedType.Like -> "like_time"
            MessageFeedType.System -> ""
        }
        val response = client.get(path) {
            parameter("id", cursorId)
            parameter(timeKey, cursorTime)
            parameter("platform", "web")
            parameter("mobi_app", "web")
            parameter("build", 0)
            parameter("web_location", 333.40164)
            appendWebCookie(sessData = sessData, dedeUserID = dedeUserID, buvid3 = buvid3)
        }.bodyAsText()
        return responseData(response)
    }

    suspend fun getSystemMessageFeedData(
        cursor: Long? = null,
        pageSize: Int = 20,
        sessData: String? = null,
        dedeUserID: Long? = null,
        buvid3: String? = null
    ): JsonArray {
        val response = client.get("https://message.bilibili.com/x/sys-msg/query_notify_list") {
            parameter("cursor", cursor)
            parameter("page_size", pageSize)
            parameter("mobi_app", "web")
            parameter("build", 0)
            parameter("web_location", 333.40164)
            appendWebCookie(sessData = sessData, dedeUserID = dedeUserID, buvid3 = buvid3)
        }.bodyAsText()
        return responseDataElement(response) as? JsonArray ?: JsonArray(emptyList())
    }

    suspend fun updateSystemMessageCursor(
        cursor: Long,
        csrf: String? = null,
        sessData: String? = null,
        dedeUserID: Long? = null,
        buvid3: String? = null
    ) {
        val response = client.get("https://message.bilibili.com/x/sys-msg/update_cursor") {
            parameter("csrf", csrf)
            parameter("cursor", cursor)
            parameter("has_up", 0)
            parameter("build", 0)
            parameter("mobi_app", "web")
            appendWebCookie(sessData = sessData, dedeUserID = dedeUserID, buvid3 = buvid3)
        }.bodyAsText()
        responseData(response)
    }

    suspend fun deleteMessageFeedItem(
        type: MessageFeedType,
        id: String,
        csrf: String? = null,
        sessData: String? = null,
        dedeUserID: Long? = null,
        buvid3: String? = null
    ) {
        val deleteType = when (type) {
            MessageFeedType.Like -> 0
            MessageFeedType.Reply -> 1
            MessageFeedType.At -> 2
            MessageFeedType.System -> error("系统通知使用 deleteSystemMessageFeedItem")
        }
        val response = client.post("/x/msgfeed/del") {
            setBody(
                FormDataContent(
                    Parameters.build {
                        append("tp", deleteType.toString())
                        append("id", id)
                        append("build", "0")
                        append("mobi_app", "web")
                        csrf?.let {
                            append("csrf_token", it)
                            append("csrf", it)
                        }
                    }
                )
            )
            appendWebCookie(sessData = sessData, dedeUserID = dedeUserID, buvid3 = buvid3)
        }.bodyAsText()
        responseData(response)
    }

    suspend fun deleteSystemMessageFeedItem(
        id: String,
        csrf: String? = null,
        sessData: String? = null,
        dedeUserID: Long? = null,
        buvid3: String? = null
    ) {
        val response = client.post("https://message.bilibili.com/x/sys-msg/del_notify_list") {
            parameter("mobi_app", "android")
            parameter("csrf", csrf)
            contentType(ContentType.Application.Json)
            setBody(
                buildJsonObject {
                    csrf?.let { put("csrf", it) }
                    put("ids", JsonArray(listOf(JsonPrimitive(id))))
                    put("station_ids", JsonArray(emptyList()))
                    put("type", 4)
                    put("mobi_app", "android")
                }
            )
            appendWebCookie(sessData = sessData, dedeUserID = dedeUserID, buvid3 = buvid3)
        }.bodyAsText()
        responseData(response)
    }

    private fun responseData(raw: String): JsonObject =
        responseDataElement(raw).jsonObject

    private fun responseDataElement(raw: String): JsonElement {
        val root = json.parseToJsonElement(raw).jsonObject
        val code = root["code"]?.jsonPrimitive?.int ?: -1
        if (code != 0) {
            throw IllegalStateException(root["message"]?.jsonPrimitive?.contentOrNull ?: "请求失败")
        }
        val data = root["data"]
        return if (data == null || data is JsonNull) JsonObject(emptyMap()) else data
    }

    /**
     * 获取热门视频列表
     */
    suspend fun getPopularVideoData(
        pageNumber: Int = 1,
        pageSize: Int = 20,
        sessData: String = ""
    ): BiliResponse<PopularVideoData> = client.get("/x/web-interface/popular") {
        parameter("pn", pageNumber)
        parameter("ps", pageSize)
        header("Cookie", "SESSDATA=$sessData;")
    }.body()

    /**
     * 获取视频排行榜
     */
    suspend fun getRankVideoData(
        rid: Int,
        type: String = "all",
        sessData: String? = null
    ): BiliResponse<RankVideoData> = client.get("/x/web-interface/ranking/v2") {
        parameter("rid", rid)
        parameter("type", type)
        sessData?.let { header("Cookie", "SESSDATA=$it;") }
        encWbi()
    }.body()

    /**
     * 获取视频详细信息
     */
    suspend fun getVideoInfo(
        av: Int? = null,
        bv: String? = null,
        sessData: String? = null
    ): BiliResponse<VideoInfo> = client.get("/x/web-interface/wbi/view") {
        parameter("aid", av)
        parameter("bvid", bv)
        sessData?.let { header("Cookie", "SESSDATA=$sessData;") }
    }.body()

    /**
     * 获取视频超详细信息
     */
    suspend fun getVideoDetail(
        av: Long? = null,
        bv: String? = null,
        sessData: String? = null
    ): BiliResponse<VideoDetail> = client.get("/x/web-interface/wbi/view/detail") {
        require(av != null || bv != null) { "av and bv cannot be null at the same time" }
        av?.let { parameter("aid", it) }
        bv?.let { parameter("bvid", it) }
        appendWebCookie(
            sessData = sessData,
            buvid3 = buvid3Provider()
        )
        header("Referer", "https://www.bilibili.com/")
    }.body()

    /**
     * 获取视频流
     */
    suspend fun getVideoPlayUrl(
        av: Long? = null,
        bv: String? = null,
        cid: Long,
        qn: Int? = null,
        fnval: Int? = null,
        fnver: Int? = null,
        fourk: Int? = 0,
        session: String? = null,
        otype: String = "json",
        type: String = "",
        platform: String = "oc",
        sessData: String? = null,
        dedeUserID: Long? = null,
        buvid3: String? = null,
        dedeUserIDCkMd5: String? = null,
        biliJct: String? = null,
        sid: String? = null,
        tryLook: Boolean = false,
        gaiaVtoken: String? = null
    ): BiliResponse<PlayUrlData> {
        val response = client.get("/x/player/playurl") {
            require(av != null || bv != null) { "av and bv cannot be null at the same time" }
            parameter("avid", av)
            parameter("bvid", bv)
            parameter("cid", cid)
            parameter("qn", qn)
            parameter("fnval", fnval)
            parameter("fnver", fnver)
            parameter("fourk", fourk)
            parameter("session", session)
            parameter("otype", otype)
            parameter("type", type)
            parameter("platform", platform)
            if (tryLook) parameter("try_look", 1)
            gaiaVtoken?.takeIf { it.isNotBlank() }?.let { parameter("gaia_vtoken", it) }
            appendWebCookie(
                sessData = sessData,
                dedeUserID = dedeUserID,
                buvid3 = buvid3,
                dedeUserIDCkMd5 = dedeUserIDCkMd5,
                biliJct = biliJct,
                sid = sid,
                gaiaVtoken = gaiaVtoken
            )
        }
        val bodyText = response.bodyAsText()
        checkForVVoucher(bodyText)
        return json.decodeFromString(bodyText)
    }

    /**
     * 获取 DLNA 投屏使用的单流播放地址。
     *
     * @param objectId UGC 使用 avid，PGC 使用 epid
     * @param playurlType UGC 为 1，PGC 为 2
     */
    suspend fun getTvPlayUrl(
        accessKey: String? = null,
        cid: Long,
        objectId: Long,
        playurlType: Int,
        qn: Int = 80,
    ): BiliResponse<PlayUrlData> = client.get("/x/tv/playurl") {
        accessKey?.takeIf { it.isNotBlank() }?.let {
            parameter("access_key", it)
        }
        parameter("actionKey", "appkey")
        parameter("cid", cid)
        parameter("fourk", 1)
        parameter("is_proj", 1)
        accessKey?.takeIf { it.isNotBlank() }?.let {
            parameter("mobile_access_key", it)
        }
        parameter("object_id", objectId)
        parameter("mobi_app", "android")
        parameter("platform", "android")
        parameter("playurl_type", playurlType)
        parameter("protocol", 0)
        parameter("qn", qn)

        // Logged-in App requests are signed by the client's request interceptor.
        // Guest requests have no access_key marker, so sign them explicitly here.
        if (accessKey.isNullOrBlank()) encAppGet()
    }.body()

    suspend fun getVideoWbiPlayUrl(
        av: Long? = null,
        bv: String? = null,
        cid: Long,
        qn: Int? = null,
        fnval: Int? = null,
        fnver: Int? = null,
        fourk: Int? = 0,
        sessData: String? = null,
        dedeUserID: Long? = null,
        buvid3: String? = null,
        dedeUserIDCkMd5: String? = null,
        biliJct: String? = null,
        sid: String? = null,
        tryLook: Boolean = false,
        gaiaVtoken: String? = null
    ): BiliResponse<PlayUrlData> {
        require(av != null || bv != null) { "av and bv cannot be null at the same time" }
        val params = Parameters.build {
            av?.let { append("avid", it.toString()) }
            bv?.takeIf { it.isNotBlank() }?.let { append("bvid", it) }
            append("cid", cid.toString())
            qn?.let { append("qn", it.toString()) }
            fnval?.let { append("fnval", it.toString()) }
            fnver?.let { append("fnver", it.toString()) }
            fourk?.let { append("fourk", it.toString()) }
            append("voice_balance", "1")
            append("gaia_source", "pre-load")
            append("isGaiaAvoided", "true")
            append("web_location", "1315873")
            if (tryLook) append("try_look", "1")
            gaiaVtoken?.takeIf { it.isNotBlank() }?.let { append("gaia_vtoken", it) }
            append("dm_img_list", "[]")
            append("dm_img_str", randomWbiDmString(minLength = 16, maxLength = 64))
            append("dm_cover_img_str", randomWbiDmString(minLength = 32, maxLength = 128))
            append("dm_img_inter", """{"ds":[],"wh":[0,0,0],"of":[0,0,0]}""")
        }

        val response = client.get("/x/player/wbi/playurl") {
            params.entries().forEach { (key, values) ->
                values.forEach { value -> parameter(key, value) }
            }
            appendWebCookie(
                sessData = sessData,
                dedeUserID = dedeUserID,
                buvid3 = buvid3,
                dedeUserIDCkMd5 = dedeUserIDCkMd5,
                biliJct = biliJct,
                sid = sid,
                gaiaVtoken = gaiaVtoken
            )
        }
        val bodyText = response.bodyAsText()
        checkForVVoucher(bodyText)
        return json.decodeFromString(bodyText)
    }

    @OptIn(ExperimentalEncodingApi::class)
    private fun randomWbiDmString(minLength: Int, maxLength: Int): String {
        val length = Random.nextInt(from = minLength, until = maxLength + 1)
        val bytes = ByteArray(length) {
            (0x26 + Random.nextInt(0x59)).toByte()
        }
        return Base64.encode(bytes)
            .dropLast(2)
    }

    suspend fun getVideoPlayerInfo(
        av: Long? = null,
        bv: String? = null,
        cid: Long,
        sessData: String? = null,
    ): BiliResponse<VideoPlayerInfo> = client.get("/x/player/v2") {
        parameter("aid", av)
        parameter("bvid", bv)
        parameter("cid", cid)
        sessData?.let { header("Cookie", "SESSDATA=$sessData;") }
    }.body()

    suspend fun getVideoPlayerWbiInfo(
        av: Long? = null,
        bv: String? = null,
        cid: Long,
        seasonId: Int? = null,
        epid: Int? = null,
        sessData: String? = null,
    ): BiliResponse<VideoPlayerInfo> {
        require(av != null || bv != null) { "av and bv cannot be null at the same time" }
        return client.get("/x/player/wbi/v2") {
            av?.let { parameter("aid", it) }
            bv?.let { parameter("bvid", it) }
            parameter("cid", cid)
            seasonId?.takeIf { it > 0 }?.let { parameter("season_id", it) }
            epid?.takeIf { it > 0 }?.let { parameter("ep_id", it) }
            sessData?.let { header("Cookie", "SESSDATA=$sessData;") }
        }.body()
    }

    suspend fun getInteractiveEdgeInfo(
        bvid: String,
        graphVersion: Int,
        edgeId: Long? = null,
        sessData: String? = null,
    ): BiliResponse<InteractiveEdgeInfo> = client.get("/x/stein/edgeinfo_v2") {
        parameter("bvid", bvid)
        parameter("graph_version", graphVersion)
        parameter("edge_id", edgeId)
        sessData?.let { header("Cookie", "SESSDATA=$sessData;") }
        header("referer", "https://www.bilibili.com")
    }.body()

    /**
     * 获取剧集视频流
     */
    suspend fun getPgcVideoPlayUrl(
        av: Long? = null,
        bv: String? = null,
        epid: Int? = null,
        cid: Long? = null,
        qn: Int? = null,
        fnval: Int? = null,
        fnver: Int? = null,
        fourk: Int? = null,
        session: String? = null,
        supportMultiAudio: Boolean? = null,
        drmTechType: Int? = null,
        fromClient: String? = null,
        sessData: String? = null,
        dedeUserID: Long? = null,
        buvid3: String? = null,
        gaiaVtoken: String? = null
    ): BiliResponse<PlayUrlData> {
        val response = client.get("/pgc/player/web/playurl") {
            require(av != null || bv != null) { "av and bv cannot be null at the same time" }
            require(epid != null || cid != null) { "epid and cid cannot be null at the same time" }
            av?.let { parameter("avid", it) }
            bv?.let { parameter("bvid", it) }
            epid?.let { parameter("ep_id", it) }
            cid?.let { parameter("cid", it) }
            parameter("voice_balance", 1)
            qn?.let { parameter("qn", it) }
            fnval?.let { parameter("fnval", it) }
            fnver?.let { parameter("fnver", it) }
            fourk?.let { parameter("fourk", it) }
            session?.let { parameter("session", it) }
            supportMultiAudio?.let { parameter("support_multi_audio", it) }
            drmTechType?.let { parameter("drm_tech_type", it) }
            fromClient?.let { parameter("from_client", it) }
            gaiaVtoken?.takeIf { it.isNotBlank() }?.let { parameter("gaia_vtoken", it) }
            val cookieParts = mutableListOf<String>()
            sessData?.let { cookieParts.add("SESSDATA=$it") }
            dedeUserID?.let { cookieParts.add("DedeUserID=$it") }
            buvid3?.let { cookieParts.add("buvid3=$it") }
            gaiaVtoken?.takeIf { it.isNotBlank() }?.let { cookieParts.add("x-bili-gaia-vtoken=$it") }
            if (cookieParts.isNotEmpty()) header("Cookie", cookieParts.joinToString(";"))
            //必须得加上 referer 才能通过账号身份验证
            header("referer", "https://www.bilibili.com")
        }
        val bodyText = response.bodyAsText()
        checkForVVoucher(bodyText)
        return json.decodeFromString(bodyText)
    }

    /**
     * 获取剧集视频流 v2
     */
    suspend fun getPgcVideoPlayUrlV2(
        av: Long? = null,
        bv: String? = null,
        epid: Int? = null,
        cid: Long? = null,
        qn: Int? = null,
        fnval: Int? = null,
        fnver: Int? = null,
        fourk: Int? = null,
        session: String? = null,
        supportMultiAudio: Boolean? = null,
        drmTechType: Int? = null,
        fromClient: String? = null,
        sessData: String? = null,
        buvid3: String? = null,
        tryLook: Boolean = false,
        gaiaVtoken: String? = null
    ): BiliResponse<PlayUrlV2Data> {
        val response = client.get("/pgc/player/web/v2/playurl") {
            av?.let { parameter("avid", it) }
            bv?.let { parameter("bvid", it) }
            epid?.let { parameter("ep_id", it) }
            cid?.let { parameter("cid", it) }
            parameter("voice_balance", 1)
            qn?.let { parameter("qn", it) }
            fnval?.let { parameter("fnval", it) }
            fnver?.let { parameter("fnver", it) }
            fourk?.let { parameter("fourk", it) }
            session?.let { parameter("session", it) }
            supportMultiAudio?.let { parameter("support_multi_audio", it) }
            drmTechType?.let { parameter("drm_tech_type", it) }
            fromClient?.let { parameter("from_client", it) }
            if (tryLook) parameter("try_look", 1)
            gaiaVtoken?.takeIf { it.isNotBlank() }?.let { parameter("gaia_vtoken", it) }
            val cookieParts = mutableListOf<String>()
            sessData?.let { cookieParts.add("SESSDATA=$it") }
            buvid3?.let { cookieParts.add("buvid3=$it") }
            gaiaVtoken?.takeIf { it.isNotBlank() }?.let { cookieParts.add("x-bili-gaia-vtoken=$it") }
            if (cookieParts.isNotEmpty()) {
                header("Cookie", cookieParts.joinToString(";"))
            }
            //必须得加上 referer 才能通过账号身份验证
            header("referer", "https://www.bilibili.com")
        }
        val bodyText = response.bodyAsText()
        checkForVVoucher(bodyText)
        return json.decodeFromString(bodyText)
    }

    /**
     * 风控验证注册：使用 v_voucher 申请 Geetest 参数。
     */
    suspend fun gaiaVgateRegister(
        vVoucher: String,
        sessData: String? = null,
        csrf: String? = null
    ): BiliResponse<GaiaVgateRegisterData> {
        val response = client.post("/x/gaia-vgate/v1/register") {
            csrf?.let { parameter("csrf", it) }
            setBody(
                FormDataContent(
                    Parameters.build {
                        append("v_voucher", vVoucher)
                    }
                )
            )
            sessData?.let { header("Cookie", "SESSDATA=$it;") }
            header("referer", "https://www.bilibili.com")
        }
        return response.body()
    }

    /**
     * 风控验证校验：提交 Geetest 结果，获取 grisk_id 作为 gaia_vtoken。
     */
    suspend fun gaiaVgateValidate(
        token: String,
        geetestChallenge: String,
        validate: String,
        seccode: String,
        sessData: String? = null,
        csrf: String? = null
    ): BiliResponse<GaiaVgateValidateData> {
        val response = client.post("/x/gaia-vgate/v1/validate") {
            csrf?.let { parameter("csrf", it) }
            setBody(
                FormDataContent(
                    Parameters.build {
                        append("token", token)
                        append("challenge", geetestChallenge)
                        append("validate", validate)
                        append("seccode", seccode)
                    }
                )
            )
            sessData?.let { header("Cookie", "SESSDATA=$it;") }
            header("referer", "https://www.bilibili.com")
        }
        return response.body()
    }

    /**
     * 通过[cid]获取视频弹幕 (旧接口，已废弃)
     */
    @Deprecated("使用 getDanmakuSeg 替代", ReplaceWith("getDanmakuSeg(cid, avid, sessData)"))
    suspend fun getDanmakuXml(
        cid: Long,
        sessData: String = ""
    ): DanmakuResponse {
        val xmlChannel = client.get("/x/v1/dm/list.so") {
            parameter("oid", cid)
            header("Cookie", "SESSDATA=$sessData;")
        }.bodyAsChannel()

        val dbFactory = DocumentBuilderFactory.newInstance()
        val dBuilder = dbFactory.newDocumentBuilder()
        val doc = withContext(Dispatchers.IO) {
            dBuilder.parse(xmlChannel.toInputStream())
        }
        doc.documentElement.normalize()

        val chatServer = doc.getElementsByTagName("chatserver").item(0).textContent
        val chatId = doc.getElementsByTagName("chatid").item(0).textContent.toLong()
        val maxLimit = doc.getElementsByTagName("maxlimit").item(0).textContent.toInt()
        val state = doc.getElementsByTagName("state").item(0).textContent.toInt()
        val realName = doc.getElementsByTagName("real_name").item(0).textContent.toInt()
        val source = runCatching {
            doc.getElementsByTagName("source").item(0).textContent
        }.getOrDefault("")

        val data = mutableListOf<DanmakuData>()
        val danmakuNodes = doc.getElementsByTagName("d")

        for (i in 0 until danmakuNodes.length) {
            val danmakuNode = danmakuNodes.item(i)
            val p = danmakuNode.attributes.item(0).textContent
            val text = danmakuNode.textContent
            data.add(DanmakuData.fromString(p, text))
        }

        return DanmakuResponse(chatServer, chatId, maxLimit, state, realName, source, data)
    }

    /**
     * 通过[cid]和[avid]获取视频弹幕
     * 支持分段获取
     *
     * @param cid 视频 cid
     * @param avid 视频 avid
     * @param segmentIndex 分段索引，从 1 开始
     * @param sessData 用户认证 cookie
     * @return 弹幕数据列表
     */
    suspend fun getDanmakuSeg(
        cid: Long,
        avid: Long,
        segmentIndex: Int = 1,
        sessData: String = ""
    ): List<DanmakuData> {
        val responseBytes = client.get("/x/v2/dm/wbi/web/seg.so") {
            parameter("type", 1) // 1:视频
            parameter("oid", cid)
            parameter("pid", avid)
            parameter("segment_index", segmentIndex)
            header("Cookie", "SESSDATA=$sessData;")
        }.readRawBytes()

        val reply = bilibili.community.service.dm.v1.DmSegMobileReply.parseFrom(responseBytes)

        return reply.elemsList.map { elem ->
            DanmakuData(
                time = elem.progress / 1000f, // ms -> s
                type = elem.mode,
                size = elem.fontsize,
                color = elem.color,
                timestamp = (elem.ctime / 1000).toInt(), // ms -> s
                pool = elem.pool,
                midHash = elem.midHash,
                dmid = elem.id,
                level = elem.weight, // weight 用于屏蔽等级
                text = elem.content
            )
        }
    }

    suspend fun postDanmaku(
        cid: Long,
        bvid: String,
        message: String,
        progress: Int,
        mode: Int = 1,
        fontSize: Int = 25,
        color: Int = 0xFFFFFF,
        csrf: String,
        sessData: String,
        dedeUserID: Long? = null,
        buvid3: String? = null
    ): BiliResponse<DanmakuPostData> = client.post("/x/v2/dm/post") {
        appendWebCookie(sessData, dedeUserID, buvid3)
        setBody(
            FormDataContent(
                Parameters.build {
                    append("type", "1")
                    append("oid", cid.toString())
                    append("msg", message)
                    append("mode", mode.toString())
                    append("bvid", bvid)
                    append("progress", progress.toString())
                    append("color", color.toString())
                    append("fontsize", fontSize.toString())
                    append("pool", "0")
                    append("rnd", (System.currentTimeMillis() * 1000).toString())
                    append("csrf", csrf)
                }
            )
        )
    }.body()

    /**
     * 获取动态列表
     *
     * @param type 返回数据额类型 all:全部 video:视频投稿 pgc:追番追剧 article：专栏
     * @param offset 请求第2页及其之后时填写，填写上一次请求获得的offset
     */
    suspend fun getDynamicList(
        timezoneOffset: Int = -480,
        type: String = "all",
        page: Int = 1,
        offset: String? = null,
        hostMid: Long? = null,
        features: String? = "itemOpusStyle,listOnlyfans,onlyfansQaCard",
        sessData: String? = null,
        dedeUserID: Long? = null,
        buvid3: String? = null
    ): BiliResponse<DynamicData> = client.get("/x/polymer/web-dynamic/v1/feed/all") {
        if (hostMid != null && hostMid > 0L) {
            parameter("host_mid", hostMid)
        } else {
            parameter("timezone_offset", timezoneOffset)
            parameter("type", type)
            parameter("page", page)
        }
        offset?.let { parameter("offset", offset) }
        features?.let { parameter("features", it) }
        val cookieParts = mutableListOf<String>()
        sessData?.takeIf { it.isNotBlank() }?.let { cookieParts.add("SESSDATA=$it") }
        dedeUserID?.let { cookieParts.add("DedeUserID=$it") }
        buvid3?.takeIf { it.isNotBlank() }?.let { cookieParts.add("buvid3=$it") }
        if (cookieParts.isNotEmpty()) {
            header("Cookie", cookieParts.joinToString(";") + ";")
        }
    }.body()

    suspend fun getDynamicTopicFeed(
        topicId: Long,
        sortBy: Int = 0,
        offset: String? = null,
        sessData: String? = null,
        dedeUserID: Long? = null,
        buvid3: String? = null
    ): BiliResponse<DynamicTopicFeedResponse> = client.get("/x/polymer/web-dynamic/v1/feed/topic") {
        parameter("topic_id", topicId)
        parameter("sort_by", sortBy)
        parameter("page_size", 20)
        parameter("source", "Web")
        parameter("features", "itemOpusStyle,listOnlyfans,onlyfansQaCard")
        offset?.takeIf { it.isNotBlank() }?.let { parameter("offset", it) }
        if (!sessData.isNullOrBlank()) appendWebCookie(sessData, dedeUserID, buvid3)
    }.body()

    suspend fun getDynamicTopicFold(
        topicId: Long,
        sortBy: Int = 0,
        sessData: String? = null,
        dedeUserID: Long? = null,
        buvid3: String? = null
    ): BiliResponse<DynamicTopicFeedResponse> = client.get("/x/topic/web/details/fold") {
        parameter("topic_id", topicId)
        parameter("sort_by", sortBy)
        if (!sessData.isNullOrBlank()) appendWebCookie(sessData, dedeUserID, buvid3)
    }.body()

    suspend fun createDynamic(
        dynReq: JsonObject,
        webRepostSrc: JsonObject? = null,
        csrf: String,
        sessData: String,
        dedeUserID: Long? = null,
        buvid3: String? = null
    ): BiliResponse<CreateDynamicData> = client.post("/x/dynamic/feed/create/dyn") {
        parameter("platform", "web")
        parameter("csrf", csrf)
        parameter("x-bili-device-req-json", """{"platform":"web","device":"pc"}""")
        parameter("x-bili-web-req-json", """{"spm_id":"333.999"}""")
        appendWebCookie(sessData, dedeUserID, buvid3)
        contentType(ContentType.Application.Json)
        setBody(
            buildJsonObject {
                put("dyn_req", dynReq)
                webRepostSrc?.let { put("web_repost_src", it) }
            }
        )
    }.body()

    suspend fun createVote(
        voteInfo: JsonObject,
        csrf: String,
        sessData: String,
        dedeUserID: Long? = null,
        buvid3: String? = null
    ): BiliResponse<CreateVoteData> = client.post("/x/vote/create") {
        parameter("csrf", csrf)
        appendWebCookie(sessData, dedeUserID, buvid3)
        contentType(ContentType.Application.Json)
        setBody(
            buildJsonObject {
                put("vote_info", voteInfo)
            }
        )
    }.body()

    suspend fun getDynamicVoteInfo(
        voteId: Long,
        sessData: String? = null,
        dedeUserID: Long? = null,
        buvid3: String? = null
    ): BiliResponse<DynamicVoteInfoData> = client.get("/x/vote/vote_info") {
        parameter("vote_id", voteId)
        if (!sessData.isNullOrBlank()) appendWebCookie(sessData, dedeUserID, buvid3)
    }.body()

    suspend fun doDynamicVote(
        voteId: Long,
        votes: List<Int>,
        dynamicId: String? = null,
        anonymous: Boolean = false,
        csrf: String,
        sessData: String,
        dedeUserID: Long? = null,
        buvid3: String? = null
    ): BiliResponse<DynamicVoteResultData> = client.post("/x/vote/do_vote") {
        parameter("csrf", csrf)
        appendWebCookie(sessData, dedeUserID, buvid3)
        contentType(ContentType.Application.Json)
        setBody(
            buildJsonObject {
                put("vote_id", voteId)
                put("votes", JsonArray(votes.map(::JsonPrimitive)))
                put("voter_uid", dedeUserID ?: 0L)
                put("status", if (anonymous) 1 else 0)
                put("op_bit", 0)
                put("dynamic_id", dynamicId?.toLongOrNull() ?: 0L)
                put("csrf_token", csrf)
                put("csrf", csrf)
            }
        )
    }.body()

    suspend fun uploadDynamicImage(
        fileName: String,
        bytes: ByteArray,
        csrf: String,
        sessData: String,
        dedeUserID: Long? = null,
        buvid3: String? = null,
        category: String? = "daily",
        biz: String? = "new_dyn"
    ): BiliResponse<DynamicImageUploadData> = client.post("/x/dynamic/feed/draw/upload_bfs") {
        appendWebCookie(sessData, dedeUserID, buvid3)
        setBody(
            MultiPartFormDataContent(
                formData {
                    append(
                        "file_up",
                        bytes,
                        Headers.build {
                            append(HttpHeaders.ContentDisposition, "filename=\"$fileName\"")
                        }
                    )
                    category?.let { append("category", it) }
                    biz?.let { append("biz", it) }
                    append("csrf", csrf)
                }
            )
        )
    }.body()

    suspend fun getDynamicTopicRcmd(
        pageSize: Int = 25,
        sessData: String? = null,
        dedeUserID: Long? = null,
        buvid3: String? = null
    ): BiliResponse<DynamicTopicListData> = client.get("/x/topic/web/dynamic/rcmd") {
        parameter("source", "Web")
        parameter("page_size", pageSize)
        parameter("web_location", "333.1365")
        if (!sessData.isNullOrBlank()) appendWebCookie(sessData, dedeUserID, buvid3)
    }.body()

    suspend fun searchDynamicTopic(
        keywords: String,
        content: String = "",
        pageNum: Int = 1,
        sessData: String? = null,
        dedeUserID: Long? = null,
        buvid3: String? = null
    ): BiliResponse<DynamicTopicListData> = client.get("https://app.bilibili.com/x/topic/pub/search") {
        parameter("keywords", keywords)
        parameter("content", content)
        if (pageNum == 1) {
            parameter("page_size", 20)
            parameter("page_num", 1)
        } else {
            parameter("offset", 20 * (pageNum - 1))
        }
        parameter("web_location", "333.1365")
        if (!sessData.isNullOrBlank()) appendWebCookie(sessData, dedeUserID, buvid3)
    }.body()

    suspend fun searchDynamicMention(
        keyword: String? = null,
        sessData: String? = null,
        dedeUserID: Long? = null,
        buvid3: String? = null
    ): BiliResponse<DynamicMentionData> = client.get("/x/polymer/web-dynamic/v1/mention/search") {
        keyword?.takeIf { it.isNotBlank() }?.let { parameter("keyword", it) }
        parameter("web_location", "333.1365")
        if (!sessData.isNullOrBlank()) appendWebCookie(sessData, dedeUserID, buvid3)
    }.body()

    suspend fun getDynamicEmotes(
        business: String = "dynamic",
        sessData: String? = null,
        dedeUserID: Long? = null,
        buvid3: String? = null
    ): BiliResponse<DynamicEmotePanelData> = client.get("/x/emote/user/panel/web") {
        parameter("business", business)
        parameter("web_location", "333.1245")
        if (!sessData.isNullOrBlank()) appendWebCookie(sessData, dedeUserID, buvid3)
    }.body()

    suspend fun createReserve(
        title: String,
        livePlanStartTime: Long,
        subType: Int = 0,
        csrf: String,
        sessData: String,
        dedeUserID: Long? = null,
        buvid3: String? = null
    ): BiliResponse<CreateReserveData> = client.post("/x/new-reserve/up/reserve/create") {
        appendWebCookie(sessData, dedeUserID, buvid3)
        setBody(
            FormDataContent(
                Parameters.build {
                    append("type", "2")
                    append("sub_type", subType.toString())
                    append("from", "1")
                    append("title", title)
                    append("live_plan_start_time", livePlanStartTime.toString())
                    append("csrf", csrf)
                }
            )
        )
    }.body()

    suspend fun updateReserve(
        sid: Long,
        title: String,
        livePlanStartTime: Long,
        subType: Int = 0,
        csrf: String,
        sessData: String,
        dedeUserID: Long? = null,
        buvid3: String? = null
    ): BiliResponse<CreateReserveData> = client.post("/x/new-reserve/up/reserve/update") {
        appendWebCookie(sessData, dedeUserID, buvid3)
        setBody(
            FormDataContent(
                Parameters.build {
                    append("type", "2")
                    append("sub_type", subType.toString())
                    append("from", "1")
                    append("title", title)
                    append("live_plan_start_time", livePlanStartTime.toString())
                    append("id", sid.toString())
                    append("csrf", csrf)
                }
            )
        )
    }.body()

    suspend fun getReserveInfo(
        sid: Long,
        sessData: String? = null,
        dedeUserID: Long? = null,
        buvid3: String? = null
    ): BiliResponse<DynamicReserveInfoData> = client.get("/x/new-reserve/up/reserve/info") {
        parameter("from", 1)
        parameter("id", sid)
        parameter("web_location", "333.1365")
        if (!sessData.isNullOrBlank()) appendWebCookie(sessData, dedeUserID, buvid3)
    }.body()

    suspend fun getDynamicFollowUp(
        sessData: String? = null,
        dedeUserID: Long? = null,
        buvid3: String? = null
    ): BiliResponse<DynamicFollowUpData> = client.get("/x/polymer/web-dynamic/v1/portal") {
        parameter("up_list_more", 1)
        parameter("web_location", "333.1365")
        val cookieParts = mutableListOf<String>()
        sessData?.takeIf { it.isNotBlank() }?.let { cookieParts.add("SESSDATA=$it") }
        dedeUserID?.let { cookieParts.add("DedeUserID=$it") }
        buvid3?.takeIf { it.isNotBlank() }?.let { cookieParts.add("buvid3=$it") }
        if (cookieParts.isNotEmpty()) {
            header("Cookie", cookieParts.joinToString(";") + ";")
        }
    }.body()

    suspend fun getDynamicEntrance(
        sessData: String? = null,
        dedeUserID: Long? = null,
        buvid3: String? = null
    ): BiliResponse<DynamicEntranceData> = client.get("/x/web-interface/dynamic/entrance") {
        val cookieParts = mutableListOf<String>()
        sessData?.takeIf { it.isNotBlank() }?.let { cookieParts.add("SESSDATA=$it") }
        dedeUserID?.let { cookieParts.add("DedeUserID=$it") }
        buvid3?.takeIf { it.isNotBlank() }?.let { cookieParts.add("buvid3=$it") }
        if (cookieParts.isNotEmpty()) {
            header("Cookie", cookieParts.joinToString(";") + ";")
        }
    }.body()

    suspend fun getDynamicUpList(
        offset: String? = null,
        sessData: String? = null,
        dedeUserID: Long? = null,
        buvid3: String? = null
    ): BiliResponse<DynamicUpListData> = client.get("/x/polymer/web-dynamic/v1/uplist") {
        offset?.let { parameter("offset", it) }
        parameter("platform", "web")
        parameter("web_location", "333.1365")
        val cookieParts = mutableListOf<String>()
        sessData?.takeIf { it.isNotBlank() }?.let { cookieParts.add("SESSDATA=$it") }
        dedeUserID?.let { cookieParts.add("DedeUserID=$it") }
        buvid3?.takeIf { it.isNotBlank() }?.let { cookieParts.add("buvid3=$it") }
        if (cookieParts.isNotEmpty()) {
            header("Cookie", cookieParts.joinToString(";") + ";")
        }
    }.body()

    /**
     * 获取动态详情
     *
     * @param id 动态id
     */
    suspend fun getDynamicDetail(
        timezoneOffset: Int = -480,
        id: String,
        rid: String? = null,
        type: String? = null,
        features: String? = "itemOpusStyle,listOnlyfans,onlyfansQaCard",
        sessData: String = "",
        clearCookie: Boolean = false,
        csrf: String? = null
    ): BiliResponse<DynamicDetailData> = client.get("/x/polymer/web-dynamic/v1/detail") {
        parameter("timezone_offset", timezoneOffset)
        parameter("id", id)
        rid?.let { parameter("rid", it) }
        type?.let { parameter("type", it) }
        features?.let { parameter("features", it) }
        parameter("gaia_source", "Athena")
        parameter("web_location", "333.1330")
        parameter("x-bili-device-req-json", """{"platform":"web","device":"pc","spmid":"333.1330"}""")
        if (!clearCookie && csrf?.isNotBlank() == true) {
            parameter("csrf", csrf)
        }
        if (!clearCookie && sessData.isNotBlank()) {
            header("Cookie", "SESSDATA=$sessData;")
        }
    }.body()

    /**
     * 获取 Opus (专栏/图文) 详情
     *
     * @param opusId Opus ID (通常是动态ID)
     * @param sessData 用户会话数据
     */
    suspend fun getOpusDetail(
        opusId: String,
        timezoneOffset: Int = -480,
        sessData: String = ""
    ): BiliResponse<OpusDetailData> {
        val signedParams = Parameters.build {
            append("timezone_offset", timezoneOffset.toString())
            append("id", opusId)
            append("features", "htmlNewStyle")
        }.signWbi()

        return client.get("/x/polymer/web-dynamic/v1/opus/detail") {
            signedParams.entries().forEach { (key, values) ->
                values.forEach { value -> parameter(key, value) }
            }
            if (sessData.isNotBlank()) {
                header("Cookie", "SESSDATA=$sessData;")
            }
        }.body()
    }

    /**
     * 获取传统专栏详情
     * 用于 Opus fallback 场景
     *
     * @param cvId 传统专栏 ID (cvid)
     * @param sessData 用户会话数据
     */
    suspend fun getArticleCollection(id: Long, sessData: String? = null): BiliResponse<kotlinx.serialization.json.JsonObject> =
        client.get("/x/article/list/web/articles") {
            parameter("id", id)
            parameter("web_location", "333.1400")
            appendWebCookie(sessData = sessData)
        }.body()

    suspend fun getArticleView(
        cvId: String,
        sessData: String = ""
    ): BiliResponse<ArticleViewData> {
        val signedParams = Parameters.build {
            append("id", cvId)
            append("gaia_source", "main_web")
            append("web_location", "333.976")
        }.signWbi()

        return client.get("/x/article/view") {
            signedParams.entries().forEach { (key, values) ->
                values.forEach { value -> parameter(key, value) }
            }
            if (sessData.isNotBlank()) {
                header("Cookie", "SESSDATA=$sessData;")
            }
        }.body()
    }

    /**
     * 获取用户[uid]的详细信息
     */
    suspend fun getUserInfo(
        uid: Long,
        sessData: String = "",
        dedeUserID: Long? = null,
        buvid3: String? = null,
        dedeUserIDCkMd5: String? = null,
        biliJct: String? = null,
        sid: String? = null,
        gaiaVtoken: String? = null
    ): BiliResponse<UserInfoData> = client.get("/x/space/wbi/acc/info") {
        parameter("mid", uid)
        parameter("token", "")
        parameter("platform", "web")
        parameter("web_location", 1550101)

        // 风控
        parameter("dm_img_list", "[]")
        parameter("dm_img_str", randomWbiDmString(minLength = 16, maxLength = 64))
        parameter("dm_cover_img_str", randomWbiDmString(minLength = 32, maxLength = 128))
        parameter("dm_img_inter", """{"ds":[],"wh":[0,0,0],"of":[0,0,0]}""")
        appendWebCookie(
            sessData = sessData,
            dedeUserID = dedeUserID,
            buvid3 = buvid3,
            dedeUserIDCkMd5 = dedeUserIDCkMd5,
            biliJct = biliJct,
            sid = sid,
            gaiaVtoken = gaiaVtoken
        )
        header("origin", "https://space.bilibili.com")
        header("referer", "https://space.bilibili.com/$uid/dynamic")
        header("user-agent", USER_AGENT_WEB)
    }.body()


    /**
     * 获取用户[uid]的卡片信息
     *
     * @param uid 用户id
     * @param photo 是否请求用户主页头图
     */
    suspend fun getUserCardInfo(
        mid: Long,
        photo: Boolean = false,
        sessData: String = ""
    ): BiliResponse<UserCardData> = client.get("/x/web-interface/card") {
        parameter("mid", mid)
        parameter("photo", photo)
        header("Cookie", "SESSDATA=$sessData;")
    }.body()

    /**
     * 获取 App 端用户空间资料，包含移动端空间头图 images 字段。
     */
    suspend fun getAppUserSpace(
        mid: Long,
        accessKey: String? = null
    ): BiliResponse<AppUserSpaceData> = client.get("https://app.bilibili.com/x/v2/space") {
        parameter("build", 8430300)
        parameter("version", "8.43.0")
        parameter("c_locale", "zh_CN")
        parameter("channel", "master")
        parameter("mobi_app", "android")
        parameter("platform", "android")
        parameter("s_locale", "zh_CN")
        parameter("statistics", """{"appId":1,"platform":3,"version":"8.43.0","abtest":""}""")
        parameter("vmid", mid)
        accessKey?.takeIf(String::isNotBlank)?.let { parameter("access_key", it) }
        header("bili-http-engine", "cronet")
        header("user-agent", USER_AGENT_APP)
    }.body()

    /**
     * 通过[sessData]获取用户个人信息
     */
    suspend fun getUserSelfInfo(
        buvid3: String? = null,
        sessData: String = ""
    ): BiliResponse<MyInfoData> = client.get("/x/space/myinfo") {
        if (buvid3 != null && sessData.isNotEmpty()) {
            header("Cookie", "buvid3=$buvid3; SESSDATA=$sessData;")
        } else {
            header("Cookie", "SESSDATA=$sessData;")
        }
    }.body()

    suspend fun getUserNavStat(
        buvid3: String? = null,
        sessData: String = ""
    ): BiliResponse<UserNavStatData> = client.get("/x/web-interface/nav/stat") {
        if (buvid3 != null && sessData.isNotEmpty()) {
            header("Cookie", "buvid3=$buvid3; SESSDATA=$sessData;")
        } else if (sessData.isNotEmpty()) {
            header("Cookie", "SESSDATA=$sessData;")
        }
    }.body()

    /**
     * 获取截止至目标id[max]和目标时间[viewAt]历史记录
     *
     * @param business 分类 旧字段，部分场景下无效
     * @param type 历史类型，如直播历史使用 `live`
     * @param pageSize 页面大小
     */
    suspend fun getHistories(
        max: Long = 0,
        business: String = "",
        type: String = "",
        viewAt: Long = 0,
        pageSize: Int = 20,
        sessData: String = ""
    ): BiliResponse<HistoryData> = client.get("/x/web-interface/history/cursor") {
        parameter("max", max)
        parameter("business", business)
        parameter("type", type)
        parameter("view_at", viewAt)
        parameter("ps", pageSize)
        header("Cookie", "SESSDATA=$sessData;")
    }.body()

    suspend fun searchHistory(
        keyword: String,
        pageNum: Int = 1,
        business: String = "all",
        sessData: String = ""
    ): BiliResponse<HistoryData> = client.get("/x/web-interface/history/search") {
        parameter("pn", pageNum)
        parameter("keyword", keyword)
        parameter("business", business)
        header("Cookie", "SESSDATA=$sessData;")
    }.body()

    /** 获取观看历史是否已暂停记录。 */
    suspend fun getHistoryPaused(
        sessData: String
    ): BiliResponse<Boolean> {
        val response = client.get("/x/v2/history/shadow") {
            parameter("jsonp", "jsonp")
            header("Cookie", "SESSDATA=$sessData;")
        }
        // Ktor 无法稳定推导 BiliResponse<原始类型> 的序列化器，显式使用 Json 解码。
        return json.decodeFromString(response.bodyAsText())
    }

    /** 暂停或恢复记录观看历史。 */
    suspend fun setHistoryPaused(
        paused: Boolean,
        csrf: String,
        sessData: String
    ): BiliResponseWithoutData = client.post("/x/v2/history/shadow/set") {
        header("Cookie", "SESSDATA=$sessData;")
        setBody(
            FormDataContent(
                Parameters.build {
                    append("switch", paused.toString())
                    append("jsonp", "jsonp")
                    append("csrf", csrf)
                }
            )
        )
    }.body()

    /** 清空全部观看历史。 */
    suspend fun clearHistory(
        csrf: String,
        sessData: String
    ): BiliResponseWithoutData = client.post("/x/v2/history/clear") {
        header("Cookie", "SESSDATA=$sessData;")
        setBody(
            FormDataContent(
                Parameters.build {
                    append("jsonp", "jsonp")
                    append("csrf", csrf)
                }
            )
        )
    }.body()

    /**
     * 获取稍后再看列表
     */

    suspend fun getToView(
        // max: Long = 0,
        // business: String = "",
        // viewAt: Long = 0,
        // pageSize: Int = 20,
        sessData: String = ""
    ): BiliResponse<ToViewData> = client.get("/x/v2/history/toview") {
        // parameter("max", max)
        // parameter("business", business)
        // parameter("view_at", viewAt)
        // parameter("ps", pageSize)
        header("Cookie", "SESSDATA=$sessData;")
    }.body()

    /**
     * 添加视频[avid]或[bvid]到稍后再看。
     */
    suspend fun addToView(
        avid: Long? = null,
        bvid: String? = null,
        csrf: String,
        sessData: String
    ): BiliResponseWithoutData {
        require(avid != null || bvid != null) { "avid and bvid cannot be null at the same time" }

        return client.post("/x/v2/history/toview/add") {
            header("Cookie", "SESSDATA=$sessData;")
            setBody(
                FormDataContent(
                    Parameters.build {
                        avid?.let { append("aid", "$it") }
                        bvid?.takeIf { it.isNotBlank() }?.let { append("bvid", it) }
                        append("csrf", csrf)
                    }
                )
            )
        }.body()
    }

    /**
     * 从稍后再看列表中删除视频[avid]
     */
    suspend fun deleteToView(
        avid: Long,
        csrf: String,
        sessData: String
    ): BiliResponseWithoutData = client.post("/x/v2/history/toview/v2/dels") {
        header("Cookie", "SESSDATA=$sessData;")
        setBody(
            FormDataContent(
                Parameters.build {
                    append("resources", "$avid")
                    append("csrf", csrf)
                }
            )
        )
    }.body()

    /**
     * 清理稍后再看。
     *
     * @param cleanType null：全部，1：失效内容，2：已观看内容
     */
    suspend fun clearToView(
        cleanType: Int? = null,
        csrf: String,
        sessData: String
    ): BiliResponseWithoutData = client.post("/x/v2/history/toview/clear") {
        header("Cookie", "SESSDATA=$sessData;")
        setBody(
            FormDataContent(
                Parameters.build {
                    cleanType?.let { append("clean_type", it.toString()) }
                    append("csrf", csrf)
                }
            )
        )
    }.body()

    /**
     * 删除历史记录[kid]
     */
    suspend fun deleteHistory(
        kid: String,
        csrf: String,
        sessData: String
    ): BiliResponseWithoutData = client.post("/x/v2/history/delete") {
        header("Cookie", "SESSDATA=$sessData;")
        setBody(
            FormDataContent(
                Parameters.build {
                    append("kid", kid)
                    append("jsonp", "jsonp")
                    append("csrf", csrf)
                }
            )
        )
    }.body()

    /**
     * 获取与视频[avid]或[bvid]有关的相关推荐视频
     */
    suspend fun getRelatedVideos(
        avid: Long? = null,
        bvid: String? = null
    ): RelatedVideosResponse = client.get("/x/web-interface/archive/related") {
        require(avid != null || bvid != null) { "avid and bvid cannot be null at the same time" }
        parameter("aid", avid)
        parameter("bvid", bvid)
    }.body()

    /**
     * 获取收藏夹[mediaId]的元数据
     */
    suspend fun getFavoriteFolderInfo(
        mediaId: Long,
        accessKey: String? = null,
        sessData: String? = null
    ): BiliResponse<FavoriteFolderInfo> = client.get("/x/v3/fav/folder/info") {
        checkToken(accessKey, sessData)
        parameter("media_id", mediaId)
        accessKey?.let { parameter("access_key", it) }
        sessData?.let { header("Cookie", "SESSDATA=$it;") }
    }.body()

    /**
     * 获取用户[mid]的所有收藏夹信息
     *
     * @param type 目标内容属性 默认为全部 0：全部 2：视频稿件
     * @param rid 目标内容id 视频稿件：视频稿件avid
     */
    suspend fun getAllFavoriteFoldersInfo(
        mid: Long,
        type: Int = 0,
        rid: Long? = null,
        accessKey: String? = null,
        sessData: String? = null
    ): BiliResponse<UserFavoriteFoldersData> = client.get("/x/v3/fav/folder/created/list-all") {
        checkToken(accessKey, sessData)
        parameter("up_mid", mid)
        parameter("type", type)
        parameter("rid", rid)
        accessKey?.let { parameter("access_key", it) }
        sessData?.let { header("Cookie", "SESSDATA=$it;") }
    }.body()

    /**
     * 获取用户空间收藏夹概览，包含创建的收藏夹和收藏的收藏夹首屏数据。
     */
    suspend fun getSpaceFavoriteFolders(
        mid: Long
    ): BiliResponse<List<SpaceFavoriteData>> = client.get("/x/v3/fav/folder/space") {
        parameter("build", 8430300)
        parameter("version", "8.43.0")
        parameter("c_locale", "zh_CN")
        parameter("channel", "master")
        parameter("mobi_app", "android")
        parameter("platform", "android")
        parameter("s_locale", "zh_CN")
        parameter("statistics", """{"appId":1,"platform":3,"version":"8.43.0","abtest":""}""")
        parameter("up_mid", mid)
        header("bili-http-engine", "cronet")
        header("user-agent", USER_AGENT_APP)
    }.body()

    /**
     * 分页获取用户创建的收藏夹。
     */
    suspend fun getCreatedFavoriteFolders(
        mid: Long,
        pageNumber: Int = 1,
        pageSize: Int = 20,
        sessData: String? = null
    ): BiliResponse<SpaceFavoriteFolderListData> = client.get("/x/v3/fav/folder/created/list") {
        parameter("up_mid", mid)
        parameter("pn", pageNumber)
        parameter("ps", pageSize)
        sessData?.let { header("Cookie", "SESSDATA=$it;") }
    }.body()

    /**
     * 分页获取用户收藏的收藏夹/合集。
     */
    suspend fun getCollectedFavoriteFolders(
        mid: Long,
        pageNumber: Int = 1,
        pageSize: Int = 20,
        sessData: String? = null
    ): BiliResponse<SpaceFavoriteFolderListData> = client.get("/x/v3/fav/folder/collected/list") {
        parameter("up_mid", mid)
        parameter("pn", pageNumber)
        parameter("ps", pageSize)
        parameter("platform", "web")
        sessData?.let { header("Cookie", "SESSDATA=$it;") }
    }.body()

    /**
     * 获取收藏夹[mediaId]的详细内容
     *
     * @param tid 分区tid 默认为全部分区 0：全部分区
     * @param keyword 搜索关键字
     * @param order 排序方式 按收藏时间:mtime 按播放量: view 按投稿时间：pubtime
     * @param type 查询范围 0：当前收藏夹（对应media_id） 1：全部收藏夹
     * @param pageSize 每页数量 定义域：1-20
     * @param pageNumber 页码 默认为1
     * @param platform 平台标识 可为web（影响内容列表类型）
     */
    suspend fun getFavoriteList(
        mediaId: Long,
        tid: Int = 0,
        keyword: String? = null,
        order: String? = null,
        type: Int = 0,
        pageSize: Int = 20,
        pageNumber: Int = 1,
        platform: String? = null,
        accessKey: String? = null,
        sessData: String? = null
    ): BiliResponse<FavoriteFolderInfoListData> = client.get("/x/v3/fav/resource/list") {
        checkToken(accessKey, sessData)
        parameter("media_id", mediaId)
        parameter("tid", tid)
        parameter("keyword", keyword)
        parameter("order", order)
        parameter("type", type)
        parameter("ps", pageSize)
        parameter("pn", pageNumber)
        parameter("platform", platform)
        accessKey?.let { parameter("access_key", it) }
        sessData?.let { header("Cookie", "SESSDATA=$it;") }
    }.body()

    /** 新建收藏夹。 */
    suspend fun addFavoriteFolder(
        title: String,
        intro: String = "",
        privacy: Int = 0,
        cover: String = "",
        csrf: String,
        sessData: String
    ): BiliResponseWithoutData = client.post("/x/v3/fav/folder/add") {
        header("Cookie", "SESSDATA=$sessData;")
        setBody(
            FormDataContent(
                Parameters.build {
                    append("title", title)
                    append("intro", intro)
                    append("privacy", privacy.toString())
                    append("cover", cover)
                    append("csrf", csrf)
                }
            )
        )
    }.body()

    /** 编辑收藏夹。 */
    suspend fun editFavoriteFolder(
        mediaId: Long,
        title: String,
        intro: String = "",
        privacy: Int = 0,
        cover: String = "",
        csrf: String,
        sessData: String
    ): BiliResponseWithoutData = client.post("/x/v3/fav/folder/edit") {
        header("Cookie", "SESSDATA=$sessData;")
        setBody(
            FormDataContent(
                Parameters.build {
                    append("media_id", mediaId.toString())
                    append("title", title)
                    append("intro", intro)
                    append("privacy", privacy.toString())
                    append("cover", cover)
                    append("csrf", csrf)
                }
            )
        )
    }.body()

    /** 删除一个或多个收藏夹。 */
    suspend fun deleteFavoriteFolders(
        mediaIds: List<Long>,
        csrf: String,
        sessData: String
    ): BiliResponseWithoutData = client.post("/x/v3/fav/folder/del") {
        require(mediaIds.isNotEmpty()) { "mediaIds cannot be empty" }
        header("Cookie", "SESSDATA=$sessData;")
        setBody(
            FormDataContent(
                Parameters.build {
                    append("media_ids", mediaIds.joinToString(","))
                    append("platform", "web")
                    append("csrf", csrf)
                }
            )
        )
    }.body()

    /** 清理收藏夹内已经失效的内容。 */
    suspend fun transferFavoriteResources(
        request: dev.aaa1115910.biliapi.entity.FavoriteTransferRequest,
        mode: dev.aaa1115910.biliapi.entity.FavoriteTransferMode,
        mid: Long,
        csrf: String,
        sessData: String
    ): BiliResponseWithoutData = client.post("/x/v3/fav/resource/${mode.apiValue}") {
        retry { maxRetries = 0 }
        header("Cookie", "SESSDATA=$sessData;")
        header("Referer", "https://www.bilibili.com/")
        setBody(FormDataContent(Parameters.build {
            append("src_media_id", request.sourceId.toString())
            append("tar_media_id", request.targetId.toString())
            append("resources", request.resources)
            append("mid", mid.toString())
            append("platform", "web")
            append("csrf", csrf)
        }))
    }.body()

    suspend fun cleanFavoriteFolder(
        mediaId: Long,
        csrf: String,
        sessData: String
    ): BiliResponseWithoutData = client.post("/x/v3/fav/resource/clean") {
        header("Cookie", "SESSDATA=$sessData;")
        setBody(
            FormDataContent(
                Parameters.build {
                    append("media_id", mediaId.toString())
                    append("platform", "web")
                    append("csrf", csrf)
                }
            )
        )
    }.body()

    /**
     * 获取收藏夹[mediaId]的全部内容id
     */
    suspend fun getFavoriteIdList(
        mediaId: Long,
        platform: String? = null,
        accessKey: String? = null,
        sessData: String? = null
    ): FavoriteItemIdListResponse = client.get("/x/v3/fav/resource/ids") {
        checkToken(accessKey, sessData)
        parameter("media_id", mediaId)
        parameter("platform", platform)
        accessKey?.let { parameter("access_key", it) }
        sessData?.let { header("Cookie", "SESSDATA=$it;") }
    }.body()

    /**
     * 上报视频播放心跳
     *
     * @param avid 稿件avid avid与bvid任选一个
     * @param bvid 稿件bvid avid与bvid任选一个
     * @param cid 视频cid 用于识别分P
     * @param epid 番剧epid
     * @param sid 番剧ssid
     * @param mid 当前用户mid
     * @param playedTime 视频播放进度 单位为秒 默认为0
     * @param realtime 总计播放时间 单位为秒
     * @param startTs 开始播放时刻 时间戳
     * @param type 视频类型 3：投稿视频 4：剧集 10：课程
     * @param subType 剧集副类型 当type=4时本参数有效 1：番剧 2：电影 3：纪录片 4：国创 5：电视剧 7：综艺
     * @param dt 2
     * @param playType 播放动作 0：播放中 1：开始播放 2：暂停 3：继续播放
     * @param csrf bili_jct
     * @param sessData SESSDATA
     */
    suspend fun sendHeartbeat(
        avid: Long? = null,
        bvid: String? = null,
        cid: Long? = null,
        epid: Int? = null,
        sid: Int? = null,
        mid: Long? = null,
        playedTime: Int? = null,
        realtime: Int? = null,
        startTs: Long? = null,
        type: Int? = null,
        subType: Int? = null,
        dt: Int? = null,
        playType: Int? = null,
        csrf: String? = null,
        sessData: String
    ): String = client.post("/x/click-interface/web/heartbeat") {
        require(avid != null || bvid != null) { "avid and bvid cannot be null at the same time" }
        setBody(
            FormDataContent(
                Parameters.build {
                    avid?.let { append("aid", "$it") }
                    bvid?.let { append("bvid", it) }
                    cid?.let { append("cid", "$it") }
                    epid?.let { append("epid", "$it") }
                    sid?.let { append("sid", "$it") }
                    mid?.let { append("mid", "$it") }
                    playedTime?.let { append("played_time", "$it") }
                    realtime?.let { append("realtime", "$it") }
                    startTs?.let { append("start_ts", "$it") }
                    type?.let { append("type", "$it") }
                    subType?.let { append("sub_type", "$it") }
                    dt?.let { append("dt", "$it") }
                    playType?.let { append("play_type", "$it") }
                    csrf?.let { append("csrf", it) }
                }
            ))
        header("Cookie", "SESSDATA=$sessData;")
    }.bodyAsText()

    suspend fun sendHeartbeat(
        avid: Long? = null,
        bvid: String? = null,
        cid: Long? = null,
        epid: Int? = null,
        sid: Int? = null,
        mid: Long? = null,
        playedTime: Int? = null,
        realtime: Int? = null,
        startTs: Long? = null,
        type: Int? = null,
        subType: Int? = null,
        dt: Int? = null,
        playType: Int? = null,
        accessKey: String? = null
    ): String = client.post("/x/v2/history/report") {
        require(avid != null || bvid != null) { "avid and bvid cannot be null at the same time" }
        setBody(
            FormDataContent(
                Parameters.build {
                    avid?.let { append("aid", "$it") }
                    bvid?.let { append("bvid", it) }
                    cid?.let { append("cid", "$it") }
                    epid?.let { append("epid", "$it") }
                    sid?.let { append("sid", "$it") }
                    mid?.let { append("mid", "$it") }
                    playedTime?.let { append("progress", "$it") }
                    realtime?.let { append("realtime", "$it") }
                    startTs?.let { append("start_ts", "$it") }
                    type?.let { append("type", "$it") }
                    subType?.let { append("sub_type", "$it") }
                    dt?.let { append("dt", "$it") }
                    playType?.let { append("play_type", "$it") }
                    accessKey?.let { append("access_key", it) }
                }
            ))
    }.bodyAsText()

    /**
     * 获取视频[avid]的[cid]视频更多信息，例如播放进度
     */
    suspend fun getVideoMoreInfo(
        avid: Long,
        cid: Long,
        sessData: String,
        buvid3: String
    ): BiliResponse<VideoMoreInfo> {
        val cacheKey = "$avid-$cid-$sessData"
        val currentTime = System.currentTimeMillis()

        // 清理所有过期的缓存数据
        val iterator = videoMoreInfoCache.entries.iterator()
        while (iterator.hasNext()) {
            val entry = iterator.next()
            if (currentTime > entry.value.expireTime) {
                iterator.remove()
            }
        }

        videoMoreInfoCache[cacheKey]?.let { cacheEntry ->
            // 缓存存在且有效，重置TTL并返回缓存结果
            cacheEntry.expireTime = currentTime + VIDEO_MORE_INFO_CACHE_TTL_MILLIS
            return cacheEntry.data
        }

        // 发起请求
        val response: BiliResponse<VideoMoreInfo> = client.get("/x/player/wbi/v2") {
            parameter("aid", avid)
            parameter("cid", cid)
            header("Cookie", "buvid3=$buvid3; SESSDATA=$sessData;")
        }.body()

        // 缓存结果
        videoMoreInfoCache[cacheKey] = CacheEntry(
            response,
            currentTime + VIDEO_MORE_INFO_CACHE_TTL_MILLIS
        )

        return response
    }

    /**
     * 获取视频在线观看人数
     */
    suspend fun getVideoOnlineTotal(
        cid: Long,
        bvid: String? = null,
        aid: Long? = null
    ): BiliResponse<VideoOnlineTotal> = client.get("/x/player/online/total") {
        require(bvid != null || aid != null) { "bvid and aid cannot be null at the same time" }
        parameter("cid", cid)
        bvid?.let { parameter("bvid", it) }
        aid?.let { parameter("aid", it) }
    }.body()

    /**
     * 检查视频[avid]或[bvid]是否已点赞&收藏&投币
     */
    suspend fun getArchiveRelation(
        avid: Long? = null,
        bvid: String? = null,
        accessKey: String? = null,
        sessData: String? = null
    ): BiliResponse<ArchiveRelation> {
        checkToken(accessKey, sessData)
        val response = client.get("/x/web-interface/archive/relation") {
            require(avid != null || bvid != null) { "avid and bvid cannot be null at the same time" }
            avid?.let { parameter("aid", it) }
            bvid?.let { parameter("bvid", it) }
            accessKey?.let { parameter("access_key", it) }
            sessData?.let { header("Cookie", "SESSDATA=$it;") }
        }
        return response.body()
    }
    /**
     * 为视频[avid]或[bvid]点赞或取消赞
     *
     * @param like 是否点赞
     * @param csrf bili_jct
     * @param sessData SESSDATA
     */
    suspend fun sendVideoLike(
        avid: Long? = null,
        bvid: String? = null,
        like: Boolean = true,
        accessKey: String? = null,
        csrf: String? = null,
        sessData: String? = null
    ): Pair<Boolean, String> {
        checkToken(accessKey, sessData)
        require(avid != null || bvid != null) { "avid and bvid cannot be null at the same time" }

        // 使用 App API（当只有 accessKey 时）
        val useAppApi = accessKey != null && sessData == null
        val url = if (useAppApi) {
            "https://app.bilibili.com/x/v2/view/like"
        } else {
            "/x/web-interface/archive/like"
        }

        val response = client.post(url) {
            setBody(
                FormDataContent(
                    Parameters.build {
                        avid?.let { append("aid", "$it") }
                        bvid?.let { append("bvid", it) }
                        append("like", "${if (like) 1 else 2}")
                        if (!useAppApi) {
                            csrf?.let { append("csrf", it) }
                        }
                        accessKey?.let { append("access_key", it) }
                    }
                ))
            sessData?.let { header("Cookie", "SESSDATA=$it;") }
        }.body<BiliResponseWithoutData>()
        return Pair(response.code == 0, response.message)
    }

    /**
     * 为视频[avid]或[bvid]点踩或取消点踩。
     *
     * B 站 Web 端没有对应接口，这里使用 App 端接口。
     *
     * @param dislike true=点踩，false=取消点踩
     */
    suspend fun sendVideoDislike(
        avid: Long? = null,
        bvid: String? = null,
        dislike: Boolean = true,
        accessKey: String? = null
    ): Pair<Boolean, String> {
        checkToken(accessKey, null)
        require(avid != null || bvid != null) { "avid and bvid cannot be null at the same time" }

        val response = client.post("https://app.bilibili.com/x/v2/view/dislike") {
            setBody(
                FormDataContent(
                    Parameters.build {
                        avid?.let { append("aid", "$it") }
                        bvid?.let { append("bvid", it) }
                        append("dislike", if (dislike) "0" else "1")
                        accessKey?.let { append("access_key", it) }
                    }
                )
            )
        }.body<BiliResponseWithoutData>()
        return Pair(response.code == 0, response.message)
    }

    /**
     * 推荐流“不感兴趣”反馈。
     */
    suspend fun feedDislike(
        goto: String,
        id: String,
        reasonId: Int? = null,
        feedbackId: Int? = null,
        accessKey: String? = null
    ): BiliResponseWithoutData {
        require((reasonId == null) != (feedbackId == null)) {
            "reasonId and feedbackId must have exactly one value"
        }
        return client.get("https://app.bilibili.com/x/feed/dislike") {
            parameter("goto", goto)
            parameter("id", id)
            reasonId?.let { parameter("reason_id", it) }
            feedbackId?.let { parameter("feedback_id", it) }
            parameter("build", 1)
            parameter("mobi_app", "android")
            accessKey?.let { parameter("access_key", it) }
        }.body()
    }

    /**
     * 取消推荐流“不感兴趣”反馈。
     */
    suspend fun feedDislikeCancel(
        goto: String,
        id: String,
        accessKey: String? = null
    ): BiliResponseWithoutData = client.get("https://app.bilibili.com/x/feed/dislike/cancel") {
        parameter("goto", goto)
        parameter("id", id)
        parameter("build", 1)
        parameter("mobi_app", "android")
        accessKey?.let { parameter("access_key", it) }
    }.body()

    /**
     * 检查视频[avid]或[bvid]是否已点赞
     */
    suspend fun checkVideoLiked(
        avid: Long? = null,
        bvid: String? = null,
        accessKey: String? = null,
        sessData: String? = null
    ): Boolean {
        checkToken(accessKey, sessData)
        val response = client.get("/x/web-interface/archive/has/like") {
            require(avid != null || bvid != null) { "avid and bvid cannot be null at the same time" }
            avid?.let { parameter("aid", it) }
            bvid?.let { parameter("bvid", it) }
            accessKey?.let { parameter("access_key", it) }
            sessData?.let { header("Cookie", "SESSDATA=$it;") }
        }
        return runCatching {
            json.decodeFromString<BiliResponse<Int>>(response.bodyAsText()).getResponseData() == 1

            /*
                response.body<BiliResponse<Int>>()会找不到序列化器而报错
                需要在初始化Json时显示注册序列化器，下面是注册的代码
                引入依赖
                import kotlinx.serialization.builtins.serializer
                import kotlinx.serialization.modules.SerializersModule
                import kotlinx.serialization.modules.contextual
                给Json增加serializersModule：
                Json {
                    serializersModule = SerializersModule {
                        // register serializer for BiliResponse<Int> directly using reified contextual API
                        contextual<BiliResponse<Int>>(BiliResponse.serializer(Int.serializer()))
                    }
                }
            */
            // response.body<BiliResponse<Int>>().getResponseData() == 1
        }.getOrDefault(false)
    }

    /**
     * 为动态点赞或取消点赞
     *
     * @param dynamicId 动态ID
     * @param like true=点赞, false=取消点赞
     * @param csrf bili_jct
     * @param sessData SESSDATA
     */
    suspend fun sendDynamicLike(
        dynamicId: String,
        like: Boolean = true,
        csrf: String? = null,
        sessData: String? = null
    ): Pair<Boolean, String> {
        checkToken(null, sessData)
        val response = client.post("https://api.vc.bilibili.com/dynamic_like/v1/dynamic_like/thumb") {
            setBody(
                FormDataContent(
                    Parameters.build {
                        append("dynamic_id", dynamicId)
                        append("up", if (like) "1" else "2")
                        csrf?.let { append("csrf", it) }
                    }
                ))
            sessData?.let { header("Cookie", "SESSDATA=$it;") }
        }.body<BiliResponseWithoutData>()
        return Pair(response.code == 0, response.message)
    }

    /**
     * 检查动态是否已点赞
     *
     * @param dynamicId 动态ID
     * @param sessData SESSDATA
     */
    suspend fun checkDynamicLiked(
        dynamicId: String,
        sessData: String? = null
    ): Boolean {
        checkToken(null, sessData)
        val response = client.get("/x/dynamic/has/like") {
            parameter("dynamic_id", dynamicId)
            sessData?.let { header("Cookie", "SESSDATA=$it;") }
        }
        return runCatching {
            json.decodeFromString<BiliResponse<Int>>(response.bodyAsText()).getResponseData() == 1
        }.getOrDefault(false)
    }

    /**
     * 举报动态。
     */
    suspend fun reportDynamic(
        accusedUid: Long,
        dynamicId: String,
        reasonType: Int,
        reasonDesc: String? = null,
        csrf: String,
        sessData: String
    ): BiliResponseWithoutData = client.post("/x/dynamic/feed/dynamic_report/add") {
        parameter("csrf", csrf)
        header("Cookie", "SESSDATA=$sessData;")
        setBody(
            FormDataContent(
                Parameters.build {
                    append("accused_uid", "$accusedUid")
                    append("dynamic_id", dynamicId)
                    append("reason_type", "$reasonType")
                    if (reasonType == 0) {
                        append("reason_desc", reasonDesc.orEmpty())
                    }
                }
            )
        )
    }.body()

    suspend fun reportDirectMessage(
        accusedUid: Long,
        msgKey: Long,
        reasonType: Int,
        reasonDesc: String,
        csrf: String,
        sessData: String,
        dedeUserID: Long? = null,
        buvid3: String? = null
    ): BiliResponseWithoutData = client.post("https://t.bilibili.com/x/bplus/im/report/add") {
        appendWebCookie(sessData, dedeUserID, buvid3)
        setBody(
            FormDataContent(
                Parameters.build {
                    append("biz_code", "4")
                    append("accused_uid", accusedUid.toString())
                    append("object_id", accusedUid.toString())
                    append("reason_type", reasonType.toString())
                    append("reason_desc", reasonDesc)
                    append("module", "604")
                    append("comment", """{"group_id":0,"msg_key":"$msgKey"}""")
                    append("extra", """{"msg_keys":[]}""")
                    append("csrf", csrf)
                }
            )
        )
    }.body()

    /**
     * 为视频[avid]或[bvid]点赞或取消赞
     *
     * @param like 是否顺便点赞
     * @param multiply 投币数量
     * @param csrf bili_jct
     * @param sessData SESSDATA
     */
    suspend fun sendVideoCoin(
        avid: Long? = null,
        bvid: String? = null,
        multiply: Int = 1,
        like: Boolean = false,
        accessKey: String? = null,
        csrf: String? = null,
        sessData: String? = null,
        buvid3: String? = null
    ): Pair<Boolean, String> {
        checkToken(accessKey, sessData)
        require(avid != null || bvid != null) { "avid and bvid cannot be null at the same time" }

        // 使用 App API（当只有 accessKey 时）
        val useAppApi = accessKey != null && sessData == null
        val url = if (useAppApi) {
            "https://app.bilibili.com/x/v2/view/coin/add"
        } else {
            "/x/web-interface/coin/add"
        }

        val response = client.post(url) {
            setBody(FormDataContent(
                Parameters.build {
                    avid?.let { append("aid", "$it") }
                    bvid?.let { append("bvid", it) }
                    append("multiply", "$multiply")
                    append("select_like", "${if (like) 1 else 0}")
                    if (!useAppApi) {
                        csrf?.let { append("csrf", it) }
                    }
                    accessKey?.let { append("access_key", it) }
                }
            ))
            if (sessData != null && buvid3 != null) {
                header("Cookie", "SESSDATA=$sessData;buvid3=$buvid3")
            }
        }.body<BiliResponse<AddCoin>>()
        return Pair(response.code == 0, response.message)
    }

    /**
     * 检查视频[avid]或[bvid]是否已投币
     */
    suspend fun checkVideoSentCoin(
        avid: Long? = null,
        bvid: String? = null,
        accessKey: String? = null,
        sessData: String? = null
    ): Boolean {
        checkToken(accessKey, sessData)
        val response = client.get("/x/web-interface/archive/coins") {
            require(avid != null || bvid != null) { "avid and bvid cannot be null at the same time" }
            avid?.let { parameter("aid", it) }
            bvid?.let { parameter("bvid", it) }
            accessKey?.let { parameter("access_key", it) }
            sessData?.let { header("Cookie", "SESSDATA=$it;") }
        }.body<BiliResponse<CheckSentCoin>>()
        return runCatching {
            response.getResponseData().multiply != 0
        }.getOrDefault(false)
    }

    /**
     * 为视频[avid]添加到[addMediaIds]或从[delMediaIds]移除
     */
    suspend fun setVideoToFavorite(
        avid: Long,
        type: Int = 2,
        addMediaIds: List<Long> = listOf(),
        delMediaIds: List<Long> = listOf(),
        accessKey: String? = null,
        csrf: String? = null,
        sessData: String? = null
    ) {
        checkToken(accessKey, sessData)
        val response = client.post("/x/v3/fav/resource/deal") {
            require(addMediaIds.isNotEmpty() || delMediaIds.isNotEmpty()) {
                "addMediaIds and delMediaIds cannot be empty at the same time"
            }
            setBody(
                FormDataContent(
                    Parameters.build {
                        append("rid", "$avid")
                        append("type", "$type")
                        append("add_media_ids", addMediaIds.joinToString(separator = ","))
                        append("del_media_ids", delMediaIds.joinToString(separator = ","))
                        csrf?.let { append("csrf", it) }
                        accessKey?.let { append("access_key", it) }
                    }
                ))
            sessData?.let { header("Cookie", "SESSDATA=$it;") }
        }.body<BiliResponse<SetVideoFavorite>>()
        check(response.code == 0) { response.message }
    }

    /**
     * 检查视频[avid]是否已收藏
     */
    suspend fun checkVideoFavoured(
        avid: Long,
        accessKey: String? = null,
        sessData: String? = null
    ): Boolean {
        checkToken(accessKey, sessData)
        val response = client.get("/x/v2/fav/video/favoured") {
            parameter("aid", avid)
            accessKey?.let { parameter("access_key", it) }
            sessData?.let { header("Cookie", "SESSDATA=$it;") }
        }.body<BiliResponse<CheckVideoFavoured>>()
        return runCatching {
            response.getResponseData().favoured
        }.getOrDefault(false)
    }

    /**
     * 获取用户[mid]投稿视频
     *
     * @param order 排序方式 默认为pubdate 最新发布：pubdate 最多播放：click 最多收藏：stow
     * @param tid 筛选目标分区 默认为0 0：不进行分区筛选 分区tid为所筛选的分区
     * @param keyword 关键词筛选 用于使用关键词搜索该UP主视频稿件
     * @param pageNumber 页码
     * @param pageSize 每页项数 最小1，最大50
     */
    suspend fun getWebUserSpaceVideos(
        mid: Long,
        order: String = "pubdate",
        tid: Int = 0,
        keyword: String? = null,
        pageNumber: Int = 1,
        pageSize: Int = 30,
        sessData: String,
        dedeUserID: Long? = null
    ): BiliResponse<WebSpaceVideoData> = client.get("/x/space/wbi/arc/search") {
        parameter("mid", mid)
        parameter("order", order)
        parameter("tid", tid)
        keyword?.let { parameter("keyword", it) }
        parameter("pn", pageNumber)
        parameter("ps", pageSize)
        // 风控
        parameter("dm_img_list", "[]")
        parameter("dm_img_str", "V2ViR0wgMS4wIChPcGVuR0wgRVMgMi4wIENocm9taXVtKQ")
        parameter("dm_cover_img_str", "QU5HTEUgKEFNRCwgQU1EIFJhZGVvbiA3ODBNIEdyYXBoaWNzICgweDAwMDAxNUJGKSBEaXJlY3QzRDExIHZzXzVfMCBwc181XzAsIEQzRDExKUdvb2dsZSBJbmMuIChBTU")
        parameter("dm_img_inter", "{\"ds\":[],\"wh\":[4769,2793,43],\"of\":[285,570,285]}")
        header("Cookie", "SESSDATA=$sessData;DedeUserID=$dedeUserID")
        header("referer", "https://space.bilibili.com")
    }.body()

    suspend fun getAppUserSpaceVideos(
        mid: Long,
        lastAvid: Long,
        order: String = "pubdate",
        ts: Long,
        accessKey: String,
        sort: String? = null,
        includeCursor: Boolean = false
    ): BiliResponse<AppSpaceVideoData> =
        client.get("https://app.bilibili.com/x/v2/space/archive/cursor") {
            parameter("vmid", mid)
            parameter("aid", lastAvid)
            parameter("order", order)
            parameter("build", 8430300)
            parameter("ps", 20)
            parameter("mobi_app", "android")
            parameter("platform", "android")
            sort?.let { parameter("sort", it) }
            if (includeCursor) parameter("include_cursor", true)
            parameter("ts", ts)
            parameter("access_key", accessKey)
        }.body()

    /**
     * 获取剧集[seasonId]或[epId]的详细信息 (Web)，例如 ss24439 ep234533，传参仅需数字
     */
    suspend fun getWebSeasonInfo(
        seasonId: Int? = null,
        epId: Int? = null,
        sessData: String = ""
    ): BiliResponse<WebSeasonData> = client.get("/pgc/view/web/season") {
        require(seasonId != null || epId != null) { "seasonId and epId cannot be null at the same time" }
        seasonId?.let { parameter("season_id", it) }
        epId?.let { parameter("ep_id", it) }
        header("Cookie", "SESSDATA=$sessData;")
        //必须得加上 referer 才能通过账号身份验证
        header("referer", "https://www.bilibili.com")
    }.body()

    /**
     * 获取剧集[seasonId]或[epId]的详细信息 (App)，例如 ss24439 ep234533，传参仅需数字
     */
    suspend fun getAppSeasonInfo(
        seasonId: Int? = null,
        epId: Int? = null,
        mobiApp: String,
        adExtra: String? = null,
        autoPlay: Int? = null,
        build: Int? = null,
        cLocale: String? = null,
        channel: String? = null,
        disableRcmd: Int? = null,
        fromAv: String? = null,
        fromSpmid: String? = null,
        isShowAllSeries: Int? = null,
        platform: String? = null,
        sLocale: String? = null,
        spmid: String? = null,
        statistics: String? = null,
        trackPath: String? = null,
        trackid: String? = null,
        ts: Int? = null,
        accessKey: String? = ""
    ): BiliResponse<AppSeasonData> = client.get("/pgc/view/v2/app/season") {
        require(seasonId != null || epId != null) { "seasonId and epId cannot be null at the same time" }
        seasonId?.let { parameter("season_id", it) }
        epId?.let { parameter("ep_id", it) }
        parameter("mobi_app", mobiApp)
        adExtra?.let { parameter("ad_extra", it) }
        autoPlay?.let { parameter("auto_play", it) }
        build?.let { parameter("build", it) }
        cLocale?.let { parameter("c_locale", it) }
        channel?.let { parameter("channel", it) }
        disableRcmd?.let { parameter("disable_rcmd", it) }
        fromAv?.let { parameter("from_av", it) }
        fromSpmid?.let { parameter("from_spmid", it) }
        isShowAllSeries?.let { parameter("is_show_all_series", it) }
        platform?.let { parameter("platform", it) }
        sLocale?.let { parameter("s_locale", it) }
        spmid?.let { parameter("spmid", it) }
        statistics?.let { parameter("statistics", it) }
        trackPath?.let { parameter("track_path", it) }
        trackid?.let { parameter("trackid", it) }
        ts?.let { parameter("ts", it) }
        accessKey?.let { parameter("access_key", accessKey) }
    }.body()

    /**
     * 添加番剧[seasonId]的追番
     */
    suspend fun addSeasonFollow(
        seasonId: Int,
        csrf: String,
        sessData: String
    ): BiliResponse<SeasonFollowData> = client.post("/pgc/web/follow/add") {
        setBody(
            FormDataContent(
                Parameters.build {
                    append("season_id", "$seasonId")
                    append("csrf", csrf)
                }
            ))
        header("Cookie", "SESSDATA=$sessData;")
        //必须得加上 referer 才能通过账号身份验证
        header("referer", "https://www.bilibili.com")
    }.body()

    /**
     * 添加番剧[seasonId]的追番
     */
    suspend fun addSeasonFollow(
        seasonId: Int,
        accessKey: String
    ): BiliResponse<SeasonFollowData> = client.post("/pgc/app/follow/add") {
        setBody(
            FormDataContent(
                Parameters.build {
                    append("season_id", "$seasonId")
                    append("access_key", accessKey)
                }
            ))
    }.body()

    /**
     * 取消番剧[seasonId]的追番
     */
    suspend fun delSeasonFollow(
        seasonId: Int,
        csrf: String,
        sessData: String
    ): BiliResponse<SeasonFollowData> = client.post("/pgc/web/follow/del") {
        setBody(
            FormDataContent(
                Parameters.build {
                    append("season_id", "$seasonId")
                    append("csrf", csrf)
                }
            ))
        header("Cookie", "SESSDATA=$sessData;")
        //必须得加上 referer 才能通过账号身份验证
        header("referer", "https://www.bilibili.com")
    }.body()

    /**
     * 取消番剧[seasonId]的追番
     */
    suspend fun delSeasonFollow(
        seasonId: Int,
        accessKey: String
    ): BiliResponse<SeasonFollowData> = client.post("/pgc/app/follow/del") {
        setBody(
            FormDataContent(
                Parameters.build {
                    append("season_id", "$seasonId")
                    append("access_key", accessKey)
                }
            ))
    }.body()

    /**
     * 单独获取剧集[seasonId]的用户信息[WebSeasonData.UserStatus]
     */
    suspend fun getSeasonUserStatus(
        seasonId: Int,
        sessData: String
    ): BiliResponse<WebSeasonData.UserStatus> = client.get("/pgc/view/web/season/user/status") {
        parameter("season_id", seasonId)
        header("Cookie", "SESSDATA=$sessData;")
        //必须得加上 referer 才能通过账号身份验证
        header("referer", "https://www.bilibili.com")
    }.body()

    /**
     * 获取视频[avid]/[bvid]的视频标签[Tag]
     */
    suspend fun getVideoTags(
        avid: Long? = null,
        bvid: String? = null,
        sessData: String = ""
    ): BiliResponse<List<Tag>> = client.get("/x/tag/archive/tags") {
        require(avid != null || bvid != null) { "avid and bvid cannot be null at the same time" }
        avid?.let { parameter("aid", it) }
        bvid?.let { parameter("bvid", it) }
        header("Cookie", "SESSDATA=$sessData;")
    }.body()

    /**
     * 获取视频标签[tagId]的详细信息，包含相关标签和最新视频
     */
    suspend fun getTagDetail(
        tagId: Int,
        pageNumber: Int,
        pageSize: Int
    ): BiliResponse<TagDetail> = client.get("/x/tag/detail") {
        parameter("tag_id", tagId)
        parameter("pn", pageNumber)
        parameter("ps", pageSize)
    }.body()

    /**
     * 获取视频标签[tagId]的最热门的视频列表
     */
    suspend fun getTagTopVideos(
        tagId: Int,
        pageNumber: Int,
        pageSize: Int
    ): TagTopVideosResponse = client.get("/x/web-interface/tag/top") {
        parameter("tid", tagId)
        parameter("pn", pageNumber)
        parameter("ps", pageSize)
    }.body()

    /**
     * 获取剧集更新时间表
     *
     * @param type 番剧: 1 影视（貌似只有少数几个纪录片）: 3, 国创: 4
     */
    suspend fun getTimeline(
        type: Int,
        before: Int,
        after: Int
    ): BiliResponse<List<Timeline>> {
        val response = client.get("/pgc/web/timeline") {
            require(before in 0..7) { "before must in [0,7]" }
            require(after in 0..7) { "after must in [0,7]" }
            parameter("types", type)
            parameter("before", before)
            parameter("after", after)
        }
        return runCatching {
            json.decodeFromString<BiliResponse<List<Timeline>>>(response.bodyAsText())
        }.getOrNull() ?: throw IllegalStateException("parse timeline data failed")
    }

    /**
     * 获取剧集更新时间表
     *
     * @param filterType 全部: 0 番剧: 1 我的追番: 2 国创: 3
     */
    suspend fun getTimeline(
        filterType: Int,
    ): BiliResponse<TimelineAppData> = client.get("/pgc/app/timeline") {
        parameter("filter_type", filterType)
        parameter("access_key", "")
    }.body()

    /**
     * 获取用户[mid]的关注列表，对于其他用户只能访问前5页
     */
    suspend fun getUserFollow(
        mid: Long,
        orderType: String? = null,
        pageSize: Int = 50,
        pageNumber: Int = 1,
        accessKey: String? = null,
        sessData: String? = null
    ): BiliResponse<UserFollowData> = client.get("/x/relation/followings") {
        checkToken(accessKey, sessData)
        parameter("vmid", mid)
        orderType?.let { parameter("order_type", orderType) }
        parameter("ps", pageSize)
        parameter("pn", pageNumber)
        sessData?.let { header("Cookie", "SESSDATA=$sessData;") }
        accessKey?.let { parameter("access_key", accessKey) }
    }.body()

    /**
     * 获取用户[mid]的粉丝列表
     */
    suspend fun getUserFans(
        mid: Long,
        orderType: String? = null,
        pageSize: Int = 50,
        pageNumber: Int = 1,
        accessKey: String? = null,
        sessData: String? = null
    ): BiliResponse<UserFollowData> = client.get("/x/relation/fans") {
        checkToken(accessKey, sessData)
        parameter("vmid", mid)
        parameter("order", "desc")
        orderType?.let { parameter("order_type", orderType) }
        parameter("ps", pageSize)
        parameter("pn", pageNumber)
        sessData?.let { header("Cookie", "SESSDATA=$sessData;") }
        accessKey?.let { parameter("access_key", accessKey) }
    }.body()

    /**
     * 更改与用户[mid]之间的相互关系[action]
     */
    suspend fun modifyFollow(
        mid: Long,
        action: FollowAction,
        actionSource: FollowActionSource,
        accessKey: String? = null,
        csrf: String? = null,
        sessData: String? = null,
        dedeUserId: Long? = null,
        buvid3: String? = null
    ): BiliResponseWithoutData = client.post("/x/relation/modify") {
        checkToken(accessKey, sessData)
        setBody(
            FormDataContent(
                Parameters.build {
                    append("fid", "$mid")
                    append("act", "${action.id}")
                    append("re_src", "${actionSource.id}")
                    accessKey?.let { append("access_key", accessKey) }
//                    csrf?.let { append("csrf", "0a7f08877b4d57ff3a0e0bf7392ac763") }
                    csrf?.let { append("csrf", csrf) }
                }
            ))

        println("csrf: $csrf; buvid3: $buvid3; sessdata: $sessData")
        // 风控
//        parameter("dm_img_list", "[]")
//        parameter("dm_img_str", "V2ViR0wgMS4wIChPcGVuR0wgRVMgMi4wIENocm9taXVtKQ")
//        parameter(
//            "dm_cover_img_str",
//            "QU5HTEUgKEFNRCwgQU1EIFJhZGVvbiA3ODBNIEdyYXBoaWNzICgweDAwMDAxNUJGKSBEaXJlY3QzRDExIHZzXzVfMCBwc181XzAsIEQzRDExKUdvb2dsZSBJbmMuIChBTU"
//        )
//        parameter("dm_img_inter", "{\"ds\":[],\"wh\":[4769,2793,43],\"of\":[285,570,285]}")
//        header("origin", "https://space.bilibili.com/")
//        header("referer", "https://space.bilibili.com/")
//        sessData?.let { header("Cookie", "buvid3=9F7C73B6-87BE-3BCA-9012-6B18C2F4938F63725infoc; SESSDATA=6f2d9419%2C1779977715%2C76dbd%2Ab2CjDF1tPM5TpZeDSMeFV_5WtTZRBt4yANuno-3aCgXCDE6EDeqUrKUxOIvzDpl0Jil8ESVmNzUmRqckp2NWFVV2xhSVg0X2dSVnU3aGk5MzhUWk5ORFo5aHh4NWxlZmM5NTl3aHN5YnBIY21zX2liZnpBb2t2VVh6MW94WDFxcWFjWTZUV0x0RXl3IIEC;") }
        sessData?.let { header("Cookie", "buvid3=$buvid3; SESSDATA=$sessData;") }
    }.body()

    /**
     * 获取与用户[mid]的相互关系[RelationData]
     *
     * 有两个api，响应相同
     * - https://api.bilibili.com/x/space/acc/relation
     * - https://api.bilibili.com/x/web-interface/relation
     */
    suspend fun getRelations(
        mid: Long,
        accessKey: String? = null,
        sessData: String? = null
    ): BiliResponse<RelationData> = client.get("/x/space/wbi/acc/relation") {
        checkToken(accessKey, sessData)
        parameter("mid", mid)
        accessKey?.let { parameter("access_key", accessKey) }
        sessData?.let { header("Cookie", "SESSDATA=$sessData;") }
    }.body()

    /**
     * 获取用户[mid]的关系统计（关注数，粉丝数，黑名单数）
     */
    suspend fun getRelationStat(
        mid: Long,
        accessKey: String? = null,
        sessData: String? = null
    ): BiliResponse<RelationStat> = client.get("x/relation/stat") {
        parameter("vmid", mid)
        accessKey?.let { parameter("access_key", accessKey) }
        sessData?.let { header("Cookie", "SESSDATA=$sessData;") }
    }.body()

    /**
     * 获取搜索提示（Web）
     *
     * @param limit 返回数量
     * @param platform 平台标识
     */
    suspend fun getWebSearchSquare(
        limit: Int = 10,
        platform: String? = null
    ): BiliResponse<WebSearchSquareData> =
        client.get("/x/web-interface/wbi/search/square") {
            parameter("limit", limit)
            platform?.let { parameter("platform", platform) }
        }.body()

    /**
     * 获取搜索提示（App）
     *
     * @param limit 返回数量，上限仅为 10
     * @param platform 平台标识
     */
    suspend fun getAppSearchSquare(
        limit: Int = 10,
        platform: String? = null,
        //accessKey: String = ""
    ): BiliResponse<List<AppSearchSquareData>> =
        client.get("https://app.bilibili.com/x/v2/search/square") {
            parameter("limit", limit)
            platform?.let { parameter("platform", platform) }
            parameter("build", BiliAppConf.APP_BUILD_CODE)
            //parameter("access_key", accessKey)
        }.body()

    /**
     * 获取搜索趋势（App）
     *
     * @param limit 返回数量
     */
    suspend fun getSearchTrendRank(
        limit: Int = 10
    ): BiliResponse<SearchTendingData> =
        client.get("https://app.bilibili.com/x/v2/search/trending/ranking") {
            parameter("limit", limit)
            //platform?.let { parameter("platform", platform) }
            //parameter("build", BiliAppConf.APP_BUILD_CODE)
        }.body()

    /**
     * 获取搜索发现（App）
     */
    suspend fun getSearchRecommend(): BiliResponse<SearchRecommendData> =
        client.get("https://app.bilibili.com/x/v2/search/recommend") {
            parameter("build", BiliAppConf.APP_BUILD_CODE)
            parameter("channel", "master")
            parameter("version", "8.43.0")
            parameter("c_locale", "zh_CN")
            parameter("mobi_app", "android")
            parameter("platform", "android")
            parameter("s_locale", "zh_CN")
            parameter("from", 2)
        }.body()

    /**
     * 获取搜索关键词建议
     *
     * 使用 Web 联想接口，由统一拦截器添加 WBI 签名。
     */
    @OptIn(InternalAPI::class)
    suspend fun getKeywordSuggest(
        term: String,
        highlight: String? = null,
        buvid: String = ""
    ): KeywordSuggest {
        // 明确按 JSON 解析，兼容服务端缺少 Content-Type 的响应。
        val responseText = client.get("/x/web-interface/suggest") {
            parameter("term", term)
            parameter("highlight", highlight ?: "0")
            parameter("spmid", "333.1365")
            parameter("web_location", "333.1365")
            buvid.takeIf { it.isNotBlank() }?.let { parameter("buvid", it) }
        }.readRawBytes().toString(Charsets.UTF_8)
        val keywordSuggest = json.decodeFromString<KeywordSuggest>(responseText)
        BiliResponseWithoutData(keywordSuggest.code, keywordSuggest.message).requireSuccess()
        return keywordSuggest
    }

    /**
     * 综合搜索与[keyword]相关的结果
     */
    suspend fun searchAll(
        keyword: String,
        page: Int = 1,
        tid: Int? = null,
        order: String? = null,
        duration: Int? = null,
        buvid3: String? = null,
        sessData: String? = null,
        gaiaVtoken: String? = null
    ): BiliResponse<kotlinx.serialization.json.JsonObject> {
        val response = client.get("/x/web-interface/wbi/search/all/v2") {
            parameter("keyword", keyword)
            gaiaVtoken?.takeIf { it.isNotBlank() }?.let { parameter("gaia_vtoken", it) }
            parameter("page", page)
            parameter("page_size", 20)
            parameter("platform", "pc")
            parameter("web_location", 1430654)
            tid?.let { parameter("tids", it) }
            order?.let { parameter("order", it) }
            duration?.let { parameter("duration", it) }
            appendWebCookie(sessData = sessData, buvid3 = buvid3, gaiaVtoken = gaiaVtoken)
            header("Origin", "https://search.bilibili.com")
            header("Referer", "https://search.bilibili.com/")
        }
        val text = response.bodyAsText()
        checkForVVoucher(text)
        return json.decodeFromString(text)
    }

    /**
     * 分类搜索与[keyword]相关的[type]类型的相关结果
     * 必须串行，要等前一个请求完成才能发起下一个请求，否则取不到数据
     */
    suspend fun searchType(
        keyword: String,
        type: String,
        page: Int = 1,
        tid: Int? = null,
        order: String? = null,
        duration: Int? = null,
        sessData: String? = null,
        dedeUserID: Long? = null,
        buvid3: String? = null,
        gaiaVtoken: String? = null
    ): BiliResponse<SearchResultData> {
        val response = client.get("/x/web-interface/wbi/search/type") {
            parameter("keyword", keyword)
            gaiaVtoken?.takeIf { it.isNotBlank() }?.let { parameter("gaia_vtoken", it) }
            parameter("search_type", type)
            parameter("page", page)
            tid?.let { parameter("tids", it) }
            order?.let { parameter("order", it) }
            duration?.let { parameter("duration", it) }
            val cookieParts = mutableListOf<String>()
            sessData?.let { cookieParts.add("SESSDATA=$it") }
            dedeUserID?.let { cookieParts.add("DedeUserID=$it") }
            buvid3?.let { cookieParts.add("buvid3=$it") }
            gaiaVtoken?.takeIf { it.isNotBlank() }?.let { cookieParts.add("x-bili-gaia-vtoken=$it") }
            if (cookieParts.isNotEmpty()) {
                header("Cookie", cookieParts.joinToString(";") + ";")
            }
            header("referer", "https://search.bilibili.com/")
        }

        val text = response.bodyAsText()
        checkForVVoucher(text)
        return json.decodeFromString(text)
    }

    /** 获取番剧首页数据 */
    suspend fun getPgcWebInitialStateData(pgcType: PgcType): PgcWebInitialStateData {
        val path = pgcType.name.lowercase()
        val htmlDocuments = client.get("https://www.bilibili.com/$path").body<Document>()

        val dataScriptTagContent = htmlDocuments.body().select("script").find {
            it.html().contains("__INITIAL_STATE__")
        }?.html() ?: throw IllegalStateException("initial state data cannot be null")
        val dataJson =
            dataScriptTagContent.split("__INITIAL_STATE__=", ";(function()")[1]
        val initinalData = runCatching {
            json.decodeFromString<PgcWebInitialStateData>(dataJson)
        }.onFailure {
            println("parse initial state data failed: ${it.stackTraceToString()}")
        }.getOrNull() ?: throw IllegalStateException("parse initial state data failed")
        return initinalData
    }

    /**
     * 获取 PGC 猜你喜欢
     *
     * 返回数据的前几条内包含每小时更新的分类排行榜
     */
    suspend fun getPgcFeedV3(
        name: String = "anime",
        cursor: Int = 0
    ): BiliResponse<PgcFeedV3Data> = client.get("/pgc/page/web/v3/feed") {
        parameter("name", name)
        parameter("coursor", cursor)
    }.body()

    /**
     * 获取 PGC 猜你喜欢
     */
    suspend fun getPgcFeed(
        name: String = "movie",
        cursor: Int = 0
    ): BiliResponse<PgcFeedData> = client.get("/pgc/page/web/feed") {
        parameter("name", name)
        parameter("coursor", cursor)
        parameter("new_cursor_status", true)
    }.body()


    /**
     * 获取用户[mid]的追剧列表
     *
     * @param type 追剧类型
     * @param status 追剧状态
     * @param pageNumber 页码
     * @param pageSize 每页数量 [1, 30]
     * @param mid 用户id
     */
    suspend fun getFollowingSeasons(
        type: Int,
        status: Int,
        pageNumber: Int = 1,
        pageSize: Int = 15,
        mid: Long,
        sessData: String? = ""
    ): BiliResponse<FollowingSeasonWebData> = client.get("/x/space/bangumi/follow/list") {
        parameter("type", type)
        parameter("follow_status", status)
        parameter("pn", pageNumber)
        parameter("ps", pageSize)
        parameter("vmid", mid)
        header("Cookie", "SESSDATA=$sessData;")
    }.body()

    /**
     * 获取用户的追剧列表
     *
     * @param type 追剧类型
     * @param status 追剧状态
     * @param pageNumber 页码
     * @param pageSize 每页数量 [1, 30]
     * @param build App build code
     */
    suspend fun getFollowingSeasons(
        type: String,
        status: Int,
        pageNumber: Int = 1,
        pageSize: Int = 15,
        build: Int,
        accessKey: String
    ): BiliResponse<FollowingSeasonAppData> = client.get("/pgc/app/follow/v2/$type") {
        parameter("status", status)
        parameter("pn", pageNumber)
        parameter("ps", pageSize)
        parameter("build", build)
        parameter("access_key", accessKey)
    }.body()

    /**
     * 获取导航栏用户信息
     *
     * 内含 wbi keys
     */
    suspend fun getWebInterfaceNav(
        buvid3: String? = null,
        sessData: String = "",
        dedeUserID: Long? = null,
        dedeUserIDCkMd5: String? = null,
        biliJct: String? = null,
        sid: String? = null
    ): BiliResponse<NavResponseData> {
        val response = client.get("/x/web-interface/nav") {
            appendWebCookie(
                sessData = sessData,
                dedeUserID = dedeUserID,
                buvid3 = buvid3,
                dedeUserIDCkMd5 = dedeUserIDCkMd5,
                biliJct = biliJct,
                sid = sid
            )
        }.body<BiliResponse<NavResponseData>>()
        return response
    }

    /**
     * 更新 wbi keys
     * @param sessData 用户登录凭证，默认使用 sessDataProvider 获取
     * @param buvid3 设备标识，默认使用 buvid3Provider 获取
     */
    suspend fun updateWbi(
        sessData: String = sessDataProvider(),
        buvid3: String? = buvid3Provider()
    ) {
        val needToUpdate =
            wbiImgKey == null || wbiSubKey == null || System.currentTimeMillis() - wbiLastRefreshDate >= 2 * 60 * 60 * 1000L
        if (!needToUpdate) {
            println("Skip update wbi keys")
            return
        }

        println("Updating wbi keys...")
        runCatching {
            val wbiData = getWebInterfaceNav(buvid3 = buvid3, sessData = sessData).data!!.wbiImg
            wbiImgKey = wbiData.getImgKey()
            wbiSubKey = wbiData.getSubKey()
            wbiLastRefreshDate = System.currentTimeMillis()
        }.onSuccess {
            println("Update wbi data success")
        }.onFailure {
            println("Update wbi data failed: ${it.stackTraceToString()}")
        }
    }

    /**
     * 获取首页视频推荐列表（Web）
     */
    suspend fun getFeedRcmd(
        freshType: Int = 4,
        pageSize: Int = 30,
        idx: Int = 1,
        buvid3: String? = null,
        sessData: String? = null
    ): BiliResponse<RcmdTopData> = client.get("/x/web-interface/wbi/index/top/feed/rcmd") {
        parameter("fresh_type", freshType)
        parameter("ps", pageSize)
        parameter("fresh_idx", idx)
        parameter("fresh_idx_1h", idx)
        if (sessData != null && buvid3 != null) {
            header("Cookie", "buvid3=$buvid3; SESSDATA=$sessData;")
        } else {
            sessData?.let { header("Cookie", "SESSDATA=$it;") }
        }
    }.body()

    /**
     * 获取首页视频推荐列表（App）
     */
    suspend fun getFeedIndex(
        idx: Int = 0,
        accessKey: String? = null,
    ): BiliResponse<RcmdIndexData> =
        client.get("https://app.bilibili.com/x/v2/feed/index") {
            parameter("idx", idx)
            accessKey?.let { parameter("access_key", it) }
        }.body()

    private suspend fun seasonIndexResult(
        seasonIndexType: SeasonIndexType,
        order: Int? = null,
        seasonVersion: Int? = null,
        spokenLanguageType: Int? = null,
        area: Int? = null,
        isFinish: Int? = null,
        copyright: Int? = null,
        seasonStatus: Int? = null,
        seasonMonth: Int? = null,
        year: String? = null,
        releaseDate: String? = null,
        styleId: Int? = null,
        producerId: Int? = null,
        sort: Int? = null,
        page: Int? = null,
        pagesize: Int? = null,
        type: Int? = null
    ): BiliResponse<IndexResultData> = client.get("/pgc/season/index/result") {
        parameter("st", seasonIndexType.id)
        order?.let { parameter("order", it) }
        seasonVersion?.let { parameter("season_version", it) }
        spokenLanguageType?.let { parameter("spoken_language_type", it) }
        area?.let { parameter("area", it) }
        isFinish?.let { parameter("is_finish", it) }
        copyright?.let { parameter("copyright", it) }
        seasonStatus?.let { parameter("season_status", it) }
        seasonMonth?.let { parameter("season_month", it) }
        year?.let { parameter("year", it) }
        releaseDate?.let { parameter("release_date", it) }
        styleId?.let { parameter("style_id", it) }
        producerId?.let { parameter("producer_id", it) }
        sort?.let { parameter("sort", it) }
        page?.let { parameter("page", it) }
        parameter("season_type", seasonIndexType.id)
        pagesize?.let { parameter("pagesize", it) }
        type?.let { parameter("type", it) }
    }.body()

    suspend fun seasonIndexCondition(
        seasonIndexType: SeasonIndexType,
        type: Int = 0
    ): BiliResponse<PgcIndexConditionData> = client.get("/pgc/season/index/condition") {
        parameter("season_type", seasonIndexType.id)
        parameter("type", type)
    }.body()

    suspend fun seasonIndexDynamicResult(
        seasonIndexType: SeasonIndexType,
        order: String,
        sort: String,
        filters: Map<String, String>,
        page: Int = 1,
        pagesize: Int = 20,
        type: Int = 0
    ): BiliResponse<IndexResultData> = client.get("/pgc/season/index/result") {
        parameter("st", seasonIndexType.id)
        parameter("order", order)
        parameter("sort", sort)
        filters.forEach { (field, keyword) ->
            parameter(field, keyword)
        }
        parameter("season_type", seasonIndexType.id)
        parameter("page", page)
        parameter("pagesize", pagesize)
        parameter("type", type)
    }.body()

    suspend fun seasonIndexAnimeResult(
        order: Int = 0,
        seasonVersion: Int = -1,
        spokenLanguageType: Int = -1,
        area: Int = -1,
        isFinish: Int = -1,
        copyright: Int = -1,
        seasonStatus: Int = -1,
        seasonMonth: Int = -1,
        year: String = "-1",
        styleId: Int = -1,
        sort: Int = 0,
        page: Int = 1,
        pagesize: Int = 20,
        type: Int = 1
    ) = seasonIndexResult(
        seasonIndexType = SeasonIndexType.Anime,
        order = order,
        seasonVersion = seasonVersion,
        spokenLanguageType = spokenLanguageType,
        area = area,
        isFinish = isFinish,
        copyright = copyright,
        seasonStatus = seasonStatus,
        seasonMonth = seasonMonth,
        year = year,
        styleId = styleId,
        sort = sort,
        page = page,
        pagesize = pagesize,
        type = type
    )

    suspend fun seasonIndexGuochuangResult(
        order: Int = 0,
        seasonVersion: Int = -1,
        isFinish: Int = -1,
        copyright: Int = -1,
        seasonStatus: Int = -1,
        year: String = "-1",
        styleId: Int = -1,
        sort: Int = 0,
        page: Int = 1,
        pagesize: Int = 20,
        type: Int = 1
    ) = seasonIndexResult(
        seasonIndexType = SeasonIndexType.Guochuang,
        order = order,
        seasonVersion = seasonVersion,
        isFinish = isFinish,
        copyright = copyright,
        seasonStatus = seasonStatus,
        year = year,
        styleId = styleId,
        sort = sort,
        page = page,
        pagesize = pagesize,
        type = type
    )

    suspend fun seasonIndexVarietyResult(
        order: Int = 0,
        seasonStatus: Int = -1,
        styleId: Int = -1,
        sort: Int = 0,
        page: Int = 1,
        pagesize: Int = 20,
        type: Int = 1
    ) = seasonIndexResult(
        seasonIndexType = SeasonIndexType.Variety,
        order = order,
        seasonStatus = seasonStatus,
        styleId = styleId,
        sort = sort,
        page = page,
        pagesize = pagesize,
        type = type
    )

    suspend fun seasonIndexMovieResult(
        order: Int = 0,
        area: Int = -1,
        styleId: Int = -1,
        releaseDate: String = "-1",
        seasonStatus: Int = -1,
        sort: Int = 0,
        page: Int = 1,
        pagesize: Int = 20,
        type: Int = 1
    ) = seasonIndexResult(
        seasonIndexType = SeasonIndexType.Movie,
        order = order,
        area = area,
        styleId = styleId,
        releaseDate = releaseDate,
        seasonStatus = seasonStatus,
        sort = sort,
        page = page,
        pagesize = pagesize,
        type = type
    )

    suspend fun seasonIndexTvResult(
        order: Int = 0,
        area: Int = -1,
        styleId: Int = -1,
        releaseDate: String = "-1",
        seasonStatus: Int = -1,
        sort: Int = 0,
        page: Int = 1,
        pagesize: Int = 20,
        type: Int = 1
    ) = seasonIndexResult(
        seasonIndexType = SeasonIndexType.Tv,
        order = order,
        area = area,
        styleId = styleId,
        releaseDate = releaseDate,
        seasonStatus = seasonStatus,
        sort = sort,
        page = page,
        pagesize = pagesize,
        type = type
    )

    suspend fun seasonIndexDocumentaryResult(
        order: Int = 0,
        area: Int = -1,
        styleId: Int = -1,
        producerId: Int = -1,
        releaseDate: String = "-1",
        seasonStatus: Int = -1,
        sort: Int = 0,
        page: Int = 1,
        pagesize: Int = 20,
        type: Int = 1
    ) = seasonIndexResult(
        seasonIndexType = SeasonIndexType.Documentary,
        order = order,
        area = area,
        styleId = styleId,
        producerId = producerId,
        releaseDate = releaseDate,
        seasonStatus = seasonStatus,
        sort = sort,
        page = page,
        pagesize = pagesize,
        type = type
    )

    suspend fun download(url: String): ByteArray {
        return client.get(url).readRawBytes()
    }

    suspend fun getWebVideoShot(
        aid: Long? = null,
        bvid: String? = null,
        cid: Long? = null,
        needJsonArrayIndex: Boolean = false
    ): BiliResponse<VideoShot> = client.get("/x/player/videoshot") {
        require(aid != null || bvid != null) { "av and bv cannot be null at the same time" }
        aid?.let { parameter("aid", it) }
        bvid?.let { parameter("bvid", it) }
        cid?.let { parameter("cid", it) }
        parameter("index", if (needJsonArrayIndex) 1 else 0)
    }.body()

    suspend fun getVideoHighEnergy(
        aid: Long,
        bvid: String,
        cid: Long,
    ): VideoHighEnergy? {
        require(aid > 0L && cid > 0L) { "aid and cid must be positive" }
        val response = client.get("https://bvc.bilivideo.com/pbp/data") {
            parameter("aid", aid)
            parameter("bvid", bvid)
            parameter("cid", cid)
            parameter("r", "loader")
            header("Origin", "https://www.bilibili.com")
            header("Referer", "https://www.bilibili.com/video/$bvid")
        }
        return VideoHighEnergy.fromJson(json.parseToJsonElement(response.bodyAsText()))
    }

    suspend fun getAppVideoShot(
        aid: Long,
        cid: Long
    ): BiliResponse<VideoShot> = client.get("https://app.bilibili.com/x/v2/view/video/shot") {
        parameter("aid", aid)
        parameter("cid", cid)
        parameter("ts", 0)
    }.body()

    suspend fun getUserEquippedGarb(
        part: EquipPart,
        sessData: String
    ): BiliResponse<Equip> = client.get("/x/garb/user/equip") {
        parameter("part", part.value)
        header("Cookie", "SESSDATA=$sessData;")
    }.body()

    /**
     * 获取分区动态（App），包含顶部轮播图，大卡片活动推广位，和视频列表第一页
     */
    suspend fun getRegionDynamic(
        rid: Int,
        accessKey: String
    ): BiliResponse<RegionDynamic> = client.get("https://app.bilibili.com/x/v2/region/dynamic") {
        parameter("access_key", accessKey)
        parameter("build", BiliAppConf.APP_BUILD_CODE)
        parameter("rid", rid)
    }.body()

    /**
     * 获取分区视频列表（App）,用于[getRegionDynamic]加载数据后下滑加载更多数据
     */
    suspend fun getRegionDynamicList(
        rid: Int,
        ctime: Long = 0,
        accessKey: String
    ): BiliResponse<RegionDynamicList> =
        client.get("https://app.bilibili.com/x/v2/region/dynamic/list") {
            parameter("access_key", accessKey)
            parameter("build", BiliAppConf.APP_BUILD_CODE)
            parameter("rid", rid)
            parameter("ctime", ctime)
            parameter("pull", "false")
        }.body()

    //

    /**
     * 获取分区内各种插入的banner，例如顶部轮播图，还有插入的广告横幅（Web）
     *
     * id:
     * 4973  动画  douga
     * 4991  游戏  game
     * 5004  鬼畜  kichiku
     * 4979  音乐  music
     * 4985  舞蹈  dance
     * 5008  影视  cinephile
     * 5007  娱乐  ent
     * 4997  知识  knowledge
     * 4998  科技  tech
     * 5005  资讯  information
     * 5002  美食  food
     * 5001  生活  life
     * 5000  汽车  car
     * 5006  时尚  fashion
     * 4999  运动  sports
     * 5003  动物圈 animal
     */
    suspend fun getLocs(
        ids: List<Int>,
        sessData: String? = null
    ): RegionLocs = client.get("/x/web-show/res/locs") {
        parameter("ids", ids.joinToString(","))
        sessData?.let { header("Cookie", "SESSDATA=$it;") }
    }.body()

    /**
     * 获取评论
     *
     * @param type 评论类型
     * @param oid 评论区id
     * @param mode 评论排序方式 默认为 3， 0 3：仅按热度 1：按热度+按时间 2：仅按时间
     * @param paginationStr 分页参数
     */
    suspend fun getComments(
        type: Long,
        oid: Long,
        mode: Int = 3,
        paginationStr: String = """{"offset":""}""",
        //webLocation: Int = 1815875,
        sessData: String? = null,
        dedeUserID: Long? = null,
        buvid3: String? = null
    ): BiliResponse<CommentData> =
        client.get("/x/v2/reply/wbi/main") {
            parameter("type", type)
            parameter("oid", oid)
            parameter("mode", mode)
            parameter("pagination_str", paginationStr)
            //parameter("web_location", webLocation)
            val cookieParts = mutableListOf<String>()
            sessData?.takeIf { it.isNotBlank() }?.let { cookieParts.add("SESSDATA=$it") }
            dedeUserID?.let { cookieParts.add("DedeUserID=$it") }
            buvid3?.takeIf { it.isNotBlank() }?.let { cookieParts.add("buvid3=$it") }
            if (cookieParts.isNotEmpty()) {
                header("Cookie", cookieParts.joinToString(";") + ";")
            }
        }.body()

    suspend fun getCommentReplies(
        oid: Long,
        type: Long,
        root: Long,
        pageSize: Int = 10,
        pageNumber: Int = 1,
        sessData: String? = null,
        dedeUserID: Long? = null,
        buvid3: String? = null,
        hot: Boolean = false
    ): BiliResponse<CommentReplyData> = client.get("/x/v2/reply/reply") {
        parameter("oid", oid)
        parameter("type", type)
        parameter("root", root)
        parameter("sort", if (hot) 1 else 0)
        parameter("ps", pageSize)
        parameter("pn", pageNumber)
        val cookieParts = mutableListOf<String>()
        sessData?.takeIf { it.isNotBlank() }?.let { cookieParts.add("SESSDATA=$it") }
        dedeUserID?.let { cookieParts.add("DedeUserID=$it") }
        buvid3?.takeIf { it.isNotBlank() }?.let { cookieParts.add("buvid3=$it") }
        if (cookieParts.isNotEmpty()) {
            header("Cookie", cookieParts.joinToString(";") + ";")
        }
    }.body()

    suspend fun addReply(
        oid: Long,
        type: Long,
        message: String,
        root: Long? = null,
        parent: Long? = null,
        pictures: List<DynamicImageDraft> = emptyList(),
        atNameToMid: Map<String, Long> = emptyMap(),
        csrf: String? = null,
        sessData: String? = null,
        syncToDynamic: Boolean = false
    ): Pair<Boolean, String> {
        checkToken(null, sessData)
        val response = client.post("/x/v2/reply/add") {
            setBody(
                FormDataContent(
                    Parameters.build {
                        append("oid", "$oid")
                        append("type", "$type")
                        root?.takeIf { it != 0L }?.let { append("root", "$it") }
                        parent?.takeIf { it != 0L }?.let { append("parent", "$it") }
                        append("message", message)
                        if (atNameToMid.isNotEmpty()) {
                            append(
                                "at_name_to_mid",
                                Json.encodeToString(atNameToMid)
                            )
                        }
                        if (pictures.isNotEmpty()) {
                            append(
                                "pictures",
                                JsonArray(
                                    pictures.map { picture ->
                                        buildJsonObject {
                                            put("img_width", picture.imgWidth)
                                            put("img_height", picture.imgHeight)
                                            put("img_size", picture.imgSize)
                                            put("img_src", picture.imgSrc)
                                        }
                                    }
                                ).toString()
                            )
                        }
                        if (syncToDynamic) append("sync_to_dynamic", "1")
                        csrf?.let { append("csrf", it) }
                    }
                )
            )
            sessData?.let { header("Cookie", "SESSDATA=$it;") }
        }.body<BiliResponseWithoutData>()
        return Pair(response.code == 0, response.message)
    }

    suspend fun likeReply(
        oid: Long,
        type: Long,
        rpid: Long,
        action: Int,
        csrf: String? = null,
        sessData: String? = null
    ): BiliResponseWithoutData {
        checkToken(null, sessData)
        return client.post("/x/v2/reply/action") {
            setBody(
                FormDataContent(
                    Parameters.build {
                        append("oid", "$oid")
                        append("type", "$type")
                        append("rpid", "$rpid")
                        append("action", "$action")
                        csrf?.let { append("csrf", it) }
                    }
                )
            )
            sessData?.let { header("Cookie", "SESSDATA=$it;") }
        }.body()
    }

    suspend fun hateReply(
        oid: Long,
        type: Long,
        rpid: Long,
        action: Int,
        csrf: String? = null,
        sessData: String? = null
    ): BiliResponseWithoutData {
        checkToken(null, sessData)
        return client.post("/x/v2/reply/hate") {
            setBody(
                FormDataContent(
                    Parameters.build {
                        append("oid", "$oid")
                        append("type", "$type")
                        append("rpid", "$rpid")
                        append("action", "$action")
                        csrf?.let { append("csrf", it) }
                    }
                )
            )
            sessData?.let { header("Cookie", "SESSDATA=$it;") }
        }.body()
    }

    suspend fun reportReply(
        oid: Long,
        type: Long,
        rpid: Long,
        reasonType: Int,
        reasonDesc: String? = null,
        addBlacklist: Boolean = false,
        csrf: String? = null,
        sessData: String? = null
    ): BiliResponseWithoutData {
        checkToken(null, sessData)
        return client.post("/x/v2/reply/report") {
            setBody(
                FormDataContent(
                    Parameters.build {
                        append("oid", "$oid")
                        append("type", "$type")
                        append("rpid", "$rpid")
                        append("reason", "$reasonType")
                        append("add_blacklist", "$addBlacklist")
                        append("gaia_source", "main_h5")
                        append("platform", "android")
                        append("scene", "main")
                        if (reasonType == 0) {
                            reasonDesc?.let { append("content", it) }
                        }
                        csrf?.let { append("csrf", it) }
                    }
                )
            )
            sessData?.let { header("Cookie", "SESSDATA=$it;") }
        }.body()
    }

    suspend fun getSeasonIdByAvid(
        avid: Long
    ): Int? {
        return runCatching {
            val data = getPgcVideoPlayUrlV2(av = avid).getResponseData()
            data.playViewBusinessInfo.seasonInfo.seasonId
        }.getOrNull()
    }

    suspend fun getAidCidByEpid(
        epid: Int
    ): Pair<Long, Long>? {
        return runCatching {
            val data = getPgcVideoPlayUrlV2(epid = epid).getResponseData()
            data.playViewBusinessInfo.episodeInfo.aid to data.playViewBusinessInfo.episodeInfo.cid
        }.getOrNull()
    }

    /**
     * 获取 UGC 分区轮播图
     */
    suspend fun getRegionBanner(
        regionId: Int
    ): BiliResponse<RegionBanner> = client.get("/x/web-show/region/banner") {
        parameter("region_id", regionId)
    }.body()

    /**
     * 获取 UGC 分区推荐视频
     *
     * @param displayId 页数
     * @param requestCnt 每页数量
     * @param fromRegion 分区id
     */
    suspend fun getRegionFeedRcmd(
        displayId: Int,
        requestCnt: Int = 15,
        fromRegion: Int,
        device: String = "web",
        plat: Int = 30,
        sessData: String? = null
    ): BiliResponse<RegionFeedRcmd> = client.get("/x/web-interface/region/feed/rcmd") {
        parameter("display_id", displayId)
        parameter("request_cnt", requestCnt)
        parameter("from_region", fromRegion)
        parameter("device", device)
        parameter("plat", plat)
        sessData?.let { header("Cookie", "SESSDATA=$it;") }
    }.body()

    /**
     * 一键三连
     */
    suspend fun tripleLike(
        avid: Long? = null,
        bvid: String? = null,
        csrf: String? = null,
        sessData: String? = null,
        accessKey: String? = null
    ): Pair<Boolean, String> {
        checkToken(accessKey, sessData)
        require(avid != null || bvid != null) { "avid and bvid cannot be null at the same time" }

        // 使用 App API（当只有 accessKey 时）
        val useAppApi = accessKey != null && sessData == null
        val url = if (useAppApi) {
            "https://app.bilibili.com/x/v2/view/like/triple"
        } else {
            "/x/web-interface/archive/like/triple"
        }

        val response = client.post(url) {
            setBody(
                FormDataContent(
                    Parameters.build {
                        avid?.let { append("aid", "$it") }
                        bvid?.let { append("bvid", it) }
                        if (!useAppApi) {
                            csrf?.let { append("csrf", it) }
                        }
                        accessKey?.let { append("access_key", it) }
                    }
                ))
            sessData?.let { header("Cookie", "SESSDATA=$it;") }
        }.body<BiliResponseWithoutData>()
        return Pair(response.code == 0, response.message)
    }
}

enum class SeasonIndexType(val id: Int) {
    Anime(1), Movie(2), Documentary(3), Guochuang(4), Tv(5), Variety(7);

    companion object {
        fun fromId(id: Int) = entries.first { it.id == id }
    }
}

private fun checkToken(accessKey: String?, sessData: String?) {
    require(accessKey != null || sessData != null) { "accessKey and sessData cannot be null at the same time" }
}

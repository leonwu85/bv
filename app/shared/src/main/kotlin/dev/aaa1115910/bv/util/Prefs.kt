@file:Suppress("SpellCheckingInspection")

package dev.aaa1115910.bv.util

import android.view.KeyEvent
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import de.schnettler.datastore.manager.PreferenceRequest
import dev.aaa1115910.biliapi.entity.ApiType
import dev.aaa1115910.biliapi.http.SponsorBlockHttpApi
import dev.aaa1115910.biliapi.http.util.generateBuvid
import dev.aaa1115910.bv.BVApp
import dev.aaa1115910.bv.entity.AuthData
import dev.aaa1115910.bv.entity.CdnService
import dev.aaa1115910.bv.entity.LiveQualityPreference
import dev.aaa1115910.bv.entity.PlayerType
import dev.aaa1115910.bv.entity.ThemeType
import dev.aaa1115910.bv.player.entity.Audio
import dev.aaa1115910.bv.player.entity.DanmakuSpeedMode
import dev.aaa1115910.bv.player.impl.vlc.VlcNativeLibs
import dev.aaa1115910.bv.player.entity.DanmakuType
import dev.aaa1115910.bv.player.entity.PlayMode
import dev.aaa1115910.bv.player.entity.PortraitVideoFixMode
import dev.aaa1115910.bv.player.entity.Resolution
import dev.aaa1115910.bv.player.entity.VideoCodec
import dev.aaa1115910.bv.player.entity.LiveCodec
import dev.aaa1115910.bv.player.entity.PlayerLoadNextAction
import dev.aaa1115910.bv.entity.DynamicPageStyle
import dev.aaa1115910.bv.entity.DynamicTabType
import dev.aaa1115910.bv.player.entity.PlayerDefaultStartPosition
import dev.aaa1115910.bv.player.entity.PlayerBottomProgressBarColor
import dev.aaa1115910.bv.player.entity.PlayerBottomControlPanelConfig
import dev.aaa1115910.bv.player.entity.PlayerLongPressAction
import dev.aaa1115910.bv.player.entity.PlayerShortcutAction
import dev.aaa1115910.bv.player.entity.SponsorBlockSkipMode
import dev.aaa1115910.bv.player.entity.SuperResolutionType
import dev.aaa1115910.bv.player.util.DanmakuSpeedPolicy
import io.github.oshai.kotlinlogging.KotlinLogging
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.transform
import kotlinx.coroutines.runBlocking
import java.util.Date
import java.util.UUID
import kotlin.math.roundToInt

data class SubtitleLanguagePreference(
    val lang: String,
    val langDoc: String
)

@Serializable
private data class StoredSubtitleLanguagePreference(
    val upId: Long,
    val lang: String,
    val langDoc: String
)

@Serializable
private data class StoredPlayerBottomControlPanelConfig(
    val titleScale: Float = PlayerBottomControlPanelConfig.DefaultScale,
    val infoScale: Float = PlayerBottomControlPanelConfig.DefaultScale,
    val actionRowScale: Float = PlayerBottomControlPanelConfig.DefaultScale,
    val seekBarScale: Float = PlayerBottomControlPanelConfig.DefaultScale,
    val functionRowScale: Float = PlayerBottomControlPanelConfig.DefaultScale,
    val actionButtonOrder: List<String> = PlayerBottomControlPanelConfig.DefaultActionButtonOrder,
    val functionButtonOrder: List<String> = PlayerBottomControlPanelConfig.DefaultFunctionButtonOrder
) {
    fun toConfig(): PlayerBottomControlPanelConfig {
        return PlayerBottomControlPanelConfig(
            titleScale = titleScale,
            infoScale = infoScale,
            actionRowScale = actionRowScale,
            seekBarScale = seekBarScale,
            functionRowScale = functionRowScale,
            actionButtonOrder = actionButtonOrder,
            functionButtonOrder = functionButtonOrder
        ).normalized()
    }

    companion object {
        fun fromConfig(config: PlayerBottomControlPanelConfig): StoredPlayerBottomControlPanelConfig {
            val normalized = config.normalized()
            return StoredPlayerBottomControlPanelConfig(
                titleScale = normalized.titleScale,
                infoScale = normalized.infoScale,
                actionRowScale = normalized.actionRowScale,
                seekBarScale = normalized.seekBarScale,
                functionRowScale = normalized.functionRowScale,
                actionButtonOrder = normalized.actionButtonOrder,
                functionButtonOrder = normalized.functionButtonOrder
            )
        }
    }
}

object Prefs {
    private val dsm = BVApp.dataStoreManager
    val logger = KotlinLogging.logger { }

    private const val DRAWER_ITEM_SEARCH_ORDINAL = 1
    private const val DRAWER_ITEM_HOME_ORDINAL = 2
    private const val DRAWER_ITEM_UGC_ORDINAL = 3
    private const val DRAWER_ITEM_PGC_ORDINAL = 4
    private const val DRAWER_ITEM_LIVE_ORDINAL = 5
    private const val SUBTITLE_LANGUAGE_PREFERENCE_LIMIT = 200
    private val subtitleLanguagePreferenceJson = Json { ignoreUnknownKeys = true }
    private val playerBottomControlPanelConfigJson = Json {
        encodeDefaults = true
        ignoreUnknownKeys = true
    }

    private fun buildDefaultDrawerItemsOrder(showLiveInSidebar: Boolean): String {
        return listOf(
            DRAWER_ITEM_SEARCH_ORDINAL,
            DRAWER_ITEM_HOME_ORDINAL,
            DRAWER_ITEM_UGC_ORDINAL,
            DRAWER_ITEM_PGC_ORDINAL,
            if (showLiveInSidebar) DRAWER_ITEM_LIVE_ORDINAL else -DRAWER_ITEM_LIVE_ORDINAL
        ).joinToString(",")
    }

    private fun resolveDrawerItemsOrder(orderString: String, showLiveInSidebar: Boolean): String {
        return if (orderString.isBlank()) {
            buildDefaultDrawerItemsOrder(showLiveInSidebar)
        } else {
            orderString
        }
    }

    private fun isDrawerItemVisible(orderString: String, ordinal: Int): Boolean {
        return orderString
            .split(",")
            .mapNotNull { part -> part.toIntOrNull() }
            .firstOrNull { kotlin.math.abs(it) == ordinal }
            ?.let { it > 0 }
            ?: false
    }

    private fun updateDrawerItemVisibility(orderString: String, ordinal: Int, visible: Boolean): String {
        val parsedItems = orderString
            .split(",")
            .mapNotNull { part ->
                val value = part.toIntOrNull() ?: return@mapNotNull null
                kotlin.math.abs(value) to (value < 0)
            }
            .toMutableList()

        val targetIndex = parsedItems.indexOfFirst { it.first == ordinal }
        if (targetIndex >= 0) {
            parsedItems[targetIndex] = ordinal to !visible
        } else {
            parsedItems += ordinal to !visible
        }

        return parsedItems.joinToString(",") { (itemOrdinal, hidden) ->
            if (hidden) "-$itemOrdinal" else "$itemOrdinal"
        }
    }

    internal fun parsePlayerBottomControlPanelConfig(rawConfig: String): PlayerBottomControlPanelConfig {
        if (rawConfig.isBlank()) return PlayerBottomControlPanelConfig.Default

        return runCatching {
            playerBottomControlPanelConfigJson
                .decodeFromString<StoredPlayerBottomControlPanelConfig>(rawConfig)
                .toConfig()
        }.getOrElse {
            logger.warn { "Decode player bottom control panel config failed: ${it.message}" }
            PlayerBottomControlPanelConfig.Default
        }
    }

    internal fun encodePlayerBottomControlPanelConfig(
        config: PlayerBottomControlPanelConfig
    ): String {
        return playerBottomControlPanelConfigJson.encodeToString(
            StoredPlayerBottomControlPanelConfig.fromConfig(config)
        )
    }

    fun readAuthData(): AuthData = runBlocking { dsm.readAuthData() }

    fun saveAuthData(authData: AuthData, isLogin: Boolean = true) = runBlocking {
        dsm.saveAuthData(authData, isLogin)
    }

    var isLogin: Boolean
        get() = runBlocking { dsm.getPreferenceFlow(PrefKeys.prefIsLoginRequest).first() }
        set(value) = runBlocking { dsm.editPreference(PrefKeys.prefIsLoginKey, value) }

    var uid: Long
        get() = runBlocking { dsm.getPreferenceFlow(PrefKeys.prefUidRequest).first() }
        set(value) = runBlocking { dsm.editPreference(PrefKeys.prefUidKey, value) }

    var sid: String
        get() = runBlocking { dsm.getPreferenceFlow(PrefKeys.prefSidRequest).first() }
        set(value) = runBlocking { dsm.editPreference(PrefKeys.prefSidKey, value) }

    var sessData: String
        get() = runBlocking { dsm.getPreferenceFlow(PrefKeys.prefSessDataRequest).first() }
        set(value) = runBlocking { dsm.editPreference(PrefKeys.prefSessDataKey, value) }

    var biliJct: String
        get() = runBlocking { dsm.getPreferenceFlow(PrefKeys.prefBiliJctRequest).first() }
        set(value) = runBlocking { dsm.editPreference(PrefKeys.prefBiliJctKey, value) }

    var uidCkMd5: String
        get() = runBlocking { dsm.getPreferenceFlow(PrefKeys.prefUidCkMd5Request).first() }
        set(value) = runBlocking { dsm.editPreference(PrefKeys.prefUidCkMd5Key, value) }

    var tokenExpiredData: Date
        get() = Date(runBlocking {
            dsm.getPreferenceFlow(PrefKeys.prefTokenExpiredDateRequest).first()
        })
        set(value) = runBlocking {
            dsm.editPreference(PrefKeys.prefTokenExpiredDateKey, value.time)
        }

    var defaultQuality: Resolution
        get() = runBlocking {
            Resolution.fromCode(dsm.getPreferenceFlow(PrefKeys.prefDefaultQualityRequest).first())
                ?: Resolution.R1080P
        }
        set(value) = runBlocking {
            dsm.editPreference(PrefKeys.prefDefaultQualityKey, value.code)
        }

    var defaultOfflineCacheQuality: Resolution
        get() = runBlocking {
            Resolution.fromCode(
                dsm.getPreferenceFlow(PrefKeys.prefDefaultOfflineCacheQualityRequest).first()
            ) ?: Resolution.R1080P
        }
        set(value) = runBlocking {
            dsm.editPreference(PrefKeys.prefDefaultOfflineCacheQualityKey, value.code)
        }

    var defaultPlaySpeed: Float
        get() = runBlocking { dsm.getPreferenceFlow(PrefKeys.prefDefaultPlaySpeedRequest).first() }
        set(value) = runBlocking { dsm.editPreference(PrefKeys.prefDefaultPlaySpeedKey, value) }

    var currentPlaySpeed: Float
        get() = runBlocking { dsm.getPreferenceFlow(PrefKeys.prefCurrentPlaySpeedRequest).first() }
        set(value) = runBlocking { dsm.editPreference(PrefKeys.prefCurrentPlaySpeedKey, value) }

    var offlineAudio: Audio
        get() = runBlocking { Audio.fromCode(dsm.getPreferenceFlow(PrefKeys.offlineAudioRequest).first()) ?: Audio.A192K }
        set(value) = runBlocking { dsm.editPreference(PrefKeys.offlineAudioKey, value.code) }

    var defaultAudio: Audio
        get() = runBlocking {
            Audio.fromCode(dsm.getPreferenceFlow(PrefKeys.prefDefaultAudioRequest).first())
                ?: Audio.A192K
        }
        set(value) = runBlocking { dsm.editPreference(PrefKeys.prefDefaultAudioKey, value.code) }

    var defaultDanmakuSize: Int
        get() = runBlocking {
            dsm.getPreferenceFlow(PrefKeys.prefDefaultDanmakuSizeRequest).first()
        }
        set(value) = runBlocking { dsm.editPreference(PrefKeys.prefDefaultDanmakuSizeKey, value) }

    var defaultDanmakuScale: Float
        get() = runBlocking {
            dsm.getPreferenceFlow(PrefKeys.prefDefaultDanmakuScaleRequest).first()
        }
        set(value) = runBlocking { dsm.editPreference(PrefKeys.prefDefaultDanmakuScaleKey, value) }

        var defaultMobileDanmakuScale: Float
            get() = runBlocking {
                dsm.getPreferenceFlow(PrefKeys.prefDefaultMobileDanmakuScaleRequest).first()
            }
            set(value) = runBlocking {
                dsm.editPreference(PrefKeys.prefDefaultMobileDanmakuScaleKey, value)
            }

        var defaultTvDanmakuScale: Float
            get() = runBlocking {
                dsm.getPreferenceFlow(PrefKeys.prefDefaultTvDanmakuScaleRequest).first()
            }
            set(value) = runBlocking {
                dsm.editPreference(PrefKeys.prefDefaultTvDanmakuScaleKey, value)
            }

    var defaultDanmakuTransparency: Int
        get() = runBlocking {
            dsm.getPreferenceFlow(PrefKeys.prefDefaultDanmakuTransparencyRequest).first()
        }
        set(value) = runBlocking {
            dsm.editPreference(PrefKeys.prefDefaultDanmakuTransparencyKey, value)
        }

    var defaultDanmakuOpacity: Float
        get() = runBlocking {
            dsm.getPreferenceFlow(PrefKeys.prefDefaultDanmakuOpacityRequest).first()
        }
        set(value) = runBlocking {
            dsm.editPreference(PrefKeys.prefDefaultDanmakuOpacityKey, value)
        }

    var defaultDanmakuEnabled: Boolean
        get() = runBlocking {
            dsm.getPreferenceFlow(PrefKeys.prefDefaultDanmakuEnabledRequest).first()
        }
        set(value) = runBlocking {
            dsm.editPreference(PrefKeys.prefDefaultDanmakuEnabledKey, value)
        }

    var defaultDanmakuTypes: List<DanmakuType>
        get() = runBlocking {
            val danmakuTypeIdsString =
                dsm.getPreferenceFlow(PrefKeys.prefDefaultDanmakuTypesRequest).first()
            if (danmakuTypeIdsString == "") {
                emptyList()
            } else {
                danmakuTypeIdsString.split(",").map { DanmakuType.entries[it.toInt()] }
            }
        }
        set(value) = runBlocking {
            dsm.editPreference(
                PrefKeys.prefDefaultDanmakuTypesKey,
                value.map { it.ordinal }.joinToString(",")
            )
        }

    var defaultDanmakuArea: Float
        get() = runBlocking {
            dsm.getPreferenceFlow(PrefKeys.prefDefaultDanmakuAreaRequest).first()
        }
        set(value) = runBlocking { dsm.editPreference(PrefKeys.prefDefaultDanmakuAreaKey, value) }

    var defaultDanmakuSpeedMode: DanmakuSpeedMode
        get() = runBlocking {
            DanmakuSpeedMode.fromOrdinal(
                dsm.getPreferenceFlow(PrefKeys.prefDefaultDanmakuSpeedModeRequest).first()
            )
        }
        set(value) = runBlocking {
            dsm.editPreference(PrefKeys.prefDefaultDanmakuSpeedModeKey, value.ordinal)
        }

    var defaultDanmakuPresentationSpeed: Float
        get() = runBlocking {
            DanmakuSpeedPolicy.sanitizePresentationSpeed(
                dsm.getPreferenceFlow(PrefKeys.prefDefaultDanmakuPresentationSpeedRequest).first()
            )
        }
        set(value) = runBlocking {
            dsm.editPreference(
                PrefKeys.prefDefaultDanmakuPresentationSpeedKey,
                DanmakuSpeedPolicy.sanitizePresentationSpeed(value)
            )
        }

    var defaultVideoCodec: dev.aaa1115910.bv.player.entity.VideoCodec
        get() = dev.aaa1115910.bv.player.entity.VideoCodec.Companion.fromCode(
            runBlocking { dsm.getPreferenceFlow(PrefKeys.prefDefaultVideoCodecRequest).first() }
        )
        set(value) = runBlocking {
            dsm.editPreference(PrefKeys.prefDefaultVideoCodecKey, value.ordinal)
        }

    /**
     * H.265 变体优先级（HVC1 / HEVC / DVH1）。
     * 仅当 [defaultVideoCodec] 为 H.265 时在 TV 端自动选码生效。
     */
    var h265CodecPriority: List<VideoCodec>
        get() = runBlocking {
            val raw = dsm.getPreferenceFlow(PrefKeys.prefH265CodecPriorityRequest).first()
            PlaybackPreferenceSelector.parseH265CodecPriority(raw)
        }
        set(value) = runBlocking {
            dsm.editPreference(
                PrefKeys.prefH265CodecPriorityKey,
                PlaybackPreferenceSelector.encodeH265CodecPriority(value)
            )
        }

    var enableFirebaseCollection: Boolean
        get() = runBlocking {
            dsm.getPreferenceFlow(PrefKeys.prefEnabledFirebaseCollectionRequest).first()
        }
        set(value) = runBlocking {
            dsm.editPreference(PrefKeys.prefEnabledFirebaseCollectionKey, value)
        }

    var incognitoMode: Boolean
        get() = runBlocking { dsm.getPreferenceFlow(PrefKeys.prefIncognitoModeRequest).first() }
        set(value) = runBlocking { dsm.editPreference(PrefKeys.prefIncognitoModeKey, value) }

    var defaultSubtitleFontSize: TextUnit
        get() = runBlocking {
            dsm.getPreferenceFlow(PrefKeys.prefDefaultSubtitleFontSizeRequest).first().sp
        }
        set(value) = runBlocking {
            dsm.editPreference(PrefKeys.prefDefaultSubtitleFontSizeKey, value.value.roundToInt())
        }

    var defaultSubtitleBackgroundOpacity: Float
        get() = runBlocking {
            dsm.getPreferenceFlow(PrefKeys.prefDefaultSubtitleBackgroundOpacityRequest).first()
        }
        set(value) = runBlocking {
            dsm.editPreference(PrefKeys.prefDefaultSubtitleBackgroundOpacityKey, value)
        }

    var defaultSubtitleBottomPadding: Dp
        get() = runBlocking {
            dsm.getPreferenceFlow(PrefKeys.prefDefaultSubtitleBottomPaddingRequest).first().dp
        }
        set(value) = runBlocking {
            dsm.editPreference(
                PrefKeys.prefDefaultSubtitleBottomPaddingKey, value.value.roundToInt()
            )
        }

    var defaultSecondarySubtitleFontSize: TextUnit
        get() = runBlocking {
            dsm.getPreferenceFlow(PrefKeys.prefDefaultSecondarySubtitleFontSizeRequest).first().sp
        }
        set(value) = runBlocking {
            dsm.editPreference(PrefKeys.prefDefaultSecondarySubtitleFontSizeKey, value.value.roundToInt())
        }

    var defaultSecondarySubtitleBackgroundOpacity: Float
        get() = runBlocking {
            dsm.getPreferenceFlow(PrefKeys.prefDefaultSecondarySubtitleBackgroundOpacityRequest).first()
        }
        set(value) = runBlocking {
            dsm.editPreference(PrefKeys.prefDefaultSecondarySubtitleBackgroundOpacityKey, value)
        }

    var defaultSecondarySubtitleBottomPadding: Dp
        get() = runBlocking {
            dsm.getPreferenceFlow(PrefKeys.prefDefaultSecondarySubtitleBottomPaddingRequest).first().dp
        }
        set(value) = runBlocking {
            dsm.editPreference(
                PrefKeys.prefDefaultSecondarySubtitleBottomPaddingKey, value.value.roundToInt()
            )
        }

    var normalizeVodLoudness: Boolean
        get() = runBlocking { dsm.getPreference(PrefKeys.normalizeVodLoudnessRequest) }
        set(value) = runBlocking { dsm.editPreference(PrefKeys.normalizeVodLoudnessRequest.key, value) }

    var subtitleSmartDisplay: Boolean
        get() = runBlocking { dsm.getPreferenceFlow(PrefKeys.prefSubtitleSmartDisplayRequest).first() }
        set(value) = runBlocking { dsm.editPreference(PrefKeys.prefSubtitleSmartDisplayKey, value) }

    private var subtitleLanguagePreferences: String
        get() = runBlocking { dsm.getPreferenceFlow(PrefKeys.prefSubtitleLanguagePreferencesRequest).first() }
        set(value) = runBlocking { dsm.editPreference(PrefKeys.prefSubtitleLanguagePreferencesKey, value) }

    private fun readSubtitleLanguagePreferences(): List<StoredSubtitleLanguagePreference> {
        val rawPreferences = subtitleLanguagePreferences
        if (rawPreferences.isBlank()) return emptyList()
        return runCatching {
            subtitleLanguagePreferenceJson.decodeFromString<List<StoredSubtitleLanguagePreference>>(rawPreferences)
        }.getOrElse {
            logger.warn { "Decode subtitle language preferences failed: ${it.message}" }
            emptyList()
        }
    }

    private fun writeSubtitleLanguagePreferences(preferences: List<StoredSubtitleLanguagePreference>) {
        subtitleLanguagePreferences = subtitleLanguagePreferenceJson.encodeToString(preferences)
    }

    fun getSubtitleLanguagePreference(upId: Long): SubtitleLanguagePreference? {
        if (upId <= 0L) return null
        return readSubtitleLanguagePreferences()
            .firstOrNull { it.upId == upId }
            ?.let { SubtitleLanguagePreference(lang = it.lang, langDoc = it.langDoc) }
    }

    fun setSubtitleLanguagePreference(upId: Long, lang: String, langDoc: String) {
        if (upId <= 0L || (lang.isBlank() && langDoc.isBlank())) return

        val updatedPreferences = readSubtitleLanguagePreferences()
            .filterNot { it.upId == upId }
            .toMutableList()
            .apply {
                add(
                    0,
                    StoredSubtitleLanguagePreference(
                        upId = upId,
                        lang = lang,
                        langDoc = langDoc
                    )
                )
            }
            .take(SUBTITLE_LANGUAGE_PREFERENCE_LIMIT)

        writeSubtitleLanguagePreferences(updatedPreferences)
    }

    var showFps: Boolean
        get() = runBlocking { dsm.getPreferenceFlow(PrefKeys.prefShowFpsRequest).first() }
        set(value) = runBlocking { dsm.editPreference(PrefKeys.prefShowFpsKey, value) }

    val showLiveInSidebarFlow: Flow<Boolean>
        get() = drawerItemsOrderFlow.transform { emit(isDrawerItemVisible(it, DRAWER_ITEM_LIVE_ORDINAL)) }

    var showLiveInSidebar: Boolean
        get() = runBlocking { showLiveInSidebarFlow.first() }
        set(value) = runBlocking {
            val updatedOrder = updateDrawerItemVisibility(drawerItemsOrder, DRAWER_ITEM_LIVE_ORDINAL, value)
            dsm.editPreference(PrefKeys.prefShowLiveInSidebarKey, value)
            dsm.editPreference(PrefKeys.prefDrawerItemsOrderKey, updatedOrder)
        }

        var showLiveDanmakuEmoji: Boolean
            get() = runBlocking { dsm.getPreferenceFlow(PrefKeys.prefShowLiveDanmakuEmojiRequest).first() }
            set(value) = runBlocking { dsm.editPreference(PrefKeys.prefShowLiveDanmakuEmojiKey, value) }

    var showLivePopularity: Boolean
        get() = runBlocking { dsm.getPreferenceFlow(PrefKeys.prefShowLivePopularityRequest).first() }
        set(value) = runBlocking { dsm.editPreference(PrefKeys.prefShowLivePopularityKey, value) }

    var liveIncognitoMode: Boolean
        get() = runBlocking { dsm.getPreferenceFlow(PrefKeys.prefLiveIncognitoModeRequest).first() }
        set(value) = runBlocking { dsm.editPreference(PrefKeys.prefLiveIncognitoModeKey, value) }

    var buvid: String
        get() = runBlocking {
            val id = dsm.getPreferenceFlow(PrefKeys.prefBuvidRequest).first()
            if (id != "") {
                id
            } else {
                val randomBuvid = generateBuvid()
                buvid = randomBuvid
                randomBuvid
            }
        }
        set(value) = runBlocking { dsm.editPreference(PrefKeys.prefBuvidKey, value) }

    var buvid3: String
        get() = runBlocking {
            var id = dsm.getPreferenceFlow(PrefKeys.prefBuvid3Request).first()
            if(!id.contains("infoc")){
                buvid3 = "${UUID.randomUUID()}${(0..9).random()}infoc"
                id = buvid3
            }
            if (id != "") {
                id
            } else {
                //random buvid3
                val randomBuvid3 = "${UUID.randomUUID()}${(0..9).random()}infoc"
                buvid3 = randomBuvid3
                randomBuvid3
            }
        }
        set(value) = runBlocking { dsm.editPreference(PrefKeys.prefBuvid3Key, value) }

    var playerType: PlayerType
        get() = runBlocking {
            runCatching {
                PlayerType.entries[dsm.getPreferenceFlow(PrefKeys.prefPlayerTypeRequest).first()]
            }.getOrDefault(PlayerType.Media3)
        }
        set(value) = runBlocking { dsm.editPreference(PrefKeys.prefPlayerTypeKey, value.ordinal) }

    val customDensityFlow: Flow<Float?> get() = dsm.preferenceFlow.map { it[PrefKeys.prefDensityKey] }

    fun setDensity(value: Float) = runBlocking { dsm.editPreference(PrefKeys.prefDensityKey, value) }

    var accessToken: String
        get() = runBlocking { dsm.getPreferenceFlow(PrefKeys.prefAccessTokenRequest).first() }
        set(value) = runBlocking { dsm.editPreference(PrefKeys.prefAccessTokenKey, value) }

    var refreshToken: String
        get() = runBlocking { dsm.getPreferenceFlow(PrefKeys.prefRefreshTokenRequest).first() }
        set(value) = runBlocking { dsm.editPreference(PrefKeys.prefRefreshTokenKey, value) }

    var apiType: ApiType
        get() = runBlocking {
            ApiType.entries[dsm.getPreferenceFlow(PrefKeys.prefApiTypeRequest).first()]
        }
        set(value) = runBlocking { dsm.editPreference(PrefKeys.prefApiTypeKey, value.ordinal) }

    var enableProxy: Boolean
        get() = runBlocking { dsm.getPreferenceFlow(PrefKeys.prefEnabelProxyRequest).first() }
        set(value) = runBlocking { dsm.editPreference(PrefKeys.prefEnableProxyKey, value) }

    var proxyHttpServer: String
        get() = runBlocking { dsm.getPreferenceFlow(PrefKeys.prefProxyHttpServerRequest).first() }
        set(value) = runBlocking { dsm.editPreference(PrefKeys.prefProxyHttpServerKey, value) }

    var proxyGRPCServer: String
        get() = runBlocking { dsm.getPreferenceFlow(PrefKeys.prefProxyGRPCServerRequest).first() }
        set(value) = runBlocking { dsm.editPreference(PrefKeys.prefProxyGRPCServerKey, value) }

    var lastVersionCode: Int
        get() = runBlocking { dsm.getPreferenceFlow(PrefKeys.prefLastVersionCodeRequest).first() }
        set(value) = runBlocking { dsm.editPreference(PrefKeys.prefLastVersionCodeKey, value) }

    var lastAutoUpdateCheckDay: Long
        get() = runBlocking { dsm.getPreferenceFlow(PrefKeys.prefLastAutoUpdateCheckDayRequest).first() }
        set(value) = runBlocking { dsm.editPreference(PrefKeys.prefLastAutoUpdateCheckDayKey, value) }

    var showedRemoteControllerPanelDemo: Boolean
        get() = runBlocking {
            dsm.getPreferenceFlow(PrefKeys.prefShowedRemoteControllerPanelDemoRequest).first()
        }
        set(value) = runBlocking {
            dsm.editPreference(PrefKeys.prefShowedRemoteControllerPanelDemoKey, value)
        }

    var preferOfficialCdn: Boolean
        get() = runBlocking { dsm.getPreferenceFlow(PrefKeys.prefPreferOfficialCdnRequest).first() }
        set(value) = runBlocking { dsm.editPreference(PrefKeys.prefPreferOfficialCdn, value) }

    var cdnService: CdnService
        get() = runBlocking {
            CdnService.fromOrdinal(dsm.getPreferenceFlow(PrefKeys.prefCdnServiceRequest).first())
        }
        set(value) = runBlocking { dsm.editPreference(PrefKeys.prefCdnServiceKey, value.ordinal) }

    var defaultDanmakuMask: Boolean
        get() = runBlocking {
            dsm.getPreferenceFlow(PrefKeys.prefDefaultDanmakuMaskRequest).first()
        }
        set(value) = runBlocking { dsm.editPreference(PrefKeys.prefDefaultDanmakuMask, value) }

    var enableFfmpegAudioRenderer: Boolean
        get() = runBlocking {
            dsm.getPreferenceFlow(PrefKeys.prefEnableFfmpegEndererRequest).first()
        }
        set(value) = runBlocking {
            dsm.editPreference(
                PrefKeys.prefEnableFfmpegAudioRenderer,
                value
            )
        }

    var blacklistUser: Boolean
        get() = runBlocking { dsm.getPreferenceFlow(PrefKeys.prefBlacklistUserRequest).first() }
        set(value) = runBlocking { dsm.editPreference(PrefKeys.prefBlacklistUserKey, value) }

    var themeType: ThemeType
        get() = runBlocking {
            ThemeType.entries[dsm.getPreferenceFlow(PrefKeys.prefThemeTypeRequest).first()]
        }
        set(value) = runBlocking { dsm.editPreference(PrefKeys.prefThemeTypeKey, value.ordinal) }

    val themeTypeFlow: Flow<ThemeType>
        get() = dsm.getPreferenceFlow(PrefKeys.prefThemeTypeRequest)
            .transform { ordinal -> emit(ThemeType.entries[ordinal]) }

    var defaultPlayMode: PlayMode
        get() = runBlocking {
            PlayMode.entries[dsm.getPreferenceFlow(PrefKeys.prefPlayModeRequest).first()]
        }
        set(value) = runBlocking { dsm.editPreference(PrefKeys.prefPlayModeKey, value.ordinal) }

    var defaultHomeTab: Int
        get() = runBlocking { dsm.getPreferenceFlow(PrefKeys.prefDefaultHomeTabRequest).first() }
        set(value) = runBlocking { dsm.editPreference(PrefKeys.prefDefaultHomeTabKey, value) }

    var gridColumns: Int
        get() = runBlocking { dsm.getPreferenceFlow(PrefKeys.prefGridColumnsRequest).first() }
        set(value) = runBlocking { dsm.editPreference(PrefKeys.prefGridColumnsKey, value) }

    val gridColumnsFlow: Flow<Int>
        get() = dsm.getPreferenceFlow(PrefKeys.prefGridColumnsRequest)

    var enableMainUiAnimation: Boolean
        get() = runBlocking { dsm.getPreferenceFlow(PrefKeys.prefEnableMainUiAnimationRequest).first() }
        set(value) = runBlocking { dsm.editPreference(PrefKeys.prefEnableMainUiAnimationKey, value) }

    val enableMainUiAnimationFlow: Flow<Boolean>
        get() = dsm.getPreferenceFlow(PrefKeys.prefEnableMainUiAnimationRequest)

    var collapseVideoInfoRelatedVideos: Boolean
        get() = runBlocking {
            dsm.getPreferenceFlow(PrefKeys.prefCollapseVideoInfoRelatedVideosRequest).first()
        }
        set(value) = runBlocking {
            dsm.editPreference(PrefKeys.prefCollapseVideoInfoRelatedVideosKey, value)
        }

    val collapseVideoInfoRelatedVideosFlow: Flow<Boolean>
        get() = dsm.getPreferenceFlow(PrefKeys.prefCollapseVideoInfoRelatedVideosRequest)

    var showVideoDescriptionInline: Boolean
        get() = runBlocking { showVideoDescriptionInlineFlow.first() }
        set(value) = runBlocking { dsm.editPreference(PrefKeys.prefShowVideoDescriptionInlineKey, value) }

    val showVideoDescriptionInlineFlow: Flow<Boolean>
        get() = dsm.getPreferenceFlow(PrefKeys.prefShowVideoDescriptionInlineRequest)

    var showDetailPageBackgroundImage: Boolean
        get() = runBlocking {
            dsm.getPreferenceFlow(PrefKeys.prefShowDetailPageBackgroundImageRequest).first()
        }
        set(value) = runBlocking {
            dsm.editPreference(PrefKeys.prefShowDetailPageBackgroundImageKey, value)
        }

    val showDetailPageBackgroundImageFlow: Flow<Boolean>
        get() = dsm.getPreferenceFlow(PrefKeys.prefShowDetailPageBackgroundImageRequest)


    var portraitVideoFixMode: PortraitVideoFixMode
        get() = runBlocking {
            // 读取整型枚举值
            val intValue = dsm.getPreferenceFlow(PrefKeys.prefPortraitVideoFixModeRequest).first()
            PortraitVideoFixMode.fromValue(intValue)
        }
        set(value) = runBlocking {
            dsm.editPreference(PrefKeys.prefPortraitVideoFixModeKey, value.value)
        }

    var playerShowDebugInfo: Boolean
        get() = runBlocking { dsm.getPreferenceFlow(PrefKeys.prefPlayerShowDebugInfoRequest).first() }
        set(value) = runBlocking { dsm.editPreference(PrefKeys.prefPlayerShowDebugInfoKey, value) }

    var debugDanmakuMaskDownsample180p: Boolean
        get() = runBlocking { dsm.getPreferenceFlow(PrefKeys.prefDebugDanmakuMaskDownsample180pRequest).first() }
        set(value) = runBlocking { dsm.editPreference(PrefKeys.prefDebugDanmakuMaskDownsample180pKey, value) }

    var playerLoadNextAction: PlayerLoadNextAction
        get() = runBlocking {
            val intValue = dsm.getPreferenceFlow(PrefKeys.prefPlayerLoadNextActionRequest).first()
            PlayerLoadNextAction.fromValue(intValue)
        }
        set(value) = runBlocking { dsm.editPreference(PrefKeys.prefPlayerLoadNextActionKey, value.value) }

    var playerDefaultStartPosition: PlayerDefaultStartPosition
        get() = runBlocking {
            val intValue = dsm.getPreferenceFlow(PrefKeys.prefPlayerDefaultStartPositionRequest).first()
            PlayerDefaultStartPosition.fromValue(intValue)
        }
        set(value) = runBlocking { dsm.editPreference(PrefKeys.prefPlayerDefaultStartPositionKey, value.value) }

    var playerEnableStartPositionSwitch: Boolean
        get() = runBlocking { dsm.getPreferenceFlow(PrefKeys.prefPlayerEnableStartPositionSwitchRequest).first() }
        set(value) = runBlocking { dsm.editPreference(PrefKeys.prefPlayerEnableStartPositionSwitchKey, value) }

    var playerExitWhenAllIsPlayed: Boolean
        get() = runBlocking { dsm.getPreferenceFlow(PrefKeys.prefPlayerExitWhenAllIsPlayedRequest).first() }
        set(value) = runBlocking { dsm.editPreference(PrefKeys.prefPlayerExitWhenAllIsPlayedKey, value) }

    var playerSeekForwardStep: Int
        get() = runBlocking { dsm.getPreferenceFlow(PrefKeys.prefPlayerSeekForwardStepRequest).first() }
        set(value) = runBlocking { dsm.editPreference(PrefKeys.prefPlayerSeekForwardStepKey, value) }

    var playerSeekBackwardStep: Int
        get() = runBlocking { dsm.getPreferenceFlow(PrefKeys.prefPlayerSeekBackwardStepRequest).first() }
        set(value) = runBlocking { dsm.editPreference(PrefKeys.prefPlayerSeekBackwardStepKey, value) }

    var playerShowBottomProgressBar: Boolean
        get() = runBlocking { dsm.getPreferenceFlow(PrefKeys.prefPlayerShowBottomProgressBarRequest).first() }
        set(value) = runBlocking { dsm.editPreference(PrefKeys.prefPlayerShowBottomProgressBarKey, value) }

    var supportManualVideoRotation: Boolean
        get() = runBlocking { dsm.getPreferenceFlow(PrefKeys.prefSupportManualVideoRotationRequest).first() }
        set(value) = runBlocking { dsm.editPreference(PrefKeys.prefSupportManualVideoRotationKey, value) }

    var playerCommentSplitScreen: Boolean
        get() = runBlocking { dsm.getPreferenceFlow(PrefKeys.prefPlayerCommentSplitScreenRequest).first() }
        set(value) = runBlocking { dsm.editPreference(PrefKeys.prefPlayerCommentSplitScreenKey, value) }

    var playerBottomProgressBarColor: PlayerBottomProgressBarColor
        get() = runBlocking {
            PlayerBottomProgressBarColor.fromValue(
                dsm.getPreferenceFlow(PrefKeys.prefPlayerBottomProgressBarColorRequest).first()
            )
        }
        set(value) = runBlocking {
            dsm.editPreference(PrefKeys.prefPlayerBottomProgressBarColorKey, value.value)
        }

    val playerBottomControlPanelConfigFlow: Flow<PlayerBottomControlPanelConfig>
        get() = dsm.getPreferenceFlow(PrefKeys.prefPlayerBottomControlPanelConfigRequest)
            .transform { rawConfig -> emit(parsePlayerBottomControlPanelConfig(rawConfig)) }

    var playerBottomControlPanelConfig: PlayerBottomControlPanelConfig
        get() = runBlocking { playerBottomControlPanelConfigFlow.first() }
        set(value) = runBlocking {
            dsm.editPreference(
                PrefKeys.prefPlayerBottomControlPanelConfigKey,
                encodePlayerBottomControlPanelConfig(value)
            )
        }

    var showUGCVideoInfo: Boolean
        get() = runBlocking { dsm.getPreferenceFlow(PrefKeys.prefShowUGCVideoInfoRequest).first() }
        set(value) = runBlocking { dsm.editPreference(PrefKeys.prefShowUGCVideoInfoKey, value) }

    var isLoop: Boolean
        get() = runBlocking { dsm.getPreferenceFlow(PrefKeys.prefIsLoopRequest).first() }
        set(value) = runBlocking { dsm.editPreference(PrefKeys.prefIsLoopKey, value) }

    var showDanmaku: Boolean
        get() = runBlocking { dsm.getPreferenceFlow(PrefKeys.prefShowDanmakuRequest).first() }
        set(value) = runBlocking { dsm.editPreference(PrefKeys.prefShowDanmakuKey, value) }

    var defaultLiveQn: Int
        get() = LiveQualityPreference.fromQn(
            runBlocking { dsm.getPreferenceFlow(PrefKeys.prefDefaultLiveQnRequest).first() }
        ).qn
        set(value) = runBlocking {
            dsm.editPreference(PrefKeys.prefDefaultLiveQnKey, LiveQualityPreference.fromQn(value).qn)
        }

    var defaultLiveCodec: LiveCodec
        get() = LiveCodec.fromCode(
            runBlocking { dsm.getPreferenceFlow(PrefKeys.prefDefaultLiveCodecRequest).first() }
        )
        set(value) = runBlocking {
            dsm.editPreference(PrefKeys.prefDefaultLiveCodecKey, value.ordinal)
        }

    // 首页导航项排序和隐藏状态
    val homeNavItemsOrderFlow: Flow<String>
        get() = dsm.getPreferenceFlow(PrefKeys.prefHomeNavItemsOrderRequest)

    var homeNavItemsOrder: String
        get() = runBlocking { dsm.getPreferenceFlow(PrefKeys.prefHomeNavItemsOrderRequest).first() }
        set(value) = runBlocking { dsm.editPreference(PrefKeys.prefHomeNavItemsOrderKey, value) }

    // UGC 分区导航项排序和隐藏状态
    val ugcNavItemsOrderFlow: Flow<String>
        get() = dsm.getPreferenceFlow(PrefKeys.prefUgcNavItemsOrderRequest)

    var ugcNavItemsOrder: String
        get() = runBlocking { dsm.getPreferenceFlow(PrefKeys.prefUgcNavItemsOrderRequest).first() }
        set(value) = runBlocking { dsm.editPreference(PrefKeys.prefUgcNavItemsOrderKey, value) }

    var defaultDrawerTab: Int
        get() = runBlocking { dsm.getPreferenceFlow(PrefKeys.prefDefaultDrawerTabRequest).first() }
        set(value) = runBlocking { dsm.editPreference(PrefKeys.prefDefaultDrawerTabKey, value) }

    // 左侧抽屉导航项排序和隐藏状态
    val drawerItemsOrderFlow: Flow<String>
        get() = combine(
            dsm.getPreferenceFlow(PrefKeys.prefDrawerItemsOrderRequest),
            dsm.getPreferenceFlow(PrefKeys.prefShowLiveInSidebarRequest)
        ) { orderString, legacyShowLiveInSidebar ->
            resolveDrawerItemsOrder(orderString, legacyShowLiveInSidebar)
        }

    var drawerItemsOrder: String
        get() = runBlocking { drawerItemsOrderFlow.first() }
        set(value) = runBlocking {
            dsm.editPreference(PrefKeys.prefDrawerItemsOrderKey, value)
            dsm.editPreference(
                PrefKeys.prefShowLiveInSidebarKey,
                isDrawerItemVisible(value, DRAWER_ITEM_LIVE_ORDINAL)
            )
        }

    var skipPgcIntroOutro: Boolean
        get() = runBlocking { dsm.getPreferenceFlow(PrefKeys.prefSkipPgcIntroOutroRequest).first() }
        set(value) = runBlocking { dsm.editPreference(PrefKeys.prefSkipPgcIntroOutroKey, value) }

    var playerLongPressAction: PlayerLongPressAction
        get() = runBlocking {
            PlayerLongPressAction.fromValue(
                dsm.getPreferenceFlow(PrefKeys.prefPlayerLongPressActionRequest).first()
            )
        }
        set(value) = runBlocking {
            dsm.editPreference(PrefKeys.prefPlayerLongPressActionKey, value.ordinal)
        }

    val playerLongPressActionFlow: Flow<PlayerLongPressAction>
        get() = dsm.getPreferenceFlow(PrefKeys.prefPlayerLongPressActionRequest)
            .transform { ordinal -> emit(PlayerLongPressAction.fromValue(ordinal)) }

    private fun playerShortcutKey(action: PlayerShortcutAction) = when (action) {
        PlayerShortcutAction.ToggleDanmaku -> PrefKeys.prefPlayerShortcutToggleDanmakuKeyCodeKey
        PlayerShortcutAction.ToggleComment -> PrefKeys.prefPlayerShortcutToggleCommentKeyCodeKey
        PlayerShortcutAction.ToggleSubtitle -> PrefKeys.prefPlayerShortcutToggleSubtitleKeyCodeKey
        PlayerShortcutAction.TripleLike -> PrefKeys.prefPlayerShortcutTripleLikeKeyCodeKey
        PlayerShortcutAction.ToggleRelatedVideos -> PrefKeys.prefPlayerShortcutToggleRelatedVideosKeyCodeKey
    }

    private fun playerShortcutRequest(action: PlayerShortcutAction) = when (action) {
        PlayerShortcutAction.ToggleDanmaku -> PrefKeys.prefPlayerShortcutToggleDanmakuKeyCodeRequest
        PlayerShortcutAction.ToggleComment -> PrefKeys.prefPlayerShortcutToggleCommentKeyCodeRequest
        PlayerShortcutAction.ToggleSubtitle -> PrefKeys.prefPlayerShortcutToggleSubtitleKeyCodeRequest
        PlayerShortcutAction.TripleLike -> PrefKeys.prefPlayerShortcutTripleLikeKeyCodeRequest
        PlayerShortcutAction.ToggleRelatedVideos -> PrefKeys.prefPlayerShortcutToggleRelatedVideosKeyCodeRequest
    }

    fun getPlayerShortcutKeyCode(action: PlayerShortcutAction): Int =
        runBlocking { dsm.getPreferenceFlow(playerShortcutRequest(action)).first() }

    fun setPlayerShortcutKeyCode(action: PlayerShortcutAction, keyCode: Int) = runBlocking {
        if (keyCode != KeyEvent.KEYCODE_UNKNOWN) {
            PlayerShortcutAction.entries
                .filter { it != action }
                .forEach { otherAction ->
                    if (dsm.getPreferenceFlow(playerShortcutRequest(otherAction)).first() == keyCode) {
                        dsm.editPreference(playerShortcutKey(otherAction), KeyEvent.KEYCODE_UNKNOWN)
                    }
                }
        }
        dsm.editPreference(playerShortcutKey(action), keyCode)
    }

    val playerShortcutKeyBindings: Map<PlayerShortcutAction, Int>
        get() = PlayerShortcutAction.entries.associateWith { getPlayerShortcutKeyCode(it) }

    var showOnlineViewerCount: Int
        get() = runBlocking { dsm.getPreferenceFlow(PrefKeys.prefShowOnlineViewerCountRequest).first() }
        set(value) = runBlocking { dsm.editPreference(PrefKeys.prefShowOnlineViewerCountKey, value) }

    val showOnlineViewerCountFlow: Flow<Int>
        get() = dsm.getPreferenceFlow(PrefKeys.prefShowOnlineViewerCountRequest)

    var enableAsyncQueueing: Boolean
        get() = runBlocking { dsm.getPreferenceFlow(PrefKeys.prefEnableAsyncQueueingRequest).first() }
        set(value) = runBlocking { dsm.editPreference(PrefKeys.prefEnableAsyncQueueing, value) }

    var enableTunneling: Boolean
        get() = runBlocking { dsm.getPreferenceFlow(PrefKeys.prefEnableTunnelingRequest).first() }
        set(value) = runBlocking { dsm.editPreference(PrefKeys.prefEnableTunneling, value) }

    var enableMobileTunneling: Boolean
        get() = runBlocking { dsm.getPreferenceFlow(PrefKeys.prefEnableMobileTunnelingRequest).first() }
        set(value) = runBlocking { dsm.editPreference(PrefKeys.prefEnableMobileTunneling, value) }

    var enableTvTunneling: Boolean
        get() = runBlocking { dsm.getPreferenceFlow(PrefKeys.prefEnableTvTunnelingRequest).first() }
        set(value) = runBlocking { dsm.editPreference(PrefKeys.prefEnableTvTunneling, value) }

    private val hasEnableTvTunnelingPreference: Boolean
        get() = runBlocking { dsm.containsPreference(PrefKeys.prefEnableTvTunneling) }

    private var tvTunnelingDefaultMigrationDone: Boolean
        get() = runBlocking { dsm.getPreferenceFlow(PrefKeys.prefTvTunnelingDefaultMigrationDoneRequest).first() }
        set(value) = runBlocking { dsm.editPreference(PrefKeys.prefTvTunnelingDefaultMigrationDone, value) }

    fun migrateTvTunnelingDefault(lastVersionCode: Int) {
        val migrationDone = tvTunnelingDefaultMigrationDone
        val valueToWrite = TvTunnelingDefaultMigration.valueToWrite(
            lastVersionCode = lastVersionCode,
            migrationDone = migrationDone,
            hasTvTunnelingPreference = hasEnableTvTunnelingPreference
        )
        if (valueToWrite != null) {
            enableTvTunneling = valueToWrite
        }
        if (!migrationDone) {
            tvTunnelingDefaultMigrationDone = true
        }
    }

    var enableAudioPlaybackParams: Boolean
        get() = runBlocking { dsm.getPreferenceFlow(PrefKeys.prefEnableAudioPlaybackParamsRequest).first() }
        set(value) = runBlocking { dsm.editPreference(PrefKeys.prefEnableAudioPlaybackParams, value) }

    var tvMpvVideoOutput: String
        get() = runBlocking { dsm.getPreferenceFlow(PrefKeys.prefTvMpvVideoOutputRequest).first() }
        set(value) = runBlocking { dsm.editPreference(PrefKeys.prefTvMpvVideoOutputKey, value) }

    var tvMpvHardwareDecodeMode: String
        get() = runBlocking { dsm.getPreferenceFlow(PrefKeys.prefTvMpvHardwareDecodeModeRequest).first() }
        set(value) = runBlocking { dsm.editPreference(PrefKeys.prefTvMpvHardwareDecodeModeKey, value.trim()) }

    var tvMpvHardwareDecodeCodecs: String
        get() = runBlocking { dsm.getPreferenceFlow(PrefKeys.prefTvMpvHardwareDecodeCodecsRequest).first() }
        set(value) = runBlocking { dsm.editPreference(PrefKeys.prefTvMpvHardwareDecodeCodecsKey, value.trim()) }

    var tvMpvGpuContext: String
        get() = runBlocking { dsm.getPreferenceFlow(PrefKeys.prefTvMpvGpuContextRequest).first() }
        set(value) = runBlocking { dsm.editPreference(PrefKeys.prefTvMpvGpuContextKey, value.trim()) }

    var tvMpvGpuApi: String
        get() = runBlocking { dsm.getPreferenceFlow(PrefKeys.prefTvMpvGpuApiRequest).first() }
        set(value) = runBlocking { dsm.editPreference(PrefKeys.prefTvMpvGpuApiKey, value.trim()) }

    var tvMpvCache: String
        get() = runBlocking { dsm.getPreferenceFlow(PrefKeys.prefTvMpvCacheRequest).first() }
        set(value) = runBlocking { dsm.editPreference(PrefKeys.prefTvMpvCacheKey, value.trim()) }

    var tvMpvDemuxerMaxBytes: String
        get() = runBlocking { dsm.getPreferenceFlow(PrefKeys.prefTvMpvDemuxerMaxBytesRequest).first() }
        set(value) = runBlocking { dsm.editPreference(PrefKeys.prefTvMpvDemuxerMaxBytesKey, value.trim()) }

    var tvMpvDemuxerMaxBackBytes: String
        get() = runBlocking { dsm.getPreferenceFlow(PrefKeys.prefTvMpvDemuxerMaxBackBytesRequest).first() }
        set(value) = runBlocking { dsm.editPreference(PrefKeys.prefTvMpvDemuxerMaxBackBytesKey, value.trim()) }

    var tvMpvVdQueueEnable: String
        get() = runBlocking { dsm.getPreferenceFlow(PrefKeys.prefTvMpvVdQueueEnableRequest).first() }
        set(value) = runBlocking { dsm.editPreference(PrefKeys.prefTvMpvVdQueueEnableKey, value.trim()) }

    /** MPV 内核是否把 B 站 CDN 的 HTTPS 播放地址改写为 HTTP（明文传输播放地址） */
    var tvMpvPreferHttpCdn: Boolean
        get() = runBlocking { dsm.getPreferenceFlow(PrefKeys.prefTvMpvPreferHttpCdnRequest).first() }
        set(value) = runBlocking { dsm.editPreference(PrefKeys.prefTvMpvPreferHttpCdnKey, value) }

    var superResolutionType: SuperResolutionType
        get() = runBlocking {
            SuperResolutionType.fromValue(dsm.getPreferenceFlow(PrefKeys.prefSuperResolutionTypeRequest).first())
        }
        set(value) = runBlocking { dsm.editPreference(PrefKeys.prefSuperResolutionTypeKey, value.value) }

    var vlcLibsVersion: String
        get() = runBlocking { dsm.getPreferenceFlow(PrefKeys.prefVlcLibsVersionRequest).first() }
        set(value) = runBlocking { dsm.editPreference(PrefKeys.prefVlcLibsVersionKey, value) }

    /**
     * 用户选择要下载/使用的 `libvlc-all` 版本（VLC 3 稳定版或 VLC 4 预览版）。
     * 存量值不在支持列表内时回落到默认版本，避免升级后卡在一个已下线的版本上。
     */
    var vlcSelectedVersion: String
        get() = runBlocking {
            dsm.getPreferenceFlow(PrefKeys.prefVlcSelectedVersionRequest).first()
                .takeIf { VlcNativeLibs.isSupportedVersion(it) }
                ?: VlcNativeLibs.defaultVersion
        }
        set(value) = runBlocking { dsm.editPreference(PrefKeys.prefVlcSelectedVersionKey, value) }

    /** VLC 内核视频输出：空 = 自动，"gles2" / "android_display" = 强制；LibVLC 进程级复用，更改需重启应用 */
    var tvVlcVideoOutput: String
        get() = runBlocking { dsm.getPreferenceFlow(PrefKeys.prefTvVlcVideoOutputRequest).first() }
        set(value) = runBlocking { dsm.editPreference(PrefKeys.prefTvVlcVideoOutputKey, value.trim()) }

    var defaultDanmakuFilterLevel: Int
        get() = runBlocking { dsm.getPreferenceFlow(PrefKeys.prefDefaultDanmakuFilterLevelRequest).first() }
        set(value) = runBlocking { dsm.editPreference(PrefKeys.prefDefaultDanmakuFilterLevelKey, value) }

    var defaultDanmakuMergeEnabled: Boolean
        get() = DanmakuSmartFilterPolicy.isSupported() && runBlocking {
            dsm.getPreferenceFlow(PrefKeys.prefDefaultDanmakuMergeEnabledRequest).first()
        }
        set(value) = runBlocking {
            dsm.editPreference(
                PrefKeys.prefDefaultDanmakuMergeEnabledKey,
                DanmakuSmartFilterPolicy.coerceEnabled(value),
            )
        }

    var defaultLiveDanmakuFilterLevel: Int
        get() = runBlocking { dsm.getPreferenceFlow(PrefKeys.prefDefaultLiveDanmakuFilterLevelRequest).first() }
        set(value) = runBlocking { dsm.editPreference(PrefKeys.prefDefaultLiveDanmakuFilterLevelKey, value) }

    var dynamicPageStyle: DynamicPageStyle
        get() = runBlocking {
            DynamicPageStyle.fromValue(dsm.getPreferenceFlow(PrefKeys.prefDynamicPageStyleRequest).first())
        }
        set(value) = runBlocking {
            dsm.editPreference(PrefKeys.prefDynamicPageStyleKey, value.value)
        }

    var dynamicDefaultTab: DynamicTabType
        get() = runBlocking {
            DynamicTabType.fromValue(dsm.getPreferenceFlow(PrefKeys.prefDynamicDefaultTabRequest).first())
        }
        set(value) = runBlocking {
            dsm.editPreference(PrefKeys.prefDynamicDefaultTabKey, value.value)
        }

    var enableSponsorBlock: Boolean
        get() = runBlocking { dsm.getPreferenceFlow(PrefKeys.prefEnableSponsorBlockRequest).first() }
        set(value) = runBlocking { dsm.editPreference(PrefKeys.prefEnableSponsorBlockKey, value) }

    var sponsorBlockSkipMode: SponsorBlockSkipMode
        get() = runBlocking {
            SponsorBlockSkipMode.fromValue(dsm.getPreferenceFlow(PrefKeys.prefSponsorBlockSkipModeRequest).first())
        }
        set(value) = runBlocking {
            dsm.editPreference(PrefKeys.prefSponsorBlockSkipModeKey, value.value)
        }

    var sponsorBlockApiServer: String
        get() = runBlocking { dsm.getPreferenceFlow(PrefKeys.prefSponsorBlockApiServerRequest).first() }
        set(value) = runBlocking { dsm.editPreference(PrefKeys.prefSponsorBlockApiServerKey, value) }
}

internal object TvTunnelingDefaultMigration {
    fun valueToWrite(
        lastVersionCode: Int,
        migrationDone: Boolean,
        hasTvTunnelingPreference: Boolean
    ): Boolean? {
        if (migrationDone || hasTvTunnelingPreference) return null
        return lastVersionCode > 0
    }
}

object PrefKeys {
    val normalizeVodLoudnessRequest = PreferenceRequest(booleanPreferencesKey("normalize_vod_loudness"), false)
    val commentPureMentionKey = booleanPreferencesKey("comment_filter_pure_mention")
    val commentMentionLimitKey = intPreferencesKey("comment_filter_mention_limit")
    val commentCopyIntroKey = booleanPreferencesKey("comment_filter_copy_intro")
    val offlineAudioKey = intPreferencesKey("offline_audio")
    val commentPureMentionRequest = PreferenceRequest(commentPureMentionKey, false)
    val commentMentionLimitRequest = PreferenceRequest(commentMentionLimitKey, 0)
    val commentCopyIntroRequest = PreferenceRequest(commentCopyIntroKey, false)
    val offlineAudioRequest = PreferenceRequest(offlineAudioKey, Audio.A192K.code)

    val prefIsLoginKey = booleanPreferencesKey("il")
    val prefUidKey = longPreferencesKey("uid")
    val prefSidKey = stringPreferencesKey("sid")
    val prefSessDataKey = stringPreferencesKey("sd")
    val prefBiliJctKey = stringPreferencesKey("bj")
    val prefUidCkMd5Key = stringPreferencesKey("ucm")
    val prefTokenExpiredDateKey = longPreferencesKey("ted")
    val prefDefaultQualityKey = intPreferencesKey("dq")
    val prefDefaultOfflineCacheQualityKey = intPreferencesKey("default_offline_cache_quality")
    val prefDefaultAudioKey = intPreferencesKey("da")
    val prefDefaultPlaySpeedKey = floatPreferencesKey("dps")
    val prefCurrentPlaySpeedKey = floatPreferencesKey("cps")
    val prefDefaultDanmakuSizeKey = intPreferencesKey("dds")
    val prefDefaultDanmakuScaleKey = floatPreferencesKey("dds2")
    val prefDefaultMobileDanmakuScaleKey = floatPreferencesKey("mobile_dds2")
    val prefDefaultTvDanmakuScaleKey = floatPreferencesKey("tv_dds2")
    val prefDefaultDanmakuTransparencyKey = intPreferencesKey("ddt")
    val prefDefaultDanmakuOpacityKey = floatPreferencesKey("ddo")
    val prefDefaultDanmakuEnabledKey = booleanPreferencesKey("dde")
    val prefDefaultDanmakuTypesKey = stringPreferencesKey("ddts")
    val prefDefaultDanmakuAreaKey = floatPreferencesKey("dda")
    val prefDefaultDanmakuSpeedModeKey = intPreferencesKey("default_danmaku_speed_mode")
    val prefDefaultDanmakuPresentationSpeedKey = floatPreferencesKey("default_danmaku_presentation_speed")
    val prefDefaultVideoCodecKey = intPreferencesKey("dvc")
    // 复用旧 key，内容仅解析 H.265 相关编码
    val prefH265CodecPriorityKey = stringPreferencesKey("video_codec_priority")
    val prefEnabledFirebaseCollectionKey = booleanPreferencesKey("efc_v2")
    val prefIncognitoModeKey = booleanPreferencesKey("im")
    val prefDefaultSubtitleFontSizeKey = intPreferencesKey("dsfs")
    val prefDefaultSubtitleBackgroundOpacityKey = floatPreferencesKey("dsbo")
    val prefDefaultSubtitleBottomPaddingKey = intPreferencesKey("dsbp")
    val prefDefaultSecondarySubtitleFontSizeKey = intPreferencesKey("dssfs")
    val prefDefaultSecondarySubtitleBackgroundOpacityKey = floatPreferencesKey("dssbo")
    val prefDefaultSecondarySubtitleBottomPaddingKey = intPreferencesKey("dssbp")
    val prefSubtitleSmartDisplayKey = booleanPreferencesKey("subtitle_smart_display")
    val prefSubtitleLanguagePreferencesKey = stringPreferencesKey("subtitle_language_preferences")
    val prefShowFpsKey = booleanPreferencesKey("sf")
    val prefBuvidKey = stringPreferencesKey("random_buvid")
    val prefBuvid3Key = stringPreferencesKey("random_buvid3")
    val prefPlayerTypeKey = intPreferencesKey("pt")
    val prefDensityKey = floatPreferencesKey("density")
    val prefAccessTokenKey = stringPreferencesKey("access_token")
    val prefRefreshTokenKey = stringPreferencesKey("refresh_token")
    val prefApiTypeKey = intPreferencesKey("api_type")
    val prefEnableProxyKey = booleanPreferencesKey("enable_proxy")
    val prefProxyHttpServerKey = stringPreferencesKey("proxy_http_server")
    val prefProxyGRPCServerKey = stringPreferencesKey("proxy_grpc_server")
    val prefLastVersionCodeKey = intPreferencesKey("last_version_code")
    val prefLastAutoUpdateCheckDayKey = longPreferencesKey("last_auto_update_check_day")
    val prefShowedRemoteControllerPanelDemoKey = booleanPreferencesKey("showed_rcpd")
    val prefPreferOfficialCdn = booleanPreferencesKey("prefer_official_cdn")
    val prefCdnServiceKey = intPreferencesKey("cdn_service")
    val prefDefaultDanmakuMask = booleanPreferencesKey("prefer_enable_webmark")
    val prefEnableFfmpegAudioRenderer = booleanPreferencesKey("enable_ffmpeg_audio_renderer")
    val prefBlacklistUserKey = booleanPreferencesKey("blacklist_user")
    val prefThemeTypeKey = intPreferencesKey("theme_type")
    val prefPlayModeKey = intPreferencesKey("play_mode")
    val prefDefaultHomeTabKey = intPreferencesKey("default_home_tab")
    val prefDefaultDrawerTabKey = intPreferencesKey("default_drawer_tab")
    val prefGridColumnsKey = intPreferencesKey("grid_columns")
    val prefEnableMainUiAnimationKey = booleanPreferencesKey("enable_main_ui_animation")
    val prefCollapseVideoInfoRelatedVideosKey = booleanPreferencesKey("collapse_video_info_related_videos")
    val prefShowVideoDescriptionInlineKey = booleanPreferencesKey("show_video_description_inline")
    val prefShowDetailPageBackgroundImageKey = booleanPreferencesKey("show_detail_page_background_image")
    val prefPortraitVideoFixModeKey = intPreferencesKey("portrait_video_fix_mode")
    val prefPlayerShowDebugInfoKey = booleanPreferencesKey("player_show_debug_info")
    val prefDebugDanmakuMaskDownsample180pKey = booleanPreferencesKey("debug_danmaku_mask_downsample_180p")
    val prefPlayerExitWhenAllIsPlayedKey = booleanPreferencesKey("player_exit_when_all_is_played")
    val prefPlayerSeekForwardStepKey = intPreferencesKey("player_seek_forward_step")
    val prefPlayerSeekBackwardStepKey = intPreferencesKey("player_seek_backward_step")
    val prefPlayerShowBottomProgressBarKey = booleanPreferencesKey("player_show_bottom_progress_bar")
    val prefSupportManualVideoRotationKey = booleanPreferencesKey("support_manual_video_rotation")
    val prefPlayerCommentSplitScreenKey = booleanPreferencesKey("player_comment_split_screen")
    val prefPlayerBottomProgressBarColorKey = intPreferencesKey("player_bottom_progress_bar_color")
    val prefPlayerBottomControlPanelConfigKey = stringPreferencesKey("player_bottom_control_panel_config")
    val prefShowUGCVideoInfoKey = booleanPreferencesKey("pref_show_ugc_video_info")
    val prefIsLoopKey = booleanPreferencesKey("player_is_loop")
    val prefShowDanmakuKey = booleanPreferencesKey("player_show_danmaku")
    val prefDefaultLiveQnKey = intPreferencesKey("default_live_qn")
    val prefDefaultLiveCodecKey = intPreferencesKey("dlc")
    val prefPlayerLoadNextActionKey = intPreferencesKey("player_load_next_action")
    val prefPlayerDefaultStartPositionKey = intPreferencesKey("player_default_start_position")
    val prefPlayerEnableStartPositionSwitchKey = booleanPreferencesKey("player_enable_start_position_switch")
    val prefShowLiveInSidebarKey = booleanPreferencesKey("show_live_in_sidebar")
    val prefShowLiveDanmakuEmojiKey = booleanPreferencesKey("show_live_danmaku_emoji")
    val prefShowLivePopularityKey = booleanPreferencesKey("show_live_popularity")
    val prefLiveIncognitoModeKey = booleanPreferencesKey("live_incognito_mode")
    val prefHomeNavItemsOrderKey = stringPreferencesKey("home_nav_items_order")
    val prefUgcNavItemsOrderKey = stringPreferencesKey("ugc_nav_items_order")
    val prefDrawerItemsOrderKey = stringPreferencesKey("drawer_items_order")
    val prefSkipPgcIntroOutroKey = booleanPreferencesKey("skip_pgc_intro_outro")
    val prefPlayerLongPressActionKey = intPreferencesKey("player_long_press_action")
    val prefPlayerShortcutToggleDanmakuKeyCodeKey = intPreferencesKey("player_shortcut_toggle_danmaku_key_code")
    val prefPlayerShortcutToggleCommentKeyCodeKey = intPreferencesKey("player_shortcut_toggle_comment_key_code")
    val prefPlayerShortcutToggleSubtitleKeyCodeKey = intPreferencesKey("player_shortcut_toggle_subtitle_key_code")
    val prefPlayerShortcutTripleLikeKeyCodeKey = intPreferencesKey("player_shortcut_triple_like_key_code")
    val prefPlayerShortcutToggleRelatedVideosKeyCodeKey = intPreferencesKey("player_shortcut_toggle_related_videos_key_code")
    val prefShowOnlineViewerCountKey = intPreferencesKey("show_online_viewer_count_v2")
    val prefEnableAsyncQueueing = booleanPreferencesKey("enable_async_queueing")
    val prefEnableTunneling = booleanPreferencesKey("enable_tunneling")
    val prefEnableMobileTunneling = booleanPreferencesKey("enable_mobile_tunneling")
    val prefEnableTvTunneling = booleanPreferencesKey("enable_tv_tunneling")
    val prefTvTunnelingDefaultMigrationDone = booleanPreferencesKey("tv_tunneling_default_migration_done")
    val prefEnableAudioPlaybackParams = booleanPreferencesKey("enable_audio_playback_params")
    val prefTvMpvVideoOutputKey = stringPreferencesKey("tv_mpv_video_output")
    val prefTvMpvHardwareDecodeModeKey = stringPreferencesKey("tv_mpv_hardware_decode_mode")
    val prefTvMpvHardwareDecodeCodecsKey = stringPreferencesKey("tv_mpv_hardware_decode_codecs")
    val prefTvMpvGpuContextKey = stringPreferencesKey("tv_mpv_gpu_context")
    val prefTvMpvGpuApiKey = stringPreferencesKey("tv_mpv_gpu_api")
    val prefTvMpvCacheKey = stringPreferencesKey("tv_mpv_cache")
    val prefTvMpvDemuxerMaxBytesKey = stringPreferencesKey("tv_mpv_demuxer_max_bytes")
    val prefTvMpvDemuxerMaxBackBytesKey = stringPreferencesKey("tv_mpv_demuxer_max_back_bytes")
    val prefTvMpvVdQueueEnableKey = stringPreferencesKey("tv_mpv_vd_queue_enable")
    val prefTvMpvPreferHttpCdnKey = booleanPreferencesKey("tv_mpv_prefer_http_cdn")
    val prefSuperResolutionTypeKey = intPreferencesKey("super_resolution_type")
    val prefVlcLibsVersionKey = stringPreferencesKey("vlc_libs_version")
    val prefVlcSelectedVersionKey = stringPreferencesKey("vlc_selected_version")
    val prefTvVlcVideoOutputKey = stringPreferencesKey("tv_vlc_video_output")
    val prefDefaultDanmakuFilterLevelKey = intPreferencesKey("default_danmaku_filter_level")
    val prefDefaultDanmakuMergeEnabledKey = booleanPreferencesKey("default_danmaku_merge_enabled")
    val prefDefaultLiveDanmakuFilterLevelKey = intPreferencesKey("default_live_danmaku_filter_level")
    val prefDynamicPageStyleKey = intPreferencesKey("dynamic_page_style")
    val prefDynamicDefaultTabKey = intPreferencesKey("dynamic_default_tab")
    val prefEnableSponsorBlockKey = booleanPreferencesKey("enable_sponsor_block")
    val prefSponsorBlockSkipModeKey = intPreferencesKey("sponsor_block_skip_mode")
    val prefSponsorBlockApiServerKey = stringPreferencesKey("sponsor_block_api_server")


    val prefIsLoginRequest = PreferenceRequest(prefIsLoginKey, false)
    val prefUidRequest = PreferenceRequest(prefUidKey, 0)
    val prefSidRequest = PreferenceRequest(prefSidKey, "")
    val prefSessDataRequest = PreferenceRequest(prefSessDataKey, "")
    val prefBiliJctRequest = PreferenceRequest(prefBiliJctKey, "")
    val prefUidCkMd5Request = PreferenceRequest(prefUidCkMd5Key, "")
    val prefTokenExpiredDateRequest = PreferenceRequest(prefTokenExpiredDateKey, 0)
    val prefDefaultPlaySpeedRequest = PreferenceRequest(prefDefaultPlaySpeedKey, 1f)
    val prefCurrentPlaySpeedRequest = PreferenceRequest(prefCurrentPlaySpeedKey, 1f)
    val prefDefaultQualityRequest = PreferenceRequest(prefDefaultQualityKey, Resolution.R1080P.code)
    val prefDefaultOfflineCacheQualityRequest = PreferenceRequest(
        prefDefaultOfflineCacheQualityKey,
        Resolution.R1080P.code
    )
    val prefDefaultAudioRequest = PreferenceRequest(prefDefaultAudioKey, Audio.A192K.code)
    val prefDefaultDanmakuSizeRequest = PreferenceRequest(prefDefaultDanmakuSizeKey, 6)
    val prefDefaultDanmakuScaleRequest = PreferenceRequest(prefDefaultDanmakuScaleKey, 1.25f)
    val prefDefaultMobileDanmakuScaleRequest = PreferenceRequest(prefDefaultMobileDanmakuScaleKey, 0.8f)
    val prefDefaultTvDanmakuScaleRequest = PreferenceRequest(prefDefaultTvDanmakuScaleKey, 1.25f)
    val prefDefaultDanmakuTransparencyRequest =
        PreferenceRequest(prefDefaultDanmakuTransparencyKey, 0)
    val prefDefaultDanmakuOpacityRequest = PreferenceRequest(prefDefaultDanmakuOpacityKey, 0.8f)
    val prefDefaultDanmakuEnabledRequest = PreferenceRequest(prefDefaultDanmakuEnabledKey, true)
    val prefDefaultDanmakuTypesRequest =
        PreferenceRequest(prefDefaultDanmakuTypesKey, "0,1,2,3")
    val prefDefaultDanmakuAreaRequest = PreferenceRequest(prefDefaultDanmakuAreaKey, 0.5f)
    val prefDefaultDanmakuSpeedModeRequest = PreferenceRequest(
        prefDefaultDanmakuSpeedModeKey,
        DanmakuSpeedMode.FollowVideo.ordinal
    )
    val prefDefaultDanmakuPresentationSpeedRequest =
        PreferenceRequest(prefDefaultDanmakuPresentationSpeedKey, 1f)
    val prefDefaultVideoCodecRequest =
        PreferenceRequest(prefDefaultVideoCodecKey, VideoCodec.HEVC.ordinal)
    val prefH265CodecPriorityRequest =
        PreferenceRequest(prefH265CodecPriorityKey, "")
    val prefEnabledFirebaseCollectionRequest =
        PreferenceRequest(prefEnabledFirebaseCollectionKey, true)
    val prefIncognitoModeRequest = PreferenceRequest(prefIncognitoModeKey, false)
    val prefDefaultSubtitleFontSizeRequest = PreferenceRequest(prefDefaultSubtitleFontSizeKey, 24)
    val prefDefaultSubtitleBackgroundOpacityRequest =
        PreferenceRequest(prefDefaultSubtitleBackgroundOpacityKey, 0.4f)
    val prefDefaultSubtitleBottomPaddingRequest =
        PreferenceRequest(prefDefaultSubtitleBottomPaddingKey, 12)
    val prefDefaultSecondarySubtitleFontSizeRequest =
        PreferenceRequest(prefDefaultSecondarySubtitleFontSizeKey, 24)
    val prefDefaultSecondarySubtitleBackgroundOpacityRequest =
        PreferenceRequest(prefDefaultSecondarySubtitleBackgroundOpacityKey, 0.4f)
    val prefDefaultSecondarySubtitleBottomPaddingRequest =
        PreferenceRequest(prefDefaultSecondarySubtitleBottomPaddingKey, 12)
    val prefSubtitleSmartDisplayRequest = PreferenceRequest(prefSubtitleSmartDisplayKey, true)
    val prefSubtitleLanguagePreferencesRequest = PreferenceRequest(prefSubtitleLanguagePreferencesKey, "")
    val prefShowFpsRequest = PreferenceRequest(prefShowFpsKey, false)
    val prefBuvidRequest = PreferenceRequest(prefBuvidKey, "")
    val prefBuvid3Request = PreferenceRequest(prefBuvid3Key, "")
    val prefPlayerTypeRequest = PreferenceRequest(prefPlayerTypeKey, PlayerType.Media3.ordinal)
    val prefAccessTokenRequest = PreferenceRequest(prefAccessTokenKey, "")
    val prefRefreshTokenRequest = PreferenceRequest(prefRefreshTokenKey, "")
    val prefApiTypeRequest = PreferenceRequest(prefApiTypeKey, 0)
    val prefEnabelProxyRequest = PreferenceRequest(prefEnableProxyKey, false)
    val prefProxyHttpServerRequest = PreferenceRequest(prefProxyHttpServerKey, "")
    val prefProxyGRPCServerRequest = PreferenceRequest(prefProxyGRPCServerKey, "")
    val prefLastVersionCodeRequest = PreferenceRequest(prefLastVersionCodeKey, 0)
    val prefLastAutoUpdateCheckDayRequest = PreferenceRequest(prefLastAutoUpdateCheckDayKey, 0L)
    val prefShowedRemoteControllerPanelDemoRequest =
        PreferenceRequest(prefShowedRemoteControllerPanelDemoKey, false)
    val prefPreferOfficialCdnRequest = PreferenceRequest(prefPreferOfficialCdn, false)
    val prefCdnServiceRequest = PreferenceRequest(prefCdnServiceKey, CdnService.Default.ordinal)
    val prefDefaultDanmakuMaskRequest = PreferenceRequest(prefDefaultDanmakuMask, true)
    val prefEnableFfmpegEndererRequest = PreferenceRequest(prefEnableFfmpegAudioRenderer, false)
    val prefBlacklistUserRequest = PreferenceRequest(prefBlacklistUserKey, false)
    val prefThemeTypeRequest = PreferenceRequest(prefThemeTypeKey, ThemeType.Auto.ordinal)
    val prefPlayModeRequest = PreferenceRequest(prefPlayModeKey, PlayMode.Sequential.ordinal)
    val prefDefaultHomeTabRequest = PreferenceRequest(prefDefaultHomeTabKey, 0)
    val prefDefaultDrawerTabRequest = PreferenceRequest(prefDefaultDrawerTabKey, 2)
    val prefGridColumnsRequest = PreferenceRequest(prefGridColumnsKey, 4)
    val prefEnableMainUiAnimationRequest = PreferenceRequest(prefEnableMainUiAnimationKey, false)
    val prefCollapseVideoInfoRelatedVideosRequest = PreferenceRequest(prefCollapseVideoInfoRelatedVideosKey, true)
    val prefShowVideoDescriptionInlineRequest = PreferenceRequest(prefShowVideoDescriptionInlineKey, true)
    val prefShowDetailPageBackgroundImageRequest = PreferenceRequest(prefShowDetailPageBackgroundImageKey, true)
    val prefPortraitVideoFixModeRequest = PreferenceRequest(prefPortraitVideoFixModeKey, 0)
    val prefPlayerShowDebugInfoRequest = PreferenceRequest(prefPlayerShowDebugInfoKey, false)
    val prefDebugDanmakuMaskDownsample180pRequest = PreferenceRequest(prefDebugDanmakuMaskDownsample180pKey, false)
    val prefPlayerExitWhenAllIsPlayedRequest = PreferenceRequest(prefPlayerExitWhenAllIsPlayedKey, true)
    val prefPlayerSeekForwardStepRequest = PreferenceRequest(prefPlayerSeekForwardStepKey, 10)
    val prefPlayerSeekBackwardStepRequest = PreferenceRequest(prefPlayerSeekBackwardStepKey, 5)
    val prefPlayerShowBottomProgressBarRequest = PreferenceRequest(prefPlayerShowBottomProgressBarKey, false)
    val prefSupportManualVideoRotationRequest = PreferenceRequest(prefSupportManualVideoRotationKey, false)
    val prefPlayerCommentSplitScreenRequest = PreferenceRequest(prefPlayerCommentSplitScreenKey, true)
    val prefPlayerBottomProgressBarColorRequest = PreferenceRequest(prefPlayerBottomProgressBarColorKey, PlayerBottomProgressBarColor.Purple.value)
    val prefPlayerBottomControlPanelConfigRequest = PreferenceRequest(prefPlayerBottomControlPanelConfigKey, "")
    val prefShowUGCVideoInfoRequest = PreferenceRequest(prefShowUGCVideoInfoKey, true)
    val prefIsLoopRequest = PreferenceRequest(prefIsLoopKey, false)
    val prefShowDanmakuRequest = PreferenceRequest(prefShowDanmakuKey, true)
    val prefDefaultLiveQnRequest = PreferenceRequest(prefDefaultLiveQnKey, LiveQualityPreference.Origin.qn)
    val prefDefaultLiveCodecRequest = PreferenceRequest(prefDefaultLiveCodecKey, LiveCodec.FLV.ordinal)
    val prefPlayerLoadNextActionRequest = PreferenceRequest(prefPlayerLoadNextActionKey, PlayerLoadNextAction.DoNothing.value)
    val prefPlayerDefaultStartPositionRequest = PreferenceRequest(prefPlayerDefaultStartPositionKey, PlayerDefaultStartPosition.History.value)
    val prefPlayerEnableStartPositionSwitchRequest = PreferenceRequest(prefPlayerEnableStartPositionSwitchKey, false)
    val prefShowLiveInSidebarRequest = PreferenceRequest(prefShowLiveInSidebarKey, true)
    val prefShowLiveDanmakuEmojiRequest = PreferenceRequest(prefShowLiveDanmakuEmojiKey, false)
    val prefShowLivePopularityRequest = PreferenceRequest(prefShowLivePopularityKey, true)
    val prefLiveIncognitoModeRequest = PreferenceRequest(prefLiveIncognitoModeKey, true)
    val prefHomeNavItemsOrderRequest = PreferenceRequest(
        prefHomeNavItemsOrderKey,
        "0,1,2,3,4,5,6"  // 默认全部显示，按原始顺序
    )
    val prefUgcNavItemsOrderRequest = PreferenceRequest(prefUgcNavItemsOrderKey, "")
    val prefDrawerItemsOrderRequest = PreferenceRequest(prefDrawerItemsOrderKey, "")
    val prefSkipPgcIntroOutroRequest = PreferenceRequest(prefSkipPgcIntroOutroKey, false)
    val prefPlayerLongPressActionRequest = PreferenceRequest(prefPlayerLongPressActionKey, PlayerLongPressAction.OpenMenu.ordinal)
    val prefPlayerShortcutToggleDanmakuKeyCodeRequest =
        PreferenceRequest(prefPlayerShortcutToggleDanmakuKeyCodeKey, KeyEvent.KEYCODE_UNKNOWN)
    val prefPlayerShortcutToggleCommentKeyCodeRequest =
        PreferenceRequest(prefPlayerShortcutToggleCommentKeyCodeKey, KeyEvent.KEYCODE_UNKNOWN)
    val prefPlayerShortcutToggleSubtitleKeyCodeRequest =
        PreferenceRequest(prefPlayerShortcutToggleSubtitleKeyCodeKey, KeyEvent.KEYCODE_UNKNOWN)
    val prefPlayerShortcutTripleLikeKeyCodeRequest =
        PreferenceRequest(prefPlayerShortcutTripleLikeKeyCodeKey, KeyEvent.KEYCODE_UNKNOWN)
    val prefPlayerShortcutToggleRelatedVideosKeyCodeRequest =
        PreferenceRequest(prefPlayerShortcutToggleRelatedVideosKeyCodeKey, KeyEvent.KEYCODE_UNKNOWN)
    val prefShowOnlineViewerCountRequest = PreferenceRequest(prefShowOnlineViewerCountKey, 1)  // 0=不显示, 1=30秒后隐藏, 2=始终显示
    val prefEnableAsyncQueueingRequest = PreferenceRequest(prefEnableAsyncQueueing, true)
    val prefEnableTunnelingRequest = PreferenceRequest(prefEnableTunneling, true)
    val prefEnableMobileTunnelingRequest = PreferenceRequest(prefEnableMobileTunneling, false)
    val prefEnableTvTunnelingRequest = PreferenceRequest(prefEnableTvTunneling, false)
    val prefTvTunnelingDefaultMigrationDoneRequest = PreferenceRequest(prefTvTunnelingDefaultMigrationDone, false)
    val prefEnableAudioPlaybackParamsRequest = PreferenceRequest(prefEnableAudioPlaybackParams, true)
    val prefTvMpvVideoOutputRequest = PreferenceRequest(prefTvMpvVideoOutputKey, "gpu")
    // 带 mediacodec-copy 回退：vo=gpu + hwdec=mediacodec 依赖 AImageReader（API 26+），低版本 TV 上会退回软解
    val prefTvMpvHardwareDecodeModeRequest = PreferenceRequest(prefTvMpvHardwareDecodeModeKey, "mediacodec,mediacodec-copy")
    val prefTvMpvHardwareDecodeCodecsRequest =
        PreferenceRequest(prefTvMpvHardwareDecodeCodecsKey, "h264,hevc,mpeg4,mpeg2video,vp8,vp9,av1")
    val prefTvMpvGpuContextRequest = PreferenceRequest(prefTvMpvGpuContextKey, "android")
    val prefTvMpvGpuApiRequest = PreferenceRequest(prefTvMpvGpuApiKey, "")
    val prefTvMpvCacheRequest = PreferenceRequest(prefTvMpvCacheKey, "yes")
    // 留空 = 由播放器按设备内存分档（16/32/64MiB，直播减半，扩展缓冲 ×4）自动选择，见 MpvCachePolicy
    val prefTvMpvDemuxerMaxBytesRequest = PreferenceRequest(prefTvMpvDemuxerMaxBytesKey, "")
    val prefTvMpvDemuxerMaxBackBytesRequest = PreferenceRequest(prefTvMpvDemuxerMaxBackBytesKey, "")
    // libmpv 现在用导出的系统根证书校验 HTTPS，不再需要默认降级为 HTTP
    val prefTvMpvPreferHttpCdnRequest = PreferenceRequest(prefTvMpvPreferHttpCdnKey, false)
    val prefTvMpvVdQueueEnableRequest = PreferenceRequest(prefTvMpvVdQueueEnableKey, "")
    val prefSuperResolutionTypeRequest =
        PreferenceRequest(prefSuperResolutionTypeKey, SuperResolutionType.Disable.value)
    val prefVlcLibsVersionRequest = PreferenceRequest(prefVlcLibsVersionKey, "")
    // 默认 VLC 3 稳定版；用户可在播放设置中切到 VLC 4 预览版
    val prefVlcSelectedVersionRequest = PreferenceRequest(prefVlcSelectedVersionKey, "")
    val prefTvVlcVideoOutputRequest = PreferenceRequest(prefTvVlcVideoOutputKey, "")
    val prefDefaultDanmakuFilterLevelRequest = PreferenceRequest(prefDefaultDanmakuFilterLevelKey, 1)
    val prefDefaultDanmakuMergeEnabledRequest = PreferenceRequest(prefDefaultDanmakuMergeEnabledKey, true)
    val prefDefaultLiveDanmakuFilterLevelRequest = PreferenceRequest(prefDefaultLiveDanmakuFilterLevelKey, 0)
    val prefDynamicPageStyleRequest = PreferenceRequest(prefDynamicPageStyleKey, DynamicPageStyle.New.value)
    val prefDynamicDefaultTabRequest = PreferenceRequest(prefDynamicDefaultTabKey, DynamicTabType.All.value)
    val prefEnableSponsorBlockRequest = PreferenceRequest(prefEnableSponsorBlockKey, false)
    val prefSponsorBlockSkipModeRequest = PreferenceRequest(prefSponsorBlockSkipModeKey, SponsorBlockSkipMode.Manual.value)
    val prefSponsorBlockApiServerRequest = PreferenceRequest(prefSponsorBlockApiServerKey, SponsorBlockHttpApi.DEFAULT_HOST)
}

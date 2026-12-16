package dev.aaa1115910.biliapi.entity

import bilibili.app.playerunite.v1.PlayViewUniteReply
import bilibili.pgc.gateway.player.v2.dashVideoOrNull
import bilibili.pgc.gateway.player.v2.dolbyOrNull
import bilibili.playershared.dashVideoOrNull
import bilibili.playershared.dolbyOrNull
import bilibili.playershared.lossLessItemOrNull
import dev.aaa1115910.biliapi.http.entity.video.ClipInfo
import dev.aaa1115910.biliapi.http.entity.video.Durl
import dev.aaa1115910.biliapi.http.entity.video.SupportFormat

data class PlayData(
    val dashVideos: List<DashVideo>,
    val dashAudios: List<DashAudio>,
    val dolby: DashAudio? = null,
    val flac: DashAudio? = null,
    val codec: Map<Int, List<String>> = emptyMap(),
    val needPay: Boolean = false,
    val clipInfoList: List<ClipInfo> = emptyList(),
    val timeLength: Long = 0,
    val loudness: TrackLoudness? = null,
) {
    companion object {
        fun fromPlayViewUniteReply(playViewUniteReply: PlayViewUniteReply): PlayData {
            val streamList =
                playViewUniteReply.vodInfo.streamListList.filter { it.dashVideoOrNull != null }
            val audioList = playViewUniteReply.vodInfo.dashAudioList
            val dolbyItem = playViewUniteReply.vodInfo.dolbyOrNull?.audioList?.firstOrNull()
            val lossLessItem =
                playViewUniteReply.vodInfo.lossLessItemOrNull?.audio.takeIf { it?.id != 0 }

            val dashVideos = streamList.map {
                DashVideo(
                    quality = it.streamInfo.quality,
                    baseUrl = it.dashVideo.baseUrl,
                    bandwidth = it.dashVideo.bandwidth,
                    codecId = it.dashVideo.codecid,
                    width = it.dashVideo.width,
                    height = it.dashVideo.height,
                    frameRate = it.dashVideo.frameRate,
                    backUrl = it.dashVideo.backupUrlList,
                    codecs = CodeType.fromCodecId(it.dashVideo.codecid).str
                )
            }
            val dashAudios = audioList.map {
                DashAudio(
                    baseUrl = it.baseUrl,
                    bandwidth = it.bandwidth,
                    codecId = it.id,
                    backUrl = it.backupUrlList
                )
            }
            val dolby = dolbyItem?.let {
                DashAudio(
                    baseUrl = it.baseUrl,
                    bandwidth = it.bandwidth,
                    codecId = it.id,
                    backUrl = it.backupUrlList
                )
            }
            val flac = lossLessItem?.let {
                DashAudio(
                    baseUrl = it.baseUrl,
                    bandwidth = it.bandwidth,
                    codecId = it.id,
                    backUrl = it.backupUrlList
                )
            }

            val codecs = playViewUniteReply.vodInfo.streamListList.associate {
                it.streamInfo.quality to listOf(CodeType.fromCodecId(it.dashVideo.codecid).str)
            }

            return PlayData(
                dashVideos = dashVideos,
                dashAudios = dashAudios,
                dolby = dolby,
                flac = flac,
                codec = codecs,
                needPay = false,
                loudness = playViewUniteReply.vodInfo.takeIf { it.hasVolume() }?.volume?.let {
                    TrackLoudness(it.measuredI, it.measuredTp, it.targetI, it.targetTp,
                        it.measuredLra, it.measuredThreshold, it.targetOffset).takeIf { data -> data.gainDb != null }
                },
                timeLength = playViewUniteReply.vodInfo.timelength
            )
        }

        fun fromPgcPlayViewReply(pgcPlayViewReply: bilibili.pgc.gateway.player.v2.PlayViewReply): PlayData {
            val streamList =
                pgcPlayViewReply.videoInfo.streamListList.filter { it.dashVideoOrNull != null }
            val audioList = pgcPlayViewReply.videoInfo.dashAudioList
            val dolbyItem = pgcPlayViewReply.videoInfo.dolbyOrNull?.audio
            val codecs = pgcPlayViewReply.videoInfo.streamListList.associate {
                it.info.quality to listOf(CodeType.fromCodecId(it.dashVideo.codecid).str)
            }
            val needPay = pgcPlayViewReply.business.isPreview

            val dashVideos = streamList.map {
                DashVideo(
                    quality = it.info.quality,
                    baseUrl = it.dashVideo.baseUrl,
                    bandwidth = it.dashVideo.bandwidth,
                    codecId = it.dashVideo.codecid,
                    width = it.dashVideo.width,
                    height = it.dashVideo.height,
                    frameRate = it.dashVideo.frameRate,
                    backUrl = it.dashVideo.backupUrlList,
                    codecs = CodeType.fromCodecId(it.dashVideo.codecid).str
                )
            }
            val dashAudios = audioList.map {
                DashAudio(
                    baseUrl = it.baseUrl,
                    bandwidth = it.bandwidth,
                    codecId = it.id,
                    backUrl = it.backupUrlList
                )
            }
            val dolby = dolbyItem?.let {
                DashAudio(
                    baseUrl = it.baseUrl,
                    bandwidth = it.bandwidth,
                    codecId = it.codecid,
                    backUrl = it.backupUrlList
                )
            }

            return PlayData(
                dashVideos = dashVideos,
                dashAudios = dashAudios,
                dolby = dolby,
                flac = null,
                codec = codecs,
                needPay = needPay,
                timeLength = pgcPlayViewReply.videoInfo.timelength
            )
        }

        fun fromPlayUrlV2Data(playUrlV2Data: dev.aaa1115910.biliapi.http.entity.video.PlayUrlV2Data): PlayData {
            return fromPlayUrlData(playUrlV2Data.videoInfo)
        }

        fun fromPlayUrlData(playUrlData: dev.aaa1115910.biliapi.http.entity.video.PlayUrlData): PlayData {
            val videos = playUrlData.dash?.video ?: emptyList()
            val audios = playUrlData.dash?.audio
            val dolbyItem = playUrlData.dash?.dolby?.audio?.firstOrNull()
            val flacItem = playUrlData.dash?.flac?.audio
            val codec = playUrlData.supportFormats.codecMap()
            val needPay = playUrlData.isPreview == 1
            val timeLength = playUrlData.timeLength
                .takeIf { it > 0 }
                ?.toLong()
                ?: ((playUrlData.dash?.duration ?: 0) * 1000L)

            val dashVideos = videos.map {
                DashVideo(
                    quality = it.id,
                    baseUrl = it.baseUrl,
                    bandwidth = it.bandwidth,
                    codecId = it.codecId,
                    width = it.width,
                    height = it.height,
                    frameRate = it.frameRate,
                    backUrl = it.backupUrl,
                    codecs = it.codecs,
                    mimeType = it.mimeType,
                    initRange = it.segmentBase.initialization.takeIf { range -> range.isNotBlank() },
                    indexRange = it.segmentBase.indexRange.takeIf { range -> range.isNotBlank() }
                )
            }.ifEmpty {
                progressiveVideos(
                    durl = playUrlData.durl,
                    quality = playUrlData.quality,
                    videoCodecId = playUrlData.videoCodecId,
                    supportFormats = playUrlData.supportFormats
                )
            }
            val dashAudios = audios?.map {
                DashAudio(
                    baseUrl = it.baseUrl,
                    bandwidth = it.bandwidth,
                    codecId = it.id,
                    backUrl = it.backupUrl,
                    mimeType = it.mimeType,
                    codecs = it.codecs,
                    initRange = it.segmentBase.initialization.takeIf { range -> range.isNotBlank() },
                    indexRange = it.segmentBase.indexRange.takeIf { range -> range.isNotBlank() }
                )
            } ?: emptyList()
            val dolby = dolbyItem?.let {
                DashAudio(
                    baseUrl = it.baseUrl,
                    bandwidth = it.bandwidth,
                    codecId = it.id,
                    backUrl = it.backupUrl,
                    mimeType = it.mimeType,
                    codecs = it.codecs,
                    initRange = it.segmentBase.initialization.takeIf { range -> range.isNotBlank() },
                    indexRange = it.segmentBase.indexRange.takeIf { range -> range.isNotBlank() }
                )
            }
            val flac = flacItem?.let {
                DashAudio(
                    baseUrl = it.baseUrl,
                    bandwidth = it.bandwidth,
                    codecId = it.id,
                    backUrl = it.backupUrl,
                    mimeType = it.mimeType,
                    codecs = it.codecs,
                    initRange = it.segmentBase.initialization.takeIf { range -> range.isNotBlank() },
                    indexRange = it.segmentBase.indexRange.takeIf { range -> range.isNotBlank() }
                )
            }

            return PlayData(
                dashVideos = dashVideos,
                dashAudios = dashAudios,
                dolby = dolby,
                flac = flac,
                codec = codec,
                needPay = needPay,
                loudness = TrackLoudness.fromJson(playUrlData.volume),
                clipInfoList = playUrlData.clipInfoList,
                timeLength = timeLength
            )
        }

        fun fromPlayUrlData(playUrlData: dev.aaa1115910.biliapi.http.entity.proxy.ProxyWebPlayUrlData): PlayData {
            val videos = playUrlData.dash?.video ?: emptyList()
            val audios = playUrlData.dash?.audio
            val dolbyItem = playUrlData.dash?.dolby?.audio?.firstOrNull()
            val flacItem = playUrlData.dash?.flac?.audio
            val codec = playUrlData.supportFormats.codecMap()
            val needPay = playUrlData.isPreview == 1

            val dashVideos = videos.map {
                DashVideo(
                    quality = it.id,
                    baseUrl = it.baseUrl,
                    bandwidth = it.bandwidth,
                    codecId = it.id,
                    width = it.width,
                    height = it.height,
                    frameRate = it.frameRate,
                    backUrl = it.backupUrl,
                    codecs = it.codecs,
                    mimeType = it.mimeType,
                    initRange = it.segmentBase.initialization.takeIf { range -> range.isNotBlank() },
                    indexRange = it.segmentBase.indexRange.takeIf { range -> range.isNotBlank() }
                )
            }.ifEmpty {
                progressiveVideos(
                    durl = playUrlData.durl,
                    quality = playUrlData.quality,
                    videoCodecId = playUrlData.videoCodecId,
                    supportFormats = playUrlData.supportFormats
                )
            }
            val dashAudios = audios?.map {
                DashAudio(
                    baseUrl = it.baseUrl,
                    bandwidth = it.bandwidth,
                    codecId = it.id,
                    backUrl = it.backupUrl,
                    mimeType = it.mimeType,
                    codecs = it.codecs,
                    initRange = it.segmentBase.initialization.takeIf { range -> range.isNotBlank() },
                    indexRange = it.segmentBase.indexRange.takeIf { range -> range.isNotBlank() }
                )
            } ?: emptyList()
            val dolby = dolbyItem?.let {
                DashAudio(
                    baseUrl = it.baseUrl,
                    bandwidth = it.bandwidth,
                    codecId = it.id,
                    backUrl = it.backupUrl,
                    mimeType = it.mimeType,
                    codecs = it.codecs,
                    initRange = it.segmentBase.initialization.takeIf { range -> range.isNotBlank() },
                    indexRange = it.segmentBase.indexRange.takeIf { range -> range.isNotBlank() }
                )
            }
            val flac = flacItem?.let {
                DashAudio(
                    baseUrl = it.baseUrl,
                    bandwidth = it.bandwidth,
                    codecId = it.id,
                    backUrl = it.backupUrl,
                    mimeType = it.mimeType,
                    codecs = it.codecs,
                    initRange = it.segmentBase.initialization.takeIf { range -> range.isNotBlank() },
                    indexRange = it.segmentBase.indexRange.takeIf { range -> range.isNotBlank() }
                )
            }

            return PlayData(
                dashVideos = dashVideos,
                dashAudios = dashAudios,
                dolby = dolby,
                flac = flac,
                codec = codec,
                needPay = needPay,
                loudness = TrackLoudness.fromJson(playUrlData.volume),
                clipInfoList = playUrlData.clipInfoList,
                timeLength = playUrlData.timeLength.toLong()
            )
        }

        fun fromPlayUrlData(playUrlData: dev.aaa1115910.biliapi.http.entity.proxy.ProxyAppPlayUrlData): PlayData {
            val videos = playUrlData.dash?.video ?: emptyList()
            val audios = playUrlData.dash?.audio
            val dolbyItem = playUrlData.dash?.dolby?.audio?.firstOrNull()
            val flacItem = playUrlData.dash?.flac?.audio
            val codec = playUrlData.supportFormats.codecMap()
            val needPay = playUrlData.isPreview == 1

            val dashVideos = videos.map {
                DashVideo(
                    quality = it.id,
                    baseUrl = it.baseUrl,
                    bandwidth = it.bandwidth,
                    codecId = it.id,
                    width = it.width,
                    height = it.height,
                    frameRate = it.frameRate,
                    backUrl = it.backupUrl,
                    codecs = it.codecs,
                    mimeType = it.mimeType,
                    initRange = it.segmentBase.initialization.takeIf { range -> range.isNotBlank() },
                    indexRange = it.segmentBase.indexRange.takeIf { range -> range.isNotBlank() }
                )
            }.ifEmpty {
                progressiveVideos(
                    durl = playUrlData.durl,
                    quality = playUrlData.quality,
                    videoCodecId = playUrlData.videoCodecId,
                    supportFormats = playUrlData.supportFormats
                )
            }
            val dashAudios = audios?.map {
                DashAudio(
                    baseUrl = it.baseUrl,
                    bandwidth = it.bandwidth,
                    codecId = it.id,
                    backUrl = it.backupUrl,
                    mimeType = it.mimeType,
                    codecs = it.codecs,
                    initRange = it.segmentBase.initialization.takeIf { range -> range.isNotBlank() },
                    indexRange = it.segmentBase.indexRange.takeIf { range -> range.isNotBlank() }
                )
            } ?: emptyList()
            val dolby = dolbyItem?.let {
                DashAudio(
                    baseUrl = it.baseUrl,
                    bandwidth = it.bandwidth,
                    codecId = it.id,
                    backUrl = it.backupUrl,
                    mimeType = it.mimeType,
                    codecs = it.codecs,
                    initRange = it.segmentBase.initialization.takeIf { range -> range.isNotBlank() },
                    indexRange = it.segmentBase.indexRange.takeIf { range -> range.isNotBlank() }
                )
            }
            val flac = flacItem?.let {
                DashAudio(
                    baseUrl = it.baseUrl,
                    bandwidth = it.bandwidth,
                    codecId = it.id,
                    backUrl = it.backupUrl,
                    mimeType = it.mimeType,
                    codecs = it.codecs,
                    initRange = it.segmentBase.initialization.takeIf { range -> range.isNotBlank() },
                    indexRange = it.segmentBase.indexRange.takeIf { range -> range.isNotBlank() }
                )
            }

            return PlayData(
                dashVideos = dashVideos,
                dashAudios = dashAudios,
                dolby = dolby,
                flac = flac,
                codec = codec,
                needPay = needPay,
                loudness = TrackLoudness.fromJson(playUrlData.volume),
                clipInfoList = playUrlData.clipInfoList,
                timeLength = playUrlData.timeLength.toLong()
            )
        }

        private fun List<SupportFormat>.codecMap() = mapNotNull { format ->
            format.codecs?.filter { it.isNotBlank() }?.takeIf { it.isNotEmpty() }?.let { format.quality to it }
        }.toMap()

        private fun progressiveVideos(
            durl: List<Durl>,
            quality: Int,
            videoCodecId: Int,
            supportFormats: List<SupportFormat>
        ): List<DashVideo> {
            val firstSegment = durl.firstOrNull() ?: return emptyList()
            val urls = (listOf(firstSegment.url) + firstSegment.backupUrl)
                .filter { it.isNotBlank() }
                .distinct()
            val baseUrl = urls.firstOrNull() ?: return emptyList()
            val resolvedQuality = quality.takeIf { it > 0 }
                ?: supportFormats.firstOrNull()?.quality
                ?: 16
            val codecs = supportFormats
                .firstOrNull { it.quality == resolvedQuality }
                ?.codecs
                ?.firstOrNull { it.isNotBlank() }
                ?: CodeType.fromCodecId(videoCodecId).str.takeUnless { it == "none" }
                ?: CodeType.Code264.str

            return listOf(
                DashVideo(
                    quality = resolvedQuality,
                    baseUrl = baseUrl,
                    bandwidth = 0,
                    codecId = videoCodecId.takeIf { it > 0 } ?: CodeType.Code264.codecId,
                    width = 0,
                    height = 0,
                    frameRate = "",
                    backUrl = urls.drop(1),
                    codecs = codecs,
                    isMuxed = true
                )
            )
        }
    }

    fun playableVideoTracks(): List<DashVideo> =
        dashVideos.filter { it.baseUrl.isNotBlank() && it.quality > 0 }

    fun playableAudioCount(): Int =
        (dashAudios + listOfNotNull(dolby, flac)).count { it.baseUrl.isNotBlank() }

    fun hasMuxedVideo(): Boolean = playableVideoTracks().any { it.isMuxed }

    // 接口可能只返回视频或音频轨道，两者都可独立播放。
    fun hasPlayableVodStreams(): Boolean =
        playableVideoTracks().isNotEmpty() || playableAudioCount() > 0

    operator fun plus(other: PlayData): PlayData {
        return PlayData(
            dashVideos = (dashVideos + other.dashVideos)
                .distinctBy { "${it.codecId}_${it.quality}" }
                .sortedByDescending { it.quality },
            dashAudios = (dashAudios + other.dashAudios)
                .distinctBy { it.codecId }
                .sortedByDescending { it.codecId },
            dolby = dolby ?: other.dolby,
            flac = flac ?: other.flac,
            codec = codec.map {
                it.key to (it.value + other.codec[it.key].orEmpty())
                    .distinct()
                    .filter { it != "none" }
            }.toMap(),
            needPay = needPay || other.needPay,
            loudness = loudness ?: other.loudness,
            clipInfoList = clipInfoList + other.clipInfoList,
            timeLength = maxOf(timeLength, other.timeLength)
        )
    }
}

/**
 * @param quality 视频分辨率
 * @param baseUrl 主线流
 * @param bandwidth 码率
 * @param codecId 编码ID
 * @param width 视频宽度
 * @param height 视频高度
 * @param frameRate 帧率
 * @param backUrl 备用流
 * @param codecs 编码格式 仅 Web 接口有该值
 * @param isMuxed 该地址是否已内嵌音视频（旧式 durl MP4/FLV）
 */
data class DashVideo(
    val quality: Int,
    val baseUrl: String,
    val bandwidth: Int,
    val codecId: Int,
    val width: Int,
    val height: Int,
    val frameRate: String,
    val backUrl: List<String>,
    val codecs: String? = null,
    val isMuxed: Boolean = false,
    /** DASH `mimeType`（HTTP 接口提供；gRPC 接口没有，留空） */
    val mimeType: String? = null,
    /** `SegmentBase/Initialization@range`，如 "0-1017"；接口未提供时为 null */
    val initRange: String? = null,
    /** `SegmentBase@indexRange`（sidx 字节范围），如 "1018-1613"；接口未提供时为 null */
    val indexRange: String? = null
)

/**
 * @param baseUrl 主线流
 * @param bandwidth 码率
 * @param codecId 编码ID
 * @param backUrl 备用流
 */
data class DashAudio(
    val baseUrl: String,
    val bandwidth: Int,
    val codecId: Int,
    val backUrl: List<String>,
    /** DASH `mimeType`（HTTP 接口提供；gRPC 接口没有，留空） */
    val mimeType: String? = null,
    /** DASH `codecs`，如 "mp4a.40.2"（HTTP 接口提供） */
    val codecs: String? = null,
    /** `SegmentBase/Initialization@range`；接口未提供时为 null */
    val initRange: String? = null,
    /** `SegmentBase@indexRange`（sidx 字节范围）；接口未提供时为 null */
    val indexRange: String? = null
)

class PlayDataUnavailableException : IllegalStateException {
    constructor(message: String) : super(message)
    constructor(message: String, cause: Throwable?) : super(message, cause)
}

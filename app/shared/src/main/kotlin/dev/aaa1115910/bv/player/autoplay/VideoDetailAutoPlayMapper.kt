package dev.aaa1115910.bv.player.autoplay

import dev.aaa1115910.biliapi.entity.video.Dimension
import dev.aaa1115910.biliapi.entity.video.VideoPage
import dev.aaa1115910.biliapi.entity.video.VideoDetail
import dev.aaa1115910.bv.entity.carddata.VideoCardData
import dev.aaa1115910.bv.player.entity.VideoListInteractiveNode
import dev.aaa1115910.bv.player.entity.VideoListItem
import dev.aaa1115910.bv.player.entity.VideoListPart
import dev.aaa1115910.bv.player.entity.VideoListUgcEpisode
import dev.aaa1115910.bv.player.entity.VideoListUgcEpisodeTitle
import dev.aaa1115910.bv.repository.InteractivePlaybackContext
import dev.aaa1115910.bv.util.formatPubTimeString

internal fun VideoDetail.toRelatedVideoCardDataList(): List<VideoCardData> {
    return relatedVideos.map {
        VideoCardData(
            avid = it.aid,
            title = it.title,
            cover = it.cover,
            upName = it.author?.name ?: "",
            time = it.duration * 1000L,
            play = it.view,
            danmaku = it.danmaku,
            jumpToSeason = it.jumpToSeason,
            epId = it.epid,
            pubTime = it.pubTime,
            upId = it.author?.mid ?: 0L,
            upFace = it.author?.face ?: "",
            isChargingArc = it.isChargingArchive,
            badgeText = it.chargingArchiveBadge
        )
    }
}

internal fun VideoDetail.toInteractivePlaybackContextOrNull(): InteractivePlaybackContext? {
    val graphVersion = interactiveGraphVersion
    if (!isInteractive || bvid.isBlank() || graphVersion == null) return null
    return InteractivePlaybackContext(
        bvid = bvid,
        graphVersion = graphVersion,
    )
}

/** Normalize incomplete season data once, before the detail panel and queue diverge. */
internal fun VideoDetail.withPlayableUgcPages(): VideoDetail {
    if (isInteractive || interactiveNodes.isNotEmpty() || redirectToEp) return this
    val parts = pages.filter { it.cid > 0 }.distinctBy { it.cid }
    val sections = ugcSeason?.sections.orEmpty().mapNotNull { section ->
        val episodes = section.episodes.mapNotNull episodeLoop@{ episode ->
            if (episode.aid <= 0) return@episodeLoop null
            val episodePages = episode.pages.filter { it.cid > 0 }.distinctBy { it.cid }
                .ifEmpty { if (episode.aid == aid) parts else emptyList() }
                .ifEmpty {
                    if (episode.cid <= 0) return@episodeLoop null
                    listOf(VideoPage(episode.cid, 1, episode.title, episode.duration,
                        episode.dimension ?: Dimension(0, 0)))
                }
            val firstCid = episode.cid.takeIf { id -> episodePages.any { it.cid == id } }
                ?: episodePages.first().cid
            episode.copy(cid = firstCid, pages = episodePages)
        }
        if (episodes.isEmpty()) null else section.copy(episodes = episodes)
    }
    val ownPages = sections.flatMap { it.episodes }.filter { it.aid == aid }.flatMap { it.pages }
    val playable = parts.ifEmpty { ownPages.distinctBy { it.cid } }.ifEmpty {
        if (cid > 0) listOf(VideoPage(cid, 1, title, 0, Dimension(0, 0))) else emptyList()
    }
    val season = ugcSeason?.takeIf { ownPages.any { page -> playable.any { it.cid == page.cid } } }
    return copy(pages = playable, ugcSeason = season?.copy(sections = sections))
}

fun VideoDetail.ugcPlaybackPage(requestedCid: Long): VideoPage? =
    pages.firstOrNull { it.cid > 0 && it.cid == requestedCid } ?: pages.firstOrNull { it.cid > 0 }

internal fun VideoDetail.toVideoListForTargetCid(targetCid: Long = cid): List<VideoListItem> {
    if (interactiveNodes.isNotEmpty()) {
        return interactiveNodes.mapIndexed { index, node ->
            VideoListInteractiveNode(
                aid = aid,
                cid = node.cid,
                title = title,
                partTitle = node.title,
                index = index,
                nodeId = node.nodeId,
                edgeId = node.edgeId,
                startPos = node.startPos,
                isCurrent = node.isCurrent,
            )
        }
    }

    val target = ugcPlaybackPage(targetCid) ?: return emptyList()
    val sectionIndex = ugcSeason?.sections?.indexOfFirst { section ->
        section.episodes.any { episode ->
            episode.aid == aid && episode.pages.any { it.cid == target.cid }
        }
    } ?: -1
    if (sectionIndex >= 0) return buildUgcSeasonVideoList(sectionIndex)

    return pages.mapIndexed { index, videoPage ->
        VideoListPart(
            aid = aid,
            cid = videoPage.cid,
            title = title,
            partTitle = videoPage.title,
            index = index,
            duration = videoPage.duration,
        )
    }
}

internal fun VideoDetail.toPreparedAutoPlayTransitionContext(
    targetCid: Long,
    preferredPartTitle: String? = null,
): PreparedAutoPlayTransitionContext? {
    val targetPage = ugcPlaybackPage(targetCid) ?: return null

    return PreparedAutoPlayTransitionContext(
        aid = aid,
        cid = targetPage.cid,
        epid = null,
        seasonId = null,
        title = title,
        partTitle = preferredPartTitle ?: targetPage.title,
        cover = cover,
        isVerticalVideo = targetPage.dimension.isVertical,
        playerIconIdle = playerIcon?.idle ?: "",
        playerIconMoving = playerIcon?.moving ?: "",
        play = stat.view,
        danmaku = stat.danmaku,
        like = stat.like,
        coin = stat.coin,
        favorite = stat.favorite,
        upName = author.name,
        upId = author.mid,
        upFace = author.face,
        pubTime = publishDate.formatPubTimeString(),
        availableVideoList = toVideoListForTargetCid(targetPage.cid),
        relatedVideos = toRelatedVideoCardDataList(),
        interactivePlaybackContext = toInteractivePlaybackContextOrNull(),
    )
}

internal fun VideoDetail.buildUgcSeasonVideoList(sectionIndex: Int): List<VideoListItem> {
    val section = ugcSeason?.sections?.getOrNull(sectionIndex) ?: return emptyList()
    val result = mutableListOf<VideoListItem>()

    section.episodes.forEachIndexed { episodeIndex, episode ->
        if (episode.pages.isEmpty()) return@forEachIndexed
        if (episode.pages.size == 1) {
            episode.pages.forEach { page ->
                result.add(
                    VideoListUgcEpisode(
                        aid = episode.aid,
                        cid = page.cid,
                        title = episode.title,
                        partTitle = "",
                        index = episodeIndex,
                        cover = episode.cover,
                        duration = page.duration,
                        viewCount = episode.viewCount,
                        danmakuCount = episode.danmakuCount,
                    )
                )
            }
        } else {
            result.add(
                VideoListUgcEpisodeTitle(
                    title = episode.title,
                    index = episodeIndex,
                    cover = episode.cover,
                    duration = episode.duration,
                    viewCount = episode.viewCount,
                    danmakuCount = episode.danmakuCount,
                )
            )
            episode.pages.forEachIndexed { pageIndex, page ->
                result.add(
                    VideoListPart(
                        aid = episode.aid,
                        cid = page.cid,
                        title = episode.title,
                        partTitle = page.title,
                        index = pageIndex,
                        duration = page.duration,
                    )
                )
            }
        }
    }

    return result
}

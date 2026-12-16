package dev.aaa1115910.bv.offline

import dev.aaa1115910.bv.player.entity.VideoListUgcEpisode

/** Exists only for playback launched from downloads. Previewing a cached source keeps the online queue. */
class OfflinePlaybackQueue(start: OfflineVideoCacheEntry, group: List<OfflineVideoCacheEntry>) {
    val entries = group.filter { it.completed && it.groupKey == start.groupKey && it.aid > 0 && it.cid > 0 }
        .distinctBy { it.aid to it.cid }

    fun entry(aid: Long, cid: Long) = entries.firstOrNull { it.aid == aid && it.cid == cid }

    fun playlist(cover: (OfflineVideoCacheEntry) -> String?) = entries.mapIndexed { index, entry ->
        VideoListUgcEpisode(
            aid = entry.aid,
            cid = entry.cid,
            title = entry.title.ifBlank { entry.displayTitle },
            partTitle = entry.displayTitle,
            index = index,
            cover = cover(entry),
            duration = (entry.durationMs / 1000L).coerceIn(0, Int.MAX_VALUE.toLong()).toInt(),
            danmakuCount = entry.danmakuCount
        )
    }
}

/** An unavailable local file ends this attempt, including when it disappears during a switch. */
internal inline fun <T> resolveOfflineSource(
    queue: OfflinePlaybackQueue?,
    preferCache: Boolean,
    read: () -> T?,
    play: (T) -> Boolean,
    unavailable: () -> Unit
): Boolean? {
    if (queue == null && !preferCache) return null
    val source = read()
    if (source != null) return play(source)
    unavailable()
    return false
}

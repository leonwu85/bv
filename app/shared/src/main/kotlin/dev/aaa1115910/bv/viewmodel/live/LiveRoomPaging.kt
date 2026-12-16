package dev.aaa1115910.bv.viewmodel.live

import dev.aaa1115910.biliapi.entity.live.LiveRoomItem

/** Builds a new cached page off the UI thread without modifying earlier area snapshots. */
internal fun mergeLiveRoomPage(
    previous: List<LiveRoomItem>,
    incoming: List<LiveRoomItem>,
    refresh: Boolean,
): List<LiveRoomItem> {
    if (refresh) return incoming.distinctBy { it.roomId }
    val knownIds = previous.mapTo(HashSet()) { it.roomId }
    val newRooms = incoming.filter { knownIds.add(it.roomId) }
    return if (newRooms.isEmpty()) previous else previous + newRooms
}

internal fun List<LiveRoomItem>.visibleRooms(blocked: Set<Long>): List<LiveRoomItem> =
    if (blocked.isEmpty()) this else filterNot { it.uid > 0 && it.uid in blocked }

internal data class LiveRoomPage(val rooms: List<LiveRoomItem>, val hasMore: Boolean)

internal data class LiveRoomBatch(
    val rooms: List<LiveRoomItem>,
    val nextPage: Int,
    val hasMore: Boolean,
    val needsManualLoad: Boolean
)

/** Preserve the server cursor even when every new card is hidden or duplicated. */
internal suspend fun loadVisibleLiveRooms(
    previous: List<LiveRoomItem>,
    startPage: Int,
    blocked: () -> Set<Long>,
    fetch: suspend (Int) -> LiveRoomPage
): LiveRoomBatch {
    var rooms = previous
    var page = startPage
    repeat(3) {
        val response = fetch(page)
        val before = rooms.size
        rooms = mergeLiveRoomPage(rooms, response.rooms, refresh = before == 0)
        val hidden = blocked()
        val added = rooms.subList(before, rooms.size).any { it.uid <= 0 || it.uid !in hidden }
        if (response.hasMore) page++
        if (added || !response.hasMore) return LiveRoomBatch(rooms, page, response.hasMore, false)
    }
    return LiveRoomBatch(rooms, page, hasMore = true, needsManualLoad = true)
}

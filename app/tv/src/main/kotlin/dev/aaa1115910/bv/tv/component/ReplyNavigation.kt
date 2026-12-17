package dev.aaa1115910.bv.tv.component

import dev.aaa1115910.bv.component.ReplyRow

/** A missing deep link belongs on the original comment, never an unrelated reply. */
internal fun initialReplyFocus(
    rootId: Long,
    rows: List<ReplyRow>,
    targetId: Long?,
    locateRoot: Boolean
): Long = when {
    locateRoot -> rootId
    targetId != null -> rows.firstOrNull { it.comment.rpid == targetId }?.comment?.rpid ?: rootId
    else -> rows.firstOrNull()?.comment?.rpid ?: rootId
}

/** Finish reading the focused card before attempting to move, even at the list boundaries. */
internal fun replyScrollStep(
    down: Boolean,
    top: Int,
    bottom: Int,
    viewportStart: Int,
    viewportEnd: Int
): Int {
    val step = ((viewportEnd - viewportStart) * 3 / 4).coerceAtLeast(1)
    return if (down) (bottom - viewportEnd).coerceIn(0, step)
    else (top - viewportStart).coerceIn(-step, 0)
}

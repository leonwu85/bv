package dev.aaa1115910.bv.component

import dev.aaa1115910.biliapi.entity.reply.Comment

data class ReplyRow(
    val comment: Comment,
    val depth: Int,
    val continues: Boolean = false,
    val continuesOuter: Boolean = false,
    val hasChildren: Boolean = false
) {
    // Extra levels share the second gutter, while depth still records the actual hierarchy.
    val level: Int get() = depth.coerceAtMost(2)
}

/** Build from the visible page snapshot only. Missing parents may arrive on a later page. */
fun replyRows(visible: List<Comment>, rootId: Long?, tree: Boolean): List<ReplyRow> {
    val unique = visible.filter { it.rpid != rootId }.distinctBy { it.rpid }
    if (!tree) return unique.map { ReplyRow(it, 0) }
    val ids = unique.mapTo(hashSetOf()) { it.rpid }
    val children = unique.groupBy { it.parent }
    val seen = hashSetOf<Long>()
    val result = ArrayList<ReplyRow>(unique.size)
    val stack = ArrayDeque<ReplyRow>()
    fun visit(start: Comment) {
        if (start.rpid in seen) return
        stack.addLast(ReplyRow(start, 0))
        while (stack.isNotEmpty()) {
            val row = stack.removeLast()
            if (!seen.add(row.comment.rpid)) continue
            result.add(row)
            children[row.comment.rpid].orEmpty().asReversed().forEach {
                stack.addLast(ReplyRow(it, row.depth + 1))
            }
        }
    }
    unique.filter { it.parent !in ids }.forEach(::visit)
    // The first server entry of each remaining cycle becomes its root.
    unique.forEach(::visit)
    // Walk backwards to find later siblings, even when several descendants lie between them.
    // Store only the two visible guides so a long chain remains linear in memory and time.
    var nextLevel = 0
    var outerSibling = false
    for (index in result.indices.reversed()) {
        val row = result[index]
        val level = row.level
        result[index] = row.copy(
            continues = when (level) {
                1 -> outerSibling
                2 -> nextLevel == 2
                else -> false
            },
            continuesOuter = level == 2 && outerSibling,
            hasChildren = nextLevel > level
        )
        if (level < 2) outerSibling = level == 1
        nextLevel = level
    }
    return result
}

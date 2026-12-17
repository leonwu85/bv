package dev.aaa1115910.bv.component

import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import dev.aaa1115910.biliapi.entity.reply.CommentSort

val CommentSort.replyLabel: String
    get() = if (this == CommentSort.Time) "时间" else "热度"

fun CommentSort.nextReplySort() = if (this == CommentSort.Hot) CommentSort.Time else CommentSort.Hot

fun formatReplyLikes(count: Long): String = when {
    count >= 100_000_000 -> "${count / 100_000_000}亿"
    count >= 10_000 -> "${count / 10_000}万"
    else -> count.toString()
}

/** Each cell paints its own part of the thread so scrolling never depends on an offscreen parent. */
fun Modifier.replyBranch(row: ReplyRow, color: Color, tv: Boolean = false): Modifier {
    val step = if (tv) 22.dp else 25.dp
    val gap = if (tv) 6.dp else 0.dp
    return drawWithContent {
        drawContent()
        val direction = if (layoutDirection == LayoutDirection.Ltr) 1f else -1f
        fun position(x: Float) = if (direction > 0) x else size.width - x
        val first = if (tv) 10.dp.toPx() else 27.dp.toPx()
        val parent = position(first + (row.level - 1) * step.toPx())
        val y = if (tv) 30.dp.toPx() else 23.dp.toPx()
        val line = 1.5.dp.toPx()
        if (row.continuesOuter) {
            val x = position(first)
            drawLine(color, Offset(x, 0f), Offset(x, size.height), line)
        }
        if (row.level > 0) {
            val bend = 7.dp.toPx()
            val branch = Path().apply {
                moveTo(parent, 0f)
                lineTo(parent, y - bend)
                quadraticTo(parent, y, parent + direction * bend, y)
                lineTo(parent + direction * 9.dp.toPx(), y)
            }
            drawPath(branch, color, style = Stroke(line, cap = StrokeCap.Round))
            if (row.continues) drawLine(color, Offset(parent, y - bend), Offset(parent, size.height), line)
        }
        if (row.hasChildren) {
            val x = position(first + row.level * step.toPx())
            val start = if (tv) size.height - 4.dp.toPx() else y + 19.dp.toPx()
            drawLine(color, Offset(x, start), Offset(x, size.height), line, StrokeCap.Round)
        }
    }.padding(start = step * row.level, top = gap)
}

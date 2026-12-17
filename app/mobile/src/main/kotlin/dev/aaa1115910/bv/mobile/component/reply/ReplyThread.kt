package dev.aaa1115910.bv.mobile.component.reply

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.rounded.AccountTree
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Reorder
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.origeek.imageViewer.previewer.ImagePreviewerState
import dev.aaa1115910.biliapi.entity.Picture
import dev.aaa1115910.biliapi.entity.reply.Comment
import dev.aaa1115910.biliapi.entity.reply.CommentSort
import dev.aaa1115910.bv.component.ReplyRow
import dev.aaa1115910.bv.component.nextReplySort
import dev.aaa1115910.bv.component.replyBranch
import dev.aaa1115910.bv.component.replyLabel

internal fun LazyListScope.replyThread(
    root: Comment?,
    rows: List<ReplyRow>,
    count: Int,
    tree: Boolean,
    sort: CommentSort,
    onToggle: () -> Unit,
    onSort: (CommentSort) -> Unit,
    onRefresh: () -> Unit,
    previewer: ImagePreviewerState,
    onPreview: (List<Picture>, () -> Unit) -> Unit,
    onReply: (Comment, Long) -> Unit
) {
    if (root != null) item(key = "root-${root.rpid}") {
        CommentItem(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                .clip(RoundedCornerShape(16.dp)),
            comment = root,
            previewerState = previewer,
            onShowPreviewer = onPreview,
            showReplies = false,
            original = true,
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            onReply = { onReply(it, it.rpid) }
        )
    }
    stickyHeader(key = "reply-actions") {
        ReplyHeader(count, tree, sort, onToggle, onSort, onRefresh)
    }
    itemsIndexed(rows, key = { _, row -> row.comment.rpid }) { index, row ->
        val colors = MaterialTheme.colorScheme
        val last = rows.getOrNull(index + 1)?.level.let { it == null || it == 0 }
        val grouped = tree && (row.hasChildren || row.level > 0)
        val top = if (row.level == 0) 16.dp else 0.dp
        val bottom = if (last) 16.dp else 0.dp
        val groupShape = RoundedCornerShape(top, top, bottom, bottom)
        val background = if (grouped) colors.surfaceContainerLow else colors.surface
        Column(
            Modifier.fillMaxWidth().background(colors.surface)
                .padding(start = 12.dp, end = 12.dp, bottom = if (tree && last) 10.dp else 0.dp)
                .clip(groupShape).background(background)
                .then(if (grouped) Modifier.replyBranch(row, colors.primary.copy(alpha = 0.44f)) else Modifier)
        ) {
            CommentItem(
                comment = row.comment,
                previewerState = previewer,
                onShowPreviewer = onPreview,
                showReplies = false,
                inThread = grouped,
                containerColor = background,
                onReply = { onReply(it, root?.rpid ?: it.rpid) }
            )
            if (!tree || !last && !row.hasChildren) {
                HorizontalDivider(
                    Modifier.padding(start = if (grouped) 54.dp else 60.dp, end = 12.dp),
                    color = colors.outlineVariant.copy(alpha = 0.45f)
                )
            }
        }
    }
}

@Composable
private fun ReplyHeader(
    count: Int,
    tree: Boolean,
    sort: CommentSort,
    onToggle: () -> Unit,
    onSort: (CommentSort) -> Unit,
    onRefresh: () -> Unit
) {
    Row(
        Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface)
            .padding(start = 16.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text("回复 $count", style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        FilledTonalButton(onClick = onToggle, contentPadding = PaddingValues(horizontal = 12.dp)) {
            Icon(if (tree) Icons.Rounded.AccountTree else Icons.Rounded.Reorder, null, Modifier.size(18.dp))
            Spacer(Modifier.width(4.dp))
            Text(if (tree) "树形" else "平铺")
        }
        FilledTonalButton(onClick = { onSort(sort.nextReplySort()) }, contentPadding = PaddingValues(horizontal = 12.dp)) {
            Icon(Icons.AutoMirrored.Filled.Sort, null, Modifier.size(18.dp))
            Spacer(Modifier.width(4.dp))
            Text(sort.replyLabel)
        }
        IconButton(onClick = onRefresh) { Icon(Icons.Rounded.Refresh, "刷新回复") }
    }
}

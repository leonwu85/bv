package dev.aaa1115910.bv.tv.component

import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.foundation.shape.CircleShape
import dev.aaa1115910.bv.component.formatReplyLikes
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.SurfaceDefaults
import androidx.tv.material3.Text
import coil.compose.AsyncImage
import dev.aaa1115910.biliapi.entity.Picture
import dev.aaa1115910.biliapi.entity.reply.Comment
import dev.aaa1115910.biliapi.entity.reply.EmoteSize
import dev.aaa1115910.bv.ui.theme.BVTheme
import dev.aaa1115910.bv.util.focusedBorder
import dev.aaa1115910.bv.util.isDpadRight
import dev.aaa1115910.bv.util.isKeyDown

/**
 * 评论列表项组件
 *
 * @param comment 评论数据
 * @param modifier 修饰符
 * @param onClick 点击回调
 */
@Composable
fun CommentItem(
    comment: Comment,
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {},
    onLongClick: (() -> Unit)? = null,
    onTranslateToggle: (() -> Unit)? = null,
    isTranslating: Boolean = false
) {
    if (comment.hotspotTitle != null) {
        var opened by androidx.compose.runtime.remember(comment.rpid) { androidx.compose.runtime.mutableStateOf(false) }
        val label = listOfNotNull(comment.hotspotTitle, comment.sourceText.takeIf(String::isNotBlank),
            comment.content.joinToString("").takeIf(String::isNotBlank)).joinToString("\n")
        androidx.tv.material3.Button(onClick = { opened = true }, modifier = modifier) { Text(label) }
        if (opened) dev.aaa1115910.bv.tv.component.reply.CommentLinkDialog(
            dev.aaa1115910.biliapi.entity.reply.CommentAnchor(comment.rpid, oid = comment.oid, type = comment.type),
            onClose = { opened = false }
        )
        return
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .focusedBorder(MaterialTheme.shapes.small)
            .onPreviewKeyEvent { event ->
                if (
                    onTranslateToggle != null &&
                    event.isKeyDown() &&
                    event.isDpadRight() &&
                    (comment.canTranslate || comment.hasTranslatedContent || isTranslating)
                ) {
                    onTranslateToggle()
                    true
                } else {
                    false
                }
            },
        onClick = onClick,
        onLongClick = onLongClick,
        colors = ClickableSurfaceDefaults.colors(
            containerColor = Color.Transparent,
            focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
            pressedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
        ),
        scale = ClickableSurfaceDefaults.scale(
            focusedScale = 1f,
            pressedScale = 1f
        ),
        shape = ClickableSurfaceDefaults.shape(shape = MaterialTheme.shapes.small)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // 主评论
            CommentMainContent(
                comment = comment,
                isTranslating = isTranslating
            )

            // 回复数量提示
            if (comment.replies.isNotEmpty()) {
                Text(
                    text = "${comment.repliesCount} 条回复 >>",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White,
                    modifier = Modifier.padding(start = 4.dp)
                )
            }
        }
    }
}

/**
 * 主评论内容
 */
@Composable
private fun CommentMainContent(
    comment: Comment,
    isTranslating: Boolean
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top
    ) {
        // 用户头像
        AsyncImage(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surface),
            model = comment.member.avatar,
            contentDescription = null,
        )

        // 评论内容
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = comment.member.name,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleSmall,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                CommentLikes(comment.like, Color.White.copy(alpha = 0.72f))
            }

            // 评论内容（支持表情）
            CommentContent(
                content = comment.displayContent,
                emotes = comment.displayEmotes,
                modifier = Modifier.padding(top = 4.dp)
            )

            if (comment.pictures.isNotEmpty()) {
                CommentPictures(
                    pictures = comment.pictures,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            TranslationHint(
                comment = comment,
                isTranslating = isTranslating,
                modifier = Modifier.padding(top = 2.dp)
            )

            // 底部信息：时间和回复数
            Row(
                modifier = Modifier.padding(top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // 时间
                Text(
                    text = comment.attribution,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.5f)
                )

                // 回复数（当没有显示子评论时才显示）
                if (comment.replies.isEmpty() && comment.repliesCount > 0) {
                    Text(
                        text = "${comment.repliesCount} 回复",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.5f)
                    )
                }
            }
        }
    }
}

/**
 * 评论内容组件，支持表情显示（富文本）
 */
@Composable
fun CommentContent(
    content: List<String>,
    emotes: List<Comment.Emote>,
    modifier: Modifier = Modifier,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip,
    color: Color = Color.White,
    onOverflow: ((Boolean) -> Unit)? = null
) {
    val emoteNameList = emotes.map { it.text }
    val inlineContentMap = emotes.associateWith { emote ->
        InlineTextContent(
            Placeholder(
                width = emote.size.fontSize.sp,
                height = emote.size.fontSize.sp,
                placeholderVerticalAlign = PlaceholderVerticalAlign.TextCenter
            )
        ) {
            AsyncImage(
                model = emote.url,
                contentDescription = null
            )
        }
    }.mapKeys { it.key.text }

    Text(
        modifier = modifier,
        text = buildAnnotatedString {
            content.forEach { text ->
                if (emoteNameList.contains(text)) {
                    appendInlineContent(text)
                } else {
                    append(text)
                }
            }
        },
        inlineContent = inlineContentMap,
        style = MaterialTheme.typography.bodyMedium,
        color = color,
        onTextLayout = { onOverflow?.invoke(it.hasVisualOverflow) },
        maxLines = maxLines,
        overflow = overflow
    )
}

@Composable
internal fun TranslationHint(
    comment: Comment,
    modifier: Modifier = Modifier,
    isTranslating: Boolean = false,
    interactive: Boolean = true,
    hintColor: Color? = null
) {
    val text = when {
        isTranslating -> "翻译中..."
        interactive && comment.showTranslation -> "右键看原文"
        interactive && (comment.canTranslate || comment.hasTranslatedContent) -> "右键翻译"
        !interactive && comment.showTranslation -> "译文"
        else -> return
    }
    val useTranslationActionColor = interactive &&
        (comment.showTranslation || comment.canTranslate || comment.hasTranslatedContent)
    val color = when {
        isTranslating -> MaterialTheme.colorScheme.primary
        useTranslationActionColor -> MaterialTheme.colorScheme.primary
        else -> Color.White.copy(alpha = 0.6f)
    }
    Text(
        text = text,
        modifier = modifier,
        style = MaterialTheme.typography.bodySmall,
        color = hintColor ?: color
    )
}

@Composable
fun CommentPictures(
    pictures: List<Picture>,
    modifier: Modifier = Modifier
) {
    val imageBaseShape = MaterialTheme.shapes.small

    Box(modifier = modifier.fillMaxWidth()) {
        when {
            pictures.size == 1 -> {
                Row(modifier = Modifier.fillMaxWidth()) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(2f),
                        shape = imageBaseShape,
                        colors = SurfaceDefaults.colors(
                            containerColor = MaterialTheme.colorScheme.surface
                        )
                    ) {
                        AsyncImage(
                            modifier = Modifier.fillMaxSize(),
                            model = pictures.first().url,
                            contentDescription = null,
                            contentScale = ContentScale.Crop
                        )
                    }
                }
            }

            pictures.size == 2 -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    pictures.forEachIndexed { index, picture ->
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f),
                            shape = when (index) {
                                0 -> imageBaseShape.copy(
                                    topEnd = CornerSize(0.dp),
                                    bottomEnd = CornerSize(0.dp)
                                )

                                1 -> imageBaseShape.copy(
                                    topStart = CornerSize(0.dp),
                                    bottomStart = CornerSize(0.dp)
                                )

                                else -> RoundedCornerShape(0.dp)
                            },
                            colors = SurfaceDefaults.colors(
                                containerColor = MaterialTheme.colorScheme.surface
                            )
                        ) {
                            AsyncImage(
                                modifier = Modifier.fillMaxSize(),
                                model = picture.url,
                                contentDescription = null,
                                contentScale = ContentScale.Crop
                            )
                        }
                    }
                }
            }

            pictures.size >= 3 -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    pictures.take(3).forEachIndexed { index, picture ->
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f),
                            shape = when (index) {
                                0 -> imageBaseShape.copy(
                                    topEnd = CornerSize(0.dp),
                                    bottomEnd = CornerSize(0.dp)
                                )

                                2 -> imageBaseShape.copy(
                                    topStart = CornerSize(0.dp),
                                    bottomStart = CornerSize(0.dp)
                                )

                                else -> RoundedCornerShape(0.dp)
                            },
                            colors = SurfaceDefaults.colors(
                                containerColor = MaterialTheme.colorScheme.surface
                            )
                        ) {
                            AsyncImage(
                                modifier = Modifier.fillMaxSize(),
                                model = picture.url,
                                contentDescription = null,
                                contentScale = ContentScale.Crop
                            )
                        }
                    }
                }

                if (pictures.size > 3) {
                    Text(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .clip(
                                MaterialTheme.shapes.small.copy(
                                    topEnd = CornerSize(0.dp),
                                    bottomStart = CornerSize(0.dp)
                                )
                            )
                            .background(Color.Black.copy(alpha = 0.5f))
                            .padding(horizontal = 8.dp),
                        text = "+${pictures.size - 3}",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White
                    )
                }
            }
        }
    }
}

/** Reserve the same count column for every author, including short names and nested replies. */
@Composable
internal fun CommentLikes(count: Long, color: Color) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = androidx.compose.material.icons.Icons.Rounded.ThumbUp,
            contentDescription = "赞",
            modifier = Modifier.size(13.dp),
            tint = color
        )
        Text(
            text = formatReplyLikes(count),
            modifier = Modifier.widthIn(min = 38.dp),
            style = MaterialTheme.typography.bodySmall,
            maxLines = 1,
            color = color
        )
    }
}

@Preview(uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun CommentItemPreview() {
    BVTheme {
        CommentItem(
            comment = Comment(
                rpid = 123456,
                mid = 789,
                oid = 12345,
                type = 1,
                parent = 0,
                content = listOf("这是一条测试评论", "[2333]", "后面还有内容"),
                member = Comment.Member(
                    mid = 789,
                    avatar = "",
                    name = "测试用户"
                ),
                timeDesc = "2小时前",
                emotes = listOf(
                    Comment.Emote(
                        text = "[2333]",
                        url = "https://i0.hdslb.com/bfs/emote/4352e2396c13e4150786d48e464d517174845b9c.png",
                        size = EmoteSize.Small
                    )
                ),
                pictures = emptyList(),
                replies = emptyList(),
                repliesCount = 5,
                like = 12345L
            )
        )
    }
}

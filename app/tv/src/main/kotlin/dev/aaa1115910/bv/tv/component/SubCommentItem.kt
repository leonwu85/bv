package dev.aaa1115910.bv.tv.component

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.tv.material3.*
import coil.compose.AsyncImage
import dev.aaa1115910.biliapi.entity.reply.Comment
import dev.aaa1115910.bv.util.isKeyDown
import kotlinx.coroutines.launch

@Composable
internal fun SubCommentRootItem(
    comment: Comment,
    expanded: Boolean,
    onExpand: (Boolean) -> Unit,
    onPreview: () -> Unit,
    modifier: Modifier = Modifier
) {
    var truncated by remember(comment) { mutableStateOf(false) }
    val expandable = truncated || comment.pictures.isNotEmpty()
    val scroll = rememberScrollState()
    val scope = rememberCoroutineScope()
    fun toggle() {
        if (expandable || expanded) onExpand(!expanded)
    }
    LaunchedEffect(expanded) { scroll.scrollTo(0) }

    ReplyCard(
        modifier = modifier
            .onPreviewKeyEvent { event ->
                if (!event.isKeyDown()) return@onPreviewKeyEvent false
                when (event.key) {
                    Key.DirectionRight -> {
                        if (event.nativeKeyEvent.repeatCount == 0) toggle()
                        true
                    }
                    Key.DirectionDown, Key.DirectionUp -> {
                        val down = event.key == Key.DirectionDown
                        if (expanded && (if (down) scroll.canScrollForward else scroll.canScrollBackward)) {
                            scope.launch {
                                scroll.animateScrollBy(scroll.viewportSize * if (down) 0.75f else -0.75f)
                            }
                            true
                        } else {
                            if (down && expanded) onExpand(false)
                            !down
                        }
                    }
                    else -> false
                }
            },
        root = true,
        onClick = ::toggle,
        onLongClick = onPreview.takeIf { comment.pictures.isNotEmpty() }
    ) {
        ReplyContent(
            comment = comment,
            modifier = if (expanded) Modifier.heightIn(max = 184.dp).verticalScroll(scroll) else Modifier,
            root = true,
            expanded = expanded,
            onOverflow = { if (!expanded) truncated = it },
            hint = when {
                expanded -> "右键收起"
                expandable -> "右键展开"
                else -> null
            }
        )
    }
}

@Composable
internal fun SubCommentItem(
    comment: Comment,
    modifier: Modifier = Modifier,
    onPreview: () -> Unit,
    onTranslateToggle: () -> Unit,
    isTranslating: Boolean
) {
    val translate = comment.canTranslate || comment.hasTranslatedContent || isTranslating
    ReplyCard(
        modifier = modifier
            .onPreviewKeyEvent { event ->
                if (event.key != Key.DirectionRight) return@onPreviewKeyEvent false
                if (event.isKeyDown() && event.nativeKeyEvent.repeatCount == 0 && translate) onTranslateToggle()
                true
            },
        root = false,
        onClick = {
            if (comment.pictures.isNotEmpty()) onPreview()
            else if (translate) onTranslateToggle()
        },
        onLongClick = onPreview.takeIf { comment.pictures.isNotEmpty() }
    ) {
        ReplyContent(comment, isTranslating = isTranslating)
    }
}

@Composable
private fun ReplyCard(
    modifier: Modifier,
    root: Boolean,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)?,
    content: @Composable () -> Unit
) {
    val palette = MaterialTheme.colorScheme
    Surface(
        modifier = modifier.fillMaxWidth(),
        onClick = onClick,
        onLongClick = onLongClick,
        colors = ClickableSurfaceDefaults.colors(
            containerColor = if (root) palette.primary.copy(alpha = 0.12f) else palette.onSurface.copy(alpha = 0.065f),
            contentColor = palette.onSurface,
            focusedContainerColor = palette.inverseSurface,
            focusedContentColor = palette.inverseOnSurface,
            pressedContainerColor = palette.primaryContainer,
            pressedContentColor = palette.onPrimaryContainer
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1f, pressedScale = 1f),
        shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(12.dp))
    ) { content() }
}

@Composable
private fun ReplyContent(
    comment: Comment,
    modifier: Modifier = Modifier,
    root: Boolean = false,
    expanded: Boolean = false,
    onOverflow: ((Boolean) -> Unit)? = null,
    hint: String? = null,
    isTranslating: Boolean = false
) {
    val ink = LocalContentColor.current
    val muted = ink.copy(alpha = 0.72f)
    val typography = MaterialTheme.typography
    Row(
        modifier = modifier.fillMaxWidth().padding(10.dp),
        horizontalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        AsyncImage(
            model = comment.member.avatar,
            modifier = Modifier.size(if (root) 32.dp else 28.dp).clip(CircleShape)
                .background(ink.copy(alpha = 0.1f)),
            contentDescription = null,
            contentScale = ContentScale.Crop
        )
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        comment.member.name,
                        modifier = Modifier.weight(1f, fill = false),
                        style = typography.labelLarge,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (root) {
                        Text(
                            "原评",
                            style = typography.labelSmall,
                            modifier = Modifier.background(CollectionAccent.copy(alpha = 0.24f), RoundedCornerShape(4.dp))
                                .padding(horizontal = 5.dp, vertical = 1.dp)
                        )
                    }
                }
                CommentLikes(comment.like, muted)
            }
            CommentContent(
                content = comment.displayContent,
                emotes = comment.displayEmotes,
                color = ink,
                maxLines = if (root && !expanded) 3 else Int.MAX_VALUE,
                overflow = TextOverflow.Ellipsis,
                onOverflow = onOverflow
            )
            if ((!root || expanded) && comment.pictures.isNotEmpty()) CommentPictures(comment.pictures)
            TranslationHint(comment, isTranslating = isTranslating, interactive = !root, hintColor = muted)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(comment.attribution, modifier = Modifier.weight(1f), style = typography.bodySmall,
                    color = muted, maxLines = 2, overflow = TextOverflow.Ellipsis)
                if (hint != null) Text(hint, style = typography.bodySmall)
            }
        }
    }
}

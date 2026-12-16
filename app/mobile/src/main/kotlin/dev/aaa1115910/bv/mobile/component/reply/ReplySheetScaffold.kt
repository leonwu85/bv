package dev.aaa1115910.bv.mobile.component.reply

import androidx.compose.runtime.collectAsState
import dev.aaa1115910.bv.repository.LocalUserBlockRepository
import dev.aaa1115910.bv.repository.withoutBlockedUsers
import androidx.compose.material3.LinearProgressIndicator
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withContext
import dev.aaa1115910.bv.component.replyRows
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.material3.BottomSheetScaffold
import androidx.compose.material3.BottomSheetScaffoldState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberBottomSheetScaffoldState
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.origeek.imageViewer.previewer.ImagePreviewerState
import dev.aaa1115910.biliapi.entity.Picture
import dev.aaa1115910.biliapi.entity.reply.Comment
import dev.aaa1115910.biliapi.entity.reply.CommentReplyPage
import dev.aaa1115910.biliapi.entity.reply.CommentSort
import dev.aaa1115910.biliapi.repositories.VideoDetailRepository
import dev.aaa1115910.bv.mobile.settings.MobilePrefs
import dev.aaa1115910.bv.util.OnBottomReached
import io.github.oshai.kotlinlogging.KotlinLogging
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.koin.compose.getKoin

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReplySheetScaffold(
    modifier: Modifier = Modifier,
    aid: Long,
    description: String = "",
    rpid: Long,
    repliesCount: Int,
    sheetState: BottomSheetScaffoldState,
    previewerState: ImagePreviewerState,
    onShowPreviewer: (newPictures: List<Picture>, afterSetPictures: () -> Unit) -> Unit,
    onReplyComment: (Comment, Long) -> Unit = { _, _ -> },
    videoDetailRepository: VideoDetailRepository = getKoin().get(),
    content: @Composable () -> Unit
) {
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val logger = KotlinLogging.logger("ReplySheetScaffold")

    var nextPage by remember { mutableStateOf(CommentReplyPage()) }
    var comment by remember { mutableStateOf<Comment?>(null) }
    val replies = remember { mutableStateListOf<Comment>() }
    val blocked by getKoin().get<LocalUserBlockRepository>().blocked.collectAsState()
    val visibleComments = dev.aaa1115910.bv.util.rememberFilteredComments(replies, description)
        .withoutBlockedUsers(blocked)
    var tree by remember(aid, rpid) { mutableStateOf(false) }
    val rows = remember(visibleComments, rpid, tree) { replyRows(visibleComments, rpid, tree) }
    var version by remember { mutableStateOf(0L) }
    var failed by remember { mutableStateOf(false) }
    var sort by remember { mutableStateOf(CommentSort.Time) }
    var hasNext by remember { mutableStateOf(true) }
    var loading by remember { mutableStateOf(false) }

    val loadMoreReply = {
        if (hasNext && !loading) {
            loading = true
            failed = false
            val request = ++version
            val page = nextPage
            val order = sort
            scope.launch {
                try {
                    val data = withContext(Dispatchers.IO) {
                        videoDetailRepository.getCommentReplies(
                            aid = aid, commentId = rpid, page = page, sort = order,
                            preferApiType = MobilePrefs.apiType
                        )
                    }
                    if (request != version) return@launch
                    hasNext = data.hasNext && data.nextPage != page
                    nextPage = data.nextPage
                    if (comment == null) comment = data.rootComment
                    replies.addAll(data.replies)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    if (request == version) failed = true
                    logger.warn(e) { "Load replies failed" }
                } finally {
                    if (request == version) loading = false
                }
            }
        }
    }

    val clearData = {
        version++
        loading = false
        failed = false
        hasNext = true
        comment = null
        replies.clear()
        nextPage = CommentReplyPage()
    }

    val sheetExpanded by remember(sheetState) {
        derivedStateOf {
            sheetState.bottomSheetState.currentValue == SheetValue.Expanded
        }
    }

    if (sheetExpanded) {
        listState.OnBottomReached(loading = loading, enabled = !failed && hasNext && replies.isNotEmpty()) {
            loadMoreReply()
        }
    }

    val switchCommentSort: (CommentSort) -> Unit = { newSort ->
        sort = newSort
        clearData()
        loadMoreReply()
    }

    LaunchedEffect(aid, rpid, sheetExpanded) {
        clearData()
        if (sheetExpanded && aid > 0 && rpid > 0) {
            listState.scrollToItem(0)
            loadMoreReply()
        }
    }

    BackHandler(
        sheetState.bottomSheetState.currentValue == SheetValue.Expanded &&
                !(previewerState.canClose || previewerState.animating)
    ) {
        scope.launch { sheetState.bottomSheetState.hide() }
    }

    ReplySheetLayout(
        modifier = modifier,
        sheetState = sheetState,
        sheetContent = {
            LazyColumn(
                modifier = Modifier.fillMaxHeight(),
                state = listState
            ) {
                if (comment != null) {
                    item {
                        CommentItem(
                            comment = comment!!,
                            previewerState = previewerState,
                            onShowPreviewer = onShowPreviewer,
                            showReplies = false,
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            onReply = { onReplyComment(it, it.rpid) }
                        )
                    }
                }

                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            modifier = Modifier.weight(1f),
                            text = "回复 $repliesCount",
                            style = MaterialTheme.typography.titleMedium
                        )
                        TextButton(onClick = { switchCommentSort(sort) }) { Text("刷新") }
                        TextButton(onClick = { tree = !tree }) { Text(if (tree) "平铺" else "树形") }
                        TextButton(onClick = {
                            switchCommentSort(
                                when (sort) {
                                    CommentSort.Hot -> CommentSort.Time
                                    CommentSort.Time -> CommentSort.Hot
                                    else -> CommentSort.Hot
                                }
                            )
                        }) {
                            Text(
                                text = when (sort) {
                                    CommentSort.Hot -> "按热度"
                                    CommentSort.Time -> "按时间"
                                    else -> ""
                                }
                            )
                        }
                    }
                }

                items(rows, key = { it.comment.rpid }) { row ->
                    val reply = row.comment
                    CommentItem(
                        modifier = Modifier.padding(start = (row.depth.coerceAtMost(5) * 12).dp),
                        comment = reply,
                        previewerState = previewerState,
                        onShowPreviewer = onShowPreviewer,
                        showReplies = false,
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        onReply = { onReplyComment(it, rpid) }
                    )
                }

                if (loading) item { LinearProgressIndicator(Modifier.fillMaxWidth()) }
                if ((failed || replies.size > visibleComments.size || rows.isEmpty()) && hasNext && !loading) {
                    item {
                        TextButton(onClick = { loadMoreReply() }, modifier = Modifier.fillMaxWidth()) {
                            Text(if (failed) "加载失败，点击重试" else "继续加载")
                        }
                    }
                }
                item {
                    Spacer(modifier = Modifier.navigationBarsPadding())
                }
            }
        }
    ) {
        content()
    }
}

/** Replies are either hidden or fully expanded; there is no persistent peek content. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun rememberReplySheetScaffoldState(): BottomSheetScaffoldState =
    rememberBottomSheetScaffoldState(
        bottomSheetState = rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
        )
    )

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ReplySheetLayout(
    sheetState: BottomSheetScaffoldState,
    modifier: Modifier = Modifier,
    sheetContent: @Composable ColumnScope.() -> Unit,
    content: @Composable () -> Unit,
) {
    BottomSheetScaffold(
        modifier = modifier
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .clip(
                MaterialTheme.shapes.extraLarge.copy(
                    bottomStart = CornerSize(0.dp),
                    bottomEnd = CornerSize(0.dp)
                )
            ),
        scaffoldState = sheetState,
        // A PartiallyExpanded state makes Material3's snackbar placement read requireOffset()
        // before anchors exist during layout changes. Hidden/Expanded avoids that path and
        // also gives an empty layout a valid Hidden anchor; a 1.dp peek cannot guarantee this.
        sheetPeekHeight = 0.dp,
        sheetContent = sheetContent,
    ) {
        content()
    }
}

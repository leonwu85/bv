package dev.aaa1115910.bv.tv.component

import androidx.compose.runtime.collectAsState
import dev.aaa1115910.bv.repository.LocalUserBlockRepository
import dev.aaa1115910.bv.repository.withoutBlockedUsers
import dev.aaa1115910.bv.component.replyRows
import dev.aaa1115910.biliapi.entity.reply.CommentSort
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.Divider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.SurfaceDefaults
import androidx.tv.material3.Text
import dev.aaa1115910.biliapi.entity.ApiType
import dev.aaa1115910.biliapi.entity.Picture
import dev.aaa1115910.biliapi.entity.reply.Comment
import dev.aaa1115910.biliapi.entity.reply.CommentReplyPage
import dev.aaa1115910.biliapi.repositories.CommentRepository
import dev.aaa1115910.bv.util.Prefs
import dev.aaa1115910.bv.util.focusedBorder
import dev.aaa1115910.bv.util.isDpadDown
import dev.aaa1115910.bv.util.isKeyDown
import dev.aaa1115910.bv.util.onBackPressed
import dev.aaa1115910.bv.util.requestFocusWithRetry
import dev.aaa1115910.bv.util.toast
import dev.aaa1115910.bv.tv.util.LatestRequestOwner
import dev.aaa1115910.bv.tv.util.appendDistinctBy
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.first
import org.koin.compose.getKoin

/**
 * 子评论浮窗组件
 *
 * @param show 是否显示浮窗
 * @param modifier 外层容器修饰符
 * @param oid 视频 ID
 * @param rootId 根评论 ID
 * @param rootComment 根评论数据
 * @param onHide 关闭回调
 * @param embedded 是否作为播放页分屏内嵌面板显示
 */
@Composable
fun SubCommentPanel(
    modifier: Modifier = Modifier,
    show: Boolean,
    oid: Long,
    rootId: Long,
    rootComment: Comment,
    onHide: () -> Unit,
    embedded: Boolean = false,
    type: Long = 1L,
    description: String = "",
    targetReplyId: Long? = null,
    initialData: dev.aaa1115910.biliapi.entity.reply.CommentRepliesData? = null,
    locateRoot: Boolean = false
) {
    val commentRepository: CommentRepository = getKoin().get()
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val focusRequester = remember { FocusRequester() }
    val targetFocusRequester = remember { FocusRequester() }
    val rootFocusRequester = remember { FocusRequester() }
    var anchorFocused by remember(rootId, targetReplyId) { mutableStateOf(false) }
    val density = LocalDensity.current
    val context = LocalContext.current

    val rawComments = remember { mutableStateListOf<Comment>() }
    val blocked by getKoin().get<LocalUserBlockRepository>().blocked.collectAsState()
    val filteredReplies = dev.aaa1115910.bv.util.rememberFilteredComments(rawComments, description)
        .withoutBlockedUsers(blocked)
    var tree by remember(rootId, oid) { mutableStateOf(false) }
    var sort by remember(rootId, oid) { mutableStateOf(CommentSort.Hot) }
    val rows = remember(filteredReplies, rootId, tree) { replyRows(filteredReplies, rootId, tree) }
    val replies by rememberUpdatedState(remember(rows) { rows.map { it.comment } })
    var focusedId by remember(rootId, oid) { mutableStateOf<Long?>(null) }
    val focusedCommentIndex = replies.indexOfFirst { it.rpid == focusedId }
    val restore = remember { FocusRequester() }
    var restoreId by remember(rootId, oid) { mutableStateOf<Long?>(null) }
    LaunchedEffect(restoreId, tree, show) {
        val id = restoreId ?: return@LaunchedEffect
        val index = replies.indexOfFirst { it.rpid == id }
        if (show && index >= 0) {
            listState.scrollToItem(index)
            restore.requestFocusWithRetry()
        }
        restoreId = null
    }
    val translatingReplyIds = remember { mutableStateListOf<Long>() }
    var loading by remember { mutableStateOf(false) }
    var currentPage by remember { mutableStateOf(CommentReplyPage()) }
    var hasNext by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var previewPictures by remember { mutableStateOf<List<Picture>>(emptyList()) }
    var previewPictureIndex by remember { mutableIntStateOf(0) }
    var showImagePreview by remember { mutableStateOf(false) }
    var loadedReplyKey by remember { mutableStateOf<Pair<Long, Long>?>(null) }
    val replyLoadOwner = remember { LatestRequestOwner() }

    val showCommentImagePreview: (List<Picture>, Int) -> Unit = { pictures, index ->
        if (pictures.isNotEmpty()) {
            previewPictures = pictures
            previewPictureIndex = index.coerceIn(0, pictures.lastIndex)
            showImagePreview = true
        }
    }

    fun updateReply(updatedReply: Comment) {
        val replyIndex = rawComments.indexOfFirst { it.rpid == updatedReply.rpid }
        if (replyIndex >= 0) {
            rawComments[replyIndex] = updatedReply
        }
    }

    fun toggleReplyTranslation(reply: Comment) {
        if (translatingReplyIds.contains(reply.rpid)) return
        when {
            reply.showTranslation -> updateReply(reply.copy(showTranslation = false))
            reply.hasTranslatedContent -> updateReply(reply.copy(showTranslation = true))
            !reply.canTranslate -> Unit
            else -> {
                scope.launch {
                    translatingReplyIds.add(reply.rpid)
                    try {
                        val translatedReply = commentRepository.translateReply(reply)
                        if (translatedReply?.hasTranslatedContent == true) {
                            updateReply(translatedReply)
                        } else {
                            "翻译结果为空".toast(context)
                        }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        "翻译失败: ${e.message ?: "未知错误"}".toast(context)
                    } finally {
                        translatingReplyIds.remove(reply.rpid)
                    }
                }
            }
        }
    }

    BackHandler(enabled = show && !showImagePreview) {
        onHide()
    }

    // 加载子评论。由调用方 LaunchedEffect 直接持有，root/oid 变化会取消旧请求。
    suspend fun loadReplies(
        reset: Boolean,
        targetRootId: Long,
        targetOid: Long,
        useInitial: Boolean = false,
    ) {
        if (!reset && loading) return

        val requestGeneration = replyLoadOwner.claim()
        loading = true
        error = null
        if (reset) {
            rawComments.clear()
            translatingReplyIds.clear()
            focusedId = null
            currentPage = CommentReplyPage()
            hasNext = true
        }

        try {
            val page = if (reset) CommentReplyPage() else currentPage
            val data = initialData.takeIf { useInitial } ?: commentRepository.getCommentReplies(
                rpid = targetRootId,
                type = type,
                commentId = targetOid,
                page = page,
                preferApiType = if (targetReplyId != null || initialData != null) ApiType.App else Prefs.apiType,
                sort = sort,
                targetReplyId = targetReplyId.takeIf { useInitial }
            )

            currentCoroutineContext().ensureActive()
            if (!replyLoadOwner.owns(requestGeneration)) return

            if (reset) {
                rawComments.clear()
            }
            rawComments.appendDistinctBy(data.replies) { it.rpid }
            currentPage = data.nextPage
            hasNext = data.hasNext && data.nextPage != page
            loadedReplyKey = targetRootId to targetOid
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (replyLoadOwner.owns(requestGeneration)) {
                error = e.message ?: "加载失败"
            }
        } finally {
            if (replyLoadOwner.owns(requestGeneration)) {
                loading = false
            }
        }
    }

    // 显示时加载第一页
    LaunchedEffect(show, rootId, oid) {
        val targetKey = rootId to oid
        if (show && loadedReplyKey != targetKey) {
            loadReplies(
                reset = true,
                useInitial = true,
                targetRootId = rootId,
                targetOid = oid,
            )
        }
        if (!show) {
            replyLoadOwner.invalidate()
            loading = false
            anchorFocused = false
        }
    }

    // 显示后请求焦点
    LaunchedEffect(show, rootId, replies.size, loadedReplyKey, error) {
        if (show && !anchorFocused && (loadedReplyKey == (rootId to oid) || error != null)) {
            val index = replies.indexOfFirst { it.rpid == targetReplyId }
            if (locateRoot) {
                anchorFocused = rootFocusRequester.requestFocusWithRetry()
                return@LaunchedEffect
            }
            if (index >= 0) {
                listState.scrollToItem(index)
                snapshotFlow { listState.layoutInfo.visibleItemsInfo.any { it.key == targetReplyId } }.first { it }
                anchorFocused = targetFocusRequester.requestFocusWithRetry()
                return@LaunchedEffect
            }
            delay(300)
            focusRequester.requestFocusWithRetry()
            delay(80)
            anchorFocused = focusRequester.requestFocusWithRetry()
        }
    }

    // 懒加载
    val isAtBottom by remember {
        derivedStateOf {
            listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index == replies.size - 1
        }
    }
    LaunchedEffect(show, rootId, oid, isAtBottom, hasNext, replies.size) {
        if (show && isAtBottom && hasNext && !loading && error == null && replies.isNotEmpty()) {
            loadReplies(
                reset = false,
                targetRootId = rootId,
                targetOid = oid,
            )
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .then(
                if (embedded) {
                    Modifier
                } else {
                    Modifier.clickable(onClick = onHide)
                }
            ),
        contentAlignment = Alignment.CenterEnd
    ) {
        AnimatedVisibility(
            modifier = if (embedded) Modifier.fillMaxSize() else Modifier,
            visible = show,
            enter = expandHorizontally(expandFrom = Alignment.End),
            exit = shrinkHorizontally(shrinkTowards = Alignment.End)
        ) {
            Surface(
                modifier = if (embedded) {
                    Modifier.fillMaxSize()
                } else {
                    Modifier
                        .fillMaxHeight()
                        .padding(horizontal = 16.dp, vertical = 16.dp)
                        .widthIn(min = 300.dp, max = 400.dp)
                        .fillMaxWidth(0.3f)
                        .clickable(enabled = true, onClick = {})
                }
                    .onBackPressed { onHide() },
                colors = SurfaceDefaults.colors(
                    containerColor = Color.Black.copy(alpha = 0.95f)
                ),
                shape = if (embedded) RectangleShape else MaterialTheme.shapes.large
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // 根评论（只读显示，右键展开/收起）
                    SubCommentRootItem(
                        modifier = Modifier.focusRequester(rootFocusRequester),
                        comment = rootComment,
                        onLongClick = {
                            showCommentImagePreview(rootComment.pictures, 0)
                        }
                    )

                    if (targetReplyId != null && !loading && loadedReplyKey != null && replies.none { it.rpid == targetReplyId }) {
                        Text("目标回复已删除或暂不可见")
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        androidx.tv.material3.Button(onClick = {
                            restoreId = focusedId ?: replies.firstOrNull()?.rpid
                            tree = !tree
                        }) { Text(if (tree) "平铺" else "树形") }
                        androidx.tv.material3.Button(onClick = {
                            sort = if (sort == CommentSort.Hot) CommentSort.Time else CommentSort.Hot
                            scope.launch { loadReplies(true, rootId, oid) }
                        }) { Text(if (sort == CommentSort.Hot) "按时间" else "按热度") }
                        androidx.tv.material3.Button(onClick = {
                            scope.launch { loadReplies(true, rootId, oid) }
                        }) { Text("刷新") }
                    }
                    // 分隔线
                    Divider(
                        color = Color.White.copy(alpha = 0.2f),
                        thickness = 1.dp
                    )

                    // 子评论列表
                    if (error != null) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .focusRequester(focusRequester)
                                .focusable()
                        ) {
                            Text(
                                text = error ?: "加载失败",
                                color = Color.Red,
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .padding(16.dp)
                            )
                        }
                    } else if (replies.isEmpty() && !loading) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .focusRequester(focusRequester)
                                .focusable()
                        ) {
                            Column(modifier = Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = if (rawComments.isEmpty()) "暂无回复" else "本页回复已过滤",
                                color = Color.White.copy(alpha = 0.5f),
                                modifier = Modifier.padding(16.dp)
                            )
                            if (rawComments.isNotEmpty() && hasNext) {
                                androidx.tv.material3.Button(onClick = { scope.launch { loadReplies(false, rootId, oid) } }) {
                                    Text("加载更多")
                                }
                            }
                            }
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .focusRequester(focusRequester)
                                .onPreviewKeyEvent { event ->
                                    when {
                                        // 左键返回顶部
                                        event.isKeyDown() && event.key == Key.DirectionLeft -> {
                                            scope.launch {
                                                listState.scrollToItem(0)
                                                delay(100)
                                                focusRequester.requestFocusWithRetry()
                                            }
                                            true
                                        }
                                        // 下键：逐步滚动，在列表末尾时阻止焦点移出
                                        event.isKeyDown() && event.isDpadDown() -> {
                                            // 检查是否已到达列表底部
                                            val layoutInfo = listState.layoutInfo
                                            val lastVisibleItem = layoutInfo.visibleItemsInfo.lastOrNull()
                                            val lastReplyIndex = replies.lastIndex
                                            val isLastReplyVisible = lastVisibleItem != null &&
                                                lastVisibleItem.index >= lastReplyIndex
                                            val isFocusedOnLastReply = focusedCommentIndex == lastReplyIndex

                                            // 只有最后一条回复已经获得焦点时，才阻止焦点继续移出列表
                                            if (replies.isNotEmpty() && isLastReplyVisible && isFocusedOnLastReply) {
                                                true
                                            } else {
                                                val currentItemInfo = layoutInfo.visibleItemsInfo
                                                    .firstOrNull { it.index == focusedCommentIndex }

                                                if (currentItemInfo != null) {
                                                    val viewportEnd = layoutInfo.viewportEndOffset
                                                    val itemBottom = currentItemInfo.offset + currentItemInfo.size

                                                    // 如果评论底部不可见，逐步滚动
                                                    if (itemBottom > viewportEnd) {
                                                        scope.launch {
                                                            // 每次滚动约 150dp
                                                            val scrollAmount = with(density) { 150.dp.toPx() }
                                                            listState.animateScrollBy(scrollAmount)
                                                        }
                                                        true // 拦截事件，不允许焦点转移
                                                    } else {
                                                        false // 评论已完全可见，允许焦点转移
                                                    }
                                                } else {
                                                    false
                                                }
                                            }
                                        }
                                        else -> false
                                    }
                                },
                            state = listState,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            itemsIndexed(
                                items = rows,
                                key = { _, it -> it.comment.rpid }
                            ) { _, row ->
                                val reply = row.comment
                                SubCommentItem(
                                    comment = reply,
                                    isTranslating = translatingReplyIds.contains(reply.rpid),
                                    modifier = Modifier
                                        .padding(start = (row.depth.coerceAtMost(3) * 10).dp)
                                        .then(if (reply.rpid == restoreId) Modifier.focusRequester(restore) else Modifier)
                                        .then(if (reply.rpid == targetReplyId) Modifier.focusRequester(targetFocusRequester) else Modifier)
                                        .fillMaxWidth()
                                        .onFocusChanged { focusState ->
                                            if (focusState.hasFocus) {
                                                focusedId = reply.rpid
                                            }
                                        },
                                    onLongClick = {
                                        showCommentImagePreview(reply.pictures, 0)
                                    },
                                    onTranslateToggle = {
                                        toggleReplyTranslation(reply)
                                    }
                                )
                            }

                            if (loading) {
                                item {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        LoadingTip()
                                    }
                                }
                            }

                            if (!hasNext && replies.isNotEmpty()) {
                                item {
                                    Text(
                                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                                        text = "没有更多了",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White.copy(alpha = 0.5f)
                                    )
                                }
                            }
                        }
                    }

                    // 底部提示
                    Spacer(modifier = Modifier.padding(bottom = 8.dp))
                }
            }
        }
    }

    CommentImagePreviewDialog(
        show = showImagePreview,
        pictures = previewPictures,
        initialIndex = previewPictureIndex,
        onDismissRequest = { showImagePreview = false }
    )
}

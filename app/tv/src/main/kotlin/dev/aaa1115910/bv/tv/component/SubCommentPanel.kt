package dev.aaa1115910.bv.tv.component

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.rounded.AccountTree
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Reorder
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.tv.material3.*
import dev.aaa1115910.biliapi.entity.ApiType
import dev.aaa1115910.biliapi.entity.reply.Comment
import dev.aaa1115910.biliapi.entity.reply.CommentReplyPage
import dev.aaa1115910.biliapi.entity.reply.CommentSort
import dev.aaa1115910.biliapi.repositories.CommentRepository
import dev.aaa1115910.bv.component.nextReplySort
import dev.aaa1115910.bv.component.replyBranch
import dev.aaa1115910.bv.component.replyLabel
import dev.aaa1115910.bv.component.replyRows
import dev.aaa1115910.bv.repository.LocalUserBlockRepository
import dev.aaa1115910.bv.repository.withoutBlockedUsers
import dev.aaa1115910.bv.tv.util.LatestRequestOwner
import dev.aaa1115910.bv.tv.util.appendDistinctBy
import dev.aaa1115910.bv.util.Prefs
import dev.aaa1115910.bv.util.isKeyDown
import dev.aaa1115910.bv.util.onBackPressed
import dev.aaa1115910.bv.util.rememberFilteredComments
import dev.aaa1115910.bv.util.requestFocusWithRetry
import dev.aaa1115910.bv.util.toast
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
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
    val rootFocus = remember { FocusRequester() }
    val toolbarFocus = remember { FocusRequester() }
    val rowFocus = remember { FocusRequester() }
    val moreFocus = remember { FocusRequester() }
    var rootExpanded by remember(rootId, oid) { mutableStateOf(false) }
    var initialFocus by remember(show, rootId, oid, targetReplyId) { mutableStateOf(true) }
    val context = LocalContext.current

    val rawComments = remember { mutableStateListOf<Comment>() }
    val blocked by getKoin().get<LocalUserBlockRepository>().blocked.collectAsState()
    val filteredReplies = rememberFilteredComments(rawComments, description)
        .withoutBlockedUsers(blocked)
    var tree by remember(rootId, oid) { mutableStateOf(false) }
    var sort by remember(rootId, oid) { mutableStateOf(CommentSort.Hot) }
    val rows = remember(filteredReplies, rootId, tree) { replyRows(filteredReplies, rootId, tree) }
    var focusedId by remember(rootId, oid) { mutableStateOf<Long?>(null) }
    var pendingId by remember(rootId, oid) { mutableStateOf<Long?>(null) }
    val translatingReplyIds = remember { mutableStateListOf<Long>() }
    var loading by remember { mutableStateOf(false) }
    var currentPage by remember { mutableStateOf(CommentReplyPage()) }
    var hasNext by remember { mutableStateOf(true) }
    var failed by remember { mutableStateOf(false) }
    var preview by remember { mutableStateOf<Comment?>(null) }
    var lastPageIds by remember { mutableStateOf(emptySet<Long>()) }
    val firstNewReply = remember(lastPageIds, rows) {
        rows.firstOrNull { it.comment.rpid in lastPageIds }?.comment?.rpid
    }
    val needsContinue = hasNext && !loading && firstNewReply == null
    var followPage by remember(rootId, oid) { mutableStateOf(false) }
    var loadedReplyKey by remember { mutableStateOf<Pair<Long, Long>?>(null) }
    val replyLoadOwner = remember { LatestRequestOwner() }

    fun back() {
        if (rootExpanded) rootExpanded = false else onHide()
    }
    BackHandler(enabled = show && preview == null, onBack = ::back)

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
        failed = false
        if (reset) {
            lastPageIds = emptySet()
            rawComments.clear()
            translatingReplyIds.clear()
            focusedId = null
            pendingId = null
            followPage = false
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

            val pageStart = rawComments.size
            rawComments.appendDistinctBy(data.replies) { it.rpid }
            lastPageIds = rawComments.subList(pageStart, rawComments.size).mapTo(hashSetOf()) { it.rpid }
            currentPage = data.nextPage
            hasNext = data.hasNext && data.nextPage != page
            loadedReplyKey = targetRootId to targetOid
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (replyLoadOwner.owns(requestGeneration)) {
                failed = true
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
            rootExpanded = false
        }
    }

    // Take focus during the request. Once the user starts navigating, a late result must not steal it.
    LaunchedEffect(show, rootId, oid) {
        if (show) rootFocus.requestFocusWithRetry()
    }
    val ready = loadedReplyKey == (rootId to oid) || failed
    val showMore = failed || (ready && needsContinue)
    LaunchedEffect(show, ready, targetReplyId, preview, loading, followPage) {
        if (!show || !ready || preview != null || loading) return@LaunchedEffect
        if (followPage) {
            followPage = false
            if (showMore && rows.isEmpty()) moreFocus.requestFocusWithRetry()
            else pendingId = if (failed) focusedId else firstNewReply ?: focusedId
        } else if (initialFocus) {
            initialFocus = false
            if (showMore && rows.isEmpty() && !locateRoot) moreFocus.requestFocusWithRetry()
            else pendingId = initialReplyFocus(rootId, rows, targetReplyId, locateRoot)
        }
    }

    // Only the requested row owns this requester. Reordering can move it outside the viewport.
    LaunchedEffect(pendingId, rows, show, preview) {
        val id = pendingId ?: return@LaunchedEffect
        if (!show || preview != null) return@LaunchedEffect
        val index = rows.indexOfFirst { it.comment.rpid == id }
        if (index < 0) {
            rootFocus.requestFocusWithRetry()
        } else {
            if (listState.layoutInfo.visibleItemsInfo.none { it.key == id }) {
                listState.scrollToItem(index)
            }
            if (!rowFocus.requestFocusWithRetry()) toolbarFocus.requestFocusWithRetry()
        }
        pendingId = null
    }

    val atEnd by remember(rows.size) {
        derivedStateOf {
            (listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1) >= rows.lastIndex
        }
    }
    // Keep an in-flight page alive if the user scrolls back up.
    LaunchedEffect(show, rootId, oid, currentPage, atEnd, loading, showMore) {
        if (show && ready && atEnd && hasNext && !loading && !showMore && rows.isNotEmpty()) {
            scope.launch { loadReplies(false, rootId, oid) }
        }
    }

    fun reload() {
        initialFocus = false
        scope.launch { loadReplies(true, rootId, oid) }
    }
    fun focusReply() {
        val target = focusedId?.takeIf { id -> rows.any { it.comment.rpid == id } }
            ?: rows.firstOrNull()?.comment?.rpid
        if (target != null) pendingId = target
        else if (showMore) moreFocus.requestFocus()
    }

    Box(
        modifier = modifier.fillMaxSize()
            .then(if (embedded) Modifier else Modifier.pointerInput(onHide) { detectTapGestures { onHide() } }),
        contentAlignment = Alignment.CenterEnd
    ) {
        AnimatedVisibility(
            modifier = if (embedded) Modifier.fillMaxSize() else Modifier,
            visible = show,
            enter = expandHorizontally(expandFrom = Alignment.End),
            exit = shrinkHorizontally(shrinkTowards = Alignment.End)
        ) {
            Surface(
                modifier = if (embedded) Modifier.fillMaxSize() else Modifier
                    .fillMaxHeight().widthIn(min = 320.dp, max = 400.dp)
                    .fillMaxWidth(0.36f).pointerInput(Unit) { detectTapGestures {} },
                colors = SurfaceDefaults.colors(containerColor = MaterialTheme.colorScheme.surface),
                shape = if (embedded) RectangleShape else CommentPanelShape
            ) {
                Column(
                    Modifier.fillMaxSize().padding(12.dp)
                        .onBackPressed(::back)
                        .onPreviewKeyEvent { event ->
                            if (event.isKeyDown()) {
                                initialFocus = false
                                followPage = false
                            }
                            false
                        }
                        .focusProperties {
                            onExit = { if (show && preview == null) cancelFocusChange() }
                        }.focusGroup(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SubCommentRootItem(
                        comment = rootComment,
                        expanded = rootExpanded,
                        onExpand = { rootExpanded = it },
                        onPreview = { preview = rootComment },
                        modifier = Modifier.focusRequester(rootFocus)
                            .focusProperties { down = toolbarFocus }
                    )
                    if (targetReplyId != null && ready && !loading && !failed &&
                        rows.none { it.comment.rpid == targetReplyId }
                    ) {
                        Text("目标回复已删除或暂不可见", style = MaterialTheme.typography.bodySmall)
                    }
                    Row(
                        Modifier.fillMaxWidth().tvToolbarNavigation(
                            onUp = { rootFocus.requestFocus() },
                            onDown = ::focusReply
                        ),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            "回复 ${rootComment.repliesCount}",
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                        ReplyAction(
                            icon = if (tree) Icons.Rounded.AccountTree else Icons.Rounded.Reorder,
                            text = if (tree) "树形" else "平铺",
                            modifier = Modifier.focusRequester(toolbarFocus)
                        ) {
                            tree = !tree
                            if (rows.isNotEmpty()) focusReply()
                        }
                        ReplyAction(Icons.AutoMirrored.Filled.Sort, sort.replyLabel) {
                            sort = sort.nextReplySort()
                            reload()
                        }
                        ReplyAction(Icons.Rounded.Refresh, onClick = ::reload)
                    }

                    LazyColumn(
                        modifier = Modifier.weight(1f).fillMaxWidth()
                            .onPreviewKeyEvent { event ->
                                if (!event.isKeyDown()) return@onPreviewKeyEvent false
                                when (event.key) {
                                    Key.Menu -> {
                                        toolbarFocus.requestFocus()
                                        true
                                    }
                                    Key.DirectionLeft -> {
                                        pendingId = rows.firstOrNull()?.comment?.rpid
                                        scope.launch { listState.scrollToItem(0) }
                                        true
                                    }
                                    else -> false
                                }
                            },
                        state = listState
                    ) {
                        items(rows, key = { it.comment.rpid }) { row ->
                            val reply = row.comment
                            SubCommentItem(
                                comment = reply,
                                modifier = Modifier
                                    .replyBranch(row, CollectionAccent.copy(alpha = 0.72f), tv = true)
                                    .then(if (pendingId == reply.rpid) Modifier.focusRequester(rowFocus) else Modifier)
                                    .onFocusChanged { if (it.isFocused) focusedId = reply.rpid }
                                    .onPreviewKeyEvent { event ->
                                        val down = event.key == Key.DirectionDown
                                        if (!event.isKeyDown() || (!down && event.key != Key.DirectionUp)) {
                                            return@onPreviewKeyEvent false
                                        }
                                        val layout = listState.layoutInfo
                                        val current = layout.visibleItemsInfo.firstOrNull { it.key == reply.rpid }
                                            ?: return@onPreviewKeyEvent false
                                        val step = replyScrollStep(
                                            down, current.offset, current.offset + current.size,
                                            layout.viewportStartOffset, layout.viewportEndOffset
                                        )
                                        when {
                                            step != 0 -> {
                                                scope.launch { listState.animateScrollBy(step.toFloat()) }
                                                true
                                            }
                                            !down && current.index == 0 -> {
                                                toolbarFocus.requestFocus()
                                                true
                                            }
                                            else -> down && current.index == rows.lastIndex && !showMore
                                        }
                                    },
                                isTranslating = reply.rpid in translatingReplyIds,
                                onPreview = { preview = reply },
                                onTranslateToggle = { toggleReplyTranslation(reply) }
                            )
                        }
                        if (loading) item { Box(Modifier.fillMaxWidth().padding(12.dp), Alignment.Center) { LoadingTip() } }
                        if (showMore) item {
                            Button(
                                modifier = Modifier.focusRequester(moreFocus).fillMaxWidth(),
                                onClick = {
                                    // Keep focus on a persistent control until the next page arrives.
                                    toolbarFocus.requestFocus()
                                    scope.launch {
                                        followPage = true
                                        loadReplies(false, rootId, oid)
                                    }
                                }
                            ) { Text(if (failed) "加载失败，重试" else "回复已过滤，继续加载") }
                        }
                        if (!loading && !showMore) item {
                            Box(Modifier.fillMaxWidth().padding(12.dp), Alignment.Center) {
                                Text(
                                    when {
                                        rows.isNotEmpty() -> "已显示全部回复"
                                        rawComments.isEmpty() -> "暂无回复"
                                        else -> "回复已过滤"
                                    },
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    preview?.let { source ->
        CommentImagePreviewDialog(
            show = true,
            pictures = source.pictures,
            onDismissRequest = {
                preview = null
                pendingId = source.rpid
            }
        )
    }
}

@Composable
private fun ReplyAction(
    icon: ImageVector,
    text: String? = null,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Button(
        modifier = modifier.height(32.dp).then(if (text == null) Modifier.width(34.dp) else Modifier),
        onClick = onClick,
        scale = ButtonDefaults.scale(focusedScale = 1f),
        shape = ButtonDefaults.shape(RoundedCornerShape(9.dp)),
        contentPadding = PaddingValues(horizontal = 8.dp)
    ) {
        Icon(icon, contentDescription = if (text == null) "刷新" else null, modifier = Modifier.size(16.dp))
        if (text != null) {
            Spacer(Modifier.width(4.dp))
            Text(text, style = MaterialTheme.typography.labelMedium, maxLines = 1)
        }
    }
}

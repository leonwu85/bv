package dev.aaa1115910.bv.tv.component

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.shape.AbsoluteRoundedCornerShape
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredWidthIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Border
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.SurfaceDefaults
import androidx.tv.material3.Text
import coil.compose.AsyncImage
import coil.request.ImageRequest
import dev.aaa1115910.biliapi.entity.ApiType
import dev.aaa1115910.biliapi.entity.Picture
import dev.aaa1115910.biliapi.entity.reply.Comment
import dev.aaa1115910.biliapi.entity.reply.CommentPager
import dev.aaa1115910.bv.repository.LocalUserBlockRepository
import dev.aaa1115910.bv.repository.withoutBlockedUsers
import dev.aaa1115910.bv.util.currentCommentFilter
import dev.aaa1115910.biliapi.entity.reply.CommentSort
import dev.aaa1115910.biliapi.entity.video.season.Episode
import dev.aaa1115910.biliapi.entity.video.season.Section
import dev.aaa1115910.biliapi.repositories.CommentRepository
import dev.aaa1115910.bv.util.Prefs
import dev.aaa1115910.bv.util.focusedBorder
import dev.aaa1115910.bv.util.isDpadDown
import dev.aaa1115910.bv.util.isDpadLeft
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
import org.koin.compose.getKoin
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity

internal val CommentPanelShape = AbsoluteRoundedCornerShape(topLeft = 20.dp, bottomLeft = 20.dp)

/**
 * 评论浮层组件
 *
 * @param modifier 外层容器修饰符
 * @param show 是否显示浮层
 * @param oid 评论对象 ID
 * @param type 评论类型（1=视频, 11=动态图文, 17=动态等）
 * @param onHide 关闭浮层回调
 * @param embedded 是否作为播放页分屏内嵌面板显示
 * @param episodes 正片剧集列表（用于选集切换）
 * @param sections 章节选集列表（用于选集切换）
 * @param initialEpisodeId 初始选中的剧集ID
 * @param onEpisodeChange 剧集切换回调
 */
@Composable
fun CommentPanel(
    modifier: Modifier = Modifier,
    show: Boolean,
    oid: Long,
    type: Long = 1L,
    onHide: () -> Unit,
    description: String = "",
    embedded: Boolean = false,
    episodes: List<Episode> = emptyList(),
    sections: List<Section> = emptyList(),
    initialEpisodeId: Int = -1,
    onEpisodeChange: ((Episode) -> Unit)? = null
) {
    val commentRepository: CommentRepository = getKoin().get()
    val blocks: LocalUserBlockRepository = getKoin().get()
    val blocked by blocks.blocked.collectAsState()
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val focusRequester = remember { FocusRequester() }
    val loadingFocusRequester = remember { FocusRequester() }
    val sidebarFocusRequester = remember { FocusRequester() }
    val commentFocusRequesters = remember { mutableMapOf<Long, FocusRequester>() }
    val density = LocalDensity.current
    val context = LocalContext.current

    val rawComments = remember { mutableStateListOf<Comment>() }
    val allowedComments = remember(rawComments.toList(), blocked) { rawComments.withoutBlockedUsers(blocked) }
    val comments by rememberUpdatedState(dev.aaa1115910.bv.util.rememberFilteredComments(allowedComments, description))
    val translatingCommentIds = remember { mutableStateListOf<Long>() }
    var loading by remember { mutableStateOf(false) }
    var pager by remember { mutableStateOf(CommentPager()) }
    var needsContinue by remember { mutableStateOf(false) }
    var hasNext by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }

    // 子评论浮窗状态
    var showSubCommentPanel by remember { mutableStateOf(false) }
    var selectedRootComment by remember { mutableStateOf<Comment?>(null) }
    var hasRequestedFocus by remember { mutableStateOf(false) }
    var wasSubCommentPanelShown by remember { mutableStateOf(false) }
    var selectedCommentIndex by remember { mutableStateOf(0) }
    var selectedCommentRpid by remember { mutableStateOf<Long?>(null) }
    var focusedCommentIndex by remember { mutableStateOf(0) }
    var previewPictures by remember { mutableStateOf<List<Picture>>(emptyList()) }
    var previewPictureIndex by remember { mutableIntStateOf(0) }
    var showImagePreview by remember { mutableStateOf(false) }

    // 选集相关状态
    var currentEpisode by remember { mutableStateOf<Episode?>(null) }
    var focusOnSidebar by remember { mutableStateOf(false) }
    var focusOnLoadingSentinel by remember { mutableStateOf(false) }
    var scrollToCurrentEpisode by remember { mutableStateOf(false) }
    var pendingFocusToComments by remember { mutableStateOf(false) }
    var loadedCommentOid by remember { mutableStateOf<Long?>(null) }
    val commentLoadOwner = remember { LatestRequestOwner() }

    // 合并所有剧集（正片 + 章节）
    val allEpisodeItems by remember(episodes, sections) {
        derivedStateOf {
            buildList {
                var idx = 0
                // 添加正片剧集
                if (episodes.isNotEmpty()) {
                    episodes.forEach { ep ->
                        // 过滤掉 aid 为 0 的剧集
                        if (ep.aid > 0) {
                            add(EpisodeItem(ep, "正片", idx++))
                        }
                    }
                }
                // 添加章节剧集
                sections.forEach { section ->
                    section.episodes.forEach { ep ->
                        // 过滤掉 aid 为 0 的剧集
                        if (ep.aid > 0) {
                            add(EpisodeItem(ep, section.title, idx++))
                        }
                    }
                }
            }
        }
    }

    // 是否显示侧边栏（多于1集时显示）
    val showSidebar by remember(allEpisodeItems) {
        derivedStateOf { allEpisodeItems.size > 1 }
    }

    val shouldUseLoadingFocusSentinel by remember(show, showSubCommentPanel, loading, comments.size, focusOnLoadingSentinel) {
        derivedStateOf {
            show && !showSubCommentPanel && (focusOnLoadingSentinel || (loading && comments.isEmpty()))
        }
    }

    suspend fun requestCommentContentFocus() {
        focusRequester.requestFocusWithRetry()
        delay(80)
        focusRequester.requestFocusWithRetry()
    }

    suspend fun requestLoadingSentinelFocus() {
        loadingFocusRequester.requestFocusWithRetry()
        delay(80)
        loadingFocusRequester.requestFocusWithRetry()
    }

    val handleBack = {
        if (focusOnSidebar && showSidebar) {
            onHide()
        } else if (showSidebar) {
            focusOnSidebar = true
            scrollToCurrentEpisode = true
        } else {
            onHide()
        }
    }

    val showCommentImagePreview: (List<Picture>, Int) -> Unit = { pictures, index ->
        if (pictures.isNotEmpty()) {
            previewPictures = pictures
            previewPictureIndex = index.coerceIn(0, pictures.lastIndex)
            showImagePreview = true
        }
    }

    fun updateComment(updatedComment: Comment) {
        val commentIndex = rawComments.indexOfFirst { it.rpid == updatedComment.rpid }
        if (commentIndex >= 0) {
            rawComments[commentIndex] = updatedComment
        }
        if (selectedRootComment?.rpid == updatedComment.rpid) {
            selectedRootComment = updatedComment
        }
    }

    fun toggleCommentTranslation(comment: Comment) {
        if (translatingCommentIds.contains(comment.rpid)) return
        when {
            comment.showTranslation -> updateComment(comment.copy(showTranslation = false))
            comment.hasTranslatedContent -> updateComment(comment.copy(showTranslation = true))
            !comment.canTranslate -> Unit
            else -> {
                scope.launch {
                    translatingCommentIds.add(comment.rpid)
                    try {
                        val translatedComment = commentRepository.translateReply(comment)
                        if (translatedComment?.hasTranslatedContent == true) {
                            updateComment(translatedComment)
                        } else {
                            "翻译结果为空".toast(context)
                        }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        "翻译失败: ${e.message ?: "未知错误"}".toast(context)
                    } finally {
                        translatingCommentIds.remove(comment.rpid)
                    }
                }
            }
        }
    }

    BackHandler(enabled = show && !showSubCommentPanel && !showImagePreview) {
        handleBack()
    }

    // 初始化当前选中的剧集
    LaunchedEffect(allEpisodeItems, initialEpisodeId) {
        if (allEpisodeItems.isEmpty()) return@LaunchedEffect

        val currentEpisodeStillAvailable = allEpisodeItems.any {
            it.episode.id == currentEpisode?.id && it.episode.aid == currentEpisode?.aid
        }
        if (!currentEpisodeStillAvailable) {
            currentEpisode = allEpisodeItems
                .firstOrNull { it.episode.id == initialEpisodeId }
                ?.episode
                ?: allEpisodeItems.first().episode
        }
    }

    // 获取当前要加载评论的 aid
    val currentOid by remember(currentEpisode, oid) {
        derivedStateOf { currentEpisode?.aid ?: oid }
    }

    // 判断是否滚动到底部
    val isAtBottom by remember {
        derivedStateOf {
            listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index == comments.size - 1
        }
    }

    // 加载评论。由调用方 LaunchedEffect 直接持有，不再额外启动 composition scope job。
    suspend fun loadComments(reset: Boolean, targetOid: Long) {
        if (!reset && (loading || !hasNext)) return

        val requestGeneration = commentLoadOwner.claim()
        loading = true
        error = null
        if (reset) {
            rawComments.clear()
            pager = CommentPager()
            needsContinue = false
            hasNext = true
        }

        try {
            val requestPager = pager
            val apiType = Prefs.apiType
            val filter = currentCommentFilter()
            val visible: (Comment) -> Boolean = { !blocks.isBlocked(it.mid) && !filter.hides(it, description) }
            val data = requestPager.load(isVisible = visible) { page ->
                commentRepository.getComments(targetOid, type, CommentSort.Hot, page, apiType)
            }

            currentCoroutineContext().ensureActive()
            if (!commentLoadOwner.owns(requestGeneration)) return

            if (reset) {
                rawComments.clear()
            }
            rawComments.appendDistinctBy(data.comments) { it.rpid }
            needsContinue = data.hasNext && data.comments.none(visible)
            hasNext = data.hasNext
            loadedCommentOid = targetOid
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (commentLoadOwner.owns(requestGeneration)) {
                error = e.message ?: "加载失败"
            }
        } finally {
            if (commentLoadOwner.owns(requestGeneration)) {
                loading = false
            }
        }
    }

    // 显示时加载评论
    LaunchedEffect(show, currentOid) {
        if (show && loadedCommentOid != currentOid) {
            loadComments(reset = true, targetOid = currentOid)
        }
        if (!show) {
            commentLoadOwner.invalidate()
            loading = false
            hasRequestedFocus = false
            wasSubCommentPanelShown = false
            focusOnLoadingSentinel = false
            selectedCommentRpid = null
            selectedRootComment = null
            showSubCommentPanel = false
            // 重置边栏焦点状态，确保下次打开时焦点在评论列表
            focusOnSidebar = false
            scrollToCurrentEpisode = false
            pendingFocusToComments = false
        }
    }

    // 显示后请求焦点（初次显示时或子评论浮窗关闭后）
    LaunchedEffect(
        show,
        showSubCommentPanel,
        loading,
        comments.size,
        error,
        pendingFocusToComments,
        wasSubCommentPanelShown,
        hasRequestedFocus,
        shouldUseLoadingFocusSentinel,
        focusOnSidebar,
        selectedCommentIndex,
        selectedCommentRpid
    ) {
        if (show && !showSubCommentPanel) {
            val hasStableCommentTarget = comments.isNotEmpty() || error != null || !loading

            // 子评论浮窗刚关闭，需要恢复焦点到之前点击的评论
            if (wasSubCommentPanelShown && hasStableCommentTarget) {
                var restoredFocusToComment = false
                if (comments.isNotEmpty()) {
                    val matchedIndex = selectedCommentRpid?.let { rpid ->
                        comments.indexOfFirst { it.rpid == rpid }
                    } ?: -1
                    val targetIndex = (if (matchedIndex >= 0) matchedIndex else selectedCommentIndex)
                        .coerceIn(0, comments.lastIndex)
                    val targetCommentId = comments[targetIndex].rpid

                    // Keep the original viewport when possible. A delayed second request
                    // would undo a direction key pressed immediately after Back.
                    if (listState.layoutInfo.visibleItemsInfo.none { it.key == targetCommentId }) {
                        listState.scrollToItem(targetIndex)
                    }
                    withFrameNanos { }
                    restoredFocusToComment = commentFocusRequesters[targetCommentId]
                        ?.requestFocusWithRetry() == true
                }
                if (!restoredFocusToComment) {
                    focusRequester.requestFocusWithRetry()
                }
                focusOnLoadingSentinel = false
                hasRequestedFocus = true
                wasSubCommentPanelShown = false
            }
            // 切换剧集后优先由哨兵接管焦点，列表可用后再回到评论区
            else if (pendingFocusToComments) {
                if (loading && comments.isEmpty() && !focusOnSidebar && !focusOnLoadingSentinel) {
                    delay(80)
                    requestLoadingSentinelFocus()
                    focusOnLoadingSentinel = true
                    hasRequestedFocus = true
                } else if (hasStableCommentTarget) {
                    delay(100)
                    requestCommentContentFocus()
                    focusOnLoadingSentinel = false
                    hasRequestedFocus = true
                    pendingFocusToComments = false
                }
            }
            // 初次显示父评论浮窗，加载中先把焦点留在透明哨兵上
            else if (!hasRequestedFocus) {
                if (loading && comments.isEmpty() && !focusOnSidebar) {
                    delay(120)
                    requestLoadingSentinelFocus()
                    focusOnLoadingSentinel = true
                    hasRequestedFocus = true
                } else if (hasStableCommentTarget) {
                    delay(300) // 等待动画和渲染完成
                    requestCommentContentFocus()
                    focusOnLoadingSentinel = false
                    hasRequestedFocus = true
                }
            }
            // 加载完成后，把焦点从哨兵移交给评论区真实内容
            else if (focusOnLoadingSentinel && !focusOnSidebar && hasStableCommentTarget) {
                delay(100)
                requestCommentContentFocus()
                focusOnLoadingSentinel = false
            }
        }
    }

    // 懒加载：滚动到底部时加载更多
    LaunchedEffect(show, currentOid, isAtBottom, hasNext, comments.size) {
        if (show && isAtBottom && hasNext && !needsContinue && comments.isNotEmpty()) {
            loadComments(reset = false, targetOid = currentOid)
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
            visible = show && !showSubCommentPanel,
            enter = expandHorizontally(expandFrom = Alignment.End),
            exit = shrinkHorizontally(shrinkTowards = Alignment.End)
        ) {
            Surface(
                modifier = if (embedded) {
                    Modifier.fillMaxSize()
                } else {
                    Modifier
                        .fillMaxHeight()
                        .widthIn(
                            min = if (showSidebar) 600.dp else 320.dp,
                            max = if (showSidebar) 700.dp else 400.dp
                        )
                        .fillMaxWidth(if (showSidebar) 0.5f else 0.36f)
                        .clickable(enabled = true, onClick = {}) // 阻止点击穿透
                }
                    .onBackPressed { handleBack() },
                colors = SurfaceDefaults.colors(
                    containerColor = Color.Black.copy(alpha = 0.95f)
                ),
                shape = if (embedded) RectangleShape else CommentPanelShape
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // 左侧边栏 - 仅在有多个剧集时显示
                    if (showSidebar) {
                        EpisodeSidebar(
                            episodes = allEpisodeItems,
                            currentEpisode = currentEpisode,
                            onEpisodeSelected = { episodeItem ->
                            currentEpisode = episodeItem.episode
                            onEpisodeChange?.invoke(episodeItem.episode)
                            commentLoadOwner.invalidate()
                            loadedCommentOid = null
                            loading = false
                            rawComments.clear()
                            pager = CommentPager()
                            needsContinue = false
                            hasNext = true
                            error = null
                                // 切换剧集后将焦点移回评论列表
                                focusOnSidebar = false
                                scrollToCurrentEpisode = false
                                // 标记需要在评论加载完成后请求焦点
                                pendingFocusToComments = true
                            },
                            modifier = Modifier
                                .width(220.dp)
                                .fillMaxHeight(),
                            focusRequester = sidebarFocusRequester,
                            onFocusMoved = {
                                // 焦点返回评论列表
                                focusOnSidebar = false
                                scrollToCurrentEpisode = false
                                scope.launch {
                                    requestCommentContentFocus()
                                }
                            },
                            scrollToCurrent = scrollToCurrentEpisode
                        )
                    }

                    // 右侧评论列表区域
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // 标题栏
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "评论",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = Color.White
                                )
                                // 操作提示
                                Text(
                                    text = if (showSidebar) "左键返回顶部,返回键切换剧集" else "左键返回顶部",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.5f)
                                )
                                // 显示当前剧集
                                if (currentEpisode != null && showSidebar) {
                                    Text(
                                        text = generateEpisodeTitle(currentEpisode, ""),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White.copy(alpha = 0.7f)
                                    )
                                }
                            }
                            Text(
                                text = if (comments.isNotEmpty()) "${comments.size} 条" else "",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.7f)
                            )
                        }
                        // 透明哨兵，用于加载时先接管焦点
                        Box(
                            modifier = Modifier
                                .size(1.dp)
                                .alpha(0f)
                                .then(
                                    if (shouldUseLoadingFocusSentinel) {
                                        Modifier
                                            .focusRequester(loadingFocusRequester)
                                            .focusable()
                                            .onPreviewKeyEvent { event ->
                                                when {
                                                    event.isKeyDown() && event.isDpadLeft() && showSidebar -> {
                                                        focusOnSidebar = true
                                                        scrollToCurrentEpisode = true
                                                        true
                                                    }

                                                    event.isKeyDown() && event.isDpadLeft() -> true

                                                    event.isKeyDown() && event.isDpadDown() -> {
                                                        if (comments.isNotEmpty() || error != null || !loading) {
                                                            scope.launch { requestCommentContentFocus() }
                                                        }
                                                        true
                                                    }

                                                    event.isKeyDown() && event.key == Key.DirectionUp -> true
                                                    event.isKeyDown() && event.key == Key.DirectionRight -> true
                                                    else -> false
                                                }
                                            }
                                    } else {
                                        Modifier
                                    }
                                )
                        )

                        // 评论列表
                        if (error != null || (comments.isEmpty() && !loading)) {
                            Column(
                                modifier = Modifier.weight(1f).fillMaxWidth()
                                    .focusRequester(focusRequester)
                                    .then(if (!hasNext && error == null) Modifier.focusable() else Modifier),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                val emptyText = if (rawComments.isEmpty() && !hasNext) "暂无评论" else "本页没有可显示的评论"
                                Text(
                                    text = error ?: emptyText,
                                    color = if (error != null) Color.Red else Color.White.copy(alpha = 0.5f),
                                    modifier = Modifier.padding(16.dp)
                                )
                                if (hasNext) {
                                    androidx.tv.material3.Button(onClick = { scope.launch { loadComments(false, currentOid) } }) {
                                        Text(if (error != null) "重试" else "加载更多")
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
                                            event.isKeyDown() && event.isDpadLeft() -> {
                                                scope.launch {
                                                    listState.scrollToItem(0)
                                                    // 滚动后重新请求焦点，使焦点移到第一条评论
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
                                                val lastCommentIndex = comments.lastIndex
                                                val isLastCommentVisible = lastVisibleItem != null &&
                                                    lastVisibleItem.index >= lastCommentIndex
                                                val isFocusedOnLastComment = focusedCommentIndex == lastCommentIndex

                                                // 只有最后一条评论已经获得焦点时，才阻止焦点继续移出列表
                                                if (!needsContinue && comments.isNotEmpty() && isLastCommentVisible && isFocusedOnLastComment) {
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
                                items = comments,
                                key = { _, it -> it.rpid }
                            ) { index, comment ->
                                val itemFocusRequester = remember(comment.rpid) { FocusRequester() }
                                DisposableEffect(comment.rpid, itemFocusRequester) {
                                    commentFocusRequesters[comment.rpid] = itemFocusRequester
                                    onDispose {
                                        if (commentFocusRequesters[comment.rpid] === itemFocusRequester) {
                                            commentFocusRequesters.remove(comment.rpid)
                                        }
                                    }
                                }
                                CommentItem(
                                    comment = comment,
                                    isTranslating = translatingCommentIds.contains(comment.rpid),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .focusRequester(itemFocusRequester)
                                        .onFocusChanged { focusState ->
                                            if (focusState.hasFocus) {
                                                focusedCommentIndex = index
                                            }
                                        },
                                    onClick = {
                                        // 只有有子评论时才能点击打开子评论浮窗
                                        if (comment.repliesCount > 0) {
                                            selectedCommentIndex = index
                                            selectedCommentRpid = comment.rpid
                                            selectedRootComment = comment
                                            wasSubCommentPanelShown = true
                                            showSubCommentPanel = true
                                        }
                                    },
                                    onLongClick = {
                                        showCommentImagePreview(comment.pictures, 0)
                                    },
                                    onTranslateToggle = {
                                        toggleCommentTranslation(comment)
                                    }
                                )
                            }

                            // 加载状态
                            if (loading) {
                                item {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(16.dp),
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        LoadingTip()
                                    }
                                }
                            }

                            if (needsContinue && !loading) {
                                item {
                                    androidx.tv.material3.Button(onClick = { scope.launch { loadComments(false, currentOid) } }) {
                                        Text("继续加载")
                                    }
                                }
                            }

                            // 没有更多了
                            if (!hasNext && comments.isNotEmpty()) {
                                item {
                                    Text(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(16.dp),
                                        text = "没有更多评论了",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White.copy(alpha = 0.5f)
                                    )
                                }
                            }
                        }
                    }

                    // 底部提示
                    Spacer(modifier = Modifier.height(8.dp))
                } // Column (右侧评论列表区域) 结束
            } // Row 结束
        } // Surface 结束
        } // AnimatedVisibility 结束
    } // Box 结束

    // 子评论浮窗
    if (selectedRootComment != null) {
        SubCommentPanel(
            type = type,
            description = description,
            modifier = if (embedded) modifier else Modifier,
            show = show && showSubCommentPanel,
            oid = currentOid,
            rootId = selectedRootComment!!.rpid,
            rootComment = selectedRootComment!!,
            onHide = {
                // A second Back can reach the old focus target before the next frame.
                if (showSubCommentPanel) {
                    showSubCommentPanel = false
                    selectedRootComment = null
                } else {
                    handleBack()
                }
            },
            embedded = embedded
        )
    }

    CommentImagePreviewDialog(
        show = showImagePreview,
        pictures = previewPictures,
        initialIndex = previewPictureIndex,
        onDismissRequest = { showImagePreview = false }
    )
}

/**
 * 选集侧边栏项数据类
 */
private data class EpisodeItem(
    val episode: Episode,
    val sectionTitle: String,
    val index: Int
)

/**
 * 生成剧集标题
 */
private fun generateEpisodeTitle(
    episode: Episode?,
    sectionTitle: String
): String {
    if (episode == null) return ""

    return if (episode.longTitle.isNotEmpty()) {
        runCatching {
            "第 ${episode.title.toInt()} 集 "
        }.getOrDefault("") + episode.longTitle
    } else if (sectionTitle == "正片") {
        runCatching {
            "第 ${episode.title.toInt()} 集"
        }.getOrDefault(episode.title)
    } else {
        episode.title
    }
}

/**
 * 选集侧边栏组件
 */
@Composable
private fun EpisodeSidebar(
    episodes: List<EpisodeItem>,
    currentEpisode: Episode?,
    onEpisodeSelected: (EpisodeItem) -> Unit,
    modifier: Modifier = Modifier,
    focusRequester: FocusRequester,
    onFocusMoved: () -> Unit = {},
    scrollToCurrent: Boolean = false
) {
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    // 为每个剧集项创建独立的 FocusRequester
    val itemFocusRequesters = remember(episodes.size) {
        List(episodes.size) { FocusRequester() }
    }

    // 计算在 LazyColumn 中的实际索引（考虑章节标题）
    fun calculateLazyColumnIndex(episodes: List<EpisodeItem>, episodeIndex: Int): Int {
        if (episodeIndex < 0 || episodes.isEmpty()) return 0
        var actualIndex = 0
        var lastSectionTitle = ""
        // 遍历到目标索引之前的所有项
        for (i in 0 until episodeIndex) {
            if (episodes[i].sectionTitle != lastSectionTitle) {
                lastSectionTitle = episodes[i].sectionTitle
                actualIndex++  // 章节标题占一个索引
            }
            actualIndex++  // 剧集项占一个索引
        }
        // 检查目标项本身是否有新章节标题
        if (episodes[episodeIndex].sectionTitle != lastSectionTitle) {
            actualIndex++  // 目标项的章节标题
        }
        return actualIndex  // 返回剧集项的正确索引
    }

    // 初始化时滚动到当前选中的剧集（只滚动，不请求焦点）
    LaunchedEffect(currentEpisode, episodes) {
        val index = episodes.indexOfFirst { it.episode.id == currentEpisode?.id }
        if (index >= 0) {
            val actualIndex = calculateLazyColumnIndex(episodes, index)
            listState.scrollToItem(maxOf(0, actualIndex - 2))
        }
    }

    // 当 scrollToCurrent 变为 true 时，直接请求焦点到当前剧集（位置已由初始化 LaunchedEffect 处理）
    LaunchedEffect(scrollToCurrent) {
        if (scrollToCurrent) {
            delay(50) // 短暂等待确保布局就绪
            val index = episodes.indexOfFirst { it.episode.id == currentEpisode?.id }
            if (index >= 0) {
                // 直接请求焦点到当前选中的剧集项
                itemFocusRequesters.getOrNull(index)?.requestFocus()
            } else {
                // 没有找到当前剧集，焦点到第一个剧集
                itemFocusRequesters.firstOrNull()?.requestFocus()
            }
        }
    }

    LazyColumn(
        modifier = modifier.focusRequester(focusRequester),
        state = listState,
        verticalArrangement = Arrangement.spacedBy(4.dp),
        contentPadding = PaddingValues(vertical = 8.dp)
    ) {
        // 按章节分组显示
        var lastSectionTitle = ""

        episodes.forEachIndexed { index, item ->
            // 章节标题
            if (item.sectionTitle != lastSectionTitle) {
                lastSectionTitle = item.sectionTitle
                item {
                    Text(
                        text = item.sectionTitle,
                        style = MaterialTheme.typography.titleSmall,
                        color = Color.White.copy(alpha = 0.7f),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            // 剧集按钮
            item {
                val isSelected = item.episode.id == currentEpisode?.id
                EpisodeSidebarItem(
                    episode = item.episode,
                    sectionTitle = item.sectionTitle,
                    isSelected = isSelected,
                    onClick = { onEpisodeSelected(item) },
                    onBackKeyPressed = onFocusMoved,
                    focusRequester = itemFocusRequesters[index]
                )
            }
        }
    }
}

/**
 * 选集侧边栏单项组件
 */
@Composable
private fun EpisodeSidebarItem(
    episode: Episode,
    sectionTitle: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    onBackKeyPressed: () -> Unit = {},
    focusRequester: FocusRequester = remember { FocusRequester() }
) {
    val borderColor = if (isSelected) Color(0xFFE39B17) else null
    val context = LocalContext.current

    Surface(
        modifier = Modifier.focusRequester(focusRequester),
        onClick = onClick,
        colors = ClickableSurfaceDefaults.colors(
            containerColor = if (isSelected) {
                Color.White.copy(alpha = 0.15f)
            } else {
                Color.Transparent
            },
            focusedContainerColor = if (isSelected) {
                Color.White.copy(alpha = 0.15f)
            } else {
                Color.Transparent
            }
        ),
        scale = ClickableSurfaceDefaults.scale(
            focusedScale = 1f
        ),
        border = ClickableSurfaceDefaults.border(
            border = borderColor?.let {
                Border(border = BorderStroke(width = 2.dp, color = it))
            } ?: Border.None,
            focusedBorder = Border(
                border = BorderStroke(width = 2.dp, color = MaterialTheme.colorScheme.primary),
                shape = MaterialTheme.shapes.small
            )
        ),
        shape = ClickableSurfaceDefaults.shape(shape = MaterialTheme.shapes.small)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // 剧集封面缩略图
            AsyncImage(
                modifier = Modifier
                    .size(48.dp)
                    .clip(MaterialTheme.shapes.extraSmall),
                model = ImageRequest.Builder(context)
                    .data(episode.cover)
                    .build(),
                contentDescription = null,
                contentScale = ContentScale.Crop
            )

            // 剧集标题
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = generateEpisodeTitle(episode, sectionTitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (episode.longTitle.isNotEmpty()) {
                    Text(
                        text = episode.longTitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.6f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

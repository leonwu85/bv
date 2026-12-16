package dev.aaa1115910.bv.component

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Article
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import dev.aaa1115910.biliapi.repositories.OpusCard
import dev.aaa1115910.bv.util.requestFocusWithRetry
import dev.aaa1115910.bv.viewmodel.user.OpusSpaceViewModel
import kotlin.math.absoluteValue
import org.koin.androidx.compose.koinViewModel

internal fun collectionOrder(cards: List<OpusCard>, reversed: Boolean): List<OpusCard> =
    if (reversed) cards.asReversed() else cards

internal fun collectionAnchor(
    cards: List<OpusCard>, focusedId: Long?, firstVisible: Int
): Long? = cards.firstOrNull { it.id == focusedId }?.id ?: cards.getOrNull(firstVisible)?.id

@Composable
fun OpusBrowser(mid: Long, tv: Boolean, onBack: () -> Unit, onOpen: (String) -> Unit, viewModel: OpusSpaceViewModel = koinViewModel()) {
    LaunchedEffect(mid) { viewModel.initialize(mid) }
    val collection = viewModel.selectedCollection
    val mainGrid = rememberLazyGridState()
    val grid = if (collection == null) mainGrid else key(collection.id) { rememberLazyGridState() }
    val focus = remember { FocusRequester() }
    var reversed by rememberSaveable(mid, collection?.id) { mutableStateOf(false) }
    var lastArticle by remember(mid, collection?.id) { mutableStateOf<Long?>(null) }
    var restoreCollection by remember(mid) { mutableStateOf<Long?>(null) }
    val cards = if (collection == null) viewModel.items else collectionOrder(viewModel.collectionItems, reversed)
    val back = {
        if (collection == null) onBack() else {
            if (tv) restoreCollection = collection.id
            viewModel.selectCollection(null)
        }
    }
    BackHandler(onBack = back)
    LaunchedEffect(mid, collection?.id) {
        if (tv && restoreCollection == null) focus.requestFocusWithRetry()
    }
    val articleFocus = remember { FocusRequester() }
    // Wait for the keyed item to be attached after the grid reorders.
    var pendingId by remember(mid, collection?.id) { mutableStateOf<Long?>(null) }
    LaunchedEffect(pendingId, reversed) {
        val id = pendingId ?: return@LaunchedEffect
        val index = cards.indexOfFirst { it.id == id }
        if (index >= 0) {
            grid.scrollToItem(index)
            if (tv) {
                withFrameNanos { }
                if (!articleFocus.requestFocusWithRetry()) focus.requestFocusWithRetry()
            }
        }
        pendingId = null
    }
    fun reverseOrder() {
        pendingId = collectionAnchor(cards, lastArticle, grid.firstVisibleItemIndex)
        reversed = !reversed
    }
    val canSort = collection != null && cards.size > 1
    Surface(Modifier.fillMaxSize().onPreviewKeyEvent { event ->
        if (tv && canSort && event.key == Key.Menu) {
            if (event.type == KeyEventType.KeyUp && !event.nativeKeyEvent.isCanceled) reverseOrder()
            true
        } else false
    }) {
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()
            .padding(horizontal = if (tv) 32.dp else 12.dp, vertical = if (tv) 20.dp else 6.dp)) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                if (tv) OpusAction("返回", true, Modifier.focusRequester(focus), back)
                else IconButton(onClick = back) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "返回") }
                Column(Modifier.weight(1f)) {
                    Text(collection?.title?.ifBlank { "文集" } ?: "图文与文集",
                        style = if (tv) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.titleLarge,
                        maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Bold)
                    if (collection != null && cards.isNotEmpty()) {
                        val order = if (reversed) "倒序" else "正序"
                        Text(buildString {
                            append("共 ${cards.size} 篇")
                            if (canSort) append(" · $order")
                            if (canSort && tv) append("    菜单键切换顺序")
                        }, color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodyMedium)
                    }
                }
                if (canSort) {
                    OpusAction(if (reversed) "切为正序" else "切为倒序", tv) {
                        reverseOrder()
                    }
                }
            }
            BoxWithConstraints(Modifier.weight(1f)) {
                val gap = if (tv) 16.dp else 12.dp
                val available = maxWidth - 8.dp
                val minWidth = if (collection != null) 360.dp else if (tv) 190.dp else 140.dp
                val columns = ((available + gap) / (minWidth + gap)).toInt().coerceAtLeast(1)
                val groups = viewModel.collections
                LazyVerticalGrid(
                    columns = GridCells.Fixed(columns), state = grid,
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(gap),
                    verticalArrangement = Arrangement.spacedBy(gap)
                ) {
                    if (collection == null && groups.isNotEmpty()) {
                        item(key = "collections", span = { GridItemSpan(maxLineSpan) }) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("文集", Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
                                if (groups.size > columns) OpusAction(
                                    if (viewModel.expanded) "收起文集" else "查看全部 ${groups.size} 个", tv
                                ) { viewModel.expanded = !viewModel.expanded }
                            }
                        }
                        items(if (viewModel.expanded) groups else groups.take(columns), key = { "collection:${it.id}" }) { card ->
                            val opener = remember { FocusRequester() }
                            CollectionCard(card, tv, Modifier.focusRequester(opener)) { viewModel.selectCollection(card) }
                            LaunchedEffect(restoreCollection) {
                                if (restoreCollection == card.id) {
                                    withFrameNanos { }
                                    if (!opener.requestFocusWithRetry()) focus.requestFocusWithRetry()
                                    restoreCollection = null
                                }
                            }
                        }
                        item(key = "articles", span = { GridItemSpan(maxLineSpan) }) {
                            Text("全部图文", Modifier.padding(top = 6.dp), style = MaterialTheme.typography.titleLarge)
                        }
                    }
                    itemsIndexed(cards, key = { _, card -> "opus:${card.id}" }) { index, card ->
                        val target = Modifier.then(if (tv && pendingId == card.id) Modifier.focusRequester(articleFocus) else Modifier)
                            .onFocusChanged { if (it.hasFocus) lastArticle = card.id }
                        if (collection != null) {
                            ArticleRow(card, collectionNumber(index, cards.size, reversed), tv, target) { onOpen(card.url) }
                        } else {
                            ArticleCard(card, tv) { onOpen(card.url) }
                        }
                    }
                    // The empty state must not become the scroll anchor when the first page arrives.
                    val empty = cards.isEmpty() && (collection != null || groups.isEmpty())
                    item(key = if (empty) "empty" else "footer", span = { GridItemSpan(maxLineSpan) }) {
                        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            if (viewModel.loading) LinearProgressIndicator(Modifier.fillMaxWidth())
                            viewModel.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                            if (!viewModel.loading && cards.isEmpty() && viewModel.error == null) {
                                Icon(Icons.AutoMirrored.Rounded.MenuBook, null, Modifier.padding(top = 32.dp).size(48.dp),
                                    tint = MaterialTheme.colorScheme.primary)
                                Text(if (collection == null) "暂无图文" else "文集暂无文章")
                            }
                            if (!viewModel.loading && (viewModel.error != null || collection == null && viewModel.hasMore)) {
                                OpusAction(if (viewModel.error == null) "加载更多" else "重试", tv) { viewModel.load() }
                            }
                        }
                    }
                }
            }
        }
    }
}

internal fun collectionNumber(index: Int, count: Int, reversed: Boolean): Int =
    if (reversed) count - index else index + 1

private val coverColors = listOf(
    Color(0xFF705189), Color(0xFF256A71), Color(0xFF9B5057), Color(0xFF395582)
)

@Composable
private fun CollectionCard(card: OpusCard, tv: Boolean, modifier: Modifier, onClick: () -> Unit) {
    BrowserTile(tv, onClick, modifier.fillMaxWidth()) {
        Column {
            Box(Modifier.fillMaxWidth().height(if (tv) 88.dp else 80.dp)) {
                Cover(card, collection = true)
                Box(Modifier.fillMaxHeight().padding(start = 12.dp).width(2.dp).background(Color.White.copy(alpha = 0.32f)))
            }
            ArticleCaption(card, lines = 1)
        }
    }
}

@Composable
private fun Cover(card: OpusCard, collection: Boolean) {
    val tint = coverColors[(card.id % coverColors.size).toInt().absoluteValue]
    Box(Modifier.fillMaxSize().background(Brush.linearGradient(listOf(tint, Color(0xFF222334)))),
        contentAlignment = Alignment.Center) {
        Icon(if (collection) Icons.AutoMirrored.Rounded.MenuBook else Icons.AutoMirrored.Rounded.Article, null,
            modifier = Modifier.size(if (collection) 38.dp else 30.dp), tint = Color.White.copy(alpha = 0.8f))
        if (card.cover.isNotBlank()) AsyncImage(
            model = card.cover, contentDescription = null,
            modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop
        )
    }
}

@Composable
private fun ArticleCaption(card: OpusCard, lines: Int, modifier: Modifier = Modifier) {
    Column(modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(card.title.ifBlank { "未命名" }, maxLines = lines, overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        if (card.subtitle.isNotBlank()) Text(card.subtitle, maxLines = 1, overflow = TextOverflow.Ellipsis,
            color = LocalContentColor.current.copy(alpha = 0.78f), style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun ArticleCard(card: OpusCard, tv: Boolean, onClick: () -> Unit) {
    BrowserTile(tv, onClick, Modifier.fillMaxWidth()) {
        Column {
            Box(Modifier.fillMaxWidth().aspectRatio(1.9f)) { Cover(card, collection = false) }
            ArticleCaption(card, lines = 2)
        }
    }
}

@Composable
private fun ArticleRow(card: OpusCard, number: Int, tv: Boolean, modifier: Modifier, onClick: () -> Unit) {
    BrowserTile(tv, onClick, modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().heightIn(min = if (tv) 84.dp else 74.dp)
            .padding(start = 14.dp, end = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(number.toString().padStart(2, '0'), style = MaterialTheme.typography.titleLarge,
                color = LocalContentColor.current.copy(alpha = 0.7f))
            ArticleCaption(card, lines = 2, modifier = Modifier.weight(1f))
            if (card.cover.isNotBlank()) {
                Box(Modifier.size(if (tv) 64.dp else 56.dp).clip(RoundedCornerShape(10.dp))) {
                    Cover(card, collection = false)
                }
            }
        }
    }
}

@Composable
fun OpusAction(text: String, tv: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    if (tv) androidx.tv.material3.Button(onClick = onClick, modifier = modifier) { androidx.tv.material3.Text(text) }
    else TextButton(onClick = onClick, modifier = modifier) { Text(text) }
}

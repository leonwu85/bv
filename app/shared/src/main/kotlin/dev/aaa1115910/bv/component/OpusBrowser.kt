package dev.aaa1115910.bv.component

import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.focus.onFocusChanged
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import dev.aaa1115910.biliapi.repositories.OpusCard
import dev.aaa1115910.bv.viewmodel.user.OpusSpaceViewModel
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
        if (tv && restoreCollection == null) focus.requestFocus()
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
                if (grid.layoutInfo.visibleItemsInfo.any { it.key == "opus:$id" }) articleFocus.requestFocus()
            }
        }
        pendingId = null
    }
    Surface(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(if (tv) 28.dp else 16.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                OpusAction("返回", tv, Modifier.focusRequester(focus), back)
                Text(collection?.title ?: "图文与文集", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f).padding(vertical = 10.dp))
                if (collection != null && cards.size > 1) {
                    OpusAction(if (reversed) "切为正序" else "切为倒序", tv) {
                        pendingId = collectionAnchor(cards, lastArticle, grid.firstVisibleItemIndex)
                        reversed = !reversed
                    }
                }
            }
            BoxWithConstraints(Modifier.weight(1f)) {
                val minWidth = if (tv) 180.dp else 140.dp
                val columns = (maxWidth / (minWidth + 12.dp)).toInt().coerceAtLeast(1)
                LazyVerticalGrid(columns = GridCells.Adaptive(minWidth), state = grid,
                    horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (collection == null && viewModel.collections.isNotEmpty()) {
                        item(span = { GridItemSpan(maxLineSpan) }) { Text("文集", style = MaterialTheme.typography.titleMedium) }
                        items(if (viewModel.expanded) viewModel.collections else viewModel.collections.take(columns), key = { "collection:${it.id}" }) { card ->
                            val opener = remember { FocusRequester() }
                            OpusBrowserCard(card, tv, Modifier.focusRequester(opener)) { viewModel.selectCollection(card) }
                            LaunchedEffect(restoreCollection) {
                                if (restoreCollection == card.id) {
                                    withFrameNanos { }
                                    opener.requestFocus()
                                    restoreCollection = null
                                }
                            }
                        }
                        if (viewModel.collections.size > columns) item(span = { GridItemSpan(maxLineSpan) }) {
                            OpusAction(if (viewModel.expanded) "收起文集" else "展开全部 ${viewModel.collections.size} 个文集", tv) { viewModel.expanded = !viewModel.expanded }
                        }
                        item(span = { GridItemSpan(maxLineSpan) }) { Text("全部图文", style = MaterialTheme.typography.titleMedium) }
                    }
                    items(cards, key = { "opus:${it.id}" }) { card ->
                        val modifier = if (tv && collection != null) {
                            Modifier.then(if (pendingId == card.id) Modifier.focusRequester(articleFocus) else Modifier)
                                .onFocusChanged { if (it.hasFocus) lastArticle = card.id }
                        } else Modifier
                        OpusBrowserCard(card, tv, modifier) { onOpen(card.url) }
                    }
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (viewModel.loading) LinearProgressIndicator(Modifier.fillMaxWidth())
                            viewModel.error?.let { Text(it) }
                            if (!viewModel.loading && cards.isEmpty() && viewModel.error == null) Text("暂无图文")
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

@Composable
private fun OpusBrowserCard(card: OpusCard, tv: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val content: @Composable () -> Unit = {
        Column {
            if (card.cover.isNotBlank()) AsyncImage(model = card.cover, contentDescription = null,
                modifier = Modifier.fillMaxWidth().aspectRatio(1.35f), contentScale = ContentScale.Crop)
            Column(Modifier.padding(12.dp)) {
                Text(card.title, maxLines = 2, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleSmall)
                if (card.subtitle.isNotBlank()) Text(card.subtitle, maxLines = 2, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
    if (tv) androidx.tv.material3.Surface(onClick = onClick, modifier = modifier.fillMaxWidth()) { content() }
    else Card(onClick = onClick, modifier = modifier.fillMaxWidth()) { content() }
}

@Composable
fun OpusAction(text: String, tv: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    if (tv) androidx.tv.material3.Button(onClick = onClick, modifier = modifier) { androidx.tv.material3.Text(text) }
    else TextButton(onClick = onClick, modifier = modifier) { Text(text) }
}

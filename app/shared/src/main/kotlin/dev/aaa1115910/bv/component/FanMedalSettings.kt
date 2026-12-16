package dev.aaa1115910.bv.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Stars
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.aaa1115910.biliapi.repositories.FanMedal
import dev.aaa1115910.biliapi.repositories.FanMedalApi
import dev.aaa1115910.biliapi.repositories.LiveAccount
import dev.aaa1115910.biliapi.repositories.LiveRepository
import dev.aaa1115910.biliapi.repositories.MedalVisibility
import dev.aaa1115910.bv.repository.*
import dev.aaa1115910.bv.util.requestFocusWithRetry
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import org.koin.compose.getKoin

@Composable
fun FanMedalSettings(tv: Boolean, modifier: Modifier = Modifier) {
    val user = getKoin().get<UserRepository>()
    val api = getKoin().get<LiveRepository>().medals
    val account = remember(user.uid, user.isLogin, user.sessData, user.biliJct) { user.liveAccount() }
    if (account == null) {
        MedalPlaceholder("登录后可管理直播粉丝勋章", modifier)
        return
    }
    key(account) { MedalList(modifier, tv, account, user, api) }
}

@Composable
private fun MedalList(
    modifier: Modifier, tv: Boolean, account: LiveAccount, user: UserRepository, api: FanMedalApi
) {
    val settings = remember { LiveAccountSettings(account.uid) }
    val autoWear by settings.autoWear.collectAsState(false)
    val scope = rememberCoroutineScope()
    var medals by remember { mutableStateOf<List<FanMedal>>(emptyList()) }
    var visibility by remember { mutableStateOf<MedalVisibility?>(null) }
    var next by remember { mutableIntStateOf(1) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var deleting by remember { mutableStateOf<FanMedal?>(null) }

    val list = rememberLazyListState()
    val restore = remember { FocusRequester() }
    val options = remember { FocusRequester() }
    var pending by remember { mutableStateOf<Long?>(null) }
    var moreFocused by remember { mutableStateOf(false) }
    var focusedOwner by remember { mutableStateOf<Long?>(null) }
    var optionsOpen by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf<FanMedal?>(null) }

    LaunchedEffect(pending) {
        val owner = pending ?: return@LaunchedEffect
        val index = medals.indexOfFirst { it.owner == owner }
        if (index >= 0) {
            if (list.layoutInfo.visibleItemsInfo.none { it.key == owner }) list.scrollToItem(index)
            withFrameNanos { }
            restore.requestFocusWithRetry()
        } else options.requestFocusWithRetry()
        pending = null
    }

    fun perform(action: suspend () -> Unit) {
        if (busy || !user.matches(account)) return
        busy = true
        error = null
        scope.launch {
            try {
                if (user.matches(account)) action()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                error = "操作失败，请刷新后重试"
            } finally {
                busy = false
            }
        }
    }

    fun load(page: Int) = perform {
        val data = api.page(account, page)
        if (!user.matches(account)) return@perform
        val previous = if (page == 1) emptyList() else medals
        val updated = (previous + data.medals).distinctBy { it.owner }
        if (tv && page > 1 && moreFocused) {
            // Keep focus inside the panel while the footer disappears and the new rows attach.
            options.requestFocusWithRetry()
            pending = updated.getOrNull(previous.size)?.owner ?: updated.lastOrNull()?.owner
        }
        medals = updated
        next = if (data.hasMore && medals.size > previous.size) page + 1 else 0
        if (page == 1) {
            visibility = null
            visibility = api.visibility(account)
        }
    }

    suspend fun resolve(item: FanMedal): FanMedal {
        val resolved = if (item.id > 0 && item.name.isNotBlank()) item else api.lookup(account, item.owner)
        check(resolved != null && resolved.id > 0 && resolved.name.isNotBlank() && user.matches(account))
        return resolved
    }

    LaunchedEffect(account) { load(1) }
    val colors = MaterialTheme.colorScheme
    Column(modifier.fillMaxSize().padding(horizontal = if (tv) 20.dp else 16.dp)) {
        Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                if (tv) Text("粉丝勋章", style = MaterialTheme.typography.headlineMedium)
                Text("UID ${account.uid}", style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant, maxLines = 1)
            }
            OpusAction("刷新", tv) { load(1) }
        }
        BrowserTile(tv, onClick = { optionsOpen = true }, modifier = Modifier.focusRequester(options)) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(Icons.Rounded.Tune, null, Modifier.size(20.dp))
                Text("佩戴与展示", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                Text(if (autoWear) "自动佩戴已开启" else "自动佩戴已关闭",
                    style = MaterialTheme.typography.bodySmall, color = LocalContentColor.current.copy(alpha = 0.8f))
                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, Modifier.size(20.dp))
            }
        }
        Box(Modifier.fillMaxWidth().height(6.dp), contentAlignment = Alignment.BottomCenter) {
            if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
        }
        if (!optionsOpen) error?.let { Text(it, color = colors.error) }
        if (medals.isEmpty() && next == 0) {
            MedalPlaceholder("暂无粉丝勋章", Modifier.weight(1f))
        } else {
            LazyColumn(
                Modifier.fillMaxWidth().weight(1f), state = list,
                contentPadding = PaddingValues(horizontal = 3.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(medals, key = { it.owner }) { item ->
                    BrowserTile(tv, onClick = { if (!busy) selected = item },
                        modifier = Modifier
                            .onFocusChanged {
                                if (it.hasFocus) focusedOwner = item.owner
                                else if (focusedOwner == item.owner) focusedOwner = null
                            }
                            .then(if (pending == item.owner) Modifier.focusRequester(restore) else Modifier)
                    ) {
                        MedalRow(item, tv)
                    }
                }
                if (next > 1) item(key = "more") {
                    OpusAction("加载更多", tv, Modifier.fillMaxWidth().onFocusChanged { moreFocused = it.hasFocus }) {
                        load(next)
                    }
                }
            }
        }
    }
    if (optionsOpen) {
        val first = remember { FocusRequester() }
        AlertDialog(
            onDismissRequest = { optionsOpen = false },
            title = { Text("佩戴与展示") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    MedalSwitch("进房自动佩戴", autoWear, tv, Modifier.focusRequester(first)) {
                        perform { settings.setAutoWear(!autoWear) }
                    }
                    LaunchedEffect(Unit) { if (tv) first.requestFocusWithRetry() }
                    Text("在本机进入直播间时，自动佩戴该主播的勋章。仅当前账号生效。")
                    visibility?.let { current ->
                        MedalSwitch("在空间公开佩戴的勋章", current.space, tv) {
                            perform {
                                api.setVisibility(account, false, !current.space)
                                visibility = current.copy(space = !current.space)
                            }
                        }
                        if (current.space) MedalSwitch("勋章墙展示全部勋章", current.wall, tv) {
                            perform {
                                api.setVisibility(account, true, !current.wall)
                                visibility = current.copy(wall = !current.wall)
                            }
                        }
                    }
                    error?.let { Text(it, color = colors.error) }
                }
            },
            confirmButton = { OpusAction("完成", tv) { optionsOpen = false } }
        )
    }
    selected?.let { item ->
        val primary = remember { FocusRequester() }
        AlertDialog(
            onDismissRequest = { selected = null },
            title = { Text(item.name.ifBlank { "粉丝勋章" }) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("${item.anchor} · Lv.${item.level}")
                    OpusAction(if (item.wearing) "摘下勋章" else "佩戴勋章", tv,
                        Modifier.fillMaxWidth().focusRequester(primary)) {
                        selected = null
                        perform {
                            if (item.wearing) api.takeOff(account) else api.wear(account, resolve(item).id)
                            medals = medals.map { it.copy(wearing = it.owner == item.owner && !item.wearing) }
                        }
                    }
                    LaunchedEffect(Unit) { if (tv) primary.requestFocusWithRetry() }
                    OpusAction("删除勋章", tv, Modifier.fillMaxWidth()) {
                        selected = null
                        perform { deleting = resolve(item).copy(anchor = item.anchor) }
                    }
                }
            },
            confirmButton = { OpusAction("取消", tv) { selected = null } }
        )
    }
    deleting?.let { item ->
        var reviewed by remember(item) { mutableStateOf(false) }
        val cancel = remember { FocusRequester() }
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text(if (reviewed) "确认永久删除？" else "删除粉丝勋章？") },
            text = { Text("${item.anchor}（UID ${item.owner}）的「${item.name}」勋章将被删除，等级、亲密度和相关权益会清空，无法恢复。") },
            dismissButton = {
                OpusAction("取消", tv, Modifier.focusRequester(cancel)) { deleting = null }
                LaunchedEffect(reviewed) { if (tv) cancel.requestFocusWithRetry() }
            },
            confirmButton = {
                OpusAction(if (reviewed) "永久删除" else "我已了解，继续", tv) {
                    if (!reviewed) reviewed = true else {
                        deleting = null
                        perform {
                            api.delete(account, item.id)
                            // Removal shifts the offsets of subsequent pages.
                            val index = medals.indexOfFirst { it.owner == item.owner }
                            val page = try {
                                api.page(account, 1)
                            } catch (e: CancellationException) {
                                throw e
                            } catch (_: Exception) {
                                error = "勋章已删除，请刷新列表"
                                null
                            }
                            if (!user.matches(account)) return@perform
                            val updated = (page?.medals ?: medals).filterNot { it.owner == item.owner }
                            if (tv && focusedOwner == item.owner) {
                                options.requestFocusWithRetry()
                                pending = medalNeighbour(updated, index)
                            }
                            medals = updated
                            if (page != null) next = if (page.hasMore) 2 else 0
                        }
                    }
                }
            }
        )
    }
}

internal fun medalNeighbour(medals: List<FanMedal>, index: Int): Long? =
    medals.getOrNull(index.coerceAtMost(medals.lastIndex))?.owner

@Composable
private fun MedalPlaceholder(message: String, modifier: Modifier) {
    Column(modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically)) {
        Icon(Icons.Rounded.Stars, null, Modifier.size(56.dp), tint = MaterialTheme.colorScheme.primary)
        Text(message, style = MaterialTheme.typography.titleMedium)
    }
}

@Composable
private fun MedalSwitch(label: String, checked: Boolean, tv: Boolean, modifier: Modifier = Modifier, toggle: () -> Unit) {
    BrowserTile(tv, toggle, modifier) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
            Switch(checked = checked, onCheckedChange = null)
        }
    }
}

@Composable
private fun MedalRow(item: FanMedal, tv: Boolean) {
    val ink = LocalContentColor.current
    val muted = ink.copy(alpha = 0.78f)
    val gradient = when {
        item.level >= 21 -> listOf(Color(0xFF8943A6), Color(0xFFAD3968))
        item.level >= 11 -> listOf(Color(0xFF3955B3), Color(0xFF267397))
        else -> listOf(Color(0xFF167669), Color(0xFF256782))
    }
    Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(Modifier.background(Brush.linearGradient(gradient), RoundedCornerShape(12.dp))
            .size(if (tv) 54.dp else 48.dp), horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center) {
            Icon(Icons.Rounded.Stars, null, Modifier.size(21.dp), tint = Color.White)
            Text("Lv.${item.level}", color = Color.White, style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold)
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(item.name.ifBlank { "粉丝勋章" }, Modifier.weight(1f, fill = false),
                    style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (item.wearing) Text("佩戴中", Modifier.background(Color(0xFFFFC5D7), CircleShape)
                    .padding(horizontal = 8.dp, vertical = 2.dp), color = Color(0xFF68223E),
                    style = MaterialTheme.typography.labelSmall)
            }
            Text(item.anchor, color = muted, style = MaterialTheme.typography.bodyMedium,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (!tv && item.next > 0) MedalProgress(item)
        }
        if (tv && item.next > 0) Box(Modifier.fillMaxWidth(0.34f)) { MedalProgress(item) }
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, Modifier.size(20.dp), tint = muted)
    }
}

@Composable
private fun MedalProgress(item: FanMedal) {
    val ink = LocalContentColor.current
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("亲密度 ${item.intimacy} / ${item.next}", style = MaterialTheme.typography.bodySmall,
            color = ink.copy(alpha = 0.8f))
        Box(Modifier.fillMaxWidth().height(4.dp).background(ink.copy(alpha = 0.16f), CircleShape)) {
            Box(Modifier.fillMaxHeight().fillMaxWidth((item.intimacy.toFloat() / item.next).coerceIn(0f, 1f))
                .background(Brush.horizontalGradient(listOf(Color(0xFFBB4784), Color(0xFFFF85A9))), CircleShape))
        }
    }
}

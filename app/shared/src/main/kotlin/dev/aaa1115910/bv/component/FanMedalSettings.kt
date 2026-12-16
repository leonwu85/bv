package dev.aaa1115910.bv.component

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.unit.dp
import dev.aaa1115910.biliapi.repositories.FanMedal
import dev.aaa1115910.biliapi.repositories.FanMedalApi
import dev.aaa1115910.biliapi.repositories.LiveAccount
import dev.aaa1115910.biliapi.repositories.LiveRepository
import dev.aaa1115910.biliapi.repositories.MedalVisibility
import dev.aaa1115910.bv.repository.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import org.koin.compose.getKoin

@Composable
fun FanMedalSettings(tv: Boolean, modifier: Modifier = Modifier) {
    val user = getKoin().get<UserRepository>()
    val api = getKoin().get<LiveRepository>().medals
    val account = remember(user.uid, user.isLogin, user.sessData, user.biliJct) { user.liveAccount() }
    if (account == null) {
        Box(modifier.padding(24.dp)) { Text("登录后可管理直播粉丝勋章") }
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
        medals = (previous + data.medals).distinctBy { it.owner }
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
    LazyColumn(
        modifier.fillMaxSize(), contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("粉丝勋章 · UID ${account.uid}", style = MaterialTheme.typography.titleLarge)
            OpusAction("刷新勋章与展示设置", tv) { load(1) }
            if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
            error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        }
        item {
            OpusAction("进房自动佩戴 · " + if (autoWear) "开" else "关", tv) {
                perform { settings.setAutoWear(!autoWear) }
            }
            Text("仅对本机当前账号生效。进入直播间时，自动换上该主播的勋章。")
        }
        visibility?.let { current ->
            item {
                OpusAction("空间公开佩戴勋章 · " + if (current.space) "开" else "关", tv) {
                    perform {
                        api.setVisibility(account, false, !current.space)
                        visibility = current.copy(space = !current.space)
                    }
                }
                if (current.space) {
                    OpusAction("勋章墙 · " + if (current.wall) "展示全部" else "仅展示佩戴中", tv) {
                        perform {
                            api.setVisibility(account, true, !current.wall)
                            visibility = current.copy(wall = !current.wall)
                        }
                    }
                }
            }
        }
        if (medals.isEmpty() && next == 0) item { Text("暂无粉丝勋章") }
        items(medals, key = { it.owner }) { item ->
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                HorizontalDivider()
                Text("${item.name}  Lv.${item.level} · ${item.anchor}")
                if (item.next > 0) Text("亲密度 ${item.intimacy} / ${item.next}")
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OpusAction(if (item.wearing) "摘下" else "佩戴", tv) {
                        perform {
                            if (item.wearing) api.takeOff(account) else api.wear(account, resolve(item).id)
                            medals = medals.map { it.copy(wearing = it.owner == item.owner && !item.wearing) }
                        }
                    }
                    OpusAction("删除", tv) {
                        perform {
                            val details = resolve(item)
                            deleting = details.copy(anchor = item.anchor, name = details.name.ifBlank { item.name })
                        }
                    }
                }
            }
        }
        if (next > 1) item { OpusAction("加载更多", tv) { load(next) } }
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
                LaunchedEffect(reviewed) { if (tv) cancel.requestFocus() }
            },
            confirmButton = {
                OpusAction(if (reviewed) "永久删除" else "我已了解，继续", tv) {
                    if (!reviewed) reviewed = true else {
                        deleting = null
                        perform {
                            api.delete(account, item.id)
                            // Removal shifts the offsets of subsequent pages.
                            medals = medals.filterNot { it.owner == item.owner }
                            val page = api.page(account, 1)
                            medals = page.medals
                            next = if (page.hasMore) 2 else 0
                        }
                    }
                }
            }
        )
    }
}

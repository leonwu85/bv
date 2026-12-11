package dev.aaa1115910.bv.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import dev.aaa1115910.biliapi.http.ServerStatus
import dev.aaa1115910.biliapi.http.SponsorBlockHttpApi
import dev.aaa1115910.biliapi.http.SponsorBlockServer
import dev.aaa1115910.bv.R
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit

data class SponsorBlockServerOption(val address: String, val detail: String, val selected: Boolean)

data class SponsorBlockServerOptions(val entries: List<SponsorBlockServerOption>, val refreshFailed: Boolean)

@Composable
fun rememberSponsorBlockServerOptions(currentServer: String, refreshKey: Int): SponsorBlockServerOptions {
    val context = LocalContext.current
    var servers by remember {
        val bundled = context.resources.openRawResource(R.raw.sponsor_block_servers).bufferedReader().use {
            SponsorBlockHttpApi.parseServerList(it.readText())
        }
        mutableStateOf(bundled)
    }
    var refreshFailed by remember { mutableStateOf(false) }
    LaunchedEffect(refreshKey) {
        refreshFailed = false
        try {
            servers = SponsorBlockHttpApi.getServerList()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            refreshFailed = true
        }
    }

    val selectedUrl = SponsorBlockHttpApi.serverBaseUrl(currentServer)
    val options = remember(servers, selectedUrl) {
        if (servers.any { it.url == selectedUrl }) servers else listOf(SponsorBlockServer(selectedUrl)) + servers
    }
    val statuses = remember(options, refreshKey) { mutableStateMapOf<String, ServerStatus>() }
    LaunchedEffect(options, refreshKey) {
        val permits = Semaphore(4)
        for (server in options) {
            launch {
                permits.withPermit { statuses[server.url] = SponsorBlockHttpApi.checkServerStatus(server.url) }
            }
        }
    }
    val entries = options.map { server ->
        val role = when (server.role) {
            "primary" -> "主节点"
            "mirror" -> "镜像"
            else -> if (server !in servers) "自定义" else ""
        }
        val latency = when (val status = statuses[server.url]) {
            is ServerStatus.Connected -> "${status.latencyMs} ms"
            is ServerStatus.Error -> "测速失败"
            else -> "测速中…"
        }
        val detail = listOf(role, server.region, latency).filter { it.isNotBlank() }.joinToString(" · ")
        SponsorBlockServerOption(server.url, detail, server.url == selectedUrl)
    }
    return SponsorBlockServerOptions(entries, refreshFailed)
}

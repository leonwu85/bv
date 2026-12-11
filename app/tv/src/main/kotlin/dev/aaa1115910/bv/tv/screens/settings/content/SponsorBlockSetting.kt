package dev.aaa1115910.bv.tv.screens.settings.content

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Button
import androidx.tv.material3.ListItem
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.OutlinedButton
import androidx.tv.material3.RadioButton
import androidx.tv.material3.Text
import dev.aaa1115910.biliapi.http.ServerStatus
import dev.aaa1115910.biliapi.http.SponsorBlockHttpApi
import dev.aaa1115910.bv.R
import dev.aaa1115910.bv.player.entity.SponsorBlockSkipMode
import dev.aaa1115910.bv.settings.rememberSponsorBlockServerOptions
import dev.aaa1115910.bv.tv.component.TvAlertDialog
import dev.aaa1115910.bv.tv.component.settings.SettingListItem
import dev.aaa1115910.bv.tv.component.settings.SettingListItemWithDialog
import dev.aaa1115910.bv.tv.component.settings.SettingSwitchListItem
import dev.aaa1115910.bv.util.Prefs
import dev.aaa1115910.bv.util.isDpadDown
import dev.aaa1115910.bv.util.isKeyDown

@Composable
fun SponsorBlockSetting(
    modifier: Modifier = Modifier
) {
    var enableSponsorBlock by remember { mutableStateOf(Prefs.enableSponsorBlock) }
    var skipMode by remember { mutableStateOf(Prefs.sponsorBlockSkipMode) }
    var apiServer by remember { mutableStateOf(Prefs.sponsorBlockApiServer) }
    var serverStatus by remember { mutableStateOf<ServerStatus>(ServerStatus.Checking) }
    var showApiServerEditDialog by remember { mutableStateOf(false) }
    var showServerList by remember { mutableStateOf(false) }
    var statusRefresh by remember { mutableStateOf(0) }

    LaunchedEffect(apiServer, statusRefresh) {
        serverStatus = ServerStatus.Checking
        serverStatus = SponsorBlockHttpApi.checkServerStatus(apiServer)
    }

    fun selectServer(address: String) {
        Prefs.sponsorBlockApiServer = address
        apiServer = address
    }

    Column(
        modifier = modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "广告助手",
            style = MaterialTheme.typography.displaySmall
        )
        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = "由小电视空降助手（BilibiliSponsorBlock）提供支持",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "服务器列表 ${stringResource(R.string.settings_sponsor_block_server_list_url)}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(horizontal = 16.dp)
        )

        Spacer(modifier = Modifier.height(24.dp))

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 48.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            item {
                SettingSwitchListItem(
                    title = "启用广告助手（实验性功能）",
                    supportText = "自动识别视频中的广告片段（实验性）",
                    checked = enableSponsorBlock,
                    onCheckedChange = {
                        enableSponsorBlock = it
                        Prefs.enableSponsorBlock = it
                    }
                )
            }
            item {
                SettingListItemWithDialog(
                    title = stringResource(R.string.settings_sponsor_block_skip_mode_title),
                    supportText = stringResource(R.string.settings_sponsor_block_skip_mode_text),
                    options = SponsorBlockSkipMode.entries,
                    getDisplayName = { item, ctx ->
                        when (item) {
                            SponsorBlockSkipMode.Manual -> ctx.getString(R.string.settings_sponsor_block_skip_mode_manual)
                            SponsorBlockSkipMode.Auto -> ctx.getString(R.string.settings_sponsor_block_skip_mode_auto)
                        }
                    },
                    value = skipMode,
                    onValueChange = {
                        skipMode = it
                        Prefs.sponsorBlockSkipMode = it
                    }
                )
            }
            item {
                SettingListItem(
                    title = "选择服务器",
                    supportText = stringResource(R.string.settings_sponsor_block_api_server_text, apiServer),
                    onClick = { showServerList = true }
                )
            }
            item {
                SettingListItem(
                    title = stringResource(R.string.settings_sponsor_block_api_server_title),
                    supportText = "手动输入地址，留空恢复默认服务器",
                    onClick = { showApiServerEditDialog = true }
                )
            }
            item {
                ServerStatusListItem(
                    status = serverStatus,
                    onRefresh = { statusRefresh++ }
                )
            }
        }
    }

    ApiServerEditDialog(
        show = showApiServerEditDialog,
        onHideDialog = { showApiServerEditDialog = false },
        apiServer = apiServer,
        onApiServerChange = ::selectServer
    )
    if (showServerList) {
        var refreshKey by remember { mutableStateOf(0) }
        val options = rememberSponsorBlockServerOptions(apiServer, refreshKey)
        TvAlertDialog(
            onDismissRequest = { showServerList = false },
            title = { Text("选择服务器") },
            text = {
                Column {
                    if (options.refreshFailed) Text("列表更新失败，显示已有节点")
                    LazyColumn(Modifier.heightIn(max = (LocalConfiguration.current.screenHeightDp * 0.45f).dp)) {
                        items(options.entries, key = { it.address }) { option ->
                            ListItem(
                                selected = option.selected,
                                onClick = {
                                    selectServer(option.address)
                                    showServerList = false
                                },
                                headlineContent = { Text(option.address) },
                                supportingContent = { Text(option.detail) },
                                trailingContent = { RadioButton(selected = option.selected, onClick = null) }
                            )
                        }
                    }
                }
            },
            dismissButton = { OutlinedButton(onClick = { refreshKey++ }) { Text("重新测速") } },
            confirmButton = { Button(onClick = { showServerList = false }) { Text("关闭") } }
        )
    }
}

@Composable
private fun ServerStatusListItem(
    modifier: Modifier = Modifier,
    status: ServerStatus,
    onRefresh: () -> Unit
) {
    val (statusText, statusColor) = when (status) {
        is ServerStatus.Connected -> stringResource(R.string.settings_sponsor_block_server_status_connected, status.latencyMs) to
                MaterialTheme.colorScheme.primary
        is ServerStatus.Error -> stringResource(R.string.settings_sponsor_block_server_status_error, status.message) to
                MaterialTheme.colorScheme.error
        ServerStatus.Checking -> stringResource(R.string.settings_sponsor_block_server_status_checking) to
                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
    }

    ListItem(
        modifier = modifier,
        selected = false,
        onClick = onRefresh,
        headlineContent = {
            Text(text = stringResource(R.string.settings_sponsor_block_server_status_title))
        },
        supportingContent = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (status is ServerStatus.Checking) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = statusColor
                    )
                }
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.bodySmall,
                    color = statusColor
                )
            }
        }
    )
}

@Composable
private fun ApiServerEditDialog(
    modifier: Modifier = Modifier,
    show: Boolean,
    onHideDialog: () -> Unit,
    apiServer: String,
    onApiServerChange: (String) -> Unit
) {
    var serverString by remember(show) { mutableStateOf(apiServer) }

    if (show) {
        val confirmFocus = remember { FocusRequester() }
        val keyboard = LocalSoftwareKeyboardController.current
        fun focusConfirm() {
            keyboard?.hide()
            confirmFocus.requestFocus()
        }
        TvAlertDialog(
            modifier = modifier,
            title = { Text(text = stringResource(R.string.settings_sponsor_block_api_server_title)) },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        modifier = Modifier.onPreviewKeyEvent { event ->
                            if (!event.isDpadDown()) return@onPreviewKeyEvent false
                            if (event.isKeyDown()) focusConfirm()
                            true
                        },
                        value = serverString,
                        onValueChange = { serverString = it },
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { focusConfirm() }),
                        singleLine = true,
                        maxLines = 1,
                        shape = MaterialTheme.shapes.medium,
                        placeholder = { Text(text = SponsorBlockHttpApi.DEFAULT_HOST) }
                    )
                    Text(
                        text = stringResource(R.string.settings_sponsor_block_api_server_hint, SponsorBlockHttpApi.DEFAULT_HOST),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                }
            },
            onDismissRequest = onHideDialog,
            confirmButton = {
                Button(modifier = Modifier.focusRequester(confirmFocus), onClick = {
                    onApiServerChange(
                        serverString
                            .trim()
                            .replace("\n", "")
                            .trimEnd('/')
                            .ifBlank { SponsorBlockHttpApi.DEFAULT_HOST }
                    )
                    onHideDialog()
                }) {
                    Text(text = stringResource(id = R.string.common_confirm))
                }
            },
            dismissButton = {
                OutlinedButton(onClick = onHideDialog) {
                    Text(text = stringResource(id = R.string.common_cancel))
                }
            }
        )
    }
}

package dev.aaa1115910.bv.mobile.screen.settings.details

import org.koin.compose.getKoin
import dev.aaa1115910.bv.repository.UserRepository
import dev.aaa1115910.bv.repository.liveWatchPreference
import androidx.compose.ui.platform.LocalInspectionMode
import android.content.res.Configuration
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import dev.aaa1115910.bv.R
import dev.aaa1115910.bv.mobile.activities.VideoDetailHistory
import dev.aaa1115910.bv.mobile.component.preferences.items.radioPreference
import dev.aaa1115910.bv.mobile.component.preferences.items.switchPreference
import dev.aaa1115910.bv.mobile.component.preferences.preferenceGroups
import dev.aaa1115910.bv.mobile.settings.MobilePrefKeys
import dev.aaa1115910.bv.mobile.theme.BVMobileTheme
import dev.aaa1115910.bv.player.entity.DanmakuSpeedMode
import dev.aaa1115910.bv.player.entity.PlayMode
import dev.aaa1115910.bv.player.entity.PlayerDefaultStartPosition
import dev.aaa1115910.bv.player.entity.PortraitVideoFixMode
import dev.aaa1115910.bv.util.DanmakuSmartFilterPolicy
import dev.aaa1115910.bv.util.toast

@Composable
fun PlayContent(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val user = if (LocalInspectionMode.current) null else getKoin().get<UserRepository>()
    val accountId = user?.uid?.takeIf { user.isLogin && it > 0 }
    val danmakuSmartFilterSupported = DanmakuSmartFilterPolicy.isSupported()

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 18.dp)
    ) {
        preferenceGroups(
            "画面" to {
                radioPreference(
                    title = "竖屏视频修复",
                    prefReq = MobilePrefKeys.portraitVideoFixModeRequest,
                    values = PortraitVideoFixMode.entries.associate { it.value to it.displayName(context) }
                )
            },
            "播放" to {
                switchPreference(
                    title = "推荐视频逐级返回",
                    summary = "点击推荐视频后，返回可回到上一个详情页。最多保留最近 ${VideoDetailHistory.MAX_ENTRIES} 次跳转，返回时重新加载并恢复播放进度",
                    prefReq = MobilePrefKeys.relatedVideoBackNavigationRequest,
                    onCheckedChange = { true }
                )
                switchPreference(
                    title = "高能进度条",
                    summary = "在进度条上方显示弹幕热度趋势",
                    prefReq = MobilePrefKeys.showHighEnergyProgressRequest,
                    onCheckedChange = { true }
                )
                radioPreference(
                    title = "默认倍速",
                    prefReq = MobilePrefKeys.currentPlaySpeedRequest,
                    values = listOf(0.5f, 0.75f, 1f, 1.25f, 1.5f, 2f)
                        .associateWith { "${it}x" }
                )
                radioPreference(
                    title = "连播模式",
                    prefReq = MobilePrefKeys.defaultPlayModeRequest,
                    values = PlayMode.entries.associate { it.ordinal to it.getDisplayName(context) }
                )
                radioPreference(
                    title = "默认起播位置",
                    prefReq = MobilePrefKeys.playerDefaultStartPositionRequest,
                    values = PlayerDefaultStartPosition.entries.associate { it.value to it.displayName(context) }
                )
                switchPreference(
                    title = "响度均衡",
                    summary = "按视频响度调整不同稿件的音量，支持离线缓存",
                    prefReq = dev.aaa1115910.bv.util.PrefKeys.normalizeVodLoudnessRequest,
                    onCheckedChange = { true }
                )
                switchPreference(
                    title = "自动播放",
                    prefReq = MobilePrefKeys.autoPlayRequest,
                    onCheckedChange = { true }
                )
                switchPreference(
                    title = "循环播放",
                    prefReq = MobilePrefKeys.isLoopRequest,
                    onCheckedChange = { true }
                )
                switchPreference(
                    title = "隐藏观看记录",
                    prefReq = MobilePrefKeys.incognitoModeRequest,
                    onCheckedChange = { true }
                )
            },
            "字幕" to {
                switchPreference(
                    title = "静音时自动显示字幕",
                    summary = "媒体音量为零或静音时自动开启字幕，适用于小窗和全屏",
                    prefReq = MobilePrefKeys.autoShowSubtitleWhenMutedRequest,
                    onCheckedChange = { true }
                )
            },
            "弹幕" to {
                switchPreference(
                    title = "默认显示弹幕",
                    prefReq = MobilePrefKeys.defaultDanmakuEnabledRequest,
                    onCheckedChange = { true }
                )
                radioPreference(
                    title = "弹幕大小",
                    prefReq = MobilePrefKeys.defaultMobileDanmakuScaleRequest,
                    values = mapOf(
                        0.6f to "小",
                        0.8f to "默认",
                        1f to "大",
                        1.2f to "特大"
                    )
                )
                radioPreference(
                    title = "弹幕透明度",
                    prefReq = MobilePrefKeys.defaultDanmakuOpacityRequest,
                    values = mapOf(
                        0.4f to "40%",
                        0.6f to "60%",
                        0.8f to "80%",
                        1f to "100%"
                    )
                )
                radioPreference(
                    title = "弹幕区域",
                    prefReq = MobilePrefKeys.defaultDanmakuAreaRequest,
                    values = mapOf(
                        0.25f to "1/4 屏",
                        0.5f to "半屏",
                        0.75f to "3/4 屏",
                        1f to "全屏"
                    )
                )
                switchPreference(
                    title = "智能过滤",
                    summary = "合并重复和相似弹幕",
                    checkedOverride = if (danmakuSmartFilterSupported) null else false,
                    prefReq = MobilePrefKeys.defaultDanmakuMergeEnabledRequest,
                    onCheckedChange = { enabled ->
                        if (enabled && !danmakuSmartFilterSupported) {
                            R.string.danmaku_smart_filter_unsupported_legacy_android.toast(context)
                            false
                        } else {
                            true
                        }
                    }
                )
                radioPreference(
                    title = "弹幕过滤等级",
                    prefReq = MobilePrefKeys.defaultDanmakuFilterLevelRequest,
                    values = (1..10).associateWith { it.toString() }
                )
                radioPreference(
                    title = "默认弹幕速度模式",
                    prefReq = MobilePrefKeys.defaultDanmakuSpeedModeRequest,
                    values = DanmakuSpeedMode.entries.associate { it.ordinal to it.getDisplayName(context) }
                )
                radioPreference(
                    title = "默认自定义弹幕速度",
                    prefReq = MobilePrefKeys.defaultDanmakuPresentationSpeedRequest,
                    values = listOf(0.5f, 0.75f, 1f, 1.25f, 1.5f, 2f)
                        .associateWith { "${it}x" }
                )
            },
            "直播" to {
                switchPreference(
                    title = "直播弹幕表情",
                    prefReq = MobilePrefKeys.showLiveDanmakuEmojiRequest,
                    onCheckedChange = { true }
                )
                radioPreference(
                    title = "直播弹幕过滤等级",
                    prefReq = MobilePrefKeys.defaultLiveDanmakuFilterLevelRequest,
                    values = (0..60).associateWith { it.toString() }
                )
                switchPreference(
                    title = "直播隐藏观看记录",
                    prefReq = MobilePrefKeys.liveIncognitoModeRequest,
                    onCheckedChange = { true }
                )
                if (accountId != null) switchPreference(
                    title = "上报直播观看时长",
                    summary = "仅当前账号生效。隐藏观看记录时不上报，后台继续播放时计时。",
                    prefReq = liveWatchPreference(accountId),
                    onCheckedChange = { true }
                )
            }
        )
    }
}

@Preview
@Preview(uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun PlayContentPreview() {
    BVMobileTheme {
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLow
        ) {
            PlayContent(
                modifier = Modifier.padding(8.dp)
            )
        }
    }
}

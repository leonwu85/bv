package dev.aaa1115910.bv.tv.component

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.tv.material3.Button
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.OutlinedButton
import androidx.tv.material3.Surface
import androidx.tv.material3.SurfaceDefaults
import androidx.tv.material3.Text
import coil.compose.AsyncImage
import coil.imageLoader
import coil.request.ImageRequest
import coil.size.Precision
import dev.aaa1115910.biliapi.entity.Picture
import dev.aaa1115910.bv.tv.util.tvImageMemoryPolicy
import dev.aaa1115910.bv.util.requestFocusWithRetry
import kotlin.math.max

@Composable
fun CommentImagePreviewDialog(
    show: Boolean,
    pictures: List<Picture>,
    initialIndex: Int = 0,
    onDismissRequest: () -> Unit
) {
    if (!show || pictures.isEmpty()) return

    val context = LocalContext.current
    var currentIndex by remember(show, pictures, initialIndex) {
        mutableIntStateOf(initialIndex.coerceIn(0, pictures.lastIndex))
    }
    val currentPictureKey = pictures[currentIndex].key
    var scale by remember(currentPictureKey) { mutableFloatStateOf(1f) }
    var rotation by remember(currentPictureKey) { mutableFloatStateOf(0f) }
    var offsetX by remember(currentPictureKey) { mutableFloatStateOf(0f) }
    var offsetY by remember(currentPictureKey) { mutableFloatStateOf(0f) }
    var previewAreaSize by remember { mutableStateOf(IntSize.Zero) }
    val imageFocusRequester = remember { FocusRequester() }
    val zoomFocusRequester = remember { FocusRequester() }
    val prefetchedIndexes = remember(show, pictures) { mutableSetOf<Int>() }
    val imageLoader = context.imageLoader
    val imageMemoryPolicy = remember(context) { context.tvImageMemoryPolicy() }

    fun buildImageRequest(index: Int, viewportSize: IntSize): ImageRequest {
        val picture = pictures[index]
        val (targetWidth, targetHeight) = imageMemoryPolicy.previewRequestSize(
            picture = picture,
            viewportWidth = viewportSize.width,
            viewportHeight = viewportSize.height
        )
        return ImageRequest.Builder(context)
            .data(picture.url)
            .size(targetWidth, targetHeight)
            .precision(Precision.INEXACT)
            .allowHardware(false)
            .build()
    }

    val previewImageRequest = remember(context, pictures, currentIndex, previewAreaSize, imageMemoryPolicy) {
        previewAreaSize.takeUnless { it == IntSize.Zero }?.let { viewportSize ->
            buildImageRequest(currentIndex, viewportSize)
        }
    }

    fun maxTranslation(targetScale: Float = scale, areaSize: IntSize = previewAreaSize): Float {
        val baseSize = max(areaSize.width, areaSize.height).toFloat()
        return ((targetScale - 1f) * baseSize / 2f).coerceAtLeast(0f)
    }

    fun clampOffsets(targetScale: Float = scale, areaSize: IntSize = previewAreaSize) {
        val maxTranslation = maxTranslation(targetScale, areaSize)
        offsetX = offsetX.coerceIn(-maxTranslation, maxTranslation)
        offsetY = offsetY.coerceIn(-maxTranslation, maxTranslation)
    }

    fun updateScale(targetScale: Float) {
        scale = targetScale
        clampOffsets(targetScale)
    }

    fun updateOffset(deltaX: Float = 0f, deltaY: Float = 0f) {
        val maxTranslation = maxTranslation()
        offsetX = (offsetX + deltaX).coerceIn(-maxTranslation, maxTranslation)
        offsetY = (offsetY + deltaY).coerceIn(-maxTranslation, maxTranslation)
    }

    fun resetTransform() {
        scale = 1f
        rotation = 0f
        offsetX = 0f
        offsetY = 0f
    }

    LaunchedEffect(show, currentIndex, pictures, previewAreaSize, imageMemoryPolicy) {
        if (!show || pictures.size <= 1 || previewAreaSize == IntSize.Zero) return@LaunchedEffect

        val preloadIndexes = if (imageMemoryPolicy.previewPrefetchCount <= 0) {
            emptyList()
        } else {
            (1..imageMemoryPolicy.previewPrefetchCount)
                .map { currentIndex + it }
                .filter { it <= pictures.lastIndex }
                .filter { it !in prefetchedIndexes }
        }

        preloadIndexes.forEach { index ->
            prefetchedIndexes += index
            imageLoader.enqueue(buildImageRequest(index, previewAreaSize))
        }
    }

    BackHandler(enabled = show) {
        onDismissRequest()
    }

    TvOverlayDialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        LaunchedEffect(imageFocusRequester) { imageFocusRequester.requestFocusWithRetry() }
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .fillMaxHeight(0.94f)
                .onPreviewKeyEvent { event ->
                    if (event.key != Key.Back && event.key != Key.Escape) return@onPreviewKeyEvent false
                    if (event.type == KeyEventType.KeyUp && !event.nativeKeyEvent.isCanceled) onDismissRequest()
                    true
                }
                .focusProperties { onExit = { cancelFocusChange() } }
                .focusGroup(),
            colors = SurfaceDefaults.colors(
                containerColor = Color.Black.copy(alpha = 0.96f)
            ),
            shape = MaterialTheme.shapes.large
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "图片预览 ${currentIndex + 1}/${pictures.size}",
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White
                    )
                    Text(
                        text = if (pictures.size > 1) {
                            "左右键切换，下键进工具栏，返回键关闭"
                        } else {
                            "下键进工具栏，返回键关闭"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.7f)
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .onSizeChanged { newSize ->
                            previewAreaSize = newSize
                            clampOffsets(areaSize = newSize)
                        }
                        .focusRequester(imageFocusRequester)
                        .focusProperties { down = zoomFocusRequester }
                        .onPreviewKeyEvent { event ->
                            if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                            when (event.key) {
                                Key.DirectionLeft -> {
                                    if (pictures.size > 1) {
                                        currentIndex = (currentIndex - 1).coerceAtLeast(0)
                                        true
                                    } else {
                                        false
                                    }
                                }

                                Key.DirectionRight -> {
                                    if (pictures.size > 1) {
                                        currentIndex = (currentIndex + 1).coerceAtMost(pictures.lastIndex)
                                        true
                                    } else {
                                        false
                                    }
                                }

                                else -> false
                            }
                        }
                        .focusable()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.Black),
                    contentAlignment = Alignment.Center
                ) {
                    AsyncImage(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                                rotationZ = rotation
                                translationX = offsetX
                                translationY = offsetY
                            },
                        model = previewImageRequest,
                        contentDescription = null,
                        contentScale = ContentScale.Fit
                    )
                }
                Text(
                    text = "缩放 ${String.format("%.2f", scale)}x  旋转 ${rotation.toInt()}°  偏移(${offsetX.toInt()}, ${offsetY.toInt()})",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.75f)
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Button(
                        modifier = Modifier.focusRequester(zoomFocusRequester),
                        onClick = {
                            updateScale((scale + 0.25f).coerceAtMost(3f))
                        }
                    ) {
                        Text(text = "放大")
                    }
                    OutlinedButton(
                        onClick = {
                            updateScale((scale - 0.25f).coerceAtLeast(1f))
                        }
                    ) {
                        Text(text = "缩小")
                    }
                    Button(
                        onClick = {
                            rotation = (rotation + 90f) % 360f
                        }
                    ) {
                        Text(text = "旋转")
                    }
                    Button(
                        onClick = {
                            updateOffset(deltaY = -80f)
                        },
                        enabled = scale > 1f
                    ) {
                        Text(text = "上移")
                    }
                    Button(
                        onClick = {
                            updateOffset(deltaY = 80f)
                        },
                        enabled = scale > 1f
                    ) {
                        Text(text = "下移")
                    }
                    Button(
                        onClick = {
                            updateOffset(deltaX = -80f)
                        },
                        enabled = scale > 1f
                    ) {
                        Text(text = "左移")
                    }
                    Button(
                        onClick = {
                            updateOffset(deltaX = 80f)
                        },
                        enabled = scale > 1f
                    ) {
                        Text(text = "右移")
                    }
                    OutlinedButton(
                        onClick = {
                            resetTransform()
                        }
                    ) {
                        Text(text = "重置")
                    }
                }
            }
        }
    }
}

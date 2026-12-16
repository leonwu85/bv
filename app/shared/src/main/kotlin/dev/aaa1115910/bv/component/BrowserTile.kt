package dev.aaa1115910.bv.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Border
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.LocalContentColor as TvContentColor
import androidx.tv.material3.Surface as TvSurface

/** Keep Material text and icons in sync with the TV surface, including during focus transitions. */
@Composable
internal fun BrowserTile(
    tv: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(14.dp)
    if (tv) {
        TvSurface(
            onClick = onClick,
            modifier = modifier,
            shape = ClickableSurfaceDefaults.shape(shape),
            scale = ClickableSurfaceDefaults.scale(focusedScale = 1f),
            border = ClickableSurfaceDefaults.border(
                focusedBorder = Border(BorderStroke(2.dp, colors.inverseSurface), shape = shape)
            ),
            colors = ClickableSurfaceDefaults.colors(
                containerColor = colors.surfaceContainerHigh,
                contentColor = colors.onSurface,
                focusedContainerColor = colors.inverseSurface,
                focusedContentColor = colors.inverseOnSurface,
                pressedContainerColor = colors.primaryContainer,
                pressedContentColor = colors.onPrimaryContainer
            )
        ) {
            CompositionLocalProvider(LocalContentColor provides TvContentColor.current, content = content)
        }
    } else {
        Surface(onClick = onClick, modifier = modifier, shape = shape,
            color = colors.surfaceContainerHigh, contentColor = colors.onSurface, content = content)
    }
}

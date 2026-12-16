package dev.aaa1115910.bv.component

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import dev.aaa1115910.biliapi.entity.user.ArticleTextNode

@Composable
fun ArticleText(nodes: List<ArticleTextNode>, tv: Boolean, onOpen: (String) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val dark = scheme.surface.luminance() < 0.5f
    val open = rememberUpdatedState(onOpen)
    val text = remember(nodes, dark, scheme.primary, tv) {
        articleTextSpans(nodes, dark, scheme.primary, tv) { open.value(it) }
    }
    Text(text, modifier = Modifier.fillMaxWidth(), style = MaterialTheme.typography.bodyLarge)
    // Remote controls need separate, focusable actions in reading order.
    if (tv) nodes.forEach { node ->
        node.linkUrl?.let { url -> OpusAction(node.text, true) { onOpen(url) } }
    }
}

internal fun articleTextSpans(
    nodes: List<ArticleTextNode>,
    dark: Boolean,
    linkColor: Color,
    tv: Boolean,
    open: (String) -> Unit
): AnnotatedString = buildAnnotatedString {
    for (node in nodes) {
        val url = node.linkUrl
        val color = if (dark) node.darkColor ?: node.color else node.color
        val style = SpanStyle(
            color = if (url != null) linkColor else color?.let { Color(it) } ?: Color.Unspecified,
            fontSize = node.fontSize?.sp ?: TextUnit.Unspecified,
            fontWeight = if (node.isBold) FontWeight.Bold else null,
            fontStyle = if (node.isItalic) FontStyle.Italic else null,
            textDecoration = when {
                url != null && node.isStrikethrough -> TextDecoration.Underline + TextDecoration.LineThrough
                url != null -> TextDecoration.Underline
                node.isStrikethrough -> TextDecoration.LineThrough
                else -> null
            }
        )
        withStyle(style) {
            if (url != null && !tv) {
                withLink(LinkAnnotation.Clickable(url) { open(url) }) { append(node.text) }
            } else append(node.text)
        }
    }
}

package dev.aaa1115910.bv.tv.component

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import dev.aaa1115910.bv.component.OpusAction

// All paragraphs share one lazy item, so list item visibility cannot identify visible links.
internal fun Rect.isVisibleLink(height: Int): Boolean =
    height > 0 && !isEmpty && center.y >= 0f && center.y < height

internal inline fun <T> Iterable<T>.nextVisibleLink(
    height: Int,
    down: Boolean,
    origin: Float?,
    bounds: (T) -> Rect?
): T? {
    var nearest: T? = null
    var distance = Float.POSITIVE_INFINITY
    val start = origin ?: if (down) -1f else height.toFloat()
    for (link in this) {
        val rect = bounds(link) ?: continue
        if (!rect.isVisibleLink(height)) continue
        val delta = if (down) rect.center.y - start else start - rect.center.y
        if (delta > 0 && delta < distance) {
            nearest = link
            distance = delta
        }
    }
    return nearest
}

internal class ArticleLinkFocus {
    var viewport: LayoutCoordinates? = null
    val actions = mutableSetOf<Action>()
    var current: Action? = null
    private var scrollFrom: Action? = null
    private var scrollingDown = false

    class Action {
        val requester = FocusRequester()
        var layout: LayoutCoordinates? = null
    }

    private fun bounds(action: Action): Rect? {
        val parent = viewport?.takeIf { it.isAttached } ?: return null
        val child = action.layout?.takeIf { it.isAttached } ?: return null
        return parent.localBoundingBoxOf(child, clipBounds = false)
    }

    fun visible(action: Action): Boolean =
        bounds(action)?.isVisibleLink(viewport?.size?.height ?: 0) == true

    fun startScroll(down: Boolean, reader: FocusRequester) {
        // A link may still be visible after a single scroll step. Keep its position
        // until moving past it, but let a reversal immediately focus it again.
        if (down != scrollingDown) scrollFrom = null
        scrollingDown = down
        current?.let {
            scrollFrom = it
            reader.requestFocus()
        }
    }

    fun move(down: Boolean, fromToolbar: Boolean = false): Boolean {
        val height = viewport?.size?.height ?: return false
        if (fromToolbar || down != scrollingDown) scrollFrom = null
        val origin = (current ?: scrollFrom)?.let(::bounds)?.center?.y
        val target = actions.nextVisibleLink(height, down, origin, ::bounds) ?: return false
        scrollFrom = null
        return target.requester.requestFocus()
    }
}

@Composable
internal fun ArticleAction(links: ArticleLinkFocus, title: String, onClick: () -> Unit) {
    val action = remember(links) { ArticleLinkFocus.Action() }
    DisposableEffect(links, action) {
        links.actions.add(action)
        onDispose {
            links.actions.remove(action)
            if (links.current == action) links.current = null
        }
    }
    OpusAction(
        text = title,
        tv = true,
        modifier = Modifier
            .focusRequester(action.requester)
            .onGloballyPositioned { action.layout = it }
            .onFocusChanged {
                if (it.isFocused) links.current = action
                else if (links.current == action) links.current = null
            }
    ) {
        if (links.visible(action)) onClick()
    }
}

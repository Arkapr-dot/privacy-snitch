package com.privacysnitch.app

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp

private val MAX_CONTENT_WIDTH = 640.dp

/** The background of one screen. A screen reader announces [title] when the screen opens. */
@Composable
internal fun Page(title: String?, modifier: Modifier, content: @Composable () -> Unit) {
    Surface(
        modifier.fillMaxSize().semantics { if (title != null) paneTitle = title },
        color = MaterialTheme.colorScheme.background,
        content = content
    )
}

/** Keeps lines readable on wide windows. It is padding, so the margins scroll the page too. */
@Composable
internal fun pageMargin(): Dp {
    val width = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.width.toDp() }
    return ((width - MAX_CONTENT_WIDTH) / 2).coerceAtLeast(0.dp)
}

@Composable
internal fun pagePadding(horizontal: Dp = 20.dp, top: Dp = 12.dp, bottom: Dp = 12.dp): PaddingValues {
    val side = pageMargin() + horizontal
    return PaddingValues(start = side, top = top, end = side, bottom = bottom)
}

/** A button aligned with the text around it. The usual round shape would cut corners off longer texts. */
@Composable
internal fun LinkButton(onClick: () -> Unit, content: @Composable () -> Unit) {
    TextButton(onClick = onClick, shape = RectangleShape, contentPadding = PaddingValues(0.dp)) { content() }
}

/** Has a screen reader read the text when it appears or changes, without moving to it. */
internal fun Modifier.announced(): Modifier = semantics { liveRegion = LiveRegionMode.Polite }

/** Has a screen reader read everything inside at once. */
internal fun Modifier.readTogether(): Modifier = semantics(mergeDescendants = true) {}

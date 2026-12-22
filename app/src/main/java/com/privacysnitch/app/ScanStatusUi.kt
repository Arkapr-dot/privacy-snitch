package com.privacysnitch.app

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
internal fun StaleScanNotice(completedAt: java.time.Instant) {
    val time = completedAt.atZone(ZoneId.systemDefault()).format(scanDateFormatter)
    Text(
        stringResource(R.string.scan_stale) + " " + stringResource(R.string.scan_time, time),
        modifier = Modifier.padding(bottom = 8.dp),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.error,
    )
}

internal val scanDateFormatter = DateTimeFormatter.ofPattern("d. M. yyyy HH:mm", Locale.forLanguageTag("cs"))

@Composable
internal fun ScanSummary(status: ScanStatus, onScan: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        ScanButton(status, onScan)
        if (status.failed) {
            Text(
                stringResource(if (status.snapshot == null) R.string.scan_failed else R.string.scan_stale),
                modifier = Modifier.announced(),
                color = MaterialTheme.colorScheme.error
            )
        }
        val snapshot = status.snapshot
        if (snapshot != null) {
            val style = MaterialTheme.typography.bodySmall
            val time = snapshot.completedAt.atZone(ZoneId.systemDefault()).format(scanDateFormatter)
            Text(stringResource(R.string.scan_time, time), Modifier.announced(), style = style)
        }
    }
}

@Composable
private fun ScanButton(status: ScanStatus, onScan: () -> Unit) {
    val shape = ButtonDefaults.shape
    val colors = MaterialTheme.colorScheme
    val trackColor = if (status.running) colors.surfaceContainer else colors.primary
    val fillColor = colors.primary
    val contentPadding = ButtonDefaults.ContentPadding
    var fillRange: () -> Pair<Float, Float> = { 0f to 0f }
    var progressModifier: Modifier = Modifier
    if (status.running) {
        val progress = status.total?.takeIf { it > 0 }?.let {
            (status.done.toFloat() / it).coerceIn(0f, 1f)
        }
        val announcement: ProgressBarRangeInfo
        if (progress != null) {
            val animatedProgress = remember { Animatable(0f) }
            LaunchedEffect(progress) { animatedProgress.animateTo(progress, tween(480)) }
            fillRange = { 0f to animatedProgress.value }
            announcement = ProgressBarRangeInfo(progress, 0f..1f)
        } else {
            val transition = rememberInfiniteTransition(label = "scanPreparing")
            val position = transition.animateFloat(
                initialValue = -0.3f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(tween(1100, easing = LinearEasing)),
                label = "scanSweep"
            )
            fillRange = { position.value.let { it to it + 0.3f } }
            announcement = ProgressBarRangeInfo.Indeterminate
        }
        progressModifier = Modifier.semantics { progressBarRangeInfo = announcement }
    }

    Button(
        onClick = onScan,
        enabled = !status.running,
        modifier = Modifier.fillMaxWidth()
            .then(progressModifier)
            .clip(shape)
            .drawBehind {
                drawRect(trackColor)
                val (from, to) = fillRange()
                val start = from.coerceIn(0f, 1f) * size.width
                val end = to.coerceIn(0f, 1f) * size.width
                if (end > start) {
                    drawRect(fillColor, topLeft = Offset(start, 0f), size = Size(end - start, size.height))
                }
            },
        shape = shape,
        contentPadding = contentPadding,
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.Transparent,
            disabledContainerColor = Color.Transparent,
            disabledContentColor = MaterialTheme.colorScheme.onSurface
        )
    ) {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            // Both labels contribute to the height, including when the font is enlarged.
            ScanButtonLabel(R.string.scan_button, visible = !status.running)
            ScanButtonLabel(R.string.scan_running_button, visible = status.running)
            if (status.running) {
                Text(
                    stringResource(R.string.scan_running_button),
                    modifier = Modifier.fillMaxWidth().clearAndSetSemantics {}.drawWithContent {
                        val leftInset = contentPadding.calculateLeftPadding(layoutDirection).toPx()
                        val rightInset = contentPadding.calculateRightPadding(layoutDirection).toPx()
                        val buttonWidth = size.width + leftInset + rightInset
                        val (from, to) = fillRange()
                        val left = from.coerceIn(0f, 1f) * buttonWidth - leftInset
                        val right = to.coerceIn(0f, 1f) * buttonWidth - leftInset
                        clipRect(left = left, right = right) { this@drawWithContent.drawContent() }
                    },
                    color = colors.onPrimary,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun ScanButtonLabel(label: Int, visible: Boolean) {
    Text(
        stringResource(label),
        modifier = if (visible) Modifier else Modifier.alpha(0f).clearAndSetSemantics {},
        textAlign = TextAlign.Center
    )
}

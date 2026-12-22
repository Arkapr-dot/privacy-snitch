package com.privacysnitch.app

import androidx.annotation.StringRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2

internal enum class HomeAccessGroup(@get:StringRes val label: Int) {
    GRANTED(R.string.home_access_granted),
    KNOWN_NO_GRANT(R.string.home_access_known),
    UNKNOWN(R.string.home_access_unknown)
}

internal fun AppReview.homeAccessGroup(): HomeAccessGroup = when {
    hasSensitiveGrant -> HomeAccessGroup.GRANTED
    access == null || access.any { it.hasUnknownState } -> HomeAccessGroup.UNKNOWN
    else -> HomeAccessGroup.KNOWN_NO_GRANT
}

@Composable
internal fun PermissionOverviewChart(reviews: List<AppReview>?, onGroup: (HomeAccessGroup) -> Unit) {
    if (reviews.isNullOrEmpty()) {
        Text(
            stringResource(if (reviews == null) R.string.home_chart_no_data else R.string.home_chart_empty),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        return
    }

    val counts = remember(reviews) { reviews.groupingBy { it.homeAccessGroup() }.eachCount() }
    val colors = listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.tertiary, MaterialTheme.colorScheme.outline)
    val fontScale = LocalDensity.current.fontScale
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        if (maxWidth < 330.dp || fontScale > 1.3f) {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                PermissionRing(reviews.size, counts, colors, onGroup)
                PermissionLegend(counts, colors, onGroup)
            }
        } else {
            Row(
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PermissionRing(reviews.size, counts, colors, onGroup)
                PermissionLegend(counts, colors, onGroup)
            }
        }
    }
}

private data class PermissionArc(val group: HomeAccessGroup, val start: Float, val end: Float)

@Composable
private fun PermissionRing(
    total: Int,
    counts: Map<HomeAccessGroup, Int>,
    colors: List<Color>,
    onGroup: (HomeAccessGroup) -> Unit
) {
    val arcs = remember(total, counts) {
        var preceding = 0
        HomeAccessGroup.entries.mapNotNull { group ->
            val count = counts.getOrDefault(group, 0)
            if (count == 0) return@mapNotNull null
            val start = 360f * preceding / total
            preceding += count
            PermissionArc(group, start, 360f * preceding / total)
        }
    }
    val selectGroup by rememberUpdatedState(onGroup)
    Box(
        Modifier.size(128.dp).pointerInput(arcs) {
            detectTapGestures { tap ->
                val offset = tap - Offset(size.width / 2f, size.height / 2f)
                val ringRadius = size.width / 2f - 6.dp.toPx()
                if (abs(offset.getDistance() - ringRadius) <= 14.dp.toPx()) {
                    val angle = (atan2(offset.y, offset.x) * (180.0 / PI) + 450.0) % 360.0
                    arcs.firstOrNull { angle >= it.start && angle < it.end }?.let { selectGroup(it.group) }
                }
            }
        },
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.matchParentSize()) {
            val width = 12.dp.toPx()
            for (arc in arcs) {
                drawArc(
                    color = colors[arc.group.ordinal],
                    startAngle = arc.start - 90f,
                    sweepAngle = arc.end - arc.start,
                    useCenter = false,
                    topLeft = Offset(width / 2, width / 2),
                    size = Size(size.width - width, size.height - width),
                    style = Stroke(width)
                )
            }
        }
        Column(Modifier.readTogether(), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(total.toString(), style = MaterialTheme.typography.headlineMedium)
            Text(stringResource(R.string.home_chart_total), style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
private fun PermissionLegend(
    counts: Map<HomeAccessGroup, Int>,
    colors: List<Color>,
    onGroup: (HomeAccessGroup) -> Unit
) {
    Column(Modifier.fillMaxWidth()) {
        for ((index, group) in HomeAccessGroup.entries.withIndex()) {
            val count = counts.getOrDefault(group, 0)
            Row(
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    .clickable(enabled = count > 0, role = Role.Button, onClick = { onGroup(group) }),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(Modifier.size(10.dp).background(colors[index], CircleShape))
                Text(
                    stringResource(R.string.home_legend_item, count, stringResource(group.label)),
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}

package com.privacysnitch.app

import androidx.annotation.StringRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp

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
internal fun PermissionOverviewChart(reviews: List<AppReview>?) {
    if (reviews.isNullOrEmpty()) {
        Text(
            stringResource(if (reviews == null) R.string.home_chart_no_data else R.string.home_chart_empty),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        return
    }

    val counts = remember(reviews) { reviews.groupingBy { it.homeAccessGroup() }.eachCount() }
    val colors = listOf(MaterialTheme.colorScheme.primary, Color(0xFFBCDAD5), Color(0xFFDDE2E8))
    val fontScale = LocalDensity.current.fontScale
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        if (maxWidth < 330.dp || fontScale > 1.3f) {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                PermissionRing(reviews.size, counts, colors)
                PermissionLegend(counts, colors)
            }
        } else {
            Row(
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PermissionRing(reviews.size, counts, colors)
                PermissionLegend(counts, colors)
            }
        }
    }
}

@Composable
private fun PermissionRing(total: Int, counts: Map<HomeAccessGroup, Int>, colors: List<Color>) {
    Box(Modifier.size(128.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.matchParentSize()) {
            val width = 12.dp.toPx()
            var start = -90f
            for ((index, group) in HomeAccessGroup.entries.withIndex()) {
                val sweep = 360f * counts.getOrDefault(group, 0) / total
                if (sweep > 0f) {
                    drawArc(
                        color = colors[index], startAngle = start, sweepAngle = sweep, useCenter = false,
                        topLeft = Offset(width / 2, width / 2),
                        size = Size(size.width - width, size.height - width),
                        style = Stroke(width)
                    )
                }
                start += sweep
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(total.toString(), style = MaterialTheme.typography.headlineMedium)
            Text(stringResource(R.string.home_apps), style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
private fun PermissionLegend(counts: Map<HomeAccessGroup, Int>, colors: List<Color>) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        for ((index, group) in HomeAccessGroup.entries.withIndex()) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(Modifier.size(10.dp).background(colors[index], CircleShape))
                Text(
                    stringResource(R.string.home_legend_item, counts.getOrDefault(group, 0), stringResource(group.label)),
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}

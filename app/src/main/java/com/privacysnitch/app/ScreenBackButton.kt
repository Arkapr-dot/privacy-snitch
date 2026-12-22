package com.privacysnitch.app

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

@Composable
internal fun ScreenBackButton(onBack: () -> Unit, modifier: Modifier = Modifier) {
    val label = stringResource(R.string.publisher_back)
    IconButton(
        onClick = onBack,
        modifier = modifier.padding(start = 8.dp).semantics { contentDescription = label }
    ) { BackArrow() }
}

/** The top of every screen except home: the way back and the title in one line. */
@Composable
internal fun ScreenHeader(title: String, onBack: () -> Unit) {
    Row(Modifier.padding(horizontal = pageMargin()), verticalAlignment = Alignment.CenterVertically) {
        ScreenBackButton(onBack)
        Text(
            title,
            modifier = Modifier.padding(end = 20.dp).semantics { heading() },
            style = MaterialTheme.typography.headlineSmall
        )
    }
}

@Composable
private fun BackArrow() {
    val color = MaterialTheme.colorScheme.primary
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    Canvas(Modifier.size(24.dp)) {
        rotate(if (rtl) 180f else 0f) {
            val unit = size.width / 24f
            val arrow = Path().apply {
                moveTo(12 * unit, 5 * unit)
                lineTo(5 * unit, 12 * unit)
                lineTo(12 * unit, 19 * unit)
            }
            drawPath(arrow, color, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
            drawLine(color, Offset(5 * unit, 12 * unit), Offset(19 * unit, 12 * unit), 2.dp.toPx(), StrokeCap.Round)
        }
    }
}

package com.privacysnitch.app

import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

/** A paragraph, or a list of points under [heading]. */
private class IntroBlock(@param:StringRes val heading: Int?, @param:StringRes vararg val texts: Int)

private enum class IntroStep(@param:StringRes val title: Int, vararg val blocks: IntroBlock) {
    PURPOSE(
        R.string.intro_purpose_title,
        IntroBlock(null, R.string.intro_purpose_access),
        IntroBlock(null, R.string.intro_purpose_publishers)
    ),
    LIMITS(
        R.string.intro_limits_title,
        IntroBlock(R.string.intro_sees, R.string.intro_sees_access, R.string.intro_sees_unexpected, R.string.intro_sees_changes),
        IntroBlock(R.string.intro_misses, R.string.intro_misses_content, R.string.intro_misses_intent)
    ),
    CONSENT(
        R.string.intro_consent_title,
        IntroBlock(null, R.string.intro_consent_reads),
        IntroBlock(null, R.string.intro_consent_keeps),
        IntroBlock(null, R.string.intro_consent_extra)
    )
}

/**
 * Says what the app is for, what it cannot see and which data it reads. Until the user has [agreed], the
 * only way on is the button of the last step. Google Play counts the list of installed apps as sensitive
 * data and accepts neither a skipped nor a closed screen as consent.
 */
@Composable
internal fun Introduction(agreed: Boolean, modifier: Modifier, onDone: () -> Unit) {
    var index by rememberSaveable { mutableIntStateOf(0) }
    val step = IntroStep.entries[index]
    val last = index == IntroStep.entries.lastIndex
    BackHandler(enabled = agreed || index > 0) { if (index > 0) index-- else onDone() }
    Page(stringResource(step.title), modifier) {
        Column {
            // Every step starts at its top.
            key(step) {
                Column(
                    Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(pagePadding(top = 24.dp)),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    if (step == IntroStep.PURPOSE) {
                        Image(painterResource(R.drawable.privacy_shush), contentDescription = null, Modifier.size(96.dp))
                    }
                    Text(
                        stringResource(R.string.intro_progress, index + 1, IntroStep.entries.size),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        stringResource(step.title),
                        Modifier.semantics { heading() },
                        style = MaterialTheme.typography.headlineSmall
                    )
                    for (block in step.blocks) Block(block)
                }
            }
            FlowRow(
                Modifier.fillMaxWidth().padding(pagePadding()),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Keeps its place on the last step, so the main button does not move under the finger.
                TextButton(onClick = {
                    when {
                        last -> index--
                        agreed -> onDone()
                        else -> index = IntroStep.CONSENT.ordinal
                    }
                }) {
                    Text(stringResource(if (last) R.string.publisher_back else R.string.intro_skip))
                }
                Button(onClick = { if (last) onDone() else index++ }) {
                    Text(
                        stringResource(
                            when {
                                !last -> R.string.intro_next
                                agreed -> R.string.intro_done
                                else -> R.string.intro_agree
                            }
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun Block(block: IntroBlock) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (block.heading != null) {
            Text(
                stringResource(block.heading),
                Modifier.semantics { heading() },
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )
        }
        for (text in block.texts) Text(stringResource(text), style = MaterialTheme.typography.bodyLarge)
    }
}

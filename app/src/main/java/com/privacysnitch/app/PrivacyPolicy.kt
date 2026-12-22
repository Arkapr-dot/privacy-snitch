package com.privacysnitch.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

internal enum class PolicyBlockKind { TITLE, HEADING, BULLET, PARAGRAPH }

internal data class PolicyBlock(val kind: PolicyBlockKind, val text: String)

/** Reads the small part of Markdown that privacy_policy.md uses. Every non-empty line is one block. */
internal fun parsePolicy(markdown: String): List<PolicyBlock> =
    markdown.lines().map(String::trim).filter(String::isNotEmpty).map { line ->
        when {
            line.startsWith("# ") -> PolicyBlock(PolicyBlockKind.TITLE, line.removePrefix("# "))
            line.startsWith("## ") -> PolicyBlock(PolicyBlockKind.HEADING, line.removePrefix("## "))
            line.startsWith("- ") -> PolicyBlock(PolicyBlockKind.BULLET, line.removePrefix("- "))
            else -> PolicyBlock(PolicyBlockKind.PARAGRAPH, line)
        }
    }

// The first file is also the public policy linked from the store, so the two texts can't drift apart.
@Composable
internal fun PrivacyPolicy(modifier: Modifier, onBack: () -> Unit) {
    val resources = LocalResources.current
    val blocks = remember(resources) {
        listOfNotNull(R.raw.privacy_policy, NetworkFeature.policySection).flatMap { part ->
            parsePolicy(resources.openRawResource(part).bufferedReader().use { it.readText() })
        }
    }
    Surface(modifier.fillMaxSize()) {
        Column {
            ScreenBackButton(onBack)
            SelectionContainer {
                LazyColumn(
                    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(blocks) { PolicyText(it) }
                }
            }
        }
    }
}

@Composable
private fun PolicyText(block: PolicyBlock) {
    val typography = MaterialTheme.typography
    when (block.kind) {
        PolicyBlockKind.TITLE -> Text(
            block.text, Modifier.semantics { heading() }, style = typography.headlineSmall
        )
        PolicyBlockKind.HEADING -> Text(
            block.text, Modifier.semantics { heading() }, style = typography.titleMedium
        )
        PolicyBlockKind.BULLET -> Text("•  ${block.text}", style = typography.bodyMedium)
        PolicyBlockKind.PARAGRAPH -> Text(block.text, style = typography.bodyMedium)
    }
}

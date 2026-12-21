package com.privacysnitch.app

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.dp
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

private val publisherLocale = Locale.forLanguageTag("cs")

private val verifiedDateFormatter = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)
    .withLocale(publisherLocale)

@Composable
internal fun PublisherAppRow(
    entry: PublisherApp,
    category: PublisherCategory? = null,
    onClick: () -> Unit
) {
    AppListRow(entry.app, onClick) {
        for (finding in entry.summaryFindings(category)) PublisherReason(finding)
    }
}

@Composable
internal fun coverageLabel(coverage: CategoryCoverage?): String = when {
    coverage == null -> "—"
    coverage.evaluatedCount == 0 -> stringResource(R.string.publisher_unverified)
    coverage.evaluatedCount == 1 -> stringResource(
        R.string.publisher_coverage_one, coverage.matches.size
    )
    else -> stringResource(
        R.string.publisher_coverage_many, coverage.matches.size, coverage.evaluatedCount
    )
}

@Composable
internal fun PublisherReason(finding: PublisherFinding) {
    val reason = statementText(finding.shortReason, finding)
    val sourceLabel = stringResource(R.string.publisher_open_source, sourceTitle(finding.source))
    val linkStyle = SpanStyle(
        color = MaterialTheme.colorScheme.primary,
        textDecoration = TextDecoration.Underline
    )
    Text(
        buildAnnotatedString {
            append(reason)
            append(" · ")
            withLink(LinkAnnotation.Url(finding.source.url, TextLinkStyles(style = linkStyle))) {
                append(sourceLabel)
            }
        },
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
internal fun PublisherFindingRow(finding: PublisherFinding) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        val title = if (finding.outcome == EvidenceOutcome.EXPLICITLY_ABSENT) {
            stringResource(R.string.publisher_absence_heading, stringResource(finding.category.reason))
        } else stringResource(finding.category.title)
        Text(title, style = MaterialTheme.typography.titleMedium)
        Text(statementText(finding.explanation, finding))
        if (finding.namedRecipients != null) {
            Text(stringResource(R.string.policy_named_recipients, finding.namedRecipients))
        }
        PublisherSourceDetails(finding.source)
        HorizontalDivider()
    }
}

@Composable
internal fun DataDeclarationRow(declaration: DataDeclaration) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(stringResource(declaration.data.title), style = MaterialTheme.typography.titleMedium)
        Text(stringResource(R.string.data_purposes, joinedTitles(declaration.purposes.map { it.title })))
        Text(stringResource(R.string.data_recipients, joinedTitles(declaration.recipients.map { it.title })))
        if (declaration.namedRecipients != null) {
            Text(stringResource(R.string.policy_named_recipients, declaration.namedRecipients))
        }
        declaration.condition.note?.let { Text(stringResource(it)) }
        PublisherSourceDetails(declaration.source)
        HorizontalDivider()
    }
}

@Composable
private fun joinedTitles(titles: List<Int>): String =
    if (titles.isEmpty()) stringResource(R.string.data_not_stated)
    else titles.map { stringResource(it) }.joinToString()

@Composable
private fun sourceTitle(source: PublisherSource): String = shared(source.title, source.publisher)

@Composable
private fun statementText(@StringRes text: Int, finding: PublisherFinding): String {
    val statement = shared(text, finding.source.publisher)
    val condition = finding.condition.note?.let { stringResource(it) }
    return if (condition == null) statement else "$statement $condition"
}

@Composable
private fun shared(@StringRes text: Int, publisher: String?): String =
    if (publisher == null) stringResource(text) else stringResource(text, publisher)

@Composable
internal fun PublisherSourceDetails(source: PublisherSource) {
    val uriHandler = LocalUriHandler.current
    var cannotOpen by remember(source.url) { mutableStateOf(false) }
    val style = MaterialTheme.typography.bodySmall
    val textColor = MaterialTheme.colorScheme.onSurfaceVariant
    Text(stringResource(R.string.publisher_passage, source.passage), style = style, color = textColor)
    val documentDate = source.documentDate
    if (documentDate != null) {
        Text(
            stringResource(R.string.publisher_document_date, documentDate.format(verifiedDateFormatter)),
            style = style, color = textColor
        )
    }
    Text(
        stringResource(R.string.publisher_verified_on, source.verifiedOn.format(verifiedDateFormatter)),
        style = style, color = textColor
    )
    TextButton(
        onClick = {
            cannotOpen = try {
                uriHandler.openUri(source.url)
                false
            } catch (_: IllegalArgumentException) {
                true
            }
        },
        contentPadding = PaddingValues(0.dp)
    ) {
        Text(stringResource(R.string.publisher_open_source, sourceTitle(source)))
    }
    if (cannotOpen) Text(stringResource(R.string.publisher_source_error))
}

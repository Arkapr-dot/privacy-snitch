package com.privacysnitch.app

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.delay

/** Android reports a service as on for a moment after it was turned off. */
private val READ_DELAYS = listOf(0L, 1_000L, 2_000L)

/** Walks through apps worth a decision. Android makes every change, this only opens the place and looks again. */
@Composable
internal fun Cleanup(
    reviews: List<AppReview>?,
    read: suspend (String) -> Result<AppPermissionReport>,
    modifier: Modifier,
    onBack: () -> Unit,
    onApp: (String) -> Unit
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val store = remember { CleanupStore(context) }
    var kept by remember { mutableStateOf(store.kept()) }
    var session by rememberSaveable(stateSaver = cleanupSessionSaver) { mutableStateOf(null) }

    val running = session
    if (running == null) {
        val unused = rememberUnusedApps(reviews)
        LaunchedEffect(reviews) {
            store.forgetMissing(reviews.orEmpty().mapTo(mutableSetOf()) { it.app.packageName })
            kept = store.kept()
        }
        val steps = remember(reviews, unused, kept) {
            if (reviews == null || unused == null) null else cleanupSteps(reviews, unused, kept, resources::getString)
        }
        CleanupStart(
            steps, unused, reviews.orEmpty().filter { it.app.packageName in kept }.map { it.app to kept.getValue(it.app.packageName) },
            modifier, onBack,
            onStart = { session = steps?.let { CleanupSession(it) } },
            onOfferAgain = { store.offerAgain(it); kept = store.kept() }
        )
        return
    }

    val goBack = {
        val index = running.index
        session = if (index in 1..running.steps.lastIndex) running.copy(index = index - 1) else null
    }
    BackHandler(onBack = goBack)
    val step = running.current
    if (step == null) {
        CleanupSummary(running, modifier, onClose = { session = null }, onApp)
        return
    }
    val name = step.app.packageName
    key(name) {
        val lifecycle = LocalLifecycleOwner.current.lifecycle
        LaunchedEffect(lifecycle) {
            lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                val visited = session?.current?.visitedSettings == true
                for (pause in if (visited) READ_DELAYS else READ_DELAYS.take(1)) {
                    delay(pause)
                    val result = read(name)
                    session = session?.update(name) { it.readAgain(result, resources::getString) }
                }
            }
        }
        CleanupStepContent(
            step, running.index + 1, running.steps.size, modifier, goBack, onApp,
            onOpened = { session = session?.update(name) { it.copy(visitedSettings = true) } },
            onKeep = {
                store.keep(name, step.keptMarks)
                kept = store.kept()
                session = running.update(name) { it.copy(kept = true) }.copy(index = running.index + 1)
            },
            onNext = { session = running.copy(index = running.index + 1) },
            onFinish = { session = running.copy(index = running.steps.size) }
        )
    }
}

/** Null [steps] mean that the apps are still being read. */
@Composable
internal fun CleanupStart(
    steps: List<CleanupStep>?,
    unused: UnusedState?,
    kept: List<Pair<AnalyzableApp, Set<String>>>,
    modifier: Modifier,
    onBack: () -> Unit,
    onStart: () -> Unit,
    onOfferAgain: (String) -> Unit
) {
    Page(stringResource(R.string.cleanup_title), modifier) {
        Column {
            ScreenHeader(stringResource(R.string.cleanup_title), onBack)
            LazyColumn(contentPadding = pagePadding()) {
                item(key = "intro") {
                    Text(stringResource(R.string.cleanup_intro), style = MaterialTheme.typography.bodyMedium)
                }
                item(key = "start") {
                    Column(Modifier.padding(vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        when {
                            steps == null -> CleanupNote(stringResource(R.string.permission_loading))
                            steps.isEmpty() -> Text(stringResource(R.string.cleanup_none), style = MaterialTheme.typography.bodyMedium)
                            else -> {
                                Text(stringResource(R.string.cleanup_count, steps.size), style = MaterialTheme.typography.titleMedium)
                                Button(onClick = onStart, modifier = Modifier.fillMaxWidth()) {
                                    Text(stringResource(R.string.cleanup_start))
                                }
                            }
                        }
                    }
                }
                item(key = "unused") {
                    when (unused) {
                        UnusedState.AccessNeeded -> {
                            CleanupNote(stringResource(R.string.cleanup_usage_needed))
                            SettingsLink(CleanupTarget.USAGE.open, CleanupTarget.USAGE.action)
                        }
                        UnusedState.TooEarly -> CleanupNote(stringResource(R.string.unused_too_early))
                        UnusedState.Failed -> CleanupNote(stringResource(R.string.unused_failed))
                        is UnusedState.Ready, null -> Unit
                    }
                }
                if (kept.isNotEmpty()) {
                    item(key = "kept") {
                        Column(Modifier.padding(top = 20.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                stringResource(R.string.cleanup_kept_title), Modifier.semantics { heading() },
                                style = MaterialTheme.typography.titleMedium
                            )
                            CleanupNote(stringResource(R.string.cleanup_kept_text))
                        }
                    }
                    items(kept, key = { (app) -> app.packageName }) { (app, marks) ->
                        AppListRow(app, onClick = null) {
                            CleanupNote(marks.mapNotNull(::markTitle).map { stringResource(it) }.joinToString())
                            LinkButton(onClick = { onOfferAgain(app.packageName) }) { Text(stringResource(R.string.cleanup_offer_again)) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun CleanupStepContent(
    step: CleanupStep,
    position: Int,
    count: Int,
    modifier: Modifier,
    onBack: () -> Unit,
    onApp: (String) -> Unit,
    onOpened: () -> Unit,
    onKeep: () -> Unit,
    onNext: () -> Unit,
    onFinish: () -> Unit
) {
    Page(step.app.label, modifier) {
        Column {
            ScreenHeader(stringResource(R.string.cleanup_position, position, count), onBack)
            LazyColumn(contentPadding = pagePadding(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                item(key = "app") {
                    AppListRow(step.app, onClick = if (step.gone) null else ({ onApp(step.app.packageName) })) {
                        step.type.title?.let { CleanupNote(stringResource(R.string.context_type_from_android, stringResource(it))) }
                        step.recordsSince?.let { CleanupNote(openedText(step.lastOpened, it)) }
                    }
                }
                item(key = "result") { StepResult(step) }
                if (!step.gone) {
                    for ((target, items) in step.items.groupBy { it.target }.toSortedMap()) {
                        items(items, key = { it.category.name }) { ItemRow(it, step.type) }
                        item(key = "open:${target.name}") { TargetLink(target, step, onOpened) }
                    }
                    // The place to uninstall is there even when all the access has its own switches.
                    if (step.unused && step.items.none { it.target == CleanupTarget.APP }) {
                        item(key = "open:app") { TargetLink(CleanupTarget.APP, step, onOpened) }
                    }
                }
                item(key = "decision") {
                    FlowRow(
                        Modifier.padding(top = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Button(onClick = onNext) {
                            Text(
                                stringResource(if (step.visitedSettings || step.changed || step.kept) R.string.cleanup_next else R.string.cleanup_skip),
                                textAlign = TextAlign.Center
                            )
                        }
                        if (step.canKeep) OutlinedButton(onClick = onKeep) {
                            Text(stringResource(R.string.cleanup_keep), textAlign = TextAlign.Center)
                        }
                    }
                }
                item(key = "finish") {
                    LinkButton(onClick = onFinish) { Text(stringResource(R.string.cleanup_finish)) }
                }
            }
        }
    }
}

/** Says what really changed, also when it was nothing. Before the first visit to Settings there is nothing to say. */
@Composable
private fun StepResult(step: CleanupStep) {
    val lines = buildList {
        if (step.kept) add(stringResource(R.string.cleanup_kept))
        addAll(changeLines(step))
        if (isEmpty() && step.visitedSettings) add(
            stringResource(
                if (step.items.any { it.state == CleanupState.UNKNOWN }) R.string.cleanup_unreadable else R.string.cleanup_unchanged
            )
        )
    }
    Column(Modifier.announced(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        for (line in lines) Text(line, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
    }
}

@Composable
private fun changeLines(step: CleanupStep): List<String> = buildList {
    if (step.gone) add(stringResource(R.string.change_gone))
    else {
        if (step.removed.isNotEmpty()) add(stringResource(R.string.cleanup_removed, step.removed.names()))
        if (step.rescoped.isNotEmpty()) add(stringResource(R.string.cleanup_rescoped, step.rescoped.names()))
    }
}

@Composable
private fun List<CleanupItem>.names(): String = map { stringResource(it.category.title) }.joinToString()

@Composable
private fun ItemRow(item: CleanupItem, type: AppType) {
    Row(Modifier.fillMaxWidth().readTogether(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        AccessIcon(item.category, null, Modifier.size(22.dp))
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(stringResource(item.category.title), style = MaterialTheme.typography.titleSmall)
            accessContext(type, item.category)?.let { CleanupNote(stringResource(it.reason)) }
            when (item.category) {
                PermissionCategory.ACCESSIBILITY -> CleanupNote(stringResource(R.string.service_accessibility_text))
                PermissionCategory.NOTIFICATION_ACCESS -> CleanupNote(stringResource(R.string.service_notifications_text))
                else -> Unit
            }
            Text(
                when (item.state) {
                    CleanupState.GRANTED -> stringResource(R.string.cleanup_state_granted, item.now)
                    CleanupState.SCOPE_CHANGED -> stringResource(R.string.cleanup_state_rescoped, item.before, item.now)
                    CleanupState.REMOVED -> stringResource(R.string.change_removed)
                    CleanupState.UNKNOWN -> stringResource(R.string.permission_status_unavailable)
                },
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

@Composable
private fun TargetLink(target: CleanupTarget, step: CleanupStep, onOpened: () -> Unit) {
    Column {
        SettingsLink(target.open, target.action, if (target.opensApp) step.app.packageName else null, onOpened)
        CleanupNote(
            when {
                target != CleanupTarget.APP -> stringResource(target.hint, step.app.label)
                step.unused -> stringResource(R.string.cleanup_hint_uninstall)
                else -> stringResource(target.hint)
            }
        )
        HorizontalDivider(Modifier.padding(top = 12.dp))
    }
}

@Composable
internal fun CleanupSummary(session: CleanupSession, modifier: Modifier, onClose: () -> Unit, onApp: (String) -> Unit) {
    val decided = session.steps.filter { it.changed || it.kept }
    val open = session.steps.size - decided.size
    Page(stringResource(R.string.cleanup_summary), modifier) {
        Column {
            ScreenHeader(stringResource(R.string.cleanup_summary), onClose)
            LazyColumn(contentPadding = pagePadding()) {
                item(key = "count") {
                    val changed = decided.count { it.changed }
                    Text(
                        if (changed == 0) stringResource(R.string.cleanup_summary_none) else stringResource(R.string.cleanup_summary_changed, changed),
                        Modifier.padding(bottom = 8.dp), style = MaterialTheme.typography.bodyMedium
                    )
                }
                items(decided, key = { it.app.packageName }) { step ->
                    AppListRow(step.app, onClick = if (step.gone) null else ({ onApp(step.app.packageName) })) {
                        for (line in changeLines(step)) CleanupNote(line)
                        if (step.kept) CleanupNote(stringResource(R.string.cleanup_kept))
                    }
                }
                item(key = "end") {
                    Column(Modifier.padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        if (open > 0) CleanupNote(stringResource(R.string.cleanup_summary_open, open))
                        Button(onClick = onClose) { Text(stringResource(R.string.cleanup_done)) }
                    }
                }
            }
        }
    }
}

@Composable
private fun CleanupNote(text: String) {
    Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

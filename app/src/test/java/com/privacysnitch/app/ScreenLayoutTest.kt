package com.privacysnitch.app

import android.Manifest.permission
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.AndroidComposeTestRule
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.dp
import com.privacysnitch.app.ui.theme.PrivacySnitchTheme
import java.time.Instant
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Sample content that fills every screen, with the longest texts the app can show. */
internal object Samples {
    val phoneApp = AnalyzableApp("cz.tmobile.oneapp", "Můj T-Mobile")
    private val game = AnalyzableApp("test.game", "Nejneobhospodařovávatelnější hra na světě")
    private val names = listOf(
        permission.CAMERA to true, permission.RECORD_AUDIO to true, permission.ACCESS_FINE_LOCATION to true,
        permission.READ_CONTACTS to true, permission.READ_SMS to true, permission.READ_CALL_LOG to true,
        permission.READ_PHONE_STATE to true, permission.READ_CALENDAR to true, permission.BODY_SENSORS to true,
        permission.INTERNET to true, permission.READ_EXTERNAL_STORAGE to false, permission.PACKAGE_USAGE_STATS to null
    )
    private val grants = names.map { (name, granted) -> PermissionGrant(name, granted, false) }
    private val services = EnabledServices(setOf(game.packageName), setOf(game.packageName)).accessFor(game.packageName)
    private val review = buildAppReview(game, grants, 30, 30, services, AppType.GAME)

    val status = ScanStatus(
        ScanSnapshot(
            listOf(
                review, review.copy(app = phoneApp, type = AppType.UNKNOWN),
                AppReview(AnalyzableApp("test.plain", "Hodiny"), emptyList()), AppReview(AnalyzableApp("test.closed", "Banka"), null)
            ),
            Instant.now()
        ),
        failed = true
    )
    val report = AppPermissionReport(
        phoneApp, null,
        names.map { (name, granted) ->
            ReportedPermission(name, explainPermission(name), null, null, granted, false, PermissionGrantMethod.USER, "android")
        },
        review.copy(app = phoneApp)
    )
    val usage = DataOverviewState.Ready(
        DataOverview(
            listOf(
                DataSource(1000, DataSourceKind.SYSTEM, listOf(game, phoneApp), DataUsage(9_000_000_000, 80_000_000, 7_000_000), true),
                DataSource(10_100, DataSourceKind.INSTALLED, listOf(game), DataUsage(800_000_000, 80_000_000, 7_000_000), false),
                DataSource(10_101, DataSourceKind.INSTALLED, listOf(game, phoneApp), DataUsage(700_000, 80_000, 70_000), true),
                DataSource(-4, DataSourceKind.REMOVED, emptyList(), DataUsage(500_000, 80_000, 0), false),
                DataSource(-5, DataSourceKind.TETHERING, emptyList(), DataUsage(400_000, 80_000, 0), false)
            ),
            includesMobile = true
        )
    )
    val changes = ChangesState(
        dailyCheck = true,
        ChangeKind.entries.map { AppChange(1_000_000, game.packageName, game.label, it, setOf(PermissionCategory.CAMERA.name, PermissionCategory.CALL_LOG.name)) }
    )
    val unused = UnusedState.Ready(listOf(UnusedApp(review, 1_000_000), UnusedApp(review.copy(app = phoneApp), null)), 1_000_000)
    val timeline: TimelineState
        get() {
            val now = System.currentTimeMillis()
            fun entry(id: Long, sensor: ObservedSensor, note: ObservationNote, accepted: Boolean) = TimelineEntry(
                Observation(id, sensor, now - id * 600_000, now - id * 600_000 + 90_000, game.packageName, note),
                game.label, accepted, AppType.GAME
            )
            return TimelineState(
                enabled = true, runningSince = now, usageAccess = false,
                entries = listOf(
                    entry(1, ObservedSensor.FRONT_CAMERA, ObservationNote.WORTH_A_LOOK, false),
                    entry(2, ObservedSensor.MICROPHONE, ObservationNote.WORTH_A_LOOK, true),
                    entry(3, ObservedSensor.BACK_CAMERA, ObservationNote.POSSIBLE, false)
                )
            )
        }
}

/**
 * Goes through every screen from top to bottom and looks for what makes it hard to use: text that is
 * cut off, words broken in the middle, content outside the screen, small touch targets and controls
 * without a name for a screen reader.
 */
internal class ScreenInspector(private val rule: AndroidComposeTestRule<*, ComponentActivity>) {
    private val problems = linkedSetOf<String>()

    fun inspect(name: String) {
        repeat(200) {
            rule.waitForIdle()
            check(name)
            if (!scrollOn()) return
        }
        problems += "$name: the end was not reached"
    }

    fun assertNoProblems() = assertTrue(problems.joinToString("\n", "\n"), problems.isEmpty())

    private fun scrollOn(): Boolean {
        val lists = rule.onAllNodes(hasScrollAction()).fetchSemanticsNodes()
            .filter { SemanticsProperties.VerticalScrollAxisRange in it.config }
        val list = lists.lastOrNull() ?: return false
        val range = list.config[SemanticsProperties.VerticalScrollAxisRange]
        if (range.value() >= range.maxValue()) return false
        rule.runOnUiThread { list.config[SemanticsActions.ScrollBy].action?.invoke(0f, list.size.height * 0.6f) }
        rule.waitForIdle()
        return true
    }

    private fun check(name: String) {
        for (root in rule.onAllNodes(isRoot()).fetchSemanticsNodes()) {
            val screen = root.boundsInRoot
            for (node in root.withDescendants()) checkMerged(name, node)
        }
        for (root in rule.onAllNodes(isRoot(), useUnmergedTree = true).fetchSemanticsNodes()) {
            for (node in root.withDescendants()) checkText(name, node, root.boundsInRoot)
        }
    }

    private fun SemanticsNode.withDescendants(): Sequence<SemanticsNode> =
        sequenceOf(this) + children.asSequence().flatMap { it.withDescendants() }

    /** Part of the node can be scrolled away, so sizes come from the layout and not from what is visible. */
    private fun checkMerged(name: String, node: SemanticsNode) {
        if (SemanticsActions.OnClick !in node.config || SemanticsActions.SetText in node.config) return
        val label = node.config.getOrNull(SemanticsProperties.ContentDescription)?.joinToString()
            ?: node.config.getOrNull(SemanticsProperties.Text)?.joinToString { it.text }
        if (label.isNullOrBlank()) problems += "$name: a control without a name at ${node.boundsInRoot}"
        val minimum = with(rule.density) { 48.dp.toPx() } - 1
        val touch = node.touchBoundsInRoot
        val cut = node.boundsInRoot.height < node.size.height
        if (!cut && (touch.height < minimum || touch.width < minimum)) {
            problems += "$name: small target ${touch.width.toInt()} x ${touch.height.toInt()} px: $label"
        }
    }

    private fun checkText(name: String, node: SemanticsNode, screen: Rect) {
        val left = node.positionInRoot.x
        if (left < screen.left - 1 || left + node.size.width > screen.right + 1) {
            problems += "$name: outside the screen: ${node.config.getOrNull(SemanticsProperties.Text) ?: node.config}"
        }
        val action = node.config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action ?: return
        val results = mutableListOf<TextLayoutResult>()
        rule.runOnUiThread { action(results) }
        val layout = results.firstOrNull() ?: return
        val text = layout.layoutInput.text.text
        val widest = (0 until layout.lineCount).maxOf { layout.getLineRight(it) - layout.getLineLeft(it) }
        if (layout.didOverflowHeight || widest > node.size.width + 1) problems += "$name: cut off: $text"
        // The text can be laid out well and still have a parent that is too low for it.
        if (node.layoutInfo.height < layout.size.height) problems += "$name: too low for its text: $text"
        for (line in 0 until layout.lineCount - 1) {
            val end = layout.getLineEnd(line)
            if (end in 1 until text.length && text[end - 1].isLetterOrDigit() && text[end].isLetterOrDigit()) {
                // Technical names have no spaces and may break anywhere.
                val word = text.substring(0, end).takeLastWhile { !it.isWhitespace() } + text.substring(end).takeWhile { !it.isWhitespace() }
                if ('.' !in word && '_' !in word && word.length < 20) problems += "$name: broken word $word in: $text"
            }
        }
    }
}

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36])
class ScreenLayoutTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val inspector by lazy { ScreenInspector(compose) }
    private val page = Modifier.fillMaxSize()

    private fun screens(): Map<String, @Composable () -> Unit> = mapOf(
        "home" to {
            PrivacyHome(Samples.status.snapshot?.publisherOverview, Samples.status, {}, page, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {})
        },
        "first start" to { PrivacyHome(null, ScanStatus(running = true, done = 3, total = 9), {}, page, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}) },
        "failed first scan" to { PrivacyHome(null, ScanStatus(failed = true), {}, page, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}) },
        "all apps" to { ScanResults(Samples.status, HomeAccessGroup.GRANTED, true, page, {}, {}) },
        "apps by access" to { ScanResults(Samples.status, HomeAccessGroup.GRANTED, false, page, {}, {}) },
        "publisher" to { PublisherAppList(Samples.status.snapshot?.publisherOverview, PublisherCategory.AD_TARGETING, Samples.status, page, {}, {}) },
        "data" to { DataOverviewContent(Samples.usage, DataPeriod.WEEK, DataFilter.ALL, page, {}, {}, {}, {}) },
        "data without access" to { DataOverviewContent(DataOverviewState.AccessNeeded, DataPeriod.WEEK, DataFilter.ALL, page, {}, {}, {}, {}) },
        "timeline" to { TimelineContent(Samples.timeline, page, {}, {}, {}, {}, {}, {}) },
        "timeline without notifications" to {
            TimelineContent(Samples.timeline.copy(entries = emptyList(), notificationsOff = true), page, {}, {}, {}, {}, {}, {})
        },
        "changes without notifications" to {
            ChangesContent(Samples.changes.copy(changes = emptyList(), notificationsOff = true), page, {}, {}, {}, {})
        },
        "changes" to { ChangesContent(Samples.changes, page, {}, {}, {}, {}) },
        "unused" to { UnusedAppsContent(Samples.unused, page, {}, {}) },
        "unused without access" to { UnusedAppsContent(UnusedState.AccessNeeded, page, {}, {}) },
        "unused without a scan" to { UnusedAppsContent(UnusedState.NoScan, page, {}, {}) },
        "sharing" to { ServerSharing(page, {}) },
        "policy" to { PrivacyPolicy(page, {}) },
        "system" to { PhoneSystem(page, {}, {}) },
        "detail" to { Detail() },
        "detail before it is read" to { PermissionReport(null, {}, page, emptyList(), emptyList(), emptyList()) },
        "consent" to {
            ConsentDialog(
                R.string.monitor_switch,
                listOf(R.string.monitor_consent_what, R.string.monitor_consent_background, R.string.monitor_consent_keep), {}, {}
            )
        },
        "clear" to { ClearDialog(R.string.timeline_clear, R.string.timeline_clear_text, {}, {}) }
    )

    @Composable
    private fun Detail() = PermissionReport(
        Result.success(Samples.report), {}, page, publisherCatalog[Samples.phoneApp.packageName].orEmpty(),
        publisherAccessCatalog[Samples.phoneApp.packageName].orEmpty(), publisherDataCatalog[Samples.phoneApp.packageName].orEmpty()
    )

    private fun checkEveryScreen() {
        val shown = mutableStateOf<Pair<String, @Composable () -> Unit>?>(null)
        compose.setContent {
            PrivacySnitchTheme { shown.value?.let { (name, screen) -> key(name) { screen() } } }
        }
        for (screen in screens()) {
            shown.value = screen.toPair()
            compose.waitForIdle()
            inspector.inspect(screen.key)
        }
        inspector.assertNoProblems()
    }

    private fun checkIntroduction() {
        compose.setContent { PrivacySnitchTheme { Introduction(agreed = false, page) {} } }
        val next = compose.activity.getString(R.string.intro_next)
        while (true) {
            inspector.inspect("introduction")
            if (compose.onAllNodesWithText(next).fetchSemanticsNodes().isEmpty()) break
            compose.onNodeWithText(next).performClick()
        }
        inspector.assertNoProblems()
    }

    @Test
    @Config(qualifiers = "cs-w320dp-h533dp-xhdpi", fontScale = 2f)
    fun introductionOnASmallPhoneWithLargestText() = checkIntroduction()

    @Test
    @Config(qualifiers = "cs-w640dp-h360dp-land-xhdpi", fontScale = 2f)
    fun introductionInLandscapeWithLargestText() = checkIntroduction()

    @Test
    @Config(qualifiers = "cs-w411dp-h891dp-xhdpi")
    fun ordinaryPhone() = checkEveryScreen()

    @Test
    @Config(qualifiers = "cs-w411dp-h891dp-xhdpi", fontScale = 2f)
    fun largestText() = checkEveryScreen()

    @Test
    @Config(qualifiers = "cs-w320dp-h533dp-xhdpi", fontScale = 2f)
    fun smallPhoneWithLargestText() = checkEveryScreen()

    @Test
    @Config(qualifiers = "cs-w320dp-h533dp-xhdpi")
    fun smallPhone() = checkEveryScreen()

    @Test
    @Config(qualifiers = "cs-w640dp-h360dp-land-xhdpi", fontScale = 2f)
    fun landscapeWithLargestText() = checkEveryScreen()

    @Test
    @Config(qualifiers = "cs-w1280dp-h800dp-xlarge-land-night-mdpi")
    fun darkTablet() = checkEveryScreen()
}

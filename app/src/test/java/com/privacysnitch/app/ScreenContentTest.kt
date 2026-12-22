package com.privacysnitch.app

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollToNode
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** Screens drawn from prepared data. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [26, 36], qualifiers = "w400dp-h800dp")
class ScreenContentTest {
    @get:Rule
    val compose = createComposeRule()

    private fun text(id: Int, vararg values: Any) = RuntimeEnvironment.getApplication().getString(id, *values)

    @Test
    fun dataOverviewKeepsItsPlaceAfterReturningFromAnApp() {
        val sources = (1..40).map {
            DataSource(
                10_000 + it, DataSourceKind.INSTALLED, listOf(AnalyzableApp("test.app$it", "Aplikace $it")),
                DataUsage(1_000L - it, 0, 0), false
            )
        }
        var overviewShown by mutableStateOf(true)
        var state by mutableStateOf<DataOverviewState>(DataOverviewState.Ready(DataOverview(sources, true)))
        compose.setContent {
            val holder = rememberSaveableStateHolder()
            if (overviewShown) holder.SaveableStateProvider("overview") {
                DataOverviewContent(state, DataPeriod.WEEK, DataFilter.ALL, Modifier, {}, {}, {}, {})
            }
        }
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("Aplikace 30"))
        overviewShown = false
        compose.waitForIdle()
        // Coming back reads the amounts again.
        state = DataOverviewState.Loading
        overviewShown = true
        compose.waitForIdle()
        state = DataOverviewState.Ready(DataOverview(sources, true))
        compose.waitForIdle()
        compose.onNodeWithText("Aplikace 30").assertIsDisplayed()
    }

    @Test
    fun recordKeepsItsMeaningWhenTheTypeOfTheAppChangesLater() {
        val observation = Observation(
            1, ObservedSensor.MICROPHONE, System.currentTimeMillis(), null, "test.app", ObservationNote.WORTH_A_LOOK
        )
        // The app became the default one for messages, where the microphone is expected.
        val entry = TimelineEntry(observation, "Test", accepted = false, type = AppType.MESSAGES)
        compose.setContent {
            TimelineContent(TimelineState(true, 1, true, listOf(entry)), Modifier, {}, {}, {}, {}, {}, {})
        }
        val note = text(R.string.note_worth_a_look)
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText(note))
        compose.onNodeWithText(note).assertIsDisplayed()
    }

    @Test
    fun deniedAccessIsNamedEvenWhenTheAppHasNoOther() {
        val app = AnalyzableApp("cz.alza.eshop", "Alza")
        val review = AppReview(app, listOf(SensitiveAccess(PermissionCategory.LOCATION, null, false)))
        compose.setContent {
            PermissionReport(
                Result.success(AppPermissionReport(app, null, emptyList(), review)), {}, Modifier,
                emptyList(), emptyList(), publisherDataCatalog.getValue("cz.alza.eshop")
            )
        }
        compose.onNodeWithText(text(R.string.connections_denied, text(PermissionCategory.LOCATION.title))).assertIsDisplayed()
    }
}

package com.godbeast.datamonitor.ui.screens

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.test.core.app.ApplicationProvider
import com.godbeast.datamonitor.data.speedtest.SpeedTestHistoryStore
import com.godbeast.datamonitor.data.speedtest.SpeedTestPhase
import com.godbeast.datamonitor.data.speedtest.SpeedTestRun
import com.godbeast.datamonitor.data.speedtest.SpeedTestTransfer
import com.godbeast.datamonitor.data.speedtest.SpeedTestUiState
import com.godbeast.datamonitor.ui.theme.ByteMonitorTheme
import com.godbeast.datamonitor.ui.viewmodels.SpeedTestViewModel
import com.godbeast.datamonitor.utils.SizeFormatter
import org.junit.Rule
import org.junit.Test

class SpeedTestHistoryTest {
    @get:Rule val compose = createComposeRule()
    private val transfer = SpeedTestTransfer(32 * SizeFormatter.MB, 4 * SizeFormatter.MB)
    private val mobile = SpeedTestRun(123456L, "mobile", 3.2, 0.4, 73.2, 8.4, transfer = transfer)
    private val wifi = SpeedTestRun(mobile.timestampMillis, "wifi", 8.12, 3.52, 22.8, 4.1)

    @Test fun historyButtonOpensFromReadyScreenWithoutStartingATest() {
        val vm = SpeedTestViewModel(SpeedTestHistoryStore(ApplicationProvider.getApplicationContext()))
        compose.setContent { ByteMonitorTheme { SpeedTestScreen(vm) } }
        compose.onNodeWithContentDescription("Test history").performClick()
        compose.onNodeWithText("Last 20 tests on this device").assertIsDisplayed()
        compose.onNodeWithContentDescription("Close test history").performClick()
        compose.onNodeWithText("Start test").assertIsDisplayed()
    }

    @Test fun onlyCompletedTestsShowTheExpandableTotal() {
        val result = mutableStateOf(SpeedTestUiState(phase = SpeedTestPhase.IDLE, transfer = transfer))
        compose.setContent {
            ByteMonitorTheme { SpeedTestActiveView(result.value, {}, {}, {}) }
        }
        compose.onNodeWithText("Data used").assertDoesNotExist()
        compose.runOnIdle { result.value = result.value.copy(phase = SpeedTestPhase.COMPLETE) }
        compose.onNodeWithText("36 MB").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Data used").performClick()
        compose.onNodeWithText("32 MB").assertExists()
        compose.onNodeWithText("4 MB").assertExists()
        compose.onNodeWithText("Data used").performClick()
        compose.onNodeWithText("4 MB").assertDoesNotExist()
    }

    @Test fun historyFiltersNetworksAndExpandsCurrentAndLegacyRuns() {
        val open = mutableStateOf(true)
        compose.setContent {
            ByteMonitorTheme {
                if (open.value) SpeedTestHistorySheet(listOf(mobile, wifi)) { open.value = false }
            }
        }
        compose.onNodeWithText("36 MB used").assertIsDisplayed().performClick()
        compose.onNodeWithText("32 MB").assertIsDisplayed()
        compose.onNodeWithText("73.2 ms", substring = true).assertIsDisplayed()
        compose.onNode(hasText("Wi-Fi") and isSelectable()).performClick()
        compose.onNodeWithText("36 MB used").assertDoesNotExist()
        compose.onNodeWithText("8.12 MB/s").performClick()
        compose.onNodeWithText("22.8 ms", substring = true).assertIsDisplayed()
        compose.onNodeWithText("0 B used").assertDoesNotExist()
        compose.onNode(hasText("Mobile") and isSelectable()).performClick()
        compose.onNodeWithText("8.12 MB/s").assertDoesNotExist()
        compose.onNodeWithText("36 MB used").assertIsDisplayed()
        compose.onNodeWithContentDescription("Close test history").performClick()
        compose.onNodeWithText("Test history").assertDoesNotExist()
    }

    @Test fun emptyHistoryAndNoNetworkMatchesAreDistinct() {
        val runs = mutableStateOf(emptyList<SpeedTestRun>())
        compose.setContent { ByteMonitorTheme { SpeedTestHistorySheet(runs.value) {} } }
        compose.onNodeWithText("No completed tests yet").assertIsDisplayed()
        compose.runOnIdle { runs.value = listOf(mobile) }
        compose.onNodeWithText("Wi-Fi").performClick()
        compose.onNodeWithText("No Wi-Fi tests in recent history").assertIsDisplayed()
    }
}

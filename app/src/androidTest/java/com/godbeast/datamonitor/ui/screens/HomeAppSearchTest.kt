package com.godbeast.datamonitor.ui.screens

import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createComposeRule
import com.godbeast.datamonitor.ui.theme.ByteMonitorTheme
import com.godbeast.datamonitor.ui.viewmodels.AppUsageInfo
import org.junit.Rule
import org.junit.Test

class HomeAppSearchTest {
    @get:Rule val compose = createComposeRule()

    private fun app(pkg: String, name: String) =
        AppUsageInfo(pkg, name, null, 1024, 1024, 0, 1024, 0, 1024, 0, 0, 0)

    @Test fun searchByLabelAndPackageFollowsPeriodAndCanBeClearedAndClosed() {
        val apps = mutableStateOf(listOf(app("example.browser", "Blue Sky"), app("example.mail", "Inbox")))
        compose.setContent {
            ByteMonitorTheme {
                val input = rememberTextFieldState()
                var open by remember { mutableStateOf(false) }
                val matches = matchingUsageApps(apps.value, input.text.toString())
                LazyColumn {
                    item { HomeAppsHeader("December", if (open) input else null, { open = it }, true) }
                    items(matches) { Text(it.appName) }
                }
            }
        }
        compose.onNodeWithContentDescription("Search apps").performClick()
        val field = compose.onNode(hasSetTextAction())
        field.assertIsFocused().performTextInput("  sKy  ")
        compose.waitUntilDoesNotExist(hasText("Inbox"), 3000)
        compose.onNodeWithText("Blue Sky").assertIsDisplayed()
        field.performTextReplacement("EXAMPLE.MAIL")
        compose.waitUntilExactlyOneExists(hasText("Inbox"), 3000)
        compose.onNodeWithText("Blue Sky").assertDoesNotExist()
        compose.onNodeWithText("December").assertIsDisplayed()
        compose.runOnIdle { apps.value = listOf(app("example.browser", "Blue Sky")) }
        compose.waitUntilDoesNotExist(hasText("Inbox"), 3000)
        compose.onNodeWithContentDescription("Clear search").performClick()
        compose.onNodeWithText("Blue Sky").assertIsDisplayed()
        compose.onNodeWithContentDescription("Close search").performClick()
        field.assertDoesNotExist()
    }
}

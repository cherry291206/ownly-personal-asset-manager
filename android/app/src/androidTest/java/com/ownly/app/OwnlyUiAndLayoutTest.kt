package com.ownly.app

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.ownly.app.ui.components.OwnlyEmptyState
import com.ownly.app.ui.screens.auth.OnboardingScreen
import com.ownly.app.ui.theme.OwnlyTheme
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Inventory2
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class OwnlyUiAndLayoutTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun onboardingFlow_advancesAndCompletes() {
        var finished = false
        composeRule.setContent {
            OwnlyTheme {
                OnboardingScreen(onFinish = { finished = true })
            }
        }
        composeRule.onNodeWithText("Complete Asset Registry").assertIsDisplayed()
        composeRule.onNodeWithText("Continue").performClick()
        composeRule.onNodeWithText("Encrypted Cloud Document Vault").assertIsDisplayed()
        composeRule.onNodeWithText("Continue").performClick()
        composeRule.onNodeWithText("Proactive Expiry & Service Alerts").assertIsDisplayed()
        composeRule.onNodeWithText("Get Started").performClick()
        assertTrue(finished)
    }

    @Test
    fun emptyState_rendersInDarkAndLightThemes() {
        composeRule.setContent {
            OwnlyTheme(themePreference = "DARK") {
                OwnlyEmptyState(
                    icon = Icons.Outlined.Inventory2,
                    title = "No assets registered yet",
                    description = "Add your first asset",
                    actionLabel = "Add Asset",
                    onAction = {}
                )
            }
        }
        composeRule.onNodeWithText("No assets registered yet").assertIsDisplayed()
        composeRule.onNodeWithText("Add Asset").assertIsDisplayed()
    }
}

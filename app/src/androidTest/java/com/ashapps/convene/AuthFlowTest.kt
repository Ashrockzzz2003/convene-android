package com.ashapps.convene

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import org.junit.Before
import org.junit.Rule
import org.junit.Test

@HiltAndroidTest
class AuthFlowTest {

    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Before
    fun setUp() {
        hiltRule.inject()
    }

    @Test
    fun welcome_signIn_showsHub() {
        composeRule.onNodeWithText("Convene").assertIsDisplayed()
        composeRule.onNodeWithText("Sign In").performClick()
        composeRule.onNodeWithTag("email_field").performTextInput("you@example.com")
        composeRule.onNodeWithTag("password_field").performTextInput("password")
        composeRule.onAllNodesWithText("Sign In").get(1).performClick()
        composeRule.waitUntil(5_000) {
            composeRule.onAllNodes(hasText("Hub")).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Hub").assertIsDisplayed()
    }
}

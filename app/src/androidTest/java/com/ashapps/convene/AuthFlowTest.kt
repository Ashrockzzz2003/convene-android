package com.ashapps.convene

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import org.junit.Before
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
@HiltAndroidTest
class AuthFlowTest {

    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val composeRule = createAndroidComposeRule<MainActivity>(UnconfinedTestDispatcher())

    @Before
    fun setUp() {
        hiltRule.inject()
    }

    @Test
    fun welcome_signIn_showsHub() {
        composeRule.onNodeWithText("Convene").assertIsDisplayed()
        composeRule.onNodeWithText("Sign In").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("email_field").performTextInput("you@example.com")
        composeRule.onNodeWithTag("password_field").performTextInput("password")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("sign_in_submit").assertIsDisplayed()
        composeRule.onNodeWithTag("sign_in_submit").performClick()
        composeRule.waitForIdle()
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule
                .onAllNodes(hasText("Hub"), useUnmergedTree = true)
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
        composeRule.onAllNodes(hasText("Hub"), useUnmergedTree = true)[0].assertIsDisplayed()
    }
}

package com.ashapps.convene

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performTextInput
import com.ashapps.convene.di.ConveneSession
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import javax.inject.Inject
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

    @Inject
    lateinit var session: ConveneSession

    @Before
    fun setUp() {
        hiltRule.inject()
        composeRule.resetToWelcome(session)
    }

    @Test
    fun welcome_signIn_showsHub() {
        composeRule.onNodeWithText("Convene").assertIsDisplayed()
        composeRule.onNodeWithText("Sign in").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("email_field").performTextInput("you@example.com")
        composeRule.onNodeWithTag("password_field").performTextInput("password")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("password_field").performImeAction()
        composeRule.waitForIdle()
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule
                .onAllNodes(hasText("Hub"), useUnmergedTree = true)
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
        composeRule.onAllNodes(hasText("Hub"), useUnmergedTree = true)[0].assertIsDisplayed()
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodes(hasText("Main Auditorium"), useUnmergedTree = true)
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onAllNodes(hasText("Main Auditorium"), useUnmergedTree = true)[0].assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Staff directory").performClick()
        composeRule.waitUntil(timeoutMillis = 15_000) {
            composeRule.onAllNodes(hasText("Meera S."), useUnmergedTree = true)
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Meera S.").assertIsDisplayed()
    }
}

package com.ashapps.convene

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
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
class AccessJourneyTest {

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
    fun transportAdmin_seesTransportAndFinance_notHubOrPr() {
        signIn("transport@example.com", "password")
        composeRule.waitUntil(10_000) {
            composeRule.onAllNodes(hasContentDescription("Transport"), useUnmergedTree = true)
                .fetchSemanticsNodes().isNotEmpty()
        }
        assert(
            composeRule.onAllNodes(hasContentDescription("Transport"), useUnmergedTree = true)
                .fetchSemanticsNodes().isNotEmpty(),
        )
        assert(
            composeRule.onAllNodes(hasContentDescription("Finance"), useUnmergedTree = true)
                .fetchSemanticsNodes().isNotEmpty(),
        )
        assert(
            composeRule.onAllNodes(hasContentDescription("Hub"), useUnmergedTree = true)
                .fetchSemanticsNodes().isEmpty(),
        )
        assert(
            composeRule.onAllNodes(hasContentDescription("Design"), useUnmergedTree = true)
                .fetchSemanticsNodes().isEmpty(),
        )
        composeRule.onNodeWithContentDescription("Create venue").assertDoesNotExist()
    }

    @Test
    fun guest_seesNoDeskTabs() {
        signIn("guest@example.com", "password")
        composeRule.waitUntil(10_000) {
            composeRule.onAllNodes(hasText("No desk memberships yet", substring = true), useUnmergedTree = true)
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("No desk memberships yet", substring = true).assertIsDisplayed()
        assert(
            composeRule.onAllNodes(hasContentDescription("Transport"), useUnmergedTree = true)
                .fetchSemanticsNodes().isEmpty(),
        )
    }

    @Test
    fun platformAdmin_seesCreateVenue() {
        signIn("you@example.com", "password")
        composeRule.waitUntil(10_000) {
            composeRule.onAllNodes(hasContentDescription("Create venue"), useUnmergedTree = true)
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithContentDescription("Create venue").assertIsDisplayed()
    }

    @Test
    fun badPassword_showsError_staysOnWelcome() {
        composeRule.onNodeWithText("Sign in").performClick()
        composeRule.waitUntil(10_000) {
            composeRule.onAllNodes(hasTestTag("email_field"), useUnmergedTree = true)
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("email_field").performTextInput("you@example.com")
        composeRule.onNodeWithTag("password_field").performClick()
        composeRule.onNodeWithTag("password_field").performTextInput("wrong")
        composeRule.onNodeWithTag("password_field").performImeAction()
        composeRule.waitUntil(10_000) {
            composeRule.onAllNodes(
                hasText("incorrect", substring = true, ignoreCase = true),
                useUnmergedTree = true,
            ).fetchSemanticsNodes().isNotEmpty()
        }
        assert(
            composeRule.onAllNodes(hasText("Hub"), useUnmergedTree = true)
                .fetchSemanticsNodes().isEmpty(),
        )
    }

    private fun signIn(email: String, password: String) {
        composeRule.onNodeWithText("Sign in").performClick()
        composeRule.waitUntil(10_000) {
            composeRule.onAllNodes(hasTestTag("email_field"), useUnmergedTree = true)
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("email_field").performTextInput(email)
        composeRule.onNodeWithTag("password_field").performClick()
        composeRule.onNodeWithTag("password_field").performTextInput(password)
        composeRule.onNodeWithTag("password_field").performImeAction()
        composeRule.waitForIdle()
    }
}

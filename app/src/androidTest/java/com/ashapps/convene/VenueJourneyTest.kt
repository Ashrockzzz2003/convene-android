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
class VenueJourneyTest {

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
    fun hub_list_opensVenueDetail_adminSeesEdit() {
        composeRule.onNodeWithText("Sign in").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("email_field").performTextInput("you@example.com")
        composeRule.onNodeWithTag("password_field").performTextInput("password")
        composeRule.onNodeWithTag("password_field").performImeAction()
        composeRule.waitUntil(10_000) {
            composeRule.onAllNodes(hasText("Main Auditorium"), useUnmergedTree = true)
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onAllNodes(hasText("Main Auditorium"), useUnmergedTree = true)[0].performClick()
        composeRule.waitUntil(10_000) {
            composeRule.onAllNodes(hasText("Hub › Venue"), useUnmergedTree = true)
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithContentDescription("Edit venue").assertIsDisplayed()
    }

    @Test
    fun financeMember_hubWithoutCreateVenue() {
        composeRule.onNodeWithText("Sign in").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("email_field").performTextInput("finance-member@example.com")
        composeRule.onNodeWithTag("password_field").performTextInput("password")
        composeRule.onNodeWithTag("password_field").performImeAction()
        composeRule.waitUntil(10_000) {
            composeRule.onAllNodes(hasText("Finance"), useUnmergedTree = true)
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithContentDescription("Create venue").assertDoesNotExist()
        assert(
            composeRule.onAllNodes(hasText("Finance"), useUnmergedTree = true)
                .fetchSemanticsNodes().isNotEmpty(),
        )
    }

    @Test
    fun platformAdmin_createVenue_addsToHub() {
        composeRule.onNodeWithText("Sign in").performClick()
        composeRule.waitUntil(10_000) {
            composeRule.onAllNodes(hasTestTag("email_field"), useUnmergedTree = true)
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("email_field").performTextInput("you@example.com")
        composeRule.onNodeWithTag("password_field").performClick()
        composeRule.onNodeWithTag("password_field").performTextInput("password")
        composeRule.onNodeWithTag("password_field").performImeAction()
        composeRule.waitUntil(10_000) {
            composeRule.onAllNodes(hasContentDescription("Create venue"), useUnmergedTree = true)
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithContentDescription("Create venue").performClick()
        composeRule.waitUntil(10_000) {
            composeRule.onAllNodes(hasTestTag("venue_name_field"), useUnmergedTree = true)
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("venue_name_field").performTextInput("Ops Lounge")
        composeRule.onNodeWithTag("venue_description_field").performTextInput("Staff break area")
        composeRule.onNodeWithTag("save_venue_button").performClick()
        composeRule.waitUntil(15_000) {
            composeRule.onAllNodes(hasText("Ops Lounge"), useUnmergedTree = true)
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onAllNodes(hasText("Ops Lounge"), useUnmergedTree = true)[0].assertIsDisplayed()
    }
}

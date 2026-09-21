package com.ashapps.convene

import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.AndroidComposeTestRule
import androidx.test.ext.junit.rules.ActivityScenarioRule
import com.ashapps.convene.di.ConveneSession

fun AndroidComposeTestRule<ActivityScenarioRule<MainActivity>, MainActivity>.resetToWelcome(
    session: ConveneSession,
) {
    runOnIdle { session.signOut() }
    waitForIdle()
    // Mirror MainActivity teardown when the compose LaunchedEffect may not have run yet.
    runOnIdle { session.discardCredentials() }
    waitUntil(timeoutMillis = 10_000) {
        onAllNodes(hasText("Sign in", substring = true, ignoreCase = true), useUnmergedTree = true)
            .fetchSemanticsNodes()
            .isNotEmpty()
    }
}

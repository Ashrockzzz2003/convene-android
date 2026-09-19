package com.ashapps.convene

import app.cash.turbine.test
import com.ashapps.convene.data.model.User
import com.ashapps.convene.di.ConveneSession
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

class ConveneSessionTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun handleSignedIn_updatesCurrentUser() = runTest {
        val session = ConveneSession()
        session.currentUser.test {
            assertNull(awaitItem())
            session.handleSignedIn(User(email = "you@example.com"))
            assertEquals("you@example.com", awaitItem()?.email)
            session.signOut()
            assertNull(awaitItem())
        }
    }
}

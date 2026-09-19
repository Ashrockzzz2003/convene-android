package com.ashapps.convene.ui.auth

import app.cash.turbine.test
import com.ashapps.convene.MainDispatcherRule
import com.ashapps.convene.data.model.AuthLoginResult
import com.ashapps.convene.data.service.MockAuthService
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class SignInViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun login_success_authenticates() = runTest {
        val vm = SignInViewModel(MockAuthService())
        vm.setEmail("you@example.com")
        vm.setPassword("secret")
        var userEmail: String? = null
        vm.login { userEmail = it.email }
        assertEquals("you@example.com", userEmail)
    }

    @Test
    fun login_firsttime_requiresOtp() = runTest {
        val vm = SignInViewModel(MockAuthService())
        vm.setEmail("firsttime@example.com")
        vm.setPassword("secret")
        vm.login()
        vm.uiState.test {
            val state = awaitItem()
            // may already be updated; drain until challenge present or timeout via assert
            var current = state
            if (current.pendingChallenge == null) {
                current = awaitItem()
            }
            assertNotNull(current.pendingChallenge)
            assertEquals("firsttime@example.com", current.pendingChallenge?.email)
            cancelAndIgnoreRemainingEvents()
        }
    }
}

class OtpViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun verify_correctCode_succeeds() = runTest {
        val auth = MockAuthService()
        val challenge = (auth.login("firsttime@example.com", "x") as AuthLoginResult.RequiresOTP).challenge
        val vm = OtpViewModel(auth)
        vm.setCode("123456")
        var email: String? = null
        vm.verify(challenge) { email = it.email }
        assertEquals("firsttime@example.com", email)
    }

    @Test
    fun verify_wrongCode_setsError() = runTest {
        val auth = MockAuthService()
        val challenge = (auth.login("firsttime@example.com", "x") as AuthLoginResult.RequiresOTP).challenge
        val vm = OtpViewModel(auth)
        vm.setCode("000000")
        vm.verify(challenge)
        vm.uiState.test {
            var state = awaitItem()
            if (state.errorMessage == null) state = awaitItem()
            assertTrue(state.errorMessage?.contains("incorrect") == true)
            cancelAndIgnoreRemainingEvents()
        }
    }
}

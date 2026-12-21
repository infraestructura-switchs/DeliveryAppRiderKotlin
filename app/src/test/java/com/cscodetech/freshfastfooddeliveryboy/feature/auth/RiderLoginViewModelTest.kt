package com.cscodetech.freshfastfooddeliveryboy.feature.auth

import com.cscodetech.freshfastfooddeliveryboy.core.result.AppResult
import com.cscodetech.freshfastfooddeliveryboy.core.result.ErrorKind
import com.cscodetech.freshfastfooddeliveryboy.model.LoginUser
import com.google.gson.Gson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RiderLoginViewModelTest {

    private fun fakeLoginResponse(
        result: String = "true",
        token: String? = "synthetic-token",
        complianceStatus: String = "approved"
    ): LoginUser {
        val json = """
            {
              "ResponseCode": "200",
              "Result": "$result",
              "ResponseMsg": "OK",
              "token": ${if (token != null) "\"$token\"" else "null"},
              "compliance_status": "$complianceStatus",
              "rider": { "id": "8001", "name": "Rider Lab", "status": "1" }
            }
        """.trimIndent()
        return Gson().fromJson(json, LoginUser::class.java)
    }

    private open class FakeRepo(
        private val onLogin: () -> AppResult<LoginUser>
    ) : RiderAuthRepository {
        override suspend fun login(mobileOrEmail: String, password: String, imei: String): AppResult<LoginUser> = onLogin()
        override suspend fun requestPasswordReset(mobile: String): AppResult<RiderForgotRequestResult> =
            AppResult.Error("unused", ErrorKind.UNKNOWN)
        override suspend fun confirmPasswordReset(mobile: String, otp: String, password: String, passwordConfirm: String): AppResult<String> =
            AppResult.Error("unused", ErrorKind.UNKNOWN)
        override suspend fun changePassword(riderId: String, currentPassword: String, newPassword: String, passwordConfirm: String): AppResult<String> =
            AppResult.Error("unused", ErrorKind.UNKNOWN)
    }

    @Test
    fun submit_withBlankFields_setsValidationErrorsWithoutCallingRepo() {
        var called = false
        val vm = RiderLoginViewModel(
            repository = FakeRepo {
                called = true
                AppResult.Success(fakeLoginResponse())
            },
            dispatcher = Dispatchers.Unconfined
        )

        vm.submit("LAB", "Enter user", "Enter pass", "Missing token", "Error")

        assertFalse(called)
        assertEquals("Enter user", vm.uiState.value.usernameError)
        assertEquals("Enter pass", vm.uiState.value.passwordError)
    }

    @Test
    fun submit_withApprovedCompliance_emitsAuthenticatedGoToHome() = runBlocking {
        val vm = RiderLoginViewModel(
            repository = FakeRepo {
                AppResult.Success(fakeLoginResponse(complianceStatus = "approved"))
            },
            dispatcher = Dispatchers.Unconfined
        )
        vm.onUsernameChanged("3000000002")
        vm.onPasswordChanged("synthetic-pass")
        vm.onRememberMeChanged(true)

        var effect: RiderLoginEffect? = null
        val job = launch(Dispatchers.Unconfined) { effect = vm.effects.first() }
        vm.submit("LAB", "u", "p", "t", "g")
        job.cancel()

        val auth = effect as? RiderLoginEffect.Authenticated
        assertNotNull(auth)
        assertTrue(auth!!.goToHome)
        assertTrue(auth.rememberMe)
        assertEquals("3000000002", auth.loginId)
        assertNull(vm.uiState.value.bannerError)
    }

    @Test
    fun submit_withMissingToken_showsMissingTokenBannerError() {
        val vm = RiderLoginViewModel(
            repository = FakeRepo {
                AppResult.Success(fakeLoginResponse(token = null))
            },
            dispatcher = Dispatchers.Unconfined
        )
        vm.onUsernameChanged("3000000002")
        vm.onPasswordChanged("synthetic-pass")

        vm.submit("LAB", "u", "p", "Missing token!", "g")

        assertEquals("Missing token!", vm.uiState.value.bannerError)
        assertFalse(vm.uiState.value.isLoading)
    }

    @Test
    fun submit_onNetworkError_surfacesErrorMessage() {
        val vm = RiderLoginViewModel(
            repository = FakeRepo {
                AppResult.Error("Timeout", ErrorKind.TIMEOUT)
            },
            dispatcher = Dispatchers.Unconfined
        )
        vm.onUsernameChanged("3000000002")
        vm.onPasswordChanged("synthetic-pass")

        vm.submit("LAB", "u", "p", "t", "g")

        assertEquals("Timeout", vm.uiState.value.bannerError)
    }
}

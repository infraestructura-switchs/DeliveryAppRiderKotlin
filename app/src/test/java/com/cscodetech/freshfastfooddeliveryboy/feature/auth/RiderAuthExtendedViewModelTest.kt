package com.cscodetech.freshfastfooddeliveryboy.feature.auth

import com.cscodetech.freshfastfooddeliveryboy.core.result.AppResult
import com.cscodetech.freshfastfooddeliveryboy.core.result.ErrorKind
import com.cscodetech.freshfastfooddeliveryboy.model.LoginUser
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

class RiderAuthExtendedViewModelTest {

    private open class StubRiderAuthRepo : RiderAuthRepository {
        override suspend fun login(mobileOrEmail: String, password: String, imei: String): AppResult<LoginUser> =
            AppResult.Error("unused", ErrorKind.UNKNOWN)

        override suspend fun requestPasswordReset(mobile: String): AppResult<RiderForgotRequestResult> =
            AppResult.Success(RiderForgotRequestResult("Código enviado", "654321", "***002"))

        override suspend fun confirmPasswordReset(
            mobile: String,
            otp: String,
            password: String,
            passwordConfirm: String
        ): AppResult<String> = AppResult.Success("Contraseña restablecida")

        override suspend fun changePassword(
            riderId: String,
            currentPassword: String,
            newPassword: String,
            passwordConfirm: String
        ): AppResult<String> = AppResult.Success("Contraseña actualizada")
    }

    @Test
    fun forgotPassword_blankMobile_setsErrorWithoutCallingRepo() {
        var called = false
        val vm = RiderForgotPasswordViewModel(object : StubRiderAuthRepo() {
            override suspend fun requestPasswordReset(mobile: String): AppResult<RiderForgotRequestResult> {
                called = true
                return super.requestPasswordReset(mobile)
            }
        })
        vm.requestOtp("Ingrese móvil", { o, m -> "$o $m" }, { m -> m })
        assertFalse(called)
        assertEquals("Ingrese móvil", vm.uiState.value.mobileError)
    }

    @Test
    fun forgotPassword_twoStepSuccessFlow() {
        val vm = RiderForgotPasswordViewModel(StubRiderAuthRepo(), Dispatchers.Unconfined)
        vm.onMobileChange("3000000002")
        vm.requestOtp("Ingrese móvil", { o, m -> "OTP $o para $m" }, { m -> "Enviado a $m" })

        assertEquals(RiderForgotStep.RESET_PASSWORD, vm.uiState.value.step)
        assertEquals("654321", vm.uiState.value.otp)
        assertEquals("OTP 654321 para ***002", vm.uiState.value.otpInfoMessage)

        vm.onNewPasswordChange("nueva123")
        vm.onConfirmPasswordChange("nueva123")
        vm.resetPassword("OTP inválido", "Mínimo 6", "No coincide")
        assertEquals("Contraseña restablecida", vm.uiState.value.completedMessage)
    }

    @Test
    fun changePassword_validationAndSuccess() {
        val vm = RiderChangePasswordViewModel(StubRiderAuthRepo(), Dispatchers.Unconfined)
        vm.submit("8001", "Actual obligatoria", "Mínimo 6", "No coincide")
        assertEquals("Actual obligatoria", vm.uiState.value.currentPasswordError)
        assertEquals("Mínimo 6", vm.uiState.value.newPasswordError)

        vm.onCurrentPasswordChange("oldpass")
        vm.onNewPasswordChange("newpass123")
        vm.onConfirmPasswordChange("different")
        vm.submit("8001", "Actual obligatoria", "Mínimo 6", "No coincide")
        assertEquals("No coincide", vm.uiState.value.confirmPasswordError)

        vm.onConfirmPasswordChange("newpass123")
        vm.submit("8001", "Actual obligatoria", "Mínimo 6", "No coincide")
        assertNull(vm.uiState.value.bannerError)
        assertEquals("Contraseña actualizada", vm.uiState.value.completedMessage)
    }

    @Test
    fun forgotPassword_invalidShortOtpAndExpiredServerError_allowsRetry() {
        var attempt = 0
        val vm = RiderForgotPasswordViewModel(
            object : StubRiderAuthRepo() {
                override suspend fun confirmPasswordReset(
                    mobile: String,
                    otp: String,
                    password: String,
                    passwordConfirm: String
                ): AppResult<String> {
                    attempt++
                    return if (attempt == 1) {
                        AppResult.Error("Código OTP expirado o inválido", ErrorKind.SERVER)
                    } else {
                        AppResult.Success("Contraseña restablecida tras reintento")
                    }
                }
            },
            Dispatchers.Unconfined
        )
        vm.onMobileChange("3000000002")
        vm.requestOtp("Móvil requerido", { o, m -> "$o $m" }, { m -> m })

        // Invalid 3-digit OTP blocked client-side
        vm.onOtpChange("123")
        vm.onNewPasswordChange("clave123")
        vm.onConfirmPasswordChange("clave123")
        vm.resetPassword("OTP inválido", "Mínimo 6", "No coincide")
        assertEquals("OTP inválido", vm.uiState.value.otpError)
        assertEquals(0, attempt)

        // 6-digit expired OTP surfaces error from backend
        vm.onOtpChange("000000")
        vm.resetPassword("OTP inválido", "Mínimo 6", "No coincide")
        assertEquals("Código OTP expirado o inválido", vm.uiState.value.bannerError)
        assertNull(vm.uiState.value.completedMessage)

        // Retry with valid OTP succeeds
        vm.onOtpChange("654321")
        vm.resetPassword("OTP inválido", "Mínimo 6", "No coincide")
        assertEquals("Contraseña restablecida tras reintento", vm.uiState.value.completedMessage)
    }
}

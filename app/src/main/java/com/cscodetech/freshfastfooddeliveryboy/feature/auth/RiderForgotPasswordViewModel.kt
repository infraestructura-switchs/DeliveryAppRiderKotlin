package com.cscodetech.freshfastfooddeliveryboy.feature.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cscodetech.freshfastfooddeliveryboy.core.result.AppResult
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class RiderForgotStep {
    REQUEST_MOBILE,
    RESET_PASSWORD
}

data class RiderForgotPasswordUiState(
    val step: RiderForgotStep = RiderForgotStep.REQUEST_MOBILE,
    val mobile: String = "",
    val otp: String = "",
    val newPassword: String = "",
    val confirmPassword: String = "",
    val mobileError: String? = null,
    val otpError: String? = null,
    val newPasswordError: String? = null,
    val confirmPasswordError: String? = null,
    val otpInfoMessage: String? = null,
    val otpFromServer: String = "",
    val mobileMasked: String = "",
    val bannerError: String? = null,
    val isLoading: Boolean = false,
    val completedMessage: String? = null
)

class RiderForgotPasswordViewModel(
    private val repository: RiderAuthRepository = RemoteRiderAuthRepository(),
    private val dispatcher: CoroutineDispatcher = Dispatchers.Main.immediate
) : ViewModel() {

    private val _uiState = MutableStateFlow(RiderForgotPasswordUiState())
    val uiState: StateFlow<RiderForgotPasswordUiState> = _uiState.asStateFlow()

    fun onMobileChange(value: String) {
        _uiState.update { it.copy(mobile = value, mobileError = null, bannerError = null) }
    }

    fun onOtpChange(value: String) {
        _uiState.update { it.copy(otp = value.filter { ch -> ch.isDigit() }.take(6), otpError = null, bannerError = null) }
    }

    fun onNewPasswordChange(value: String) {
        _uiState.update { it.copy(newPassword = value, newPasswordError = null, bannerError = null) }
    }

    fun onConfirmPasswordChange(value: String) {
        _uiState.update { it.copy(confirmPassword = value, confirmPasswordError = null, bannerError = null) }
    }

    fun requestOtp(
        mobileRequiredError: String,
        formatOtpShown: (otp: String, masked: String) -> String,
        formatOtpGeneric: (masked: String) -> String
    ) {
        val current = _uiState.value
        if (current.isLoading) return
        val trimmedMobile = current.mobile.trim()
        if (trimmedMobile.isEmpty()) {
            _uiState.update { it.copy(mobileError = mobileRequiredError) }
            return
        }
        _uiState.update { it.copy(isLoading = true, mobileError = null, bannerError = null) }
        viewModelScope.launch(dispatcher) {
            when (val result = repository.requestPasswordReset(trimmedMobile)) {
                is AppResult.Success -> {
                    val data = result.data
                    val info = if (data.otp.isNotBlank()) {
                        formatOtpShown(data.otp, data.mobileMasked)
                    } else {
                        formatOtpGeneric(data.mobileMasked)
                    }
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            step = RiderForgotStep.RESET_PASSWORD,
                            mobile = trimmedMobile,
                            otp = data.otp.ifBlank { it.otp },
                            otpFromServer = data.otp,
                            mobileMasked = data.mobileMasked,
                            otpInfoMessage = info,
                            bannerError = null
                        )
                    }
                }
                is AppResult.Error -> {
                    _uiState.update { it.copy(isLoading = false, bannerError = result.message) }
                }
            }
        }
    }

    fun resetPassword(
        otpInvalidError: String,
        passwordShortError: String,
        passwordMismatchError: String
    ) {
        val current = _uiState.value
        if (current.isLoading) return
        val trimmedOtp = current.otp.trim()
        val next = current.newPassword.trim()
        val confirm = current.confirmPassword.trim()

        var hasError = false
        var otpErr: String? = null
        var passErr: String? = null
        var confErr: String? = null

        if (trimmedOtp.length != 6) {
            otpErr = otpInvalidError
            hasError = true
        }
        if (next.length < 6) {
            passErr = passwordShortError
            hasError = true
        }
        if (next != confirm) {
            confErr = passwordMismatchError
            hasError = true
        }
        if (hasError) {
            _uiState.update {
                it.copy(
                    otpError = otpErr,
                    newPasswordError = passErr,
                    confirmPasswordError = confErr
                )
            }
            return
        }

        _uiState.update {
            it.copy(
                isLoading = true,
                otpError = null,
                newPasswordError = null,
                confirmPasswordError = null,
                bannerError = null
            )
        }
        viewModelScope.launch(dispatcher) {
            when (val result = repository.confirmPasswordReset(current.mobile.trim(), trimmedOtp, next, confirm)) {
                is AppResult.Success -> {
                    _uiState.update { it.copy(isLoading = false, completedMessage = result.data) }
                }
                is AppResult.Error -> {
                    _uiState.update { it.copy(isLoading = false, bannerError = result.message) }
                }
            }
        }
    }
}

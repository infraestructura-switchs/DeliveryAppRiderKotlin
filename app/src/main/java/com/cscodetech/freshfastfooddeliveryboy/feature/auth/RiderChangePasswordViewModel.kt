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

data class RiderChangePasswordUiState(
    val currentPassword: String = "",
    val newPassword: String = "",
    val confirmPassword: String = "",
    val currentPasswordError: String? = null,
    val newPasswordError: String? = null,
    val confirmPasswordError: String? = null,
    val bannerError: String? = null,
    val isLoading: Boolean = false,
    val completedMessage: String? = null
)

class RiderChangePasswordViewModel(
    private val repository: RiderAuthRepository = RemoteRiderAuthRepository(),
    private val dispatcher: CoroutineDispatcher = Dispatchers.Main.immediate
) : ViewModel() {

    private val _uiState = MutableStateFlow(RiderChangePasswordUiState())
    val uiState: StateFlow<RiderChangePasswordUiState> = _uiState.asStateFlow()

    fun onCurrentPasswordChange(value: String) {
        _uiState.update { it.copy(currentPassword = value, currentPasswordError = null, bannerError = null) }
    }

    fun onNewPasswordChange(value: String) {
        _uiState.update { it.copy(newPassword = value, newPasswordError = null, bannerError = null) }
    }

    fun onConfirmPasswordChange(value: String) {
        _uiState.update { it.copy(confirmPassword = value, confirmPasswordError = null, bannerError = null) }
    }

    fun submit(
        riderId: String,
        currentRequiredError: String,
        passwordShortError: String,
        passwordMismatchError: String
    ) {
        val current = _uiState.value
        if (current.isLoading) return

        val curr = current.currentPassword.trim()
        val next = current.newPassword.trim()
        val confirm = current.confirmPassword.trim()

        var currErr: String? = null
        var nextErr: String? = null
        var confErr: String? = null

        if (curr.isEmpty()) currErr = currentRequiredError
        if (next.length < 6) nextErr = passwordShortError
        if (next != confirm) confErr = passwordMismatchError

        if (currErr != null || nextErr != null || confErr != null) {
            _uiState.update {
                it.copy(
                    currentPasswordError = currErr,
                    newPasswordError = nextErr,
                    confirmPasswordError = confErr
                )
            }
            return
        }

        _uiState.update {
            it.copy(
                isLoading = true,
                currentPasswordError = null,
                newPasswordError = null,
                confirmPasswordError = null,
                bannerError = null
            )
        }

        viewModelScope.launch(dispatcher) {
            when (val result = repository.changePassword(riderId, curr, next, confirm)) {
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

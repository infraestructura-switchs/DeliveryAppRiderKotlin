package com.cscodetech.freshfastfooddeliveryboy.feature.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.cscodetech.freshfastfooddeliveryboy.core.result.AppResult
import com.cscodetech.freshfastfooddeliveryboy.model.LoginUser
import com.cscodetech.freshfastfooddeliveryboy.retrofit.LoginApi
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class RiderLoginUiState(
    val username: String = "",
    val password: String = "",
    val rememberMe: Boolean = false,
    val usernameError: String? = null,
    val passwordError: String? = null,
    val bannerError: String? = null,
    val isLoading: Boolean = false
)

sealed interface RiderLoginEffect {
    data class Authenticated(
        val response: LoginUser,
        val loginId: String,
        val rememberMe: Boolean,
        val goToHome: Boolean
    ) : RiderLoginEffect

    data object NavigateForgotPassword : RiderLoginEffect
}

class RiderLoginViewModel(
    private val repository: RiderAuthRepository,
    initialRememberedUser: String = "",
    initialRememberChecked: Boolean = false,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Main
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        RiderLoginUiState(
            username = if (initialRememberChecked) initialRememberedUser else "",
            rememberMe = initialRememberChecked
        )
    )
    val uiState: StateFlow<RiderLoginUiState> = _uiState.asStateFlow()

    private val _effects = MutableSharedFlow<RiderLoginEffect>(extraBufferCapacity = 1)
    val effects: SharedFlow<RiderLoginEffect> = _effects.asSharedFlow()

    fun onUsernameChanged(value: String) {
        _uiState.update { it.copy(username = value, usernameError = null, bannerError = null) }
    }

    fun onPasswordChanged(value: String) {
        _uiState.update { it.copy(password = value, passwordError = null, bannerError = null) }
    }

    fun onRememberMeChanged(checked: Boolean) {
        _uiState.update { it.copy(rememberMe = checked) }
    }

    fun onForgotPasswordClicked() {
        _effects.tryEmit(RiderLoginEffect.NavigateForgotPassword)
    }

    fun submit(
        imei: String,
        emptyUserMsg: String,
        emptyPasswordMsg: String,
        missingTokenMsg: String,
        genericErrorMsg: String
    ) {
        val current = _uiState.value
        if (current.isLoading) {
            return
        }
        val trimmedUser = current.username.trim()
        val rawPassword = current.password

        if (!LoginApi.isCredentialsValid(trimmedUser, rawPassword)) {
            _uiState.update {
                it.copy(
                    usernameError = if (trimmedUser.isEmpty()) emptyUserMsg else null,
                    passwordError = if (rawPassword.isEmpty()) emptyPasswordMsg else null
                )
            }
            return
        }

        viewModelScope.launch(dispatcher) {
            _uiState.update { it.copy(isLoading = true, bannerError = null) }
            when (val result = repository.login(trimmedUser, rawPassword, imei)) {
                is AppResult.Error -> {
                    _uiState.update { it.copy(isLoading = false, bannerError = result.message) }
                }

                is AppResult.Success -> {
                    val response = result.data
                    if (!LoginApi.isSuccess(response)) {
                        val missingToken = response.user != null &&
                            response.token.isNullOrBlank() &&
                            "true".equals(response.result, ignoreCase = true)
                        val msg = if (missingToken) {
                            missingTokenMsg
                        } else {
                            response.responseMsg?.takeIf { it.isNotBlank() } ?: genericErrorMsg
                        }
                        _uiState.update { it.copy(isLoading = false, bannerError = msg) }
                        return@launch
                    }

                    val goToHome = "approved".equals(response.complianceStatus, ignoreCase = true)
                    _uiState.update { it.copy(isLoading = false) }
                    _effects.emit(
                        RiderLoginEffect.Authenticated(
                            response = response,
                            loginId = trimmedUser,
                            rememberMe = current.rememberMe,
                            goToHome = goToHome
                        )
                    )
                }
            }
        }
    }

    class Factory(
        private val repository: RiderAuthRepository,
        private val initialRememberedUser: String,
        private val initialRememberChecked: Boolean
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return RiderLoginViewModel(
                repository = repository,
                initialRememberedUser = initialRememberedUser,
                initialRememberChecked = initialRememberChecked
            ) as T
        }
    }
}

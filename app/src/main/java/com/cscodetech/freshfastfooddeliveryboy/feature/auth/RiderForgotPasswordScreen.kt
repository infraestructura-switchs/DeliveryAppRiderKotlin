package com.cscodetech.freshfastfooddeliveryboy.feature.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.cscodetech.freshfastfooddeliveryboy.R
import com.cscodetech.freshfastfooddeliveryboy.ui.components.ChasquiAppBadge
import com.cscodetech.freshfastfooddeliveryboy.ui.components.ChasquiCard
import com.cscodetech.freshfastfooddeliveryboy.ui.components.ChasquiErrorBanner
import com.cscodetech.freshfastfooddeliveryboy.ui.components.ChasquiInfoBanner
import com.cscodetech.freshfastfooddeliveryboy.ui.components.ChasquiPrimaryButton
import com.cscodetech.freshfastfooddeliveryboy.ui.components.ChasquiSecondaryButton
import com.cscodetech.freshfastfooddeliveryboy.ui.components.ChasquiSystemBars
import com.cscodetech.freshfastfooddeliveryboy.ui.components.ChasquiTextField
import com.cscodetech.freshfastfooddeliveryboy.ui.components.ChasquiTopBar
import com.cscodetech.freshfastfooddeliveryboy.ui.theme.ChasquiColors

@Composable
fun RiderForgotPasswordScreen(
    state: RiderForgotPasswordUiState,
    onBack: () -> Unit,
    onMobileChange: (String) -> Unit,
    onOtpChange: (String) -> Unit,
    onNewPasswordChange: (String) -> Unit,
    onConfirmPasswordChange: (String) -> Unit,
    onRequestOtp: () -> Unit,
    onResetPassword: () -> Unit
) {
    val focusManager = LocalFocusManager.current
    ChasquiSystemBars(statusBarColor = ChasquiColors.BrandPrimary, darkIcons = false, edgeToEdge = true)

    Scaffold(
        containerColor = ChasquiColors.Background,
        topBar = {
            ChasquiTopBar(
                title = stringResource(id = R.string.forgot_password_title),
                onNavigateBack = onBack
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(ChasquiColors.Background)
                .padding(innerPadding)
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            ChasquiAppBadge(label = stringResource(id = R.string.chasqui_badge_rider))

            Text(
                text = stringResource(
                    id = if (state.step == RiderForgotStep.REQUEST_MOBILE) {
                        R.string.forgot_step_mobile_hint
                    } else {
                        R.string.forgot_step_reset_hint
                    }
                ),
                style = MaterialTheme.typography.bodyLarge,
                color = ChasquiColors.TextSecondary
            )

            ChasquiCard {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (!state.bannerError.isNullOrBlank()) {
                        ChasquiErrorBanner(message = state.bannerError)
                    }

                    if (state.step == RiderForgotStep.REQUEST_MOBILE) {
                        ChasquiTextField(
                            value = state.mobile,
                            onValueChange = onMobileChange,
                            label = stringResource(id = R.string.activity_login_username_title),
                            errorText = state.mobileError,
                            leadingIcon = Icons.Filled.Phone,
                            enabled = !state.isLoading,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Phone,
                                imeAction = ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(
                                onDone = {
                                    focusManager.clearFocus()
                                    onRequestOtp()
                                }
                            )
                        )

                        ChasquiPrimaryButton(
                            text = stringResource(id = R.string.forgot_request_button),
                            loadingText = stringResource(id = R.string.chasqui_sending_code),
                            onClick = {
                                focusManager.clearFocus()
                                onRequestOtp()
                            },
                            loading = state.isLoading
                        )
                    } else {
                        if (!state.otpInfoMessage.isNullOrBlank()) {
                            ChasquiInfoBanner(message = state.otpInfoMessage)
                        }

                        ChasquiTextField(
                            value = state.otp,
                            onValueChange = onOtpChange,
                            label = stringResource(id = R.string.forgot_otp_label),
                            errorText = state.otpError,
                            leadingIcon = Icons.Filled.Lock,
                            enabled = !state.isLoading,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Number,
                                imeAction = ImeAction.Next
                            ),
                            keyboardActions = KeyboardActions(
                                onNext = { focusManager.moveFocus(FocusDirection.Down) }
                            )
                        )

                        ChasquiTextField(
                            value = state.newPassword,
                            onValueChange = onNewPasswordChange,
                            label = stringResource(id = R.string.forgot_new_password_label),
                            errorText = state.newPasswordError,
                            isPassword = true,
                            enabled = !state.isLoading,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Password,
                                imeAction = ImeAction.Next
                            ),
                            keyboardActions = KeyboardActions(
                                onNext = { focusManager.moveFocus(FocusDirection.Down) }
                            )
                        )

                        ChasquiTextField(
                            value = state.confirmPassword,
                            onValueChange = onConfirmPasswordChange,
                            label = stringResource(id = R.string.forgot_confirm_password_label),
                            errorText = state.confirmPasswordError,
                            isPassword = true,
                            enabled = !state.isLoading,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Password,
                                imeAction = ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(
                                onDone = {
                                    focusManager.clearFocus()
                                    onResetPassword()
                                }
                            )
                        )

                        ChasquiPrimaryButton(
                            text = stringResource(id = R.string.forgot_reset_button),
                            loadingText = stringResource(id = R.string.chasqui_saving),
                            onClick = {
                                focusManager.clearFocus()
                                onResetPassword()
                            },
                            loading = state.isLoading
                        )

                        ChasquiSecondaryButton(
                            text = stringResource(id = R.string.forgot_resend_button),
                            onClick = onRequestOtp,
                            enabled = !state.isLoading
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

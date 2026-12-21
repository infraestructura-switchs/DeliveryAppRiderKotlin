package com.cscodetech.freshfastfooddeliveryboy.activity

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.cscodetech.freshfastfooddeliveryboy.R
import com.cscodetech.freshfastfooddeliveryboy.feature.auth.RiderForgotPasswordScreen
import com.cscodetech.freshfastfooddeliveryboy.feature.auth.RiderForgotPasswordViewModel
import com.cscodetech.freshfastfooddeliveryboy.ui.theme.ChasquiTheme
import com.cscodetech.freshfastfooddeliveryboy.utils.ApiMessageLocalizer
import com.cscodetech.freshfastfooddeliveryboy.utils.AppFeedback

class ForgotPasswordActivity : LocaleAwareActivity() {

    private val viewModel: RiderForgotPasswordViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            ChasquiTheme {
                val state by viewModel.uiState.collectAsState()

                LaunchedEffect(state.completedMessage) {
                    val message = state.completedMessage ?: return@LaunchedEffect
                    AppFeedback.showLong(
                        this@ForgotPasswordActivity,
                        ApiMessageLocalizer.localize(this@ForgotPasswordActivity, message)
                    )
                    finish()
                }

                RiderForgotPasswordScreen(
                    state = state,
                    onBack = { finish() },
                    onMobileChange = viewModel::onMobileChange,
                    onOtpChange = viewModel::onOtpChange,
                    onNewPasswordChange = viewModel::onNewPasswordChange,
                    onConfirmPasswordChange = viewModel::onConfirmPasswordChange,
                    onRequestOtp = {
                        viewModel.requestOtp(
                            mobileRequiredError = getString(R.string.error_enter_valid_mobile),
                            formatOtpShown = { otp, masked ->
                                getString(R.string.forgot_otp_shown, otp, masked)
                            },
                            formatOtpGeneric = { masked ->
                                getString(R.string.forgot_otp_sent_generic, masked)
                            }
                        )
                    },
                    onResetPassword = {
                        viewModel.resetPassword(
                            otpInvalidError = getString(R.string.error_otp_invalid),
                            passwordShortError = getString(R.string.error_password_short),
                            passwordMismatchError = getString(R.string.error_password_mismatch)
                        )
                    }
                )
            }
        }
    }
}

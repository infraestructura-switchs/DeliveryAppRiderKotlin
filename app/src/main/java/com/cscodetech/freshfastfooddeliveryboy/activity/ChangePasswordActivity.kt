package com.cscodetech.freshfastfooddeliveryboy.activity

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.cscodetech.freshfastfooddeliveryboy.R
import com.cscodetech.freshfastfooddeliveryboy.feature.auth.RiderChangePasswordScreen
import com.cscodetech.freshfastfooddeliveryboy.feature.auth.RiderChangePasswordViewModel
import com.cscodetech.freshfastfooddeliveryboy.ui.theme.ChasquiTheme
import com.cscodetech.freshfastfooddeliveryboy.utils.ApiMessageLocalizer
import com.cscodetech.freshfastfooddeliveryboy.utils.AppFeedback
import com.cscodetech.freshfastfooddeliveryboy.utils.SessionManager

/**
 * Authenticated password change screen for CHASQUI Domiciliarios.
 * Security (M03): never persists the new plaintext password back into SharedPreferences.
 */
class ChangePasswordActivity : LocaleAwareActivity() {

    private val viewModel: RiderChangePasswordViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val sessionManager = SessionManager(this)
        val user = sessionManager.getUserDetails("")
        if (user == null) {
            finish()
            return
        }
        val riderId = user.id ?: ""

        setContent {
            ChasquiTheme {
                val state by viewModel.uiState.collectAsState()

                LaunchedEffect(state.completedMessage) {
                    val message = state.completedMessage ?: return@LaunchedEffect
                    AppFeedback.showLong(
                        this@ChangePasswordActivity,
                        ApiMessageLocalizer.localize(this@ChangePasswordActivity, message)
                    )
                    finish()
                }

                RiderChangePasswordScreen(
                    state = state,
                    onBack = { finish() },
                    onCurrentPasswordChange = viewModel::onCurrentPasswordChange,
                    onNewPasswordChange = viewModel::onNewPasswordChange,
                    onConfirmPasswordChange = viewModel::onConfirmPasswordChange,
                    onSubmit = {
                        viewModel.submit(
                            riderId = riderId,
                            currentRequiredError = getString(R.string.error_enter_password),
                            passwordShortError = getString(R.string.error_password_short),
                            passwordMismatchError = getString(R.string.error_password_mismatch)
                        )
                    }
                )
            }
        }
    }
}

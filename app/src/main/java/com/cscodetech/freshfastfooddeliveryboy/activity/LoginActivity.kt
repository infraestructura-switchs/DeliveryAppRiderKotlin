package com.cscodetech.freshfastfooddeliveryboy.activity

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cscodetech.freshfastfooddeliveryboy.R
import com.cscodetech.freshfastfooddeliveryboy.feature.auth.RemoteRiderAuthRepository
import com.cscodetech.freshfastfooddeliveryboy.feature.auth.RiderLoginEffect
import com.cscodetech.freshfastfooddeliveryboy.feature.auth.RiderLoginScreen
import com.cscodetech.freshfastfooddeliveryboy.feature.auth.RiderLoginViewModel
import com.cscodetech.freshfastfooddeliveryboy.ui.theme.ChasquiTheme
import com.cscodetech.freshfastfooddeliveryboy.utils.ApiMessageLocalizer
import com.cscodetech.freshfastfooddeliveryboy.utils.AppFeedback
import com.cscodetech.freshfastfooddeliveryboy.utils.SessionManager
import com.cscodetech.freshfastfooddeliveryboy.utils.Utiles

/**
 * M04-M06 Pilot: Migrated from Java/XML to Kotlin + Jetpack Compose + Material 3 + ViewModel.
 * Preserves 100% functional parity with legacy LoginActivity while removing plaintext password storage
 * and static GetResult.myListener callbacks.
 */
class LoginActivity : LocaleAwareActivity() {

    private lateinit var sessionManager: SessionManager
    private lateinit var viewModel: RiderLoginViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        supportActionBar?.hide()

        sessionManager = SessionManager(this)
        if (sessionManager.isLoggedIn) {
            if (sessionManager.needsComplianceOnboarding()) {
                val compliance = Intent(this, RiderComplianceActivity::class.java)
                compliance.putExtra(RiderComplianceActivity.EXTRA_GATE_HOME, true)
                startActivity(compliance)
            } else {
                startActivity(Intent(this, HomeActivity::class.java))
            }
            finish()
            return
        }

        val rememberedChecked = sessionManager.getBooleanData(SessionManager.KEY_REMEMBER_CHECKED)
        val rememberedUser = if (rememberedChecked) {
            sessionManager.getStringData(SessionManager.KEY_REMEMBER_USER)
        } else {
            ""
        }

        val factory = RiderLoginViewModel.Factory(
            repository = RemoteRiderAuthRepository(),
            initialRememberedUser = rememberedUser,
            initialRememberChecked = rememberedChecked
        )
        viewModel = ViewModelProvider(this, factory)[RiderLoginViewModel::class.java]

        setContent {
            ChasquiTheme {
                val state by viewModel.uiState.collectAsStateWithLifecycle()

                LaunchedEffect(Unit) {
                    viewModel.effects.collect { effect ->
                        when (effect) {
                            RiderLoginEffect.NavigateForgotPassword -> {
                                startActivity(Intent(this@LoginActivity, ForgotPasswordActivity::class.java))
                            }

                            is RiderLoginEffect.Authenticated -> {
                                val response = effect.response
                                val msg = response.responseMsg?.let {
                                    ApiMessageLocalizer.localize(this@LoginActivity, it)
                                } ?: getString(R.string.error_auth_generic)
                                AppFeedback.showLong(this@LoginActivity, msg)

                                sessionManager.saveLoginSession(
                                    response.user,
                                    response.currency,
                                    effect.rememberMe,
                                    effect.loginId,
                                    "", // M03: never store plaintext password
                                    response.token
                                )
                                sessionManager.setCurrencyConfig(response.currencyConfig)
                                sessionManager.setStringData(SessionManager.currncy, response.currency)
                                sessionManager.saveComplianceFromLogin(
                                    response.complianceStatus,
                                    response.complianceCanActivate,
                                    response.compliance
                                )
                                val active = "1".equals(response.user?.status, ignoreCase = true)
                                sessionManager.setBooleanData("status", active)

                                if (effect.goToHome) {
                                    startActivity(Intent(this@LoginActivity, HomeActivity::class.java))
                                } else {
                                    val compliance = Intent(this@LoginActivity, RiderComplianceActivity::class.java)
                                    compliance.putExtra(RiderComplianceActivity.EXTRA_GATE_HOME, true)
                                    startActivity(compliance)
                                }
                                finish()
                            }
                        }
                    }
                }

                RiderLoginScreen(
                    state = state,
                    onUsernameChange = viewModel::onUsernameChanged,
                    onPasswordChange = viewModel::onPasswordChanged,
                    onRememberMeChange = viewModel::onRememberMeChanged,
                    onSubmit = {
                        viewModel.submit(
                            imei = Utiles.getIMEI(this@LoginActivity),
                            emptyUserMsg = getString(R.string.error_enter_mobile_or_email),
                            emptyPasswordMsg = getString(R.string.error_enter_password),
                            missingTokenMsg = getString(R.string.error_session_token_missing),
                            genericErrorMsg = getString(R.string.error_auth_generic)
                        )
                    },
                    onForgotPassword = viewModel::onForgotPasswordClicked
                )
            }
        }
    }
}

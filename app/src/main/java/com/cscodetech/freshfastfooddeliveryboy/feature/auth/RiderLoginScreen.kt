package com.cscodetech.freshfastfooddeliveryboy.feature.auth

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.cscodetech.freshfastfooddeliveryboy.R
import com.cscodetech.freshfastfooddeliveryboy.ui.components.ChasquiAppBadge
import com.cscodetech.freshfastfooddeliveryboy.ui.components.ChasquiCard
import com.cscodetech.freshfastfooddeliveryboy.ui.components.ChasquiErrorBanner
import com.cscodetech.freshfastfooddeliveryboy.ui.components.ChasquiPrimaryButton
import com.cscodetech.freshfastfooddeliveryboy.ui.components.ChasquiSystemBars
import com.cscodetech.freshfastfooddeliveryboy.ui.components.ChasquiTextField
import com.cscodetech.freshfastfooddeliveryboy.ui.theme.ChasquiColors

@Composable
fun RiderLoginScreen(
    state: RiderLoginUiState,
    onUsernameChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onRememberMeChange: (Boolean) -> Unit,
    onSubmit: () -> Unit,
    onForgotPassword: () -> Unit
) {
    val focusManager = LocalFocusManager.current
    ChasquiSystemBars(
        statusBarColor = ChasquiColors.BrandPrimary,
        darkIcons = false,
        edgeToEdge = true
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ChasquiColors.Background)
            .navigationBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Brand header band — distinct CHASQUI Domiciliarios operational identity, seamless behind status bar
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(ChasquiColors.BrandPrimary, ChasquiColors.BrandAction)
                    ),
                    shape = RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp)
                )
                .statusBarsPadding()
                .padding(horizontal = 20.dp, vertical = 20.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color.White,
                    shadowElevation = 2.dp
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.chasqui_logo_official),
                        contentDescription = stringResource(id = R.string.chasqui_badge_rider),
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .padding(horizontal = 14.dp, vertical = 6.dp)
                            .width(164.dp)
                            .height(52.dp)
                    )
                }
                ChasquiAppBadge(
                    label = stringResource(id = R.string.chasqui_badge_rider),
                    containerColor = Color.White.copy(alpha = 0.16f),
                    contentColor = Color.White,
                    borderColor = Color.White.copy(alpha = 0.4f)
                )
                Text(
                    text = stringResource(id = R.string.activity_login_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = stringResource(id = R.string.activity_login_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.88f),
                    textAlign = TextAlign.Center
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Box(modifier = Modifier.padding(horizontal = 18.dp, vertical = 4.dp)) {
            ChasquiCard {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (!state.bannerError.isNullOrBlank()) {
                        ChasquiErrorBanner(message = state.bannerError)
                    }

                    ChasquiTextField(
                        value = state.username,
                        onValueChange = onUsernameChange,
                        label = stringResource(id = R.string.activity_login_username_title),
                        errorText = state.usernameError,
                        enabled = !state.isLoading,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Email,
                            imeAction = ImeAction.Next
                        ),
                        keyboardActions = KeyboardActions(
                            onNext = { focusManager.moveFocus(FocusDirection.Down) }
                        )
                    )

                    ChasquiTextField(
                        value = state.password,
                        onValueChange = onPasswordChange,
                        label = stringResource(id = R.string.activity_login_password_title),
                        errorText = state.passwordError,
                        isPassword = true,
                        enabled = !state.isLoading,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(
                            onDone = {
                                focusManager.clearFocus()
                                onSubmit()
                            }
                        )
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = state.rememberMe,
                                onCheckedChange = onRememberMeChange,
                                enabled = !state.isLoading,
                                colors = CheckboxDefaults.colors(checkedColor = ChasquiColors.BrandAction)
                            )
                            Text(
                                text = stringResource(id = R.string.activity_login_remember_me_title),
                                style = MaterialTheme.typography.bodyMedium,
                                color = ChasquiColors.TextPrimary
                            )
                        }
                        TextButton(
                            onClick = onForgotPassword,
                            enabled = !state.isLoading
                        ) {
                            Text(
                                text = stringResource(id = R.string.forgot_password_link),
                                style = MaterialTheme.typography.labelLarge,
                                color = ChasquiColors.BrandAction
                            )
                        }
                    }

                    ChasquiPrimaryButton(
                        text = stringResource(id = R.string.activity_login_login_button_title),
                        loadingText = stringResource(id = R.string.chasqui_logging_in),
                        onClick = {
                            focusManager.clearFocus()
                            onSubmit()
                        },
                        loading = state.isLoading
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}

package com.cscodetech.freshfastfooddeliveryboy.activity

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.cscodetech.freshfastfooddeliveryboy.R
import com.cscodetech.freshfastfooddeliveryboy.feature.cash.BaseAmountUiState
import com.cscodetech.freshfastfooddeliveryboy.feature.cash.RiderBaseAmountViewModel
import com.cscodetech.freshfastfooddeliveryboy.ui.components.ChasquiCard
import com.cscodetech.freshfastfooddeliveryboy.ui.components.ChasquiErrorBanner
import com.cscodetech.freshfastfooddeliveryboy.ui.components.ChasquiPrimaryButton
import com.cscodetech.freshfastfooddeliveryboy.ui.theme.ChasquiColors
import com.cscodetech.freshfastfooddeliveryboy.ui.theme.ChasquiTheme
import com.cscodetech.freshfastfooddeliveryboy.utils.AppFeedback
import com.cscodetech.freshfastfooddeliveryboy.utils.SessionManager

class BaseAmountActivity : LocaleAwareActivity() {

    private val viewModel: RiderBaseAmountViewModel by viewModels()
    private var riderId: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        supportActionBar?.hide()
        enableEdgeToEdge()

        val sessionManager = SessionManager(this)
        val user = sessionManager.getUserDetails("")
        if (user == null || user.id.isNullOrBlank()) {
            AppFeedback.show(this, R.string.error_user_session)
            finish()
            return
        }
        riderId = user.id!!
        viewModel.load(riderId)

        setContent {
            ChasquiTheme {
                val state by viewModel.uiState.collectAsState()
                LaunchedEffect(state.savedSuccess) {
                    if (state.savedSuccess) {
                        AppFeedback.show(this@BaseAmountActivity, R.string.base_amount_updated)
                        finish()
                    }
                }
                BaseAmountScreen(
                    state = state,
                    formatMoney = { sessionManager.formatMoney(it) },
                    onBack = { finish() },
                    onAmountChange = viewModel::onAmountInputChange,
                    onAdjustDenom = viewModel::adjustDenomination,
                    onSave = { viewModel.save(riderId) }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (riderId.isNotBlank()) {
            viewModel.load(riderId)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BaseAmountScreen(
    state: BaseAmountUiState,
    formatMoney: (String?) -> String,
    onBack: () -> Unit,
    onAmountChange: (String) -> Unit,
    onAdjustDenom: (String, Int) -> Unit,
    onSave: () -> Unit
) {
    Scaffold(
        containerColor = ChasquiColors.Background,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(id = R.string.base_amount_title), color = Color.White) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver", tint = Color.White)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = ChasquiColors.BrandPrimary,
                    titleContentColor = Color.White
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (!state.errorMessage.isNullOrBlank()) {
                ChasquiErrorBanner(message = state.errorMessage)
            }

            ChasquiCard {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Base actual registrada",
                        style = MaterialTheme.typography.labelLarge,
                        color = ChasquiColors.TextSecondary
                    )
                    Text(
                        text = formatMoney(state.currentTotal),
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                        color = ChasquiColors.BrandPrimary
                    )
                }
            }

            ChasquiCard {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = state.amountInput,
                        onValueChange = onAmountChange,
                        label = { Text("Nuevo monto base (COP)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (state.denominations.isNotEmpty()) {
                        Text(
                            text = "Conteo por denominaciones (opcional)",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = ChasquiColors.TextPrimary
                        )
                        state.denominations.forEach { denom ->
                            val count = state.denomCounts[denom.id] ?: 0
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = formatMoney(denom.value.toLong().toString()),
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium)
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(onClick = { onAdjustDenom(denom.id, -1) }) { Text("-") }
                                    Text(
                                        text = count.toString(),
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                    )
                                    OutlinedButton(onClick = { onAdjustDenom(denom.id, 1) }) { Text("+") }
                                }
                            }
                        }
                    }

                    ChasquiPrimaryButton(
                        text = "Guardar base",
                        loading = state.isSaving,
                        loadingText = "Guardando…",
                        onClick = onSave
                    )
                }
            }
        }
    }
}

package com.cscodetech.freshfastfooddeliveryboy.activity

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import com.cscodetech.freshfastfooddeliveryboy.feature.cash.RiderCashViewModel
import com.cscodetech.freshfastfooddeliveryboy.ui.components.ChasquiCard
import com.cscodetech.freshfastfooddeliveryboy.ui.components.ChasquiErrorBanner
import com.cscodetech.freshfastfooddeliveryboy.ui.components.ChasquiPrimaryButton
import com.cscodetech.freshfastfooddeliveryboy.ui.components.ChasquiStatusChip
import com.cscodetech.freshfastfooddeliveryboy.ui.components.ChasquiSystemBars
import com.cscodetech.freshfastfooddeliveryboy.ui.components.ChasquiTextField
import com.cscodetech.freshfastfooddeliveryboy.ui.components.ChasquiTopBar
import com.cscodetech.freshfastfooddeliveryboy.ui.theme.ChasquiColors
import com.cscodetech.freshfastfooddeliveryboy.ui.theme.ChasquiTheme
import com.cscodetech.freshfastfooddeliveryboy.utils.ApiMessageLocalizer
import com.cscodetech.freshfastfooddeliveryboy.utils.AppFeedback
import com.cscodetech.freshfastfooddeliveryboy.utils.SessionManager

/**
 * CHASQUI Domiciliarios Daily Cash Register migrated to Kotlin + Jetpack Compose + MVVM (Bloque 13).
 * Preserves all backend-calculated financial KPIs without altering business formulas.
 */
class CashRegisterActivity : LocaleAwareActivity() {

    private val viewModel: RiderCashViewModel by viewModels()
    private lateinit var sessionManager: SessionManager
    private var riderId: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        supportActionBar?.hide()
        sessionManager = SessionManager(this)
        val user = sessionManager.getUserDetails("")
        if (user == null) {
            finish()
            return
        }
        riderId = user.id.orEmpty()
        viewModel.loadStatus(riderId)

        setContent {
            ChasquiTheme {
                ChasquiSystemBars(statusBarColor = ChasquiColors.BrandPrimary, darkIcons = false, edgeToEdge = true)
                val state by viewModel.uiState.collectAsState()

                LaunchedEffect(state.feedbackMessage) {
                    val msg = state.feedbackMessage ?: return@LaunchedEffect
                    AppFeedback.show(this@CashRegisterActivity, ApiMessageLocalizer.localize(this@CashRegisterActivity, msg))
                    viewModel.consumeFeedback()
                }

                Scaffold(
                    containerColor = ChasquiColors.Background,
                    topBar = {
                        ChasquiTopBar(
                            title = stringResource(id = R.string.cash_title),
                            onNavigateBack = { finish() },
                            actions = {
                                IconButton(onClick = { viewModel.loadStatus(riderId) }) {
                                    Icon(Icons.Filled.Refresh, contentDescription = "Actualizar", tint = Color.White)
                                }
                            }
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
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (!state.bannerError.isNullOrBlank()) {
                            ChasquiErrorBanner(message = state.bannerError!!)
                        }

                        // Session status header
                        ChasquiCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "Estado de caja diaria",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                    )
                                    Text(
                                        text = if (state.snapshot.hasOpenSession) {
                                            state.snapshot.openedAt.ifBlank { "Sesión activa" }
                                        } else {
                                            stringResource(id = R.string.cash_no_session)
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = ChasquiColors.TextSecondary
                                    )
                                }
                                ChasquiStatusChip(
                                    label = if (state.snapshot.hasOpenSession) "Abierta" else "Cerrada",
                                    backgroundColor = if (state.snapshot.hasOpenSession) ChasquiColors.Success else ChasquiColors.Warning,
                                    contentColor = Color.White
                                )
                            }
                        }

                        // Financial KPIs from backend (exact values preserved)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            CashKpiCard(
                                label = stringResource(id = R.string.cash_opening_float),
                                value = sessionManager.formatMoney(state.snapshot.openingFloat),
                                modifier = Modifier.weight(1f)
                            )
                            CashKpiCard(
                                label = stringResource(id = R.string.cash_received_label),
                                value = sessionManager.formatMoney(state.snapshot.receivedCash),
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            CashKpiCard(
                                label = stringResource(id = R.string.cash_expected),
                                value = sessionManager.formatMoney(state.snapshot.expectedCash),
                                modifier = Modifier.weight(1f)
                            )
                            CashKpiCard(
                                label = stringResource(id = R.string.cash_earned_label),
                                value = sessionManager.formatMoney(state.snapshot.earned),
                                modifier = Modifier.weight(1f)
                            )
                        }

                        // Open or Close cash block
                        ChasquiCard {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                if (!state.snapshot.hasOpenSession) {
                                    Text(
                                        text = "Apertura de caja",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = ChasquiColors.BrandPrimary
                                    )
                                    ChasquiTextField(
                                        value = state.openingFloatInput,
                                        onValueChange = viewModel::onOpeningFloatChange,
                                        label = "Base inicial (COP)",
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        enabled = !state.isLoading
                                    )
                                    ChasquiPrimaryButton(
                                        text = "Abrir caja",
                                        loadingText = "Abriendo…",
                                        onClick = { viewModel.openCash(riderId) },
                                        loading = state.isLoading
                                    )
                                } else {
                                    Text(
                                        text = "Cierre de caja",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = ChasquiColors.BrandPrimary
                                    )
                                    ChasquiTextField(
                                        value = state.countedCashInput,
                                        onValueChange = viewModel::onCountedCashChange,
                                        label = "Efectivo contado (COP)",
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        enabled = !state.isLoading
                                    )
                                    ChasquiTextField(
                                        value = state.closeNoteInput,
                                        onValueChange = viewModel::onCloseNoteChange,
                                        label = "Observación (opcional)",
                                        enabled = !state.isLoading
                                    )
                                    ChasquiPrimaryButton(
                                        text = "Cerrar caja",
                                        loadingText = "Cerrando…",
                                        onClick = {
                                            viewModel.closeCash(riderId, getString(R.string.cash_count_required))
                                        },
                                        loading = state.isLoading
                                    )
                                }
                            }
                        }

                        // Navigation links to Cash sub-modules
                        ChasquiCard {
                            Column {
                                CashNavRow(
                                    title = stringResource(id = R.string.cash_earnings_orders),
                                    subtitle = stringResource(id = R.string.cash_nav_orders_hint),
                                    onClick = { startActivity(Intent(this@CashRegisterActivity, CashOrdersActivity::class.java)) }
                                )
                                HorizontalDivider(color = ChasquiColors.Border)
                                CashNavRow(
                                    title = stringResource(id = R.string.cash_movements),
                                    subtitle = stringResource(id = R.string.cash_nav_movements_hint),
                                    onClick = { startActivity(Intent(this@CashRegisterActivity, CashMovementsActivity::class.java)) }
                                )
                                HorizontalDivider(color = ChasquiColors.Border)
                                CashNavRow(
                                    title = stringResource(id = R.string.cash_report),
                                    subtitle = stringResource(id = R.string.cash_nav_report_hint),
                                    onClick = { startActivity(Intent(this@CashRegisterActivity, CashReportActivity::class.java)) }
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (riderId.isNotBlank()) viewModel.loadStatus(riderId)
    }
}

@androidx.compose.runtime.Composable
private fun CashKpiCard(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = ChasquiColors.Surface,
        border = BorderStroke(1.dp, ChasquiColors.Border)
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = ChasquiColors.TextSecondary)
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = ChasquiColors.BrandPrimary
            )
        }
    }
}

@androidx.compose.runtime.Composable
private fun CashNavRow(title: String, subtitle: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold))
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = ChasquiColors.TextSecondary)
        }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = ChasquiColors.TextSecondary)
    }
}

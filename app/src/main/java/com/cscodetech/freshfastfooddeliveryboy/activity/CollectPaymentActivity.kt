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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Icon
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.cscodetech.freshfastfooddeliveryboy.R
import com.cscodetech.freshfastfooddeliveryboy.feature.delivery.CollectPaymentViewModel
import com.cscodetech.freshfastfooddeliveryboy.feature.delivery.CollectStep
import com.cscodetech.freshfastfooddeliveryboy.ui.components.ChasquiCard
import com.cscodetech.freshfastfooddeliveryboy.ui.components.ChasquiErrorBanner
import com.cscodetech.freshfastfooddeliveryboy.ui.components.ChasquiInfoBanner
import com.cscodetech.freshfastfooddeliveryboy.ui.components.ChasquiPrimaryButton
import com.cscodetech.freshfastfooddeliveryboy.ui.components.ChasquiSecondaryButton
import com.cscodetech.freshfastfooddeliveryboy.ui.components.ChasquiSystemBars
import com.cscodetech.freshfastfooddeliveryboy.ui.components.ChasquiTextField
import com.cscodetech.freshfastfooddeliveryboy.ui.components.ChasquiTopBar
import com.cscodetech.freshfastfooddeliveryboy.ui.theme.ChasquiColors
import com.cscodetech.freshfastfooddeliveryboy.ui.theme.ChasquiTheme
import com.cscodetech.freshfastfooddeliveryboy.utils.SessionManager

/**
 * CHASQUI Domiciliarios Collect Payment screen migrated to Kotlin + Jetpack Compose + MVVM (Bloque 12).
 * Step 1: Payment method selection. Step 2 (cash): COP denominations + received amount + change preview.
 */
class CollectPaymentActivity : LocaleAwareActivity() {

    private val viewModel: CollectPaymentViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        supportActionBar?.hide()
        val sessionManager = SessionManager(this)
        val oid = intent.getStringExtra("oid").orEmpty()
        val rid = intent.getStringExtra("rid").orEmpty()
        val totalRaw = intent.getStringExtra("total").orEmpty()

        viewModel.init(rid, totalRaw)

        setContent {
            ChasquiTheme {
                ChasquiSystemBars(statusBarColor = ChasquiColors.BrandPrimary, darkIcons = false, edgeToEdge = true)
                val state by viewModel.uiState.collectAsState()

                androidx.activity.compose.BackHandler(enabled = state.step == CollectStep.CASH_AMOUNT) {
                    viewModel.backToMethod()
                }

                LaunchedEffect(state.readyForSignature) {
                    val (method, amount) = state.readyForSignature ?: return@LaunchedEffect
                    viewModel.consumeNavigation()
                    startActivity(
                        Intent(this@CollectPaymentActivity, SignatureActivity::class.java)
                            .putExtra("oid", oid)
                            .putExtra("rid", rid)
                            .putExtra("collect_payment", true)
                            .putExtra("collected_p_method", method)
                            .putExtra("collected_amount", amount)
                    )
                }

                Scaffold(
                    containerColor = ChasquiColors.Background,
                    topBar = {
                        ChasquiTopBar(
                            title = stringResource(id = R.string.collect_payment_title),
                            onNavigateBack = {
                                if (state.step == CollectStep.CASH_AMOUNT) viewModel.backToMethod() else finish()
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
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        ChasquiInfoBanner(
                            message = getString(R.string.collect_order_total, sessionManager.formatMoney(totalRaw))
                        )

                        if (!state.bannerError.isNullOrBlank()) {
                            ChasquiErrorBanner(message = state.bannerError!!)
                        }

                        if (state.step == CollectStep.METHOD) {
                            ChasquiCard {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text(
                                        text = "Selecciona el método de cobro",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = ChasquiColors.BrandPrimary
                                    )
                                    state.methods.forEach { method ->
                                        val selected = method.key.equals(state.selectedMethodKey, ignoreCase = true)
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = if (selected) ChasquiColors.BrandPrimary else ChasquiColors.Background,
                                            border = BorderStroke(
                                                1.dp,
                                                if (selected) ChasquiColors.BrandPrimary else ChasquiColors.Border
                                            ),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable { viewModel.selectMethod(method.key) }
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = method.label,
                                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                                    color = if (selected) Color.White else ChasquiColors.TextPrimary
                                                )
                                                if (selected) {
                                                    Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = Color.White)
                                                }
                                            }
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    ChasquiPrimaryButton(
                                        text = "Continuar",
                                        onClick = {
                                            viewModel.continueFromMethod(getString(R.string.error_select_payment_method))
                                        }
                                    )
                                }
                            }
                        } else {
                            ChasquiCard {
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Text(
                                        text = "Registro de efectivo recibido",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = ChasquiColors.BrandPrimary
                                    )

                                    ChasquiTextField(
                                        value = state.receivedAmountText,
                                        onValueChange = viewModel::onReceivedAmountChange,
                                        label = "Valor recibido (COP)",
                                        keyboardOptions = KeyboardOptions(
                                            keyboardType = KeyboardType.Number,
                                            imeAction = ImeAction.Done
                                        )
                                    )

                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = ChasquiColors.BrandSoft,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text("Cambio a entregar", style = MaterialTheme.typography.bodyMedium)
                                            Text(
                                                text = sessionManager.formatMoney(state.changeAmount),
                                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                                color = ChasquiColors.BrandPrimary
                                            )
                                        }
                                    }

                                    if (state.denominations.isNotEmpty()) {
                                        Text(
                                            text = "Conteo por denominación",
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                            color = ChasquiColors.TextPrimary
                                        )
                                        state.denominations.forEach { denom ->
                                            val count = state.denomCounts[denom.value] ?: 0
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(denom.label, style = MaterialTheme.typography.bodyLarge)
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    ChasquiSecondaryButton(
                                                        text = "−",
                                                        onClick = { viewModel.adjustDenomination(denom.value, -1) },
                                                        modifier = Modifier.width(56.dp)
                                                    )
                                                    Text(
                                                        text = count.toString(),
                                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                                    )
                                                    ChasquiPrimaryButton(
                                                        text = "+",
                                                        onClick = { viewModel.adjustDenomination(denom.value, +1) },
                                                        modifier = Modifier.width(56.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    ChasquiPrimaryButton(
                                        text = "Continuar a firma",
                                        onClick = {
                                            viewModel.continueFromCash(
                                                enterAmountError = getString(R.string.error_enter_received_amount),
                                                lessThanTotalError = getString(R.string.error_received_less_than_total)
                                            )
                                        }
                                    )
                                    ChasquiSecondaryButton(
                                        text = "Cambiar método de cobro",
                                        onClick = viewModel::backToMethod
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

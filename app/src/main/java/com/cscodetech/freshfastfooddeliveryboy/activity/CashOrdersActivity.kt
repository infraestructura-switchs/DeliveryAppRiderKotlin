package com.cscodetech.freshfastfooddeliveryboy.activity

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.cscodetech.freshfastfooddeliveryboy.R
import com.cscodetech.freshfastfooddeliveryboy.feature.cash.CashOrdersUiState
import com.cscodetech.freshfastfooddeliveryboy.feature.cash.RiderCashOrdersViewModel
import com.cscodetech.freshfastfooddeliveryboy.ui.components.ChasquiCard
import com.cscodetech.freshfastfooddeliveryboy.ui.components.ChasquiErrorBanner
import com.cscodetech.freshfastfooddeliveryboy.ui.components.ChasquiSecondaryButton
import com.cscodetech.freshfastfooddeliveryboy.ui.theme.ChasquiColors
import com.cscodetech.freshfastfooddeliveryboy.ui.theme.ChasquiTheme
import com.cscodetech.freshfastfooddeliveryboy.utils.SessionManager

class CashOrdersActivity : LocaleAwareActivity() {

    private val viewModel: RiderCashOrdersViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        supportActionBar?.hide()
        enableEdgeToEdge()

        val sessionManager = SessionManager(this)
        val user = sessionManager.getUserDetails("")
        if (user == null || user.id.isNullOrBlank()) {
            finish()
            return
        }
        val riderId = user.id!!
        viewModel.load(riderId)

        setContent {
            ChasquiTheme {
                val state by viewModel.uiState.collectAsState()
                CashOrdersScreen(
                    state = state,
                    formatMoney = { sessionManager.formatMoney(it) },
                    onBack = { finish() },
                    onRefresh = { viewModel.load(riderId) }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CashOrdersScreen(
    state: CashOrdersUiState,
    formatMoney: (String?) -> String,
    onBack: () -> Unit,
    onRefresh: () -> Unit
) {
    Scaffold(
        containerColor = ChasquiColors.Background,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(id = R.string.cash_earnings_orders), color = Color.White) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver", tint = Color.White)
                    }
                },
                actions = {
                    IconButton(onClick = onRefresh) {
                        Icon(Icons.Filled.Refresh, contentDescription = "Actualizar", tint = Color.White)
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
        ) {
            if (!state.errorMessage.isNullOrBlank()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ChasquiErrorBanner(message = state.errorMessage)
                    ChasquiSecondaryButton(
                        text = stringResource(id = R.string.chasqui_retry),
                        onClick = onRefresh
                    )
                }
            }

            if (state.isLoading && state.snapshot.orders.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = ChasquiColors.BrandAction)
                }
                return@Scaffold
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (state.snapshot.hasShift) {
                    item {
                        ChasquiCard {
                            Text(
                                text = stringResource(
                                    id = R.string.cash_shift_meta,
                                    state.snapshot.ordersCount,
                                    state.snapshot.riderPct,
                                    formatMoney(state.snapshot.rechargeBalance)
                                ),
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                color = ChasquiColors.TextPrimary
                            )
                        }
                    }
                }

                if (state.snapshot.orders.isEmpty()) {
                    item {
                        ChasquiCard {
                            Text(
                                text = "No hay pedidos liquidados en el turno actual.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = ChasquiColors.TextSecondary
                            )
                        }
                    }
                } else {
                    items(state.snapshot.orders) { row ->
                        ChasquiCard {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = stringResource(
                                            id = R.string.cash_earn_order_title,
                                            row.orderId,
                                            formatMoney(row.riderAmount)
                                        ),
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = ChasquiColors.TextPrimary
                                    )
                                }
                                Text(
                                    text = stringResource(
                                        id = R.string.cash_earn_order_detail,
                                        formatMoney(row.deliveryFee),
                                        row.completedAt
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ChasquiColors.TextSecondary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

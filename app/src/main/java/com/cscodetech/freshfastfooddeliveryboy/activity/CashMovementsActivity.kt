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
import com.cscodetech.freshfastfooddeliveryboy.feature.cash.CashMovementItem
import com.cscodetech.freshfastfooddeliveryboy.feature.cash.CashMovementsUiState
import com.cscodetech.freshfastfooddeliveryboy.feature.cash.RiderCashMovementsViewModel
import com.cscodetech.freshfastfooddeliveryboy.ui.components.ChasquiCard
import com.cscodetech.freshfastfooddeliveryboy.ui.components.ChasquiErrorBanner
import com.cscodetech.freshfastfooddeliveryboy.ui.components.ChasquiSecondaryButton
import com.cscodetech.freshfastfooddeliveryboy.ui.components.ChasquiStatusChip
import com.cscodetech.freshfastfooddeliveryboy.ui.theme.ChasquiColors
import com.cscodetech.freshfastfooddeliveryboy.ui.theme.ChasquiTheme
import com.cscodetech.freshfastfooddeliveryboy.utils.SessionManager

class CashMovementsActivity : LocaleAwareActivity() {

    private val viewModel: RiderCashMovementsViewModel by viewModels()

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
                CashMovementsScreen(
                    state = state,
                    formatMoney = { sessionManager.formatMoney(it) },
                    onBack = { finish() },
                    onRefresh = { viewModel.load(riderId) },
                    onToggleHandover = { item -> viewModel.toggleHandover(riderId, item) }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CashMovementsScreen(
    state: CashMovementsUiState,
    formatMoney: (String?) -> String,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onToggleHandover: (CashMovementItem) -> Unit
) {
    Scaffold(
        containerColor = ChasquiColors.Background,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(id = R.string.cash_movements), color = Color.White) },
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

            if (!state.infoMessage.isNullOrBlank()) {
                Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                    ChasquiStatusChip(
                        label = state.infoMessage,
                        backgroundColor = ChasquiColors.Success,
                        contentColor = Color.White
                    )
                }
            }

            if (state.isLoading && state.movements.isEmpty()) {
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
                if (state.movements.isEmpty()) {
                    item {
                        ChasquiCard {
                            Text(
                                text = "No hay movimientos registrados en la caja.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = ChasquiColors.TextSecondary
                            )
                        }
                    }
                } else {
                    items(state.movements, key = { "${it.id}_${it.happenedAt}" }) { item ->
                        ChasquiCard {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                val label = if (item.isCashSale && item.orderId.isNotBlank() && item.orderId != "0") {
                                    stringResource(id = R.string.cash_order, item.orderId)
                                } else {
                                    item.type
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = ChasquiColors.TextPrimary
                                    )
                                    Text(
                                        text = formatMoney(item.amount),
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = ChasquiColors.BrandPrimary
                                    )
                                }
                                Text(
                                    text = buildString {
                                        append(item.happenedAt)
                                        if (item.reason.isNotBlank()) {
                                            append(" · ")
                                            append(item.reason)
                                        }
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ChasquiColors.TextSecondary
                                )
                                if (item.isCashSale) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        ChasquiStatusChip(
                                            label = stringResource(
                                                id = if (item.isDelivered) R.string.cash_chip_delivered else R.string.cash_chip_held
                                            ),
                                            backgroundColor = if (item.isDelivered) ChasquiColors.Success else ChasquiColors.Warning,
                                            contentColor = Color.White
                                        )
                                    }
                                    ChasquiSecondaryButton(
                                        text = stringResource(
                                            id = if (item.isDelivered) R.string.cash_mark_held else R.string.cash_mark_delivered
                                        ),
                                        onClick = { onToggleHandover(item) },
                                        enabled = !state.isUpdating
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

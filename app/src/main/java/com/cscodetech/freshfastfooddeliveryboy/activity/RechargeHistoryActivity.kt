package com.cscodetech.freshfastfooddeliveryboy.activity

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import com.cscodetech.freshfastfooddeliveryboy.feature.cash.RechargeHistoryUiState
import com.cscodetech.freshfastfooddeliveryboy.feature.cash.RiderRechargeHistoryViewModel
import com.cscodetech.freshfastfooddeliveryboy.ui.components.ChasquiCard
import com.cscodetech.freshfastfooddeliveryboy.ui.components.ChasquiErrorBanner
import com.cscodetech.freshfastfooddeliveryboy.ui.components.ChasquiSecondaryButton
import com.cscodetech.freshfastfooddeliveryboy.ui.components.ChasquiStatusChip
import com.cscodetech.freshfastfooddeliveryboy.ui.theme.ChasquiColors
import com.cscodetech.freshfastfooddeliveryboy.ui.theme.ChasquiTheme
import com.cscodetech.freshfastfooddeliveryboy.utils.AppFeedback
import com.cscodetech.freshfastfooddeliveryboy.utils.SessionManager

class RechargeHistoryActivity : LocaleAwareActivity() {

    private val viewModel: RiderRechargeHistoryViewModel by viewModels()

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
        val riderId = user.id!!
        viewModel.selectDays(riderId, 7)

        setContent {
            ChasquiTheme {
                val state by viewModel.uiState.collectAsState()
                RechargeHistoryScreen(
                    state = state,
                    formatMoney = { sessionManager.formatMoney(it) },
                    onBack = { finish() },
                    onSelectDays = { days -> viewModel.selectDays(riderId, days) },
                    onLoadMore = { viewModel.loadMore(riderId) }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RechargeHistoryScreen(
    state: RechargeHistoryUiState,
    formatMoney: (String?) -> String,
    onBack: () -> Unit,
    onSelectDays: (Int) -> Unit,
    onLoadMore: () -> Unit
) {
    Scaffold(
        containerColor = ChasquiColors.Background,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(id = R.string.recharge_history_title), color = Color.White) },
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
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(7 to "7 días", 15 to "15 días", 30 to "30 días", 0 to "Todos").forEach { (days, label) ->
                    FilterChip(
                        selected = state.selectedDays == days,
                        onClick = { onSelectDays(days) },
                        label = { Text(label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ChasquiColors.BrandAction,
                            selectedLabelColor = Color.White
                        )
                    )
                }
            }

            Text(
                text = if (state.selectedDays > 0) {
                    stringResource(id = R.string.recharge_filter_hint_days, state.selectedDays)
                } else {
                    stringResource(id = R.string.recharge_filter_hint_all)
                },
                style = MaterialTheme.typography.bodySmall,
                color = ChasquiColors.TextSecondary,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )

            if (!state.errorMessage.isNullOrBlank()) {
                Box(modifier = Modifier.padding(16.dp)) {
                    ChasquiErrorBanner(message = state.errorMessage)
                }
            }

            if (state.isLoading && state.recharges.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = ChasquiColors.BrandAction)
                }
                return@Scaffold
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (state.recharges.isEmpty()) {
                    item {
                        ChasquiCard {
                            Text(
                                text = "No se encontraron recargas para el período seleccionado.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = ChasquiColors.TextSecondary
                            )
                        }
                    }
                } else {
                    items(state.recharges) { rec ->
                        ChasquiCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = formatMoney(rec.amount),
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = ChasquiColors.TextPrimary
                                    )
                                    Text(
                                        text = rec.reloadDate,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = ChasquiColors.TextSecondary
                                    )
                                }
                                val approved = rec.status.equals("approved", ignoreCase = true) ||
                                    rec.status.equals("aprobado", ignoreCase = true) || rec.status == "1"
                                val rejected = rec.status.equals("rejected", ignoreCase = true) ||
                                    rec.status.equals("rechazado", ignoreCase = true) || rec.status == "2"
                                ChasquiStatusChip(
                                    label = when {
                                        approved -> "Aprobada"
                                        rejected -> "Rechazada"
                                        else -> "Pendiente"
                                    },
                                    backgroundColor = when {
                                        approved -> ChasquiColors.Success
                                        rejected -> ChasquiColors.Danger
                                        else -> ChasquiColors.Warning
                                    },
                                    contentColor = Color.White
                                )
                            }
                        }
                    }
                }

                if (state.hasMore) {
                    item {
                        ChasquiSecondaryButton(
                            text = if (state.isLoading) "Cargando…" else "Cargar más",
                            onClick = onLoadMore,
                            enabled = !state.isLoading
                        )
                    }
                }
            }
        }
    }
}

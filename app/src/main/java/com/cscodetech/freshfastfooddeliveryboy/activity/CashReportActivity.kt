package com.cscodetech.freshfastfooddeliveryboy.activity

import android.app.DatePickerDialog
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.cscodetech.freshfastfooddeliveryboy.R
import com.cscodetech.freshfastfooddeliveryboy.feature.cash.CashReportUiState
import com.cscodetech.freshfastfooddeliveryboy.feature.cash.RiderCashReportViewModel
import com.cscodetech.freshfastfooddeliveryboy.ui.components.ChasquiCard
import com.cscodetech.freshfastfooddeliveryboy.ui.components.ChasquiErrorBanner
import com.cscodetech.freshfastfooddeliveryboy.ui.components.ChasquiPrimaryButton
import com.cscodetech.freshfastfooddeliveryboy.ui.theme.ChasquiColors
import com.cscodetech.freshfastfooddeliveryboy.ui.theme.ChasquiTheme
import com.cscodetech.freshfastfooddeliveryboy.utils.CashFlowChartView
import com.cscodetech.freshfastfooddeliveryboy.utils.SessionManager
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class CashReportActivity : LocaleAwareActivity() {

    private val viewModel: RiderCashReportViewModel by viewModels()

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
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        viewModel.initDates(fmt.format(Date()))

        setContent {
            ChasquiTheme {
                val state by viewModel.uiState.collectAsState()
                CashReportScreen(
                    state = state,
                    formatMoney = { sessionManager.formatMoney(it) },
                    onBack = { finish() },
                    onFromChange = viewModel::onFromDateChange,
                    onToChange = viewModel::onToDateChange,
                    onSearch = { viewModel.search(riderId) }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CashReportScreen(
    state: CashReportUiState,
    formatMoney: (String?) -> String,
    onBack: () -> Unit,
    onFromChange: (String) -> Unit,
    onToChange: (String) -> Unit,
    onSearch: () -> Unit
) {
    val context = LocalContext.current
    val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)

    fun pickDate(current: String, onPicked: (String) -> Unit) {
        if (state.isLoading) return
        val cal = Calendar.getInstance()
        runCatching { fmt.parse(current) }.getOrNull()?.let { cal.time = it }
        DatePickerDialog(
            context,
            { _, y, m, d ->
                val picked = Calendar.getInstance().apply { set(y, m, d) }
                onPicked(fmt.format(picked.time))
            },
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    Scaffold(
        containerColor = ChasquiColors.Background,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(id = R.string.cash_report), color = Color.White) },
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
            ChasquiCard {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = state.fromDate,
                            onValueChange = {},
                            readOnly = true,
                            enabled = false,
                            label = { Text("Desde") },
                            trailingIcon = { Icon(Icons.Filled.DateRange, contentDescription = null) },
                            modifier = Modifier
                                .weight(1f)
                                .clickable { pickDate(state.fromDate, onFromChange) }
                        )
                        OutlinedTextField(
                            value = state.toDate,
                            onValueChange = {},
                            readOnly = true,
                            enabled = false,
                            label = { Text("Hasta") },
                            trailingIcon = { Icon(Icons.Filled.DateRange, contentDescription = null) },
                            modifier = Modifier
                                .weight(1f)
                                .clickable { pickDate(state.toDate, onToChange) }
                        )
                    }
                    ChasquiPrimaryButton(
                        text = stringResource(id = R.string.cash_search),
                        loading = state.isLoading,
                        loadingText = stringResource(id = R.string.cash_report_loading),
                        onClick = onSearch
                    )
                }
            }

            if (!state.errorMessage.isNullOrBlank()) {
                ChasquiErrorBanner(message = state.errorMessage)
            }

            state.report?.let { report ->
                ChasquiCard {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = stringResource(
                                id = R.string.cash_report_period,
                                report.from,
                                report.to,
                                report.sessionsCount
                            ),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = ChasquiColors.BrandPrimary
                        )
                        Text(
                            text = formatMoney(report.onHand),
                            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                            color = ChasquiColors.TextPrimary
                        )
                        Text(
                            text = stringResource(
                                id = R.string.cash_flow_meta,
                                formatMoney(report.totalIn),
                                formatMoney(report.totalOut)
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = ChasquiColors.TextSecondary
                        )
                        if (report.chartPoints.isNotEmpty()) {
                            CashFlowLineChart(
                                points = report.chartPoints,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(140.dp)
                                    .padding(top = 8.dp)
                            )
                        }
                    }
                }

                ReportKpiRow(
                    stringResource(id = R.string.cash_report_sessions), report.sessionsCount,
                    stringResource(id = R.string.cash_orders_label), report.ordersCount
                )
                ReportKpiRow(
                    stringResource(id = R.string.cash_opening_float), formatMoney(report.openingFloat),
                    stringResource(id = R.string.cash_received_label), formatMoney(report.receivedTotal)
                )
                ReportKpiRow(
                    stringResource(id = R.string.cash_earned_label), formatMoney(report.earnedTotal),
                    stringResource(id = R.string.cash_expected), formatMoney(report.expectedCash)
                )
                ReportKpiRow(
                    stringResource(id = R.string.cash_delivered), formatMoney(report.cashDelivered),
                    stringResource(id = R.string.cash_held), formatMoney(report.cashHeld)
                )
            }
        }
    }
}

@Composable
private fun ReportKpiRow(
    leftLabel: String,
    leftValue: String,
    rightLabel: String,
    rightValue: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        ChasquiCard(modifier = Modifier.weight(1f)) {
            Text(leftLabel, style = MaterialTheme.typography.labelMedium, color = ChasquiColors.TextSecondary)
            Text(
                leftValue.ifBlank { "—" },
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = ChasquiColors.TextPrimary
            )
        }
        ChasquiCard(modifier = Modifier.weight(1f)) {
            Text(rightLabel, style = MaterialTheme.typography.labelMedium, color = ChasquiColors.TextSecondary)
            Text(
                rightValue.ifBlank { "—" },
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = ChasquiColors.BrandPrimary
            )
        }
    }
}

@Composable
private fun CashFlowLineChart(
    points: List<CashFlowChartView.Point>,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        if (points.isEmpty()) return@Canvas
        val minVal = points.minOf { it.balance }.coerceAtMost(0.0)
        val maxVal = points.maxOf { it.balance }.coerceAtLeast(minVal + 1.0)
        val range = (maxVal - minVal).coerceAtLeast(1.0)
        val pad = 12.dp.toPx()
        val w = (size.width - pad * 2).coerceAtLeast(1f)
        val h = (size.height - pad * 2).coerceAtLeast(1f)

        val path = Path()
        points.forEachIndexed { idx, pt ->
            val x = if (points.size == 1) pad + w / 2f else pad + (idx.toFloat() / (points.size - 1)) * w
            val y = pad + h - (((pt.balance - minVal) / range).toFloat() * h)
            if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
            drawCircle(color = ChasquiColors.BrandAction, radius = 4.dp.toPx(), center = Offset(x, y))
        }
        drawPath(
            path = path,
            color = ChasquiColors.BrandPrimary,
            style = Stroke(width = 3.dp.toPx())
        )
    }
}

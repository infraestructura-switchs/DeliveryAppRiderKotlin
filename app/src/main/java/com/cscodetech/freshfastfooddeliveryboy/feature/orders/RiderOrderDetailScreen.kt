package com.cscodetech.freshfastfooddeliveryboy.feature.orders

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.cscodetech.freshfastfooddeliveryboy.R
import com.cscodetech.freshfastfooddeliveryboy.model.PendingOrderItem
import com.cscodetech.freshfastfooddeliveryboy.model.Productinfo
import com.cscodetech.freshfastfooddeliveryboy.ui.components.ChasquiCard
import com.cscodetech.freshfastfooddeliveryboy.ui.components.ChasquiErrorBanner
import com.cscodetech.freshfastfooddeliveryboy.ui.components.ChasquiInfoBanner
import com.cscodetech.freshfastfooddeliveryboy.ui.components.ChasquiPrimaryButton
import com.cscodetech.freshfastfooddeliveryboy.ui.components.ChasquiSecondaryButton
import com.cscodetech.freshfastfooddeliveryboy.ui.components.ChasquiStatusChip
import com.cscodetech.freshfastfooddeliveryboy.ui.components.ChasquiSystemBars
import com.cscodetech.freshfastfooddeliveryboy.ui.components.ChasquiTopBar
import com.cscodetech.freshfastfooddeliveryboy.ui.theme.ChasquiColors
import com.cscodetech.freshfastfooddeliveryboy.utils.OrderCoords
import com.cscodetech.freshfastfooddeliveryboy.utils.OrderStatusLocalizer
import com.cscodetech.freshfastfooddeliveryboy.utils.PaymentMethodLocalizer
import com.cscodetech.freshfastfooddeliveryboy.utils.PaymentStatusLocalizer

@Composable
fun RiderOrderDetailScreen(
    title: String,
    isDeliveredMode: Boolean,
    order: PendingOrderItem,
    products: List<Productinfo>,
    state: RiderOrderDetailUiState,
    formatMoney: (String?) -> String,
    formatMoneyDouble: (Double) -> String,
    signatureBitmap: Bitmap? = null,
    settlementSummary: String? = null,
    onBack: () -> Unit,
    onCallCustomer: (() -> Unit)? = null,
    onOpenMap: (() -> Unit)? = null,
    onTrackOrder: (() -> Unit)? = null,
    onAccept: (() -> Unit)? = null,
    onReject: (() -> Unit)? = null,
    onDeliver: (() -> Unit)? = null,
    onReportIssue: ((String) -> Unit)? = null
) {
    val context = LocalContext.current
    var showIssueDialog by remember { mutableStateOf(false) }
    var showRejectConfirmDialog by remember { mutableStateOf(false) }

    ChasquiSystemBars(statusBarColor = ChasquiColors.BrandPrimary, darkIcons = false, edgeToEdge = true)

    val effectiveStatus = state.orderStatus.ifBlank { order.status.orEmpty() }
    val isProcessing = effectiveStatus.equals("processing", ignoreCase = true)
    val paymentLabel = PaymentStatusLocalizer.statusLabel(context, order.paymentStatus)
    val collectBanner = if (!isDeliveredMode) {
        PaymentStatusLocalizer.collectBanner(context, order, formatMoney(order.total))
    } else ""

    Scaffold(
        containerColor = ChasquiColors.Background,
        topBar = {
            ChasquiTopBar(
                title = title,
                onNavigateBack = onBack,
                actions = {
                    if (!isDeliveredMode && onCallCustomer != null) {
                        IconButton(onClick = onCallCustomer) {
                            Icon(Icons.Filled.Call, contentDescription = "Llamar cliente", tint = Color.White)
                        }
                    }
                    if (!isDeliveredMode && onOpenMap != null) {
                        IconButton(onClick = onOpenMap) {
                            Icon(Icons.Filled.LocationOn, contentDescription = "Abrir mapa", tint = Color.White)
                        }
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
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (!state.bannerError.isNullOrBlank()) {
                ChasquiErrorBanner(message = state.bannerError)
            }
            if (collectBanner.isNotBlank()) {
                ChasquiInfoBanner(message = collectBanner)
            }

            // Order summary card
            ChasquiCard {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = context.getString(R.string.order_id_format, order.orderid.orEmpty()),
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = ChasquiColors.TextPrimary
                        )
                        Text(
                            text = formatMoney(order.total),
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = ChasquiColors.BrandPrimary
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ChasquiStatusChip(
                            label = OrderStatusLocalizer.localize(context, effectiveStatus),
                            backgroundColor = if (isProcessing) ChasquiColors.Warning else ChasquiColors.BrandSoft,
                            contentColor = if (isProcessing) Color.White else ChasquiColors.BrandPrimary
                        )
                        ChasquiStatusChip(
                            label = paymentLabel,
                            backgroundColor = if ("paid".equals(order.paymentStatus, ignoreCase = true)) {
                                ChasquiColors.Success
                            } else ChasquiColors.Warning,
                            contentColor = Color.White
                        )
                    }

                    HorizontalDivider(color = ChasquiColors.Border)
                    DetailLine("Horario", order.timesloat.orEmpty().ifBlank { "No especificado" })
                    DetailLine("Cantidad total", Productinfo.totalQty(ArrayList(products)).toString())
                    DetailLine(
                        "Método de pago",
                        if (!isDeliveredMode && order.shouldCollectPayment()) {
                            stringResource(id = R.string.payment_method_to_register)
                        } else {
                            PaymentMethodLocalizer.displayForOrder(context, order)
                        }
                    )
                    DetailLine("Momento de pago", PaymentStatusLocalizer.timingLabel(context, order.paymentTiming))
                    if (!settlementSummary.isNullOrBlank()) {
                        DetailLine("Liquidación", settlementSummary)
                    }
                }
            }

            // Customer & destination card
            ChasquiCard {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Cliente y entrega",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = ChasquiColors.BrandPrimary
                    )
                    DetailLine("Cliente", order.name.orEmpty())
                    if (!order.mobile.isNullOrBlank()) DetailLine("Teléfono", order.mobile)
                    if (!order.email.isNullOrBlank()) DetailLine("Correo", order.email)
                    DetailLine("Dirección", order.delivery.orEmpty())

                    if (!isDeliveredMode && onTrackOrder != null && OrderCoords.canTrack(order.statusRaw)) {
                        Spacer(modifier = Modifier.height(4.dp))
                        ChasquiSecondaryButton(
                            text = "Ver ruta y seguimiento",
                            onClick = onTrackOrder
                        )
                    }
                }
            }

            // Timeline card
            if (state.timeline.isNotEmpty()) {
                ChasquiCard {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Línea de tiempo",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = ChasquiColors.BrandPrimary
                        )
                        state.timeline.forEach { step ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = null,
                                    tint = if (step.done) ChasquiColors.Success else ChasquiColors.Border,
                                    modifier = Modifier.size(18.dp)
                                )
                                Column {
                                    Text(
                                        text = step.label,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontWeight = if (step.done) FontWeight.SemiBold else FontWeight.Normal
                                        ),
                                        color = if (step.done) ChasquiColors.TextPrimary else ChasquiColors.TextSecondary
                                    )
                                    if (step.at.isNotBlank()) {
                                        Text(
                                            text = com.cscodetech.freshfastfooddeliveryboy.core.format.ChasquiFormatters.formatDisplayDate(step.at),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = ChasquiColors.TextSecondary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Products card
            ChasquiCard {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Productos del pedido",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = ChasquiColors.BrandPrimary
                    )
                    products.forEachIndexed { idx, prod ->
                        if (idx > 0) HorizontalDivider(color = ChasquiColors.Border)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = prod.productName.orEmpty(),
                                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = ChasquiColors.TextPrimary
                                )
                                val meta = buildString {
                                    append(context.getString(R.string.items_count_format, prod.qtyCount.toString()))
                                    if (prod.hasWeight()) append(" · ${prod.productWeight}")
                                }
                                Text(
                                    text = meta,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ChasquiColors.TextSecondary
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                if (prod.discountPercent <= 0.0) {
                                    Text(
                                        text = formatMoney(prod.productPrice),
                                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
                                        color = ChasquiColors.BrandPrimary
                                    )
                                } else {
                                    val discounted = prod.priceValue - (prod.priceValue * prod.discountPercent) / 100.0
                                    Text(
                                        text = formatMoneyDouble(discounted),
                                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
                                        color = ChasquiColors.BrandPrimary
                                    )
                                    Text(
                                        text = formatMoney(prod.productPrice),
                                        style = MaterialTheme.typography.labelSmall.copy(textDecoration = TextDecoration.LineThrough),
                                        color = ChasquiColors.TextSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Delivered signature preview
            if (isDeliveredMode && signatureBitmap != null) {
                ChasquiCard {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Firma de entrega",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = ChasquiColors.BrandPrimary
                        )
                        Image(
                            bitmap = signatureBitmap.asImageBitmap(),
                            contentDescription = "Firma del cliente",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(140.dp)
                        )
                    }
                }
            }

            // Action controls for Pending / Processing orders
            if (!isDeliveredMode) {
                if (!isProcessing) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (onReject != null) {
                            ChasquiSecondaryButton(
                                text = "Rechazar",
                                onClick = { showRejectConfirmDialog = true },
                                enabled = !state.isBusy,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (onAccept != null) {
                            ChasquiPrimaryButton(
                                text = "Aceptar",
                                loadingText = "Procesando…",
                                onClick = onAccept,
                                loading = state.isBusy,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                } else {
                    if (onDeliver != null) {
                        ChasquiPrimaryButton(
                            text = stringResource(
                                id = if (order.shouldCollectPayment()) R.string.label_collect_and_deliver else R.string.label_delivered
                            ),
                            loadingText = "Procesando…",
                            onClick = onDeliver,
                            loading = state.isBusy
                        )
                    }
                    if (onReportIssue != null) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = ChasquiColors.DangerSoft,
                            border = BorderStroke(1.dp, ChasquiColors.Danger.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = !state.isBusy) { showIssueDialog = true }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 13.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Filled.Warning, contentDescription = null, tint = ChasquiColors.Danger, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.size(8.dp))
                                Text(
                                    text = "Reportar novedad / cancelar",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = ChasquiColors.Danger
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }

    if (showRejectConfirmDialog && onReject != null) {
        AlertDialog(
            onDismissRequest = { showRejectConfirmDialog = false },
            title = { Text("Rechazar pedido") },
            text = { Text("¿Seguro que deseas rechazar el pedido #${order.orderid.orEmpty()}?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showRejectConfirmDialog = false
                        onReject()
                    }
                ) { Text("Sí, rechazar", color = ChasquiColors.Danger) }
            },
            dismissButton = {
                TextButton(onClick = { showRejectConfirmDialog = false }) { Text("Cancelar") }
            }
        )
    }

    if (showIssueDialog && onReportIssue != null) {
        AlertDialog(
            onDismissRequest = { showIssueDialog = false },
            title = { Text("Selecciona la novedad") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    state.issueReasons.forEach { reason ->
                        TextButton(
                            onClick = {
                                showIssueDialog = false
                                onReportIssue(reason)
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(reason, color = ChasquiColors.TextPrimary, modifier = Modifier.fillMaxWidth())
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showIssueDialog = false }) { Text("Cancelar") }
            }
        )
    }
}

@Composable
private fun DetailLine(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = ChasquiColors.TextSecondary)
        Spacer(modifier = Modifier.size(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
            color = ChasquiColors.TextPrimary,
            textAlign = androidx.compose.ui.text.style.TextAlign.End,
            modifier = Modifier.weight(1f)
        )
    }
}

package com.cscodetech.freshfastfooddeliveryboy.feature.home

import android.app.DatePickerDialog
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.cscodetech.freshfastfooddeliveryboy.R
import com.cscodetech.freshfastfooddeliveryboy.model.PendingOrderItem
import com.cscodetech.freshfastfooddeliveryboy.ui.components.ChasquiCard
import com.cscodetech.freshfastfooddeliveryboy.ui.components.ChasquiErrorBanner
import com.cscodetech.freshfastfooddeliveryboy.ui.components.ChasquiPrimaryButton
import com.cscodetech.freshfastfooddeliveryboy.ui.components.ChasquiSecondaryButton
import com.cscodetech.freshfastfooddeliveryboy.ui.components.ChasquiStatusChip
import com.cscodetech.freshfastfooddeliveryboy.ui.components.ChasquiSystemBars
import com.cscodetech.freshfastfooddeliveryboy.ui.components.ChasquiTopBar
import com.cscodetech.freshfastfooddeliveryboy.ui.theme.ChasquiColors
import com.cscodetech.freshfastfooddeliveryboy.utils.OrderCoords
import com.cscodetech.freshfastfooddeliveryboy.utils.OrderListDates
import com.cscodetech.freshfastfooddeliveryboy.utils.OrderListRow
import com.cscodetech.freshfastfooddeliveryboy.utils.OrderStatusLocalizer
import com.cscodetech.freshfastfooddeliveryboy.utils.PaymentStatusLocalizer
import java.text.DateFormat
import java.util.Calendar
import java.util.Locale

@Composable
fun RiderHomeScreen(
    state: RiderHomeUiState,
    formatMoney: (String?) -> String,
    onSelectTab: (RiderHomeTab) -> Unit,
    onRefresh: () -> Unit,
    onPendingAllDates: () -> Unit,
    onPendingToday: () -> Unit,
    onPendingShiftDay: (Int) -> Unit,
    onPendingPickDay: (String) -> Unit,
    onPendingStatusSelect: (String?) -> Unit,
    onLoadMorePending: () -> Unit,
    onDeliveredAllDates: () -> Unit,
    onDeliveredToday: () -> Unit,
    onDeliveredShiftDay: (Int) -> Unit,
    onDeliveredPickDay: (String) -> Unit,
    onLoadMoreDelivered: () -> Unit,
    onOpenPendingOrder: (PendingOrderItem) -> Unit,
    onTrackPendingOrder: (PendingOrderItem) -> Unit,
    onOpenDeliveredOrder: (PendingOrderItem) -> Unit,
    onRequestAvailabilityToggle: (Boolean) -> Unit,
    onOpenEditProfile: () -> Unit,
    onOpenCashRegister: () -> Unit,
    onOpenRecharge: () -> Unit,
    onOpenCompliance: () -> Unit,
    onOpenWhatsApp: () -> Unit,
    onOpenChangePassword: () -> Unit,
    onConfirmLogout: () -> Unit
) {
    ChasquiSystemBars(statusBarColor = ChasquiColors.BrandPrimary, darkIcons = false, edgeToEdge = true)

    androidx.activity.compose.BackHandler(enabled = state.selectedTab != RiderHomeTab.PENDING) {
        onSelectTab(RiderHomeTab.PENDING)
    }

    var showLogoutDialog by remember { mutableStateOf(false) }
    var pendingAvailabilityConfirm by remember { mutableStateOf<Boolean?>(null) }

    val topTitle = when (state.selectedTab) {
        RiderHomeTab.PENDING -> "Pedidos pendientes"
        RiderHomeTab.DELIVERED -> "Pedidos entregados"
        RiderHomeTab.NOTIFICATIONS -> "Notificaciones"
        RiderHomeTab.PROFILE -> "Perfil domiciliario"
    }

    Scaffold(
        containerColor = ChasquiColors.Background,
        topBar = {
            ChasquiTopBar(
                title = topTitle,
                containerColor = ChasquiColors.BrandPrimary,
                contentColor = Color.White,
                actions = {
                    ChasquiStatusChip(
                        label = if (state.isAvailable) "Disponible" else "Inactivo",
                        backgroundColor = if (state.isAvailable) ChasquiColors.Success else Color.White.copy(alpha = 0.2f),
                        contentColor = Color.White
                    )
                    IconButton(onClick = onRefresh) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = "Actualizar",
                            tint = Color.White
                        )
                    }
                }
            )
        },
        bottomBar = {
            NavigationBar(
                containerColor = ChasquiColors.Surface,
                tonalElevation = 4.dp
            ) {
                NavigationBarItem(
                    selected = state.selectedTab == RiderHomeTab.PENDING,
                    onClick = { onSelectTab(RiderHomeTab.PENDING) },
                    icon = { Icon(Icons.Filled.ShoppingCart, contentDescription = null) },
                    label = { Text("Pendientes", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = ChasquiColors.BrandAction,
                        selectedTextColor = ChasquiColors.BrandAction,
                        indicatorColor = ChasquiColors.BrandSoft
                    )
                )
                NavigationBarItem(
                    selected = state.selectedTab == RiderHomeTab.DELIVERED,
                    onClick = { onSelectTab(RiderHomeTab.DELIVERED) },
                    icon = { Icon(Icons.Filled.CheckCircle, contentDescription = null) },
                    label = { Text("Entregados", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = ChasquiColors.BrandAction,
                        selectedTextColor = ChasquiColors.BrandAction,
                        indicatorColor = ChasquiColors.BrandSoft
                    )
                )
                NavigationBarItem(
                    selected = state.selectedTab == RiderHomeTab.NOTIFICATIONS,
                    onClick = { onSelectTab(RiderHomeTab.NOTIFICATIONS) },
                    icon = { Icon(Icons.Filled.Notifications, contentDescription = null) },
                    label = { Text("Alertas", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = ChasquiColors.BrandAction,
                        selectedTextColor = ChasquiColors.BrandAction,
                        indicatorColor = ChasquiColors.BrandSoft
                    )
                )
                NavigationBarItem(
                    selected = state.selectedTab == RiderHomeTab.PROFILE,
                    onClick = { onSelectTab(RiderHomeTab.PROFILE) },
                    icon = { Icon(Icons.Filled.Person, contentDescription = null) },
                    label = { Text("Perfil", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = ChasquiColors.BrandAction,
                        selectedTextColor = ChasquiColors.BrandAction,
                        indicatorColor = ChasquiColors.BrandSoft
                    )
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(ChasquiColors.Background)
                .padding(innerPadding)
        ) {
            when (state.selectedTab) {
                RiderHomeTab.PENDING -> RiderOrdersTab(
                    isPending = true,
                    isAvailable = state.isAvailable,
                    orders = state.pendingOrders,
                    isLoading = state.pendingLoading,
                    error = state.pendingError,
                    hasMore = state.pendingHasMore,
                    allDates = state.pendingAllDates,
                    selectedDay = state.pendingSelectedDay,
                    selectedStatus = state.pendingSelectedStatus,
                    formatMoney = formatMoney,
                    onAllDates = onPendingAllDates,
                    onToday = onPendingToday,
                    onShiftDay = onPendingShiftDay,
                    onPickDay = onPendingPickDay,
                    onStatusSelect = onPendingStatusSelect,
                    onRetry = onRefresh,
                    onLoadMore = onLoadMorePending,
                    onOpenOrder = onOpenPendingOrder,
                    onTrackOrder = onTrackPendingOrder
                )
                RiderHomeTab.DELIVERED -> RiderOrdersTab(
                    isPending = false,
                    isAvailable = true,
                    orders = state.deliveredOrders,
                    isLoading = state.deliveredLoading,
                    error = state.deliveredError,
                    hasMore = state.deliveredHasMore,
                    allDates = state.deliveredAllDates,
                    selectedDay = state.deliveredSelectedDay,
                    selectedStatus = null,
                    formatMoney = formatMoney,
                    onAllDates = onDeliveredAllDates,
                    onToday = onDeliveredToday,
                    onShiftDay = onDeliveredShiftDay,
                    onPickDay = onDeliveredPickDay,
                    onStatusSelect = {},
                    onRetry = onRefresh,
                    onLoadMore = onLoadMoreDelivered,
                    onOpenOrder = onOpenDeliveredOrder,
                    onTrackOrder = null
                )
                RiderHomeTab.NOTIFICATIONS -> RiderNotificationsTab(
                    state = state,
                    onRetry = onRefresh
                )
                RiderHomeTab.PROFILE -> RiderProfileTab(
                    state = state,
                    formatMoney = formatMoney,
                    onToggleAvailability = { want -> pendingAvailabilityConfirm = want },
                    onOpenEditProfile = onOpenEditProfile,
                    onOpenCashRegister = onOpenCashRegister,
                    onOpenRecharge = onOpenRecharge,
                    onOpenCompliance = onOpenCompliance,
                    onOpenWhatsApp = onOpenWhatsApp,
                    onOpenChangePassword = onOpenChangePassword,
                    onRequestLogout = { showLogoutDialog = true }
                )
            }
        }
    }

    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            title = { Text(stringResource(id = R.string.profile_logout_title)) },
            text = { Text(stringResource(id = R.string.profile_logout_message)) },
            confirmButton = {
                TextButton(
                    modifier = Modifier.testTag("confirm_logout_action"),
                    onClick = {
                        showLogoutDialog = false
                        onConfirmLogout()
                    }
                ) {
                    Text(stringResource(id = R.string.profile_logout_confirm), color = ChasquiColors.Danger)
                }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutDialog = false }) {
                    Text("Cancelar")
                }
            }
        )
    }

    pendingAvailabilityConfirm?.let { wantOnline ->
        AlertDialog(
            onDismissRequest = { pendingAvailabilityConfirm = null },
            title = {
                Text(
                    stringResource(
                        id = if (wantOnline) R.string.profile_activate_title else R.string.profile_deactivate_title
                    )
                )
            },
            text = {
                Text(
                    stringResource(
                        id = if (wantOnline) R.string.profile_activate_message else R.string.profile_deactivate_message
                    )
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingAvailabilityConfirm = null
                        onRequestAvailabilityToggle(wantOnline)
                    }
                ) {
                    Text(stringResource(id = R.string.action_yes), color = ChasquiColors.BrandAction)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingAvailabilityConfirm = null }) {
                    Text("Cancelar")
                }
            }
        )
    }
}

@Composable
private fun RiderOrdersTab(
    isPending: Boolean,
    isAvailable: Boolean,
    orders: List<PendingOrderItem>,
    isLoading: Boolean,
    error: String?,
    hasMore: Boolean,
    allDates: Boolean,
    selectedDay: String,
    selectedStatus: String?,
    formatMoney: (String?) -> String,
    onAllDates: () -> Unit,
    onToday: () -> Unit,
    onShiftDay: (Int) -> Unit,
    onPickDay: (String) -> Unit,
    onStatusSelect: (String?) -> Unit,
    onRetry: () -> Unit,
    onLoadMore: () -> Unit,
    onOpenOrder: (PendingOrderItem) -> Unit,
    onTrackOrder: ((PendingOrderItem) -> Unit)?
) {
    val context = LocalContext.current
    val dayFilter = if (allDates) null else selectedDay
    val rows = remember(orders, dayFilter, selectedStatus) {
        OrderListDates.rows(orders, dayFilter, selectedStatus)
    }
    val filteredCount = remember(orders, dayFilter, selectedStatus) {
        OrderListDates.filter(orders, dayFilter, selectedStatus).size
    }

    val dateLabel = remember(allDates, selectedDay) {
        if (allDates) {
            context.getString(R.string.filter_dates_all)
        } else {
            val cal = OrderListDates.parseKey(selectedDay)
            val fmt = DateFormat.getDateInstance(DateFormat.MEDIUM, Locale("es", "CO")).format(cal.time)
            if (OrderListDates.isToday(selectedDay)) {
                "${context.getString(R.string.filter_date_today)} · $fmt"
            } else fmt
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Filter header
        Surface(
            color = ChasquiColors.Surface,
            shadowElevation = 1.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { onShiftDay(-1) }, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Día anterior")
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = ChasquiColors.BrandSoft,
                            modifier = Modifier.clickable {
                                val cal = OrderListDates.parseKey(selectedDay)
                                DatePickerDialog(
                                    context,
                                    { _, y, m, d ->
                                        val picked = Calendar.getInstance().apply { set(y, m, d) }
                                        onPickDay(OrderListDates.dayKey(picked))
                                    },
                                    cal.get(Calendar.YEAR),
                                    cal.get(Calendar.MONTH),
                                    cal.get(Calendar.DAY_OF_MONTH)
                                ).show()
                            }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    Icons.Filled.DateRange,
                                    contentDescription = null,
                                    tint = ChasquiColors.BrandPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = dateLabel,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = ChasquiColors.BrandPrimary
                                )
                            }
                        }
                        IconButton(onClick = { onShiftDay(1) }, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Día siguiente")
                        }
                    }

                    Text(
                        text = if (filteredCount == 1) "1 Pedido" else "$filteredCount Pedidos",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = ChasquiColors.BrandPrimary
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val todaySelected = !allDates && OrderListDates.isToday(selectedDay)
                    FilterChip(
                        selected = allDates,
                        onClick = onAllDates,
                        label = { Text(stringResource(id = R.string.filter_dates_all)) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ChasquiColors.BrandAction,
                            selectedLabelColor = Color.White
                        )
                    )
                    FilterChip(
                        selected = todaySelected,
                        onClick = onToday,
                        label = { Text(stringResource(id = R.string.filter_date_today)) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ChasquiColors.BrandAction,
                            selectedLabelColor = Color.White
                        )
                    )
                    if (isPending) {
                        val statuses = listOf(
                            null to stringResource(id = R.string.filter_status_all),
                            "pending" to stringResource(id = R.string.status_pending),
                            "asignado" to stringResource(id = R.string.status_assigned),
                            "processing" to stringResource(id = R.string.status_processing)
                        )
                        statuses.forEach { (key, label) ->
                            FilterChip(
                                selected = selectedStatus == key,
                                onClick = { onStatusSelect(key) },
                                label = { Text(label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = ChasquiColors.BrandPrimary,
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }
                }
            }
        }

        if (!isAvailable && isPending) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp),
                contentAlignment = Alignment.Center
            ) {
                ChasquiCard {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            Icons.Filled.Info,
                            contentDescription = null,
                            tint = ChasquiColors.Warning,
                            modifier = Modifier.size(36.dp)
                        )
                        Text(
                            text = stringResource(id = R.string.rider_inactive_pending_blocked),
                            style = MaterialTheme.typography.bodyLarge,
                            color = ChasquiColors.TextPrimary
                        )
                    }
                }
            }
            return
        }

        if (!error.isNullOrBlank()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ChasquiErrorBanner(message = error)
                ChasquiSecondaryButton(text = stringResource(id = R.string.chasqui_retry), onClick = onRetry)
            }
        }

        if (isLoading && rows.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = ChasquiColors.BrandAction)
            }
            return
        }

        if (rows.isEmpty()) {
            val emptyRes = when {
                orders.isEmpty() && isPending -> R.string.empty_pending_orders
                orders.isEmpty() && !isPending -> R.string.empty_delivered_orders
                selectedStatus != null -> R.string.orders_empty_filter
                else -> R.string.orders_empty_date
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(id = emptyRes),
                    style = MaterialTheme.typography.bodyLarge,
                    color = ChasquiColors.TextSecondary
                )
            }
            return
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(rows) { row ->
                if (row.type == OrderListRow.TYPE_HEADER) {
                    Text(
                        text = OrderListDates.headerLabel(context, row.dayKey),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = ChasquiColors.BrandPrimary,
                        modifier = Modifier.padding(top = 6.dp, bottom = 2.dp, start = 4.dp)
                    )
                } else {
                    val order = row.order
                    RiderOrderCard(
                        order = order,
                        isPending = isPending,
                        totalFormatted = formatMoney(order.total),
                        onClick = { onOpenOrder(order) },
                        onTrack = if (isPending && onTrackOrder != null && OrderCoords.canTrack(order.statusRaw)) {
                            { onTrackOrder(order) }
                        } else null
                    )
                }
            }
            if (hasMore) {
                item {
                    ChasquiSecondaryButton(
                        text = if (isLoading) "Cargando…" else "Cargar más pedidos",
                        onClick = onLoadMore,
                        enabled = !isLoading
                    )
                }
            }
        }
    }
}

@Composable
private fun RiderOrderCard(
    order: PendingOrderItem,
    isPending: Boolean,
    totalFormatted: String,
    onClick: () -> Unit,
    onTrack: (() -> Unit)?
) {
    val context = LocalContext.current
    val statusText = context.getString(
        R.string.order_status_on_date,
        OrderStatusLocalizer.localize(context, order.status),
        com.cscodetech.freshfastfooddeliveryboy.core.format.ChasquiFormatters.formatDisplayDate(order.odate)
    )
    val paymentLabel = PaymentStatusLocalizer.chipLabel(context, order)
    val chipBg = when {
        isPending && order.shouldCollectPayment() -> ChasquiColors.Warning
        !isPending && "paid".equals(order.paymentStatus, ignoreCase = true) -> ChasquiColors.Success
        else -> ChasquiColors.BrandSoft
    }
    val chipFg = when {
        isPending && order.shouldCollectPayment() -> Color.White
        !isPending && "paid".equals(order.paymentStatus, ignoreCase = true) -> Color.White
        else -> ChasquiColors.BrandPrimary
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = ChasquiColors.Surface,
        border = BorderStroke(1.dp, ChasquiColors.Border),
        shadowElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = context.getString(R.string.order_id_format, order.orderid ?: ""),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = ChasquiColors.TextPrimary
                )
                Text(
                    text = totalFormatted,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = ChasquiColors.BrandPrimary
                )
            }

            Text(
                text = statusText,
                style = MaterialTheme.typography.bodyMedium,
                color = ChasquiColors.TextSecondary
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                ChasquiStatusChip(
                    label = paymentLabel,
                    backgroundColor = chipBg,
                    contentColor = chipFg
                )
                if (onTrack != null) {
                    TextButton(onClick = onTrack) {
                        Icon(
                            Icons.Filled.LocationOn,
                            contentDescription = null,
                            tint = ChasquiColors.BrandAction,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Rastrear",
                            style = MaterialTheme.typography.labelLarge,
                            color = ChasquiColors.BrandAction
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RiderNotificationsTab(
    state: RiderHomeUiState,
    onRetry: () -> Unit
) {
    if (state.notificationsLoading && state.notifications.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = ChasquiColors.BrandAction)
        }
        return
    }
    if (!state.notificationsError.isNullOrBlank()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ChasquiErrorBanner(message = state.notificationsError)
            ChasquiSecondaryButton(text = stringResource(id = R.string.chasqui_retry), onClick = onRetry)
        }
        return
    }
    if (state.notifications.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "No tienes notificaciones recientes.",
                style = MaterialTheme.typography.bodyLarge,
                color = ChasquiColors.TextSecondary
            )
        }
        return
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(state.notifications) { item ->
            ChasquiCard {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = item.msg.orEmpty(),
                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                        color = ChasquiColors.TextPrimary
                    )
                    if (!item.date.isNullOrBlank()) {
                        Text(
                            text = com.cscodetech.freshfastfooddeliveryboy.core.format.ChasquiFormatters.formatDisplayDate(item.date),
                            style = MaterialTheme.typography.labelMedium,
                            color = ChasquiColors.TextSecondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RiderProfileTab(
    state: RiderHomeUiState,
    formatMoney: (String?) -> String,
    onToggleAvailability: (Boolean) -> Unit,
    onOpenEditProfile: () -> Unit,
    onOpenCashRegister: () -> Unit,
    onOpenRecharge: () -> Unit,
    onOpenCompliance: () -> Unit,
    onOpenWhatsApp: () -> Unit,
    onOpenChangePassword: () -> Unit,
    onRequestLogout: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Rider identity card
        ChasquiCard {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = ChasquiColors.BrandSoft,
                    modifier = Modifier.size(52.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = state.riderName.firstOrNull()?.uppercase() ?: "D",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = ChasquiColors.BrandPrimary
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = state.riderName.ifBlank { "Domiciliario" },
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = ChasquiColors.TextPrimary
                    )
                    if (state.riderEmail.isNotBlank()) {
                        Text(
                            text = state.riderEmail,
                            style = MaterialTheme.typography.bodyMedium,
                            color = ChasquiColors.TextSecondary
                        )
                    }
                    if (state.riderMobile.isNotBlank()) {
                        Text(
                            text = state.riderMobile,
                            style = MaterialTheme.typography.bodyMedium,
                            color = ChasquiColors.TextSecondary
                        )
                    }
                }
            }
        }

        // Compliance banner when required
        if (!state.complianceCanActivate) {
            val bannerText = when {
                state.complianceStatus.equals("submitted", ignoreCase = true) ->
                    stringResource(id = R.string.compliance_banner_pending)
                state.complianceStatus.equals("rejected", ignoreCase = true) && state.complianceReviewNote.isNotBlank() ->
                    stringResource(id = R.string.compliance_banner_rejected, state.complianceReviewNote)
                state.complianceStatus.equals("rejected", ignoreCase = true) ->
                    stringResource(id = R.string.compliance_banner_rejected_short)
                else -> stringResource(id = R.string.compliance_banner_required)
            }
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = ChasquiColors.DangerSoft,
                border = BorderStroke(1.dp, ChasquiColors.Danger.copy(alpha = 0.4f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenCompliance)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Filled.Warning, contentDescription = null, tint = ChasquiColors.Danger)
                    Text(
                        text = bannerText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = ChasquiColors.Danger
                    )
                }
            }
        }

        // Availability switch card
        ChasquiCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Disponibilidad operativa",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = ChasquiColors.TextPrimary
                    )
                    val summary = if (state.isAvailable && state.checkInNeighborhood.isNotBlank()) {
                        stringResource(id = R.string.profile_available_at, state.checkInNeighborhood)
                    } else if (state.isAvailable) {
                        stringResource(id = R.string.profile_available)
                    } else {
                        stringResource(id = R.string.profile_not_available)
                    }
                    Text(
                        text = summary,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (state.isAvailable) ChasquiColors.Success else ChasquiColors.TextSecondary
                    )
                }
                Switch(
                    checked = state.isAvailable,
                    enabled = !state.statusUpdating,
                    onCheckedChange = onToggleAvailability,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = ChasquiColors.Success
                    )
                )
            }
        }

        // Operational KPIs (strictly existing 4 metrics from order_status.php)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            KpiMiniCard("Completados", state.totalCompleted, ChasquiColors.Success, Modifier.weight(1f))
            KpiMiniCard("Aceptados", state.totalAccepted, ChasquiColors.BrandAction, Modifier.weight(1f))
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            KpiMiniCard("Rechazados", state.totalRejected, ChasquiColors.Danger, Modifier.weight(1f))
            KpiMiniCard("Ventas", formatMoney(state.totalSalesRaw), ChasquiColors.BrandPrimary, Modifier.weight(1f))
        }

        // Profile action rows (all original destinations preserved)
        ChasquiCard {
            Column {
                ProfileActionRow("Editar perfil", onOpenEditProfile)
                HorizontalDivider(color = ChasquiColors.Border)
                ProfileActionRow("Caja diaria", onOpenCashRegister)
                HorizontalDivider(color = ChasquiColors.Border)
                ProfileActionRow("Recargas", onOpenRecharge)
                HorizontalDivider(color = ChasquiColors.Border)
                ProfileActionRow(stringResource(id = R.string.compliance_open_profile), onOpenCompliance)
                HorizontalDivider(color = ChasquiColors.Border)
                ProfileActionRow("Soporte WhatsApp", onOpenWhatsApp)
                HorizontalDivider(color = ChasquiColors.Border)
                ProfileActionRow(stringResource(id = R.string.profile_change_password), onOpenChangePassword)
            }
        }

        ChasquiPrimaryButton(
            text = stringResource(id = R.string.profile_logout_confirm),
            onClick = onRequestLogout
        )
        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
private fun KpiMiniCard(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = ChasquiColors.Surface,
        border = BorderStroke(1.dp, ChasquiColors.Border)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = ChasquiColors.TextSecondary
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ProfileActionRow(
    label: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 13.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = ChasquiColors.TextPrimary
        )
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = ChasquiColors.TextSecondary
        )
    }
}

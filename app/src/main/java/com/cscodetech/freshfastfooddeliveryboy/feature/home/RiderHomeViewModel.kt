package com.cscodetech.freshfastfooddeliveryboy.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cscodetech.freshfastfooddeliveryboy.core.result.AppResult
import com.cscodetech.freshfastfooddeliveryboy.core.result.ErrorKind
import com.cscodetech.freshfastfooddeliveryboy.model.CityD
import com.cscodetech.freshfastfooddeliveryboy.model.Neighborhood
import com.cscodetech.freshfastfooddeliveryboy.model.NotiItem
import com.cscodetech.freshfastfooddeliveryboy.model.PendingOrderItem
import com.cscodetech.freshfastfooddeliveryboy.utils.OrderListDates
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class RiderHomeTab {
    PENDING,
    DELIVERED,
    NOTIFICATIONS,
    PROFILE
}

data class RiderHomeUiState(
    val selectedTab: RiderHomeTab = RiderHomeTab.PENDING,
    val riderId: String = "",
    val riderName: String = "",
    val riderEmail: String = "",
    val riderMobile: String = "",
    val isAvailable: Boolean = true,
    val checkInNeighborhood: String = "",
    val complianceCanActivate: Boolean = true,
    val complianceStatus: String = "approved",
    val complianceReviewNote: String = "",
    // Pending orders
    val pendingOrders: List<PendingOrderItem> = emptyList(),
    val pendingLoading: Boolean = false,
    val pendingError: String? = null,
    val pendingHasMore: Boolean = false,
    val pendingNextOffset: Int = 0,
    val pendingAllDates: Boolean = true,
    val pendingSelectedDay: String = OrderListDates.todayKey(),
    val pendingSelectedStatus: String? = null,
    // Delivered orders
    val deliveredOrders: List<PendingOrderItem> = emptyList(),
    val deliveredLoading: Boolean = false,
    val deliveredError: String? = null,
    val deliveredHasMore: Boolean = false,
    val deliveredNextOffset: Int = 0,
    val deliveredAllDates: Boolean = true,
    val deliveredSelectedDay: String = OrderListDates.todayKey(),
    // Notifications
    val notifications: List<NotiItem> = emptyList(),
    val notificationsLoading: Boolean = false,
    val notificationsError: String? = null,
    // Profile stats & check-in
    val totalCompleted: String = "0",
    val totalAccepted: String = "0",
    val totalRejected: String = "0",
    val totalSalesRaw: String = "0",
    val cities: List<CityD> = emptyList(),
    val selectedCityId: String = "",
    val neighborhoods: List<Neighborhood> = emptyList(),
    val selectedNeighborhood: Neighborhood? = null,
    val statusUpdating: Boolean = false,
    val feedbackMessage: String? = null,
    val sessionExpired: Boolean = false
)

class RiderHomeViewModel(
    private val repository: RiderHomeRepository = RemoteRiderHomeRepository(),
    private val dispatcher: CoroutineDispatcher = Dispatchers.Main.immediate
) : ViewModel() {

    private val _uiState = MutableStateFlow(RiderHomeUiState())
    val uiState: StateFlow<RiderHomeUiState> = _uiState.asStateFlow()

    companion object {
        private const val PAGE_SIZE = 20
    }

    fun initSession(
        riderId: String,
        riderName: String,
        riderEmail: String,
        riderMobile: String,
        isAvailable: Boolean,
        checkInNeighborhood: String,
        cityId: String,
        complianceCanActivate: Boolean,
        complianceStatus: String,
        complianceReviewNote: String
    ) {
        val initialTab = if (_uiState.value.riderId.isEmpty()) {
            if (isAvailable) RiderHomeTab.PENDING else RiderHomeTab.DELIVERED
        } else {
            _uiState.value.selectedTab
        }
        _uiState.update {
            it.copy(
                selectedTab = initialTab,
                riderId = riderId,
                riderName = riderName,
                riderEmail = riderEmail,
                riderMobile = riderMobile,
                isAvailable = isAvailable,
                checkInNeighborhood = checkInNeighborhood,
                selectedCityId = cityId.ifBlank { it.selectedCityId },
                complianceCanActivate = complianceCanActivate,
                complianceStatus = complianceStatus,
                complianceReviewNote = complianceReviewNote
            )
        }
    }

    fun selectTab(tab: RiderHomeTab) {
        _uiState.update { it.copy(selectedTab = tab) }
        when (tab) {
            RiderHomeTab.PENDING -> if (_uiState.value.isAvailable) loadPendingOrders(reset = true)
            RiderHomeTab.DELIVERED -> loadDeliveredOrders(reset = true)
            RiderHomeTab.NOTIFICATIONS -> loadNotifications()
            RiderHomeTab.PROFILE -> {
                loadProfileStats()
                if (_uiState.value.cities.isEmpty()) loadCities()
            }
        }
    }

    fun consumeFeedback() {
        _uiState.update { it.copy(feedbackMessage = null) }
    }

    fun refreshCurrentTab() {
        selectTab(_uiState.value.selectedTab)
    }

    fun loadPendingOrders(reset: Boolean) {
        val state = _uiState.value
        if (state.riderId.isBlank() || !state.isAvailable) {
            _uiState.update { it.copy(pendingOrders = emptyList(), pendingHasMore = false, pendingLoading = false) }
            return
        }
        if (state.pendingLoading || (!reset && !state.pendingHasMore)) return

        val offset = if (reset) 0 else state.pendingNextOffset
        _uiState.update { it.copy(pendingLoading = true, pendingError = null) }
        viewModelScope.launch(dispatcher) {
            when (val res = repository.getPendingOrders(state.riderId, PAGE_SIZE, offset)) {
                is AppResult.Success -> {
                    val data = res.data
                    val ok = "true".equals(data.result, ignoreCase = true)
                    val page = if (ok) data.orderData.orEmpty() else emptyList()
                    _uiState.update { cur ->
                        cur.copy(
                            pendingLoading = false,
                            pendingOrders = if (reset) page else cur.pendingOrders + page,
                            pendingHasMore = if (ok) data.hasMore() else false,
                            pendingNextOffset = if (ok) data.nextOffset else 0,
                            pendingError = null
                        )
                    }
                }
                is AppResult.Error -> {
                    val expired = res.kind == ErrorKind.UNAUTHORIZED || res.httpCode == 401
                    _uiState.update {
                        it.copy(
                            pendingLoading = false,
                            pendingError = if (expired) "Tu sesión expiró o fue revocada. Inicia sesión nuevamente." else res.message,
                            sessionExpired = it.sessionExpired || expired
                        )
                    }
                }
            }
        }
    }

    fun loadDeliveredOrders(reset: Boolean) {
        val state = _uiState.value
        if (state.riderId.isBlank() || state.deliveredLoading || (!reset && !state.deliveredHasMore)) return
        val offset = if (reset) 0 else state.deliveredNextOffset
        _uiState.update { it.copy(deliveredLoading = true, deliveredError = null) }
        viewModelScope.launch(dispatcher) {
            when (val res = repository.getDeliveredOrders(state.riderId, PAGE_SIZE, offset)) {
                is AppResult.Success -> {
                    val data = res.data
                    val ok = "true".equals(data.result, ignoreCase = true)
                    val page = if (ok) data.orderData.orEmpty() else emptyList()
                    _uiState.update { cur ->
                        cur.copy(
                            deliveredLoading = false,
                            deliveredOrders = if (reset) page else cur.deliveredOrders + page,
                            deliveredHasMore = if (ok) data.hasMore() else false,
                            deliveredNextOffset = if (ok) data.nextOffset else 0,
                            deliveredError = null
                        )
                    }
                }
                is AppResult.Error -> {
                    val expired = res.kind == ErrorKind.UNAUTHORIZED || res.httpCode == 401
                    _uiState.update {
                        it.copy(
                            deliveredLoading = false,
                            deliveredError = if (expired) "Tu sesión expiró o fue revocada. Inicia sesión nuevamente." else res.message,
                            sessionExpired = it.sessionExpired || expired
                        )
                    }
                }
            }
        }
    }

    fun loadNotifications() {
        val rid = _uiState.value.riderId
        if (rid.isBlank() || _uiState.value.notificationsLoading) return
        _uiState.update { it.copy(notificationsLoading = true, notificationsError = null) }
        viewModelScope.launch(dispatcher) {
            when (val res = repository.getNotifications(rid)) {
                is AppResult.Success -> _uiState.update {
                    it.copy(notificationsLoading = false, notifications = res.data, notificationsError = null)
                }
                is AppResult.Error -> _uiState.update {
                    val expired = res.kind == ErrorKind.UNAUTHORIZED || res.httpCode == 401
                    it.copy(
                        notificationsLoading = false,
                        notificationsError = if (expired) "Tu sesión expiró o fue revocada. Inicia sesión nuevamente." else res.message,
                        sessionExpired = it.sessionExpired || expired
                    )
                }
            }
        }
    }

    fun loadProfileStats(onSyncedAvailability: ((Boolean) -> Unit)? = null) {
        val rid = _uiState.value.riderId
        if (rid.isBlank()) return
        viewModelScope.launch(dispatcher) {
            when (val res = repository.getOrderStats(rid)) {
                is AppResult.Success -> {
                    val d = res.data.orderData ?: return@launch
                    val online = d.riderStatus?.trim() == "1"
                    _uiState.update {
                        it.copy(
                            totalCompleted = d.totalCompleteOrder?.trim()?.ifEmpty { "0" } ?: "0",
                            totalAccepted = d.totalAcceptOrder?.trim()?.ifEmpty { "0" } ?: "0",
                            totalRejected = d.totalRejectOrder?.trim()?.ifEmpty { "0" } ?: "0",
                            totalSalesRaw = d.totalSale?.trim()?.ifEmpty { "0" } ?: "0",
                            isAvailable = online
                        )
                    }
                    onSyncedAvailability?.invoke(online)
                }
                is AppResult.Error -> Unit
            }
        }
    }

    fun toggleAvailability(wantOnline: Boolean, onCompleted: (Boolean, String?) -> Unit) {
        val rid = _uiState.value.riderId
        if (rid.isBlank() || _uiState.value.statusUpdating) return
        _uiState.update { it.copy(statusUpdating = true) }
        viewModelScope.launch(dispatcher) {
            when (val res = repository.updateAvailabilityStatus(rid, if (wantOnline) "1" else "0")) {
                is AppResult.Success -> {
                    val ok = "true".equals(res.data.result, ignoreCase = true)
                    if (ok) {
                        _uiState.update {
                            it.copy(
                                statusUpdating = false,
                                isAvailable = wantOnline,
                                pendingOrders = if (!wantOnline) emptyList() else it.pendingOrders
                            )
                        }
                    } else {
                        _uiState.update { it.copy(statusUpdating = false) }
                    }
                    onCompleted(ok, res.data.responseMsg)
                }
                is AppResult.Error -> {
                    _uiState.update { it.copy(statusUpdating = false) }
                    onCompleted(false, res.message)
                }
            }
        }
    }

    fun loadCities() {
        viewModelScope.launch(dispatcher) {
            when (val res = repository.getCities()) {
                is AppResult.Success -> {
                    val list = res.data
                    val selected = _uiState.value.selectedCityId.takeIf { id -> list.any { it.cityId == id } }
                        ?: list.firstOrNull()?.cityId.orEmpty()
                    _uiState.update { it.copy(cities = list, selectedCityId = selected) }
                    if (selected.isNotBlank()) loadNeighborhoods(selected)
                }
                is AppResult.Error -> Unit
            }
        }
    }

    fun selectCity(cityId: String) {
        _uiState.update { it.copy(selectedCityId = cityId, selectedNeighborhood = null) }
        loadNeighborhoods(cityId)
    }

    private fun loadNeighborhoods(cityId: String) {
        viewModelScope.launch(dispatcher) {
            when (val res = repository.getNeighborhoods(cityId)) {
                is AppResult.Success -> _uiState.update { it.copy(neighborhoods = res.data) }
                is AppResult.Error -> Unit
            }
        }
    }

    fun selectNeighborhood(neighborhood: Neighborhood?) {
        _uiState.update { it.copy(selectedNeighborhood = neighborhood) }
    }

    fun submitCheckInLocation(
        neighborhood: Neighborhood,
        latitude: Double,
        longitude: Double,
        onSaved: (Neighborhood, String?) -> Unit
    ) {
        val rid = _uiState.value.riderId
        if (rid.isBlank() || _uiState.value.statusUpdating) return
        _uiState.update { it.copy(statusUpdating = true) }
        viewModelScope.launch(dispatcher) {
            when (val res = repository.updateRiderLocation(rid, neighborhood.neighborhoodId, latitude, longitude)) {
                is AppResult.Success -> {
                    val ok = "true".equals(res.data.result, ignoreCase = true)
                    _uiState.update {
                        it.copy(
                            statusUpdating = false,
                            checkInNeighborhood = if (ok) neighborhood.description else it.checkInNeighborhood
                        )
                    }
                    if (ok) onSaved(neighborhood, res.data.responseMsg)
                    else _uiState.update { it.copy(feedbackMessage = res.data.responseMsg) }
                }
                is AppResult.Error -> {
                    _uiState.update { it.copy(statusUpdating = false, feedbackMessage = res.message) }
                }
            }
        }
    }

    // Filter controls — Pending
    fun setPendingAllDates() = _uiState.update { it.copy(pendingAllDates = true) }
    fun setPendingToday() = _uiState.update { it.copy(pendingAllDates = false, pendingSelectedDay = OrderListDates.todayKey()) }
    fun setPendingDay(dayKey: String) = _uiState.update { it.copy(pendingAllDates = false, pendingSelectedDay = dayKey) }
    fun shiftPendingDay(delta: Int) = _uiState.update {
        it.copy(pendingAllDates = false, pendingSelectedDay = OrderListDates.shiftKey(it.pendingSelectedDay, delta))
    }
    fun setPendingStatus(statusKey: String?) = _uiState.update { it.copy(pendingSelectedStatus = statusKey) }

    // Filter controls — Delivered
    fun setDeliveredAllDates() = _uiState.update { it.copy(deliveredAllDates = true) }
    fun setDeliveredToday() = _uiState.update { it.copy(deliveredAllDates = false, deliveredSelectedDay = OrderListDates.todayKey()) }
    fun setDeliveredDay(dayKey: String) = _uiState.update { it.copy(deliveredAllDates = false, deliveredSelectedDay = dayKey) }
    fun shiftDeliveredDay(delta: Int) = _uiState.update {
        it.copy(deliveredAllDates = false, deliveredSelectedDay = OrderListDates.shiftKey(it.deliveredSelectedDay, delta))
    }

    fun onOrderItemUpdated(status: String, updated: PendingOrderItem) {
        if (status.equals("processing", ignoreCase = true) || status.equals("reject", ignoreCase = true)) {
            loadPendingOrders(reset = true)
            return
        }
        _uiState.update { cur ->
            val next = cur.pendingOrders.map { item ->
                if (item.orderid.equals(updated.orderid, ignoreCase = true)) {
                    updated.apply { this.status = status }
                } else item
            }
            cur.copy(pendingOrders = next)
        }
    }
}

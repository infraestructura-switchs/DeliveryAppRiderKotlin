package com.cscodetech.freshfastfooddeliveryboy.feature.cash

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cscodetech.freshfastfooddeliveryboy.core.result.AppResult
import com.google.gson.JsonObject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.roundToLong

data class CashOrdersUiState(
    val isLoading: Boolean = false,
    val snapshot: CashOrdersSnapshot = CashOrdersSnapshot(),
    val errorMessage: String? = null
)

class RiderCashOrdersViewModel(
    private val repository: RiderCashOperationsRepository = RemoteRiderCashOperationsRepository()
) : ViewModel() {
    private val _uiState = MutableStateFlow(CashOrdersUiState())
    val uiState: StateFlow<CashOrdersUiState> = _uiState.asStateFlow()

    fun load(riderId: String) {
        if (_uiState.value.isLoading) return
        _uiState.update { it.copy(isLoading = true, errorMessage = null) }
        viewModelScope.launch {
            when (val res = repository.fetchCashOrders(riderId)) {
                is AppResult.Success -> _uiState.update {
                    it.copy(isLoading = false, snapshot = res.data)
                }
                is AppResult.Error -> _uiState.update {
                    it.copy(isLoading = false, errorMessage = res.message)
                }
            }
        }
    }
}

data class CashMovementsUiState(
    val isLoading: Boolean = false,
    val isUpdating: Boolean = false,
    val movements: List<CashMovementItem> = emptyList(),
    val errorMessage: String? = null,
    val infoMessage: String? = null
)

class RiderCashMovementsViewModel(
    private val repository: RiderCashOperationsRepository = RemoteRiderCashOperationsRepository()
) : ViewModel() {
    private val _uiState = MutableStateFlow(CashMovementsUiState())
    val uiState: StateFlow<CashMovementsUiState> = _uiState.asStateFlow()

    fun load(riderId: String) {
        if (_uiState.value.isLoading || _uiState.value.isUpdating) return
        _uiState.update { it.copy(isLoading = true, errorMessage = null, infoMessage = null) }
        viewModelScope.launch {
            when (val res = repository.fetchCashMovements(riderId)) {
                is AppResult.Success -> _uiState.update {
                    it.copy(isLoading = false, movements = res.data.movements)
                }
                is AppResult.Error -> _uiState.update {
                    it.copy(isLoading = false, errorMessage = res.message)
                }
            }
        }
    }

    fun toggleHandover(riderId: String, item: CashMovementItem) {
        if (_uiState.value.isUpdating) return
        val nextStatus = if (item.isDelivered) "held" else "delivered"
        _uiState.update { it.copy(isUpdating = true, errorMessage = null, infoMessage = null) }
        viewModelScope.launch {
            when (val res = repository.updateHandover(riderId, item.id, nextStatus)) {
                is AppResult.Success -> _uiState.update {
                    it.copy(
                        isUpdating = false,
                        movements = res.data.movements,
                        infoMessage = res.data.responseMessage.ifBlank { null }
                    )
                }
                is AppResult.Error -> _uiState.update {
                    it.copy(isUpdating = false, errorMessage = res.message)
                }
            }
        }
    }
}

data class CashReportUiState(
    val fromDate: String = "",
    val toDate: String = "",
    val isLoading: Boolean = false,
    val report: CashReportSnapshot? = null,
    val errorMessage: String? = null
)

class RiderCashReportViewModel(
    private val repository: RiderCashOperationsRepository = RemoteRiderCashOperationsRepository()
) : ViewModel() {
    private val _uiState = MutableStateFlow(CashReportUiState())
    val uiState: StateFlow<CashReportUiState> = _uiState.asStateFlow()

    fun initDates(today: String) {
        if (_uiState.value.fromDate.isBlank()) {
            _uiState.update { it.copy(fromDate = today, toDate = today) }
        }
    }

    fun onFromDateChange(date: String) {
        _uiState.update { it.copy(fromDate = date, errorMessage = null) }
    }

    fun onToDateChange(date: String) {
        _uiState.update { it.copy(toDate = date, errorMessage = null) }
    }

    fun search(riderId: String) {
        val state = _uiState.value
        if (state.isLoading) return
        _uiState.update { it.copy(isLoading = true, errorMessage = null) }
        viewModelScope.launch {
            when (val res = repository.fetchCashReport(riderId, state.fromDate, state.toDate)) {
                is AppResult.Success -> _uiState.update {
                    it.copy(isLoading = false, report = res.data)
                }
                is AppResult.Error -> _uiState.update {
                    it.copy(isLoading = false, errorMessage = res.message)
                }
            }
        }
    }
}

data class BaseAmountUiState(
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val currentTotal: String = "0",
    val amountInput: String = "",
    val denominations: List<DenominationOption> = emptyList(),
    val denomCounts: Map<String, Int> = emptyMap(),
    val errorMessage: String? = null,
    val savedSuccess: Boolean = false
)

class RiderBaseAmountViewModel(
    private val repository: RiderCashOperationsRepository = RemoteRiderCashOperationsRepository()
) : ViewModel() {
    private val _uiState = MutableStateFlow(BaseAmountUiState())
    val uiState: StateFlow<BaseAmountUiState> = _uiState.asStateFlow()

    fun load(riderId: String) {
        _uiState.update { it.copy(isLoading = true, errorMessage = null) }
        viewModelScope.launch {
            val baseRes = repository.fetchBaseAmount(riderId)
            val denomRes = repository.fetchDenominations(riderId)
            _uiState.update { current ->
                current.copy(
                    isLoading = false,
                    currentTotal = (baseRes as? AppResult.Success)?.data ?: current.currentTotal,
                    denominations = (denomRes as? AppResult.Success)?.data ?: current.denominations,
                    errorMessage = (baseRes as? AppResult.Error)?.message
                )
            }
        }
    }

    fun onAmountInputChange(raw: String) {
        val digits = raw.filter { it.isDigit() }
        _uiState.update { it.copy(amountInput = digits, errorMessage = null) }
    }

    fun adjustDenomination(id: String, delta: Int) {
        _uiState.update { state ->
            val currentCount = state.denomCounts[id] ?: 0
            val nextCount = (currentCount + delta).coerceAtLeast(0)
            val updated = state.denomCounts.toMutableMap().apply {
                if (nextCount == 0) remove(id) else put(id, nextCount)
            }
            val total = state.denominations.sumOf { d -> (updated[d.id] ?: 0) * d.value }
            val nextInput = if (updated.isNotEmpty() && total > 0.0) {
                total.roundToLong().toString()
            } else {
                state.amountInput
            }
            state.copy(denomCounts = updated, amountInput = nextInput, errorMessage = null)
        }
    }

    fun save(riderId: String) {
        val state = _uiState.value
        if (state.isSaving) return
        val clean = state.amountInput.filter { it.isDigit() }
        if (clean.isBlank() || clean == "0") {
            _uiState.update { it.copy(errorMessage = "Ingresa un monto válido mayor a cero.") }
            return
        }
        val countsJson = if (state.denomCounts.values.any { it > 0 }) {
            JsonObject().apply {
                state.denomCounts.forEach { (id, qty) ->
                    if (qty > 0) addProperty(id, qty)
                }
            }
        } else null

        _uiState.update { it.copy(isSaving = true, errorMessage = null) }
        viewModelScope.launch {
            when (val res = repository.updateBaseAmount(riderId, clean, countsJson)) {
                is AppResult.Success -> _uiState.update {
                    it.copy(
                        isSaving = false,
                        currentTotal = clean,
                        amountInput = "",
                        denomCounts = emptyMap(),
                        savedSuccess = true
                    )
                }
                is AppResult.Error -> _uiState.update {
                    it.copy(isSaving = false, errorMessage = res.message)
                }
            }
        }
    }
}

data class RechargeUiState(
    val isLoading: Boolean = false,
    val isSubmitting: Boolean = false,
    val balance: String = "0",
    val previewRecharges: List<RechargeRecord> = emptyList(),
    val denominations: List<DenominationOption> = emptyList(),
    val denomCounts: Map<String, Int> = emptyMap(),
    val amountInput: String = "",
    val hasProofImage: Boolean = false,
    val errorMessage: String? = null,
    val successMessage: String? = null
)

class RiderRechargeViewModel(
    private val repository: RiderCashOperationsRepository = RemoteRiderCashOperationsRepository()
) : ViewModel() {
    private val _uiState = MutableStateFlow(RechargeUiState())
    val uiState: StateFlow<RechargeUiState> = _uiState.asStateFlow()

    fun load(riderId: String) {
        _uiState.update { it.copy(isLoading = true, errorMessage = null) }
        viewModelScope.launch {
            val walletRes = repository.fetchRecharges(riderId, limit = 3, offset = 0, days = null)
            val denomRes = repository.fetchDenominations(riderId)
            _uiState.update { current ->
                current.copy(
                    isLoading = false,
                    balance = (walletRes as? AppResult.Success)?.data?.balance ?: current.balance,
                    previewRecharges = (walletRes as? AppResult.Success)?.data?.recharges ?: current.previewRecharges,
                    denominations = (denomRes as? AppResult.Success)?.data ?: current.denominations,
                    errorMessage = (walletRes as? AppResult.Error)?.message
                )
            }
        }
    }

    fun onAmountInputChange(raw: String) {
        val digits = raw.filter { it.isDigit() }
        _uiState.update { it.copy(amountInput = digits, errorMessage = null, successMessage = null) }
    }

    fun adjustDenomination(id: String, delta: Int) {
        _uiState.update { state ->
            val next = ((state.denomCounts[id] ?: 0) + delta).coerceAtLeast(0)
            val updated = state.denomCounts.toMutableMap().apply {
                if (next == 0) remove(id) else put(id, next)
            }
            val total = state.denominations.sumOf { d -> (updated[d.id] ?: 0) * d.value }
            val nextInput = if (updated.isNotEmpty() && total > 0.0) {
                total.roundToLong().toString()
            } else {
                state.amountInput
            }
            state.copy(denomCounts = updated, amountInput = nextInput, errorMessage = null)
        }
    }

    fun onProofImageSelected(hasImage: Boolean) {
        _uiState.update { it.copy(hasProofImage = hasImage, errorMessage = null) }
    }

    fun submit(riderId: String, jpegBytes: ByteArray?) {
        val state = _uiState.value
        if (state.isSubmitting) return
        val clean = state.amountInput.filter { it.isDigit() }
        if (clean.isBlank() || clean == "0") {
            _uiState.update { it.copy(errorMessage = "Ingresa el monto de la recarga.") }
            return
        }
        if (jpegBytes == null || jpegBytes.isEmpty()) {
            _uiState.update { it.copy(errorMessage = "Adjunta una foto del comprobante de recarga.") }
            return
        }
        _uiState.update { it.copy(isSubmitting = true, errorMessage = null, successMessage = null) }
        viewModelScope.launch {
            when (val res = repository.submitRecharge(riderId, clean, jpegBytes)) {
                is AppResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            amountInput = "",
                            denomCounts = emptyMap(),
                            hasProofImage = false,
                            successMessage = res.data.ifBlank { "Recarga enviada correctamente." }
                        )
                    }
                    load(riderId)
                }
                is AppResult.Error -> _uiState.update {
                    it.copy(isSubmitting = false, errorMessage = res.message)
                }
            }
        }
    }
}

data class RechargeHistoryUiState(
    val selectedDays: Int = 7,
    val isLoading: Boolean = false,
    val recharges: List<RechargeRecord> = emptyList(),
    val hasMore: Boolean = false,
    val nextOffset: Int = 0,
    val errorMessage: String? = null
)

class RiderRechargeHistoryViewModel(
    private val repository: RiderCashOperationsRepository = RemoteRiderCashOperationsRepository()
) : ViewModel() {
    companion object {
        const val PAGE_SIZE = 20
    }

    private val _uiState = MutableStateFlow(RechargeHistoryUiState())
    val uiState: StateFlow<RechargeHistoryUiState> = _uiState.asStateFlow()

    fun selectDays(riderId: String, days: Int) {
        _uiState.update {
            it.copy(
                selectedDays = days,
                recharges = emptyList(),
                hasMore = false,
                nextOffset = 0,
                errorMessage = null
            )
        }
        loadPage(riderId, reset = true)
    }

    fun loadMore(riderId: String) {
        val state = _uiState.value
        if (state.isLoading || !state.hasMore) return
        loadPage(riderId, reset = false)
    }

    private fun loadPage(riderId: String, reset: Boolean) {
        val state = _uiState.value
        if (state.isLoading) return
        val offset = if (reset) 0 else state.nextOffset
        _uiState.update { it.copy(isLoading = true, errorMessage = null) }
        viewModelScope.launch {
            when (val res = repository.fetchRecharges(riderId, PAGE_SIZE, offset, state.selectedDays)) {
                is AppResult.Success -> _uiState.update { current ->
                    val merged = if (reset) res.data.recharges else current.recharges + res.data.recharges
                    current.copy(
                        isLoading = false,
                        recharges = merged,
                        hasMore = res.data.hasMore,
                        nextOffset = res.data.nextOffset
                    )
                }
                is AppResult.Error -> _uiState.update {
                    it.copy(isLoading = false, errorMessage = res.message)
                }
            }
        }
    }
}

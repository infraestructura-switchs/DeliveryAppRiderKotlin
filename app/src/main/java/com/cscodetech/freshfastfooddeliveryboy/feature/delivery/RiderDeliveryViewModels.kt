package com.cscodetech.freshfastfooddeliveryboy.feature.delivery

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cscodetech.freshfastfooddeliveryboy.core.result.AppResult
import com.cscodetech.freshfastfooddeliveryboy.utils.PaymentMethodLocalizer
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class CollectStep { METHOD, CASH_AMOUNT }

data class CollectPaymentUiState(
    val step: CollectStep = CollectStep.METHOD,
    val orderTotal: Double = 0.0,
    val orderTotalRaw: String = "",
    val methods: List<PaymentMethodOption> = listOf(
        PaymentMethodOption("Efectivo", "Efectivo"),
        PaymentMethodOption("Transferencia", "Transferencia")
    ),
    val selectedMethodKey: String = "Efectivo",
    val denominations: List<CashDenomination> = emptyList(),
    val denomCounts: Map<Long, Int> = emptyMap(),
    val receivedAmountText: String = "",
    val bannerError: String? = null,
    val readyForSignature: Pair<String, String>? = null
) {
    val parsedReceived: Double
        get() = receivedAmountText.trim().replace(",", "").toDoubleOrNull() ?: 0.0

    val changeAmount: Double
        get() = (parsedReceived - orderTotal).coerceAtLeast(0.0)
}

class CollectPaymentViewModel(
    private val repository: RiderDeliveryRepository = RemoteRiderDeliveryRepository(),
    private val dispatcher: CoroutineDispatcher = Dispatchers.Main.immediate
) : ViewModel() {

    private val _uiState = MutableStateFlow(CollectPaymentUiState())
    val uiState: StateFlow<CollectPaymentUiState> = _uiState.asStateFlow()

    fun init(riderId: String, totalRaw: String) {
        val clean = totalRaw.trim().replace(",", "")
        val parsed = clean.toDoubleOrNull() ?: 0.0
        _uiState.update {
            it.copy(
                orderTotal = parsed,
                orderTotalRaw = clean,
                receivedAmountText = clean
            )
        }
        viewModelScope.launch(dispatcher) {
            when (val res = repository.getPaymentMethods()) {
                is AppResult.Success -> if (res.data.isNotEmpty()) {
                    _uiState.update { cur ->
                        val preferred = res.data.firstOrNull { it.key.equals("Efectivo", ignoreCase = true) }?.key
                            ?: res.data.first().key
                        cur.copy(methods = res.data, selectedMethodKey = preferred)
                    }
                }
                is AppResult.Error -> Unit
            }
            if (riderId.isNotBlank()) {
                when (val dRes = repository.getDenominations(riderId)) {
                    is AppResult.Success -> _uiState.update { it.copy(denominations = dRes.data) }
                    is AppResult.Error -> Unit
                }
            }
        }
    }

    fun selectMethod(key: String) {
        _uiState.update { it.copy(selectedMethodKey = key, bannerError = null) }
    }

    fun continueFromMethod(selectMethodError: String) {
        val key = _uiState.value.selectedMethodKey.trim()
        if (key.isEmpty()) {
            _uiState.update { it.copy(bannerError = selectMethodError) }
            return
        }
        if (PaymentMethodLocalizer.isCash(key)) {
            _uiState.update { it.copy(step = CollectStep.CASH_AMOUNT, bannerError = null) }
        } else {
            _uiState.update { it.copy(readyForSignature = key to it.orderTotalRaw) }
        }
    }

    fun backToMethod() {
        _uiState.update { it.copy(step = CollectStep.METHOD, bannerError = null) }
    }

    fun onReceivedAmountChange(value: String) {
        _uiState.update { it.copy(receivedAmountText = value, bannerError = null) }
    }

    fun adjustDenomination(value: Long, delta: Int) {
        _uiState.update { cur ->
            val currentCount = cur.denomCounts[value] ?: 0
            val nextCount = (currentCount + delta).coerceAtLeast(0)
            val updated = cur.denomCounts.toMutableMap().apply { put(value, nextCount) }
            val sum = updated.entries.sumOf { (denom, qty) -> denom * qty }
            cur.copy(
                denomCounts = updated,
                receivedAmountText = if (sum > 0L) sum.toString() else cur.receivedAmountText,
                bannerError = null
            )
        }
    }

    fun continueFromCash(enterAmountError: String, lessThanTotalError: String) {
        val cur = _uiState.value
        val raw = cur.receivedAmountText.trim().replace(",", "")
        val parsed = raw.toDoubleOrNull()
        if (raw.isEmpty() || parsed == null || parsed < 0.0) {
            _uiState.update { it.copy(bannerError = enterAmountError) }
            return
        }
        if (parsed + 0.001 < cur.orderTotal) {
            _uiState.update { it.copy(bannerError = lessThanTotalError) }
            return
        }
        _uiState.update { it.copy(readyForSignature = cur.selectedMethodKey to raw) }
    }

    fun consumeNavigation() {
        _uiState.update { it.copy(readyForSignature = null) }
    }
}

data class SignatureUiState(
    val isSubmitting: Boolean = false,
    val bannerError: String? = null,
    val completedMessage: String? = null
)

class SignatureViewModel(
    private val repository: RiderDeliveryRepository = RemoteRiderDeliveryRepository(),
    private val dispatcher: CoroutineDispatcher = Dispatchers.Main.immediate
) : ViewModel() {

    private val _uiState = MutableStateFlow(SignatureUiState())
    val uiState: StateFlow<SignatureUiState> = _uiState.asStateFlow()

    /**
     * Prevents duplicate financial submissions while a delivery completion is already in-flight.
     * Never marks delivery successful without explicit backend confirmation (Result == "true").
     */
    fun submitDelivery(
        riderId: String,
        orderId: String,
        signatureBase64: String,
        collectPayment: Boolean,
        collectedMethod: String?,
        collectedAmount: String?,
        signatureRequiredError: String
    ) {
        if (_uiState.value.isSubmitting) return
        if (signatureBase64.isBlank()) {
            _uiState.update { it.copy(bannerError = signatureRequiredError) }
            return
        }
        _uiState.update { it.copy(isSubmitting = true, bannerError = null) }
        viewModelScope.launch(dispatcher) {
            when (
                val res = repository.completeOrder(
                    riderId = riderId,
                    orderId = orderId,
                    signatureBase64 = signatureBase64,
                    collectPayment = collectPayment,
                    collectedMethod = collectedMethod,
                    collectedAmount = collectedAmount
                )
            ) {
                is AppResult.Success -> {
                    val ok = "true".equals(res.data.result, ignoreCase = true)
                    val msg = res.data.responseMsg.orEmpty()
                    if (ok) {
                        _uiState.update {
                            it.copy(
                                isSubmitting = false,
                                completedMessage = msg.ifBlank { "Entrega confirmada correctamente." }
                            )
                        }
                    } else {
                        _uiState.update {
                            it.copy(
                                isSubmitting = false,
                                bannerError = msg.ifBlank { "El servidor no confirmó la entrega." }
                            )
                        }
                    }
                }
                is AppResult.Error -> {
                    _uiState.update { it.copy(isSubmitting = false, bannerError = res.message) }
                }
            }
        }
    }
}

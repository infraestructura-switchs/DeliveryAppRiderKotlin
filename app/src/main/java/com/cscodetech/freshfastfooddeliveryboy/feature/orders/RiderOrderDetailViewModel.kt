package com.cscodetech.freshfastfooddeliveryboy.feature.orders

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cscodetech.freshfastfooddeliveryboy.core.result.AppResult
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface RiderOrderDetailEffect {
    data class Accepted(val message: String) : RiderOrderDetailEffect
    data class Closed(val action: String, val message: String) : RiderOrderDetailEffect
}

data class RiderOrderDetailUiState(
    val orderStatus: String = "",
    val timeline: List<OrderTimelineStep> = emptyList(),
    val issueReasons: List<String> = emptyList(),
    val isBusy: Boolean = false,
    val bannerError: String? = null,
    val effect: RiderOrderDetailEffect? = null
)

class RiderOrderDetailViewModel(
    private val repository: RiderOrderRepository = RemoteRiderOrderRepository(),
    private val dispatcher: CoroutineDispatcher = Dispatchers.Main.immediate
) : ViewModel() {

    private val _uiState = MutableStateFlow(RiderOrderDetailUiState())
    val uiState: StateFlow<RiderOrderDetailUiState> = _uiState.asStateFlow()

    fun init(initialStatus: String, defaultIssues: List<String>) {
        _uiState.update {
            it.copy(
                orderStatus = initialStatus,
                issueReasons = if (it.issueReasons.isEmpty()) defaultIssues else it.issueReasons
            )
        }
    }

    fun loadTimeline(riderId: String, orderId: String) {
        if (riderId.isBlank() || orderId.isBlank()) return
        viewModelScope.launch(dispatcher) {
            when (val res = repository.getOrderTimeline(riderId, orderId)) {
                is AppResult.Success -> _uiState.update { it.copy(timeline = res.data) }
                is AppResult.Error -> Unit
            }
        }
    }

    fun loadIssues(riderId: String, lang: String) {
        if (riderId.isBlank()) return
        viewModelScope.launch(dispatcher) {
            when (val res = repository.getOrderIssues(riderId, lang)) {
                is AppResult.Success -> if (res.data.isNotEmpty()) {
                    _uiState.update { it.copy(issueReasons = res.data) }
                }
                is AppResult.Error -> Unit
            }
        }
    }

    fun acceptOrder(riderId: String, orderId: String) {
        if (_uiState.value.isBusy) return
        _uiState.update { it.copy(isBusy = true, bannerError = null) }
        viewModelScope.launch(dispatcher) {
            when (val res = repository.updateOrderStatus(riderId, orderId, "accept")) {
                is AppResult.Success -> {
                    val ok = "true".equals(res.data.result, ignoreCase = true)
                    val msg = res.data.responseMsg.orEmpty()
                    if (ok) {
                        _uiState.update {
                            it.copy(
                                isBusy = false,
                                orderStatus = "processing",
                                effect = RiderOrderDetailEffect.Accepted(msg)
                            )
                        }
                        loadTimeline(riderId, orderId)
                    } else {
                        _uiState.update { it.copy(isBusy = false, bannerError = msg.ifBlank { "No se pudo aceptar el pedido." }) }
                    }
                }
                is AppResult.Error -> _uiState.update { it.copy(isBusy = false, bannerError = res.message) }
            }
        }
    }

    fun rejectOrder(riderId: String, orderId: String) {
        if (_uiState.value.isBusy) return
        _uiState.update { it.copy(isBusy = true, bannerError = null) }
        viewModelScope.launch(dispatcher) {
            when (val res = repository.updateOrderStatus(riderId, orderId, "reject")) {
                is AppResult.Success -> {
                    val ok = "true".equals(res.data.result, ignoreCase = true)
                    val msg = res.data.responseMsg.orEmpty()
                    if (ok) {
                        _uiState.update {
                            it.copy(isBusy = false, effect = RiderOrderDetailEffect.Closed("reject", msg))
                        }
                    } else {
                        _uiState.update { it.copy(isBusy = false, bannerError = msg.ifBlank { "No se pudo rechazar el pedido." }) }
                    }
                }
                is AppResult.Error -> _uiState.update { it.copy(isBusy = false, bannerError = res.message) }
            }
        }
    }

    fun reportIssueAndCancel(riderId: String, orderId: String, comment: String) {
        if (_uiState.value.isBusy) return
        _uiState.update { it.copy(isBusy = true, bannerError = null) }
        viewModelScope.launch(dispatcher) {
            when (val res = repository.cancelOrderWithIssue(riderId, orderId, comment)) {
                is AppResult.Success -> {
                    val ok = "true".equals(res.data.result, ignoreCase = true)
                    val msg = res.data.responseMsg.orEmpty()
                    if (ok) {
                        _uiState.update {
                            it.copy(isBusy = false, effect = RiderOrderDetailEffect.Closed("cancel", msg))
                        }
                    } else {
                        _uiState.update { it.copy(isBusy = false, bannerError = msg.ifBlank { "No se pudo registrar la novedad." }) }
                    }
                }
                is AppResult.Error -> _uiState.update { it.copy(isBusy = false, bannerError = res.message) }
            }
        }
    }

    fun consumeEffect() {
        _uiState.update { it.copy(effect = null) }
    }
}

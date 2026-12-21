package com.cscodetech.freshfastfooddeliveryboy.feature.cash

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

data class RiderCashUiState(
    val snapshot: CashSessionSnapshot = CashSessionSnapshot(),
    val openingFloatInput: String = "",
    val countedCashInput: String = "",
    val closeNoteInput: String = "",
    val isLoading: Boolean = false,
    val bannerError: String? = null,
    val feedbackMessage: String? = null
)

class RiderCashViewModel(
    private val repository: RiderCashRepository = RemoteRiderCashRepository(),
    private val dispatcher: CoroutineDispatcher = Dispatchers.Main.immediate
) : ViewModel() {

    private val _uiState = MutableStateFlow(RiderCashUiState())
    val uiState: StateFlow<RiderCashUiState> = _uiState.asStateFlow()

    fun onOpeningFloatChange(v: String) = _uiState.update { it.copy(openingFloatInput = v, bannerError = null) }
    fun onCountedCashChange(v: String) = _uiState.update { it.copy(countedCashInput = v, bannerError = null) }
    fun onCloseNoteChange(v: String) = _uiState.update { it.copy(closeNoteInput = v) }
    fun consumeFeedback() = _uiState.update { it.copy(feedbackMessage = null) }

    fun loadStatus(riderId: String) {
        if (riderId.isBlank() || _uiState.value.isLoading) return
        _uiState.update { it.copy(isLoading = true, bannerError = null) }
        viewModelScope.launch(dispatcher) {
            when (val res = repository.fetchStatus(riderId)) {
                is AppResult.Success -> _uiState.update { it.copy(isLoading = false, snapshot = res.data) }
                is AppResult.Error -> _uiState.update { it.copy(isLoading = false, bannerError = res.message) }
            }
        }
    }

    fun openCash(riderId: String) {
        if (riderId.isBlank() || _uiState.value.isLoading) return
        _uiState.update { it.copy(isLoading = true, bannerError = null) }
        viewModelScope.launch(dispatcher) {
            when (val res = repository.openSession(riderId, _uiState.value.openingFloatInput)) {
                is AppResult.Success -> _uiState.update {
                    it.copy(
                        isLoading = false,
                        snapshot = res.data,
                        feedbackMessage = res.data.responseMessage.ifBlank { "Caja abierta correctamente." }
                    )
                }
                is AppResult.Error -> _uiState.update { it.copy(isLoading = false, bannerError = res.message) }
            }
        }
    }

    fun closeCash(riderId: String, countRequiredError: String) {
        if (riderId.isBlank() || _uiState.value.isLoading) return
        val counted = _uiState.value.countedCashInput.trim()
        if (counted.isEmpty()) {
            _uiState.update { it.copy(bannerError = countRequiredError) }
            return
        }
        _uiState.update { it.copy(isLoading = true, bannerError = null) }
        viewModelScope.launch(dispatcher) {
            when (val res = repository.closeSession(riderId, counted, _uiState.value.closeNoteInput)) {
                is AppResult.Success -> _uiState.update {
                    it.copy(
                        isLoading = false,
                        snapshot = res.data,
                        countedCashInput = "",
                        closeNoteInput = "",
                        feedbackMessage = res.data.responseMessage.ifBlank { "Caja cerrada correctamente." }
                    )
                }
                is AppResult.Error -> _uiState.update { it.copy(isLoading = false, bannerError = res.message) }
            }
        }
    }
}

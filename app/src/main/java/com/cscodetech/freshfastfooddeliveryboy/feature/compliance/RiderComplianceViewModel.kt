package com.cscodetech.freshfastfooddeliveryboy.feature.compliance

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cscodetech.freshfastfooddeliveryboy.core.result.AppResult
import com.cscodetech.freshfastfooddeliveryboy.model.RiderComplianceProfile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class ComplianceViewMode { WIZARD, PENDING_REVIEW, APPROVED_READ_ONLY }

data class RiderComplianceUiState(
    val isLoading: Boolean = false,
    val isBusy: Boolean = false,
    val mode: ComplianceViewMode = ComplianceViewMode.WIZARD,
    val currentStep: Int = 1,
    val hasLicense: Boolean = false,
    val licenseNumber: String = "",
    val licenseExpiry: String = "",
    val vehiclePlate: String = "",
    val vehicleBrand: String = "",
    val vehicleModel: String = "",
    val vehicleYear: String = "",
    val isOwnVehicle: Boolean = true,
    val hasMandatoryInsurance: Boolean = false,
    val insuranceExpiry: String = "",
    val licenseDocUrl: String = "",
    val ownershipDocUrl: String = "",
    val insuranceDocUrl: String = "",
    val rejectionNote: String = "",
    val errorMessage: String? = null,
    val infoMessage: String? = null,
    val shouldFinishToHome: Boolean = false
) {
    val isLicenseCheckOk: Boolean get() = hasLicense && licenseNumber.isNotBlank()
    val isVehicleCheckOk: Boolean get() = vehiclePlate.isNotBlank() && vehicleBrand.isNotBlank()
    val isInsuranceCheckOk: Boolean get() = hasMandatoryInsurance && insuranceExpiry.isNotBlank()
    val isLicenseDocOk: Boolean get() = licenseDocUrl.isNotBlank()
    val isOwnershipDocOk: Boolean get() = ownershipDocUrl.isNotBlank()
    val isInsuranceDocOk: Boolean get() = insuranceDocUrl.isNotBlank()
}

class RiderComplianceViewModel(
    private val repository: RiderComplianceRepository = RemoteRiderComplianceRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(RiderComplianceUiState())
    val uiState: StateFlow<RiderComplianceUiState> = _uiState.asStateFlow()

    fun load(
        riderId: String,
        gateHome: Boolean,
        fallbackProfile: RiderComplianceProfile?,
        onProfileSaved: (RiderComplianceProfile) -> Unit
    ) {
        if (_uiState.value.isLoading) return
        _uiState.update { it.copy(isLoading = true, errorMessage = null) }
        viewModelScope.launch {
            when (val res = repository.fetchStatus(riderId)) {
                is AppResult.Success -> {
                    val profile = res.data ?: fallbackProfile ?: RiderComplianceProfile().apply {
                        status = "draft"
                    }
                    onProfileSaved(profile)
                    applyProfile(profile, gateHome)
                }
                is AppResult.Error -> _uiState.update {
                    it.copy(isLoading = false, errorMessage = res.message)
                }
            }
        }
    }

    private fun applyProfile(profile: RiderComplianceProfile, gateHome: Boolean) {
        val mode = when {
            profile.isSubmitted -> ComplianceViewMode.PENDING_REVIEW
            profile.isApproved && !gateHome -> ComplianceViewMode.APPROVED_READ_ONLY
            else -> ComplianceViewMode.WIZARD
        }
        val finishHome = profile.isApproved && gateHome
        _uiState.update { current ->
            current.copy(
                isLoading = false,
                isBusy = false,
                mode = mode,
                shouldFinishToHome = finishHome,
                hasLicense = "1" == profile.hasLicense,
                licenseNumber = profile.licenseNumber.orEmpty(),
                licenseExpiry = profile.licenseExpiry.orEmpty(),
                vehiclePlate = profile.vehiclePlate.orEmpty(),
                vehicleBrand = profile.vehicleBrand.orEmpty(),
                vehicleModel = profile.vehicleModel.orEmpty(),
                vehicleYear = profile.vehicleYear.orEmpty(),
                isOwnVehicle = if (profile.isOwnVehicle.isNullOrBlank()) current.isOwnVehicle else "1" == profile.isOwnVehicle,
                hasMandatoryInsurance = "1" == profile.hasMandatoryInsurance,
                insuranceExpiry = profile.insuranceExpiry.orEmpty(),
                licenseDocUrl = profile.licenseDocUrl.orEmpty(),
                ownershipDocUrl = profile.ownershipDocUrl.orEmpty(),
                insuranceDocUrl = profile.insuranceDocUrl.orEmpty(),
                rejectionNote = if (profile.isRejected) profile.reviewNote.orEmpty() else ""
            )
        }
    }

    fun updateForm(transform: (RiderComplianceUiState) -> RiderComplianceUiState) {
        _uiState.update { transform(it).copy(errorMessage = null, infoMessage = null) }
    }

    fun goBackStep(): Boolean {
        val step = _uiState.value.currentStep
        if (step > 1 && _uiState.value.mode == ComplianceViewMode.WIZARD) {
            _uiState.update { it.copy(currentStep = step - 1, errorMessage = null) }
            return true
        }
        return false
    }

    fun nextOrSubmit(
        riderId: String,
        onProfileSaved: (RiderComplianceProfile) -> Unit
    ) {
        val state = _uiState.value
        if (state.isBusy) return
        val draft = ComplianceDraftPayload(
            hasLicense = state.hasLicense,
            licenseNumber = state.licenseNumber,
            licenseExpiry = state.licenseExpiry,
            vehiclePlate = state.vehiclePlate,
            vehicleBrand = state.vehicleBrand,
            vehicleModel = state.vehicleModel,
            vehicleYear = state.vehicleYear,
            isOwnVehicle = state.isOwnVehicle,
            hasMandatoryInsurance = state.hasMandatoryInsurance,
            insuranceExpiry = state.insuranceExpiry
        )
        _uiState.update { it.copy(isBusy = true, errorMessage = null, infoMessage = null) }
        viewModelScope.launch {
            when (val saveRes = repository.saveDraft(riderId, draft)) {
                is AppResult.Error -> _uiState.update {
                    it.copy(isBusy = false, errorMessage = saveRes.message)
                }
                is AppResult.Success -> {
                    saveRes.data?.let {
                        onProfileSaved(it)
                        mergeUrls(it)
                    }
                    if (state.currentStep < 4) {
                        _uiState.update {
                            it.copy(isBusy = false, currentStep = it.currentStep + 1)
                        }
                    } else {
                        when (val subRes = repository.submit(riderId)) {
                            is AppResult.Error -> _uiState.update {
                                it.copy(isBusy = false, errorMessage = subRes.message)
                            }
                            is AppResult.Success -> {
                                subRes.data?.let {
                                    onProfileSaved(it)
                                    mergeUrls(it)
                                }
                                _uiState.update {
                                    it.copy(
                                        isBusy = false,
                                        mode = ComplianceViewMode.PENDING_REVIEW,
                                        infoMessage = "Documentación enviada para revisión."
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    fun uploadDocument(
        riderId: String,
        docType: String,
        jpegBytes: ByteArray,
        onProfileSaved: (RiderComplianceProfile) -> Unit
    ) {
        if (_uiState.value.isBusy) return
        _uiState.update { it.copy(isBusy = true, errorMessage = null, infoMessage = null) }
        viewModelScope.launch {
            when (val res = repository.uploadDocument(riderId, docType, jpegBytes)) {
                is AppResult.Success -> {
                    res.data?.let {
                        onProfileSaved(it)
                        mergeUrls(it)
                    }
                    _uiState.update {
                        it.copy(isBusy = false, infoMessage = "Documento cargado correctamente.")
                    }
                }
                is AppResult.Error -> _uiState.update {
                    it.copy(isBusy = false, errorMessage = res.message)
                }
            }
        }
    }

    private fun mergeUrls(profile: RiderComplianceProfile) {
        _uiState.update { current ->
            current.copy(
                licenseDocUrl = profile.licenseDocUrl?.ifBlank { current.licenseDocUrl } ?: current.licenseDocUrl,
                ownershipDocUrl = profile.ownershipDocUrl?.ifBlank { current.ownershipDocUrl } ?: current.ownershipDocUrl,
                insuranceDocUrl = profile.insuranceDocUrl?.ifBlank { current.insuranceDocUrl } ?: current.insuranceDocUrl
            )
        }
    }
}

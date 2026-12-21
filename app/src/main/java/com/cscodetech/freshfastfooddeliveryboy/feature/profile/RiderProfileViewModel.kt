package com.cscodetech.freshfastfooddeliveryboy.feature.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cscodetech.freshfastfooddeliveryboy.core.result.AppResult
import com.cscodetech.freshfastfooddeliveryboy.model.AreaD
import com.cscodetech.freshfastfooddeliveryboy.model.CityD
import com.cscodetech.freshfastfooddeliveryboy.model.IdentificationDocument
import com.cscodetech.freshfastfooddeliveryboy.model.User
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.regex.Pattern

data class RiderProfileUiState(
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val name: String = "",
    val address: String = "",
    val email: String = "",
    val mobile: String = "",
    val identificationNumber: String = "",
    val cities: List<CityD> = emptyList(),
    val selectedCityId: String = "",
    val areas: List<AreaD> = emptyList(),
    val selectedAreaId: String = "",
    val idDocuments: List<IdentificationDocument> = emptyList(),
    val selectedIdDocId: String = "",
    val fieldError: String? = null,
    val errorMessage: String? = null,
    val updatedUser: User? = null,
    val updatedDCharge: Int = 0,
    val successMessage: String? = null
)

class RiderProfileViewModel(
    private val repository: RiderProfileRepository = RemoteRiderProfileRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(RiderProfileUiState())
    val uiState: StateFlow<RiderProfileUiState> = _uiState.asStateFlow()

    private var initialUser: User? = null

    fun initialize(user: User) {
        if (initialUser != null) return
        initialUser = user
        _uiState.update {
            it.copy(
                isLoading = true,
                name = user.name.orEmpty(),
                address = user.getaddress().orEmpty(),
                email = user.email.orEmpty(),
                mobile = user.mobile.orEmpty(),
                identificationNumber = user.identificationNumber.orEmpty(),
                selectedCityId = user.cityId.orEmpty().trim(),
                selectedAreaId = user.aid.orEmpty().trim(),
                selectedIdDocId = user.identificationDocumentId.orEmpty().trim()
            )
        }
        viewModelScope.launch {
            val citiesRes = repository.fetchCities()
            val docsRes = repository.fetchIdentificationDocuments()
            val cities = (citiesRes as? AppResult.Success)?.data.orEmpty()
            val docs = (docsRes as? AppResult.Success)?.data.orEmpty()

            val chosenCity = cities.firstOrNull { it.cityId == _uiState.value.selectedCityId }?.cityId
                ?: cities.firstOrNull()?.cityId.orEmpty()
            val chosenDoc = docs.firstOrNull { it.id == _uiState.value.selectedIdDocId }?.id
                ?: docs.firstOrNull()?.id.orEmpty()

            _uiState.update {
                it.copy(
                    cities = cities,
                    selectedCityId = chosenCity,
                    idDocuments = docs,
                    selectedIdDocId = chosenDoc
                )
            }
            if (chosenCity.isNotBlank()) {
                loadAreas(chosenCity, preferUserArea = true)
            } else {
                _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    fun selectCity(cityId: String) {
        if (cityId == _uiState.value.selectedCityId) return
        _uiState.update { it.copy(selectedCityId = cityId, selectedAreaId = "", areas = emptyList()) }
        viewModelScope.launch {
            loadAreas(cityId, preferUserArea = false)
        }
    }

    private suspend fun loadAreas(cityId: String, preferUserArea: Boolean) {
        when (val res = repository.fetchAreas(cityId)) {
            is AppResult.Success -> {
                val list = res.data
                val preferred = if (preferUserArea) {
                    val uidAid = initialUser?.aid.orEmpty()
                    val uArea = initialUser?.area.orEmpty()
                    list.firstOrNull { it.id == uidAid }?.id
                        ?: list.firstOrNull { it.name.equals(uArea, ignoreCase = true) }?.id
                        ?: list.firstOrNull()?.id.orEmpty()
                } else {
                    list.firstOrNull()?.id.orEmpty()
                }
                _uiState.update {
                    it.copy(isLoading = false, areas = list, selectedAreaId = preferred)
                }
            }
            is AppResult.Error -> _uiState.update {
                it.copy(isLoading = false, errorMessage = res.message)
            }
        }
    }

    fun updateField(transform: (RiderProfileUiState) -> RiderProfileUiState) {
        _uiState.update { transform(it).copy(fieldError = null, errorMessage = null) }
    }

    fun save(uid: String, imei: String) {
        val state = _uiState.value
        if (state.isSaving) return
        val validationError = validate(state)
        if (validationError != null) {
            _uiState.update { it.copy(fieldError = validationError) }
            return
        }
        _uiState.update { it.copy(isSaving = true, fieldError = null, errorMessage = null) }
        viewModelScope.launch {
            val req = RiderProfileUpdateRequest(
                uid = uid,
                name = state.name,
                email = state.email,
                mobile = state.mobile,
                cityId = state.selectedCityId,
                aid = state.selectedAreaId,
                address = state.address,
                identificationDocumentId = state.selectedIdDocId,
                identificationNumber = state.identificationNumber,
                imei = imei
            )
            when (val res = repository.updateProfile(req)) {
                is AppResult.Success -> {
                    val loginUser = res.data
                    if ("true".equals(loginUser.result, ignoreCase = true) && loginUser.user != null) {
                        // Security M03: never persist plaintext password in User object
                        loginUser.user.password = ""
                        _uiState.update {
                            it.copy(
                                isSaving = false,
                                updatedUser = loginUser.user,
                                updatedDCharge = loginUser.getdCharge(),
                                successMessage = loginUser.responseMsg ?: "Perfil actualizado correctamente."
                            )
                        }
                    } else {
                        _uiState.update {
                            it.copy(
                                isSaving = false,
                                errorMessage = loginUser.responseMsg ?: "No se pudo actualizar el perfil."
                            )
                        }
                    }
                }
                is AppResult.Error -> _uiState.update {
                    it.copy(isSaving = false, errorMessage = res.message)
                }
            }
        }
    }

    companion object {
        private val EMAIL_PATTERN = Pattern.compile("^[\\w.-]+@([\\w-]+\\.)+[A-Z]{2,4}$", Pattern.CASE_INSENSITIVE)

        fun isEmailValid(email: String): Boolean = EMAIL_PATTERN.matcher(email.trim()).matches()

        fun validate(state: RiderProfileUiState): String? {
            if (state.name.trim().isEmpty()) return "Ingresa tu nombre completo."
            if (state.address.trim().isEmpty()) return "Ingresa tu dirección."
            if (state.email.trim().isEmpty() || !isEmailValid(state.email)) return "Ingresa un correo electrónico válido."
            if (state.mobile.trim().isEmpty()) return "Ingresa un número de celular válido."
            if (state.selectedCityId.isBlank()) return "Selecciona una ciudad."
            if (state.selectedAreaId.isBlank()) return "Selecciona una zona o barrio."
            if (state.selectedIdDocId.isBlank()) return "Selecciona el tipo de documento."
            val idNum = state.identificationNumber.trim()
            if (idNum.isEmpty() || idNum.uppercase().startsWith("PENDIENTE-")) {
                return "Ingresa un número de identificación válido."
            }
            return null
        }
    }
}

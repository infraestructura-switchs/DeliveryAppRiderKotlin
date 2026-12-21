package com.cscodetech.freshfastfooddeliveryboy.activity

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.cscodetech.freshfastfooddeliveryboy.R
import com.cscodetech.freshfastfooddeliveryboy.feature.profile.RemoteRiderProfileRepository
import com.cscodetech.freshfastfooddeliveryboy.feature.profile.RiderProfileUiState
import com.cscodetech.freshfastfooddeliveryboy.feature.profile.RiderProfileViewModel
import com.cscodetech.freshfastfooddeliveryboy.ui.components.ChasquiCard
import com.cscodetech.freshfastfooddeliveryboy.ui.components.ChasquiErrorBanner
import com.cscodetech.freshfastfooddeliveryboy.ui.components.ChasquiPrimaryButton
import com.cscodetech.freshfastfooddeliveryboy.ui.theme.ChasquiColors
import com.cscodetech.freshfastfooddeliveryboy.ui.theme.ChasquiTheme
import com.cscodetech.freshfastfooddeliveryboy.utils.AppFeedback
import com.cscodetech.freshfastfooddeliveryboy.utils.SessionManager
import com.cscodetech.freshfastfooddeliveryboy.utils.Utiles

class ProfileActivity : LocaleAwareActivity() {

    companion object {
        @JvmField
        var listener: com.cscodetech.freshfastfooddeliveryboy.fregment.ProfileFragment? = null

        @JvmStatic
        fun isAreaActive(status: String?): Boolean = RemoteRiderProfileRepository.isAreaActive(status)

        @JvmStatic
        fun isEmailValid(email: String): Boolean = RiderProfileViewModel.isEmailValid(email)
    }

    private val viewModel: RiderProfileViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        supportActionBar?.hide()
        enableEdgeToEdge()

        val sessionManager = SessionManager(this)
        if (!sessionManager.isLoggedIn) {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
            return
        }
        val user = sessionManager.getUserDetails("")
        if (user == null || user.id.isNullOrBlank()) {
            finish()
            return
        }
        val uid = user.id!!
        viewModel.initialize(user)

        setContent {
            ChasquiTheme {
                val state by viewModel.uiState.collectAsState()
                LaunchedEffect(state.updatedUser) {
                    val saved = state.updatedUser
                    if (saved != null) {
                        sessionManager.setUserDetails("", saved)
                        sessionManager.setIntData("dcharge", state.updatedDCharge)
                        listener?.onrefaress()
                        AppFeedback.showLong(this@ProfileActivity, state.successMessage ?: "Perfil actualizado.")
                        finish()
                    }
                }
                RiderProfileScreen(
                    state = state,
                    onBack = { finish() },
                    onUpdate = viewModel::updateField,
                    onSelectCity = viewModel::selectCity,
                    onSave = { viewModel.save(uid, Utiles.getIMEI(this)) }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RiderProfileScreen(
    state: RiderProfileUiState,
    onBack: () -> Unit,
    onUpdate: ((RiderProfileUiState) -> RiderProfileUiState) -> Unit,
    onSelectCity: (String) -> Unit,
    onSave: () -> Unit
) {
    Scaffold(
        containerColor = ChasquiColors.Background,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(id = R.string.edit_profile_title), color = Color.White) },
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
            val error = state.fieldError ?: state.errorMessage
            if (!error.isNullOrBlank()) {
                ChasquiErrorBanner(message = error)
            }

            ChasquiCard {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = state.name,
                        onValueChange = { v -> onUpdate { it.copy(name = v) } },
                        label = { Text("Nombre completo") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = state.address,
                        onValueChange = { v -> onUpdate { it.copy(address = v) } },
                        label = { Text("Dirección") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = state.email,
                        onValueChange = { v -> onUpdate { it.copy(email = v) } },
                        label = { Text("Correo electrónico") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = state.mobile,
                        onValueChange = { v -> onUpdate { it.copy(mobile = v) } },
                        label = { Text("Celular") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    ChasquiDropdown(
                        label = "Ciudad",
                        selectedText = state.cities.firstOrNull { it.cityId == state.selectedCityId }?.cityName.orEmpty(),
                        options = state.cities.map { it.cityId.orEmpty() to it.cityName.orEmpty() },
                        onSelect = onSelectCity
                    )

                    ChasquiDropdown(
                        label = "Zona / Barrio",
                        selectedText = state.areas.firstOrNull { it.id == state.selectedAreaId }?.name.orEmpty(),
                        options = state.areas.map { it.id.orEmpty() to it.name.orEmpty() },
                        onSelect = { id -> onUpdate { it.copy(selectedAreaId = id) } }
                    )

                    ChasquiDropdown(
                        label = "Tipo de documento",
                        selectedText = state.idDocuments.firstOrNull { it.id == state.selectedIdDocId }?.displayLabel().orEmpty(),
                        options = state.idDocuments.map { it.id.orEmpty() to it.displayLabel() },
                        onSelect = { id -> onUpdate { it.copy(selectedIdDocId = id) } }
                    )

                    OutlinedTextField(
                        value = state.identificationNumber,
                        onValueChange = { v -> onUpdate { it.copy(identificationNumber = v) } },
                        label = { Text("Número de identificación") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    ChasquiPrimaryButton(
                        text = "Guardar cambios",
                        loading = state.isSaving,
                        loadingText = "Guardando…",
                        onClick = onSave
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChasquiDropdown(
    label: String,
    selectedText: String,
    options: List<Pair<String, String>>,
    onSelect: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Box(modifier = Modifier.fillMaxWidth()) {
        ExposedDropdownMenuBox(
            expanded = expanded,
            onExpandedChange = { if (options.isNotEmpty()) expanded = !expanded }
        ) {
            OutlinedTextField(
                value = selectedText,
                onValueChange = {},
                readOnly = true,
                label = { Text(label) },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                modifier = Modifier
                    .menuAnchor()
                    .fillMaxWidth()
            )
            ExposedDropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false }
            ) {
                options.forEach { (id, text) ->
                    DropdownMenuItem(
                        text = { Text(text) },
                        onClick = {
                            onSelect(id)
                            expanded = false
                        }
                    )
                }
            }
        }
    }
}

package com.cscodetech.freshfastfooddeliveryboy.activity

import android.Manifest
import android.app.DatePickerDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Matrix
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.cscodetech.freshfastfooddeliveryboy.R
import com.cscodetech.freshfastfooddeliveryboy.feature.compliance.ComplianceViewMode
import com.cscodetech.freshfastfooddeliveryboy.feature.compliance.RiderComplianceUiState
import com.cscodetech.freshfastfooddeliveryboy.feature.compliance.RiderComplianceViewModel
import com.cscodetech.freshfastfooddeliveryboy.retrofit.APIClient
import com.cscodetech.freshfastfooddeliveryboy.ui.components.ChasquiCard
import com.cscodetech.freshfastfooddeliveryboy.ui.components.ChasquiErrorBanner
import com.cscodetech.freshfastfooddeliveryboy.ui.components.ChasquiPrimaryButton
import com.cscodetech.freshfastfooddeliveryboy.ui.components.ChasquiSecondaryButton
import com.cscodetech.freshfastfooddeliveryboy.ui.components.ChasquiStatusChip
import com.cscodetech.freshfastfooddeliveryboy.ui.theme.ChasquiColors
import com.cscodetech.freshfastfooddeliveryboy.ui.theme.ChasquiTheme
import com.cscodetech.freshfastfooddeliveryboy.utils.AppFeedback
import com.cscodetech.freshfastfooddeliveryboy.utils.SessionManager
import java.io.ByteArrayOutputStream
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class RiderComplianceActivity : LocaleAwareActivity() {

    companion object {
        const val EXTRA_GATE_HOME = "gate_home"
    }

    private val viewModel: RiderComplianceViewModel by viewModels()
    private lateinit var sessionManager: SessionManager
    private var riderId: String = ""
    private var gateHome: Boolean = false
    private var pendingDocType: String = ""
    private var photoUri: Uri? = null

    private val cameraPermLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) launchCamera() else AppFeedback.show(this, "Permiso de cámara requerido.")
    }

    private val takePictureLauncher = registerForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { ok ->
        if (ok && photoUri != null && pendingDocType.isNotBlank()) {
            uploadUri(photoUri!!, pendingDocType)
        }
    }

    private val pickGalleryLauncher = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null && pendingDocType.isNotBlank()) {
            uploadUri(uri, pendingDocType)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        supportActionBar?.hide()
        enableEdgeToEdge()

        sessionManager = SessionManager(this)
        val user = sessionManager.getUserDetails("")
        gateHome = intent.getBooleanExtra(EXTRA_GATE_HOME, false)
        if (user == null || user.id.isNullOrBlank()) {
            finish()
            return
        }
        riderId = user.id!!

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (viewModel.goBackStep()) return
                if (gateHome) return
                finish()
            }
        })

        viewModel.load(
            riderId = riderId,
            gateHome = gateHome,
            fallbackProfile = sessionManager.complianceProfile,
            onProfileSaved = { sessionManager.saveComplianceProfile(it) }
        )

        setContent {
            ChasquiTheme {
                val state by viewModel.uiState.collectAsState()
                LaunchedEffect(state.shouldFinishToHome) {
                    if (state.shouldFinishToHome) finishToHome()
                }
                RiderComplianceScreen(
                    state = state,
                    gateHome = gateHome,
                    onBack = { onBackPressedDispatcher.onBackPressed() },
                    onUpdate = viewModel::updateForm,
                    onPrevStep = { viewModel.goBackStep() },
                    onNextOrSubmit = {
                        viewModel.nextOrSubmit(riderId) { sessionManager.saveComplianceProfile(it) }
                    },
                    onUploadCamera = { docType ->
                        pendingDocType = docType
                        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
                            launchCamera()
                        } else {
                            cameraPermLauncher.launch(Manifest.permission.CAMERA)
                        }
                    },
                    onUploadGallery = { docType ->
                        pendingDocType = docType
                        pickGalleryLauncher.launch("image/*")
                    },
                    onViewDocument = { openDocumentUrl(it) },
                    onPendingContinue = { finishToHome() }
                )
            }
        }
    }

    private fun launchCamera() {
        runCatching {
            val file = File.createTempFile("compliance_", ".jpg", getExternalFilesDir(null) ?: cacheDir)
            val uri = FileProvider.getUriForFile(this, "com.cscodetech.freshfastfooddeliveryboy.fileprovider", file)
            photoUri = uri
            takePictureLauncher.launch(uri)
        }.onFailure {
            AppFeedback.show(this, R.string.recharge_image_error)
        }
    }

    private fun uploadUri(uri: Uri, docType: String) {
        runCatching {
            @Suppress("DEPRECATION")
            var bmp = MediaStore.Images.Media.getBitmap(contentResolver, uri)
            if (bmp.width > bmp.height) {
                val m = Matrix().apply { postRotate(90f) }
                bmp = Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, m, true)
            }
            val bytes = ByteArrayOutputStream().use { bos ->
                bmp.compress(Bitmap.CompressFormat.JPEG, 90, bos)
                bos.toByteArray()
            }
            viewModel.uploadDocument(riderId, docType, bytes) { sessionManager.saveComplianceProfile(it) }
        }.onFailure {
            AppFeedback.show(this, R.string.recharge_image_error)
        }
    }

    private fun openDocumentUrl(url: String) {
        val absolute = absoluteUrl(url)
        if (absolute.isBlank()) {
            AppFeedback.show(this, R.string.compliance_doc_missing)
            return
        }
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(absolute)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            startActivity(intent)
        }.onFailure {
            AppFeedback.show(this, getString(R.string.error_generic, it.message))
        }
    }

    private fun absoluteUrl(url: String): String {
        if (url.isBlank()) return ""
        if (url.startsWith("http://") || url.startsWith("https://")) return url
        val base = APIClient.baseUrl
        return when {
            url.startsWith("/") && base.endsWith("/") -> base.dropLast(1) + url
            !url.startsWith("/") && !base.endsWith("/") -> "$base/$url"
            else -> base + url
        }
    }

    private fun finishToHome() {
        if (!gateHome) {
            finish()
            return
        }
        val intent = Intent(this, HomeActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        startActivity(intent)
        finish()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RiderComplianceScreen(
    state: RiderComplianceUiState,
    gateHome: Boolean,
    onBack: () -> Unit,
    onUpdate: ((RiderComplianceUiState) -> RiderComplianceUiState) -> Unit,
    onPrevStep: () -> Unit,
    onNextOrSubmit: () -> Unit,
    onUploadCamera: (String) -> Unit,
    onUploadGallery: (String) -> Unit,
    onViewDocument: (String) -> Unit,
    onPendingContinue: () -> Unit
) {
    val context = LocalContext.current
    val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val editable = state.mode == ComplianceViewMode.WIZARD

    fun pickDate(current: String, onPicked: (String) -> Unit) {
        if (!editable) return
        val cal = Calendar.getInstance()
        runCatching { fmt.parse(current) }.getOrNull()?.let { cal.time = it }
        DatePickerDialog(
            context,
            { _, y, m, d ->
                val picked = Calendar.getInstance().apply { set(y, m, d) }
                onPicked(fmt.format(picked.time))
            },
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    Scaffold(
        containerColor = ChasquiColors.Background,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(id = R.string.compliance_title), color = Color.White) },
                navigationIcon = {
                    if (!gateHome) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver", tint = Color.White)
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = ChasquiColors.BrandPrimary,
                    titleContentColor = Color.White
                )
            )
        }
    ) { padding ->
        if (state.isLoading) {
            Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = ChasquiColors.BrandAction)
            }
            return@Scaffold
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (!state.errorMessage.isNullOrBlank()) {
                ChasquiErrorBanner(message = state.errorMessage)
            }
            if (!state.infoMessage.isNullOrBlank()) {
                ChasquiStatusChip(
                    label = state.infoMessage,
                    backgroundColor = ChasquiColors.Success,
                    contentColor = Color.White
                )
            }
            if (state.rejectionNote.isNotBlank()) {
                ChasquiErrorBanner(
                    message = stringResource(id = R.string.compliance_rejection_note, state.rejectionNote)
                )
            }

            if (state.mode == ComplianceViewMode.PENDING_REVIEW) {
                ChasquiCard {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = "Documentación en revisión",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = ChasquiColors.BrandPrimary
                        )
                        Text(
                            text = stringResource(id = R.string.compliance_banner_pending),
                            style = MaterialTheme.typography.bodyMedium,
                            color = ChasquiColors.TextSecondary
                        )
                        ChasquiPrimaryButton(
                            text = if (gateHome) "Ir al inicio" else stringResource(id = R.string.action_back),
                            onClick = onPendingContinue
                        )
                    }
                }
                return@Scaffold
            }

            val showAll = state.mode == ComplianceViewMode.APPROVED_READ_ONLY
            if (editable) {
                Text(
                    text = when (state.currentStep) {
                        1 -> stringResource(id = R.string.compliance_step_license)
                        2 -> stringResource(id = R.string.compliance_step_vehicle)
                        3 -> stringResource(id = R.string.compliance_step_insurance)
                        else -> stringResource(id = R.string.compliance_step_summary)
                    },
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = ChasquiColors.BrandPrimary
                )
            }

            if (showAll || state.currentStep == 1) {
                ChasquiCard {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(stringResource(id = R.string.compliance_has_license))
                            Switch(
                                checked = state.hasLicense,
                                enabled = editable,
                                onCheckedChange = { v -> onUpdate { it.copy(hasLicense = v) } }
                            )
                        }
                        OutlinedTextField(
                            value = state.licenseNumber,
                            onValueChange = { v -> onUpdate { it.copy(licenseNumber = v) } },
                            enabled = editable,
                            label = { Text("Número de licencia") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = state.licenseExpiry,
                            onValueChange = {},
                            readOnly = true,
                            enabled = false,
                            label = { Text("Vencimiento de licencia") },
                            trailingIcon = { Icon(Icons.Filled.DateRange, contentDescription = null) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = editable) {
                                    pickDate(state.licenseExpiry) { d -> onUpdate { it.copy(licenseExpiry = d) } }
                                }
                        )
                        DocumentActionRow(
                            label = "Foto licencia",
                            url = state.licenseDocUrl,
                            editable = editable,
                            onCamera = { onUploadCamera("license") },
                            onGallery = { onUploadGallery("license") },
                            onView = { onViewDocument(state.licenseDocUrl) }
                        )
                    }
                }
            }

            if (showAll || state.currentStep == 2) {
                ChasquiCard {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = state.vehiclePlate,
                            onValueChange = { v -> onUpdate { it.copy(vehiclePlate = v) } },
                            enabled = editable,
                            label = { Text(stringResource(id = R.string.compliance_vehicle_plate)) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = state.vehicleBrand,
                            onValueChange = { v -> onUpdate { it.copy(vehicleBrand = v) } },
                            enabled = editable,
                            label = { Text("Marca") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = state.vehicleModel,
                            onValueChange = { v -> onUpdate { it.copy(vehicleModel = v) } },
                            enabled = editable,
                            label = { Text("Modelo") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = state.vehicleYear,
                            onValueChange = { v -> onUpdate { it.copy(vehicleYear = v) } },
                            enabled = editable,
                            label = { Text("Año") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Vehículo propio")
                            Switch(
                                checked = state.isOwnVehicle,
                                enabled = editable,
                                onCheckedChange = { v -> onUpdate { it.copy(isOwnVehicle = v) } }
                            )
                        }
                        DocumentActionRow(
                            label = "Tarjeta de propiedad",
                            url = state.ownershipDocUrl,
                            editable = editable,
                            onCamera = { onUploadCamera("ownership") },
                            onGallery = { onUploadGallery("ownership") },
                            onView = { onViewDocument(state.ownershipDocUrl) }
                        )
                    }
                }
            }

            if (showAll || state.currentStep == 3) {
                ChasquiCard {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(stringResource(id = R.string.compliance_has_insurance))
                            Switch(
                                checked = state.hasMandatoryInsurance,
                                enabled = editable,
                                onCheckedChange = { v -> onUpdate { it.copy(hasMandatoryInsurance = v) } }
                            )
                        }
                        OutlinedTextField(
                            value = state.insuranceExpiry,
                            onValueChange = {},
                            readOnly = true,
                            enabled = false,
                            label = { Text("Vencimiento SOAT") },
                            trailingIcon = { Icon(Icons.Filled.DateRange, contentDescription = null) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = editable) {
                                    pickDate(state.insuranceExpiry) { d -> onUpdate { it.copy(insuranceExpiry = d) } }
                                }
                        )
                        DocumentActionRow(
                            label = "Soporte SOAT",
                            url = state.insuranceDocUrl,
                            editable = editable,
                            onCamera = { onUploadCamera("insurance") },
                            onGallery = { onUploadGallery("insurance") },
                            onView = { onViewDocument(state.insuranceDocUrl) }
                        )
                    }
                }
            }

            if (showAll || state.currentStep == 4) {
                ChasquiCard {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Lista de verificación",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = ChasquiColors.TextPrimary
                        )
                        ChecklistRow(stringResource(id = R.string.compliance_has_license), state.isLicenseCheckOk)
                        ChecklistRow(stringResource(id = R.string.compliance_vehicle_plate), state.isVehicleCheckOk)
                        ChecklistRow(stringResource(id = R.string.compliance_has_insurance), state.isInsuranceCheckOk)
                        ChecklistRow(stringResource(id = R.string.compliance_summary_license_doc), state.isLicenseDocOk)
                        ChecklistRow(stringResource(id = R.string.compliance_summary_ownership_doc), state.isOwnershipDocOk)
                        ChecklistRow(stringResource(id = R.string.compliance_summary_insurance_doc), state.isInsuranceDocOk)
                    }
                }
            }

            if (editable) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (state.currentStep > 1) {
                        ChasquiSecondaryButton(
                            text = stringResource(id = R.string.action_back),
                            onClick = onPrevStep,
                            enabled = !state.isBusy,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    ChasquiPrimaryButton(
                        text = if (state.currentStep < 4) stringResource(id = R.string.action_next) else stringResource(id = R.string.compliance_submit),
                        loading = state.isBusy,
                        loadingText = "Guardando…",
                        onClick = onNextOrSubmit,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun DocumentActionRow(
    label: String,
    url: String,
    editable: Boolean,
    onCamera: () -> Unit,
    onGallery: () -> Unit,
    onView: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold))
            if (url.isNotBlank()) {
                TextButton(onClick = onView) { Text("Ver archivo", color = ChasquiColors.BrandAction) }
            } else {
                Text("Sin cargar", style = MaterialTheme.typography.bodySmall, color = ChasquiColors.Danger)
            }
        }
        if (editable) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                ChasquiSecondaryButton(text = "Cámara", onClick = onCamera, modifier = Modifier.weight(1f))
                ChasquiSecondaryButton(text = "Galería", onClick = onGallery, modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun ChecklistRow(label: String, ok: Boolean) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        ChasquiStatusChip(
            label = stringResource(id = if (ok) R.string.compliance_check_ok else R.string.compliance_check_missing),
            backgroundColor = if (ok) ChasquiColors.Success else ChasquiColors.Danger,
            contentColor = Color.White
        )
    }
}

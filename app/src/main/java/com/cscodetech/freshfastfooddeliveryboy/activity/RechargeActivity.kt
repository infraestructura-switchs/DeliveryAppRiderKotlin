package com.cscodetech.freshfastfooddeliveryboy.activity

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Matrix
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.cscodetech.freshfastfooddeliveryboy.R
import com.cscodetech.freshfastfooddeliveryboy.feature.cash.RechargeUiState
import com.cscodetech.freshfastfooddeliveryboy.feature.cash.RiderRechargeViewModel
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

class RechargeActivity : LocaleAwareActivity() {

    private val viewModel: RiderRechargeViewModel by viewModels()
    private var proofBitmap by mutableStateOf<Bitmap?>(null)
    private var photoUri: Uri? = null

    private val cameraPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) launchCamera() else AppFeedback.show(this, "Permiso de cámara requerido para tomar foto.")
    }

    private val takePictureLauncher = registerForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { ok ->
        if (ok && photoUri != null) {
            runCatching {
                @Suppress("DEPRECATION")
                val bmp = MediaStore.Images.Media.getBitmap(contentResolver, photoUri)
                proofBitmap = forceVertical(bmp)
                viewModel.onProofImageSelected(true)
                AppFeedback.show(this, R.string.recharge_image_selected)
            }.onFailure {
                AppFeedback.show(this, R.string.recharge_image_error)
            }
        }
    }

    private val pickGalleryLauncher = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            runCatching {
                @Suppress("DEPRECATION")
                val bmp = MediaStore.Images.Media.getBitmap(contentResolver, uri)
                proofBitmap = forceVertical(bmp)
                viewModel.onProofImageSelected(true)
                AppFeedback.show(this, R.string.recharge_image_selected)
            }.onFailure {
                AppFeedback.show(this, R.string.recharge_image_error)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        supportActionBar?.hide()
        enableEdgeToEdge()

        val sessionManager = SessionManager(this)
        val user = sessionManager.getUserDetails("")
        if (user == null || user.id.isNullOrBlank()) {
            AppFeedback.show(this, R.string.error_user_session)
            finish()
            return
        }
        val riderId = user.id!!
        viewModel.load(riderId)

        setContent {
            ChasquiTheme {
                val state by viewModel.uiState.collectAsState()
                if (!state.hasProofImage && proofBitmap != null) {
                    proofBitmap = null
                }
                RechargeScreen(
                    state = state,
                    proofBitmap = proofBitmap,
                    formatMoney = { sessionManager.formatMoney(it) },
                    onBack = { finish() },
                    onAmountChange = viewModel::onAmountInputChange,
                    onAdjustDenom = viewModel::adjustDenomination,
                    onTakePhoto = {
                        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
                            launchCamera()
                        } else {
                            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                        }
                    },
                    onPickGallery = { pickGalleryLauncher.launch("image/*") },
                    onSubmit = {
                        val bytes = proofBitmap?.let { bmp ->
                            ByteArrayOutputStream().use { bos ->
                                bmp.compress(Bitmap.CompressFormat.JPEG, 92, bos)
                                bos.toByteArray()
                            }
                        }
                        viewModel.submit(riderId, bytes)
                    },
                    onOpenHistory = {
                        startActivity(Intent(this, RechargeHistoryActivity::class.java))
                    }
                )
            }
        }
    }

    private fun launchCamera() {
        runCatching {
            val file = File.createTempFile("JPEG_${System.currentTimeMillis()}_", ".jpg", getExternalFilesDir(null) ?: cacheDir)
            val uri = FileProvider.getUriForFile(this, "com.cscodetech.freshfastfooddeliveryboy.fileprovider", file)
            photoUri = uri
            takePictureLauncher.launch(uri)
        }.onFailure {
            AppFeedback.show(this, R.string.recharge_file_error)
        }
    }

    private fun forceVertical(img: Bitmap): Bitmap {
        if (img.width > img.height) {
            val m = Matrix().apply { postRotate(90f) }
            return Bitmap.createBitmap(img, 0, 0, img.width, img.height, m, true)
        }
        return img
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RechargeScreen(
    state: RechargeUiState,
    proofBitmap: Bitmap?,
    formatMoney: (String?) -> String,
    onBack: () -> Unit,
    onAmountChange: (String) -> Unit,
    onAdjustDenom: (String, Int) -> Unit,
    onTakePhoto: () -> Unit,
    onPickGallery: () -> Unit,
    onSubmit: () -> Unit,
    onOpenHistory: () -> Unit
) {
    Scaffold(
        containerColor = ChasquiColors.Background,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(id = R.string.recharge_title), color = Color.White) },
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
            if (!state.errorMessage.isNullOrBlank()) {
                ChasquiErrorBanner(message = state.errorMessage)
            }
            if (!state.successMessage.isNullOrBlank()) {
                ChasquiStatusChip(
                    label = state.successMessage,
                    backgroundColor = ChasquiColors.Success,
                    contentColor = Color.White
                )
            }

            ChasquiCard {
                Text(
                    text = stringResource(id = R.string.recharge_balance, formatMoney(state.balance)),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = ChasquiColors.BrandPrimary
                )
            }

            ChasquiCard {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = state.amountInput,
                        onValueChange = onAmountChange,
                        label = { Text("Monto a recargar (COP)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (state.denominations.isNotEmpty()) {
                        Text(
                            text = "Conteo por denominaciones (opcional)",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = ChasquiColors.TextPrimary
                        )
                        state.denominations.forEach { denom ->
                            val count = state.denomCounts[denom.id] ?: 0
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(formatMoney(denom.value.toLong().toString()))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(onClick = { onAdjustDenom(denom.id, -1) }) { Text("-") }
                                    Text(count.toString(), fontWeight = FontWeight.Bold)
                                    OutlinedButton(onClick = { onAdjustDenom(denom.id, 1) }) { Text("+") }
                                }
                            }
                        }
                    }

                    Text(
                        text = "Comprobante de recarga",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = ChasquiColors.TextPrimary
                    )
                    if (proofBitmap != null) {
                        Image(
                            bitmap = proofBitmap.asImageBitmap(),
                            contentDescription = "Vista previa comprobante",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp)
                                .clip(RoundedCornerShape(12.dp))
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ChasquiSecondaryButton(
                            text = stringResource(id = R.string.recharge_take_photo),
                            onClick = onTakePhoto,
                            modifier = Modifier.weight(1f)
                        )
                        ChasquiSecondaryButton(
                            text = stringResource(id = R.string.recharge_choose_gallery),
                            onClick = onPickGallery,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    ChasquiPrimaryButton(
                        text = "Enviar recarga",
                        loading = state.isSubmitting,
                        loadingText = "Enviando…",
                        onClick = onSubmit
                    )
                }
            }

            ChasquiCard {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Recargas recientes",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = ChasquiColors.TextPrimary
                        )
                        TextButton(onClick = onOpenHistory) {
                            Text("Ver todo", color = ChasquiColors.BrandAction)
                        }
                    }
                    if (state.previewRecharges.isEmpty()) {
                        Text(
                            text = "No tienes recargas recientes.",
                            style = MaterialTheme.typography.bodySmall,
                            color = ChasquiColors.TextSecondary
                        )
                    } else {
                        state.previewRecharges.forEach { rec ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(formatMoney(rec.amount), fontWeight = FontWeight.SemiBold)
                                    Text(rec.reloadDate, style = MaterialTheme.typography.bodySmall, color = ChasquiColors.TextSecondary)
                                }
                                ChasquiStatusChip(
                                    label = rec.status.ifBlank { "Pendiente" },
                                    backgroundColor = ChasquiColors.BrandSoft,
                                    contentColor = ChasquiColors.BrandPrimary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

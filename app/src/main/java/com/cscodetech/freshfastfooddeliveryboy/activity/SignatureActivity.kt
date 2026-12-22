package com.cscodetech.freshfastfooddeliveryboy.activity

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Color as AndroidColor
import android.graphics.Paint as AndroidPaint
import android.os.Bundle
import android.util.Base64
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.cscodetech.freshfastfooddeliveryboy.R
import com.cscodetech.freshfastfooddeliveryboy.feature.delivery.SignatureViewModel
import com.cscodetech.freshfastfooddeliveryboy.ui.components.ChasquiCard
import com.cscodetech.freshfastfooddeliveryboy.ui.components.ChasquiErrorBanner
import com.cscodetech.freshfastfooddeliveryboy.ui.components.ChasquiPrimaryButton
import com.cscodetech.freshfastfooddeliveryboy.ui.components.ChasquiSecondaryButton
import com.cscodetech.freshfastfooddeliveryboy.ui.components.ChasquiSystemBars
import com.cscodetech.freshfastfooddeliveryboy.ui.components.ChasquiTopBar
import com.cscodetech.freshfastfooddeliveryboy.ui.theme.ChasquiColors
import com.cscodetech.freshfastfooddeliveryboy.ui.theme.ChasquiTheme
import com.cscodetech.freshfastfooddeliveryboy.utils.ApiMessageLocalizer
import com.cscodetech.freshfastfooddeliveryboy.utils.AppFeedback
import com.cscodetech.freshfastfooddeliveryboy.utils.AppSounds
import java.io.ByteArrayOutputStream

/**
 * CHASQUI Domiciliarios Signature capture screen migrated to Kotlin + Jetpack Compose Canvas + MVVM (Bloque 12).
 * Replaces obsolete signature-pad library with a native Compose Canvas renderer & Base64 PNG encoder.
 * Prevents duplicate financial submissions and requires backend confirmation before completing.
 */
class SignatureActivity : LocaleAwareActivity() {

    private val viewModel: SignatureViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        supportActionBar?.hide()

        val rid = intent.getStringExtra("rid").orEmpty()
        val oid = intent.getStringExtra("oid").orEmpty()
        val collectPayment = intent.getBooleanExtra("collect_payment", false)
        val collectedMethod = intent.getStringExtra("collected_p_method")
        val collectedAmount = intent.getStringExtra("collected_amount")

        setContent {
            ChasquiTheme {
                ChasquiSystemBars(statusBarColor = ChasquiColors.BrandPrimary, darkIcons = false, edgeToEdge = true)
                val state by viewModel.uiState.collectAsState()
                val strokes = remember { mutableStateListOf<List<Offset>>() }
                val currentStroke = remember { mutableStateListOf<Offset>() }

                androidx.activity.compose.BackHandler(enabled = state.isSubmitting) {
                    // Prevent accidental exit while delivery confirmation is in flight
                }

                LaunchedEffect(state.completedMessage) {
                    val msg = state.completedMessage ?: return@LaunchedEffect
                    AppFeedback.show(
                        this@SignatureActivity,
                        ApiMessageLocalizer.localize(this@SignatureActivity, msg)
                    )
                    AppSounds.playClose(this@SignatureActivity)
                    startActivity(
                        Intent(this@SignatureActivity, HomeActivity::class.java)
                            .setFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                    )
                    finish()
                }

                Scaffold(
                    containerColor = ChasquiColors.Background,
                    topBar = {
                        ChasquiTopBar(
                            title = stringResource(id = R.string.signature_title),
                            onNavigateBack = { if (!state.isSubmitting) finish() }
                        )
                    }
                ) { innerPadding ->
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(ChasquiColors.Background)
                            .padding(innerPadding)
                            .navigationBarsPadding()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        if (!state.bannerError.isNullOrBlank()) {
                            ChasquiErrorBanner(message = state.bannerError!!)
                        }

                        ChasquiCard {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(
                                    text = "Solicita la firma del cliente para confirmar la entrega del pedido #$oid",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = ChasquiColors.TextSecondary
                                )

                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = Color.White,
                                    border = BorderStroke(1.5.dp, ChasquiColors.Border),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(260.dp)
                                ) {
                                    Canvas(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .pointerInput(state.isSubmitting) {
                                                if (state.isSubmitting) return@pointerInput
                                                detectDragGestures(
                                                    onDragStart = { start ->
                                                        currentStroke.clear()
                                                        currentStroke.add(start)
                                                    },
                                                    onDrag = { change, _ ->
                                                        currentStroke.add(change.position)
                                                    },
                                                    onDragEnd = {
                                                        if (currentStroke.isNotEmpty()) {
                                                            strokes.add(currentStroke.toList())
                                                            currentStroke.clear()
                                                        }
                                                    }
                                                )
                                            }
                                    ) {
                                        val all = strokes + listOf(currentStroke.toList())
                                        all.forEach { pts ->
                                            for (i in 0 until pts.size - 1) {
                                                drawLine(
                                                    color = ChasquiColors.TextPrimary,
                                                    start = pts[i],
                                                    end = pts[i + 1],
                                                    strokeWidth = 6f,
                                                    cap = StrokeCap.Round
                                                )
                                            }
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    ChasquiSecondaryButton(
                                        text = "Limpiar",
                                        onClick = {
                                            strokes.clear()
                                            currentStroke.clear()
                                        },
                                        enabled = !state.isSubmitting,
                                        modifier = Modifier.weight(1f)
                                    )
                                    ChasquiPrimaryButton(
                                        text = "Confirmar entrega",
                                        loadingText = "Confirmando…",
                                        onClick = {
                                            val allStrokes = strokes.toList()
                                            val encoded = if (allStrokes.isEmpty()) "" else encodeStrokesToBase64(allStrokes)
                                            viewModel.submitDelivery(
                                                riderId = rid,
                                                orderId = oid,
                                                signatureBase64 = encoded,
                                                collectPayment = collectPayment,
                                                collectedMethod = collectedMethod,
                                                collectedAmount = collectedAmount,
                                                signatureRequiredError = getString(R.string.signature_required)
                                            )
                                        },
                                        loading = state.isSubmitting,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private fun encodeStrokesToBase64(strokes: List<List<Offset>>): String {
        val width = 600
        val height = 300
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = AndroidCanvas(bitmap)
        canvas.drawColor(AndroidColor.WHITE)
        val paint = AndroidPaint().apply {
            color = AndroidColor.BLACK
            strokeWidth = 6f
            style = AndroidPaint.Style.STROKE
            strokeCap = AndroidPaint.Cap.ROUND
            isAntiAlias = true
        }
        strokes.forEach { pts ->
            for (i in 0 until pts.size - 1) {
                canvas.drawLine(pts[i].x, pts[i].y, pts[i + 1].x, pts[i + 1].y, paint)
            }
        }
        val out = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.PNG, 90, out)
        return Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
    }
}

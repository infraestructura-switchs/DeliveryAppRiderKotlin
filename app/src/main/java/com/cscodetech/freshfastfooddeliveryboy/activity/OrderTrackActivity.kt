package com.cscodetech.freshfastfooddeliveryboy.activity

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.os.Looper
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import com.cscodetech.freshfastfooddeliveryboy.R
import com.cscodetech.freshfastfooddeliveryboy.model.PendingOrderItem
import com.cscodetech.freshfastfooddeliveryboy.model.Productinfo
import com.cscodetech.freshfastfooddeliveryboy.ui.components.ChasquiCard
import com.cscodetech.freshfastfooddeliveryboy.ui.components.ChasquiOsmMap
import com.cscodetech.freshfastfooddeliveryboy.ui.components.ChasquiPrimaryButton
import com.cscodetech.freshfastfooddeliveryboy.ui.components.ChasquiSystemBars
import com.cscodetech.freshfastfooddeliveryboy.ui.components.ChasquiTopBar
import com.cscodetech.freshfastfooddeliveryboy.ui.theme.ChasquiColors
import com.cscodetech.freshfastfooddeliveryboy.ui.theme.ChasquiTheme
import com.cscodetech.freshfastfooddeliveryboy.utils.OrderCoords
import com.cscodetech.freshfastfooddeliveryboy.utils.OrderStatusLocalizer
import com.cscodetech.freshfastfooddeliveryboy.utils.RiderLiveTracking
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority

/**
 * CHASQUI Domiciliarios OSM Order Tracking migrated to Kotlin + Jetpack Compose (Bloque 14).
 * Preserves live rider FusedLocationProviderClient updates, RiderLiveTracking foreground service,
 * OpenStreetMap markers via ChasquiOsmMap, and missing-coordinates safety.
 */
class OrderTrackActivity : LocaleAwareActivity() {

    companion object {
        @JvmStatic
        fun open(context: Context?, order: PendingOrderItem?, products: ArrayList<Productinfo>?) {
            if (context == null || order == null) return
            val intent = Intent(context, OrderTrackActivity::class.java)
            intent.putExtra("MyClass", order)
            intent.putParcelableArrayListExtra("MyList", products ?: ArrayList())
            context.startActivity(intent)
        }
    }

    private lateinit var order: PendingOrderItem
    private lateinit var products: ArrayList<Productinfo>
    private lateinit var fusedClient: FusedLocationProviderClient
    private var locationCallback: LocationCallback? = null
    private val riderLatState = mutableStateOf<Double?>(null)
    private val riderLngState = mutableStateOf<Double?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        supportActionBar?.hide()

        @Suppress("DEPRECATION")
        val incoming = intent.getParcelableExtra<PendingOrderItem>("MyClass")
        if (incoming == null) {
            finish()
            return
        }
        order = incoming
        @Suppress("DEPRECATION")
        products = Productinfo.nonNull(intent.getParcelableArrayListExtra("MyList"))
        fusedClient = LocationServices.getFusedLocationProviderClient(this)

        if (!RiderLiveTracking.hasLocationPermission(this)) {
            RiderLiveTracking.requestPermissions(this, 2)
        }
        if (OrderCoords.isLiveStatus(order.statusRaw)) {
            RiderLiveTracking.start(this)
        }

        val destLat = order.destLat
        val destLng = order.destLng

        setContent {
            ChasquiTheme {
                ChasquiSystemBars(statusBarColor = ChasquiColors.BrandPrimary, darkIcons = false, edgeToEdge = true)

                Scaffold(
                    containerColor = ChasquiColors.Background,
                    topBar = {
                        ChasquiTopBar(
                            title = stringResource(id = R.string.title_order_track),
                            onNavigateBack = { finish() },
                            actions = {
                                if (!order.mobile.isNullOrBlank()) {
                                    IconButton(onClick = { callCustomer() }) {
                                        Icon(Icons.Filled.Call, contentDescription = "Llamar cliente", tint = Color.White)
                                    }
                                }
                            }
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
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        ChasquiOsmMap(
                            destLat = destLat,
                            destLng = destLng,
                            riderLat = riderLatState.value,
                            riderLng = riderLngState.value,
                            destTitle = order.name.orEmpty().ifBlank { "Destino" },
                            riderTitle = "Mi ubicación",
                            height = 310.dp
                        )

                        ChasquiCard {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = getString(R.string.order_id_format, order.orderid.orEmpty()),
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                    )
                                    Text(
                                        text = OrderStatusLocalizer.localize(this@OrderTrackActivity, order.status),
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                        color = ChasquiColors.BrandAction
                                    )
                                }
                                if (!order.name.isNullOrBlank()) {
                                    Text(order.name, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold))
                                }
                                if (!order.delivery.isNullOrBlank()) {
                                    Text(order.delivery, style = MaterialTheme.typography.bodyMedium, color = ChasquiColors.TextSecondary)
                                }
                                if (!order.timesloat.isNullOrBlank()) {
                                    Text("Horario: ${order.timesloat}", style = MaterialTheme.typography.bodySmall, color = ChasquiColors.TextSecondary)
                                }
                            }
                        }

                        ChasquiPrimaryButton(
                            text = "Ver detalle del pedido",
                            onClick = {
                                val details = Intent(this@OrderTrackActivity, OrderPendingDetailsActivity::class.java)
                                    .putExtra("MyClass", order)
                                    .putParcelableArrayListExtra("MyList", products)
                                startActivity(details)
                            }
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        startMapLocationUpdates()
    }

    override fun onPause() {
        super.onPause()
        stopMapLocationUpdates()
    }

    private fun startMapLocationUpdates() {
        if (!RiderLiveTracking.hasLocationPermission(this)) return
        val req = LocationRequest.Builder(Priority.PRIORITY_BALANCED_POWER_ACCURACY, 15_000L)
            .setMinUpdateIntervalMillis(8_000L)
            .build()
        val cb = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                val loc = result.lastLocation ?: return
                riderLatState.value = loc.latitude
                riderLngState.value = loc.longitude
            }
        }
        locationCallback = cb
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
            || ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        ) {
            fusedClient.requestLocationUpdates(req, cb, Looper.getMainLooper())
        }
    }

    private fun stopMapLocationUpdates() {
        locationCallback?.let { fusedClient.removeLocationUpdates(it) }
        locationCallback = null
    }

    private fun callCustomer() {
        val mobile = order.mobile.orEmpty().trim()
        if (mobile.isEmpty()) return
        startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$mobile")))
    }
}

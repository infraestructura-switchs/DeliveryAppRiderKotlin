package com.cscodetech.freshfastfooddeliveryboy.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.cscodetech.freshfastfooddeliveryboy.ui.theme.ChasquiColors
import com.cscodetech.freshfastfooddeliveryboy.utils.OrderCoords
import com.cscodetech.freshfastfooddeliveryboy.utils.OrderTrackMap
import org.osmdroid.views.MapView

/**
 * Reusable OpenStreetMap Compose component (Bloque 14 — ESTRATEGIA_MAPAS_OSM_ANDROID.md).
 * - Never invents fallback coordinates when dest & rider coordinates are missing.
 * - Properly binds MapView lifecycle (onResume / onPause / onDetach) to Compose LifecycleOwner.
 */
@Composable
fun ChasquiOsmMap(
    destLat: Double?,
    destLng: Double?,
    riderLat: Double?,
    riderLng: Double?,
    destTitle: String,
    riderTitle: String,
    modifier: Modifier = Modifier,
    height: Dp = 280.dp
) {
    val hasValidCoords = OrderCoords.usable(destLat, destLng) || OrderCoords.usable(riderLat, riderLng)
    if (!hasValidCoords) {
        Surface(
            modifier = modifier
                .fillMaxWidth()
                .height(height),
            shape = RoundedCornerShape(14.dp),
            color = ChasquiColors.Surface,
            border = BorderStroke(1.dp, ChasquiColors.Border)
        ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(20.dp)) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Filled.LocationOn, contentDescription = null, tint = ChasquiColors.TextSecondary)
                    Text(
                        text = "Ubicación en mapa no disponible para este pedido.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ChasquiColors.TextSecondary,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
        return
    }

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val mapView = remember {
        OrderTrackMap.prepare(context)
        MapView(context).apply { setTileSource(com.cscodetech.freshfastfooddeliveryboy.core.map.ChasquiLocalTiles.source()) }
    }
    val trackMap = remember(mapView) {
        OrderTrackMap(mapView, mapView).apply { onCreate(null) }
    }

    DisposableEffect(lifecycleOwner, trackMap) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> trackMap.onResume()
                Lifecycle.Event.ON_PAUSE -> trackMap.onPause()
                Lifecycle.Event.ON_DESTROY -> trackMap.onDestroy()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            trackMap.onDestroy()
        }
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(height),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, ChasquiColors.Border)
    ) {
        AndroidView(
            factory = { mapView },
            update = {
                trackMap.update(destLat, destLng, riderLat, riderLng, destTitle, riderTitle)
            },
            modifier = Modifier.fillMaxSize()
        )
    }
}

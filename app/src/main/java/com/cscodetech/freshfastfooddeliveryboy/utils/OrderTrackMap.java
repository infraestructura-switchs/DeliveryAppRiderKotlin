package com.cscodetech.freshfastfooddeliveryboy.utils;

import android.content.Context;
import android.os.Bundle;
import android.preference.PreferenceManager;
import android.view.View;

import androidx.annotation.Nullable;

import org.osmdroid.config.Configuration;
import org.osmdroid.config.IConfigurationProvider;
import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.util.BoundingBox;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.CustomZoomButtonsController;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.Marker;
import org.osmdroid.views.overlay.Polyline;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

/** Destination + rider pins on OSM tiles (no Google Maps key). */
public final class OrderTrackMap {

    private final MapView mapView;
    private final View container;
    private Marker destMarker;
    private Marker riderMarker;
    private Polyline route;
    private GeoPoint dest;
    private GeoPoint rider;
    private boolean cameraReady;
    private String destLabel;
    private String riderLabel;

    public static void prepare(Context context) {
        Context app = context.getApplicationContext();
        IConfigurationProvider cfg = Configuration.getInstance();
        cfg.setUserAgentValue(app.getPackageName());
        File base = new File(app.getCacheDir(), "osmdroid");
        cfg.setOsmdroidBasePath(base);
        cfg.setOsmdroidTileCache(new File(base, "tiles"));
        cfg.load(app, PreferenceManager.getDefaultSharedPreferences(app));
    }

    public OrderTrackMap(MapView mapView, View container) {
        this.mapView = mapView;
        this.container = container;
    }

    public void onCreate(@Nullable Bundle savedInstanceState) {
        if (mapView == null) {
            return;
        }
        mapView.setTileSource(com.cscodetech.freshfastfooddeliveryboy.core.map.ChasquiLocalTiles.source());
        mapView.setMultiTouchControls(true);
        mapView.getZoomController().setVisibility(CustomZoomButtonsController.Visibility.NEVER);
        mapView.setMinZoomLevel(5.0);
        mapView.setMaxZoomLevel(19.0);
    }

    public void onResume() {
        if (mapView != null) {
            mapView.onResume();
        }
    }

    public void onPause() {
        if (mapView != null) {
            mapView.onPause();
        }
    }

    public void onStart() {
    }

    public void onStop() {
    }

    public void onDestroy() {
        if (mapView != null) {
            mapView.onDetach();
        }
    }

    public void onLowMemory() {
    }

    public void onSaveInstanceState(Bundle outState) {
    }

    public void update(Double destLat, Double destLng, Double riderLat, Double riderLng,
                       String destTitle, String riderTitle) {
        dest = OrderCoords.usable(destLat, destLng) ? new GeoPoint(destLat, destLng) : null;
        rider = OrderCoords.usable(riderLat, riderLng) ? new GeoPoint(riderLat, riderLng) : null;
        destLabel = destTitle;
        riderLabel = riderTitle;
        if (dest == null && rider == null) {
            hide();
            return;
        }
        if (container != null) {
            container.setVisibility(View.VISIBLE);
        }
        redraw();
    }

    public void hide() {
        if (container != null) {
            container.setVisibility(View.GONE);
        }
    }

    private void redraw() {
        if (mapView == null) {
            return;
        }
        redrawRoute();
        if (dest != null) {
            destMarker = upsert(destMarker, dest, destLabel);
        }
        if (rider != null) {
            riderMarker = upsert(riderMarker, rider, riderLabel);
        } else if (riderMarker != null) {
            mapView.getOverlays().remove(riderMarker);
            riderMarker = null;
        }
        mapView.invalidate();
        moveCamera();
    }

    private void redrawRoute() {
        if (dest != null && rider != null) {
            if (route == null) {
                route = new Polyline(mapView);
                route.getOutlinePaint().setColor(0xFF2E9B45);
                route.getOutlinePaint().setStrokeWidth(6f);
                mapView.getOverlays().add(0, route);
            }
            List<GeoPoint> points = new ArrayList<>();
            points.add(rider);
            points.add(dest);
            route.setPoints(points);
        } else if (route != null) {
            mapView.getOverlays().remove(route);
            route = null;
        }
    }

    private Marker upsert(Marker existing, GeoPoint point, String title) {
        if (existing == null) {
            Marker marker = new Marker(mapView);
            marker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
            marker.setPosition(point);
            marker.setTitle(title == null ? "" : title);
            mapView.getOverlays().add(marker);
            return marker;
        }
        existing.setPosition(point);
        existing.setTitle(title == null ? "" : title);
        return existing;
    }

    private void moveCamera() {
        if (mapView == null || mapView.getWidth() == 0 || mapView.getHeight() == 0) {
            if (mapView != null) {
                mapView.post(this::moveCamera);
            }
            return;
        }
        List<GeoPoint> points = new ArrayList<>();
        if (dest != null) {
            points.add(dest);
        }
        if (rider != null) {
            points.add(rider);
        }
        if (points.isEmpty()) {
            return;
        }
        if (points.size() == 1) {
            mapView.getController().setZoom(cameraReady ? mapView.getZoomLevelDouble() : 15.0);
            mapView.getController().animateTo(points.get(0));
        } else {
            mapView.zoomToBoundingBox(BoundingBox.fromGeoPoints(points), true, 48);
        }
        cameraReady = true;
    }
}

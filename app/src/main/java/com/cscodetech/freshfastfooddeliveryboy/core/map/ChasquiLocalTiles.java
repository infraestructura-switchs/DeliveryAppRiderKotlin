package com.cscodetech.freshfastfooddeliveryboy.core.map;

import android.os.Build;
import org.osmdroid.tileprovider.tilesource.ITileSource;
import org.osmdroid.tileprovider.tilesource.XYTileSource;

/** Uses the isolated local tile gateway. Physical devices require adb reverse tcp:6283 tcp:6283. */
public final class ChasquiLocalTiles {
    private ChasquiLocalTiles() {}

    public static ITileSource source() {
        String fingerprint = Build.FINGERPRINT == null ? "" : Build.FINGERPRINT;
        String host = fingerprint.startsWith("generic") || fingerprint.contains("emulator")
                || (Build.MODEL != null && Build.MODEL.contains("Emulator"))
                ? "10.0.2.2" : "127.0.0.1";
        return new XYTileSource("CHASQUI-local", 0, 19, 256, ".png",
                new String[]{"http://" + host + ":6283/styles/basic/"},
                "© OpenStreetMap contributors");
    }
}

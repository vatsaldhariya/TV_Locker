package com.tvlocker.configuration.Utils;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.location.Address;
import android.location.Geocoder;
import android.location.Location;
import android.location.LocationManager;
import android.util.Log;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.tvlocker.configuration.Api.RetrofitClient;
import com.tvlocker.configuration.Data.LockPrefs;
import com.tvlocker.configuration.Model.BaseResponse;
import com.tvlocker.configuration.Model.LocationUpdateRequest;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.Executors;

import retrofit2.Response;

public class LocationHelper {

    private static final String TAG = "TV_LOCATION";

    /**
     * Runs synchronously. Call from a background thread (e.g. TvMessagingService.onMessageReceived).
     */
    public static void reportLocationSync(Context context) {
        Context appCtx = context.getApplicationContext();
        if (!LockPrefs.isActivated(appCtx)) return;

        String serial = LockPrefs.getSerial(appCtx);
        if (serial == null || serial.trim().isEmpty()) return;

        LocationUpdateRequest req = buildBestLocationRequest(appCtx, serial.trim());
        if (req == null) {
            Log.w(TAG, "Unable to determine TV location");
            return;
        }

        try {
            Response<BaseResponse> response = RetrofitClient.getApiService()
                    .updateLocation(req)
                    .execute();
            Log.d(TAG, "Location upload HTTP " + response.code());
        } catch (Exception e) {
            Log.e(TAG, "Location upload failed", e);
        }
    }

    /**
     * Runs on a background thread. Safe to call from UI thread or BootReceiver.
     */
    public static void reportLocationAsync(Context context, @Nullable Runnable onComplete) {
        Context appCtx = context.getApplicationContext();
        Executors.newSingleThreadExecutor().execute(() -> {
            try {
                reportLocationSync(appCtx);
            } finally {
                if (onComplete != null) {
                    onComplete.run();
                }
            }
        });
    }

    private static LocationUpdateRequest buildBestLocationRequest(Context context, String serial) {
        LocationUpdateRequest deviceLoc = tryAndroidLocationManager(context, serial);
        if (deviceLoc != null) {
            return deviceLoc;
        }
        return tryIpGeolocation(serial);
    }

    private static LocationUpdateRequest tryAndroidLocationManager(Context context, String serial) {
        boolean hasFine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
        boolean hasCoarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
        if (!hasFine && !hasCoarse) return null;

        try {
            LocationManager lm = (LocationManager) context.getSystemService(Context.LOCATION_SERVICE);
            if (lm == null) return null;

            Location best = null;
            String bestSource = "NETWORK";

            String[] providers = {
                    LocationManager.NETWORK_PROVIDER,
                    LocationManager.GPS_PROVIDER,
                    LocationManager.PASSIVE_PROVIDER
            };

            for (String provider : providers) {
                try {
                    if (!lm.isProviderEnabled(provider)) continue;
                    Location loc = lm.getLastKnownLocation(provider);
                    if (loc != null && (best == null || loc.getTime() > best.getTime())) {
                        best = loc;
                        bestSource = provider.toUpperCase(Locale.ROOT);
                    }
                } catch (SecurityException | IllegalArgumentException ignored) {
                }
            }

            if (best != null) {
                String city = "";
                String region = "";
                try {
                    if (Geocoder.isPresent()) {
                        Geocoder geocoder = new Geocoder(context, Locale.getDefault());
                        List<Address> addresses = geocoder.getFromLocation(
                                best.getLatitude(), best.getLongitude(), 1
                        );
                        if (addresses != null && !addresses.isEmpty()) {
                            Address addr = addresses.get(0);
                            city = addr.getLocality() != null ? addr.getLocality() : "";
                            region = addr.getAdminArea() != null ? addr.getAdminArea() : "";
                        }
                    }
                } catch (Exception ignored) {
                }

                return new LocationUpdateRequest(
                        serial,
                        best.getLatitude(),
                        best.getLongitude(),
                        city,
                        region,
                        "",
                        bestSource,
                        best.getAccuracy(),
                        System.currentTimeMillis()
                );
            }
        } catch (Exception e) {
            Log.w(TAG, "LocationManager failed: " + e.getMessage());
        }
        return null;
    }

    private static LocationUpdateRequest tryIpGeolocation(String serial) {
        HttpURLConnection conn = null;
        try {
            URL url = new URL("https://ipwho.is/");
            conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("GET");
            conn.setConnectTimeout(8000);
            conn.setReadTimeout(8000);

            if (conn.getResponseCode() != 200) return null;

            BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream()));
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) sb.append(line);
            reader.close();

            JSONObject json = new JSONObject(sb.toString());
            if (!json.optBoolean("success", false)) return null;

            return new LocationUpdateRequest(
                    serial,
                    json.optDouble("latitude", 0.0),
                    json.optDouble("longitude", 0.0),
                    json.optString("city", ""),
                    json.optString("region", ""),
                    json.optString("ip", ""),
                    "IP_APPROX",
                    5000f,
                    System.currentTimeMillis()
            );
        } catch (Exception e) {
            Log.w(TAG, "IP geolocation failed: " + e.getMessage());
            return null;
        } finally {
            if (conn != null) conn.disconnect();
        }
    }
}
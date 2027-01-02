package com.tvlocker.configuration.Service;

import android.Manifest;
import android.app.admin.DevicePolicyManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.util.Log;

import androidx.annotation.NonNull;

import com.google.firebase.messaging.FirebaseMessagingService;
import com.google.firebase.messaging.RemoteMessage;
import com.tvlocker.configuration.Data.LockPrefs;
import com.tvlocker.configuration.Receiver.TvAdminReceiver;
import com.tvlocker.configuration.Utils.LocationHelper;

import java.util.Arrays;
import java.util.Map;

public class TvMessagingService extends FirebaseMessagingService {

    private static final String TAG = "TV_FCM";

    @Override
    public void onNewToken(@NonNull String token) {
        super.onNewToken(token);
        if (!LockPrefs.isActivated(this)) return;

        String serial = LockPrefs.getSerial(this);
        com.tvlocker.configuration.Model.TokenUpdateRequest req =
                new com.tvlocker.configuration.Model.TokenUpdateRequest(serial, token);

        com.tvlocker.configuration.Api.RetrofitClient.getApiService()
                .updateFcmToken(req)
                .enqueue(new retrofit2.Callback<com.tvlocker.configuration.Model.BaseResponse>() {
                    @Override
                    public void onResponse(
                            @NonNull retrofit2.Call<com.tvlocker.configuration.Model.BaseResponse> call,
                            @NonNull retrofit2.Response<com.tvlocker.configuration.Model.BaseResponse> response) {
                        Log.d(TAG, "FCM token synced: HTTP " + response.code());
                    }

                    @Override
                    public void onFailure(
                            @NonNull retrofit2.Call<com.tvlocker.configuration.Model.BaseResponse> call,
                            @NonNull Throwable t) {
                        Log.e(TAG, "FCM token sync failed", t);
                    }
                });
    }

    @Override
    public void onMessageReceived(@NonNull RemoteMessage message) {
        Map<String, String> data = message.getData();
        String command = data.get("command");
        if (command == null) return;

        Log.d(TAG, "Received command: " + command);

        switch (command) {
            case "LOCK":
                LockPrefs.setLocked(this, true);
                sendInternalBroadcast(TvGuardAccessibilityService.ACTION_LOCK_STATE_CHANGED);
                LockOverlayManager.show(this, false);
                break;

            case "UNLOCK":
                LockPrefs.setLocked(this, false);
                sendInternalBroadcast(TvGuardAccessibilityService.ACTION_LOCK_STATE_CHANGED);
                LockOverlayManager.hide();
                break;

            case "RELEASE":
                handleReleaseDevice();
                break;

            case "FETCH_LOCATION":
                LocationHelper.reportLocationSync(this);
                break;
        }
    }

    private void handleReleaseDevice() {
        LockPrefs.clearAll(this);
        LockOverlayManager.hide();

        DevicePolicyManager dpm = (DevicePolicyManager) getSystemService(Context.DEVICE_POLICY_SERVICE);
        ComponentName admin = new ComponentName(this, TvAdminReceiver.class);
        if (dpm != null && dpm.isAdminActive(admin)) {
            dpm.removeActiveAdmin(admin);
        }

        sendInternalBroadcast(TvGuardAccessibilityService.ACTION_RELEASE_DEVICE);
        restoreLauncherIcon();

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            revokeSelfPermissionsOnKill(Arrays.asList(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
            ));
        }

        promptUninstall();
    }

    private void promptUninstall() {
        try {
            Intent uninstallIntent = new Intent(Intent.ACTION_DELETE);
            uninstallIntent.setData(Uri.parse("package:" + getPackageName()));
            uninstallIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(uninstallIntent);
        } catch (Exception e) {
            Log.e(TAG, "Uninstall prompt failed", e);
        }
    }

    private void sendInternalBroadcast(String action) {
        Intent intent = new Intent(action);
        intent.setPackage(getPackageName());
        sendBroadcast(intent);
    }

    private void restoreLauncherIcon() {
        try {
            ComponentName alias = new ComponentName(this, "com.tvlocker.configuration.LauncherAlias");
            getPackageManager().setComponentEnabledSetting(
                    alias,
                    PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                    PackageManager.DONT_KILL_APP
            );
        } catch (Exception e) {
            Log.w(TAG, "LauncherAlias not present: " + e.getMessage());
        }
    }
}
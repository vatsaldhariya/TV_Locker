package com.tvlocker.configuration.Service;

import android.content.ComponentName;
import android.content.Intent;
import android.content.pm.PackageManager;

import androidx.annotation.NonNull;

import com.google.firebase.messaging.FirebaseMessagingService;
import com.google.firebase.messaging.RemoteMessage;
import com.tvlocker.configuration.Data.LockPrefs;

import java.util.Map;

public class TvMessagingService extends FirebaseMessagingService {

    @Override
    public void onMessageReceived(@NonNull RemoteMessage message) {
        Map<String, String> data = message.getData();
        String command = data.get("command");
        if (command == null) return;

        switch (command) {
            case "LOCK":
                LockPrefs.setLocked(this, true);
                notifyGuardService();
                break;

            case "UNLOCK":
                LockPrefs.setLocked(this, false);
                notifyGuardService();
                break;

            case "RELEASE":
                LockPrefs.clearAll(this);
                LockOverlayManager.hide();
                restoreLauncherIcon();
                break;
        }
    }

    @Override
    public void onNewToken(@NonNull String token) {
        super.onNewToken(token);
        // TODO: If LockPrefs.isActivated(this), POST updated token to your backend
    }

    private void notifyGuardService() {
        Intent intent = new Intent(TvGuardAccessibilityService.ACTION_LOCK_STATE_CHANGED);
        intent.setPackage(getPackageName());
        sendBroadcast(intent);
    }

    private void restoreLauncherIcon() {
        ComponentName alias = new ComponentName(this, "com.yourcompany.tvconfig.LauncherAlias");
        getPackageManager().setComponentEnabledSetting(
                alias,
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                PackageManager.DONT_KILL_APP
        );
    }
}

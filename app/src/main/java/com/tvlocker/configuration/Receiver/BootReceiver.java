package com.tvlocker.configuration.Receiver;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import com.tvlocker.configuration.Data.LockPrefs;
import com.tvlocker.configuration.Service.LockOverlayManager;
import com.tvlocker.configuration.Service.TvGuardAccessibilityService;
import com.tvlocker.configuration.Utils.LocationHelper;

public class BootReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null || intent.getAction() == null) return;

        if (Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())
                || "android.intent.action.QUICKBOOT_POWERON".equals(intent.getAction())) {

            if (LockPrefs.isLocked(context)) {
                Intent broadcast = new Intent(TvGuardAccessibilityService.ACTION_LOCK_STATE_CHANGED);
                broadcast.setPackage(context.getPackageName());
                context.sendBroadcast(broadcast);

                // Fallback in case AccessibilityService takes a few seconds to bind after boot
                LockOverlayManager.show(context, false);
            }

            if (LockPrefs.isActivated(context)) {
                PendingResult pendingResult = goAsync();
                LocationHelper.reportLocationAsync(context, pendingResult::finish);
            }
        }
    }
}
package com.tvlocker.configuration.Receiver;

import android.app.admin.DeviceAdminReceiver;
import android.content.Context;
import android.content.Intent;

import androidx.annotation.NonNull;

public class TvAdminReceiver extends DeviceAdminReceiver {

    @Override
    public CharSequence onDisableRequested(@NonNull Context context, @NonNull Intent intent) {
        return "This TV is under EMI protection. Deactivating administrator access is not allowed.";
    }
}
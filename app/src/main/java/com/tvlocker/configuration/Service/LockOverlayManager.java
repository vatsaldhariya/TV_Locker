package com.tvlocker.configuration.Service;

import android.content.Context;
import android.graphics.PixelFormat;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.WindowManager;
import android.widget.TextView;

import com.tvlocker.configuration.Data.LockPrefs;
import com.tvlocker.configuration.R;

public class LockOverlayManager {

    private static View lockView;
    private static WindowManager windowManager;
    private static final Handler mainHandler = new Handler(Looper.getMainLooper());

    public static void show(Context context, boolean useAccessibilityOverlay) {
        mainHandler.post(() -> {
            if (lockView != null) return;

            try {
                windowManager = (WindowManager) context.getSystemService(Context.WINDOW_SERVICE);
                if (windowManager == null) return;

                int overlayType;
                if (useAccessibilityOverlay && Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP_MR1) {
                    overlayType = WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY;
                } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    overlayType = WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY;
                } else {
                    overlayType = WindowManager.LayoutParams.TYPE_PHONE;
                }

                int flags = WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                        | WindowManager.LayoutParams.FLAG_FULLSCREEN
                        | WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
                        | WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD;

                WindowManager.LayoutParams params = new WindowManager.LayoutParams(
                        WindowManager.LayoutParams.MATCH_PARENT,
                        WindowManager.LayoutParams.MATCH_PARENT,
                        overlayType,
                        flags,
                        PixelFormat.TRANSLUCENT
                );

                lockView = LayoutInflater.from(context).inflate(R.layout.layout_tv_lock_screen, null);

                TextView tvSecureCode = lockView.findViewById(R.id.tvSecureCode);
                TextView tvSerial = lockView.findViewById(R.id.tvSerial);
                TextView tvSupport = lockView.findViewById(R.id.tvSupportPhone);

                tvSecureCode.setText("Secure Code : " + LockPrefs.getSecureCode(context));
                tvSerial.setText("Serial Number : " + LockPrefs.getSerial(context));
                tvSupport.setText("Contact Support : " + LockPrefs.getSupportPhone(context));

                windowManager.addView(lockView, params);
            } catch (Exception ignored) {
                lockView = null;
            }
        });
    }

    public static void hide() {
        mainHandler.post(() -> {
            if (lockView != null && windowManager != null) {
                try {
                    windowManager.removeViewImmediate(lockView);
                } catch (Exception ignored) {
                }
                lockView = null;
            }
        });
    }
}
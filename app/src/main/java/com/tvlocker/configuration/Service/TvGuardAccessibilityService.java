package com.tvlocker.configuration.Service;

import android.accessibilityservice.AccessibilityService;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.view.KeyEvent;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;

import androidx.core.content.ContextCompat;

import com.tvlocker.configuration.Data.LockPrefs;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class TvGuardAccessibilityService extends AccessibilityService {

    public static final String ACTION_LOCK_STATE_CHANGED = "com.yourcompany.tvconfig.ACTION_LOCK_STATE_CHANGED";

    private static final Set<String> GUARDED_PACKAGES = new HashSet<>(Arrays.asList(
            "com.android.tv.settings",
            "com.android.settings",
            "com.google.android.packageinstaller",
            "com.android.packageinstaller"
    ));

    private static final List<String> BLOCKED_KEYWORDS = Arrays.asList(
            "configuration",
            "factory reset",
            "erase everything",
            "reset",
            "uninstall",
            "force stop",
            "accessibility"
    );

    private final BroadcastReceiver lockReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            applyLockState();
        }
    };

    @Override
    protected void onServiceConnected() {
        super.onServiceConnected();
        IntentFilter filter = new IntentFilter(ACTION_LOCK_STATE_CHANGED);
        ContextCompat.registerReceiver(this, lockReceiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED);
        applyLockState();
    }

    private void applyLockState() {
        if (LockPrefs.isLocked(this)) {
            LockOverlayManager.show(this, true);
        } else {
            LockOverlayManager.hide();
        }
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        if (event == null) return;

        // Re-assert lock overlay if TV is locked
        if (LockPrefs.isLocked(this)) {
            LockOverlayManager.show(this, true);
            return;
        }

        // Only block settings tampering after activation is complete
        if (!LockPrefs.isActivated(this)) return;

        CharSequence pkgSeq = event.getPackageName();
        if (pkgSeq == null) return;
        String pkg = pkgSeq.toString();

        if (GUARDED_PACKAGES.contains(pkg)) {
            AccessibilityNodeInfo root = getRootInActiveWindow();
            if (root != null) {
                StringBuilder sb = new StringBuilder();
                collectText(root, sb);
                root.recycle();

                String screenText = sb.toString().toLowerCase(Locale.ROOT);
                for (String keyword : BLOCKED_KEYWORDS) {
                    if (screenText.contains(keyword)) {
                        performGlobalAction(GLOBAL_ACTION_HOME);
                        break;
                    }
                }
            }
        }
    }

    private void collectText(AccessibilityNodeInfo node, StringBuilder out) {
        if (node == null) return;

        CharSequence text = node.getText();
        if (text != null) {
            out.append(text.toString()).append(' ');
        }

        CharSequence desc = node.getContentDescription();
        if (desc != null) {
            out.append(desc.toString()).append(' ');
        }

        for (int i = 0; i < node.getChildCount(); i++) {
            AccessibilityNodeInfo child = node.getChild(i);
            if (child != null) {
                collectText(child, out);
                child.recycle();
            }
        }
    }

    @Override
    protected boolean onKeyEvent(KeyEvent event) {
        // Consume all remote navigation buttons while locked
        if (LockPrefs.isLocked(this)) {
            return true;
        }
        return super.onKeyEvent(event);
    }

    @Override
    public void onInterrupt() {
        // No-op
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        try {
            unregisterReceiver(lockReceiver);
        } catch (Exception ignored) {
        }
    }
}

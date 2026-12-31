package com.tvlocker.configuration.Service;

import android.accessibilityservice.AccessibilityService;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Build;
import android.util.Log;
import android.view.KeyEvent;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;

import androidx.core.content.ContextCompat;

import com.tvlocker.configuration.Data.LockPrefs;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

public class TvGuardAccessibilityService extends AccessibilityService {

    private static final String TAG = "TV_GUARD";

    public static final String ACTION_LOCK_STATE_CHANGED = "com.tvlocker.configuration.ACTION_LOCK_STATE_CHANGED";
    public static final String ACTION_RELEASE_DEVICE = "com.tvlocker.configuration.ACTION_RELEASE_DEVICE";

    private static final Set<String> SETTINGS_PACKAGES = new HashSet<>(Arrays.asList(
            "com.android.tv.settings",
            "com.android.settings"
    ));

    private static final Set<String> INSTALLER_PACKAGES = new HashSet<>(Arrays.asList(
            "com.google.android.packageinstaller",
            "com.android.packageinstaller"
    ));

    private String currentActivityClass = "";
    private long lastBlockTimeMs = 0L;
    private int consecutiveBlocks = 0;

    private final BroadcastReceiver commandReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            if (intent == null || intent.getAction() == null) return;

            if (ACTION_RELEASE_DEVICE.equals(intent.getAction())) {
                LockOverlayManager.hide();
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                    disableSelf();
                }
            } else if (ACTION_LOCK_STATE_CHANGED.equals(intent.getAction())) {
                applyLockState();
            }
        }
    };

    @Override
    protected void onServiceConnected() {
        super.onServiceConnected();
        IntentFilter filter = new IntentFilter();
        filter.addAction(ACTION_LOCK_STATE_CHANGED);
        filter.addAction(ACTION_RELEASE_DEVICE);
        ContextCompat.registerReceiver(this, commandReceiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED);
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

        // 1. Keep lock screen active while TV is locked
        if (LockPrefs.isLocked(this)) {
            LockOverlayManager.show(this, true);
            return;
        }

        // 2. Allow full Settings access before activation or after RELEASE
        if (!LockPrefs.isActivated(this)) return;

        CharSequence pkgSeq = event.getPackageName();
        if (pkgSeq == null) return;
        String pkg = pkgSeq.toString();

        // Reset tracked class when user leaves Settings/Installer
        if (!SETTINGS_PACKAGES.contains(pkg) && !INSTALLER_PACKAGES.contains(pkg)) {
            currentActivityClass = "";
            consecutiveBlocks = 0;
            return;
        }

        // Track actual Activity transitions inside Settings
        if (event.getEventType() == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED
                && event.getClassName() != null) {
            String cls = event.getClassName().toString();
            if (cls.startsWith("com.android.tv.settings") || cls.startsWith("com.android.settings")) {
                currentActivityClass = cls.toLowerCase(Locale.ROOT);
                Log.d(TAG, "Settings Activity: " + currentActivityClass);
            }
        }

        AccessibilityNodeInfo root = getRootInActiveWindow();
        if (root == null) return;

        String focusedText = getFocusedNodeText(root).toLowerCase(Locale.ROOT);
        StringBuilder sb = new StringBuilder();
        collectText(root, sb);
        root.recycle();

        String screenText = sb.toString().toLowerCase(Locale.ROOT);

        // 3. Block PackageInstaller uninstall dialog for com.tvlocker.configuration.Configuration
        if (INSTALLER_PACKAGES.contains(pkg)) {
            if (screenText.contains("uninstall") && screenText.contains("configuration")) {
                blockCurrentScreen("Uninstall Dialog");
            }
            return;
        }

        // 4. Block ONLY Accessibility, App Info, and Factory Reset inside TV Settings
        if (isAccessibilityScreen(currentActivityClass, screenText, focusedText)) {
            blockCurrentScreen("Accessibility Settings");
        } else if (isAppInfoScreen(currentActivityClass, screenText)) {
            blockCurrentScreen("App Info Settings");
        } else if (isFactoryResetScreen(currentActivityClass, screenText, focusedText)) {
            blockCurrentScreen("Factory Reset Settings");
        }
    }

    private boolean isAccessibilityScreen(String activityClass, String screenText, String focusedText) {
        // Direct standalone Accessibility activity
        if (activityClass.contains("accessibility")) {
            return true;
        }

        // Check if parent System/Device Preferences menu is still visible (Two-Panel TV Settings)
        boolean isSystemParentMenuVisible = screenText.contains("date & time")
                || screenText.contains("language")
                || screenText.contains("keyboard");

        // Sub-options that only appear inside the Accessibility page
        boolean hasAccessibilityContent = (screenText.contains("captions") && screenText.contains("services"))
                || screenText.contains("talkback")
                || screenText.contains("high contrast text")
                || screenText.contains("accessibility shortcut")
                || screenText.contains("switch access");

        if (!hasAccessibilityContent) {
            return false;
        }

        // Single-panel TV: parent System items are gone, so user entered Accessibility
        if (!isSystemParentMenuVisible) {
            return true;
        }

        // Two-panel Google TV: allow scrolling past "Accessibility" on the left panel,
        // but block as soon as focus moves into the Accessibility panel options
        return focusedText.contains("captions")
                || focusedText.contains("talkback")
                || focusedText.contains("services")
                || focusedText.contains("configuration")
                || focusedText.contains("accessibility shortcut")
                || focusedText.contains("high contrast")
                || focusedText.contains("audio description")
                || focusedText.contains("text to speech")
                || focusedText.contains("switch access");
    }

    private boolean isAppInfoScreen(String activityClass, String screenText) {
        // Standalone App Info screen (e.g. long-press app tile -> App info)
        if (activityClass.contains("appmanagementactivity")
                || activityClass.contains("installedappdetails")
                || activityClass.contains("appinfo")) {
            return true;
        }

        // Two-panel / embedded App Info screen (never appears on main Settings or Apps list)
        boolean hasAppInfoActions = screenText.contains("force stop")
                && (screenText.contains("uninstall")
                || screenText.contains("clear data")
                || screenText.contains("clear cache")
                || screenText.contains("clear storage")
                || screenText.contains("open"));

        return hasAppInfoActions;
    }

    private boolean isFactoryResetScreen(String activityClass, String screenText, String focusedText) {
        // 1. Standalone activity fallback for older TV ROMs
        if (activityClass.contains("resetactivity")
                || activityClass.contains("masterclear")
                || activityClass.contains("factoryreset")) {
            return true;
        }

        // 2. Focus moved onto the actual Factory Reset / Erase button inside MainSettings
        if (focusedText.contains("factory reset")
                || focusedText.contains("factory data reset")
                || focusedText.contains("erase everything")
                || focusedText.contains("erase all data")) {
            return true;
        }

        // 3. Full-screen confirmation step (About menu is no longer visible)
        boolean isAboutParentVisible = screenText.contains("device name")
                || screenText.contains("legal information")
                || screenText.contains("android tv os version")
                || screenText.contains("kernel version");

        boolean hasEraseConfirmation = screenText.contains("erase everything")
                || screenText.contains("erase all data")
                || screenText.contains("this will erase all")
                || (screenText.contains("factory reset") && screenText.contains("cancel"));

        return hasEraseConfirmation && !isAboutParentVisible;
    }
    private void blockCurrentScreen(String reason) {
        long now = System.currentTimeMillis();
        if (now - lastBlockTimeMs < 400) return;

        if (now - lastBlockTimeMs < 1500) {
            consecutiveBlocks++;
        } else {
            consecutiveBlocks = 1;
        }
        lastBlockTimeMs = now;

        Log.d(TAG, "Blocked: " + reason + " (attempt " + consecutiveBlocks + ")");

        // Go back one screen so Settings stays usable; escalate to Home only if Back is stuck
        if (consecutiveBlocks >= 3) {
            performGlobalAction(GLOBAL_ACTION_HOME);
            consecutiveBlocks = 0;
        } else {
            performGlobalAction(GLOBAL_ACTION_BACK);
        }
    }

    private String getFocusedNodeText(AccessibilityNodeInfo root) {
        AccessibilityNodeInfo focused = root.findFocus(AccessibilityNodeInfo.FOCUS_INPUT);
        if (focused == null) return "";

        StringBuilder out = new StringBuilder();
        collectText(focused, out);
        if (focused != root) {
            focused.recycle();
        }
        return out.toString();
    }

    private void collectText(AccessibilityNodeInfo node, StringBuilder out) {
        if (node == null) return;

        CharSequence text = node.getText();
        if (text != null) out.append(text).append(' ');

        CharSequence desc = node.getContentDescription();
        if (desc != null) out.append(desc).append(' ');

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
            unregisterReceiver(commandReceiver);
        } catch (Exception ignored) {
        }
    }
}
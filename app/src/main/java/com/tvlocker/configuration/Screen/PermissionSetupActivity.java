package com.tvlocker.configuration.Screen;


import android.Manifest;
import android.content.ComponentName;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.text.TextUtils;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.tvlocker.configuration.Data.LockPrefs;
import com.tvlocker.configuration.R;
import com.tvlocker.configuration.Service.TvGuardAccessibilityService;

public class PermissionSetupActivity extends AppCompatActivity {

    private static final int REQ_LOCATION = 101;
    private static final int REQ_DEVICE_ADMIN = 102;

    private ImageView ivLocationStatus;
    private ImageView ivOverlayStatus;
    private ImageView ivAccessibilityStatus;
    private CheckBox cbTerms;
    private Button btnContinue;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // If already activated, skip setup UI
        if (LockPrefs.isActivated(this)) {
            finish();
            return;
        }

        setContentView(R.layout.activity_permission_setup);

        ivLocationStatus = findViewById(R.id.ivLocationStatus);
        ivOverlayStatus = findViewById(R.id.ivOverlayStatus);
        ivAccessibilityStatus = findViewById(R.id.ivAccessibilityStatus);
        cbTerms = findViewById(R.id.cbTerms);
        btnContinue = findViewById(R.id.btnContinue);

        findViewById(R.id.rowLocation).setOnClickListener(v -> requestLocationPermission());
        findViewById(R.id.rowOverlay).setOnClickListener(v -> openOverlaySettings());
        findViewById(R.id.rowAccessibility).setOnClickListener(v -> openAccessibilitySettings());

        cbTerms.setOnCheckedChangeListener((buttonView, isChecked) -> updateContinueState());

        btnContinue.setOnClickListener(v -> {
            if (isAllPermissionsGranted() && cbTerms.isChecked()) {
                startActivity(new Intent(this, ActivationActivity.class));
                finish();
            } else {
                Toast.makeText(this, "Grant all permissions and accept terms first", Toast.LENGTH_SHORT).show();
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshPermissionIndicators();
    }

    private void refreshPermissionIndicators() {
        ivLocationStatus.setImageResource(hasLocationPermission() ? R.drawable.ic_check_green : R.drawable.ic_pending_gray);
        ivOverlayStatus.setImageResource(hasOverlayPermission() ? R.drawable.ic_check_green : R.drawable.ic_pending_gray);
        ivAccessibilityStatus.setImageResource(isAccessibilityEnabled() ? R.drawable.ic_check_green : R.drawable.ic_pending_gray);
        updateContinueState();
    }

    private void updateContinueState() {
        btnContinue.setEnabled(isAllPermissionsGranted() && cbTerms.isChecked());
    }

    private boolean isAllPermissionsGranted() {
        return hasLocationPermission() && hasOverlayPermission() && isAccessibilityEnabled();
    }

    private boolean hasLocationPermission() {
        return ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
    }

    private boolean hasOverlayPermission() {
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.M || Settings.canDrawOverlays(this);
    }

    private boolean isAccessibilityEnabled() {
        ComponentName expected = new ComponentName(this, TvGuardAccessibilityService.class);
        String enabledServices = Settings.Secure.getString(
                getContentResolver(),
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        );
        if (TextUtils.isEmpty(enabledServices)) return false;

        TextUtils.SimpleStringSplitter splitter = new TextUtils.SimpleStringSplitter(':');
        splitter.setString(enabledServices);
        while (splitter.hasNext()) {
            ComponentName enabled = ComponentName.unflattenFromString(splitter.next());
            if (enabled != null && enabled.equals(expected)) {
                return true;
            }
        }
        return false;
    }

    private void requestLocationPermission() {
        ActivityCompat.requestPermissions(
                this,
                new String[]{
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                },
                REQ_LOCATION
        );
    }

    private void openOverlaySettings() {
        try {
            Intent intent = new Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:" + getPackageName())
            );
            startActivity(intent);
        } catch (Exception e) {
            // Fallback for Android TV builds without direct overlay settings screen
            Intent fallback = new Intent(
                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.parse("package:" + getPackageName())
            );
            startActivity(fallback);
        }
    }

    private void openAccessibilitySettings() {
        try {
            startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS));
        } catch (Exception e) {
            startActivity(new Intent(Settings.ACTION_SETTINGS));
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQ_LOCATION) {
            refreshPermissionIndicators();
        }
    }

    private boolean isDeviceAdminSupported() {
        Intent intent = new Intent(android.app.admin.DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN);
        return intent.resolveActivity(getPackageManager()) != null;
    }

    private boolean isDeviceAdminActive() {
        if (!isDeviceAdminSupported()) {
            return true; // Skip gracefully on TV ROMs without Device Admin UI
        }
        android.app.admin.DevicePolicyManager dpm =
                (android.app.admin.DevicePolicyManager) getSystemService(DEVICE_POLICY_SERVICE);
        ComponentName admin = new ComponentName(this, com.tvlocker.configuration.Receiver.TvAdminReceiver.class);
        return dpm != null && dpm.isAdminActive(admin);
    }

    private void requestDeviceAdmin() {
        if (!isDeviceAdminSupported()) {
            Toast.makeText(this, "Device Admin not supported on this TV", Toast.LENGTH_SHORT).show();
            return;
        }
        ComponentName admin = new ComponentName(this, com.tvlocker.configuration.Receiver.TvAdminReceiver.class);
        Intent intent = new Intent(android.app.admin.DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN);
        intent.putExtra(android.app.admin.DevicePolicyManager.EXTRA_DEVICE_ADMIN, admin);
        intent.putExtra(
                android.app.admin.DevicePolicyManager.EXTRA_ADD_EXPLANATION,
                "Required to prevent unauthorized uninstallation during the EMI period."
        );
        try {
            startActivityForResult(intent, REQ_DEVICE_ADMIN);
        } catch (Exception e) {
            Toast.makeText(this, "Unable to open Device Admin settings", Toast.LENGTH_SHORT).show();
        }
    }
}
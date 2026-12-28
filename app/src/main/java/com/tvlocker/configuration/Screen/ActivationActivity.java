package com.tvlocker.configuration.Screen;

import android.content.ComponentName;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.provider.Settings;
import android.text.TextUtils;
import android.util.Log;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.messaging.FirebaseMessaging;
import com.tvlocker.configuration.R;
import com.tvlocker.configuration.Data.LockPrefs;

import org.json.JSONObject;

import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Scanner;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ActivationActivity extends AppCompatActivity {

    private static final String TAG = "TV_ACTIVATE";

    // Keep true while testing without a live backend server.
    // Set to false once ACTIVATE_API_URL points to your real backend.
    private static final boolean LOCAL_TEST_MODE = true;
    private static final String ACTIVATE_API_URL = "https://your-backend-domain.com/api/tv/activate";

    private EditText etSerialNumber;
    private Button btnActivate;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_activation);

        etSerialNumber = findViewById(R.id.etSerialNumber);
        btnActivate = findViewById(R.id.btnActivate);

        btnActivate.setOnClickListener(v -> startActivation());
    }

    private void startActivation() {
        String serial = etSerialNumber.getText().toString().trim();
        if (TextUtils.isEmpty(serial)) {
            Toast.makeText(this, "Enter TV Serial Number", Toast.LENGTH_SHORT).show();
            return;
        }

        btnActivate.setEnabled(false);

        FirebaseMessaging.getInstance().getToken().addOnCompleteListener(task -> {
            if (!task.isSuccessful() || task.getResult() == null) {
                Log.e(TAG, "FCM token fetch failed", task.getException());
                btnActivate.setEnabled(true);
                Toast.makeText(this, "FCM token failed. Check Play Services & internet.", Toast.LENGTH_LONG).show();
                return;
            }

            String fcmToken = task.getResult();
            String androidId = Settings.Secure.getString(getContentResolver(), Settings.Secure.ANDROID_ID);
            Log.d(TAG, "FCM_TOKEN=" + fcmToken);

            if (LOCAL_TEST_MODE) {
                // Local activation so you can test LOCK/UNLOCK immediately via Firebase
                LockPrefs.saveActivation(this, serial, "TEST-CODE-1234", "+91-9999999999");
                Toast.makeText(this, "Activated (Test Mode). Check Logcat for FCM_TOKEN.", Toast.LENGTH_LONG).show();
                finishAffinity();
            } else {
                sendActivationRequest(serial, fcmToken, androidId);
            }
        });
    }

    private void sendActivationRequest(String serial, String fcmToken, String androidId) {
        executor.execute(() -> {
            HttpURLConnection conn = null;
            try {
                URL url = new URL(ACTIVATE_API_URL);
                conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("POST");
                conn.setRequestProperty("Content-Type", "application/json");
                conn.setConnectTimeout(15000);
                conn.setReadTimeout(15000);
                conn.setDoOutput(true);

                JSONObject payload = new JSONObject();
                payload.put("serial_number", serial);
                payload.put("fcm_token", fcmToken);
                payload.put("android_id", androidId);

                try (OutputStream os = conn.getOutputStream()) {
                    os.write(payload.toString().getBytes(StandardCharsets.UTF_8));
                }

                int code = conn.getResponseCode();
                if (code == HttpURLConnection.HTTP_OK) {
                    Scanner scanner = new Scanner(conn.getInputStream(), "UTF-8").useDelimiter("\\A");
                    String responseBody = scanner.hasNext() ? scanner.next() : "{}";
                    JSONObject json = new JSONObject(responseBody);

                    String secureCode = json.optString("secure_code", "N/A");
                    String supportPhone = json.optString("retailer_phone", "");

                    LockPrefs.saveActivation(this, serial, secureCode, supportPhone);

                    runOnUiThread(() -> {
                        Toast.makeText(this, "TV Activated Successfully", Toast.LENGTH_LONG).show();
                        hideLauncherIcon();
                        finishAffinity();
                    });
                } else {
                    Log.e(TAG, "Activation API failed with HTTP " + code);
                    runOnUiThread(() -> {
                        btnActivate.setEnabled(true);
                        Toast.makeText(this, "Invalid Serial Number (HTTP " + code + ")", Toast.LENGTH_LONG).show();
                    });
                }
            } catch (Exception e) {
                Log.e(TAG, "Activation request exception", e);
                runOnUiThread(() -> {
                    btnActivate.setEnabled(true);
                    Toast.makeText(this, "Activation error: " + e.getMessage(), Toast.LENGTH_LONG).show();
                });
            } finally {
                if (conn != null) conn.disconnect();
            }
        });
    }

    private void hideLauncherIcon() {
        ComponentName alias = new ComponentName(this, "com.tvlocker.configuration.LauncherAlias");
        getPackageManager().setComponentEnabledSetting(
                alias,
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                PackageManager.DONT_KILL_APP
        );
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executor.shutdownNow();
    }
}
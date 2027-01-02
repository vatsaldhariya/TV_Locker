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

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.messaging.FirebaseMessaging;
import com.tvlocker.configuration.Api.RetrofitClient;
import com.tvlocker.configuration.Data.LockPrefs;
import com.tvlocker.configuration.Model.ActivateRequest;
import com.tvlocker.configuration.Model.ActivateResponse;
import com.tvlocker.configuration.R;
import com.tvlocker.configuration.Utils.LocationHelper;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class ActivationActivity extends AppCompatActivity {

    private static final String TAG = "TV_ACTIVATE";
    private static final boolean LOCAL_TEST_MODE = false;

    private EditText etSerialNumber;
    private Button btnActivate;
    private Call<ActivateResponse> activeCall;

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
                Toast.makeText(this, "FCM token failed. Check internet connection.", Toast.LENGTH_LONG).show();
                return;
            }

            String fcmToken = task.getResult();
            String androidId = Settings.Secure.getString(getContentResolver(), Settings.Secure.ANDROID_ID);
            Log.d(TAG, "FCM_TOKEN=" + fcmToken);

            if (LOCAL_TEST_MODE) {
                LockPrefs.saveActivation(this, serial, "TEST-CODE-1234", "+91-9999999999");
                Toast.makeText(this, "Activated (Test Mode)", Toast.LENGTH_LONG).show();
                finishAffinity();
            } else {
                sendActivationRequest(serial, fcmToken, androidId);
            }
        });
    }

    private void sendActivationRequest(String serial, String fcmToken, String androidId) {
        ActivateRequest request = new ActivateRequest(serial, fcmToken, androidId);
        activeCall = RetrofitClient.getApiService().activateDevice(request);

        activeCall.enqueue(new Callback<ActivateResponse>() {
            @Override
            public void onResponse(@NonNull Call<ActivateResponse> call, @NonNull Response<ActivateResponse> response) {
                if (response.isSuccessful() && response.body() != null) {
                    ActivateResponse body = response.body();

                    LockPrefs.saveActivation(
                            ActivationActivity.this,
                            serial,
                            body.getSecureCode(),
                            body.getRetailerPhone()
                    );

                    // Report initial baseline TV location in background
                    LocationHelper.reportLocationAsync(getApplicationContext(), null);

                    Toast.makeText(ActivationActivity.this, "TV Activated Successfully", Toast.LENGTH_LONG).show();
                    hideLauncherIcon();
                    finishAffinity();
                } else {
                    btnActivate.setEnabled(true);
                    Log.e(TAG, "Activation failed: HTTP " + response.code());
                    Toast.makeText(
                            ActivationActivity.this,
                            "Invalid Serial Number (HTTP " + response.code() + ")",
                            Toast.LENGTH_LONG
                    ).show();
                }
            }

            @Override
            public void onFailure(@NonNull Call<ActivateResponse> call, @NonNull Throwable t) {
                if (call.isCanceled()) return;
                btnActivate.setEnabled(true);
                Log.e(TAG, "Activation network error", t);
                Toast.makeText(
                        ActivationActivity.this,
                        "Network error: " + t.getMessage(),
                        Toast.LENGTH_LONG
                ).show();
            }
        });
    }

    private void hideLauncherIcon() {
        try {
            ComponentName alias = new ComponentName(this, "com.tvlocker.configuration.LauncherAlias");
            getPackageManager().setComponentEnabledSetting(
                    alias,
                    PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                    PackageManager.DONT_KILL_APP
            );
        } catch (Exception e) {
            Log.w(TAG, "LauncherAlias not present: " + e.getMessage());
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (activeCall != null) {
            activeCall.cancel();
        }
    }
}
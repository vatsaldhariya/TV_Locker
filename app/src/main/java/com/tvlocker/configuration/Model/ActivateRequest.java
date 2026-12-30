package com.tvlocker.configuration.Model;

import com.google.gson.annotations.SerializedName;

public class ActivateRequest {

    @SerializedName("serial_number")
    private final String serialNumber;

    @SerializedName("fcm_token")
    private final String fcmToken;

    @SerializedName("android_id")
    private final String androidId;

    public ActivateRequest(String serialNumber, String fcmToken, String androidId) {
        this.serialNumber = serialNumber;
        this.fcmToken = fcmToken;
        this.androidId = androidId;
    }

    public String getSerialNumber() {
        return serialNumber;
    }

    public String getFcmToken() {
        return fcmToken;
    }

    public String getAndroidId() {
        return androidId;
    }
}
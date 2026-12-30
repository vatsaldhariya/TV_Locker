package com.tvlocker.configuration.Model;

import com.google.gson.annotations.SerializedName;

public class TokenUpdateRequest {

    @SerializedName("serial_number")
    private final String serialNumber;

    @SerializedName("fcm_token")
    private final String fcmToken;

    public TokenUpdateRequest(String serialNumber, String fcmToken) {
        this.serialNumber = serialNumber;
        this.fcmToken = fcmToken;
    }

    public String getSerialNumber() {
        return serialNumber;
    }

    public String getFcmToken() {
        return fcmToken;
    }
}
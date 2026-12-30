package com.tvlocker.configuration.Model;

import com.google.gson.annotations.SerializedName;

public class StatusResponse {

    @SerializedName("is_locked")
    private boolean locked;

    @SerializedName("is_released")
    private boolean released;

    @SerializedName("secure_code")
    private String secureCode;

    @SerializedName("retailer_phone")
    private String retailerPhone;

    public boolean isLocked() {
        return locked;
    }

    public boolean isReleased() {
        return released;
    }

    public String getSecureCode() {
        return secureCode;
    }

    public String getRetailerPhone() {
        return retailerPhone;
    }
}
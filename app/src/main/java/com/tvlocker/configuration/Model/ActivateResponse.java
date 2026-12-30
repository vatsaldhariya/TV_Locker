package com.tvlocker.configuration.Model;

import com.google.gson.annotations.SerializedName;

public class ActivateResponse {

    @SerializedName("success")
    private boolean success;

    @SerializedName("message")
    private String message;

    @SerializedName("secure_code")
    private String secureCode;

    @SerializedName("retailer_phone")
    private String retailerPhone;

    @SerializedName("customer_name")
    private String customerName;

    public boolean isSuccess() {
        return success;
    }

    public String getMessage() {
        return message;
    }

    public String getSecureCode() {
        return secureCode != null ? secureCode : "N/A";
    }

    public String getRetailerPhone() {
        return retailerPhone != null ? retailerPhone : "";
    }

    public String getCustomerName() {
        return customerName != null ? customerName : "";
    }
}
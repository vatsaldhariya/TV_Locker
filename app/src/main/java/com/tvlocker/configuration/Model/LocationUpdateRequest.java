package com.tvlocker.configuration.Model;

import com.google.gson.annotations.SerializedName;

public class LocationUpdateRequest {

    @SerializedName("serial_number")
    private final String serialNumber;

    @SerializedName("lat")
    private final double lat;

    @SerializedName("lng")
    private final double lng;

    @SerializedName("city")
    private final String city;

    @SerializedName("region")
    private final String region;

    @SerializedName("ip")
    private final String ip;

    @SerializedName("source")
    private final String source;

    @SerializedName("accuracy_meters")
    private final float accuracyMeters;

    @SerializedName("updated_at_ms")
    private final long updatedAtMs;

    public LocationUpdateRequest(
            String serialNumber,
            double lat,
            double lng,
            String city,
            String region,
            String ip,
            String source,
            float accuracyMeters,
            long updatedAtMs
    ) {
        this.serialNumber = serialNumber;
        this.lat = lat;
        this.lng = lng;
        this.city = city;
        this.region = region;
        this.ip = ip;
        this.source = source;
        this.accuracyMeters = accuracyMeters;
        this.updatedAtMs = updatedAtMs;
    }
}
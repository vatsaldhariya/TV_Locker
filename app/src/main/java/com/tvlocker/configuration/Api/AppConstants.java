package com.tvlocker.configuration.Api;

public final class AppConstants {

    private AppConstants() {
        // Prevent instantiation
    }

    // Set to false in production builds to disable HTTP body logs
    public static final boolean IS_DEBUG_LOGGING = true;

    // Must end with a trailing slash '/'
    public static final String BASE_URL = "https://api-vkvh6r3eea-uc.a.run.app/";

    // API Endpoints
    public static final String ENDPOINT_ACTIVATE = "api/tv/activate";
    public static final String ENDPOINT_STATUS = "api/tv/status";
    public static final String ENDPOINT_UPDATE_TOKEN = "api/tv/update-token";

    // Network Timeouts (Seconds)
    public static final long CONNECT_TIMEOUT_SEC = 20L;
    public static final long READ_TIMEOUT_SEC = 20L;
    public static final long WRITE_TIMEOUT_SEC = 20L;

    // Headers
    public static final String HEADER_ACCEPT = "Accept";
    public static final String HEADER_CONTENT_TYPE = "Content-Type";
    public static final String MEDIA_TYPE_JSON = "application/json";
}
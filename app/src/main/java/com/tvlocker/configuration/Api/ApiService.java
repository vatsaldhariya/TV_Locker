package com.tvlocker.configuration.Api;

import com.tvlocker.configuration.Api.AppConstants;
import com.tvlocker.configuration.Model.ActivateRequest;
import com.tvlocker.configuration.Model.ActivateResponse;
import com.tvlocker.configuration.Model.BaseResponse;
import com.tvlocker.configuration.Model.LocationUpdateRequest;
import com.tvlocker.configuration.Model.StatusResponse;
import com.tvlocker.configuration.Model.TokenUpdateRequest;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.POST;
import retrofit2.http.Query;

public interface ApiService {

    @POST(AppConstants.ENDPOINT_ACTIVATE)
    Call<ActivateResponse> activateDevice(@Body ActivateRequest request);

    @POST(AppConstants.ENDPOINT_UPDATE_TOKEN)
    Call<BaseResponse> updateFcmToken(@Body TokenUpdateRequest request);

    @POST("tv/update-location")
    Call<BaseResponse> updateLocation(@Body LocationUpdateRequest request);
}
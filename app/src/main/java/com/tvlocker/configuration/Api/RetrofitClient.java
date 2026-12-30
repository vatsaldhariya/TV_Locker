package com.tvlocker.configuration.Api;

import com.tvlocker.configuration.Api.AppConstants;

import java.util.concurrent.TimeUnit;

import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.logging.HttpLoggingInterceptor;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

public final class RetrofitClient {

    private static volatile Retrofit retrofit;
    private static volatile ApiService apiService;

    private RetrofitClient() {
        // Singleton
    }

    public static Retrofit getInstance() {
        if (retrofit == null) {
            synchronized (RetrofitClient.class) {
                if (retrofit == null) {
                    retrofit = new Retrofit.Builder()
                            .baseUrl(AppConstants.BASE_URL)
                            .client(buildOkHttpClient())
                            .addConverterFactory(GsonConverterFactory.create())
                            .build();
                }
            }
        }
        return retrofit;
    }

    public static ApiService getApiService() {
        if (apiService == null) {
            synchronized (RetrofitClient.class) {
                if (apiService == null) {
                    apiService = getInstance().create(ApiService.class);
                }
            }
        }
        return apiService;
    }

    private static OkHttpClient buildOkHttpClient() {
        HttpLoggingInterceptor loggingInterceptor = new HttpLoggingInterceptor();
        loggingInterceptor.setLevel(
                AppConstants.IS_DEBUG_LOGGING
                        ? HttpLoggingInterceptor.Level.BODY
                        : HttpLoggingInterceptor.Level.NONE
        );

        return new OkHttpClient.Builder()
                .connectTimeout(AppConstants.CONNECT_TIMEOUT_SEC, TimeUnit.SECONDS)
                .readTimeout(AppConstants.READ_TIMEOUT_SEC, TimeUnit.SECONDS)
                .writeTimeout(AppConstants.WRITE_TIMEOUT_SEC, TimeUnit.SECONDS)
                .addInterceptor(chain -> {
                    Request original = chain.request();
                    Request request = original.newBuilder()
                            .header(AppConstants.HEADER_ACCEPT, AppConstants.MEDIA_TYPE_JSON)
                            .header(AppConstants.HEADER_CONTENT_TYPE, AppConstants.MEDIA_TYPE_JSON)
                            .method(original.method(), original.body())
                            .build();
                    return chain.proceed(request);
                })
                .addInterceptor(loggingInterceptor)
                .build();
    }
}
package ru.mirea.petgo.android.network;

import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.http.GET;

public interface HealthApi {

    @GET("/actuator/health")
    Call<ResponseBody> checkHealth();
}

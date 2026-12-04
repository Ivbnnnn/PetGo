package ru.mirea.petgo.android.network;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.POST;

public interface AuthApi {

    @POST("auth/refresh")
    Call<RefreshTokenResponse> refresh(
            @Body RefreshTokenRequest request
    );
}

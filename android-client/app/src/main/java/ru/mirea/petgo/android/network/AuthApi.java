package ru.mirea.petgo.android.network;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.POST;

public interface AuthApi {
    record Login(String email, String password, String clientType) {
        @Override
        public String toString() {
            return "Login[credentials redacted]";
        }
    }

    @POST("auth/login")
    Call<RefreshTokenResponse> login(@Body Login request);

    @POST("auth/refresh")
    Call<RefreshTokenResponse> refresh(@Body RefreshTokenRequest request);

    record ChangePassword(String currentPassword, String newPassword) {
        @Override
        public String toString() {
            return "ChangePassword[credentials redacted]";
        }
    }

    @POST("auth/change-password")
    Call<Void> changePassword(@Body ChangePassword request);

    @POST("auth/logout")
    Call<Void> logout(@Body RefreshTokenRequest request);
}

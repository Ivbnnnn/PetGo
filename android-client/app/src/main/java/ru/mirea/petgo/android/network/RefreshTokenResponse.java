package ru.mirea.petgo.android.network;

public class RefreshTokenResponse {

    private String accessToken;
    private String accessExpiresAt;
    private String refreshToken;
    private String refreshExpiresAt;

    public String getAccessToken() {
        return accessToken;
    }

    public String getAccessExpiresAt() {
        return accessExpiresAt;
    }

    public String getRefreshToken() {
        return refreshToken;
    }

    public String getRefreshExpiresAt() {
        return refreshExpiresAt;
    }
}

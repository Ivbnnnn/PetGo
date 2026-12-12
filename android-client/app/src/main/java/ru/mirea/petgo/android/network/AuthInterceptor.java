package ru.mirea.petgo.android.network;

import java.io.IOException;

import okhttp3.Interceptor;
import okhttp3.Request;
import okhttp3.Response;

import ru.mirea.petgo.android.session.SessionManager;

public class AuthInterceptor implements Interceptor {

    private final SessionManager sessionManager;

    public AuthInterceptor(SessionManager sessionManager) {
        this.sessionManager = sessionManager;
    }

    @Override
    public Response intercept(Chain chain)
            throws IOException {

        Request original = chain.request();

        String path = original.url().encodedPath();
        if (path.endsWith("/auth/login") || path.endsWith("/auth/refresh")
                || path.endsWith("/auth/logout")) {
            return chain.proceed(original);
        }

        String token = sessionManager.getAccessToken();

        if (token == null || token.trim().isEmpty()) {
            return chain.proceed(original);
        }

        Request authorized = original.newBuilder()
                .header("Authorization", "Bearer " + token)
                .build();

        return chain.proceed(authorized);
    }
}

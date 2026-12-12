package ru.mirea.petgo.android.network;

import java.io.IOException;

import okhttp3.Authenticator;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.Route;

import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

import ru.mirea.petgo.android.BuildConfig;
import ru.mirea.petgo.android.session.SessionManager;

public final class TokenAuthenticator
        implements Authenticator {

    private final SessionManager session;
    private final AuthApi authApi;

    // Общая блокировка для одновременных HTTP 401.
    private final Object refreshLock = new Object();

    public TokenAuthenticator(SessionManager session) {
        this.session = session;

        // Отдельный клиент без Authenticator.
        // Иначе refresh-запрос мог бы вызвать
        // рекурсивное обновление токена.
        OkHttpClient refreshClient =
                new OkHttpClient.Builder()
                        .addInterceptor(
                                new CorrelationIdInterceptor()
                        )
                        .build();

        Retrofit refreshRetrofit =
                new Retrofit.Builder()
                        .baseUrl(BuildConfig.BASE_URL)
                        .client(refreshClient)
                        .addConverterFactory(
                                GsonConverterFactory.create()
                        )
                        .build();

        authApi = refreshRetrofit.create(AuthApi.class);
    }

    @Override
    public Request authenticate(
            Route route,
            Response response
    ) throws IOException {

        String path = response.request()
                .url()
                .encodedPath();

        // Неверный текущий пароль тоже даёт 401, но без Bearer challenge.
        if (path.endsWith("/auth/login") || path.endsWith("/auth/refresh")
                || path.endsWith("/auth/logout")
                || (path.endsWith("/auth/change-password")
                    && response.header("WWW-Authenticate") == null)) {
            return null;
        }

        // Не повторяем запрос больше одного раза.
        if (responseCount(response) >= 2) {
            return null;
        }

        synchronized (refreshLock) {

            String currentToken =
                    session.getAccessToken();

            String failedAuthorization =
                    response.request()
                            .header("Authorization");

            // Если другой запрос уже обновил JWT,
            // повторно обращаться к refresh не нужно.
            if (currentToken != null
                    && !currentToken.trim().isEmpty()) {

                String currentAuthorization =
                        "Bearer " + currentToken;

                if (!currentAuthorization.equals(
                        failedAuthorization
                )) {
                    return response.request()
                            .newBuilder()
                            .header(
                                    "Authorization",
                                    currentAuthorization
                            )
                            .build();
                }
            }

            String refreshToken =
                    session.getRefreshToken();

            if (refreshToken == null
                    || refreshToken.trim().isEmpty()) {

                session.clearSession();
                return null;
            }

            retrofit2.Response<RefreshTokenResponse>
                    refreshResponse;

            try {
                refreshResponse = authApi.refresh(
                        new RefreshTokenRequest(
                                refreshToken
                        )
                ).execute();

            } catch (IOException error) {
                // При сетевой ошибке не удаляем сессию:
                // сервер может быть временно недоступен.
                return null;
            }

            synchronized (session) {
                // За время запроса пользователь мог выйти или сменить аккаунт.
                if (!refreshToken.equals(session.getRefreshToken())) {
                    return null;
                }
                return retryWithTokens(response, refreshResponse);
            }
        }
    }

    private Request retryWithTokens(Response response,
                                    retrofit2.Response<RefreshTokenResponse> refreshResponse)
            throws IOException {
        if (!refreshResponse.isSuccessful()) {

            int status = refreshResponse.code();

            if (status == 400 || status == 401
                    || status == 403) {
                session.clearSession();
            }

            return null;
        }

        RefreshTokenResponse tokens =
                refreshResponse.body();

        if (tokens == null
                || tokens.getAccessToken() == null
                || tokens.getAccessToken().trim().isEmpty()
                || tokens.getRefreshToken() == null
                || tokens.getRefreshToken().trim().isEmpty()) {

            session.clearSession();
            return null;
        }

        try {
            // ВАЖНО:
            // Backend меняет refresh-токен.
            // Сначала сохраняем новый refresh,
            // затем обновляем access в памяти.
            session.setRefreshToken(
                    tokens.getRefreshToken()
            );

            session.setAccessToken(
                    tokens.getAccessToken()
            );

        } catch (RuntimeException error) {
            session.clearSession();

            throw new IOException(
                    "Не удалось сохранить новую сессию",
                    error
            );
        }

        // Повторяем исходный запрос
        // уже с новым access-токеном.
        return response.request()
                .newBuilder()
                .header(
                        "Authorization",
                        "Bearer " + tokens.getAccessToken()
                )
                .build();
    }

    private int responseCount(Response response) {

        int count = 1;

        while (response.priorResponse() != null) {
            count++;
            response = response.priorResponse();
        }

        return count;
    }
}

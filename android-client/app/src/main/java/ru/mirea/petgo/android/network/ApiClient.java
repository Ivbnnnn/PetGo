package ru.mirea.petgo.android.network;

import java.util.concurrent.TimeUnit;

import okhttp3.OkHttpClient;

import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

import ru.mirea.petgo.android.BuildConfig;
import ru.mirea.petgo.android.session.SessionManager;

public final class ApiClient {

    private static volatile Retrofit retrofit;

    private ApiClient() {
    }

    public static Retrofit getRetrofit() {

        if (retrofit == null) {

            synchronized (ApiClient.class) {

                if (retrofit == null) {

                    SessionManager session =
                            SessionManager.getInstance();

                    OkHttpClient client =
                            new OkHttpClient.Builder()

                                    .connectTimeout(
                                            15, TimeUnit.SECONDS
                                    )

                                    .readTimeout(
                                            30, TimeUnit.SECONDS
                                    )

                                    .writeTimeout(
                                            30, TimeUnit.SECONDS
                                    )

                                    .addInterceptor(
                                            new CorrelationIdInterceptor()
                                    )

                                    .addInterceptor(
                                            new AuthInterceptor(session)
                                    )

                                    .authenticator(
                                            new TokenAuthenticator(session)
                                    )

                                    .build();

                    retrofit = new Retrofit.Builder()
                            .baseUrl(BuildConfig.BASE_URL)
                            .client(client)
                            .addConverterFactory(
                                    GsonConverterFactory.create()
                            )
                            .build();
                }
            }
        }

        return retrofit;
    }

    public static <T> T create(Class<T> service) {
        return getRetrofit().create(service);
    }
}

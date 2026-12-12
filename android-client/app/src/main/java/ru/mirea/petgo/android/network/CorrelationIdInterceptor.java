package ru.mirea.petgo.android.network;

import java.io.IOException;
import java.util.UUID;

import okhttp3.Interceptor;
import okhttp3.Request;
import okhttp3.Response;

public class CorrelationIdInterceptor implements Interceptor {

    @Override
    public Response intercept(Chain chain)
            throws IOException {

        Request original = chain.request();

        String correlationId =
                original.header("X-Correlation-ID");

        if (correlationId == null || correlationId.trim().isEmpty()) {
            correlationId = UUID.randomUUID().toString();
        }

        Request request = original.newBuilder()
                .header("X-Correlation-ID", correlationId)
                .build();

        return chain.proceed(request);
    }
}

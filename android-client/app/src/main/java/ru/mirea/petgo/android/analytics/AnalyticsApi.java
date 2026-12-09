package ru.mirea.petgo.android.analytics;

import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.Query;

public interface AnalyticsApi {

    @GET("analytics/summary")
    Call<AnalyticsSummary> summary(
            @Query("from") String from,
            @Query("to") String to);
}
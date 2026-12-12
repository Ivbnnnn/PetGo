package ru.mirea.petgo.android.walkrequest;

import java.math.BigDecimal;
import java.util.Map;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.DELETE;
import retrofit2.http.GET;
import retrofit2.http.POST;
import retrofit2.http.PUT;
import retrofit2.http.Path;
import retrofit2.http.QueryMap;

public interface WalkRequestApi {
    record Create(String petId, String ownerId, String walkerId, String scheduledAt,
                  int durationMinutes, String address, String description, BigDecimal price) {}

    record Update(Long version, String walkerId, String scheduledAt, int durationMinutes,
                  String address, String description, BigDecimal price) {}

    @GET("walk-requests")
    Call<WalkPage<WalkRequestDto>> list(@QueryMap Map<String, String> query);

    @GET("walk-requests/{id}")
    Call<WalkRequestDto> get(@Path("id") String id);

    @POST("walk-requests")
    Call<WalkRequestDto> create(@Body Create data);

    @PUT("walk-requests/{id}")
    Call<WalkRequestDto> update(@Path("id") String id, @Body Update data);

    @POST("walk-requests/{id}/start")
    Call<WalkRequestDto> start(@Path("id") String id);

    @POST("walk-requests/{id}/complete")
    Call<WalkRequestDto> complete(@Path("id") String id);

    @POST("walk-requests/{id}/cancel")
    Call<WalkRequestDto> cancel(@Path("id") String id);

    @DELETE("walk-requests/{id}")
    Call<Void> archive(@Path("id") String id);

    @POST("walk-requests/{id}/restore")
    Call<Void> restore(@Path("id") String id);

    @DELETE("walk-requests/{id}/permanent")
    Call<Void> permanentDelete(@Path("id") String id);
}

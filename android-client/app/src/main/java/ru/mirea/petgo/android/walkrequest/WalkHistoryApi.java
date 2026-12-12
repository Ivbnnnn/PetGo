package ru.mirea.petgo.android.walkrequest;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.POST;
import retrofit2.http.PUT;
import retrofit2.http.Path;
import retrofit2.http.Query;

public interface WalkHistoryApi {
    record Write(int actualDuration, String route, String ownerReview, String walkerReview,
                 Integer rating) {}

    @GET("walk-history")
    Call<WalkPage<WalkHistoryDto>> list(@Query("page") int page, @Query("size") int size);

    @GET("walk-requests/{id}/history")
    Call<WalkHistoryDto> forRequest(@Path("id") String id);

    @POST("walk-requests/{id}/history")
    Call<WalkHistoryDto> saveForRequest(@Path("id") String id, @Body Write data);

    @PUT("walk-history/{id}")
    Call<WalkHistoryDto> update(@Path("id") String id, @Body Write data);
}

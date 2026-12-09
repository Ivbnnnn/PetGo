package ru.mirea.petgo.android.bulk;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.POST;

public interface BulkApi {

    @POST("walk-requests/bulk")
    Call<BulkResponse> execute(@Body BulkRequest request);
}
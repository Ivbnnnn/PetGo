package ru.mirea.petgo.android.csv;

import java.util.Map;

import okhttp3.MultipartBody;
import okhttp3.RequestBody;
import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.Multipart;
import retrofit2.http.POST;
import retrofit2.http.Part;
import retrofit2.http.QueryMap;
import retrofit2.http.Streaming;

public interface CsvApi {

    @Streaming
    @GET("walk-requests/export")
    Call<ResponseBody> export(
            @QueryMap Map<String, String> filters);

    @Multipart
    @POST("walk-requests/import/preview")
    Call<ImportReport> preview(
            @Part MultipartBody.Part file,
            @Part("mode") RequestBody mode);

    @Multipart
    @POST("walk-requests/import/apply")
    Call<ImportReport> apply(
            @Part MultipartBody.Part file,
            @Part("mode") RequestBody mode);
}
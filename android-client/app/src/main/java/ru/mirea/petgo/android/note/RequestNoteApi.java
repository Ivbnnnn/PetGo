package ru.mirea.petgo.android.note;

import java.util.List;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.DELETE;
import retrofit2.http.GET;
import retrofit2.http.POST;
import retrofit2.http.PUT;
import retrofit2.http.Path;

public interface RequestNoteApi {

    @GET("walk-requests/{id}/notes")
    Call<List<RequestNoteDto>> list(@Path("id") String requestId);

    @POST("walk-requests/{id}/notes")
    Call<RequestNoteDto> create(
            @Path("id") String requestId,
            @Body RequestNoteDto body);

    @PUT("notes/{noteId}")
    Call<RequestNoteDto> update(
            @Path("noteId") String noteId,
            @Body RequestNoteDto body);

    @DELETE("notes/{noteId}")
    Call<Void> delete(@Path("noteId") String noteId);

    @POST("notes/{noteId}/pin")
    Call<RequestNoteDto> pin(@Path("noteId") String noteId);

    @POST("notes/{noteId}/unpin")
    Call<RequestNoteDto> unpin(@Path("noteId") String noteId);
}
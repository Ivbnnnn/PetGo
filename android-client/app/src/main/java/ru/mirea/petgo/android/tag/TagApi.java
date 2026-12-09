package ru.mirea.petgo.android.tag;

import java.util.List;

import retrofit2.Call;
import retrofit2.http.GET;

public interface TagApi {

    @GET("tags")
    Call<List<TagDto>> list();
}
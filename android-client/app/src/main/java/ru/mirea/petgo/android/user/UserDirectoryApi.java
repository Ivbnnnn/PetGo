package ru.mirea.petgo.android.user;

import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.Query;
import ru.mirea.petgo.android.walkrequest.WalkPage;

public interface UserDirectoryApi {
    @GET("auth/me")
    Call<UserDto> currentUser();

    @GET("admin/users")
    Call<WalkPage<UserDto>> list(@Query("page") int page, @Query("size") int size,
                                @Query("sort") String sort);
}

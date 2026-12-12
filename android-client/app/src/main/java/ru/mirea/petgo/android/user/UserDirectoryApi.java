package ru.mirea.petgo.android.user;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.POST;
import retrofit2.http.PUT;
import retrofit2.http.Path;
import retrofit2.http.Query;
import ru.mirea.petgo.android.walkrequest.WalkPage;

public interface UserDirectoryApi {
    @GET("auth/me")
    Call<UserDto> currentUser();

    @GET("admin/users")
    Call<WalkPage<UserDto>> list(@Query("page") int page, @Query("size") int size,
                                @Query("sort") String sort);

    @GET("admin/users/{id}")
    Call<UserDto> get(@Path("id") String id);

    @POST("admin/users")
    Call<UserDto> create(@Body Create request);

    @PUT("admin/users/{id}")
    Call<UserDto> update(@Path("id") String id, @Body Update request);

    @POST("admin/users/{id}/block")
    Call<UserDto> block(@Path("id") String id);

    @POST("admin/users/{id}/unblock")
    Call<UserDto> unblock(@Path("id") String id);

    @POST("admin/users/{id}/reset-password")
    Call<Void> resetPassword(@Path("id") String id, @Body ResetPassword request);

    class Create {
        private final String username;
        private final String email;
        private final String role;
        private final String accessLevel;
        private final String temporaryPassword;

        public Create(String username, String email, String role, String accessLevel,
                      String temporaryPassword) {
            this.username = username;
            this.email = email;
            this.role = role;
            this.accessLevel = accessLevel;
            this.temporaryPassword = temporaryPassword;
        }
    }

    class Update {
        private final String username;
        private final String email;
        private final String role;
        private final String accessLevel;
        private final boolean enabled;
        private final long version;

        public Update(String username, String email, String role, String accessLevel,
                      UserDto original) {
            this.username = username;
            this.email = email;
            this.role = role;
            this.accessLevel = accessLevel;
            this.enabled = original.enabled();
            this.version = original.version();
        }
    }

    class ResetPassword {
        private final String temporaryPassword;

        public ResetPassword(String temporaryPassword) {
            this.temporaryPassword = temporaryPassword;
        }
    }
}

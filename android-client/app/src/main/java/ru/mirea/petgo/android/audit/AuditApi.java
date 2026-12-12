package ru.mirea.petgo.android.audit;

import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.Query;
import ru.mirea.petgo.android.walkrequest.WalkPage;

public interface AuditApi {
    @GET("admin/audit")
    Call<WalkPage<AuditEvent>> list(@Query("q") String query, @Query("page") int page,
                                       @Query("size") int size, @Query("sort") String sort);
}

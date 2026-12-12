package ru.mirea.petgo.android.auth;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.widget.Toast;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import ru.mirea.petgo.android.R;
import ru.mirea.petgo.android.network.ApiClient;
import ru.mirea.petgo.android.network.AuthApi;
import ru.mirea.petgo.android.network.RefreshTokenRequest;
import ru.mirea.petgo.android.session.SessionManager;
import ru.mirea.petgo.android.user.UserDto;

public final class Account {
    private static UserDto user;

    private Account() {}

    public static UserDto current() {
        return user;
    }

    public static void setCurrent(UserDto profile) {
        user = profile;
    }

    public static void openLogin(Activity activity) {
        user = null;
        activity.startActivity(new Intent(activity, LoginActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK));
        activity.finish();
    }

    public static void logout(Activity activity) {
        Context context = activity.getApplicationContext();
        SessionManager session = SessionManager.getInstance();
        String refresh;
        synchronized (session) {
            refresh = session.getRefreshToken();
            try {
                session.clearSession();
            } catch (IllegalStateException error) {
                Toast.makeText(context, R.string.session_storage_error, Toast.LENGTH_LONG).show();
            }
        }
        openLogin(activity);
        if (refresh == null) {
            return;
        }

        ApiClient.create(AuthApi.class).logout(new RefreshTokenRequest(refresh))
                .enqueue(new Callback<Void>() {
                    @Override
                    public void onResponse(Call<Void> call, Response<Void> response) {
                        if (!response.isSuccessful()) {
                            reportFailure();
                        }
                    }

                    @Override
                    public void onFailure(Call<Void> call, Throwable error) {
                        reportFailure();
                    }

                    private void reportFailure() {
                        Toast.makeText(context, R.string.offline_logout, Toast.LENGTH_LONG).show();
                    }
                });
    }
}

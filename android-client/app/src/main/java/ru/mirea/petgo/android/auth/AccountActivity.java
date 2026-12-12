package ru.mirea.petgo.android.auth;

import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import java.util.function.Consumer;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import ru.mirea.petgo.android.R;
import ru.mirea.petgo.android.session.SessionManager;
import ru.mirea.petgo.android.ui.common.UiFeedback;
import ru.mirea.petgo.android.user.UserDto;

public abstract class AccountActivity extends AppCompatActivity {
    private Call<?> active;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        SessionManager.getInstance().initialize(getApplicationContext());
        UserDto user = Account.current();
        if (user == null || !SessionManager.getInstance().hasAccessToken()
                || (user.passwordChangeRequired() && !allowsTemporaryPassword())) {
            Account.openLogin(this);
            return;
        }
        if (adminOnly() && !user.admin()) {
            finish();
            return;
        }
        setup(user);
    }

    protected boolean allowsTemporaryPassword() {
        return false;
    }

    protected boolean adminOnly() {
        return false;
    }

    protected abstract void setup(UserDto user);

    protected void setLoading(boolean loading) {
        UiFeedback.setLoading(findViewById(R.id.accountProgress), loading);
    }

    protected void showError(int code) {
        if (code == 401) {
            Account.openLogin(this);
            return;
        }
        String message = switch (code) {
            case 0 -> getString(R.string.network_error);
            case 413 -> getString(R.string.account_too_large);
            default -> UiFeedback.httpErrorMessage(code);
        };
        UiFeedback.showMessage(findViewById(android.R.id.content), message);
    }

    protected <T> void request(Call<T> call, Consumer<T> success) {
        if (active != null) active.cancel();
        active = call;
        setLoading(true);
        call.enqueue(new Callback<T>() {
            @Override
            public void onResponse(Call<T> result, Response<T> response) {
                if (!finishRequest(result)) return;
                if (response.isSuccessful() && (response.body() != null || response.code() == 204)) {
                    success.accept(response.body());
                } else {
                    showError(response.isSuccessful() ? 0 : response.code());
                }
            }

            @Override
            public void onFailure(Call<T> result, Throwable error) {
                if (finishRequest(result)) showError(0);
            }
        });
    }

    private boolean finishRequest(Call<?> call) {
        if (call != active || isFinishing() || isDestroyed()) return false;
        active = null;
        setLoading(false);
        return true;
    }

    @Override
    protected void onDestroy() {
        if (active != null) active.cancel();
        active = null;
        super.onDestroy();
    }
}

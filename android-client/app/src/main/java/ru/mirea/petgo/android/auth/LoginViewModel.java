package ru.mirea.petgo.android.auth;

import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import ru.mirea.petgo.android.R;
import ru.mirea.petgo.android.network.ApiClient;
import ru.mirea.petgo.android.network.AuthApi;
import ru.mirea.petgo.android.network.RefreshTokenRequest;
import ru.mirea.petgo.android.network.RefreshTokenResponse;
import ru.mirea.petgo.android.session.SessionManager;
import ru.mirea.petgo.android.user.UserDirectoryApi;
import ru.mirea.petgo.android.user.UserDto;

// Поворот экрана не должен повторно отправлять одноразовый refresh-токен.
public class LoginViewModel extends ViewModel {
    enum State { FORM, LOADING, RETRY, SUCCESS }

    final MutableLiveData<State> state = new MutableLiveData<>();
    private final AuthApi api = ApiClient.create(AuthApi.class);
    private final SessionManager session = SessionManager.getInstance();
    private Call<?> active;
    int message;

    public LoginViewModel() {
        restore();
    }

    void restore() {
        if (session.hasAccessToken()) {
            loadProfile();
            return;
        }
        String refresh = session.getRefreshToken();
        if (refresh == null) {
            showForm(0);
        } else {
            authenticate(api.refresh(new RefreshTokenRequest(refresh)), true);
        }
    }

    void login(String email, String password) {
        authenticate(api.login(new AuthApi.Login(email, password, "NATIVE")), false);
    }

    private void authenticate(Call<RefreshTokenResponse> request, boolean restoring) {
        active = request;
        state.setValue(State.LOADING);
        request.enqueue(new Callback<RefreshTokenResponse>() {
            @Override
            public void onResponse(Call<RefreshTokenResponse> call,
                                   Response<RefreshTokenResponse> response) {
                if (call != active) return;
                RefreshTokenResponse tokens = response.body();
                if (restoring && !response.isSuccessful() && response.code() != 400
                        && response.code() != 401 && response.code() != 403) {
                    retry();
                    return;
                }
                if (!response.isSuccessful() || tokens == null
                        || tokens.getRefreshToken() == null || tokens.getRefreshToken().isEmpty()
                        || tokens.getAccessToken() == null || tokens.getAccessToken().isEmpty()) {
                    if (restoring) {
                        clear(R.string.session_expired);
                    } else {
                        showForm(response.code() == 401 ? R.string.login_failed : R.string.login_error);
                    }
                    return;
                }
                try {
                    session.setRefreshToken(tokens.getRefreshToken());
                    session.setAccessToken(tokens.getAccessToken());
                } catch (IllegalStateException error) {
                    clear(R.string.session_storage_error);
                    return;
                }
                loadProfile();
            }

            @Override
            public void onFailure(Call<RefreshTokenResponse> call, Throwable error) {
                if (call != active) return;
                if (restoring) retry();
                else showForm(R.string.network_error);
            }
        });
    }

    private void loadProfile() {
        Call<UserDto> request = ApiClient.create(UserDirectoryApi.class).currentUser();
        active = request;
        state.setValue(State.LOADING);
        request.enqueue(new Callback<UserDto>() {
            @Override
            public void onResponse(Call<UserDto> call, Response<UserDto> response) {
                if (call != active) return;
                if (response.code() == 401 || response.code() == 403) {
                    clear(R.string.session_expired);
                } else if (response.isSuccessful() && response.body() != null) {
                    active = null;
                    Account.setCurrent(response.body());
                    state.setValue(State.SUCCESS);
                } else {
                    retry();
                }
            }

            @Override
            public void onFailure(Call<UserDto> call, Throwable error) {
                if (call == active) retry();
            }
        });
    }

    private void retry() {
        active = null;
        message = R.string.network_error;
        state.setValue(State.RETRY);
    }

    private void clear(int reason) {
        Account.setCurrent(null);
        try {
            session.clearSession();
            showForm(reason);
        } catch (IllegalStateException error) {
            showForm(R.string.session_storage_error);
        }
    }

    private void showForm(int reason) {
        active = null;
        message = reason;
        state.setValue(State.FORM);
    }

    @Override
    protected void onCleared() {
        if (active != null) {
            active.cancel();
            active = null;
        }
    }
}

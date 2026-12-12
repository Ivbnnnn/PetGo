package ru.mirea.petgo.android;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.function.Consumer;

import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import ru.mirea.petgo.android.network.ApiClient;
import ru.mirea.petgo.android.network.AuthApi;
import ru.mirea.petgo.android.network.HealthApi;
import ru.mirea.petgo.android.network.RefreshTokenRequest;
import ru.mirea.petgo.android.network.RefreshTokenResponse;
import ru.mirea.petgo.android.pet.PetListActivity;
import ru.mirea.petgo.android.session.SessionManager;
import ru.mirea.petgo.android.ui.common.UiFeedback;
import ru.mirea.petgo.android.user.UserDirectoryApi;
import ru.mirea.petgo.android.user.UserDto;
import ru.mirea.petgo.android.walkrequest.WalkHistoryListActivity;
import ru.mirea.petgo.android.walkrequest.WalkRequestListActivity;

public class MainActivity extends AppCompatActivity {
    private final SessionManager session = SessionManager.getInstance();
    private final AuthApi auth = ApiClient.create(AuthApi.class);
    private MaterialButton connectionButton;
    private MaterialButton signIn;
    private UserDto account;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        session.initialize(getApplicationContext());
        setContentView(R.layout.activity_main);

        View root = findViewById(R.id.walk_home);
        int padding = root.getPaddingTop();
        ViewCompat.setOnApplyWindowInsetsListener(root, (view, insets) -> {
            var bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            view.setPadding(padding + bars.left, padding + bars.top,
                    padding + bars.right, padding + bars.bottom);
            return insets;
        });

        connectionButton = findViewById(R.id.btnConnection);
        connectionButton.setOnClickListener(v -> checkBackend());
        findViewById(R.id.btnPets).setOnClickListener(v -> open(PetListActivity.class));
        findViewById(R.id.walk_open_requests).setOnClickListener(v -> open(WalkRequestListActivity.class));
        findViewById(R.id.walk_open_history).setOnClickListener(v -> open(WalkHistoryListActivity.class));
        signIn = findViewById(R.id.walk_sign_in);
        signIn.setOnClickListener(v -> {
            if (account == null) loginDialog();
            else if (account.passwordChangeRequired()) changePassword();
            else signOut();
        });
        String refresh = session.getRefreshToken();
        if (session.hasAccessToken()) {
            setSigningIn(true);
            loadAccount();
        } else if (refresh != null) {
            setSigningIn(true);
            send(auth.refresh(new RefreshTokenRequest(refresh)), this::acceptTokens, code -> {
                if (code == 400 || code == 401 || code == 403) session.clearSession();
                setSigningIn(false);
            });
        }
    }

    private void open(Class<?> screen) {
        startActivity(new Intent(this, screen));
    }

    private void loginDialog() {
        View form = getLayoutInflater().inflate(R.layout.dialog_walk_sign_in, null);
        EditText email = form.findViewById(R.id.walk_login_email);
        EditText password = form.findViewById(R.id.walk_login_password);
        var dialog = new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.walk_sign_in)
                .setView(form)
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(R.string.walk_sign_in, null)
                .create();
        dialog.show();
        dialog.getButton(androidx.appcompat.app.AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String address = email.getText().toString().trim();
            String secret = password.getText().toString();
            if (address.isEmpty() || secret.isEmpty()) {
                (address.isEmpty() ? email : password).setError(getString(R.string.walk_login_required));
                return;
            }
            password.getText().clear();
            dialog.dismiss();
            setSigningIn(true);
            send(auth.login(new AuthApi.Login(address, secret, "NATIVE")), this::acceptTokens, code -> {
                setSigningIn(false);
                showMessage(code == 401 ? getString(R.string.walk_invalid_login) : errorMessage(code));
            });
        });
    }

    private void acceptTokens(RefreshTokenResponse tokens) {
        try {
            if (tokens == null || tokens.getAccessToken() == null || tokens.getRefreshToken() == null) {
                throw new IllegalStateException();
            }
            session.setRefreshToken(tokens.getRefreshToken());
            session.setAccessToken(tokens.getAccessToken());
        } catch (IllegalStateException error) {
            session.setAccessToken(null);
            setSigningIn(false);
            showMessage(getString(R.string.walk_session_error));
            return;
        }
        loadAccount();
    }

    private void loadAccount() {
        send(ApiClient.create(UserDirectoryApi.class).currentUser(), user -> {
            account = user;
            renderAccount();
            setSigningIn(false);
        }, code -> {
            account = null;
            session.setAccessToken(null);
            renderAccount();
            setSigningIn(false);
            showMessage(errorMessage(code));
        });
    }

    private void renderAccount() {
        TextView info = findViewById(R.id.walk_account);
        boolean available = account != null && !account.passwordChangeRequired();
        info.setText(account == null ? "" : available
                ? getString(R.string.walk_signed_in, account.username(), account.role(), account.accessLevel())
                : getString(R.string.walk_password_required));
        findViewById(R.id.walk_open_requests).setVisibility(available ? View.VISIBLE : View.GONE);
        findViewById(R.id.walk_open_history).setVisibility(available ? View.VISIBLE : View.GONE);
    }

    private void changePassword() {
        View form = getLayoutInflater().inflate(R.layout.dialog_walk_password, null);
        EditText current = form.findViewById(R.id.walk_login_password);
        EditText next = form.findViewById(R.id.walk_new_password);
        var dialog = new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.walk_change_password)
                .setView(form)
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(R.string.walk_save, null)
                .create();
        dialog.show();
        dialog.getButton(androidx.appcompat.app.AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String oldSecret = current.getText().toString();
            String newSecret = next.getText().toString();
            if (oldSecret.isEmpty() || newSecret.isEmpty()) {
                (oldSecret.isEmpty() ? current : next).setError(getString(R.string.walk_passwords_required));
                return;
            }
            current.getText().clear();
            next.getText().clear();
            dialog.dismiss();
            setSigningIn(true);
            send(auth.changePassword(new AuthApi.ChangePassword(oldSecret, newSecret)), ignored -> {
                session.clearSession();
                account = null;
                renderAccount();
                setSigningIn(false);
                showMessage(getString(R.string.walk_password_updated));
            }, code -> {
                setSigningIn(false);
                showMessage(errorMessage(code));
            });
        });
    }

    private void signOut() {
        String refresh = session.getRefreshToken();
        session.clearSession();
        account = null;
        renderAccount();
        setSigningIn(false);
        if (refresh != null) {
            send(auth.logout(new RefreshTokenRequest(refresh)), ignored -> {},
                    code -> showMessage(errorMessage(code)));
        }
    }

    private void setSigningIn(boolean working) {
        signIn.setEnabled(!working);
        signIn.setText(working ? R.string.walk_signing_in
                : account == null ? R.string.walk_sign_in
                : account.passwordChangeRequired() ? R.string.walk_change_password : R.string.walk_sign_out);
    }

    private void checkBackend() {
        connectionButton.setEnabled(false);
        send(ApiClient.create(HealthApi.class).checkHealth(), body -> {
            if (body != null) body.close();
            connectionButton.setEnabled(true);
            showMessage("Spring Boot доступен");
        }, code -> {
            connectionButton.setEnabled(true);
            showMessage(errorMessage(code));
        });
    }

    private <T> void send(Call<T> call, Consumer<T> ok, Consumer<Integer> bad) {
        call.enqueue(new Callback<T>() {
            @Override
            public void onResponse(Call<T> sent, Response<T> response) {
                if (response.errorBody() != null) response.errorBody().close();
                if (isFinishing() || isDestroyed()) {
                    if (response.body() instanceof ResponseBody body) body.close();
                    return;
                }
                if (response.isSuccessful()) ok.accept(response.body());
                else bad.accept(response.code());
            }

            @Override
            public void onFailure(Call<T> sent, Throwable error) {
                if (!isFinishing() && !isDestroyed()) bad.accept(0);
            }
        });
    }

    private String errorMessage(int code) {
        return code == 0 ? getString(R.string.walk_network) : UiFeedback.httpErrorMessage(code);
    }

    private void showMessage(String message) {
        UiFeedback.showMessage(findViewById(android.R.id.content), message);
    }
}

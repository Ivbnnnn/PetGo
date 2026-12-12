package ru.mirea.petgo.android.auth;

import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import ru.mirea.petgo.android.R;
import ru.mirea.petgo.android.network.ApiClient;
import ru.mirea.petgo.android.network.AuthApi;
import ru.mirea.petgo.android.ui.common.UiFeedback;
import ru.mirea.petgo.android.session.SessionManager;
import ru.mirea.petgo.android.user.UserDto;

public class ChangePasswordActivity extends AccountActivity {
    private EditText current;
    private EditText next;
    private EditText repeat;

    @Override
    protected boolean allowsTemporaryPassword() { return true; }

    @Override
    protected void setup(UserDto user) {
        setContentView(R.layout.activity_change_password);
        current = findViewById(R.id.currentPassword);
        next = findViewById(R.id.newPassword);
        repeat = findViewById(R.id.repeatPassword);
        boolean required = user.passwordChangeRequired();
        UiFeedback.setupToolbar(this, findViewById(R.id.accountToolbar), getString(R.string.change_password));
        findViewById(R.id.requiredChange).setVisibility(required ? View.VISIBLE : View.GONE);
        if (required) {
            Button cancel = findViewById(R.id.cancelChange);
            cancel.setText(R.string.logout);
        }
        findViewById(R.id.cancelChange).setOnClickListener(v -> {
            if (required) Account.logout(this);
            else finish();
        });
        findViewById(R.id.savePassword).setOnClickListener(v -> save());
    }

    private void save() {
        String oldPassword = current.getText().toString();
        String newPassword = next.getText().toString();
        if (oldPassword.isEmpty()) {
            current.setError(getString(R.string.enter_password));
        } else if (!AccountRules.validPassword(newPassword)) {
            next.setError(getString(R.string.password_rules));
        } else if (newPassword.equals(oldPassword)) {
            next.setError(getString(R.string.same_password));
        } else if (!newPassword.equals(repeat.getText().toString())) {
            repeat.setError(getString(R.string.password_mismatch));
        } else {
            AuthApi api = ApiClient.create(AuthApi.class);
            request(api.changePassword(new AuthApi.ChangePassword(oldPassword, newPassword)), ignored -> {
                Toast.makeText(this, R.string.password_changed, Toast.LENGTH_LONG).show();
                Account.logout(this);
            });
        }
    }

    @Override
    protected void showError(int code) {
        if (code == 401 && SessionManager.getInstance().hasAccessToken()) {
            current.setError(getString(R.string.wrong_password));
        } else {
            super.showError(code);
        }
    }

    @Override
    protected void setLoading(boolean loading) {
        super.setLoading(loading);
        findViewById(R.id.savePassword).setEnabled(!loading);
        findViewById(R.id.cancelChange).setEnabled(!loading);
    }
}

package ru.mirea.petgo.android.auth;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import ru.mirea.petgo.android.MainActivity;
import ru.mirea.petgo.android.R;
import ru.mirea.petgo.android.session.SessionManager;
import ru.mirea.petgo.android.ui.common.UiFeedback;

public class LoginActivity extends AppCompatActivity {
    private LoginViewModel model;
    private EditText email;
    private EditText password;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        SessionManager.getInstance().initialize(getApplicationContext());
        setContentView(R.layout.activity_login);
        email = findViewById(R.id.loginEmail);
        password = findViewById(R.id.loginPassword);
        model = new ViewModelProvider(this).get(LoginViewModel.class);
        findViewById(R.id.signIn).setOnClickListener(v -> login());
        findViewById(R.id.retryLogin).setOnClickListener(v -> model.restore());
        findViewById(R.id.otherAccount).setOnClickListener(v -> Account.logout(this));
        model.state.observe(this, this::render);
    }

    private void login() {
        String address = email.getText().toString().trim();
        String secret = password.getText().toString();
        if (!android.util.Patterns.EMAIL_ADDRESS.matcher(address).matches()) {
            email.setError(getString(R.string.enter_email));
        } else if (secret.isEmpty()) {
            password.setError(getString(R.string.enter_password));
        } else {
            password.setText("");
            model.login(address, secret);
        }
    }

    private void render(LoginViewModel.State state) {
        if (state == LoginViewModel.State.SUCCESS) {
            Class<?> screen = Account.current().passwordChangeRequired()
                    ? ChangePasswordActivity.class : MainActivity.class;
            startActivity(new Intent(this, screen));
            finish();
            return;
        }

        boolean loading = state == LoginViewModel.State.LOADING;
        UiFeedback.setLoading(findViewById(R.id.accountProgress), loading);
        findViewById(R.id.loginForm).setVisibility(
                state == LoginViewModel.State.FORM ? View.VISIBLE : View.GONE);
        findViewById(R.id.loginRetryActions).setVisibility(
                state == LoginViewModel.State.RETRY ? View.VISIBLE : View.GONE);
        TextView error = findViewById(R.id.loginError);
        error.setText(loading || model.message == 0 ? "" : getString(model.message));
    }
}

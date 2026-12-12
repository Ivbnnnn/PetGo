package ru.mirea.petgo.android.user;

import android.util.Patterns;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import ru.mirea.petgo.android.R;
import ru.mirea.petgo.android.auth.Account;
import ru.mirea.petgo.android.auth.AccountActivity;
import ru.mirea.petgo.android.auth.AccountRules;
import ru.mirea.petgo.android.network.ApiClient;
import ru.mirea.petgo.android.ui.common.UiFeedback;

public class UserFormActivity extends AccountActivity {
    static final String EXTRA_ID = "ru.mirea.petgo.EDIT_USER_ID";

    private final UserDirectoryApi api = ApiClient.create(UserDirectoryApi.class);
    private String id;
    private UserDto original;
    private EditText name;
    private EditText email;
    private EditText password;
    private Spinner role;
    private Spinner access;
    private Button toggle;
    private TextView status;

    @Override
    protected boolean adminOnly() { return true; }

    @Override
    protected void setup(UserDto user) {
        setContentView(R.layout.activity_user_form);
        id = getIntent().getStringExtra(EXTRA_ID);
        UiFeedback.setupToolbar(this, findViewById(R.id.accountToolbar),
                getString(id == null ? R.string.add_user : R.string.user_card));
        name = findViewById(R.id.userName);
        email = findViewById(R.id.userEmail);
        role = findViewById(R.id.userRole);
        access = findViewById(R.id.userAccess);
        password = findViewById(R.id.temporaryPassword);
        toggle = findViewById(R.id.toggleUser);
        status = findViewById(R.id.userStatus);
        toggle.setOnClickListener(v -> confirmToggle());
        findViewById(R.id.saveUser).setOnClickListener(v -> save());
        findViewById(R.id.resetPassword).setOnClickListener(v -> confirmReset());
        findViewById(R.id.reloadUser).setOnClickListener(v -> load());
        if (id == null) {
            LinearLayout fields = findViewById(R.id.accountFields);
            View save = findViewById(R.id.saveUser);
            fields.removeView(save);
            fields.addView(save);
            fields.setVisibility(View.VISIBLE);
        } else {
            load();
        }
    }

    private void load() {
        request(api.get(id), user -> {
            original = user;
            name.setText(user.username());
            email.setText(user.email());
            select(role, user.role());
            select(access, user.accessLevel());
            String label = getString(user.enabled() ? R.string.enabled : R.string.blocked);
            if (user.passwordChangeRequired()) {
                label += "\n" + getString(R.string.must_change);
            }
            status.setText(label);
            toggle.setText(user.enabled() ? R.string.block : R.string.unblock);
            status.setVisibility(View.VISIBLE);
            toggle.setVisibility(View.VISIBLE);
            findViewById(R.id.resetPassword).setVisibility(View.VISIBLE);
            findViewById(R.id.accountFields).setVisibility(View.VISIBLE);
            findViewById(R.id.reloadUser).setVisibility(View.GONE);
            password.setText("");
        });
    }

    private void select(Spinner spinner, String value) {
        for (int i = 0; i < spinner.getCount(); i++) {
            if (value.equals(spinner.getItemAtPosition(i))) {
                spinner.setSelection(i);
                return;
            }
        }
    }

    private void save() {
        String username = name.getText().toString().trim();
        String address = email.getText().toString().trim();
        String subjectRole = role.getSelectedItem().toString();
        String level = access.getSelectedItem().toString();
        if (username.isEmpty()) {
            name.setError(getString(R.string.enter_name));
        } else if (!Patterns.EMAIL_ADDRESS.matcher(address).matches()) {
            email.setError(getString(R.string.enter_email));
        } else if (id == null) {
            if (!checkPassword()) return;
            UserDirectoryApi.Create input = new UserDirectoryApi.Create(username, address, subjectRole, level,
                    password.getText().toString());
            request(api.create(input), user -> done(R.string.user_created));
        } else {
            UserDirectoryApi.Update input = new UserDirectoryApi.Update(username, address, subjectRole, level, original);
            request(api.update(id, input), user -> {
                if (id.equals(Account.current().id())) {
                    Account.setCurrent(user);
                    if (!user.admin()) {
                        Account.openLogin(this);
                        return;
                    }
                }
                done(R.string.user_saved);
            });
        }
    }

    private boolean checkPassword() {
        if (AccountRules.validPassword(password.getText().toString())) return true;
        password.setError(getString(R.string.password_rules));
        password.requestFocus();
        return false;
    }

    private void confirmToggle() {
        boolean block = original.enabled();
        UiFeedback.confirmAction(this, toggle.getText().toString(), original.email(),
                toggle.getText().toString(), () ->
                        request(block ? api.block(id) : api.unblock(id), user -> {
                            if (block && id.equals(Account.current().id())) {
                                Account.logout(this);
                            } else {
                                done(block ? R.string.blocked : R.string.enabled);
                            }
                        }));
    }

    private void confirmReset() {
        if (!checkPassword()) return;
        UiFeedback.confirmAction(this, getString(R.string.reset_password),
                getString(R.string.reset_confirm, original.email()), getString(R.string.reset),
                () -> request(api.resetPassword(id,
                        new UserDirectoryApi.ResetPassword(password.getText().toString())), ignored -> {
                    if (id.equals(Account.current().id())) {
                        Toast.makeText(this, R.string.password_reset, Toast.LENGTH_LONG).show();
                        Account.logout(this);
                    } else {
                        done(R.string.password_reset);
                    }
                }));
    }

    private void done(int message) {
        password.setText("");
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
        setResult(RESULT_OK);
        finish();
    }

    @Override
    protected void setLoading(boolean loading) {
        super.setLoading(loading);
        findViewById(R.id.saveUser).setEnabled(!loading);
        findViewById(R.id.resetPassword).setEnabled(!loading);
        findViewById(R.id.reloadUser).setEnabled(!loading);
        toggle.setEnabled(!loading);
    }

    @Override
    protected void showError(int code) {
        if (code == 409) {
            email.setError(getString(id == null ? R.string.email_taken : R.string.user_conflict));
        } else {
            super.showError(code);
        }
        if (id != null && (original == null || code == 409)) {
            findViewById(R.id.reloadUser).setVisibility(View.VISIBLE);
        }
    }
}

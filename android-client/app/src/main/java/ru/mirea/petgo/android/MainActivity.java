package ru.mirea.petgo.android;

import android.content.Intent;
import android.view.View;
import android.widget.TextView;

import ru.mirea.petgo.android.analytics.AnalyticsActivity;
import ru.mirea.petgo.android.audit.AuditActivity;
import ru.mirea.petgo.android.auth.Account;
import ru.mirea.petgo.android.auth.AccountActivity;
import ru.mirea.petgo.android.auth.ChangePasswordActivity;
import ru.mirea.petgo.android.network.ApiClient;
import ru.mirea.petgo.android.network.HealthApi;
import ru.mirea.petgo.android.session.SessionManager;
import ru.mirea.petgo.android.ui.common.UiFeedback;
import ru.mirea.petgo.android.user.UserDto;
import ru.mirea.petgo.android.user.UserListActivity;
import ru.mirea.petgo.android.pet.PetListActivity;
import ru.mirea.petgo.android.user.UserDirectoryApi;
import ru.mirea.petgo.android.walkrequest.WalkHistoryListActivity;
import ru.mirea.petgo.android.walkrequest.WalkRequestListActivity;

public class MainActivity extends AccountActivity {
    private boolean opened;

    @Override
    protected void setup(UserDto user) {
        setContentView(R.layout.activity_main);
        showProfile(user);
        link(R.id.btnPets, PetListActivity.class);
        link(R.id.btnAnalytics, AnalyticsActivity.class);
        link(R.id.btnUsers, UserListActivity.class);
        link(R.id.btnAudit, AuditActivity.class);
        link(R.id.btnPassword, ChangePasswordActivity.class);
        link(R.id.btnRequests, WalkRequestListActivity.class);
        link(R.id.btnHistory, WalkHistoryListActivity.class);
        findViewById(R.id.btnLogout).setOnClickListener(v -> Account.logout(this));
        findViewById(R.id.btnConnection).setOnClickListener(v -> checkBackend());
    }

    private void showProfile(UserDto user) {
        Account.setCurrent(user);
        if (user.passwordChangeRequired()) {
            Account.openLogin(this);
            return;
        }
        TextView name = findViewById(R.id.profileName);
        TextView role = findViewById(R.id.profileRole);
        TextView level = findViewById(R.id.profileAccess);
        name.setText(user.username());
        role.setText(getString(R.string.profile_role, user.role()));
        level.setText(getString(R.string.profile_access, user.accessLevel()));
        findViewById(R.id.adminMenu).setVisibility(user.admin() ? View.VISIBLE : View.GONE);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (isFinishing()) return;
        if (!SessionManager.getInstance().hasAccessToken()) {
            Account.openLogin(this);
        } else if (opened) {
            // Администратор мог изменить собственную роль или права.
            request(ApiClient.create(UserDirectoryApi.class).currentUser(), this::showProfile);
        }
        opened = true;
    }

    private void link(int button, Class<?> screen) {
        findViewById(button).setOnClickListener(v -> startActivity(new Intent(this, screen)));
    }

    private void checkBackend() {
        request(ApiClient.create(HealthApi.class).checkHealth(), body -> {
            if (body != null) body.close();
            UiFeedback.showMessage(findViewById(R.id.btnConnection), getString(R.string.server_ok));
        });
    }

    @Override
    protected void setLoading(boolean loading) {
        super.setLoading(loading);
        findViewById(R.id.btnConnection).setEnabled(!loading);
    }
}

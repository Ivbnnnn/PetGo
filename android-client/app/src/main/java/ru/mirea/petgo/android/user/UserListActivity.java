package ru.mirea.petgo.android.user;

import android.content.Intent;
import android.view.View;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;

import java.util.ArrayList;
import java.util.List;

import ru.mirea.petgo.android.R;
import ru.mirea.petgo.android.auth.AdminListActivity;
import ru.mirea.petgo.android.network.ApiClient;

public class UserListActivity extends AdminListActivity<UserDto> {
    private final UserDirectoryApi api = ApiClient.create(UserDirectoryApi.class);
    private final List<UserDto> matches = new ArrayList<>();
    private int sourcePage;
    private boolean exhausted;
    private String requiredRole;

    private final ActivityResultLauncher<Intent> form = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == RESULT_OK) restart();
            });

    @Override
    protected void configure() {
        requiredRole = getIntent().getStringExtra(UserPickerContract.ROLE);
        int title = R.string.users;
        if (requiredRole == null) {
            View add = findViewById(R.id.addUser);
            add.setVisibility(View.VISIBLE);
            add.setOnClickListener(v -> form.launch(new Intent(this, UserFormActivity.class)));
        } else {
            title = "OWNER".equals(requiredRole) ? R.string.pick_owner : R.string.pick_walker;
        }
        setTitleAndHint(title, R.string.user_search);
    }

    @Override
    protected void restart() {
        sourcePage = 0;
        exhausted = false;
        matches.clear();
        super.restart();
    }

    @Override
    protected void load(int number) {
        if (query.isEmpty() && requiredRole == null) {
            request(api.list(number, PAGE_SIZE, "email,asc"), result ->
                    showPage(result.number(), result.items(), result.hasNext()));
            return;
        }

        // У /admin/users нет фильтров. Читаем до первого совпадения
        // следующей страницы, сохраняя только подходящие записи.
        int start = number * PAGE_SIZE;
        int end = start + PAGE_SIZE;
        if (matches.size() > end || exhausted) {
            showPage(number, new ArrayList<>(matches.subList(start, Math.min(end, matches.size()))),
                    matches.size() > end);
            return;
        }
        request(api.list(sourcePage, 100, "email,asc"), result -> {
            for (UserDto user : result.items()) {
                if (user.matches(query, requiredRole)) matches.add(user);
            }
            sourcePage = result.number() + 1;
            exhausted = !result.hasNext() || result.items().isEmpty();
            load(number);
        });
    }

    @Override
    protected void bind(View row, UserDto user) {
        text(row, R.id.rowTitle, user.username());
        text(row, R.id.rowSubtitle, user.email());
        text(row, R.id.rowInfo, getString(R.string.user_roles, user.role(), user.accessLevel()));
        text(row, R.id.rowDetail, getString(user.enabled() ? R.string.enabled : R.string.blocked));
        row.setOnClickListener(v -> {
            if (requiredRole == null) {
                form.launch(new Intent(this, UserFormActivity.class)
                        .putExtra(UserFormActivity.EXTRA_ID, user.id()));
            } else {
                setResult(RESULT_OK, UserPickerContract.result(user));
                finish();
            }
        });
    }
}

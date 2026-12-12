package ru.mirea.petgo.android.user;

import android.content.Context;
import android.content.Intent;

public final class UserPickerContract {
    static final String ROLE = "ru.mirea.petgo.PICK_USER_ROLE";
    private static final String ID = "ru.mirea.petgo.SELECTED_USER_ID";
    private static final String NAME = "ru.mirea.petgo.SELECTED_USER_NAME";

    private UserPickerContract() {}

    // Список пользователей доступен ADMIN. Владелец создаёт заявку от своего имени.
    public static Intent createIntent(Context context, String role) {
        if (!"OWNER".equals(role) && !"WALKER".equals(role)) {
            throw new IllegalArgumentException("OWNER / WALKER");
        }
        return new Intent(context, UserListActivity.class).putExtra(ROLE, role);
    }

    static Intent result(UserDto user) {
        return new Intent().putExtra(ID, user.id()).putExtra(NAME, user.username());
    }

    public static String getSelectedUserId(Intent result) {
        return result == null ? null : result.getStringExtra(ID);
    }

    public static String getSelectedUserName(Intent result) {
        return result == null ? null : result.getStringExtra(NAME);
    }
}

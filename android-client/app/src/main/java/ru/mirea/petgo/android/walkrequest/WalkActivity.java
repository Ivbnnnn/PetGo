package ru.mirea.petgo.android.walkrequest;

import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;

import androidx.annotation.StringRes;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.appbar.MaterialToolbar;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import ru.mirea.petgo.android.R;
import ru.mirea.petgo.android.network.ApiClient;
import ru.mirea.petgo.android.session.SessionManager;
import ru.mirea.petgo.android.tag.TagDto;
import ru.mirea.petgo.android.ui.common.UiFeedback;
import ru.mirea.petgo.android.user.UserDirectoryApi;
import ru.mirea.petgo.android.user.UserDto;

abstract class WalkActivity extends AppCompatActivity {
    static final String REQUEST_ID = "ru.mirea.petgo.WALK_REQUEST_ID";
    static final int PAGE_SIZE = 20;
    private static final DateTimeFormatter DISPLAY_DATE = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");

    final WalkRequestApi requests = ApiClient.create(WalkRequestApi.class);
    final WalkHistoryApi history = ApiClient.create(WalkHistoryApi.class);
    final UserDirectoryApi users = ApiClient.create(UserDirectoryApi.class);
    private final List<Call<?>> calls = new ArrayList<>();
    UserDto user;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        SessionManager.getInstance().initialize(getApplicationContext());
    }

    void toolbar(@StringRes int title) {
        MaterialToolbar toolbar = findViewById(R.id.walk_toolbar);
        View content = ((android.view.ViewGroup) findViewById(android.R.id.content)).getChildAt(0);
        androidx.core.view.ViewCompat.setOnApplyWindowInsetsListener(content, (view, insets) -> {
            var bars = insets.getInsets(androidx.core.view.WindowInsetsCompat.Type.systemBars()
                    | androidx.core.view.WindowInsetsCompat.Type.displayCutout());
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });
        toolbar.setNavigationIcon(androidx.appcompat.R.drawable.abc_ic_ab_back_material);
        UiFeedback.setupToolbar(this, toolbar, getString(title));
    }

    void currentUser(Runnable ready) {
        request(users.currentUser(), account -> {
            user = account;
            ready.run();
        }, code -> error(code, () -> currentUser(ready)));
    }

    <T> void request(Call<T> call, Consumer<T> success, Consumer<Integer> failure) {
        calls.add(call);
        call.enqueue(new Callback<T>() {
            @Override
            public void onResponse(Call<T> current, Response<T> response) {
                calls.remove(current);
                if (current.isCanceled() || isFinishing() || isDestroyed()) return;
                if (response.isSuccessful()) {
                    success.accept(response.body());
                } else {
                    if (response.errorBody() != null) response.errorBody().close();
                    failure.accept(response.code());
                }
            }

            @Override
            public void onFailure(Call<T> current, Throwable cause) {
                calls.remove(current);
                if (!current.isCanceled() && !isFinishing() && !isDestroyed()) failure.accept(0);
            }
        });
    }

    @Override
    protected void onDestroy() {
        for (Call<?> call : calls) call.cancel();
        super.onDestroy();
    }

    void error(int code, Runnable retry) {
        String message = switch (code) {
            case 0 -> getString(R.string.walk_network);
            case 413 -> getString(R.string.walk_too_large);
            default -> UiFeedback.httpErrorMessage(code);
        };
        UiFeedback.showError(findViewById(android.R.id.content), message, retry);
    }

    void message(@StringRes int text) {
        UiFeedback.showMessage(findViewById(android.R.id.content), getString(text));
    }

    void show(int id, boolean visible) {
        findViewById(id).setVisibility(visible ? View.VISIBLE : View.GONE);
    }

    void label(int id, CharSequence value) {
        ((TextView) findViewById(id)).setText(value);
    }

    void click(int id, Runnable action) {
        findViewById(id).setOnClickListener(v -> action.run());
    }

    void confirm(@StringRes int title, @StringRes int message, Runnable action) {
        UiFeedback.confirmAction(this, getString(title), getString(message), getString(title), action);
    }

    static String field(View root, int id) {
        EditText edit = root.findViewById(id);
        return edit.getText().toString().trim();
    }

    static BigDecimal money(String value) {
        BigDecimal amount = new BigDecimal(value.replace(',', '.'));
        if (amount.signum() < 0 || !Double.isFinite(amount.doubleValue())) {
            throw new NumberFormatException();
        }
        return amount;
    }

    static String text(Object value) {
        return value == null || value.toString().trim().isEmpty() ? "—" : value.toString();
    }

    static String date(String value) {
        if (value == null) return text(null);
        try {
            return LocalDateTime.parse(value).format(DISPLAY_DATE);
        } catch (DateTimeParseException ignored) {
            return value;
        }
    }

    static String tags(List<TagDto> tags) {
        if (tags == null) return text(null);
        List<String> names = new ArrayList<>();
        for (TagDto tag : tags) {
            if (tag != null && tag.getName() != null) names.add(tag.getName());
        }
        return text(String.join(", ", names));
    }

    static String code(WalkRequestDto item) {
        return item.externalId() == null ? item.id() : item.externalId();
    }

    boolean canEdit(WalkRequestDto item) {
        return user != null && user.canWrite() && !item.archived() && !item.finished();
    }

    boolean canStartOrComplete(WalkRequestDto item) {
        return user != null && user.canWrite() && !item.archived() && item.walkerId() != null
                && (user.admin() || user.walker() && item.walkerId().equals(user.id()));
    }

    String status(RequestStatus status) {
        if (status == null) return text(null);
        return getString(switch (status) {
            case CREATED -> R.string.walk_created;
            case IN_PROGRESS -> R.string.walk_in_progress;
            case COMPLETED -> R.string.walk_completed;
            case CANCELLED -> R.string.walk_cancelled;
        });
    }

    String priority(RequestPriority priority) {
        if (priority == null) return text(null);
        return getString(switch (priority) {
            case LOW -> R.string.walk_low;
            case NORMAL -> R.string.walk_normal;
            case HIGH -> R.string.walk_high;
        });
    }
}

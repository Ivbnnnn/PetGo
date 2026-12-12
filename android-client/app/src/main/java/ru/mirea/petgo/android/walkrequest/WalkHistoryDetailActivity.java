package ru.mirea.petgo.android.walkrequest;

import android.os.Bundle;
import android.view.View;
import android.widget.EditText;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import retrofit2.Call;
import ru.mirea.petgo.android.R;

public final class WalkHistoryDetailActivity extends WalkActivity {
    static final String EDIT = "ru.mirea.petgo.EDIT_WALK_HISTORY";

    private String id;
    private WalkHistoryDto entry;
    private WalkRequestDto walk;
    private boolean autoEdit;
    private boolean loaded;
    private boolean busy;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        id = getIntent().getStringExtra(REQUEST_ID);
        if (id == null) {
            finish();
            return;
        }
        autoEdit = state == null ? getIntent().getBooleanExtra(EDIT, false) : state.getBoolean("autoEdit");
        setContentView(R.layout.activity_walk_history_detail);
        toolbar(R.string.walk_history);
        click(R.id.walk_history_edit, this::edit);
        load();
        currentUser(() -> {
            if (user.canWrite()) request(requests.get(id), result -> {
                walk = result;
                render();
            }, code -> {});
        });
    }

    @Override
    protected void onSaveInstanceState(Bundle state) {
        super.onSaveInstanceState(state);
        state.putBoolean("autoEdit", autoEdit);
    }

    private void load() {
        busy = true;
        render();
        request(history.forRequest(id), result -> {
            entry = result;
            busy = false;
            loaded = true;
            render();
        }, code -> {
            busy = false;
            loaded = code == 404;
            render();
            if (code != 404) error(code, this::load);
        });
    }

    private boolean owner() {
        return user != null && walk != null && user.id().equals(walk.ownerId());
    }

    private boolean walker() {
        return user != null && walk != null && user.id().equals(walk.walkerId());
    }

    private boolean canEditHistory() {
        return loaded && user != null && user.canWrite() && walk != null
                && walk.status() == RequestStatus.COMPLETED
                && (user.admin() || walker() || owner() && entry != null);
    }

    private void render() {
        show(R.id.walk_progress, busy);
        show(R.id.walk_empty, loaded && entry == null && !busy);
        show(R.id.walk_history_edit, !busy && canEditHistory());
        if (entry != null) {
            label(R.id.walk_detail_fields, getString(R.string.walk_history_detail_format,
                    walk == null ? text(entry.requestId()) : code(walk), text(entry.actualDuration()),
                    text(entry.route()), text(entry.ownerReview()), text(entry.walkerReview()),
                    text(entry.rating()), date(entry.completedAt())));
        }
        if (autoEdit && !busy && canEditHistory()) {
            autoEdit = false;
            edit();
        }
    }

    private void edit() {
        if (busy || !canEditHistory()) return;
        boolean actual = user.admin() || walker();
        boolean feedback = user.admin() || owner();
        WalkHistoryDto baseline = entry == null
                ? new WalkHistoryDto(null, id, walk.durationMinutes(), null, null, null, null, null)
                : entry;
        View form = getLayoutInflater().inflate(R.layout.dialog_walk_history_edit, null);
        EditText duration = fill(form, R.id.walk_actual_duration, baseline.actualDuration(), actual);
        fill(form, R.id.walk_route, baseline.route(), actual);
        fill(form, R.id.walk_walker_review, baseline.walkerReview(), actual);
        fill(form, R.id.walk_owner_review, baseline.ownerReview(), feedback);
        EditText rating = fill(form, R.id.walk_rating, baseline.rating(), feedback);

        var dialog = new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.walk_history_edit)
                .setView(form)
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(R.string.walk_save, null)
                .create();
        dialog.show();
        View save = dialog.getButton(androidx.appcompat.app.AlertDialog.BUTTON_POSITIVE);
        save.setOnClickListener(v -> {
            Integer minutes = actual ? integer(duration, 1, Integer.MAX_VALUE, false,
                    R.string.walk_duration_error) : baseline.actualDuration();
            Integer score = feedback ? integer(rating, 1, 5, true, R.string.walk_rating_error)
                    : baseline.rating();
            if (duration.getError() != null || rating.getError() != null || minutes == null) return;
            WalkHistoryApi.Write data = new WalkHistoryApi.Write(minutes,
                    actual ? nullable(form, R.id.walk_route) : baseline.route(),
                    feedback ? nullable(form, R.id.walk_owner_review) : baseline.ownerReview(),
                    actual ? nullable(form, R.id.walk_walker_review) : baseline.walkerReview(), score);
            Call<WalkHistoryDto> call = baseline.id() == null
                    ? history.saveForRequest(id, data) : history.update(baseline.id(), data);
            busy = true;
            save.setEnabled(false);
            dialog.setCancelable(false);
            dialog.getButton(androidx.appcompat.app.AlertDialog.BUTTON_NEGATIVE).setEnabled(false);
            request(call, updated -> {
                busy = false;
                entry = updated;
                dialog.dismiss();
                render();
            }, code -> {
                busy = false;
                save.setEnabled(true);
                dialog.setCancelable(true);
                dialog.getButton(androidx.appcompat.app.AlertDialog.BUTTON_NEGATIVE).setEnabled(true);
                new MaterialAlertDialogBuilder(this)
                        .setMessage(code == 0 ? getString(R.string.walk_network)
                                : ru.mirea.petgo.android.ui.common.UiFeedback.httpErrorMessage(code))
                        .setPositiveButton(android.R.string.ok, null).show();
            });
        });
    }

    private static EditText fill(View root, int id, Object value, boolean visible) {
        EditText edit = root.findViewById(id);
        edit.setText(value == null ? "" : value.toString());
        edit.setVisibility(visible ? View.VISIBLE : View.GONE);
        return edit;
    }

    private static String nullable(View form, int id) {
        String value = field(form, id);
        return value.isEmpty() ? null : value;
    }

    private Integer integer(EditText input, int min, int max, boolean optional, int error) {
        input.setError(null);
        String value = input.getText().toString().trim();
        if (optional && value.isEmpty()) return null;
        try {
            int number = Integer.parseInt(value);
            if (number >= min && number <= max) return number;
        } catch (NumberFormatException ignored) {
            // The field reports the same validation message for invalid or out-of-range numbers.
        }
        input.setError(getString(error));
        return null;
    }
}

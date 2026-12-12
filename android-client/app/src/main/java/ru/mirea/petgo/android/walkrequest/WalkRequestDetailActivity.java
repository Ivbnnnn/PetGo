package ru.mirea.petgo.android.walkrequest;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import androidx.activity.result.contract.ActivityResultContracts;

import java.util.function.Supplier;

import retrofit2.Call;
import ru.mirea.petgo.android.BuildConfig;
import ru.mirea.petgo.android.R;
import ru.mirea.petgo.android.note.NotesController;

public final class WalkRequestDetailActivity extends WalkActivity {
    private final PetNames petNames = new PetNames(this);
    private String id;
    private WalkRequestDto item;
    private NotesController notes;
    private boolean busy;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        id = getIntent().getStringExtra(REQUEST_ID);
        if (id == null) {
            finish();
            return;
        }
        setContentView(R.layout.activity_walk_detail);
        toolbar(R.string.walk_detail);
        if (state != null && state.getBoolean("changed")) setResult(RESULT_OK);
        var edit = registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
            if (result.getResultCode() == RESULT_OK) {
                changed = true;
                setResult(RESULT_OK);
                load();
            }
        });
        click(R.id.walk_edit, () -> edit.launch(intent(WalkRequestEditActivity.class)));
        click(R.id.walk_related_history, () -> openHistory(false));
        click(R.id.walk_start, () -> run(() -> requests.start(id), this::render));
        click(R.id.walk_complete, () -> confirm(R.string.walk_complete, R.string.walk_confirm_complete,
                () -> run(() -> requests.complete(id), updated -> {
                    render(updated);
                    openHistory(true);
                })));
        click(R.id.walk_cancel, () -> confirm(R.string.walk_cancel, R.string.walk_confirm_cancel,
                () -> run(() -> requests.cancel(id), this::render)));
        click(R.id.walk_archive, () -> confirm(R.string.walk_archive, R.string.walk_confirm_archive,
                () -> run(() -> requests.archive(id), ignored -> load())));
        click(R.id.walk_restore, () -> run(() -> requests.restore(id), ignored -> load()));
        click(R.id.walk_permanent, () -> confirm(R.string.walk_permanent, R.string.walk_confirm_permanent,
                () -> run(() -> requests.permanentDelete(id), ignored -> finish())));
        load();
        currentUser(() -> {
            if (item != null) render(item);
        });
    }

    private boolean changed;

    @Override
    protected void onSaveInstanceState(Bundle state) {
        super.onSaveInstanceState(state);
        state.putBoolean("changed", changed);
    }

    private Intent intent(Class<?> screen) {
        return new Intent(this, screen).putExtra(REQUEST_ID, id);
    }

    private void openHistory(boolean edit) {
        startActivity(intent(WalkHistoryDetailActivity.class).putExtra(WalkHistoryDetailActivity.EDIT, edit));
    }

    private void load() {
        busy = true;
        actions();
        request(requests.get(id), result -> {
            busy = false;
            render(result);
        }, code -> {
            busy = false;
            actions();
            error(code, this::load);
        });
    }

    private <T> void run(Supplier<Call<T>> action, java.util.function.Consumer<T> onSuccess) {
        if (busy) return;
        busy = true;
        actions();
        request(action.get(), result -> {
            busy = false;
            changed = true;
            setResult(RESULT_OK);
            onSuccess.accept(result);
        }, code -> {
            busy = false;
            actions();
            if (code == 409) {
                ru.mirea.petgo.android.ui.common.UiFeedback.showError(findViewById(android.R.id.content),
                        getString(R.string.walk_conflict), this::load);
            } else {
                error(code, null);
            }
        });
    }

    private void render(WalkRequestDto result) {
        item = result;
        label(R.id.walk_detail_code, code(item));
        renderFields();
        petNames.load(item.petId(), this::renderFields);
        actions();
        if (notes == null && user != null) {
            View block = findViewById(R.id.walk_notes_block);
            notes = new NotesController(this, id, user.canWrite() ? user.id() : null, user.admin());
            notes.attach(block);

            block.<androidx.recyclerview.widget.RecyclerView>findViewById(R.id.notesRecycler)
                    .setNestedScrollingEnabled(false);
            block.setVisibility(View.VISIBLE);
            notes.load();
        }
        if (notes != null) {
            findViewById(R.id.notesAddButton).setVisibility(
                    user.canWrite() && !item.archived() ? View.VISIBLE : View.GONE);
        }
    }

    private void renderFields() {
        label(R.id.walk_detail_fields, getString(R.string.walk_detail_fields_format, petNames.name(item.petId()),
                text(item.ownerName() == null ? item.ownerId() : item.ownerName()),
                text(item.walkerName() == null ? item.walkerId() : item.walkerName()),
                date(item.scheduledAt()), text(item.durationMinutes()), text(item.address()),
                text(item.description()), text(item.price()), status(item.status()), priority(item.priority()),
                yesNo(item.priority() == RequestPriority.HIGH), tags(item.tags()), date(item.createdAt()),
                date(item.updatedAt()), yesNo(item.archived()), text(item.districtId()), text(item.version())));
    }

    private String yesNo(boolean value) {
        return getString(value ? R.string.walk_yes : R.string.walk_no);
    }

    private void actions() {
        show(R.id.walk_progress, busy);
        boolean hasItem = item != null && !busy;
        boolean manage = hasItem && user != null && user.canWrite();
        boolean active = hasItem && !item.archived();
        show(R.id.walk_edit, active && canEdit(item));
        show(R.id.walk_cancel, active && canEdit(item));
        show(R.id.walk_start, active && item.status() == RequestStatus.CREATED && canStartOrComplete(item));
        show(R.id.walk_complete, active && item.status() == RequestStatus.IN_PROGRESS && canStartOrComplete(item));
        show(R.id.walk_archive, active && manage);
        show(R.id.walk_restore, manage && item.archived());
        show(R.id.walk_permanent, manage && item.archived() && user.admin()
                && BuildConfig.WALK_PERMANENT_DELETE_ENABLED);
        show(R.id.walk_related_history, hasItem && item.status() == RequestStatus.COMPLETED);
    }
}

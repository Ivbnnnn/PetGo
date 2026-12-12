package ru.mirea.petgo.android.walkrequest;

import android.app.Activity;
import android.os.Bundle;
import android.view.View;
import android.widget.EditText;

import androidx.activity.result.contract.ActivityResultContracts;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

import retrofit2.Call;
import ru.mirea.petgo.android.R;
import ru.mirea.petgo.android.pet.PetPickerContract;
import ru.mirea.petgo.android.ui.common.UiFeedback;
import ru.mirea.petgo.android.user.UserDto;

public final class WalkRequestEditActivity extends WalkActivity {
    private final PetNames petNames = new PetNames(this);
    private String id;
    private WalkRequestDto item;
    private Long version;
    private String originalScheduled;
    private String ownerId;
    private String ownerName;
    private String petId;
    private String petName;
    private String walkerId;
    private String walkerName;
    private boolean busy;
    private boolean valid;
    private boolean ready;
    private boolean draft;
    private boolean conflict;
    private boolean editable;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        id = getIntent().getStringExtra(REQUEST_ID);
        setContentView(R.layout.activity_walk_edit);
        toolbar(id == null ? R.string.walk_create : R.string.walk_edit);
        var pickPet = registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
            if (result.getResultCode() == Activity.RESULT_OK) {
                petId = PetPickerContract.getSelectedPetId(result.getData());
                petName = PetPickerContract.getSelectedPetName(result.getData());
                labels();
            }
        });
        click(R.id.walk_choose_pet, () -> {
            if (ownerId == null) message(R.string.walk_choose_owner_first);
            else pickPet.launch(PetPickerContract.createIntent(this, ownerId));
        });
        click(R.id.walk_choose_owner, () -> chooseUser("OWNER", 0, selected -> {
            if (!selected.id().equals(ownerId)) {
                petId = null;
                petName = null;
            }
            ownerId = selected.id();
            ownerName = selected.username();
            labels();
        }));
        click(R.id.walk_choose_walker, () -> chooseUser("WALKER", 0, selected -> {
            walkerId = selected.id();
            walkerName = selected.username();
            labels();
        }));
        click(R.id.walk_clear_walker, () -> {
            walkerId = null;
            walkerName = null;
            labels();
        });
        click(R.id.walk_save, this::save);
        if (state != null) {
            draft = state.getBoolean("draft");
            conflict = state.getBoolean("conflict");
            version = (Long) state.getSerializable("version");
            originalScheduled = state.getString("originalScheduled");
            ownerId = state.getString("ownerId");
            ownerName = state.getString("ownerName");
            petId = state.getString("petId");
            petName = state.getString("petName");
            walkerId = state.getString("walkerId");
            walkerName = state.getString("walkerName");
        }
        controls();
        currentUser(() -> {
            if (id != null) {
                load(!draft);
            } else if (user.canWrite() && (user.admin() || user.owner())) {
                if (!user.admin()) {
                    ownerId = user.id();
                    ownerName = user.username();
                }
                ready = true;
                editable = true;
                labels();
                controls();
            } else {
                error(403, null);
            }
        });
    }

    @Override
    protected void onSaveInstanceState(Bundle state) {
        super.onSaveInstanceState(state);
        state.putBoolean("draft", ready || draft);
        state.putBoolean("conflict", conflict);
        state.putSerializable("version", version);
        state.putString("originalScheduled", originalScheduled);
        state.putString("ownerId", ownerId);
        state.putString("ownerName", ownerName);
        state.putString("petId", petId);
        state.putString("petName", petName);
        state.putString("walkerId", walkerId);
        state.putString("walkerName", walkerName);
    }

    private void load(boolean replaceDraft) {
        busy = true;
        controls();
        request(requests.get(id), result -> {
            item = result;
            editable = canEdit(item);
            busy = false;
            ready = true;
            if (replaceDraft || version == null) {
                conflict = false;
                version = item.version();
                originalScheduled = item.scheduledAt();
                ownerId = item.ownerId();
                ownerName = item.ownerName();
                petId = item.petId();
                petName = null;
                walkerId = item.walkerId();
                walkerName = item.walkerName();
                fill(R.id.walk_scheduled, item.scheduledAt());
                fill(R.id.walk_duration, item.durationMinutes());
                fill(R.id.walk_address, item.address());
                fill(R.id.walk_description, item.description());
                fill(R.id.walk_price, item.price());
                fill(R.id.walk_walker_uuid, item.walkerId());
            } else if (!java.util.Objects.equals(version, item.version())) {
                conflict = true;
            }
            labels();
            controls();
            petNames.load(petId, this::labels);
            if (!editable) message(R.string.walk_edit_unavailable);
            else if (conflict) conflictDialog();
        }, code -> {
            busy = false;
            controls();
            error(code, () -> load(replaceDraft));
        });
    }

    private void chooseUser(String role, int page, Consumer<UserDto> selected) {
        if (user == null || !user.admin() || busy) return;
        request(users.list(page, PAGE_SIZE, "username,asc"), result -> {
            List<UserDto> matches = new ArrayList<>();
            for (UserDto entry : result.items()) {
                if (entry.enabled() && role.equals(entry.role())) matches.add(entry);
            }
            CharSequence[] names = new CharSequence[matches.size()];
            for (int i = 0; i < names.length; i++) names[i] = matches.get(i).username();
            MaterialAlertDialogBuilder dialog = new MaterialAlertDialogBuilder(this)
                    .setTitle(role.equals("OWNER") ? R.string.walk_choose_owner : R.string.walk_choose_walker)
                    .setNegativeButton(android.R.string.cancel, null);
            if (names.length == 0) dialog.setMessage(R.string.walk_no_users);
            else dialog.setItems(names, (d, index) -> selected.accept(matches.get(index)));
            if (page > 0) dialog.setNeutralButton(R.string.walk_previous,
                    (d, index) -> chooseUser(role, page - 1, selected));
            if (result.hasNext()) dialog.setPositiveButton(R.string.walk_next,
                    (d, index) -> chooseUser(role, page + 1, selected));
            dialog.show();
        }, code -> error(code, () -> chooseUser(role, page, selected)));
    }

    private void labels() {
        label(R.id.walk_edit_owner, getString(R.string.walk_owner_value,
                text(ownerName == null ? ownerId : ownerName)));
        label(R.id.walk_edit_pet, getString(R.string.walk_pet_value,
                petName == null ? petNames.name(petId) : petName));
        label(R.id.walk_edit_walker, getString(R.string.walk_walker_value,
                text(walkerName == null ? walkerId : walkerName)));
        show(R.id.walk_clear_walker, ready && editable && !busy && id == null
                && user != null && user.admin() && walkerId != null);
        label(R.id.walk_edit_status, getString(R.string.walk_status_value,
                status(item == null ? RequestStatus.CREATED : item.status())));
        label(R.id.walk_edit_tags, getString(R.string.walk_tags_value, tags(item == null ? null : item.tags())));
    }

    private void controls() {
        boolean enabled = ready && !busy && editable;
        show(R.id.walk_progress, busy || user == null);
        show(R.id.walk_edit_fields, ready);
        show(R.id.walk_choose_owner, enabled && id == null && user.admin());
        show(R.id.walk_choose_pet, enabled && id == null);
        show(R.id.walk_choose_walker, enabled && user.admin());
        show(R.id.walk_walker_uuid, ready && user != null && !user.admin());
        show(R.id.walk_edit_walker, ready && user != null && user.admin());
        show(R.id.walk_save, enabled);
        show(R.id.walk_conflict_reload, ready && !busy && conflict);
        click(R.id.walk_conflict_reload, this::conflictDialog);
    }

    private void save() {
        if (busy || !ready || !editable) return;
        if (conflict) {
            conflictDialog();
            return;
        }
        valid = true;
        View form = findViewById(R.id.walk_edit_fields);
        int[] fields = {R.id.walk_scheduled, R.id.walk_duration, R.id.walk_address,
                R.id.walk_price, R.id.walk_walker_uuid};
        for (int field : fields) ((EditText) findViewById(field)).setError(null);

        String scheduled = field(form, R.id.walk_scheduled).replace(' ', 'T');
        try {
            LocalDateTime value = LocalDateTime.parse(scheduled);
            boolean unchanged = originalScheduled != null && value.equals(LocalDateTime.parse(originalScheduled));
            if (!unchanged && value.isBefore(LocalDateTime.now())) {
                invalid(R.id.walk_scheduled, R.string.walk_future_error);
            }
            scheduled = unchanged ? null : value.toString();
        } catch (DateTimeParseException ignored) {
            invalid(R.id.walk_scheduled, R.string.walk_datetime_error);
        }
        int duration = 0;
        try {
            duration = Integer.parseInt(field(form, R.id.walk_duration));
            if (duration < 1) invalid(R.id.walk_duration, R.string.walk_duration_error);
        } catch (NumberFormatException ignored) {
            invalid(R.id.walk_duration, R.string.walk_duration_error);
        }
        String address = field(form, R.id.walk_address);
        if (address.isEmpty() || address.length() > 200) invalid(R.id.walk_address, R.string.walk_address_error);
        BigDecimal price = null;
        try {
            price = money(field(form, R.id.walk_price));
        } catch (NumberFormatException ignored) {
            invalid(R.id.walk_price, R.string.walk_price_error);
        }
        String walker = walkerId;
        if (!user.admin()) {
            String input = field(form, R.id.walk_walker_uuid);
            walker = null;
            if (input.isEmpty() && id != null && walkerId != null) {
                invalid(R.id.walk_walker_uuid, R.string.walk_walker_required_on_update);
            }
            if (!input.isEmpty()) {
                try {
                    walker = UUID.fromString(input).toString();
                } catch (IllegalArgumentException ignored) {
                    invalid(R.id.walk_walker_uuid, R.string.walk_uuid_error);
                }
            }
        }
        if (id == null && (ownerId == null || petId == null)) {
            message(R.string.walk_owner_pet_required);
            return;
        }
        if (!valid) return;
        if (id != null && version == null) {
            message(R.string.walk_version_missing);
            return;
        }
        String description = field(form, R.id.walk_description);
        Call<WalkRequestDto> call = id == null
                ? requests.create(new WalkRequestApi.Create(petId, ownerId, walker, scheduled,
                        duration, address, description, price))
                : requests.update(id, new WalkRequestApi.Update(version, walker, scheduled,
                        duration, address, description, price));
        busy = true;
        controls();
        request(call, updated -> {
            setResult(RESULT_OK);
            finish();
        }, code -> {
            busy = false;
            if (code == 409 && id != null) {
                conflict = true;
                controls();
                conflictDialog();
            } else {
                controls();
                error(code, null);
            }
        });
    }

    private void conflictDialog() {
        UiFeedback.confirmAction(this, getString(R.string.walk_conflict_title),
                getString(R.string.walk_conflict_body), getString(R.string.walk_reload),
                () -> load(true));
    }

    private void fill(int id, Object value) {
        ((EditText) findViewById(id)).setText(value == null ? "" : value.toString());
    }

    private void invalid(int id, int message) {
        ((EditText) findViewById(id)).setError(getString(message));
        valid = false;
    }
}

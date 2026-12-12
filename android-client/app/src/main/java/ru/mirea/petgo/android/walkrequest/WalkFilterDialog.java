package ru.mirea.petgo.android.walkrequest;

import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.Spinner;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Function;

import ru.mirea.petgo.android.R;
import ru.mirea.petgo.android.network.ApiClient;
import ru.mirea.petgo.android.tag.TagApi;

final class WalkFilterDialog {
    private final WalkActivity activity;
    private final View form;
    private boolean valid = true;

    private WalkFilterDialog(WalkActivity activity, WalkRequestFilters filters) {
        this.activity = activity;
        form = activity.getLayoutInflater().inflate(R.layout.dialog_walk_filters, null);
        fill(R.id.walk_filter_pet, filters.petId);
        fill(R.id.walk_filter_owner, filters.ownerId);
        fill(R.id.walk_filter_walker, filters.walkerId);
        fill(R.id.walk_filter_tag, filters.tagId);
        fill(R.id.walk_filter_from, filters.dateFrom == null ? null : filters.dateFrom.toLocalDate());
        fill(R.id.walk_filter_to, filters.dateTo == null ? null : filters.dateTo.toLocalDate());
        fill(R.id.walk_filter_min, filters.minPrice);
        fill(R.id.walk_filter_max, filters.maxPrice);
        fill(R.id.walk_filter_price, filters.priceValue);
        spinner(R.id.walk_filter_status, R.array.walk_statuses, index(filters.status));
        spinner(R.id.walk_filter_priority, R.array.walk_priorities, index(filters.priority));
        spinner(R.id.walk_filter_flag, R.array.walk_tri_state, index(filters.isPriority));
        spinner(R.id.walk_filter_archived, R.array.walk_archived_options, index(filters.isArchived));
        spinner(R.id.walk_filter_operation, R.array.walk_price_operations, index(filters.priceOperation));
        spinner(R.id.walk_filter_sort, R.array.walk_sorts, filters.sort.ordinal());
        form.findViewById(R.id.walk_pick_filter_tag).setOnClickListener(v -> chooseTag());
    }

    static void show(WalkActivity activity, WalkRequestFilters current, Consumer<WalkRequestFilters> apply) {
        WalkFilterDialog editor = new WalkFilterDialog(activity, current);
        var dialog = new MaterialAlertDialogBuilder(activity)
                .setTitle(R.string.walk_filters)
                .setView(editor.form)
                .setNegativeButton(android.R.string.cancel, null)
                .setNeutralButton(R.string.walk_reset, (d, which) -> apply.accept(new WalkRequestFilters()))
                .setPositiveButton(R.string.walk_apply, null)
                .create();
        dialog.show();
        dialog.getButton(androidx.appcompat.app.AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            WalkRequestFilters result = editor.read();
            if (editor.valid) {
                dialog.dismiss();
                apply.accept(result);
            }
        });
    }

    private void chooseTag() {
        activity.request(ApiClient.create(TagApi.class).list(), tags -> {
            if (!form.isAttachedToWindow()) return;
            if (tags.isEmpty()) {
                activity.message(R.string.walk_no_tags);
                return;
            }
            CharSequence[] names = new CharSequence[tags.size()];
            for (int i = 0; i < tags.size(); i++) names[i] = tags.get(i).getName();
            new MaterialAlertDialogBuilder(activity)
                    .setTitle(R.string.walk_pick_tag)
                    .setItems(names, (dialog, index) -> fill(R.id.walk_filter_tag, tags.get(index).getId()))
                    .setNegativeButton(android.R.string.cancel, null)
                    .show();
        }, code -> activity.error(code, null));
    }

    private WalkRequestFilters read() {
        valid = true;
        WalkRequestFilters result = new WalkRequestFilters();
        result.petId = optional(R.id.walk_filter_pet, UUID::fromString, R.string.walk_uuid_error);
        result.ownerId = optional(R.id.walk_filter_owner, UUID::fromString, R.string.walk_uuid_error);
        result.walkerId = optional(R.id.walk_filter_walker, UUID::fromString, R.string.walk_uuid_error);
        result.tagId = optional(R.id.walk_filter_tag, UUID::fromString, R.string.walk_uuid_error);
        result.status = selected(R.id.walk_filter_status, RequestStatus.values());
        result.priority = selected(R.id.walk_filter_priority, RequestPriority.values());
        result.isPriority = selected(R.id.walk_filter_flag, new Boolean[]{true, false});
        result.isArchived = selected(R.id.walk_filter_archived, new Boolean[]{true, false});
        result.dateFrom = optional(R.id.walk_filter_from, s -> LocalDate.parse(s).atStartOfDay(),
                R.string.walk_date_error);
        result.dateTo = optional(R.id.walk_filter_to, s -> LocalDate.parse(s).atTime(LocalTime.MAX.withNano(999_999_000)),
                R.string.walk_date_error);
        result.minPrice = price(R.id.walk_filter_min);
        result.maxPrice = price(R.id.walk_filter_max);
        result.priceValue = price(R.id.walk_filter_price);
        result.priceOperation = selected(R.id.walk_filter_operation, WalkRequestFilters.PriceOperation.values());
        result.sort = WalkRequestFilters.Sort.values()[position(R.id.walk_filter_sort)];
        if (result.dateFrom != null && result.dateTo != null && result.dateFrom.isAfter(result.dateTo)) {
            invalid(R.id.walk_filter_to, R.string.walk_date_range_error);
        }
        if (result.minPrice != null && result.maxPrice != null
                && result.minPrice.compareTo(result.maxPrice) > 0) {
            invalid(R.id.walk_filter_max, R.string.walk_price_range_error);
        }
        if ((result.priceOperation == null) != (result.priceValue == null)) {
            invalid(R.id.walk_filter_price, R.string.walk_compare_error);
        }
        return result;
    }

    private BigDecimal price(int id) {
        return optional(id, WalkActivity::money, R.string.walk_price_error);
    }

    private <T> T optional(int id, Function<String, T> parse, int message) {
        EditText edit = form.findViewById(id);
        edit.setError(null);
        String value = WalkActivity.field(form, id);
        if (value.isEmpty()) return null;
        try {
            return parse.apply(value);
        } catch (IllegalArgumentException | DateTimeParseException ignored) {
            invalid(id, message);
            return null;
        }
    }

    private void invalid(int id, int message) {
        ((EditText) form.findViewById(id)).setError(activity.getString(message));
        valid = false;
    }

    private void fill(int id, Object value) {
        if (value != null) ((EditText) form.findViewById(id)).setText(value.toString());
    }

    private void spinner(int id, int entries, int selection) {
        Spinner spinner = form.findViewById(id);
        ArrayAdapter<CharSequence> adapter = ArrayAdapter.createFromResource(
                activity, entries, android.R.layout.simple_spinner_item);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinner.setAdapter(adapter);
        spinner.setSelection(selection);
    }

    private int position(int id) {
        return ((Spinner) form.findViewById(id)).getSelectedItemPosition();
    }

    private <T> T selected(int id, T[] values) {
        int position = position(id);
        return position == 0 ? null : values[position - 1];
    }

    private static int index(Enum<?> value) {
        return value == null ? 0 : value.ordinal() + 1;
    }

    private static int index(Boolean value) {
        return value == null ? 0 : value ? 1 : 2;
    }
}

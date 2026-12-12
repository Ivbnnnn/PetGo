package ru.mirea.petgo.android.walkrequest;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;

import androidx.activity.result.contract.ActivityResultContracts;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import retrofit2.Call;
import ru.mirea.petgo.android.R;
import ru.mirea.petgo.android.bulk.BulkActionsDialog;
import ru.mirea.petgo.android.csv.CsvExportHelper;
import ru.mirea.petgo.android.csv.ImportMode;
import ru.mirea.petgo.android.csv.ImportPreviewActivity;
import ru.mirea.petgo.android.network.ApiClient;
import ru.mirea.petgo.android.tag.TagApi;
import ru.mirea.petgo.android.ui.common.UiFeedback;

public final class WalkRequestListActivity extends WalkActivity {
    private final List<WalkRequestDto> items = new ArrayList<>();
    private final Set<String> selected = new LinkedHashSet<>();
    private final PetNames petNames = new PetNames(this);
    private WalkRequestFilters filters = new WalkRequestFilters();
    private androidx.activity.result.ActivityResultLauncher<Intent> detail;
    private WalkRowsAdapter<WalkRequestDto> adapter;
    private SwipeRefreshLayout refresh;
    private RecyclerView recycler;
    private Call<WalkPage<WalkRequestDto>> pending;
    private int page;
    private boolean hasNext;
    private Map<String, String> exportQuery;
    private ImportMode importMode;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_walk_list);
        toolbar(R.string.walk_requests);
        if (state != null) {
            filters = (WalkRequestFilters) state.getSerializable("filters");
            page = state.getInt("page");
            Bundle query = state.getBundle("export");
            if (query != null) {
                exportQuery = new LinkedHashMap<>();
                for (String key : query.keySet()) exportQuery.put(key, query.getString(key));
            }
            importMode = (ImportMode) state.getSerializable("import");
            List<String> savedSelection = state.getStringArrayList("selected");
            if (savedSelection != null) selected.addAll(savedSelection);
        }
        int initialPage = page;
        refresh = findViewById(R.id.walk_refresh);
        recycler = findViewById(R.id.walk_recycler);
        recycler.setLayoutManager(new LinearLayoutManager(this));
        adapter = new WalkRowsAdapter<>(items, this::bind);
        recycler.setAdapter(adapter);

        detail = registerForActivityResult(new ActivityResultContracts.StartActivityForResult(),
                result -> { if (result.getResultCode() == RESULT_OK) load(page); });
        var export = registerForActivityResult(new ActivityResultContracts.CreateDocument("text/csv"), uri -> {
            if (uri == null) return;
            new CsvExportHelper(this).exportTo(exportQuery, uri, new CsvExportHelper.OnFinished() {
                @Override public void onExported() { if (!isDestroyed()) message(R.string.walk_exported); }

                @Override public void onError(String error) {
                    if (!isDestroyed()) UiFeedback.showMessage(findViewById(android.R.id.content), error);
                }
            });
        });
        var preview = registerForActivityResult(new ActivityResultContracts.StartActivityForResult(),
                result -> { if (result.getResultCode() == RESULT_OK) load(0); });
        var pickCsv = registerForActivityResult(new ActivityResultContracts.OpenDocument(), uri -> {
            if (uri == null || importMode == null) return;
            Intent intent = new Intent(this, ImportPreviewActivity.class);
            intent.setData(uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            intent.putExtra(ImportPreviewActivity.EXTRA_FILE_URI, uri.toString());
            intent.putExtra(ImportPreviewActivity.EXTRA_MODE, importMode.name());
            preview.launch(intent);
        });

        EditText search = findViewById(R.id.walk_search);
        search.setText(filters.search);
        Runnable runSearch = () -> {
            filters.search = search.getText().toString().trim();
            applyFilters();
        };
        search.setOnEditorActionListener((view, action, event) -> {
            if (action != EditorInfo.IME_ACTION_SEARCH) return false;
            runSearch.run();
            return true;
        });
        click(R.id.walk_run_search, runSearch);
        click(R.id.walk_open_filters, () -> WalkFilterDialog.show(this, filters, next -> {
            next.search = search.getText().toString().trim();
            filters = next;
            applyFilters();
        }));
        click(R.id.walk_create, () -> detail.launch(new Intent(this, WalkRequestEditActivity.class)));
        click(R.id.walk_previous, () -> load(page - 1));
        click(R.id.walk_next, () -> load(page + 1));
        click(R.id.walk_bulk, this::bulk);
        click(R.id.walk_export, () -> {
            exportQuery = filters.toQuery();
            export.launch("petgo-walks.csv");
        });
        click(R.id.walk_import, () -> new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.walk_import)
                .setItems(R.array.walk_import_modes, (dialog, index) -> {
                    importMode = ImportMode.values()[index];
                    pickCsv.launch(new String[]{"text/*", "application/csv", "application/vnd.ms-excel"});
                }).show());
        refresh.setOnRefreshListener(() -> load(page));

        setPaging(false);
        load(initialPage);
        currentUser(() -> {
            show(R.id.walk_create, user.canWrite() && (user.admin() || user.owner()));
            show(R.id.walk_import, user.canWrite());
            show(R.id.walk_export, user.canWrite());
            updateSelection();
            adapter.notifyDataSetChanged();
        });
    }

    @Override
    protected void onSaveInstanceState(Bundle state) {
        super.onSaveInstanceState(state);
        state.putSerializable("filters", filters);
        if (exportQuery != null) {
            Bundle query = new Bundle();
            exportQuery.forEach(query::putString);
            state.putBundle("export", query);
        }
        state.putSerializable("import", importMode);
        state.putInt("page", page);
        state.putStringArrayList("selected", new ArrayList<>(selected));
    }

    private void applyFilters() {
        page = 0;
        hasNext = false;
        items.clear();
        adapter.notifyDataSetChanged();
        show(R.id.walk_empty, false);
        selected.clear();
        updateSelection();
        load(0);
    }

    private void load(int wantedPage) {
        if (wantedPage < 0) return;
        if (pending != null) pending.cancel();
        refresh.setRefreshing(true);
        setPaging(false);
        pending = requests.list(filters.toPageQuery(wantedPage, PAGE_SIZE));
        request(pending, result -> {
            if (wantedPage > 0 && result.items().isEmpty() && wantedPage >= result.totalPages()) {
                load(Math.max(0, result.totalPages() - 1));
                return;
            }
            pending = null;
            refresh.setRefreshing(false);
            page = result.number();
            hasNext = result.hasNext();
            items.clear();
            items.addAll(result.items());
            adapter.notifyDataSetChanged();
            for (WalkRequestDto item : items) {
                petNames.load(item.petId(), adapter::notifyDataSetChanged);
            }
            show(R.id.walk_empty, items.isEmpty());
            label(R.id.walk_page, getString(R.string.walk_page_number, page + 1));
            if (!items.isEmpty()) recycler.scrollToPosition(0);
            setPaging(true);
        }, code -> {
            pending = null;
            refresh.setRefreshing(false);
            setPaging(true);
            error(code, () -> load(wantedPage));
        });
    }

    private void setPaging(boolean enabled) {
        findViewById(R.id.walk_previous).setEnabled(enabled && page > 0);
        findViewById(R.id.walk_next).setEnabled(enabled && hasNext);
    }

    private void bind(WalkRowsAdapter.Holder row, WalkRequestDto item) {
        row.title.setText(code(item));
        row.itemView.setOnClickListener(v -> detail.launch(new Intent(this, WalkRequestDetailActivity.class)
                .putExtra(REQUEST_ID, item.id())));
        row.detail.setText(getString(R.string.walk_list_row, petNames.name(item.petId()),
                text(item.ownerName()), text(item.walkerName()), date(item.scheduledAt()),
                status(item.status()), priority(item.priority()), text(item.price()), tags(item.tags())));
        if (user != null && user.canWrite()) {
            row.selection.setVisibility(View.VISIBLE);
            row.selection.setContentDescription(getString(R.string.walk_select_request, code(item)));
            row.selection.setChecked(selected.contains(item.id()));
            row.selection.setOnCheckedChangeListener((button, checked) -> {
                if (checked) selected.add(item.id());
                else selected.remove(item.id());
                updateSelection();
            });
        }
    }

    private void updateSelection() {
        show(R.id.walk_bulk, user != null && user.canWrite() && !selected.isEmpty());
        label(R.id.walk_bulk, getString(R.string.walk_bulk_count, selected.size()));
    }

    private void bulk() {
        BulkActionsDialog.show(this, new ArrayList<>(selected), onTags ->
                request(ApiClient.create(TagApi.class).list(), tags -> {
                    List<BulkActionsDialog.TagOption> options = new ArrayList<>();
                    for (var tag : tags) {
                        options.add(new BulkActionsDialog.TagOption(tag.getId(), tag.getName()));
                    }
                    onTags.onTags(options);
                }, code -> error(code, null)), () -> {
                    selected.clear();
                    updateSelection();
                    load(page);
                });
    }
}

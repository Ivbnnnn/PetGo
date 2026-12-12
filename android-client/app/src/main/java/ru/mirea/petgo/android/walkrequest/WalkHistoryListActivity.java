package ru.mirea.petgo.android.walkrequest;

import android.content.Intent;
import android.os.Bundle;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import java.util.ArrayList;
import java.util.List;

import retrofit2.Call;
import ru.mirea.petgo.android.R;

public final class WalkHistoryListActivity extends WalkActivity {
    private final List<WalkHistoryDto> items = new ArrayList<>();
    private WalkRowsAdapter<WalkHistoryDto> adapter;
    private SwipeRefreshLayout refresh;
    private Call<WalkPage<WalkHistoryDto>> pending;
    private int page;
    private boolean hasNext;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_walk_history_list);
        toolbar(R.string.walk_history);
        page = state == null ? 0 : state.getInt("page");
        refresh = findViewById(R.id.walk_refresh);
        RecyclerView recycler = findViewById(R.id.walk_recycler);
        recycler.setLayoutManager(new LinearLayoutManager(this));
        adapter = new WalkRowsAdapter<>(items, (row, item) -> {
            row.title.setText(date(item.completedAt()));
            row.detail.setText(getString(R.string.walk_history_row,
                    text(item.requestId()), text(item.actualDuration()), text(item.rating())));
            row.itemView.setOnClickListener(v -> startActivity(
                    new Intent(this, WalkHistoryDetailActivity.class).putExtra(REQUEST_ID, item.requestId())));
        });
        recycler.setAdapter(adapter);
        click(R.id.walk_previous, () -> load(page - 1));
        click(R.id.walk_next, () -> load(page + 1));
        refresh.setOnRefreshListener(() -> load(page));
    }

    @Override
    protected void onResume() {
        super.onResume();
        load(page);
    }

    @Override
    protected void onSaveInstanceState(Bundle state) {
        super.onSaveInstanceState(state);
        state.putInt("page", page);
    }

    private void load(int wanted) {
        if (wanted < 0) return;
        if (pending != null) pending.cancel();
        refresh.setRefreshing(true);
        paging(false);
        pending = history.list(wanted, PAGE_SIZE);
        request(pending, result -> {
            if (wanted > 0 && result.items().isEmpty() && wanted >= result.totalPages()) {
                load(Math.max(0, result.totalPages() - 1));
                return;
            }
            pending = null;
            page = result.number();
            hasNext = result.hasNext();
            items.clear();
            items.addAll(result.items());
            adapter.notifyDataSetChanged();
            refresh.setRefreshing(false);
            show(R.id.walk_empty, items.isEmpty());
            label(R.id.walk_page, getString(R.string.walk_page_number, page + 1));
            paging(true);
        }, code -> {
            pending = null;
            refresh.setRefreshing(false);
            paging(true);
            error(code, () -> load(wanted));
        });
    }

    private void paging(boolean enabled) {
        findViewById(R.id.walk_previous).setEnabled(enabled && page > 0);
        findViewById(R.id.walk_next).setEnabled(enabled && hasNext);
    }
}

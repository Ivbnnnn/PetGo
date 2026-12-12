package ru.mirea.petgo.android.auth;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Collections;
import java.util.List;

import ru.mirea.petgo.android.R;
import ru.mirea.petgo.android.ui.common.UiFeedback;
import ru.mirea.petgo.android.user.UserDto;

public abstract class AdminListActivity<T> extends AccountActivity {
    protected static final int PAGE_SIZE = 20;
    private static final DateTimeFormatter DATE = DateTimeFormatter
            .ofPattern("dd.MM.yyyy HH:mm:ss").withZone(ZoneId.systemDefault());

    private final Rows rows = new Rows();
    private RecyclerView list;
    private SwipeRefreshLayout refresh;
    private EditText search;
    private int page;
    private boolean hasNext;
    protected String query = "";

    @Override
    protected boolean adminOnly() { return true; }

    @Override
    protected void setup(UserDto user) {
        setContentView(R.layout.activity_admin_list);
        search = findViewById(R.id.accountSearch);
        list = findViewById(R.id.accountList);
        list.setLayoutManager(new LinearLayoutManager(this));
        list.setAdapter(rows);
        refresh = findViewById(R.id.accountRefresh);
        refresh.setOnRefreshListener(this::restart);
        findViewById(R.id.runSearch).setOnClickListener(v -> restart());
        search.setOnEditorActionListener((v, action, event) -> {
            if (action != EditorInfo.IME_ACTION_SEARCH) return false;
            restart();
            return true;
        });
        findViewById(R.id.previousPage).setOnClickListener(v -> load(page - 1));
        findViewById(R.id.nextPage).setOnClickListener(v -> load(page + 1));
        findViewById(R.id.retryPage).setOnClickListener(v -> restart());
        configure();
        restart();
    }

    protected abstract void configure();
    protected abstract void load(int number);
    protected abstract void bind(View row, T item);

    protected void setTitleAndHint(int title, int hint) {
        UiFeedback.setupToolbar(this, findViewById(R.id.accountToolbar), getString(title));
        search.setHint(hint);
    }

    protected void restart() {
        query = search.getText().toString().trim();
        page = 0;
        hasNext = false;
        rows.items = Collections.emptyList();
        rows.notifyDataSetChanged();
        load(0);
    }

    protected void showPage(int number, List<T> items, boolean more) {
        page = number;
        hasNext = more;
        rows.items = items;
        rows.notifyDataSetChanged();
        list.scrollToPosition(0);
        TextView label = findViewById(R.id.pageLabel);
        label.setText(getString(R.string.page_label, page + 1));
        setLoading(false);
        findViewById(R.id.emptyPage).setVisibility(items.isEmpty() ? View.VISIBLE : View.GONE);
    }

    @Override
    protected void setLoading(boolean loading) {
        super.setLoading(loading);
        if (!loading) refresh.setRefreshing(false);
        findViewById(R.id.retryPage).setVisibility(View.GONE);
        findViewById(R.id.emptyPage).setVisibility(View.GONE);
        findViewById(R.id.previousPage).setEnabled(!loading && page > 0);
        findViewById(R.id.nextPage).setEnabled(!loading && hasNext);
    }

    @Override
    protected void showError(int code) {
        super.showError(code);
        findViewById(R.id.retryPage).setVisibility(View.VISIBLE);
        if (code == 403) finish();
    }

    protected static String date(String value) {
        if (value == null) return "—";
        try {
            return DATE.format(Instant.parse(value));
        } catch (DateTimeParseException invalid) {
            return value;
        }
    }

    protected static void text(View row, int id, String value) {
        TextView field = row.findViewById(id);
        field.setText(value);
        field.setVisibility(value == null || value.isEmpty() ? View.GONE : View.VISIBLE);
    }

    private class Rows extends RecyclerView.Adapter<RowHolder> {
        List<T> items = Collections.emptyList();

        @NonNull
        @Override
        public RowHolder onCreateViewHolder(@NonNull ViewGroup parent, int type) {
            return new RowHolder(LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_admin, parent, false));
        }

        @Override
        public void onBindViewHolder(@NonNull RowHolder holder, int position) {
            bind(holder.itemView, items.get(position));
        }

        @Override
        public int getItemCount() { return items.size(); }
    }

    private static class RowHolder extends RecyclerView.ViewHolder {
        RowHolder(View view) { super(view); }
    }
}

package ru.mirea.petgo.android.audit;

import android.view.View;
import android.widget.Button;

import ru.mirea.petgo.android.R;
import ru.mirea.petgo.android.auth.AdminListActivity;
import ru.mirea.petgo.android.network.ApiClient;

public class AuditActivity extends AdminListActivity<AuditEvent> {
    private final AuditApi api = ApiClient.create(AuditApi.class);
    private boolean newestFirst = true;

    @Override
    protected void configure() {
        setTitleAndHint(R.string.audit, R.string.audit_search);
        Button sort = findViewById(R.id.sortAudit);
        sort.setVisibility(View.VISIBLE);
        sort.setOnClickListener(v -> {
            newestFirst = !newestFirst;
            sort.setText(newestFirst ? R.string.newest_first : R.string.oldest_first);
            restart();
        });
    }

    @Override
    protected void load(int number) {
        String sort = newestFirst ? "occurredAt,desc" : "occurredAt,asc";
        request(api.list(query, number, PAGE_SIZE, sort), result ->
                showPage(result.number(), result.items(), result.hasNext()));
    }

    @Override
    protected void bind(View row, AuditEvent event) {
        text(row, R.id.rowTitle, event.action);
        text(row, R.id.rowSubtitle, date(event.occurredAt));
        text(row, R.id.rowInfo, event.description);
        String detail = getString(R.string.audit_detail, event.entityType,
                event.entityId == null ? "—" : event.entityId,
                event.actorId == null ? "—" : event.actorId);
        if (event.correlationId != null && !event.correlationId.isEmpty()) {
            detail += getString(R.string.correlation, event.correlationId);
        }
        text(row, R.id.rowDetail, detail);
    }
}

package ru.mirea.petgo.android.analytics;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;

import java.util.Calendar;
import java.util.Locale;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

import ru.mirea.petgo.android.R;
import ru.mirea.petgo.android.network.ApiClient;
import ru.mirea.petgo.android.ui.common.UiFeedback;

public class AnalyticsActivity extends AppCompatActivity {

    private AnalyticsApi api;

    private SwipeRefreshLayout swipeRefresh;
    private View content;
    private View errorContainer;
    private ProgressBar progress;
    private TextView errorText;

    private MaterialButton periodButton;
    private MaterialButton refreshButton;

    private TextView totalValue, activeValue, archivedValue, inPeriodValue;
    private TextView avgPriceValue, revenueValue, minPriceValue, maxPriceValue, ratingValue;

    private AnalyticsGroupAdapter statusAdapter, priorityAdapter;
    private AnalyticsGroupAdapter topPetsAdapter, topOwnersAdapter, topWalkersAdapter, byDistrictAdapter;

    private String fromDate;
    private String toDate;

    private Call<AnalyticsSummary> activeCall;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_analytics);

        api = ApiClient.create(AnalyticsApi.class);

        MaterialToolbar toolbar = findViewById(R.id.analyticsToolbar);
        UiFeedback.setupToolbar(this, toolbar, "Аналитика");

        swipeRefresh = findViewById(R.id.analyticsSwipeRefresh);
        content = findViewById(R.id.analyticsContent);
        errorContainer = findViewById(R.id.analyticsErrorContainer);
        progress = findViewById(R.id.analyticsProgress);
        errorText = findViewById(R.id.analyticsErrorText);

        periodButton = findViewById(R.id.analyticsPeriodButton);
        refreshButton = findViewById(R.id.analyticsRefreshButton);

        bindMetric(R.id.analyticsCardTotal, "Всего заявок", v -> totalValue = v);
        bindMetric(R.id.analyticsCardActive, "Активных", v -> activeValue = v);
        bindMetric(R.id.analyticsCardArchived, "В архиве", v -> archivedValue = v);
        bindMetric(R.id.analyticsCardInPeriod, "В периоде", v -> inPeriodValue = v);
        bindMetric(R.id.analyticsCardAvgPrice, "Средняя цена", v -> avgPriceValue = v);
        bindMetric(R.id.analyticsCardRevenue, "Выручка", v -> revenueValue = v);
        bindMetric(R.id.analyticsCardMinPrice, "Мин. цена", v -> minPriceValue = v);
        bindMetric(R.id.analyticsCardMaxPrice, "Макс. цена", v -> maxPriceValue = v);
        bindMetric(R.id.analyticsCardRating, "Средняя оценка", v -> ratingValue = v);

        statusAdapter = bindGroupList(R.id.analyticsStatusRecycler);
        priorityAdapter = bindGroupList(R.id.analyticsPriorityRecycler);
        topPetsAdapter = bindGroupList(R.id.analyticsTopPetsRecycler);
        topOwnersAdapter = bindGroupList(R.id.analyticsTopOwnersRecycler);
        topWalkersAdapter = bindGroupList(R.id.analyticsTopWalkersRecycler);
        byDistrictAdapter = bindGroupList(R.id.analyticsByDistrictRecycler);

        swipeRefresh.setOnRefreshListener(this::load);
        refreshButton.setOnClickListener(v -> load());
        periodButton.setOnClickListener(v -> choosePeriod());

        findViewById(R.id.analyticsRetryButton)
                .setOnClickListener(v -> load());

        load();
    }

    private interface TextViewBinder {
        void set(TextView view);
    }

    private void bindMetric(int cardId, String title, TextViewBinder binder) {
        View card = findViewById(cardId);
        TextView titleView = card.findViewById(R.id.metricTitle);
        TextView valueView = card.findViewById(R.id.metricValue);
        titleView.setText(title);
        valueView.setText("—");
        binder.set(valueView);
    }

    private AnalyticsGroupAdapter bindGroupList(int recyclerId) {
        RecyclerView recycler = findViewById(recyclerId);
        recycler.setLayoutManager(new LinearLayoutManager(this));
        AnalyticsGroupAdapter adapter = new AnalyticsGroupAdapter();
        recycler.setAdapter(adapter);
        return adapter;
    }

    private void choosePeriod() {
        Calendar calendar = Calendar.getInstance();

        DatePickerDialog fromDialog = new DatePickerDialog(
                this,
                (view, year, month, day) -> {
                    fromDate = String.format(
                            Locale.US, "%04d-%02d-%02d",
                            year, month + 1, day);

                    Calendar c2 = Calendar.getInstance();
                    DatePickerDialog toDialog = new DatePickerDialog(
                            this,
                            (v2, y2, m2, d2) -> {
                                toDate = String.format(
                                        Locale.US, "%04d-%02d-%02d",
                                        y2, m2 + 1, d2);
                                updatePeriodLabel();
                                load();
                            },
                            c2.get(Calendar.YEAR),
                            c2.get(Calendar.MONTH),
                            c2.get(Calendar.DAY_OF_MONTH));
                    toDialog.setTitle("Дата «по»");
                    toDialog.show();
                },
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH));
        fromDialog.setTitle("Дата «с»");
        fromDialog.show();
    }

    private void updatePeriodLabel() {
        if (fromDate == null && toDate == null) {
            periodButton.setText("Период: весь");
        } else {
            periodButton.setText(
                    "Период: "
                            + (fromDate == null ? "…" : fromDate)
                            + " — "
                            + (toDate == null ? "…" : toDate));
        }
    }

    private void load() {
        if (activeCall != null) {
            activeCall.cancel();
        }

        progress.setVisibility(View.VISIBLE);
        content.setVisibility(View.GONE);
        errorContainer.setVisibility(View.GONE);

        activeCall = api.summary(fromDate, toDate);

        activeCall.enqueue(new Callback<AnalyticsSummary>() {
            @Override
            public void onResponse(
                    Call<AnalyticsSummary> call,
                    Response<AnalyticsSummary> response) {
                if (!isActive(call))
                    return;
                swipeRefresh.setRefreshing(false);
                progress.setVisibility(View.GONE);

                if (response.isSuccessful() && response.body() != null) {
                    render(response.body());
                } else if (response.code() == 400) {
                    showError("Некорректный период");
                } else if (response.code() == 403) {
                    showError("Недостаточно прав для просмотра аналитики");
                } else {
                    showError("Ошибка HTTP " + response.code());
                }
            }

            @Override
            public void onFailure(
                    Call<AnalyticsSummary> call,
                    Throwable error) {
                if (!isActive(call) || call.isCanceled())
                    return;
                swipeRefresh.setRefreshing(false);
                progress.setVisibility(View.GONE);
                showError("Нет соединения с сервером");
            }
        });
    }

    private boolean isActive(Call<AnalyticsSummary> call) {
        return call == activeCall && !isFinishing() && !isDestroyed();
    }

    private void render(AnalyticsSummary s) {
        content.setVisibility(View.VISIBLE);
        errorContainer.setVisibility(View.GONE);

        totalValue.setText(String.valueOf(s.getTotal()));
        activeValue.setText(String.valueOf(s.getActive()));
        archivedValue.setText(String.valueOf(s.getArchived()));
        inPeriodValue.setText(String.valueOf(s.getInPeriod()));
        avgPriceValue.setText(money(s.getAvgPrice()));
        revenueValue.setText(money(s.getRevenueCompleted()));
        minPriceValue.setText(money(s.getMinPrice()));
        maxPriceValue.setText(money(s.getMaxPrice()));
        ratingValue.setText(
                s.getAverageRating() == null
                        ? "—"
                        : String.format(Locale.US, "%.2f", s.getAverageRating()));

        statusAdapter.submitMap(s.getByStatus());
        priorityAdapter.submitMap(s.getByPriority());
        topPetsAdapter.submit(s.getTopPets());
        topOwnersAdapter.submit(s.getTopOwners());
        topWalkersAdapter.submit(s.getTopWalkers());
        byDistrictAdapter.submit(s.getByDistrict());
    }

    private String money(Double value) {
        return value == null
                ? "—"
                : String.format(Locale.US, "%.2f", value);
    }

    private void showError(String message) {
        content.setVisibility(View.GONE);
        errorContainer.setVisibility(View.VISIBLE);
        errorText.setText(message);
    }

    @Override
    protected void onDestroy() {
        if (activeCall != null)
            activeCall.cancel();
        super.onDestroy();
    }
}
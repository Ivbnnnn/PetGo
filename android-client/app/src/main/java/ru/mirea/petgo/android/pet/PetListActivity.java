package ru.mirea.petgo.android.pet;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;

import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

import ru.mirea.petgo.android.R;
import ru.mirea.petgo.android.auth.Account;
import ru.mirea.petgo.android.network.ApiClient;
import ru.mirea.petgo.android.ui.common.UiFeedback;

public class PetListActivity extends AppCompatActivity {

    private static final int PAGE_SIZE = 20;

    private RecyclerView recyclerView;
    private LinearLayoutManager layoutManager;
    private SwipeRefreshLayout swipeRefresh;

    private ProgressBar progressBar;
    private ProgressBar pagingProgress;

    private View emptyState;
    private TextView emptyTitle;
    private TextView emptyDescription;
    private MaterialButton retryButton;
    private MaterialButton addButton;
    private TextView metricValue;

    private PetAdapter adapter;
    private PetApi petApi;

    private boolean pickerMode;
    private String pickerOwnerId;

    private boolean isLoading = false;
    private boolean lastPage = false;
    private boolean firstPageLoaded = false;

    private int nextPage = 0;
    private long totalElements = 0;

    private Call<PetPage> activeCall;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);

        setContentView(R.layout.activity_pet_list);

        pickerMode = getIntent().getBooleanExtra(
                PetPickerContract.EXTRA_PICK_MODE,
                false
        );

        pickerOwnerId = getIntent().getStringExtra(
                PetPickerContract.EXTRA_OWNER_ID
        );

        if (pickerMode && (
                pickerOwnerId == null ||
                pickerOwnerId.trim().isEmpty()
        )) {
            UiFeedback.showMessage(
                    findViewById(android.R.id.content),
                    "Не указан владелец питомцев"
            );
            finish();
            return;
        }

        petApi = ApiClient.create(PetApi.class);

        MaterialToolbar toolbar =
                findViewById(R.id.petToolbar);

        UiFeedback.setupToolbar(
                this,
                toolbar,
                pickerMode
                        ? "Выберите питомца"
                        : "Мои питомцы"
        );

        recyclerView = findViewById(
                R.id.petRecyclerView
        );

        swipeRefresh = findViewById(
                R.id.petSwipeRefresh
        );

        progressBar = findViewById(
                R.id.petProgress
        );

        pagingProgress = findViewById(
                R.id.petPagingProgress
        );

        emptyState = findViewById(
                R.id.petEmptyState
        );

        emptyTitle = findViewById(
                R.id.petEmptyTitle
        );

        emptyDescription = findViewById(
                R.id.petEmptyDescription
        );

        retryButton = findViewById(
                R.id.petRetryButton
        );

        addButton = findViewById(
                R.id.petAddButton
        );

        View metricCard = findViewById(
                R.id.petMetricCard
        );

        TextView metricTitle =
                metricCard.findViewById(
                        R.id.metricTitle
                );

        metricValue = metricCard.findViewById(
                R.id.metricValue
        );

        metricTitle.setText(
                pickerMode
                        ? "Доступно для выбора"
                        : "Всего питомцев"
        );

        metricValue.setText("—");

        if (pickerMode || Account.current() == null || !Account.current().owner()) {
            addButton.setVisibility(View.GONE);
        }

        layoutManager =
                new LinearLayoutManager(this);

        adapter = new PetAdapter(pet -> {
            if (pet.getId() == null) {
                return;
            }

            if (pickerMode) {
                selectPet(pet);
            } else {
                openPetDetails(pet);
            }
        });

        recyclerView.setLayoutManager(
                layoutManager
        );

        recyclerView.setAdapter(adapter);

        recyclerView.addOnScrollListener(
                new RecyclerView.OnScrollListener() {

                    @Override
                    public void onScrolled(
                            @NonNull RecyclerView rv,
                            int dx,
                            int dy
                    ) {
                        super.onScrolled(rv, dx, dy);

                        if (dy <= 0
                                || isLoading
                                || lastPage
                                || !firstPageLoaded) {
                            return;
                        }

                        int visible =
                                layoutManager.getChildCount();

                        int total =
                                layoutManager.getItemCount();

                        int first =
                                layoutManager
                                        .findFirstVisibleItemPosition();

                        if (first >= 0
                                && first + visible >= total - 5) {
                            loadNextPage();
                        }
                    }
                }
        );

        swipeRefresh.setOnRefreshListener(
                this::refreshPets
        );

        retryButton.setOnClickListener(
                v -> refreshPets()
        );

        addButton.setOnClickListener(v -> {
            Intent intent = new Intent(
                    this,
                    PetFormActivity.class
            );

            startActivity(intent);
        });
    }

    @Override
    protected void onResume() {
        super.onResume();

        if (petApi != null) {
            refreshPets();
        }
    }

    private void openPetDetails(PetDto pet) {
        Intent intent = new Intent(
                this,
                PetDetailActivity.class
        );

        intent.putExtra(
                PetDetailActivity.EXTRA_PET_ID,
                pet.getId()
        );

        startActivity(intent);
    }

    private void selectPet(PetDto pet) {
        Intent result = new Intent();

        result.putExtra(
                PetPickerContract.EXTRA_SELECTED_PET_ID,
                pet.getId()
        );

        result.putExtra(
                PetPickerContract.EXTRA_SELECTED_PET_NAME,
                pet.getName()
        );

        setResult(RESULT_OK, result);
        finish();
    }

    private void refreshPets() {
        if (activeCall != null) {
            activeCall.cancel();
            activeCall = null;
        }

        isLoading = false;
        firstPageLoaded = false;
        lastPage = false;
        nextPage = 0;

        loadPage(0, true);
    }

    private void loadNextPage() {
        if (!isLoading
                && !lastPage
                && firstPageLoaded) {
            loadPage(nextPage, false);
        }
    }

    private void loadPage(
            int page,
            boolean firstPage
    ) {
        if (isLoading) {
            return;
        }

        isLoading = true;

        emptyState.setVisibility(View.GONE);

        if (firstPage) {
            pagingProgress.setVisibility(View.GONE);

            if (!swipeRefresh.isRefreshing()) {
                UiFeedback.setLoading(progressBar, true);
            }
        } else {
            pagingProgress.setVisibility(View.VISIBLE);
        }

        Call<PetPage> call;

        if (pickerMode) {
            call = petApi.getPetsByOwner(
                    pickerOwnerId,
                    page,
                    PAGE_SIZE
            );
        } else {
            call = petApi.getPets(
                    page,
                    PAGE_SIZE,
                    "name,asc"
            );
        }

        activeCall = call;

        call.enqueue(new Callback<PetPage>() {

            @Override
            public void onResponse(
                    Call<PetPage> request,
                    Response<PetPage> response
            ) {
                if (!isCurrent(request)) {
                    return;
                }

                finishLoading();

                if (!response.isSuccessful()
                        || response.body() == null) {

                    handlePageError(
                            UiFeedback.httpErrorMessage(
                                    response.code()
                            ),
                            firstPage
                    );
                    return;
                }

                PetPage result = response.body();
                List<PetDto> pets = result.getContent();

                if (firstPage) {
                    adapter.replacePets(pets);
                    firstPageLoaded = true;
                } else {
                    adapter.appendPets(pets);
                }

                totalElements = result.getTotalElements();

                metricValue.setText(
                        String.valueOf(totalElements)
                );

                nextPage = result.getNumber() + 1;

                lastPage = result.isLast()
                        || nextPage >= result.getTotalPages();

                if (pets == null || pets.isEmpty()) {
                    // Защита от бесконечной загрузки,
                    // если сервер вернул пустую страницу.
                    lastPage = true;
                }

                if (firstPage && adapter.getPetCount() == 0) {
                    showEmptyState();
                }
            }

            @Override
            public void onFailure(
                    Call<PetPage> request,
                    Throwable error
            ) {
                if (!isCurrent(request)
                        || request.isCanceled()) {
                    return;
                }

                finishLoading();

                handlePageError(
                        "Не удалось подключиться к серверу",
                        firstPage
                );
            }
        });
    }

    private boolean isCurrent(Call<PetPage> request) {
        return request == activeCall
                && !isFinishing()
                && !isDestroyed();
    }

    private void finishLoading() {
        isLoading = false;
        activeCall = null;

        UiFeedback.setLoading(progressBar, false);

        pagingProgress.setVisibility(View.GONE);
        swipeRefresh.setRefreshing(false);
    }

    private void handlePageError(
            String message,
            boolean firstPage
    ) {
        if (firstPage && adapter.getPetCount() == 0) {
            emptyState.setVisibility(View.VISIBLE);

            emptyTitle.setText("Ошибка загрузки");
            emptyDescription.setText(message);
            retryButton.setVisibility(View.VISIBLE);

        } else {
            UiFeedback.showError(
                    recyclerView,
                    message,
                    firstPage
                            ? this::refreshPets
                            : this::loadNextPage
            );
        }
    }

    private void showEmptyState() {
        emptyState.setVisibility(View.VISIBLE);

        emptyTitle.setText("Питомцев пока нет");

        emptyDescription.setText(
                pickerMode
                        ? "У этого владельца нет доступных питомцев."
                        : getString(addButton.getVisibility() == View.VISIBLE
                                ? R.string.add_first_pet : R.string.no_available_pets)
        );

        retryButton.setVisibility(View.GONE);
    }

    @Override
    protected void onDestroy() {
        if (activeCall != null) {
            activeCall.cancel();
            activeCall = null;
        }

        super.onDestroy();
    }
}

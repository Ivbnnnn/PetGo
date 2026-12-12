package ru.mirea.petgo.android.pet;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

import ru.mirea.petgo.android.R;
import ru.mirea.petgo.android.auth.Account;
import ru.mirea.petgo.android.network.ApiClient;
import ru.mirea.petgo.android.ui.common.UiFeedback;

public class PetDetailActivity extends AppCompatActivity {

    public static final String EXTRA_PET_ID = "pet_id";

    private String petId;
    private PetDto currentPet;
    private PetApi petApi;

    private View content;
    private View errorContainer;
    private ProgressBar progress;

    private TextView name;
    private TextView breed;
    private TextView age;
    private TextView weight;
    private TextView needs;
    private TextView errorText;

    private MaterialButton editButton;
    private MaterialButton deleteButton;

    private Call<PetDto> activeLoad;
    private Call<Void> activeDelete;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);

        setContentView(R.layout.activity_pet_detail);

        petId = getIntent().getStringExtra(EXTRA_PET_ID);

        if (petId == null || petId.trim().isEmpty()) {
            finish();
            return;
        }

        petApi = ApiClient.create(PetApi.class);

        MaterialToolbar toolbar =
                findViewById(R.id.detailToolbar);

        toolbar.setNavigationOnClickListener(v -> finish());

        content = findViewById(R.id.detailContent);
        errorContainer = findViewById(
                R.id.detailErrorContainer
        );
        progress = findViewById(R.id.detailProgress);

        name = findViewById(R.id.detailName);
        breed = findViewById(R.id.detailBreed);
        age = findViewById(R.id.detailAge);
        weight = findViewById(R.id.detailWeight);
        needs = findViewById(R.id.detailNeeds);
        errorText = findViewById(R.id.detailErrorText);

        editButton = findViewById(
                R.id.detailEditButton
        );
        deleteButton = findViewById(
                R.id.detailDeleteButton
        );

        findViewById(R.id.detailRetryButton)
                .setOnClickListener(v -> loadPet());

        editButton.setOnClickListener(v -> {
            Intent intent = new Intent(
                    this,
                    PetFormActivity.class
            );
            intent.putExtra(
                    PetFormActivity.EXTRA_PET_ID,
                    petId
            );
            startActivity(intent);
        });

        deleteButton.setOnClickListener(
                v -> confirmDelete()
        );
    }

    @Override
    protected void onResume() {
        super.onResume();

        if (petApi != null) {
            loadPet();
        }
    }

    private void loadPet() {
        if (activeLoad != null) {
            activeLoad.cancel();
        }

        progress.setVisibility(View.VISIBLE);
        content.setVisibility(View.GONE);
        errorContainer.setVisibility(View.GONE);

        activeLoad = petApi.getPet(petId);

        activeLoad.enqueue(new Callback<PetDto>() {
            @Override
            public void onResponse(
                    Call<PetDto> call,
                    Response<PetDto> response
            ) {
                if (!isActive(call)) return;

                progress.setVisibility(View.GONE);

                if (response.isSuccessful()
                        && response.body() != null) {

                    currentPet = response.body();
                    showPet(currentPet);

                } else if (response.code() == 404) {
                    showError("Питомец не найден");
                } else if (response.code() == 401) {
                    showError("Необходимо войти в аккаунт");
                } else if (response.code() == 403) {
                    showError("Недостаточно прав");
                } else {
                    showError(
                            "Ошибка HTTP " + response.code()
                    );
                }
            }

            @Override
            public void onFailure(
                    Call<PetDto> call,
                    Throwable error
            ) {
                if (!isActive(call) || call.isCanceled()) {
                    return;
                }

                progress.setVisibility(View.GONE);
                showError("Нет соединения с сервером");
            }
        });
    }

    private boolean isActive(Call<PetDto> call) {
        return call == activeLoad
                && !isFinishing()
                && !isDestroyed();
    }

    private void showPet(PetDto pet) {
        boolean editable = Account.current() != null && Account.current().canEditPet(pet.getOwnerId());
        editButton.setVisibility(editable ? View.VISIBLE : View.GONE);
        deleteButton.setVisibility(editable ? View.VISIBLE : View.GONE);
        errorContainer.setVisibility(View.GONE);
        content.setVisibility(View.VISIBLE);

        name.setText(
                pet.getName() == null
                        ? "Без имени"
                        : pet.getName()
        );

        breed.setText(
                "Порода: " + valueOrDash(pet.getBreed())
        );

        age.setText(
                "Возраст: " + (
                        pet.getAge() == null
                                ? "Не указан"
                                : pet.getAge() + " лет"
                )
        );

        weight.setText(
                "Вес: " + (
                        pet.getWeight() == null
                                ? "Не указан"
                                : pet.getWeight()
                                        .stripTrailingZeros()
                                        .toPlainString() + " кг"
                )
        );

        needs.setText(
                "Особые потребности: "
                        + valueOrDash(pet.getSpecialNeeds())
        );
    }

    private String valueOrDash(String value) {
        return value == null || value.trim().isEmpty()
                ? "Не указаны"
                : value;
    }

    private void showError(String message) {
        content.setVisibility(View.GONE);
        errorContainer.setVisibility(View.VISIBLE);
        errorText.setText(message);
    }

    
    private void confirmDelete() {
        if (currentPet == null) {
            return;
        }

        UiFeedback.confirmAction(
                this,
                "Удалить питомца?",
                "Питомец «" + currentPet.getName()
                        + "» будет удалён. "
                        + "Это действие нельзя отменить.",
                "Удалить",
                this::deletePet
        );
    }


    private void deletePet() {
        deleteButton.setEnabled(false);
        editButton.setEnabled(false);
        progress.setVisibility(View.VISIBLE);

        activeDelete = petApi.deletePet(petId);

        activeDelete.enqueue(new Callback<Void>() {
            @Override
            public void onResponse(
                    Call<Void> call,
                    Response<Void> response
            ) {
                if (call != activeDelete
                        || isFinishing()
                        || isDestroyed()) {
                    return;
                }

                progress.setVisibility(View.GONE);
                deleteButton.setEnabled(true);
                editButton.setEnabled(true);

                if (response.isSuccessful()) {
                    finish();
                    return;
                }

                String message;

                if (response.code() == 409) {
                    message =
                            "Удаление запрещено: "
                            + "питомец связан с заявками";
                } else if (response.code() == 403) {
                    message = "Недостаточно прав";
                } else if (response.code() == 401) {
                    message = "Необходимо войти в аккаунт";
                } else {
                    message = "Ошибка HTTP "
                            + response.code();
                }

                Snackbar.make(
                        deleteButton,
                        message,
                        Snackbar.LENGTH_LONG
                ).show();
            }

            @Override
            public void onFailure(
                    Call<Void> call,
                    Throwable error
            ) {
                if (call.isCanceled()
                        || call != activeDelete
                        || isFinishing()
                        || isDestroyed()) {
                    return;
                }

                progress.setVisibility(View.GONE);
                deleteButton.setEnabled(true);
                editButton.setEnabled(true);

                Snackbar.make(
                        deleteButton,
                        "Не удалось удалить питомца",
                        Snackbar.LENGTH_LONG
                ).show();
            }
        });
    }

    @Override
    protected void onDestroy() {
        if (activeLoad != null) activeLoad.cancel();
        if (activeDelete != null) activeDelete.cancel();

        super.onDestroy();
    }
}

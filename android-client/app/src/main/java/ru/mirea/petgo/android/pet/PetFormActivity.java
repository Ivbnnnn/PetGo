package ru.mirea.petgo.android.pet;

import android.os.Bundle;
import android.view.View;
import android.widget.ProgressBar;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.math.BigDecimal;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

import ru.mirea.petgo.android.R;
import ru.mirea.petgo.android.network.ApiClient;
import ru.mirea.petgo.android.ui.common.UiFeedback;

public class PetFormActivity extends AppCompatActivity {

    public static final String EXTRA_PET_ID = "pet_id";

    private String petId;
    private PetDto existingPet;
    private PetApi petApi;

    private TextInputEditText name;
    private TextInputEditText breed;
    private TextInputEditText age;
    private TextInputEditText weight;
    private TextInputEditText needs;
    private TextInputEditText photoUrl;

    private TextInputLayout nameLayout;
    private TextInputLayout ageLayout;
    private TextInputLayout weightLayout;

    private MaterialButton saveButton;
    private ProgressBar progress;

    private Call<PetDto> activeLoad;
    private Call<PetDto> activeSave;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);

        setContentView(R.layout.activity_pet_form);

        petId = getIntent().getStringExtra(EXTRA_PET_ID);
        petApi = ApiClient.create(PetApi.class);

        MaterialToolbar toolbar =
                findViewById(R.id.formToolbar);

        boolean editing =
                petId != null && !petId.isBlank();

        toolbar.setTitle(
                editing
                        ? "Редактирование питомца"
                        : "Добавление питомца"
        );

        toolbar.setNavigationOnClickListener(
                v -> finish()
        );

        name = findViewById(R.id.formName);
        breed = findViewById(R.id.formBreed);
        age = findViewById(R.id.formAge);
        weight = findViewById(R.id.formWeight);
        needs = findViewById(R.id.formNeeds);
        photoUrl = findViewById(R.id.formPhotoUrl);

        nameLayout = findViewById(
                R.id.nameInputLayout
        );

        ageLayout = findViewById(
                R.id.ageInputLayout
        );

        weightLayout = findViewById(
                R.id.weightInputLayout
        );

        saveButton = findViewById(
                R.id.formSaveButton
        );

        progress = findViewById(
                R.id.formProgress
        );

        saveButton.setOnClickListener(
                v -> savePet()
        );

        if (editing) {
            loadExistingPet();
        }
    }

    private void loadExistingPet() {
        setLoading(true);

        activeLoad = petApi.getPet(petId);

        activeLoad.enqueue(new Callback<PetDto>() {
            @Override
            public void onResponse(
                    Call<PetDto> call,
                    Response<PetDto> response
            ) {
                if (!isActive()) return;

                setLoading(false);

                if (response.isSuccessful()
                        && response.body() != null) {

                    existingPet = response.body();
                    fillForm(existingPet);

                } else {
                    saveButton.setEnabled(false);
                    showMessage(
                            "Не удалось загрузить питомца: HTTP "
                            + response.code()
                    );
                }
            }

            @Override
            public void onFailure(
                    Call<PetDto> call,
                    Throwable error
            ) {
                if (!isActive() || call.isCanceled()) {
                    return;
                }

                setLoading(false);
                saveButton.setEnabled(false);

                showMessage(
                        "Ошибка соединения с сервером"
                );
            }
        });
    }

    private void fillForm(PetDto pet) {
        name.setText(pet.getName());
        breed.setText(pet.getBreed());

        age.setText(
                pet.getAge() == null
                        ? ""
                        : String.valueOf(pet.getAge())
        );

        weight.setText(
                pet.getWeight() == null
                        ? ""
                        : pet.getWeight()
                                .stripTrailingZeros()
                                .toPlainString()
        );

        needs.setText(pet.getSpecialNeeds());
        photoUrl.setText(pet.getPhotoUrl());
    }

    private void savePet() {
        nameLayout.setError(null);
        ageLayout.setError(null);
        weightLayout.setError(null);

        String petName = value(name);
        String petBreed = value(breed);
        String petNeeds = value(needs);
        String petPhoto = value(photoUrl);

        if (petName.isEmpty()) {
            nameLayout.setError(
                    "Введите кличку питомца"
            );
            return;
        }

        Integer petAge = null;
        BigDecimal petWeight = null;

        try {
            String ageValue = value(age);

            if (!ageValue.isEmpty()) {
                petAge = Integer.parseInt(ageValue);

                if (petAge < 0) {
                    ageLayout.setError(
                            "Возраст не может быть отрицательным"
                    );
                    return;
                }
            }

        } catch (NumberFormatException error) {
            ageLayout.setError(
                    "Введите корректный возраст"
            );
            return;
        }

        try {
            String weightValue = value(weight)
                    .replace(',', '.');

            if (!weightValue.isEmpty()) {
                petWeight = new BigDecimal(weightValue);

                if (petWeight.signum() <= 0) {
                    weightLayout.setError(
                            "Вес должен быть больше нуля"
                    );
                    return;
                }
            }

        } catch (NumberFormatException error) {
            weightLayout.setError(
                    "Введите корректный вес"
            );
            return;
        }

        boolean editing =
                petId != null && !petId.isBlank();

        if (editing && existingPet == null) {
            showMessage(
                    "Данные питомца ещё не загружены"
            );
            return;
        }

        String ownerId = editing
                ? existingPet.getOwnerId()
                : null;

        PetWriteRequest request =
                new PetWriteRequest(
                        petName,
                        ownerId,
                        emptyToNull(petBreed),
                        petWeight,
                        petAge,
                        emptyToNull(petNeeds),
                        emptyToNull(petPhoto)
                );

        setLoading(true);

        activeSave = editing
                ? petApi.updatePet(petId, request)
                : petApi.createPet(request);

        activeSave.enqueue(new Callback<PetDto>() {
            @Override
            public void onResponse(
                    Call<PetDto> call,
                    Response<PetDto> response
            ) {
                if (!isActive()) return;

                setLoading(false);

                if (response.isSuccessful()) {
                    setResult(RESULT_OK);
                    finish();
                    return;
                }

                if (response.code() == 400) {
                    showMessage(
                            "Проверьте введённые данные"
                    );
                } else if (response.code() == 401) {
                    showMessage(
                            "Необходимо войти в аккаунт"
                    );
                } else if (response.code() == 403) {
                    showMessage(
                            "Недостаточно прав"
                    );
                } else {
                    showMessage(
                            "Ошибка сохранения: HTTP "
                            + response.code()
                    );
                }
            }

            @Override
            public void onFailure(
                    Call<PetDto> call,
                    Throwable error
            ) {
                if (!isActive() || call.isCanceled()) {
                    return;
                }

                setLoading(false);
                showMessage(
                        "Не удалось связаться с сервером"
                );
            }
        });
    }

    private String value(TextInputEditText input) {
        return input.getText() == null
                ? ""
                : input.getText().toString().trim();
    }

    private String emptyToNull(String value) {
        return value.isEmpty() ? null : value;
    }

    private void setLoading(boolean loading) {
        progress.setVisibility(
                loading ? View.VISIBLE : View.GONE
        );

        saveButton.setEnabled(!loading);
    }

    private boolean isActive() {
        return !isFinishing() && !isDestroyed();
    }

    private void showMessage(String message) {
        UiFeedback.showMessage(saveButton, message);
    }  

    @Override
    protected void onDestroy() {
        if (activeLoad != null) activeLoad.cancel();
        if (activeSave != null) activeSave.cancel();

        super.onDestroy();
    }
}

package ru.mirea.petgo.android;

import android.os.Bundle;
import android.content.Intent;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.snackbar.Snackbar;

import java.io.IOException;

import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

import ru.mirea.petgo.android.network.ApiClient;
import ru.mirea.petgo.android.network.HealthApi;
import ru.mirea.petgo.android.session.SessionManager;
import ru.mirea.petgo.android.pet.PetListActivity;

public class MainActivity extends AppCompatActivity {

    private MaterialButton connectionButton;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        SessionManager.getInstance().initialize(
                getApplicationContext()
        );

        setContentView(R.layout.activity_main);

        connectionButton = findViewById(R.id.btnConnection);

        connectionButton.setOnClickListener(v -> checkBackend());

        MaterialButton petsButton =
                findViewById(R.id.btnPets);

        petsButton.setOnClickListener(v -> {
            Intent intent = new Intent(
                    MainActivity.this,
                    PetListActivity.class
            );

            startActivity(intent);
        });
    }

    private void checkBackend() {

        connectionButton.setEnabled(false);
        connectionButton.setText("Подключение...");

        HealthApi api = ApiClient.create(HealthApi.class);

        api.checkHealth().enqueue(new Callback<ResponseBody>() {

            @Override
            public void onResponse(
                    Call<ResponseBody> call,
                    Response<ResponseBody> response
            ) {
                if (isFinishing() || isDestroyed()) {
                    return;
                }

                connectionButton.setEnabled(true);
                connectionButton.setText("Проверить сервер");

                if (response.isSuccessful()) {
                    showMessage("Spring Boot доступен!");
                } else {
                    showMessage(
                            "Сервер вернул HTTP " + response.code()
                    );
                }

                if (response.body() != null) {
                    response.body().close();
                }
            }

            @Override
            public void onFailure(
                    Call<ResponseBody> call,
                    Throwable error
            ) {
                if (isFinishing() || isDestroyed()) {
                    return;
                }

                connectionButton.setEnabled(true);
                connectionButton.setText("Проверить сервер");

                showMessage("Нет соединения с сервером");
            }
        });
    }

    private void showMessage(String message) {
        Snackbar.make(
                findViewById(android.R.id.content),
                message,
                Snackbar.LENGTH_LONG
        ).show();
    }
}

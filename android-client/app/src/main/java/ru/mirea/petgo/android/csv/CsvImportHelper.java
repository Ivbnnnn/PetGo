package ru.mirea.petgo.android.csv;

import android.app.Activity;
import android.net.Uri;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;

import okhttp3.MediaType;
import okhttp3.MultipartBody;
import okhttp3.RequestBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

import ru.mirea.petgo.android.network.ApiClient;

public final class CsvImportHelper {

    public interface OnReport {
        void onReport(ImportReport report);

        void onError(String message);
    }

    private CsvImportHelper() {
    }

    public static void upload(
            Activity activity,
            Uri uri,
            ImportMode mode,
            boolean apply,
            OnReport callback) {
        if (uri == null) {
            callback.onError("Файл не выбран");
            return;
        }

        new Thread(() -> {
            File temp = null;
            try {
                temp = File.createTempFile(
                        "petgo-import-",
                        ".csv",
                        activity.getCacheDir());

                try (InputStream in = activity.getContentResolver()
                        .openInputStream(uri);
                        FileOutputStream out = new FileOutputStream(temp)) {

                    if (in == null) {
                        throw new IOException("openInputStream == null");
                    }

                    byte[] buffer = new byte[8192];
                    int read;
                    while ((read = in.read(buffer)) != -1) {
                        out.write(buffer, 0, read);
                    }
                }

                RequestBody fileBody = RequestBody.create(
                        temp,
                        MediaType.parse("text/csv"));

                MultipartBody.Part part = MultipartBody.Part.createFormData(
                        "file",
                        temp.getName(),
                        fileBody);

                RequestBody modeBody = RequestBody.create(
                        mode.name(),
                        MediaType.parse("text/plain"));

                CsvApi api = ApiClient.create(CsvApi.class);
                Call<ImportReport> call = apply
                        ? api.apply(part, modeBody)
                        : api.preview(part, modeBody);

                final File tempRef = temp;

                call.enqueue(new Callback<ImportReport>() {
                    @Override
                    public void onResponse(
                            Call<ImportReport> c,
                            Response<ImportReport> response) {
                        tempRef.delete();
                        if (response.isSuccessful()
                                && response.body() != null) {
                            callback.onReport(response.body());
                        } else if (response.code() == 413) {
                            callback.onError("Файл слишком большой");
                        } else if (response.code() == 400) {
                            callback.onError("Некорректный CSV-файл");
                        } else {
                            callback.onError(
                                    "Ошибка импорта: HTTP "
                                            + response.code());
                        }
                    }

                    @Override
                    public void onFailure(
                            Call<ImportReport> c,
                            Throwable error) {
                        tempRef.delete();
                        callback.onError("Нет соединения с сервером");
                    }
                });

            } catch (IOException e) {
                if (temp != null)
                    temp.delete();
                callback.onError("Не удалось прочитать файл");
            }
        }).start();
    }
}
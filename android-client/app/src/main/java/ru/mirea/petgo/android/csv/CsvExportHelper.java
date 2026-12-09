package ru.mirea.petgo.android.csv;

import android.app.Activity;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.widget.Toast;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.Map;

import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

import ru.mirea.petgo.android.network.ApiClient;

public final class CsvExportHelper {

    public interface OnFinished {
        void onExported();

        void onError(String message);
    }

    private final Activity activity;
    private final Handler main = new Handler(Looper.getMainLooper());

    public CsvExportHelper(Activity activity) {
        this.activity = activity;
    }

    public void exportTo(
            Map<String, String> filters,
            Uri uri,
            OnFinished callback) {
        if (uri == null) {
            if (callback != null)
                callback.onError("Сохранение отменено");
            return;
        }

        CsvApi api = ApiClient.create(CsvApi.class);
        api.export(filters == null
                ? java.util.Collections.emptyMap()
                : filters).enqueue(new Callback<ResponseBody>() {
                    @Override
                    public void onResponse(
                            Call<ResponseBody> call,
                            Response<ResponseBody> response) {
                        if (response.isSuccessful()
                                && response.body() != null) {
                            copyToUri(response.body(), uri, callback);
                        } else if (response.code() == 400) {
                            fail("Слишком много строк для экспорта, уточните фильтры", callback);
                        } else {
                            fail("Ошибка экспорта: HTTP " + response.code(), callback);
                        }
                    }

                    @Override
                    public void onFailure(
                            Call<ResponseBody> call,
                            Throwable error) {
                        fail("Нет соединения с сервером", callback);
                    }
                });
    }

    private void copyToUri(
            ResponseBody body,
            Uri uri,
            OnFinished callback) {
        new Thread(() -> {
            try (InputStream in = body.byteStream();
                    OutputStream out = activity.getContentResolver()
                            .openOutputStream(uri)) {

                if (out == null) {
                    throw new IOException("openOutputStream == null");
                }

                byte[] buffer = new byte[8192];
                int read;
                while ((read = in.read(buffer)) != -1) {
                    out.write(buffer, 0, read);
                }
                out.flush();

                main.post(() -> {
                    if (callback != null)
                        callback.onExported();
                    toast("Файл сохранён");
                });
            } catch (IOException e) {
                main.post(() -> fail("Не удалось сохранить файл", callback));
            } finally {
                body.close();
            }
        }).start();
    }

    private void fail(String message, OnFinished callback) {
        if (callback != null)
            callback.onError(message);
        toast(message);
    }

    private void toast(String message) {
        Toast.makeText(activity, message, Toast.LENGTH_LONG).show();
    }
}
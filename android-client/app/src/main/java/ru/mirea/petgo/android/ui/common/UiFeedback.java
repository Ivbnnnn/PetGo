package ru.mirea.petgo.android.ui.common;

import android.app.Activity;
import android.view.View;
import android.widget.ProgressBar;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;

public final class UiFeedback {

    private UiFeedback() {
    }

    public static void setupToolbar(
            Activity activity,
            MaterialToolbar toolbar,
            String title
    ) {
        toolbar.setTitle(title);

        toolbar.setNavigationOnClickListener(
                v -> activity.finish()
        );
    }

    public static void showMessage(
            View anchor,
            String message
    ) {
        Snackbar.make(
                anchor,
                message,
                Snackbar.LENGTH_LONG
        ).show();
    }

    public static void showError(
            View anchor,
            String message,
            Runnable onRetry
    ) {
        Snackbar snackbar = Snackbar.make(
                anchor,
                message,
                Snackbar.LENGTH_LONG
        );

        if (onRetry != null) {
            snackbar.setAction(
                    "Повторить",
                    v -> onRetry.run()
            );
        }

        snackbar.show();
    }

    public static void setLoading(
            ProgressBar progress,
            boolean loading
    ) {
        progress.setVisibility(
                loading ? View.VISIBLE : View.GONE
        );
    }

    public static void confirmAction(
            Activity activity,
            String title,
            String message,
            String positiveText,
            Runnable onConfirm
    ) {
        new MaterialAlertDialogBuilder(activity)
                .setTitle(title)
                .setMessage(message)
                .setNegativeButton("Отмена", null)
                .setPositiveButton(
                        positiveText,
                        (dialog, which) -> {
                            if (onConfirm != null) {
                                onConfirm.run();
                            }
                        }
                )
                .show();
    }

    public static String httpErrorMessage(int code) {
        switch (code) {
            case 400:
                return "Некорректные данные запроса";
            case 401:
                return "Необходимо войти в аккаунт";
            case 403:
                return "Недостаточно прав";
            case 404:
                return "Запись не найдена";
            case 409:
                return "Конфликт данных. Операция невозможна";
            case 429:
                return "Слишком много запросов";
            default:
                if (code >= 500) {
                    return "Внутренняя ошибка сервера";
                }

                return "Ошибка HTTP " + code;
        }
    }
}

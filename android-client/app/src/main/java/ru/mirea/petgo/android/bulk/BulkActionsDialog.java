package ru.mirea.petgo.android.bulk;

import android.app.Activity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;

import java.util.ArrayList;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

import ru.mirea.petgo.android.R;
import ru.mirea.petgo.android.network.ApiClient;
import ru.mirea.petgo.android.walkrequest.RequestStatus;

public final class BulkActionsDialog {

    public interface TagProvider {
        void loadTags(TagCallback callback);
    }

    public interface TagCallback {
        void onTags(List<TagOption> tags);
    }

    public static final class TagOption {
        public final String id;
        public final String name;

        public TagOption(String id, String name) {
            this.id = id;
            this.name = name;
        }
    }

    private BulkActionsDialog() {
    }

    public static void show(
            Activity activity,
            List<String> selectedIds,
            TagProvider tagProvider,
            Runnable onCompleted) {
        if (selectedIds == null || selectedIds.isEmpty()) {
            return;
        }

        View view = LayoutInflater.from(activity)
                .inflate(R.layout.dialog_bulk_actions, null);

        TextView countView = view.findViewById(R.id.bulkSelectedCount);
        countView.setText("Выбрано заявок: " + selectedIds.size());

        androidx.appcompat.app.AlertDialog dialog = new MaterialAlertDialogBuilder(activity)
                .setTitle("Массовые действия")
                .setView(view)
                .setNegativeButton("Отмена", null)
                .create();

        view.findViewById(R.id.bulkArchiveButton)
                .setOnClickListener(v -> {
                    dialog.dismiss();
                    execute(
                            activity,
                            BulkRequest.archive(new ArrayList<>(selectedIds)),
                            onCompleted);
                });

        view.findViewById(R.id.bulkRestoreButton)
                .setOnClickListener(v -> {
                    dialog.dismiss();
                    execute(
                            activity,
                            BulkRequest.restore(new ArrayList<>(selectedIds)),
                            onCompleted);
                });

        view.findViewById(R.id.bulkChangeStatusButton)
                .setOnClickListener(v -> {
                    dialog.dismiss();
                    chooseStatus(activity, selectedIds, onCompleted);
                });

        view.findViewById(R.id.bulkAddTagButton)
                .setOnClickListener(v -> {
                    dialog.dismiss();
                    chooseTag(
                            activity, selectedIds, true,
                            tagProvider, onCompleted);
                });

        view.findViewById(R.id.bulkRemoveTagButton)
                .setOnClickListener(v -> {
                    dialog.dismiss();
                    chooseTag(
                            activity, selectedIds, false,
                            tagProvider, onCompleted);
                });

        dialog.show();
    }

    private static void chooseStatus(
            Activity activity,
            List<String> ids,
            Runnable onCompleted) {
        // CREATED нельзя выставлять через bulk: backend вернёт 400.
        RequestStatus[] statuses = {
                RequestStatus.IN_PROGRESS,
                RequestStatus.COMPLETED,
                RequestStatus.CANCELLED
        };

        String[] labels = new String[statuses.length];
        for (int i = 0; i < statuses.length; i++) {
            labels[i] = statuses[i].name();
        }

        new MaterialAlertDialogBuilder(activity)
                .setTitle("Новый статус")
                .setItems(labels, (d, which) -> execute(
                        activity,
                        BulkRequest.changeStatus(
                                new ArrayList<>(ids),
                                statuses[which]),
                        onCompleted))
                .setNegativeButton("Отмена", null)
                .show();
    }

    private static void chooseTag(
            Activity activity,
            List<String> ids,
            boolean add,
            TagProvider provider,
            Runnable onCompleted) {
        if (provider == null) {
            Snackbar.make(
                    activity.findViewById(android.R.id.content),
                    "Список тегов недоступен",
                    Snackbar.LENGTH_LONG).show();
            return;
        }

        provider.loadTags(tags -> {
            if (tags == null || tags.isEmpty()) {
                Snackbar.make(
                        activity.findViewById(android.R.id.content),
                        "Нет доступных тегов",
                        Snackbar.LENGTH_LONG).show();
                return;
            }

            String[] names = new String[tags.size()];
            for (int i = 0; i < tags.size(); i++) {
                names[i] = tags.get(i).name;
            }

            new MaterialAlertDialogBuilder(activity)
                    .setTitle(add ? "Добавить тег" : "Удалить тег")
                    .setItems(names, (d, which) -> {
                        TagOption tag = tags.get(which);
                        BulkRequest request = add
                                ? BulkRequest.addTag(
                                        new ArrayList<>(ids),
                                        tag.id)
                                : BulkRequest.removeTag(
                                        new ArrayList<>(ids),
                                        tag.id);
                        execute(activity, request, onCompleted);
                    })
                    .setNegativeButton("Отмена", null)
                    .show();
        });
    }

    private static void execute(
            Activity activity,
            BulkRequest request,
            Runnable onCompleted) {
        BulkApi api = ApiClient.create(BulkApi.class);

        api.execute(request).enqueue(new Callback<BulkResponse>() {
            @Override
            public void onResponse(
                    Call<BulkResponse> call,
                    Response<BulkResponse> response) {
                if (activity.isFinishing()
                        || activity.isDestroyed()) {
                    return;
                }

                if (response.isSuccessful()
                        && response.body() != null) {
                    showResult(activity, response.body());
                    if (onCompleted != null) {
                        onCompleted.run();
                    }
                } else if (response.code() == 400) {
                    Snackbar.make(
                            activity.findViewById(android.R.id.content),
                            "Неверный запрос массовой операции",
                            Snackbar.LENGTH_LONG).show();
                } else if (response.code() == 403) {
                    Snackbar.make(
                            activity.findViewById(android.R.id.content),
                            "Недостаточно прав для массовой операции",
                            Snackbar.LENGTH_LONG).show();
                } else {
                    Snackbar.make(
                            activity.findViewById(android.R.id.content),
                            "Ошибка массовой операции: HTTP "
                                    + response.code(),
                            Snackbar.LENGTH_LONG).show();
                }
            }

            @Override
            public void onFailure(
                    Call<BulkResponse> call,
                    Throwable error) {
                if (activity.isFinishing()
                        || activity.isDestroyed()) {
                    return;
                }
                Snackbar.make(
                        activity.findViewById(android.R.id.content),
                        "Нет соединения с сервером",
                        Snackbar.LENGTH_LONG).show();
            }
        });
    }

    private static void showResult(
            Activity activity,
            BulkResponse result) {
        View view = LayoutInflater.from(activity)
                .inflate(R.layout.dialog_bulk_result, null);

        TextView summary = view.findViewById(R.id.bulkResultSummary);
        summary.setText(
                "Успешно: " + result.getSucceeded()
                        + " из " + result.getTotal()
                        + " · Ошибок: " + result.getFailed());

        RecyclerView recycler = view.findViewById(R.id.bulkResultRecycler);
        recycler.setLayoutManager(new LinearLayoutManager(activity));
        BulkResultAdapter adapter = new BulkResultAdapter();
        recycler.setAdapter(adapter);
        adapter.submit(result.getResults());

        ViewGroup.LayoutParams lp = recycler.getLayoutParams();
        lp.height = dp(activity, 360);
        recycler.setLayoutParams(lp);

        new MaterialAlertDialogBuilder(activity)
                .setTitle("Результат массовой операции")
                .setView(view)
                .setPositiveButton("Закрыть", null)
                .show();
    }

    private static int dp(Activity activity, int value) {
        return Math.round(
                value * activity.getResources()
                        .getDisplayMetrics().density);
    }
}
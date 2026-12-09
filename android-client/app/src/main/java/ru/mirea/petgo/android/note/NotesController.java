package ru.mirea.petgo.android.note;

import android.app.Activity;
import android.view.View;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;

import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

import ru.mirea.petgo.android.R;
import ru.mirea.petgo.android.network.ApiClient;
import ru.mirea.petgo.android.ui.common.UiFeedback;

public class NotesController implements NotesAdapter.Listener {

    private final Activity activity;
    private final String requestId;
    private final String currentUserId;
    private final boolean admin;
    private final RequestNoteApi api;

    private RecyclerView recycler;
    private ProgressBar progress;
    private TextView empty;
    private NotesAdapter adapter;

    public NotesController(
            Activity activity,
            String requestId,
            String currentUserId,
            boolean admin) {
        this.activity = activity;
        this.requestId = requestId;
        this.currentUserId = currentUserId;
        this.admin = admin;
        this.api = ApiClient.create(RequestNoteApi.class);
    }

    public void attach(View block) {
        recycler = block.findViewById(R.id.notesRecycler);
        progress = block.findViewById(R.id.notesProgress);
        empty = block.findViewById(R.id.notesEmpty);

        recycler.setLayoutManager(new LinearLayoutManager(activity));
        adapter = new NotesAdapter(this, currentUserId, admin);
        recycler.setAdapter(adapter);

        block.findViewById(R.id.notesAddButton)
                .setOnClickListener(v -> showEditor(null));
    }

    public void load() {
        progress.setVisibility(View.VISIBLE);
        empty.setVisibility(View.GONE);

        api.list(requestId).enqueue(new Callback<List<RequestNoteDto>>() {
            @Override
            public void onResponse(
                    Call<List<RequestNoteDto>> call,
                    Response<List<RequestNoteDto>> response) {
                if (activity.isFinishing() || activity.isDestroyed())
                    return;
                progress.setVisibility(View.GONE);

                if (response.isSuccessful()) {
                    List<RequestNoteDto> notes = response.body();
                    adapter.submit(notes);
                    empty.setVisibility(
                            notes == null || notes.isEmpty()
                                    ? View.VISIBLE
                                    : View.GONE);
                } else if (response.code() == 403) {
                    snack("Недостаточно прав для просмотра заметок");
                } else {
                    snack("Ошибка загрузки заметок: HTTP " + response.code());
                }
            }

            @Override
            public void onFailure(
                    Call<List<RequestNoteDto>> call,
                    Throwable error) {
                if (activity.isFinishing() || activity.isDestroyed())
                    return;
                progress.setVisibility(View.GONE);
                snack("Нет соединения с сервером");
            }
        });
    }

    private void showEditor(RequestNoteDto existing) {
        EditText input = new EditText(activity);
        input.setHint("Текст заметки");
        input.setMinLines(3);
        input.setGravity(android.view.Gravity.TOP | android.view.Gravity.START);
        if (existing != null)
            input.setText(existing.getContent());

        AlertDialog dialog = new MaterialAlertDialogBuilder(activity)
                .setTitle(existing == null ? "Новая заметка" : "Изменить заметку")
                .setView(input)
                .setNegativeButton("Отмена", null)
                .setPositiveButton("Сохранить", null)
                .create();

        dialog.setOnShowListener(d -> dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(v -> {
                    String text = input.getText().toString().trim();
                    if (text.isEmpty()) {
                        input.setError("Введите текст");
                        return;
                    }
                    dialog.dismiss();
                    if (existing == null) {
                        create(text);
                    } else {
                        update(existing.getId(), text);
                    }
                }));

        dialog.show();
    }

    private void create(String text) {
        api.create(requestId, new RequestNoteDto(text))
                .enqueue(new Callback<RequestNoteDto>() {
                    @Override
                    public void onResponse(Call<RequestNoteDto> call, Response<RequestNoteDto> response) {
                        if (response.isSuccessful()) {
                            load();
                        } else if (response.code() == 409) {
                            snack("Нельзя добавлять заметки к архивной заявке");
                        } else {
                            snack("Ошибка создания заметки: HTTP " + response.code());
                        }
                    }

                    @Override
                    public void onFailure(Call<RequestNoteDto> call, Throwable error) {
                        snack("Нет соединения с сервером");
                    }
                });
    }

    private void update(String noteId, String text) {
        api.update(noteId, new RequestNoteDto(text))
                .enqueue(new Callback<RequestNoteDto>() {
                    @Override
                    public void onResponse(Call<RequestNoteDto> call, Response<RequestNoteDto> response) {
                        if (response.isSuccessful()) {
                            load();
                        } else if (response.code() == 403) {
                            snack("Можно изменять только свои заметки");
                        } else {
                            snack("Ошибка: HTTP " + response.code());
                        }
                    }

                    @Override
                    public void onFailure(Call<RequestNoteDto> call, Throwable error) {
                        snack("Нет соединения с сервером");
                    }
                });
    }

    @Override
    public void onPin(RequestNoteDto note) {
        Call<RequestNoteDto> call = note.isPinned()
                ? api.unpin(note.getId())
                : api.pin(note.getId());
        call.enqueue(new Callback<RequestNoteDto>() {
            @Override
            public void onResponse(Call<RequestNoteDto> c, Response<RequestNoteDto> response) {
                if (response.isSuccessful()) {
                    load();
                } else if (response.code() == 403) {
                    snack("Можно закреплять только свои заметки");
                } else {
                    snack("Ошибка: HTTP " + response.code());
                }
            }

            @Override
            public void onFailure(Call<RequestNoteDto> c, Throwable error) {
                snack("Нет соединения с сервером");
            }
        });
    }

    @Override
    public void onEdit(RequestNoteDto note) {
        showEditor(note);
    }

    @Override
    public void onDelete(RequestNoteDto note) {
        UiFeedback.confirmAction(
                activity,
                "Удалить заметку?",
                "Заметка будет удалена без возможности восстановления.",
                "Удалить",
                () -> api.delete(note.getId())
                        .enqueue(new Callback<Void>() {
                            @Override
                            public void onResponse(Call<Void> c, Response<Void> response) {
                                if (response.isSuccessful()) {
                                    load();
                                } else if (response.code() == 403) {
                                    snack("Можно удалять только свои заметки");
                                } else {
                                    snack("Ошибка: HTTP " + response.code());
                                }
                            }

                            @Override
                            public void onFailure(Call<Void> c, Throwable error) {
                                snack("Нет соединения с сервером");
                            }
                        }));
    }

    private void snack(String message) {
        Snackbar.make(
                activity.findViewById(android.R.id.content),
                message,
                Snackbar.LENGTH_LONG).show();
    }
}
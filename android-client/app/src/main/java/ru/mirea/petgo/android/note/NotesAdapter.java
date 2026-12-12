package ru.mirea.petgo.android.note;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

import ru.mirea.petgo.android.R;

public class NotesAdapter
        extends RecyclerView.Adapter<NotesAdapter.Holder> {

    public interface Listener {
        void onPin(RequestNoteDto note);

        void onEdit(RequestNoteDto note);

        void onDelete(RequestNoteDto note);
    }

    private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");

    private final List<RequestNoteDto> items = new ArrayList<>();
    private final Listener listener;
    private final String currentUserId;
    private final boolean admin;

    public NotesAdapter(
            Listener listener,
            String currentUserId,
            boolean admin) {
        this.listener = listener;
        this.currentUserId = currentUserId;
        this.admin = admin;
    }

    public void submit(List<RequestNoteDto> notes) {
        items.clear();
        if (notes != null)
            items.addAll(notes);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(
            @NonNull ViewGroup parent,
            int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_request_note, parent, false);
        return new Holder(view);
    }

    @Override
    public void onBindViewHolder(
            @NonNull Holder holder,
            int position) {
        RequestNoteDto note = items.get(position);

        holder.pinnedIcon.setVisibility(
                note.isPinned() ? View.VISIBLE : View.GONE);

        holder.author.setText(
                note.getAuthorId() == null
                        ? "—"
                        : note.getAuthorId());

        holder.date.setText(formatDate(note.getCreatedAt()));
        holder.content.setText(note.getContent());

        boolean canManage = admin
                || (currentUserId != null
                        && currentUserId.equals(note.getAuthorId()));

        holder.actions.setVisibility(
                canManage ? View.VISIBLE : View.GONE);

        holder.pinButton.setText(
                note.isPinned() ? "Открепить" : "Закрепить");

        holder.pinButton.setOnClickListener(v -> {
            if (listener != null)
                listener.onPin(note);
        });
        holder.editButton.setOnClickListener(v -> {
            if (listener != null)
                listener.onEdit(note);
        });
        holder.deleteButton.setOnClickListener(v -> {
            if (listener != null)
                listener.onDelete(note);
        });
    }

    private String formatDate(String iso) {
        if (iso == null || iso.trim().isEmpty())
            return "";
        try {
            return LocalDateTime.parse(iso).format(FORMAT);
        } catch (Exception e) {
            return iso;
        }
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class Holder extends RecyclerView.ViewHolder {
        TextView pinnedIcon;
        TextView author;
        TextView date;
        TextView content;
        View actions;
        MaterialButton pinButton;
        MaterialButton editButton;
        MaterialButton deleteButton;

        Holder(@NonNull View itemView) {
            super(itemView);
            pinnedIcon = itemView.findViewById(R.id.notePinnedIcon);
            author = itemView.findViewById(R.id.noteAuthor);
            date = itemView.findViewById(R.id.noteDate);
            content = itemView.findViewById(R.id.noteContent);
            actions = itemView.findViewById(R.id.noteActions);
            pinButton = itemView.findViewById(R.id.notePinButton);
            editButton = itemView.findViewById(R.id.noteEditButton);
            deleteButton = itemView.findViewById(R.id.noteDeleteButton);
        }
    }
}
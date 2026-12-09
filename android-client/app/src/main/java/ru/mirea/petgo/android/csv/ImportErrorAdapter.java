package ru.mirea.petgo.android.csv;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

import ru.mirea.petgo.android.R;

public class ImportErrorAdapter
        extends RecyclerView.Adapter<ImportErrorAdapter.Holder> {

    private final List<ImportRowError> items = new ArrayList<>();

    public void submit(List<ImportRowError> errors) {
        items.clear();
        if (errors != null)
            items.addAll(errors);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(
            @NonNull ViewGroup parent,
            int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_import_error, parent, false);
        return new Holder(view);
    }

    @Override
    public void onBindViewHolder(
            @NonNull Holder holder,
            int position) {
        ImportRowError e = items.get(position);
        holder.line.setText("Стр. " + e.getLine());
        holder.message.setText(
                e.getMessage() == null ? "" : e.getMessage());
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class Holder extends RecyclerView.ViewHolder {
        TextView line;
        TextView message;

        Holder(@NonNull View itemView) {
            super(itemView);
            line = itemView.findViewById(R.id.importErrorLine);
            message = itemView.findViewById(R.id.importErrorMessage);
        }
    }
}
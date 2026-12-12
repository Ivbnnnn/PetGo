package ru.mirea.petgo.android.bulk;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

import ru.mirea.petgo.android.R;

public class BulkResultAdapter
        extends RecyclerView.Adapter<BulkResultAdapter.Holder> {

    private final List<BulkItemResult> items = new ArrayList<>();

    public void submit(List<BulkItemResult> results) {
        items.clear();
        if (results != null) {
            items.addAll(results);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(
            @NonNull ViewGroup parent,
            int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_bulk_result, parent, false);
        return new Holder(view);
    }

    @Override
    public void onBindViewHolder(
            @NonNull Holder holder,
            int position) {
        BulkItemResult item = items.get(position);

        holder.id.setText(item.getId());

        if (item.isSuccess()) {
            holder.icon.setText("✓");
            holder.icon.setTextColor(0xFF10B981);
            holder.error.setVisibility(View.GONE);
        } else {
            holder.icon.setText("✕");
            holder.icon.setTextColor(0xFFB42318);
            holder.error.setVisibility(View.VISIBLE);
            holder.error.setText(
                    item.getError() == null || item.getError().codePoints().allMatch(Character::isWhitespace)
                            ? "Неизвестная ошибка"
                            : item.getError());
        }
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class Holder extends RecyclerView.ViewHolder {
        TextView icon;
        TextView id;
        TextView error;

        Holder(@NonNull View itemView) {
            super(itemView);
            icon = itemView.findViewById(R.id.bulkResultIcon);
            id = itemView.findViewById(R.id.bulkResultId);
            error = itemView.findViewById(R.id.bulkResultError);
        }
    }
}
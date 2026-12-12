package ru.mirea.petgo.android.walkrequest;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

import ru.mirea.petgo.android.R;

final class WalkRowsAdapter<T> extends RecyclerView.Adapter<WalkRowsAdapter.Holder> {
    interface Binding<T> {
        void bind(Holder row, T item);
    }

    private final List<T> items;
    private final Binding<T> binding;

    WalkRowsAdapter(List<T> items, Binding<T> binding) {
        this.items = items;
        this.binding = binding;
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Holder(LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_walk_row, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        holder.selection.setOnCheckedChangeListener(null);
        holder.selection.setVisibility(View.GONE);
        binding.bind(holder, items.get(position));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static final class Holder extends RecyclerView.ViewHolder {
        final TextView title;
        final TextView detail;
        final CheckBox selection;

        Holder(View view) {
            super(view);
            title = view.findViewById(R.id.walk_row_title);
            detail = view.findViewById(R.id.walk_row_detail);
            selection = view.findViewById(R.id.walk_row_selection);
        }
    }
}

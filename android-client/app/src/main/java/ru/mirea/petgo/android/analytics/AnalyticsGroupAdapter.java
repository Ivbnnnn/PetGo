package ru.mirea.petgo.android.analytics;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import ru.mirea.petgo.android.R;

public class AnalyticsGroupAdapter
        extends RecyclerView.Adapter<AnalyticsGroupAdapter.Holder> {

    private final List<NameCount> items = new ArrayList<>();

    public void submit(List<NameCount> data) {
        items.clear();
        if (data != null)
            items.addAll(data);
        notifyDataSetChanged();
    }

    public void submitMap(Map<String, Long> map) {
        items.clear();
        if (map != null) {
            for (Map.Entry<String, Long> e : map.entrySet()) {
                items.add(new NameCount(
                        e.getKey(),
                        e.getValue() == null ? 0L : e.getValue()));
            }
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(
            @NonNull ViewGroup parent,
            int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_analytics_group, parent, false);
        return new Holder(view);
    }

    @Override
    public void onBindViewHolder(
            @NonNull Holder holder,
            int position) {
        NameCount item = items.get(position);
        holder.name.setText(item.getName() == null ? "—" : item.getName());
        holder.count.setText(String.valueOf(item.getCount()));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class Holder extends RecyclerView.ViewHolder {
        TextView name;
        TextView count;

        Holder(@NonNull View itemView) {
            super(itemView);
            name = itemView.findViewById(R.id.analyticsGroupName);
            count = itemView.findViewById(R.id.analyticsGroupCount);
        }
    }
}
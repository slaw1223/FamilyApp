package com.example.familyapp.ui.shop;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.familyapp.data.Shop;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class ShopItemsAdapter extends RecyclerView.Adapter<ShopItemsAdapter.ViewHolder> {

    public interface OnItemClickListener {
        void onItemClick(String title, int price);
    }

    public interface OnItemLongClickListener {
        void onItemLongClick(String title);
    }

    private final List<Map.Entry<String, Integer>> items = new ArrayList<>();
    private final OnItemClickListener clickListener;
    private final OnItemLongClickListener longClickListener;

    public ShopItemsAdapter(OnItemClickListener clickListener,
                            OnItemLongClickListener longClickListener) {
        this.clickListener = clickListener;
        this.longClickListener = longClickListener;
    }

    public void submitItems(Map<String, Integer> map) {
        items.clear();
        if (map != null) {
            items.addAll(map.entrySet());
            items.sort((a, b) -> a.getKey().compareToIgnoreCase(b.getKey()));
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(android.R.layout.simple_list_item_2, parent, false);
        return new ViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Map.Entry<String, Integer> entry = items.get(position);
        String title = entry.getKey();
        int price = entry.getValue() != null ? entry.getValue() : 0;

        holder.title.setText(title);
        holder.subtitle.setText(price + " pts");

        holder.itemView.setOnClickListener(v -> {
            if (clickListener != null) {
                clickListener.onItemClick(title, price);
            }
        });

        holder.itemView.setOnLongClickListener(v -> {
            if (longClickListener != null) {
                longClickListener.onItemLongClick(title);
                return true;
            }
            return false;
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final TextView title;
        final TextView subtitle;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            title = itemView.findViewById(android.R.id.text1);
            subtitle = itemView.findViewById(android.R.id.text2);
        }
    }
}

package com.example.familyapp.ui.shop;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.familyapp.data.ShopPurchase;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class PurchaseHistoryAdapter extends RecyclerView.Adapter<PurchaseHistoryAdapter.ViewHolder> {

    private final List<ShopPurchase> items = new ArrayList<>();
    private final SimpleDateFormat dateFmt = new SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault());

    public void submitList(List<ShopPurchase> list) {
        items.clear();
        if (list != null) {
            items.addAll(list);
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
        ShopPurchase p = items.get(position);
        String buyer = p.getBuyerName() != null ? p.getBuyerName() : p.getBuyerUid();
        String title = p.getItemTitle() != null ? p.getItemTitle() : "Item";
        String dateStr = p.getPurchasedAt() != null
                ? dateFmt.format(p.getPurchasedAt().toDate())
                : "";

        holder.title.setText(buyer + " -> " + title);
        holder.subtitle.setText("-" + p.getPrice() + " pts" + (dateStr.isEmpty() ? "" : " • " + dateStr));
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

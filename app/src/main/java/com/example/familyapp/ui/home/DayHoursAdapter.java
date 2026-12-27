package com.example.familyapp.ui.home;

import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.familyapp.R;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class DayHoursAdapter extends RecyclerView.Adapter<DayHoursAdapter.HourViewHolder> {

    public interface OnHourClickListener {
        void onHourClick(HourSlot slot);
    }

    private final List<HourSlot> slots = new ArrayList<>();
    private final OnHourClickListener clickListener;

    public DayHoursAdapter(OnHourClickListener clickListener) {
        this.clickListener = clickListener;
        setHours(null);
    }

    public void setHours(List<HourSlot> customSlots) {
        slots.clear();
        if (customSlots != null && !customSlots.isEmpty()) {
            slots.addAll(customSlots);
        } else {
            for (int hour = 0; hour < 24; hour++) {
                String label = String.format(Locale.getDefault(), "%02d:00", hour);
                slots.add(new HourSlot(hour, label));
            }
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public HourViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_hour, parent, false);
        return new HourViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull HourViewHolder holder, int position) {
        HourSlot slot = slots.get(position);
        holder.textHour.setText(slot.getLabel());

        if (slot.getEvents().isEmpty()) {
            holder.textEvents.setText("");
            holder.textEvents.setHint("Brak wydarzeń");
        } else {
            holder.textEvents.setHint(null);
            holder.textEvents.setText(TextUtils.join("\n", slot.getEvents()));
        }

        holder.itemView.setOnClickListener(v -> {
            if (clickListener != null) {
                clickListener.onHourClick(slot);
            }
        });
    }

    @Override
    public int getItemCount() {
        return slots.size();
    }

    static class HourViewHolder extends RecyclerView.ViewHolder {
        TextView textHour;
        TextView textEvents;

        HourViewHolder(@NonNull View itemView) {
            super(itemView);
            textHour = itemView.findViewById(R.id.textHour);
            textEvents = itemView.findViewById(R.id.textEvents);
        }
    }
}

package com.example.familyapp.ui.groups;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.familyapp.R;
import com.example.familyapp.data.Group;

import java.util.List;
import java.util.Map;

public class GroupsAdapter extends RecyclerView.Adapter<GroupsAdapter.GroupViewHolder> {
    private List<Group> groupsList;
    private Map<String, Boolean> calendarSelection;

    private final OnGroupClickListener listener;
    private final OnCalendarToggleListener calendarListener;

    public interface OnGroupClickListener {
        void onGroupClick(Group group);
    }

    public interface OnCalendarToggleListener {
        void onCalendarToggle(Group group, boolean isSelected);
    }

    public GroupsAdapter(List<Group> groupsList,
                         Map<String, Boolean> calendarSelection,
                         OnGroupClickListener listener,
                         OnCalendarToggleListener calendarListener){
        this.groupsList = groupsList;
        this.calendarSelection = calendarSelection;
        this.listener = listener;
        this.calendarListener = calendarListener;
    }

    public void setCalendarSelection(Map<String, Boolean> calendarSelection) {
        this.calendarSelection = calendarSelection;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public GroupViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType){
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_group, parent, false);
        return  new GroupViewHolder(view);
    }

    @Override
    public  void onBindViewHolder(@NonNull GroupViewHolder holder, int position){
        Group group = groupsList.get(position);
        holder.textGroupName.setText(group.getName());

        int membersCount = (group.getMembers() != null) ? group.getMembers().size() : 0;

        holder.textGroupMembers.setText("Members: " + membersCount);

        holder.checkBox.setOnCheckedChangeListener(null);

        boolean isSelected = true;
        if (calendarSelection != null && group.getUid() != null) {
            Boolean val = calendarSelection.get(group.getUid());
            if (val != null){
                isSelected = val;
            }
        }
        holder.checkBox.setChecked(isSelected);

        holder.checkBox.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (calendarListener != null){
                calendarListener.onCalendarToggle(group, isChecked);
            }
        });

        holder.groupListLayout.setOnClickListener(v -> {
            if (listener != null){
                listener.onGroupClick(group);
            }
        });
    }

    @Override
    public int getItemCount() {
        return groupsList.size();
    }

    public static class GroupViewHolder extends RecyclerView.ViewHolder {
        LinearLayout groupListLayout;
        TextView textGroupMembers;
        TextView textGroupName;
        CheckBox checkBox;

        public GroupViewHolder(@NonNull View itemView) {
            super(itemView);
            groupListLayout = itemView.findViewById(R.id.groupListLayout);
            textGroupName = itemView.findViewById(R.id.textGroupName);
            checkBox = itemView.findViewById(R.id.checkBoxGroupCalendar);
            textGroupMembers = itemView.findViewById(R.id.textGroupMembers);

        }
    }
}

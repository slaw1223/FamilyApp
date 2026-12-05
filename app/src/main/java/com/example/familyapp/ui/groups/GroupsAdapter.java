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

import java.text.BreakIterator;
import java.util.List;

public class GroupsAdapter extends RecyclerView.Adapter<GroupsAdapter.GroupViewHolder> {
    private List<Group> groupsList;
    private final OnGroupClickListener listener;

    public interface OnGroupClickListener {
        void onGroupClick(Group group);
    }

    public GroupsAdapter(List<Group> groupsList, OnGroupClickListener listener){
        this.groupsList = groupsList;
        this.listener = listener;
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
        holder.checkBox.setChecked(group.getSelectedForCalendar());

        int membersCount = (group.getMembers() != null) ? group.getMembers().size() : 0;

        holder.textGroupMembers.setText("Members: " + membersCount);

        holder.groupListLayout.setOnClickListener(v -> {
            if (listener != null){
                listener.onGroupClick(group);
            }
        });

        holder.checkBox.setOnCheckedChangeListener((buttonView, isChecked) -> {
            group.setSelectedForCalendar(isChecked);
            //todo zapis do db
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

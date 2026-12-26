package com.example.familyapp.ui.group;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.familyapp.R;
import com.example.familyapp.data.User;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class GroupMembersAdapter extends RecyclerView.Adapter<GroupMembersAdapter.MemberViewHolder> {

    private List<User> members;
    private String adminUid;

    private String groupId;
    private final OnMemberClickListener clickListener;

    public GroupMembersAdapter(List<User> members, String adminUid, String groupId) {
        this.members = members != null ? members : new ArrayList<>();
        this.adminUid = adminUid;
        this.groupId = groupId;
        this.clickListener = null;
    }

    public interface OnMemberClickListener {
        void onMemberClick(User member);
    }

    public GroupMembersAdapter(List<User> members, String adminUid, String groupId,
                               OnMemberClickListener clickListener) {
        this.members = members != null ? members : new ArrayList<>();
        this.adminUid = adminUid;
        this.groupId = groupId;
        this.clickListener = clickListener;
    }


    public void updateMembers(List<User> newMembers, String newAdminUid, String newGroupId) {
        this.members = newMembers != null ? newMembers : new ArrayList<>();
        if (newAdminUid != null) {
            this.adminUid = newAdminUid;
        }
        if (newGroupId != null) {
            this.groupId = newGroupId;
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public MemberViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_group_member, parent, false);
        return new MemberViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull MemberViewHolder holder, int position) {
        User member = members.get(position);

        String name = (member.getName() != null && !member.getName().trim().isEmpty())
                ? member.getName().trim()
                : (member.getEmail() != null ? member.getEmail() : member.getUid());

        if (adminUid != null && adminUid.equals(member.getUid())) {
            name = name + " (Admin)";
        }

        holder.textMemberName.setText(name);

        holder.itemView.setOnClickListener(v -> {
            if (clickListener != null && member.getUid() != null) {
                clickListener.onMemberClick(member);
            }
        });


        if (member.getEmail() != null && !member.getEmail().trim().isEmpty()) {
            holder.textMemberEmail.setVisibility(View.VISIBLE);
            holder.textMemberEmail.setText(member.getEmail());
        } else {
            holder.textMemberEmail.setVisibility(View.GONE);
        }

        int points = 0;
        Map<String, Integer> pointsMap = member.getPoints();
        if (pointsMap != null && groupId != null) {
            Integer memberPoints = pointsMap.get(groupId);
            if (memberPoints != null) {
                points = memberPoints;
            }
        }

        holder.textMemberPoints.setText(points + "");

    }


    @Override
    public int getItemCount() {
        return members.size();
    }

    public static class MemberViewHolder extends RecyclerView.ViewHolder {
        TextView textMemberName;
        TextView textMemberEmail;
        TextView textMemberPoints;

        public MemberViewHolder(@NonNull View itemView) {
            super(itemView);
            textMemberName = itemView.findViewById(R.id.textMemberName);
            textMemberEmail = itemView.findViewById(R.id.textMemberEmail);
            textMemberPoints = itemView.findViewById(R.id.textMemberPoints);
        }
    }
}
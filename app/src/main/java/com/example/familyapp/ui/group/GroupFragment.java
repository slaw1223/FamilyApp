package com.example.familyapp.ui.group;

import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.fragment.NavHostFragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.familyapp.R;
import com.example.familyapp.data.User;
import com.example.familyapp.databinding.FragmentGroupBinding;

import java.util.ArrayList;
import java.util.List;

public class GroupFragment extends Fragment {

    private FragmentGroupBinding binding;
    private GroupViewModel groupViewModel;
    private GroupMembersAdapter membersAdapter;
    private String currentGroupId;
    private String currentAdminUid;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        groupViewModel = new ViewModelProvider(this).get(GroupViewModel.class);

        binding = FragmentGroupBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        currentGroupId = getArguments() != null ? getArguments().getString("groupId") : null;

        binding.recyclerViewGroupMembers.setLayoutManager(new LinearLayoutManager(requireContext()));

        membersAdapter = new GroupMembersAdapter(new ArrayList<>(), null, currentGroupId, member -> {
            if (currentGroupId == null || currentGroupId.trim().isEmpty() || member.getUid() == null) {
                return;
            }
            Bundle args = new Bundle();
            args.putString("groupId", currentGroupId);
            args.putString("memberUid", member.getUid());
            NavHostFragment.findNavController(GroupFragment.this)
                    .navigate(R.id.action_navigation_group_to_navigation_completed_events, args);
        });

        binding.recyclerViewGroupMembers.setAdapter(membersAdapter);

        binding.textGroupId.setText(currentGroupId != null ? "ID: " + currentGroupId : "");

        groupViewModel.getGroup().observe(getViewLifecycleOwner(), group -> {

            if (group != null) {
                binding.textGroupName.setText(group.getName());
                currentAdminUid = group.getAdmin();
                if (group.getUid() != null) {
                    currentGroupId = group.getUid();
                    binding.textGroupId.setText("ID: " + currentGroupId);
                }
                if (membersAdapter != null && groupViewModel.getMembers().getValue() != null) {
                    membersAdapter.updateMembers(groupViewModel.getMembers().getValue(), currentAdminUid, currentGroupId);
                }
                String currentUserUid = com.google.firebase.auth.FirebaseAuth.getInstance().getUid();
                boolean isAdmin = currentUserUid != null && currentUserUid.equals(currentAdminUid);
                binding.fabDeleteGroup.setVisibility(isAdmin ? View.VISIBLE : View.GONE);
                binding.fabLeaveGroup.setVisibility(isAdmin ? View.GONE : View.VISIBLE);
            }
        });

        groupViewModel.getMembers().observe(getViewLifecycleOwner(), this::renderMembersList);

        groupViewModel.getIsSelectedForCalendar().observe(getViewLifecycleOwner(), isSelected -> {
            binding.checkBoxGroupCalendar.setOnCheckedChangeListener(null);
            binding.checkBoxGroupCalendar.setChecked(Boolean.TRUE.equals(isSelected));
            binding.checkBoxGroupCalendar.setOnCheckedChangeListener((buttonView, checked) -> {
                if (currentGroupId != null && !currentGroupId.isEmpty()) {
                    groupViewModel.setGroupSelectedForCalendar(currentGroupId, checked);
                }
            });
        });

        groupViewModel.getCurrentUserPoints().observe(getViewLifecycleOwner(), points -> {
            if (binding != null) {
                int safePoints = points != null ? points : 0;
                binding.textUserPoints.setText("Your points: " + safePoints);
            }
        });


        groupViewModel.getMessage().observe(getViewLifecycleOwner(), message -> {
            if (message != null && !message.isEmpty()) {
                Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show();
                groupViewModel.clearMessage();
            }
        });

        groupViewModel.loadGroup(currentGroupId);

        binding.floatingActionButton.setOnClickListener(v -> {
            boolean isOpen = binding.fabMenuContainer.getVisibility() == View.VISIBLE;
            binding.fabMenuContainer.setVisibility(isOpen ? View.GONE : View.VISIBLE);
            binding.floatingActionButton.setRotation(isOpen ? 0f : 45f);
        });

        binding.fabCreateEvent.setOnClickListener(v -> {
            closeFabMenu();
            Bundle args = new Bundle();
            args.putString("groupId", currentGroupId);
            NavHostFragment.findNavController(GroupFragment.this)
                    .navigate(R.id.action_navigation_group_to_navigation_event_creation, args);
        });

        binding.fabCopyGroupCode.setOnClickListener(v -> {
            closeFabMenu();
            copyGroupIdToClipboard();
        });

        binding.fabOpenShop.setOnClickListener(v -> {
            closeFabMenu();
            Bundle args = new Bundle();
            args.putString("groupId", currentGroupId);
            NavHostFragment.findNavController(GroupFragment.this)
                    .navigate(R.id.action_navigation_group_to_navigation_shop, args);
        });


        binding.fabLeaveGroup.setOnClickListener(v -> {
            if (currentGroupId == null || currentGroupId.trim().isEmpty()) {
                return;
            }
            new AlertDialog.Builder(requireContext())
                    .setTitle("Leave group")
                    .setMessage("Are you sure you want to leave this group?")
                    .setPositiveButton("Leave", (dialog, which) -> groupViewModel.leaveGroup(currentGroupId))
                    .setNegativeButton("Cancel", null)
                    .show();
        });
        groupViewModel.getLeftGroup().observe(getViewLifecycleOwner(), left -> {
            if (Boolean.TRUE.equals(left)) {
                groupViewModel.clearLeftGroup();
                NavHostFragment.findNavController(GroupFragment.this).popBackStack();
            }
        });

        binding.fabDeleteGroup.setOnClickListener(v -> {
            if (currentGroupId == null || currentGroupId.trim().isEmpty()) {
                return;
            }
            new AlertDialog.Builder(requireContext())
                    .setTitle("Delete group")
                    .setMessage("Are you sure you want to delete this group?")
                    .setPositiveButton("Delete", ((dialog, which) -> groupViewModel.deleteGroup(currentGroupId)))
                    .setNegativeButton("Cancel", null)
                    .show();
        });
    }

    private void closeFabMenu() {
        binding.fabMenuContainer.setVisibility(View.GONE);
        binding.floatingActionButton.setRotation(0f);
    }

    private void renderMembersList(List<User> members) {
        if (membersAdapter != null) {
            membersAdapter.updateMembers(members, currentAdminUid, currentGroupId);
        }
    }

    private void copyGroupIdToClipboard() {
        if (currentGroupId == null || currentGroupId.trim().isEmpty()) {
            Toast.makeText(requireContext(), "No group ID to copy", Toast.LENGTH_SHORT).show();
            return;
        }

        ClipboardManager clipboard =
                (ClipboardManager) requireContext().getSystemService(Context.CLIPBOARD_SERVICE);
        if (clipboard != null) {
            ClipData clip = ClipData.newPlainText("Group ID", currentGroupId);
            clipboard.setPrimaryClip(clip);
            Toast.makeText(requireContext(), "Group ID copied", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
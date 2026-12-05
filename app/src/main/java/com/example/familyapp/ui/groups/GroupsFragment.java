package com.example.familyapp.ui.groups;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.fragment.NavHostFragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.familyapp.R;
import com.example.familyapp.databinding.FragmentGroupsBinding;

import java.util.HashMap;
import java.util.Map;

public class GroupsFragment extends Fragment {

    private FragmentGroupsBinding binding;
    private GroupsAdapter groupAdapter;
    private Map<String, Boolean> currentCalendarSelection = new HashMap<>();

    public View onCreateView(@NonNull LayoutInflater inflater,
                             ViewGroup container, Bundle savedInstanceState) {
        GroupsViewModel groupsViewModel =
                new ViewModelProvider(this).get(GroupsViewModel.class);

        binding = FragmentGroupsBinding.inflate(inflater, container, false);
        View root = binding.getRoot();

        binding.recyclerViewGroups.setLayoutManager(new LinearLayoutManager(getContext()));

        groupsViewModel.getCalendarSelection().observe(getViewLifecycleOwner(), selection -> {
            currentCalendarSelection = selection != null ? selection : new HashMap<>();
            if (groupAdapter != null) {
                groupAdapter.setCalendarSelection(currentCalendarSelection);
            }
        });

        groupsViewModel.getGroupList().observe(getViewLifecycleOwner(), groups -> {
            groupAdapter = new GroupsAdapter(groups, currentCalendarSelection, group -> {
                        Bundle args = new Bundle();
                        args.putString("groupId", group.getUid());

                        NavHostFragment.findNavController(GroupsFragment.this)
                                .navigate(R.id.action_navigation_groups_to_navigation_group, args);
                    },
                    (group, isSelected) -> groupsViewModel.setGroupSelectedForCalendar(group.getUid(), isSelected)
            );
            binding.recyclerViewGroups.setAdapter(groupAdapter);
        });

        groupsViewModel.getMessage().observe(getViewLifecycleOwner(), message -> {
            if (message != null && !message.isEmpty()) {
                Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show();
            }
        });

        binding.buttonCreateGroup.setOnClickListener(v -> {
            String groupName = binding.editTextGroupName.getText().toString();
            groupsViewModel.createGroup(groupName);
            binding.editTextGroupName.setText("");
        });

        return root;
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
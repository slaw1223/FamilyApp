package com.example.familyapp.ui.group;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.example.familyapp.databinding.FragmentGroupBinding;

public class GroupFragment extends Fragment {

    private FragmentGroupBinding binding;
    private GroupViewModel groupViewModel;
    private String currentGroupId;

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

        groupViewModel.getGroup().observe(getViewLifecycleOwner(), group -> {
            if (group != null) {
                 binding.textGroupName.setText(group.getName());
            }
        });

        groupViewModel.getIsSelectedForCalendar().observe(getViewLifecycleOwner(), isSelected -> {
            binding.checkBoxGroupCalendar.setOnCheckedChangeListener(null);
            binding.checkBoxGroupCalendar.setChecked(Boolean.TRUE.equals(isSelected));
            binding.checkBoxGroupCalendar.setOnCheckedChangeListener((buttonView, checked) -> {
                if (currentGroupId != null && !currentGroupId.isEmpty()) {
                    groupViewModel.setGroupSelectedForCalendar(currentGroupId, checked);
                }
            });
        });

        groupViewModel.getMessage().observe(getViewLifecycleOwner(), message -> {
            if (message != null && !message.isEmpty()) {
                Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show();
                groupViewModel.clearMessage();
            }
        });

        groupViewModel.loadGroup(currentGroupId);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
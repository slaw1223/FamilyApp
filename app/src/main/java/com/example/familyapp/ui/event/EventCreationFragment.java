package com.example.familyapp.ui.event;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.fragment.NavHostFragment;

import com.example.familyapp.data.Group;
import com.example.familyapp.databinding.FragmentEventCreationBinding;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

public class EventCreationFragment extends Fragment {

    private FragmentEventCreationBinding binding;
    private EventCreationViewModel viewModel;

    private final List<Group> groups = new ArrayList<>();
    private final Calendar startCalendar = Calendar.getInstance();
    private final Calendar endCalendar = Calendar.getInstance();
    private boolean hasStartDate = false;
    private boolean hasEndDate = false;


    private String preselectedGroupId;
    private boolean hasAppliedPreselection = false;

    private final SimpleDateFormat dateTimeFormat =
            new SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault());

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentEventCreationBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(EventCreationViewModel.class);

        preselectedGroupId = getArguments() != null
                ? getArguments().getString("groupId")
                : null;


        endCalendar.add(Calendar.HOUR_OF_DAY, 1);

        ArrayAdapter<String> spinnerAdapter = new ArrayAdapter<>(
                requireContext(),
                android.R.layout.simple_spinner_item,
                new ArrayList<>()
        );
        spinnerAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        binding.spinnerGroup.setAdapter(spinnerAdapter);

        viewModel.getUserGroups().observe(getViewLifecycleOwner(), loadedGroups -> {
            Group currentlySelected = null;
            int currentPos = binding.spinnerGroup.getSelectedItemPosition();
            if (currentPos >= 0 && currentPos < groups.size()) {
                currentlySelected = groups.get(currentPos);
            }

            groups.clear();
            List<String> names = new ArrayList<>();
            if (loadedGroups != null) {
                groups.addAll(loadedGroups);
                for (Group g : loadedGroups) {
                    names.add(g.getName() != null ? g.getName() : g.getUid());
                }
            }

            spinnerAdapter.clear();
            spinnerAdapter.addAll(names);
            spinnerAdapter.notifyDataSetChanged();

            int targetIndex = -1;

            if (!hasAppliedPreselection && preselectedGroupId != null && !preselectedGroupId.trim().isEmpty()) {
                targetIndex = findGroupIndexByUid(preselectedGroupId.trim());
                if (targetIndex != -1) {
                    hasAppliedPreselection = true;
                }
            }

            if (targetIndex == -1 && currentlySelected != null && currentlySelected.getUid() != null) {
                targetIndex = findGroupIndexByUid(currentlySelected.getUid());
            }

            if (targetIndex != -1) {
                final int selection = targetIndex;
                binding.spinnerGroup.post(() -> {
                    if (binding != null && selection < groups.size()) {
                        binding.spinnerGroup.setSelection(selection, false);
                    }
                });
            }
        });

        binding.buttonStartDateTime.setOnClickListener(v -> pickDateTime(startCalendar, true));
        binding.buttonEndDateTime.setOnClickListener(v -> pickDateTime(endCalendar, false));

        binding.buttonCreateEvent.setOnClickListener(v -> {
            String name = binding.editEventName.getText().toString();
            String content = binding.editEventContent.getText().toString();

            int points = 0;
            String pointsRaw = binding.editEventPoints.getText().toString().trim();
            if (!pointsRaw.isEmpty()) {
                try {
                    points = Integer.parseInt(pointsRaw);
                } catch (NumberFormatException ignored) {
                    points = 0;
                }
            }

            int selectedPos = binding.spinnerGroup.getSelectedItemPosition();
            String selectedGroupId = (selectedPos >= 0 && selectedPos < groups.size())
                    ? groups.get(selectedPos).getUid()
                    : null;

            viewModel.createEvent(
                    name,
                    content,
                    hasStartDate ? startCalendar.getTime() : null,
                    hasEndDate ? endCalendar.getTime() : null,
                    points,
                    selectedGroupId
            );
        });

        viewModel.getIsSaving().observe(getViewLifecycleOwner(), saving ->
                binding.buttonCreateEvent.setEnabled(!Boolean.TRUE.equals(saving)));

        viewModel.getMessage().observe(getViewLifecycleOwner(), msg -> {
            if (msg != null && !msg.isEmpty()) {
                Toast.makeText(requireContext(), msg, Toast.LENGTH_SHORT).show();
                viewModel.clearMessage();
            }
        });

        viewModel.getEventCreated().observe(getViewLifecycleOwner(), created -> {
            if (Boolean.TRUE.equals(created)) {
                viewModel.clearEventCreated();
                NavHostFragment.findNavController(this).popBackStack();
            }
        });
    }

    private void pickDateTime(Calendar target, boolean isStart) {
        new DatePickerDialog(
                requireContext(),
                (dp, year, month, dayOfMonth) -> {
                    target.set(Calendar.YEAR, year);
                    target.set(Calendar.MONTH, month);
                    target.set(Calendar.DAY_OF_MONTH, dayOfMonth);

                    new TimePickerDialog(
                            requireContext(),
                            (tp, hourOfDay, minute) -> {
                                target.set(Calendar.HOUR_OF_DAY, hourOfDay);
                                target.set(Calendar.MINUTE, minute);
                                target.set(Calendar.SECOND, 0);

                                if (isStart) {
                                    hasStartDate = true;
                                    binding.buttonStartDateTime.setText("Start: " + dateTimeFormat.format(target.getTime()));
                                    if (!hasEndDate) {
                                        endCalendar.setTimeInMillis(target.getTimeInMillis());
                                        endCalendar.add(Calendar.HOUR_OF_DAY, 1);
                                        hasEndDate = true;
                                        binding.buttonEndDateTime.setText("End: " + dateTimeFormat.format(endCalendar.getTime()));
                                    }
                                } else {
                                    hasEndDate = true;
                                    binding.buttonEndDateTime.setText("End: " + dateTimeFormat.format(target.getTime()));
                                }
                            },
                            target.get(Calendar.HOUR_OF_DAY),
                            target.get(Calendar.MINUTE),
                            true
                    ).show();
                },
                target.get(Calendar.YEAR),
                target.get(Calendar.MONTH),
                target.get(Calendar.DAY_OF_MONTH)
        ).show();
    }

    private int findGroupIndexByUid(String uid) {
        if (uid == null) {
            return -1;
        }
        for (int i = 0; i < groups.size(); i++) {
            Group g = groups.get(i);
            if (g != null && uid.equals(g.getUid())) {
                return i;
            }
        }
        return -1;
    }


    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}

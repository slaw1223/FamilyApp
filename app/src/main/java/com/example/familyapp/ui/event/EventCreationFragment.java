package com.example.familyapp.ui.event;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.fragment.NavHostFragment;

import com.example.familyapp.data.Group;
import com.example.familyapp.databinding.FragmentEventCreationBinding;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldPath;
import com.google.firebase.firestore.FirebaseFirestore;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

public class EventCreationFragment extends Fragment {

    private static class MemberOption {
        final String uid; // null oznacza "All"
        final String label;

        MemberOption(String uid, String label) {
            this.uid = uid;
            this.label = label;
        }
    }

    private FragmentEventCreationBinding binding;
    private EventCreationViewModel viewModel;

    private final List<Group> groups = new ArrayList<>();
    private final List<MemberOption> memberOptions = new ArrayList<>();
    private ArrayAdapter<String> spinnerMembersAdapter;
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

        ArrayAdapter<String> spinnerGroupsAdapter = new ArrayAdapter<>(
                requireContext(),
                android.R.layout.simple_spinner_item,
                new ArrayList<>()
        );
        spinnerGroupsAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        binding.spinnerGroup.setAdapter(spinnerGroupsAdapter);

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

            spinnerGroupsAdapter.clear();
            spinnerGroupsAdapter.addAll(names);
            spinnerGroupsAdapter.notifyDataSetChanged();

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

        spinnerMembersAdapter = new ArrayAdapter<>(
                requireContext(),
                android.R.layout.simple_spinner_item,
                new ArrayList<>()
        );
        spinnerMembersAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        binding.spinnerMembers.setAdapter(spinnerMembersAdapter);
        resetMembersSpinnerToAllOnly();

        binding.spinnerGroup.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (position >= 0 && position < groups.size()){
                    loadMembersForGroup(groups.get(position));
                } else {
                    resetMembersSpinnerToAllOnly();
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
                resetMembersSpinnerToAllOnly();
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

            int selectedGroupPos = binding.spinnerGroup.getSelectedItemPosition();
            String selectedGroupId = (selectedGroupPos >= 0 && selectedGroupPos < groups.size())
                    ? groups.get(selectedGroupPos).getUid()
                    : null;

            int selectedMemberPos = binding.spinnerMembers.getSelectedItemPosition();
            String assignedTo = (selectedMemberPos >= 0 && selectedMemberPos < memberOptions.size())
                    ? memberOptions.get(selectedMemberPos).uid
                    : null;

            viewModel.createEvent(
                    name,
                    content,
                    hasStartDate ? startCalendar.getTime() : null,
                    hasEndDate ? endCalendar.getTime() : null,
                    points,
                    selectedGroupId,
                    assignedTo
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

    private void resetMembersSpinnerToAllOnly() {
        memberOptions.clear();
        memberOptions.add(new MemberOption(null, "All"));
        memberOptions.add(new MemberOption(EventCreationViewModel.ASSIGNED_RANDOM, "Random"));

        List<String> labels = new ArrayList<>();
        labels.add("All");
        labels.add("Random");

        if (spinnerMembersAdapter != null) {
            spinnerMembersAdapter.clear();
            spinnerMembersAdapter.addAll(labels);
            spinnerMembersAdapter.notifyDataSetChanged();
        }
        if (binding != null) {
            binding.spinnerMembers.setSelection(0, false);
        }
    }

    private void loadMembersForGroup(Group group) {
        resetMembersSpinnerToAllOnly();

        if (group == null || group.getMembers() == null || group.getMembers().isEmpty()) {
            return;
        }

        String currentUid = FirebaseAuth.getInstance().getUid();
        List<String> candidateUids = new ArrayList<>();
        for (String uid : group.getMembers()) {
            if (uid != null && !uid.trim().isEmpty() && !uid.equals(currentUid)) {
                if (!candidateUids.contains(uid)) {
                    candidateUids.add(uid);
                }
            }
        }

        if (candidateUids.isEmpty()) {
            return;
        }

        FirebaseFirestore db = FirebaseFirestore.getInstance();
        List<MemberOption> fetched = new ArrayList<>();
        int totalBatches = (candidateUids.size() + 29) / 30;
        final int[] completedBatches = {0};

        for (int i = 0; i < candidateUids.size(); i += 30) {
            List<String> batch = candidateUids.subList(i, Math.min(i + 30, candidateUids.size()));
            db.collection("users")
                    .whereIn(FieldPath.documentId(), batch)
                    .get()
                    .addOnSuccessListener(snapshot -> {
                        if (snapshot != null) {
                            for (DocumentSnapshot doc : snapshot.getDocuments()) {
                                String uid = doc.getId();
                                String name = doc.getString("name");
                                String email = doc.getString("email");
                                String label = (name != null && !name.trim().isEmpty())
                                        ? name.trim()
                                        : (email != null && !email.trim().isEmpty() ? email.trim() : uid);
                                fetched.add(new MemberOption(uid, label));
                            }
                        }
                    })
                    .addOnCompleteListener(task -> {
                        completedBatches[0]++;
                        if (completedBatches[0] == totalBatches && binding != null) {
                            fetched.sort((a, b) -> a.label.compareToIgnoreCase(b.label));

                            memberOptions.clear();
                            memberOptions.add(new MemberOption(null, "All"));
                            memberOptions.add(new MemberOption(EventCreationViewModel.ASSIGNED_RANDOM, "Random"));
                            memberOptions.addAll(fetched);

                            List<String> labels = new ArrayList<>();
                            for (MemberOption option : memberOptions) {
                                labels.add(option.label);
                            }

                            spinnerMembersAdapter.clear();
                            spinnerMembersAdapter.addAll(labels);
                            spinnerMembersAdapter.notifyDataSetChanged();
                            binding.spinnerMembers.setSelection(0, false);
                        }
                    });
        }
    }



    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}

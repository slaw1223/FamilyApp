package com.example.familyapp.ui.event;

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

import com.example.familyapp.data.Event;
import com.example.familyapp.databinding.FragmentEventBinding;

import java.text.SimpleDateFormat;
import java.util.Locale;

public class EventFragment extends Fragment {

    private FragmentEventBinding binding;
    private EventViewModel viewModel;

    private final SimpleDateFormat dateFmt =
            new SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault());

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentEventBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(EventViewModel.class);

        String eventId = getArguments() != null ? getArguments().getString("eventId") : null;
        viewModel.loadEvent(eventId);

        binding.buttonCompleteEvent.setOnClickListener(v -> viewModel.completeEvent());

        viewModel.getEvent().observe(getViewLifecycleOwner(), this::renderEvent);

        viewModel.getIsUpdating().observe(getViewLifecycleOwner(), updating -> {
            if (Boolean.TRUE.equals(updating)) {
                binding.buttonCompleteEvent.setEnabled(false);
            } else {
                renderEvent(viewModel.getEvent().getValue());
            }
        });

        binding.buttonDeleteEvent.setOnClickListener(v -> viewModel.deleteEvent());

        viewModel.getMessage().observe(getViewLifecycleOwner(), msg -> {
            if (msg != null && !msg.isEmpty()) {
                Toast.makeText(requireContext(), msg, Toast.LENGTH_SHORT).show();
                viewModel.clearMessage();
            }
        });

        viewModel.getCompletedAndClosed().observe(getViewLifecycleOwner(), closed -> {
            if (Boolean.TRUE.equals(closed)) {
                NavHostFragment.findNavController(this).popBackStack();
            }
        });

        viewModel.getCreatedByName().observe(getViewLifecycleOwner(), name -> {
            if (binding != null) {
                String label = (name != null && !name.trim().isEmpty()) ? name.trim() : "-";
                binding.textCreatedBy.setText("Created by: " + label);
            }
        });

        viewModel.getAssignedToName().observe(getViewLifecycleOwner(), name -> {
            if (binding != null) {
                String label = (name != null && !name.trim().isEmpty()) ? name.trim() : "All";
                binding.textAssignedTo.setText("Assigned to: " + label);
            }
        });

    }

    private void renderEvent(@Nullable Event event) {
        if (binding == null || event == null) {
            return;
        }

        binding.textEventName.setText(event.getName() != null ? event.getName() : "Event");
        binding.textEventContent.setText(event.getContent() != null ? event.getContent() : "");
        binding.textEventPoints.setText("Points: " + event.getPoints());

        String start = event.getStartingDate() != null ? dateFmt.format(event.getStartingDate()) : "-";
        String end = event.getEndingDate() != null ? dateFmt.format(event.getEndingDate()) : "-";
        binding.textEventDates.setText(start + " - " + end);

        String currentUid = viewModel.getCurrentUserUid();
        boolean isCreator = currentUid != null && currentUid.equals(event.getCreatedBy());
        boolean isCompleted = event.isCompletion();
        boolean isUpdating = Boolean.TRUE.equals(viewModel.getIsUpdating().getValue());

        if (isCompleted) {
            binding.textEventStatus.setText("Status: Completed");
            binding.buttonCompleteEvent.setEnabled(false);
            binding.buttonCompleteEvent.setVisibility(View.VISIBLE);
            binding.buttonDeleteEvent.setVisibility(View.GONE);
            binding.buttonCompleteEvent.setText("Completed");
        } else if (isCreator) {
            binding.textEventStatus.setText("Status: Created by you (cannot complete own event)");
            binding.buttonCompleteEvent.setVisibility(View.GONE);
            binding.buttonDeleteEvent.setVisibility(View.VISIBLE);
        } else {
            binding.textEventStatus.setText("Status: Open");
            binding.buttonCompleteEvent.setVisibility(View.VISIBLE);
            binding.buttonDeleteEvent.setVisibility(View.GONE);
            binding.buttonCompleteEvent.setText("Complete event");

        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}

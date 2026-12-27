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
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.familyapp.R;
import com.example.familyapp.data.Event;

import java.util.ArrayList;
import java.util.List;

public class CompletedEventsFragment extends Fragment {

    private CompletedEventsViewModel viewModel;
    private CompletedEventsAdapter adapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_completed_events, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        String groupId = getArguments() != null ? getArguments().getString("groupId") : null;
        String memberUid = getArguments() != null ? getArguments().getString("memberUid") : null;

        RecyclerView recyclerView = view.findViewById(R.id.recyclerViewCompletedEvents);
        recyclerView.setLayoutManager(new LinearLayoutManager(requireContext()));

        adapter = new CompletedEventsAdapter(new ArrayList<>(), event -> {
            if (event.getUid() == null || event.getUid().trim().isEmpty()) {
                return;
            }
            Bundle args = new Bundle();
            args.putString("eventId", event.getUid());
            NavHostFragment.findNavController(CompletedEventsFragment.this)
                    .navigate(R.id.action_navigation_completed_events_to_navigation_event, args);
        });
        recyclerView.setAdapter(adapter);

        viewModel = new ViewModelProvider(this).get(CompletedEventsViewModel.class);
        viewModel.getEvents().observe(getViewLifecycleOwner(), events -> adapter.submitList(events));
        viewModel.getMessage().observe(getViewLifecycleOwner(), msg -> {
            if (msg != null && !msg.isEmpty()) {
                Toast.makeText(requireContext(), msg, Toast.LENGTH_SHORT).show();
                viewModel.clearMessage();
            }
        });

        viewModel.loadCompletedEvents(groupId, memberUid);
    }
}

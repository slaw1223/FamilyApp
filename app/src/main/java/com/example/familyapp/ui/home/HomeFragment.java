package com.example.familyapp.ui.home;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.fragment.NavHostFragment;

import com.example.familyapp.R;
import com.example.familyapp.data.Event;
import com.example.familyapp.databinding.FragmentHomeBinding;

public class HomeFragment extends Fragment {

    private FragmentHomeBinding binding;

    public View onCreateView(@NonNull LayoutInflater inflater,
                             ViewGroup container, Bundle savedInstanceState) {
        HomeViewModel homeViewModel =
                new ViewModelProvider(this).get(HomeViewModel.class);

        binding = FragmentHomeBinding.inflate(inflater, container, false);
        View root = binding.getRoot();

        binding.dayTimelineView.setOnTimelineClickListener(new DayTimelineView.OnTimelineClickListener() {
            @Override
            public void onEventClick(Event event) {
                if (event == null || event.getUid() == null || event.getUid().trim().isEmpty()) {
                    return;
                }
                Bundle args = new Bundle();
                args.putString("eventId", event.getUid().trim());
                NavHostFragment.findNavController(HomeFragment.this)
                        .navigate(R.id.action_navigation_home_to_navigation_event, args);
            }

            @Override
            public void onEmptyHourClick(int hour) {
                // todo tworzenie eventu z konkretną godziną -> EventCreationFragment
            }
        });

        binding.monthGridView.setOnDateSelectedListener(new MonthGridView.OnDateSelectedListener() {
            @Override
            public void onDateSelected(int year, int month, int dayOfMonth) {
                homeViewModel.selectDate(year, month, dayOfMonth);
                binding.scrollDay.post(() ->
                        binding.scrollDay.smoothScrollTo(0, binding.dayTimelineView.getHourOffsetPx(8)));
            }

            @Override
            public void onMonthChanged(java.util.Date monthStart, java.util.Date monthEnd) {
                homeViewModel.selectMonthRange(monthStart, monthEnd);
            }
        });

        homeViewModel.getMonthEvents().observe(getViewLifecycleOwner(),
                events -> binding.monthGridView.setEventsForMonth(events));

        binding.monthGridView.notifyInitialMonthRange();


        homeViewModel.getDayStart().observe(getViewLifecycleOwner(), start ->
                binding.dayTimelineView.setDayRange(start, homeViewModel.getDayEnd().getValue()));

        homeViewModel.getDayEnd().observe(getViewLifecycleOwner(), end ->
                binding.dayTimelineView.setDayRange(homeViewModel.getDayStart().getValue(), end));

        homeViewModel.getDayEvents().observe(getViewLifecycleOwner(),
                events -> binding.dayTimelineView.setEvents(events));

        homeViewModel.getMessage().observe(getViewLifecycleOwner(), msg -> {
            if (msg != null && !msg.isEmpty()) {
                Toast.makeText(requireContext(), msg, Toast.LENGTH_SHORT).show();
            }
        });

        return root;
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}

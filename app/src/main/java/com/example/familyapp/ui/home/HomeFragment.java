package com.example.familyapp.ui.home;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.familyapp.databinding.FragmentHomeBinding;

public class HomeFragment extends Fragment {

    private FragmentHomeBinding binding;

    public View onCreateView(@NonNull LayoutInflater inflater,
                             ViewGroup container, Bundle savedInstanceState) {
        HomeViewModel homeViewModel =
                new ViewModelProvider(this).get(HomeViewModel.class);

        binding = FragmentHomeBinding.inflate(inflater, container, false);
        View root = binding.getRoot();

        DayHoursAdapter hoursAdapter = new DayHoursAdapter(slot -> {
            //todo tworzenie eventów. Dla danej godziny i dnia -> slot.getHour()
        });

        binding.recyclerDay.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.recyclerDay.setAdapter(hoursAdapter);

        binding.calendarView.setOnDateChangeListener((view, year, month, dayOfMonth) -> {
            // month -> (0 = styczeń, 1 = luty itd.)
//      todo      homeViewModel.selectDate(year, month, dayOfMonth);
            binding.recyclerDay.scrollToPosition(8);
        });


        return root;
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
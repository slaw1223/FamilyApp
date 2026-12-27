package com.example.familyapp.ui.shop;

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

import com.example.familyapp.databinding.FragmentShopCreationBinding;

public class ShopCreationFragment extends Fragment {

    private FragmentShopCreationBinding binding;
    private ShopCreationViewModel viewModel;
    private String groupId;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentShopCreationBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        groupId = getArguments() != null ? getArguments().getString("groupId") : null;
        viewModel = new ViewModelProvider(this).get(ShopCreationViewModel.class);

        binding.buttonSaveItem.setOnClickListener(v -> {
            String title = binding.editItemTitle.getText().toString();
            String priceRaw = binding.editItemPrice.getText().toString().trim();
            int price = 0;
            try {
                price = Integer.parseInt(priceRaw);
            } catch (NumberFormatException ignored) {
                price = 0;
            }
            viewModel.addOrUpdateItem(groupId, title, price);
        });

        viewModel.getMessage().observe(getViewLifecycleOwner(), msg -> {
            if (msg != null && !msg.isEmpty()) {
                Toast.makeText(requireContext(), msg, Toast.LENGTH_SHORT).show();
                viewModel.clearMessage();
            }
        });

        viewModel.getSaved().observe(getViewLifecycleOwner(), saved -> {
            if (Boolean.TRUE.equals(saved)) {
                viewModel.clearSaved();
                NavHostFragment.findNavController(this).popBackStack();
            }
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}

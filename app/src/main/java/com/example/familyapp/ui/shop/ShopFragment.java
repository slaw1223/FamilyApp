package com.example.familyapp.ui.shop;

import android.app.AlertDialog;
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
import com.example.familyapp.databinding.FragmentShopBinding;

public class ShopFragment extends Fragment {

    private FragmentShopBinding binding;
    private ShopViewModel viewModel;
    private ShopCreationViewModel creationViewModel;
    private ShopItemsAdapter itemsAdapter;
    private PurchaseHistoryAdapter historyAdapter;
    private String groupId;
    private boolean isAdmin = false;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentShopBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        groupId = getArguments() != null ? getArguments().getString("groupId") : null;

        viewModel = new ViewModelProvider(this).get(ShopViewModel.class);
        creationViewModel = new ViewModelProvider(this).get(ShopCreationViewModel.class);

        binding.recyclerViewShopItems.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.recyclerViewPurchaseHistory.setLayoutManager(new LinearLayoutManager(requireContext()));

        viewModel.getUserPoints().observe(getViewLifecycleOwner(), points -> {
            if (binding != null) {
                int safePoints = points != null ? points : 0;
                binding.shopPoints.setText("Your points: " + safePoints);
            }
        });


        itemsAdapter = new ShopItemsAdapter(
                (title, price) -> new AlertDialog.Builder(requireContext())
                        .setTitle("Buy item")
                        .setMessage("Buy \"" + title + "\" for " + price + " pts?")
                        .setPositiveButton("Buy", (d, w) -> viewModel.buyItem(groupId, title))
                        .setNegativeButton("Cancel", null)
                        .show(),
                title -> {
                    if (!isAdmin) return;
                    new AlertDialog.Builder(requireContext())
                            .setTitle("Remove item")
                            .setMessage("Remove \"" + title + "\" from shop?")
                            .setPositiveButton("Remove", (d, w) -> creationViewModel.removeItem(groupId, title))
                            .setNegativeButton("Cancel", null)
                            .show();
                }
        );

        historyAdapter = new PurchaseHistoryAdapter();

        binding.recyclerViewShopItems.setAdapter(itemsAdapter);
        binding.recyclerViewPurchaseHistory.setAdapter(historyAdapter);

        binding.fabAddShopItem.setOnClickListener(v -> {
            Bundle args = new Bundle();
            args.putString("groupId", groupId);
            NavHostFragment.findNavController(this)
                    .navigate(R.id.action_navigation_shop_to_navigation_shop_creation, args);
        });

        viewModel.getIsAdmin().observe(getViewLifecycleOwner(), admin -> {
            isAdmin = Boolean.TRUE.equals(admin);
            binding.fabAddShopItem.setVisibility(isAdmin ? View.VISIBLE : View.GONE);
        });

        viewModel.getShop().observe(getViewLifecycleOwner(), shop -> {
            boolean empty = shop == null || shop.getItems() == null || shop.getItems().isEmpty();
            binding.textEmptyItems.setVisibility(empty ? View.VISIBLE : View.GONE);
            itemsAdapter.submitItems(shop != null ? shop.getItems() : null);
        });

        viewModel.getPurchases().observe(getViewLifecycleOwner(), list -> {
            boolean empty = list == null || list.isEmpty();
            binding.textEmptyPurchases.setVisibility(empty ? View.VISIBLE : View.GONE);
            historyAdapter.submitList(list);
        });

        viewModel.getMessage().observe(getViewLifecycleOwner(), msg -> {
            if (msg != null && !msg.isEmpty()) {
                Toast.makeText(requireContext(), msg, Toast.LENGTH_SHORT).show();
                viewModel.clearMessage();
            }
        });

        viewModel.loadShop(groupId);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}

package com.example.familyapp;

import android.os.Bundle;
import android.view.View;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.navigation.NavController;
import androidx.navigation.Navigation;
import androidx.navigation.ui.AppBarConfiguration;
import androidx.navigation.ui.NavigationUI;

import com.example.familyapp.databinding.ActivityMainBinding;
import com.google.android.material.bottomnavigation.BottomNavigationView;

public class MainActivity extends AppCompatActivity {

    private ActivityMainBinding binding;
    private NavController navController;
    private AppBarConfiguration appBarConfiguration;
    private boolean resetGroupsOnNextOpen = false;


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        binding = ActivityMainBinding.inflate(getLayoutInflater());
        EdgeToEdge.enable(this);
        setContentView(binding.getRoot());

        setSupportActionBar(binding.toolbar);

        View appBarLayout = binding.appBarLayout;
        View navHostContainer = findViewById(R.id.nav_host_fragment_activity_main);
        BottomNavigationView navView = binding.navView;

        ViewCompat.setOnApplyWindowInsetsListener(binding.getRoot(), (rootView, windowInsets) -> {
            Insets systemBars = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars());

            appBarLayout.setPadding(
                    systemBars.left,
                    systemBars.top,
                    systemBars.right,
                    0
            );

            navHostContainer.setPadding(
                    systemBars.left,
                    0,
                    systemBars.right,
                    0
            );
            
            navView.setPadding(
                    navView.getPaddingLeft(),
                    0,
                    navView.getPaddingRight(),
                    systemBars.bottom
            );

            return windowInsets;
        });

        this.appBarConfiguration = new AppBarConfiguration.Builder(
                R.id.navigation_home, R.id.navigation_groups, R.id.navigation_user)
                .build();

        this.navController = Navigation.findNavController(this, R.id.nav_host_fragment_activity_main);
        NavigationUI.setupWithNavController(binding.toolbar, navController, appBarConfiguration);
        NavigationUI.setupWithNavController(navView, navController);

        this.navController.addOnDestinationChangedListener((controller, destination, arguments) -> {
            if (destination.getId() == R.id.navigation_groups && resetGroupsOnNextOpen) {
                resetGroupsOnNextOpen = false;
                controller.popBackStack(R.id.navigation_groups, false);
            }
        });

    }

    public void resetGroupsTab() {
        resetGroupsOnNextOpen = true;
        if (navController != null && navController.getCurrentDestination() != null
                && navController.getCurrentDestination().getId() == R.id.navigation_groups) {
            resetGroupsOnNextOpen = false;
            navController.popBackStack(R.id.navigation_groups, false);
        }
    }


    @Override
    public boolean onSupportNavigateUp() {
        return (navController != null && appBarConfiguration != null
                && NavigationUI.navigateUp(navController, appBarConfiguration))
                || super.onSupportNavigateUp();
    }
}

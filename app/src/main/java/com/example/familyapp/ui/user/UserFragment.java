package com.example.familyapp.ui.user;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.example.familyapp.MainActivity;
import com.example.familyapp.databinding.FragmentUserBinding;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

public class UserFragment extends Fragment {

    private FragmentUserBinding binding;
    private UserViewModel userViewModel;

    public View onCreateView(@NonNull LayoutInflater inflater,
                             ViewGroup container, Bundle savedInstanceState) {
        userViewModel = new ViewModelProvider(this).get(UserViewModel.class);

        binding = FragmentUserBinding.inflate(inflater, container, false);
        View root = binding.getRoot();

        checkInitialState();

        binding.buttonCreate.setOnClickListener(v -> {
            String name = binding.editTextName.getText().toString();
            String email = binding.editTextEmail.getText().toString();
            String password = binding.editTextPassword.getText().toString();

            userViewModel.createUser(name, email, password);

            binding.editTextName.setText("");
            binding.editTextEmail.setText("");
            binding.editTextPassword.setText("");
        });

        binding.buttonLogIn.setOnClickListener(v -> {
            String email = binding.editTextLoginEmail.getText().toString();
            String password = binding.editTextLoginPassword.getText().toString();

            userViewModel.logInUser(email, password);

            binding.editTextLoginEmail.setText("");
            binding.editTextLoginPassword.setText("");
        });

        binding.buttonResetPassword.setOnClickListener(v -> {
            String email = binding.editTextResetPassword.getText().toString();
            userViewModel.resetPassword(email);
        });

        binding.buttonLogout.setOnClickListener(v -> {
            userViewModel.logOutUser();
            showSignUpView();

            if (getActivity() instanceof MainActivity) {
                ((MainActivity) requireActivity()).resetGroupsTab();
            }
        });

        binding.buttonGoToLogin.setOnClickListener(v -> {
            showLoginView();
        });

        binding.buttonGoToSignup.setOnClickListener(v -> {
            showSignUpView();
        });

        binding.buttonGoToResetPassword.setOnClickListener(v -> {
            showResetPasswordView();
        });

        binding.buttonGoToLoginFromResetPassword.setOnClickListener(v -> {
            showLoginView();
        });

        userViewModel.getText().observe(getViewLifecycleOwner(), message -> {
            if (message != null && !message.isEmpty()) {
                Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show();
                checkInitialState();
                userViewModel.clearMessage();
            }
        });


        return root;
    }

    private void checkInitialState() {
        FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();
        if (currentUser != null) {
            showLoggedInView(currentUser);
        } else {
            showSignUpView();
        }
    }

    private void showResetPasswordView(){
        binding.layoutNotLoggedIn.setVisibility(View.GONE);
        binding.layoutLogInPage.setVisibility(View.GONE);
        binding.layoutLoggedIn.setVisibility(View.GONE);
        binding.layoutResetPassword.setVisibility(View.VISIBLE);
    }

    private void showSignUpView() {
        binding.layoutNotLoggedIn.setVisibility(View.VISIBLE);
        binding.layoutLogInPage.setVisibility(View.GONE);
        binding.layoutLoggedIn.setVisibility(View.GONE);
        binding.layoutResetPassword.setVisibility(View.GONE);
    }

    private void showLoginView() {
        binding.layoutNotLoggedIn.setVisibility(View.GONE);
        binding.layoutLogInPage.setVisibility(View.VISIBLE);
        binding.layoutLoggedIn.setVisibility(View.GONE);
        binding.layoutResetPassword.setVisibility(View.GONE);
    }

    private void showLoggedInView(FirebaseUser currentUser) {
        binding.layoutNotLoggedIn.setVisibility(View.GONE);
        binding.layoutLogInPage.setVisibility(View.GONE);
        binding.layoutLoggedIn.setVisibility(View.VISIBLE);
        binding.layoutResetPassword.setVisibility(View.GONE);

        String currentName = userViewModel.getLoggedInUserName().getValue();
        if (currentName != null && !currentName.trim().isEmpty()) {
            binding.textUserName.setText("Logged in as: " + currentName);
        } else {
            binding.textUserName.setText("Logged in");
        }
        binding.textUserEmail.setText(currentUser.getEmail());
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
package com.example.familyapp.ui.user;

import android.view.View;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.familyapp.data.User;
import com.google.firebase.Firebase;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.UserProfileChangeRequest;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;

import org.w3c.dom.Text;


public class UserViewModel extends ViewModel {

    private final FirebaseAuth mAuth;
    private final FirebaseFirestore db;

    private final MutableLiveData<String> mMessage;
    private final MutableLiveData<User> mCreatedUser = new MutableLiveData<>();
    private final MutableLiveData<String> mLoggedInUserName = new MutableLiveData<>();

    private FirebaseAuth.AuthStateListener authStateListener;
    private ListenerRegistration userProfileListener;

    public UserViewModel() {
        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        mMessage = new MutableLiveData<>();

        setupAuthListener();
    }

    public LiveData<String> getText() {
        return mMessage;
    }

    public void clearMessage(){
        mMessage.setValue(null);
    }

    public LiveData<User> getCreatedUser(){
        return mCreatedUser;
    }

    public LiveData<String> getLoggedInUserName(){
        return mLoggedInUserName;
    }

    private void setupAuthListener() {
        authStateListener = firebaseAuth -> {
            FirebaseUser firebaseUser = firebaseAuth.getCurrentUser();
            detachUserProfileListener();

            if (firebaseUser == null) {
                mLoggedInUserName.setValue(null);
            } else {
                loadUserName(firebaseUser);
            }
        };
        mAuth.addAuthStateListener(authStateListener);
    }

    private void loadUserName(FirebaseUser firebaseUser) {
        String uid = firebaseUser.getUid();
        String fallbackName = firebaseUser.getDisplayName() != null && !firebaseUser.getDisplayName().trim().isEmpty()
                ? firebaseUser.getDisplayName().trim()
                : firebaseUser.getEmail();

        userProfileListener = db.collection("users").document(uid)
                .addSnapshotListener((snapshot, error) -> {
                    if (error != null) {
                        mLoggedInUserName.setValue(fallbackName);
                        return;
                    }

                    if (snapshot != null && snapshot.exists()) {
                        User user = snapshot.toObject(User.class);
                        if (user != null && user.getName() != null && !user.getName().trim().isEmpty()) {
                            mLoggedInUserName.setValue(user.getName().trim());
                        } else {
                            mLoggedInUserName.setValue(fallbackName);
                        }
                    } else {
                        mLoggedInUserName.setValue(fallbackName);
                    }
                });
    }

    private void detachUserProfileListener() {
        if (userProfileListener != null) {
            userProfileListener.remove();
            userProfileListener = null;
        }
    }

    public void createUser(String name, String email, String password){
        if (name != null && !name.trim().isEmpty() && email != null && !email.trim().isEmpty() && password != null && !password.trim().isEmpty()) {
            // rejestracja usera w firebase auth
            mAuth.createUserWithEmailAndPassword(email.trim(), password).addOnCompleteListener(task -> {
                if (task.isSuccessful()){
                    FirebaseUser firebaseUser = mAuth.getCurrentUser();

                    if(firebaseUser != null){
                        String uid = firebaseUser.getUid();

                        User newUser = new User(uid, name.trim(), email.trim());

                        db.collection("users").document(uid)
                                .set(newUser)
                                .addOnSuccessListener(aVoid -> {
                                    mCreatedUser.setValue(newUser);
                                    mLoggedInUserName.setValue(name.trim());
                                    mMessage.setValue("Created user: " + name.trim());
                                })
                                .addOnFailureListener(e -> {
                                    mMessage.setValue("Error saving: " + e.getMessage());
                                });
                    }
                } else {
                    String errorMessage = task.getException() != null ? task.getException().getMessage() : "Registration error";
                    mMessage.setValue(errorMessage);
                }
            });
        } else {
            mMessage.setValue("Incorrect name / email / password");
        }
    }

    public void logInUser(String email, String password){
        if (email != null && !email.trim().isEmpty() && password != null && !password.trim().isEmpty()){
            mAuth.signInWithEmailAndPassword(email.trim(), password).addOnCompleteListener(task -> {
                if (task.isSuccessful()){
                    mMessage.setValue("Logged in");
                } else {
                    String errorMessage = task.getException() != null ? task.getException().getMessage() : "Login error";
                    mMessage.setValue(errorMessage);
                }
            });
        } else {
            mMessage.setValue("Incorrect email / password");
        }
    }

    public void resetPassword(String email){
        if (email != null && !email.trim().isEmpty()) {
            mAuth.sendPasswordResetEmail(email.trim()).addOnCompleteListener(task -> {
                if (task.isSuccessful()){
                    mMessage.setValue("Email sent to: " + email.trim());
                } else {
                    String errorMessage = task.getException() != null ? task.getException().getMessage() : "Error reseting password";
                    mMessage.setValue(errorMessage);
                }
            });
        } else {
            mMessage.setValue("Incorrect email");
        }
    }

    public void logOutUser(){
        mAuth.signOut();
        mMessage.setValue("Logged out");
    }

    @Override
    protected void onCleared() {
        super.onCleared();
        if (authStateListener != null) {
            mAuth.removeAuthStateListener(authStateListener);
        }
        detachUserProfileListener();
    }
}
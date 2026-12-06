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

import org.w3c.dom.Text;


public class UserViewModel extends ViewModel {

    private final FirebaseAuth mAuth;
    private final FirebaseFirestore db;

    private final MutableLiveData<String> mMessage;
    private  final  MutableLiveData<User> mCreatedUser = new MutableLiveData<>();

    public UserViewModel() {
        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        mMessage = new MutableLiveData<>();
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

    public void createUser(String name, String email, String password){
        if (name != null && !name.trim().isEmpty() && email != null && !email.trim().isEmpty() && password != null && !password.trim().isEmpty()) {
            // rejestracja usera w firebase auth
            mAuth.createUserWithEmailAndPassword(email, password).addOnCompleteListener(task -> {
                if (task.isSuccessful()){
                    FirebaseUser firebaseUser = mAuth.getCurrentUser();

                    if(firebaseUser != null){
                        String uid = firebaseUser.getUid();

                        User newUser = new User(uid, name, email);

                        db.collection("users").document(uid)
                                .set(newUser)
                                .addOnSuccessListener(aVoid -> {
                                    mCreatedUser.setValue(newUser);
                                    mMessage.setValue("Created user: " + name );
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
            mAuth.signInWithEmailAndPassword(email, password).addOnCompleteListener(task -> {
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
            mAuth.sendPasswordResetEmail(email).addOnCompleteListener(task -> {
                if (task.isSuccessful()){
                    mMessage.setValue("Email sent to: " + email);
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
}
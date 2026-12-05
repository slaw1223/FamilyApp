package com.example.familyapp.ui.group;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.familyapp.data.Group;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;

import java.util.Map;

public class GroupViewModel extends ViewModel {

    private final FirebaseAuth mAuth;
    private final FirebaseFirestore db;

    private final MutableLiveData<Group> mGroup = new MutableLiveData<>();
    private final MutableLiveData<String> mMessage = new MutableLiveData<>();

    private ListenerRegistration groupListener;
    private String currentGroupId;

    public GroupViewModel() {
        db = FirebaseFirestore.getInstance();
        mAuth = FirebaseAuth.getInstance();
    }
//TODO: zapis zmiany checkboxa grupy i w widoku wszystkich grup i w widoku grupy, wyświetlanie członków grupy, działanie przycisków w widoku grupy
    public LiveData<Group> getGroup() {
        return mGroup;
    }

    public LiveData<String> getMessage() {
        return mMessage;
    }

    public void loadGroup(String groupId) {
        if (groupId == null || groupId.trim().isEmpty()) {
            mMessage.setValue("Invalid group id");
            return;
        }

        if (groupId.equals(currentGroupId) && groupListener != null) {
            return;
        }

        if (groupListener != null) {
            groupListener.remove();
        }

        currentGroupId = groupId;

        groupListener = db.collection("groups").document(groupId)
                .addSnapshotListener((snapshot, error) -> {
                    if (error != null) {
                        mMessage.setValue("Error while getting group: " + error.getMessage());
                        return;
                    }

                    if (snapshot != null && snapshot.exists()) {
                        Group group = snapshot.toObject(Group.class);
                        if (group != null) {
                            mGroup.setValue(group);
                        }
                    } else {
                        mMessage.setValue("Group not found");
                    }
                });
    }

    public void saveCheckboxChange(){
        FirebaseUser firebaseUser = mAuth.getCurrentUser();
        if (firebaseUser != null) {
           // db.collection("users").document(firebaseUser.getUid()).update()
        }
    }

    @Override
    protected void onCleared() {
        super.onCleared();
        if (groupListener != null) {
            groupListener.remove();
        }
    }
}
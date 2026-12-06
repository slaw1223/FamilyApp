package com.example.familyapp.ui.group;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.familyapp.data.Group;
import com.example.familyapp.data.User;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.SetOptions;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

public class GroupViewModel extends ViewModel {

    private final FirebaseAuth mAuth;
    private final FirebaseFirestore db;

    private final MutableLiveData<Group> mGroup = new MutableLiveData<>();
    private final MutableLiveData<Boolean> mIsSelectedForCalendar = new MutableLiveData<>();
    private final MutableLiveData<String> mMessage = new MutableLiveData<>();

    private ListenerRegistration groupListener;
    private String currentGroupId;

    public GroupViewModel() {
        db = FirebaseFirestore.getInstance();
        mAuth = FirebaseAuth.getInstance();
    }
//TODO: wyświetlanie członków grupy, działanie przycisków w widoku grupy
    public LiveData<Group> getGroup() {
        return mGroup;
    }

    public LiveData<Boolean> getIsSelectedForCalendar(){
        return mIsSelectedForCalendar;
    }

    public LiveData<String> getMessage() {
        return mMessage;
    }

    public void clearMessage(){
        mMessage.setValue(null);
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

        FirebaseUser firebaseUser = mAuth.getCurrentUser();
        if (firebaseUser != null){
            db.collection("users").document(firebaseUser.getUid())
                    .addSnapshotListener((userSnap, err) -> {
                        if (err == null && userSnap != null && userSnap.exists()) {
                            User user = userSnap.toObject(User.class);
                            boolean selected = true;
                            if (user != null && user.getGroupSelectedForCalendar() != null) {
                                Boolean val = user.getGroupSelectedForCalendar().get(groupId);
                                if (val != null){
                                    selected = val;
                                }
                            }
                            mIsSelectedForCalendar.setValue(selected);
                        }
                    });
        }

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

    public void setGroupSelectedForCalendar(String groupId, boolean isSelected) {
        FirebaseUser firebaseUser = mAuth.getCurrentUser();
        if (firebaseUser == null || groupId == null || groupId.isEmpty()){
            return;
        }

        String userId = firebaseUser.getUid();
        Map<String, Boolean> singleEntry = Collections.singletonMap(groupId, isSelected);
        Map<String, Object> updates = new HashMap<>();
        updates.put("groupSelectedForCalendar", singleEntry);

        db.collection("users").document(userId)
                .set(updates, SetOptions.merge())
                .addOnFailureListener(e -> mMessage.setValue("Error updating setting: " + e.getMessage()));
    }

    @Override
    protected void onCleared() {
        super.onCleared();
        if (groupListener != null) {
            groupListener.remove();
        }
    }
}
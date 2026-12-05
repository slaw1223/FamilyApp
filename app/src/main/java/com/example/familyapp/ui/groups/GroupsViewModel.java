package com.example.familyapp.ui.groups;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.familyapp.data.Group;
import com.example.familyapp.data.User;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.SetOptions;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class GroupsViewModel extends ViewModel {

    private final FirebaseAuth mAuth;
    private final FirebaseFirestore db;

    private final MutableLiveData<List<Group>> mGroupList = new MutableLiveData<>();
    private final MutableLiveData<Map<String, Boolean>> mCalendarSelection = new MutableLiveData<>();
    private final MutableLiveData<String> mMessage = new MutableLiveData<>();


    public GroupsViewModel() {
        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();


        loadUserGroups();
    }

    public LiveData<List<Group>> getGroupList() {
        return mGroupList;
    }

    public LiveData<Map<String, Boolean>> getCalendarSelection(){
        return mCalendarSelection;
    }

    public LiveData<String> getMessage() {
        return mMessage;
    }

    private void loadUserGroups() {
        FirebaseUser firebaseUser = mAuth.getCurrentUser();
        if (firebaseUser != null) {
            String currentUserUid = firebaseUser.getUid();

            db.collection("users").document(currentUserUid)
                    .addSnapshotListener((userSnapshot, userError) -> {
                        if (userError != null){
                            mMessage.setValue("Error while getting user: " + userError.getMessage());
                            return;
                        }

                        if (userSnapshot != null && userSnapshot.exists()) {
                            User user = userSnapshot.toObject(User.class);

                            if (user != null) {
                                Map<String, Boolean> selectionMap = user.getGroupSelectedForCalendar();
                                mCalendarSelection.setValue(selectionMap != null ? selectionMap : new HashMap<>());
                            } else {
                                mCalendarSelection.setValue(new HashMap<>());
                            }

                            if (user != null && user.getGroups() != null && !user.getGroups().isEmpty()){
                                List<String> groupsIds = user.getGroups();

                                db.collection("groups")
                                        .whereIn("uid", groupsIds)
                                        .addSnapshotListener((groupSnapshot, groupError) -> {
                                            if (groupError != null) {
                                                mMessage.setValue("Error while getting group: " + groupError.getMessage());
                                                return;
                                            }

                                            if (groupSnapshot != null){
                                                List<Group> fetchedList = new ArrayList<>();
                                                for (DocumentSnapshot doc : groupSnapshot.getDocuments()) {
                                                    Group group = doc.toObject(Group.class);
                                                    if (group != null) {
                                                        fetchedList.add(group);
                                                    }
                                                }
                                                mGroupList.setValue(fetchedList);
                                            }
                                        });
                            } else {
                                mGroupList.setValue(new ArrayList<>());
                            }
                        }
                    });

        }
    }

    public void createGroup(String groupName) {
        FirebaseUser firebaseUser = mAuth.getCurrentUser();

        if (groupName != null && !groupName.trim().isEmpty() && firebaseUser != null) {
            String userUid = firebaseUser.getUid();

            String newId = db.collection("groups").document().getId();

            Group newGroup = new Group(newId, groupName.trim(), userUid);

            newGroup.addMember(userUid);

             db.collection("groups").document(newId).set(newGroup)
                     .addOnSuccessListener(aVoid -> db.collection("users").document(userUid)
                             .update("groups", FieldValue.arrayUnion(newId))
                             .addOnSuccessListener(aUserUpdate -> mMessage.setValue("Created and assigned group: " + groupName))
                             .addOnFailureListener(eUser -> mMessage.setValue("Error: " +eUser.getMessage())))
                     .addOnFailureListener(e -> mMessage.setValue("Error saving group: " + e.getMessage()));

        } else {
            mMessage.setValue("Incorrect group name / not logged in");
        }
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
}
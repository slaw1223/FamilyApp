package com.example.familyapp.ui.group;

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
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.SetOptions;
import com.google.firebase.firestore.WriteBatch;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class GroupViewModel extends ViewModel {

    private final FirebaseAuth mAuth;
    private final FirebaseFirestore db;

    private final MutableLiveData<Group> mGroup = new MutableLiveData<>();
    private final MutableLiveData<List<User>> mMembers = new MutableLiveData<>();
    private final MutableLiveData<Boolean> mIsSelectedForCalendar = new MutableLiveData<>();
    private final MutableLiveData<String> mMessage = new MutableLiveData<>();
    private final MutableLiveData<Boolean> mLeftGroup = new MutableLiveData<>();
    private final MutableLiveData<Integer> mCurrentUserPoints = new MutableLiveData<>(0);
    private final Map<String, ListenerRegistration> memberListeners = new HashMap<>();
    private final Map<String, User> memberUsersMap = new HashMap<>();

    private ListenerRegistration groupListener;
    private ListenerRegistration userCalendarListener;
    private String currentGroupId;
    private List<String> currentMemberUids = new ArrayList<>();

    public GroupViewModel() {
        db = FirebaseFirestore.getInstance();
        mAuth = FirebaseAuth.getInstance();
    }

    public LiveData<Group> getGroup() {
        return mGroup;
    }

    public LiveData<List<User>> getMembers() {
        return mMembers;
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

    public LiveData<Boolean> getLeftGroup() {
        return mLeftGroup;
    }

    public LiveData<Integer> getCurrentUserPoints() {
        return mCurrentUserPoints;
    }

    public void clearLeftGroup() {
        mLeftGroup.setValue(null);
    }

    public void loadGroup(String groupId) {
        if (groupId == null || groupId.trim().isEmpty()) {
            mMessage.setValue("Invalid group id");
            return;
        }

        if (groupId.equals(currentGroupId) && groupListener != null) {
            return;
        }

        detachListeners();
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
                            loadMembers(group.getMembers());
                        }
                    }
                });

        FirebaseUser firebaseUser = mAuth.getCurrentUser();
        if (firebaseUser != null){
            userCalendarListener = db.collection("users").document(firebaseUser.getUid())
                    .addSnapshotListener((userSnap, err) -> {
                        if (err == null && userSnap != null && userSnap.exists()) {
                            User user = userSnap.toObject(User.class);
                            boolean selected = true;
                            int userPoints = 0;
                            if (user != null) {
                                if (user.getGroupSelectedForCalendar() != null) {
                                    Boolean val = user.getGroupSelectedForCalendar().get(groupId);
                                    if (val != null){
                                        selected = val;
                                    }
                                }
                                if (user.getPoints() != null) {
                                    Integer pts = user.getPoints().get(groupId);
                                    if (pts != null) {
                                        userPoints = pts;
                                    }
                                }
                            }
                            mIsSelectedForCalendar.setValue(selected);
                            mCurrentUserPoints.setValue(userPoints);
                        }
                    });
        }
    }

    private void loadMembers(List<String> memberUids) {
        if (memberUids == null || memberUids.isEmpty()) {
            detachMemberListeners();
            memberUsersMap.clear();
            currentMemberUids = new ArrayList<>();
            mMembers.setValue(new ArrayList<>());
            return;
        }

        List<String> trimmedIds = new ArrayList<>();
        for (String uid : memberUids) {
            if (uid != null && !uid.trim().isEmpty() && !trimmedIds.contains(uid.trim())) {
                trimmedIds.add(uid.trim());
            }
        }
        currentMemberUids = trimmedIds;

        List<String> toRemove = new ArrayList<>();
        for (String existingUid : memberListeners.keySet()) {
            if (!trimmedIds.contains(existingUid)) {
                toRemove.add(existingUid);
            }
        }
        for (String uid : toRemove) {
            ListenerRegistration reg = memberListeners.remove(uid);
            if (reg != null) {
                reg.remove();
            }
            memberUsersMap.remove(uid);
        }

        for (String uid : trimmedIds) {
            if (memberListeners.containsKey(uid)) {
                continue;
            }
            ListenerRegistration reg = db.collection("users").document(uid)
                    .addSnapshotListener((doc, error) -> {
                        if (error != null) {
                            mMessage.setValue("Error while getting member: " + error.getMessage());
                            return;
                        }
                        if (doc != null && doc.exists()) {
                            User member = doc.toObject(User.class);
                            if (member != null) {
                                if (member.getUid() == null || member.getUid().trim().isEmpty()) {
                                    member.setUid(doc.getId());
                                }
                                memberUsersMap.put(uid, member);
                                publishMembersList();
                            }
                        }
                    });
            memberListeners.put(uid, reg);
        }

        publishMembersList();
    }

    public void leaveGroup(String groupId) {
        FirebaseUser firebaseUser = mAuth.getCurrentUser();
        if (firebaseUser == null || groupId == null || groupId.trim().isEmpty()) {
            mMessage.setValue("Cannot leave group");
            return;
        }

        String trimmedGroupId = groupId.trim();
        String userUid = firebaseUser.getUid();

        Group current = mGroup.getValue();
        if (current != null && userUid.equals(current.getAdmin())) {
            mMessage.setValue("Admin cannot leave group (delete group instead)");
            return;
        }

        WriteBatch batch = db.batch();
        batch.update(
                db.collection("groups").document(trimmedGroupId),
                "members", FieldValue.arrayRemove(userUid)
        );
        batch.update(
                db.collection("users").document(userUid),
                "groups", FieldValue.arrayRemove(trimmedGroupId),
                "groupSelectedForCalendar." + trimmedGroupId, FieldValue.delete()
        );

        batch.commit()
                .addOnSuccessListener(aVoid -> {
                    detachListeners();
                    mMessage.setValue("Left group");
                    mLeftGroup.setValue(true);
                })
                .addOnFailureListener(e ->
                        mMessage.setValue("Error leaving group: " + e.getMessage()));
    }

    public void deleteGroup(String groupId) {
        FirebaseUser firebaseUser = mAuth.getCurrentUser();
        if (firebaseUser == null || groupId == null || groupId.trim().isEmpty()) {
            mMessage.setValue("Cannot delete group");
            return;
        }
        
        String trimmedGroupId = groupId.trim();
        String userUid = firebaseUser.getUid();

        Group currentGroup = mGroup.getValue();
        if (currentGroup == null) {
            mMessage.setValue("Group data not loaded");
            return;
        }

        if (currentGroup.getAdmin() == null || !userUid.equals(currentGroup.getAdmin())) {
            mMessage.setValue("Only group admin can delete this group");
            return;
        }

        WriteBatch batch = db.batch();
        batch.delete(db.collection("groups").document(trimmedGroupId));

        List<String> memberUids = currentGroup.getMembers();
        if (memberUids != null && !memberUids.isEmpty()) {
            for (String memberUid : memberUids) {
                if (memberUid != null && !memberUid.trim().isEmpty()) {
                    batch.update(
                            db.collection("users").document(memberUid),
                            "groups", FieldValue.arrayRemove(trimmedGroupId),
                         "groupSelectedForCalendar." + trimmedGroupId, FieldValue.delete()
                    );
                }
            }
        } else {
            batch.update(
                    db.collection("users").document(userUid),
                    "groups", FieldValue.arrayRemove(trimmedGroupId),
                    "groupSelectedForCalendar." + trimmedGroupId, FieldValue.delete()
            );
        }

        batch.commit()
                .addOnSuccessListener(aVoid -> {
                    detachListeners();
                    mMessage.setValue("Group deleted");
                    mLeftGroup.setValue(true);
                })
                .addOnFailureListener(e ->
                        mMessage.setValue("Error deleting group: " + e.getMessage()));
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
                .addOnFailureListener(e ->
                        mMessage.setValue("Error updating setting: " + e.getMessage()));
    }

    private void publishMembersList() {
        List<User> ordered = new ArrayList<>();
        for (String uid : currentMemberUids) {
            User u = memberUsersMap.get(uid);
            if (u != null) {
                ordered.add(u);
            }
        }
        mMembers.setValue(ordered);
    }

    private void detachMemberListeners() {
        for (ListenerRegistration reg : memberListeners.values()) {
            if (reg != null) {
                reg.remove();
            }
        }
        memberListeners.clear();
    }

    private void detachListeners() {
        if (groupListener != null) {
            groupListener.remove();
            groupListener = null;
        }
        if (userCalendarListener != null) {
            userCalendarListener.remove();
            userCalendarListener = null;
        }
        detachMemberListeners();
    }

    @Override
    protected void onCleared() {
        super.onCleared();
        detachListeners();
    }

}
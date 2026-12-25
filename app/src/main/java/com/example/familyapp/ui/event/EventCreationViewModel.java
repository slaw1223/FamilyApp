package com.example.familyapp.ui.event;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.familyapp.data.Event;
import com.example.familyapp.data.Group;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

public class EventCreationViewModel extends ViewModel {

    private final FirebaseAuth mAuth;
    private final FirebaseFirestore db;

    private final MutableLiveData<List<Group>> mUserGroups = new MutableLiveData<>(new ArrayList<>());
    private final MutableLiveData<String> mMessage = new MutableLiveData<>();
    private final MutableLiveData<Boolean> mEventCreated = new MutableLiveData<>(false);
    private final MutableLiveData<Boolean> mIsSaving = new MutableLiveData<>(false);

    public EventCreationViewModel() {
        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();
        loadUserGroups();
    }

    public LiveData<List<Group>> getUserGroups() {
        return mUserGroups;
    }

    public LiveData<String> getMessage() {
        return mMessage;
    }

    public void clearMessage() {
        mMessage.setValue(null);
    }

    public LiveData<Boolean> getEventCreated() {
        return mEventCreated;
    }

    public void clearEventCreated() {
        mEventCreated.setValue(false);
    }

    public LiveData<Boolean> getIsSaving() {
        return mIsSaving;
    }

    public void loadUserGroups() {
        FirebaseUser currentUser = mAuth.getCurrentUser();
        if (currentUser == null) {
            mMessage.setValue("User not logged in");
            return;
        }

        db.collection("users").document(currentUser.getUid())
                .get()
                .addOnSuccessListener(userSnap -> {
                    if (!userSnap.exists()) {
                        mUserGroups.setValue(new ArrayList<>());
                        return;
                    }

                    @SuppressWarnings("unchecked")
                    List<String> groupIds = (List<String>) userSnap.get("groups");
                    if (groupIds == null || groupIds.isEmpty()) {
                        mUserGroups.setValue(new ArrayList<>());
                        return;
                    }

                    List<com.google.android.gms.tasks.Task<DocumentSnapshot>> tasks = new ArrayList<>();
                    for (String groupId : groupIds) {
                        if (groupId != null && !groupId.trim().isEmpty()) {
                            tasks.add(db.collection("groups").document(groupId).get());
                        }
                    }

                    Tasks.whenAllSuccess(tasks)
                            .addOnSuccessListener(results -> {
                                List<Group> groups = new ArrayList<>();
                                for (Object obj : results) {
                                    DocumentSnapshot snap = (DocumentSnapshot) obj;
                                    if (snap.exists()) {
                                        Group group = snap.toObject(Group.class);
                                        if (group != null) {
                                            if (group.getUid() == null) {
                                                group.setUid(snap.getId());
                                            }
                                            groups.add(group);
                                        }
                                    }
                                }
                                mUserGroups.setValue(groups);
                            })
                            .addOnFailureListener(e ->
                                    mMessage.setValue("Error loading groups: " + e.getMessage()));
                })
                .addOnFailureListener(e ->
                        mMessage.setValue("Error loading user: " + e.getMessage()));
    }

    public void createEvent(String name,
                            String content,
                            Date startingDate,
                            Date endingDate,
                            int points,
                            String groupId) {
        FirebaseUser currentUser = mAuth.getCurrentUser();
        if (currentUser == null) {
            mMessage.setValue("You must be logged in to create an event");
            return;
        }

        if (name == null || name.trim().isEmpty()) {
            mMessage.setValue("Event name is required");
            return;
        }

        if (groupId == null || groupId.trim().isEmpty()) {
            mMessage.setValue("Please select a group");
            return;
        }

        if (startingDate == null || endingDate == null) {
            mMessage.setValue("Please select start and end date/time");
            return;
        }

        if (endingDate.before(startingDate)) {
            mMessage.setValue("End date cannot be earlier than start date");
            return;
        }

        mIsSaving.setValue(true);

        DocumentReference docRef = db.collection("events").document();
        String uid = docRef.getId();
        Date creationDate = new Date();

        Event event = new Event(
                uid,
                name.trim(),
                content != null ? content.trim() : "",
                startingDate,
                endingDate,
                creationDate,
                currentUser.getUid(),
                Math.max(0, points),
                groupId.trim()
        );

        docRef.set(event)
                .addOnSuccessListener(aVoid -> {
                    mIsSaving.setValue(false);
                    mMessage.setValue("Event created");
                    mEventCreated.setValue(true);
                })
                .addOnFailureListener(e -> {
                    mIsSaving.setValue(false);
                    mMessage.setValue("Error creating event: " + e.getMessage());
                });
    }
}

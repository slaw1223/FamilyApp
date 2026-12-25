package com.example.familyapp.ui.event;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.familyapp.data.Event;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.WriteBatch;

import com.google.firebase.Timestamp;
import java.util.Calendar;
import java.util.Date;


public class EventViewModel extends ViewModel {

    private final FirebaseAuth mAuth;
    private final FirebaseFirestore db;

    private final MutableLiveData<Event> mEvent = new MutableLiveData<>();
    private final MutableLiveData<String> mMessage = new MutableLiveData<>();
    private final MutableLiveData<Boolean> mIsUpdating = new MutableLiveData<>(false);
    private final MutableLiveData<Boolean> mCompletedAndClosed = new MutableLiveData<>(false);

    private ListenerRegistration eventListener;
    private String currentEventId;

    public EventViewModel() {
        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();
    }

    public LiveData<Event> getEvent() {
        return mEvent;
    }

    public LiveData<String> getMessage() {
        return mMessage;
    }

    public void clearMessage() {
        mMessage.setValue(null);
    }

    public LiveData<Boolean> getIsUpdating() {
        return mIsUpdating;
    }

    public LiveData<Boolean> getCompletedAndClosed() {
        return mCompletedAndClosed;
    }

    public String getCurrentUserUid() {
        FirebaseUser user = mAuth.getCurrentUser();
        return user != null ? user.getUid() : null;
    }

    public void loadEvent(String eventId) {
        if (eventId == null || eventId.trim().isEmpty()) {
            mMessage.setValue("Missing event ID");
            return;
        }

        String trimmedId = eventId.trim();
        if (trimmedId.equals(currentEventId) && eventListener != null) {
            return;
        }

        detachListener();
        currentEventId = trimmedId;

        eventListener = db.collection("events").document(trimmedId)
                .addSnapshotListener((snapshot, error) -> {
                    if (error != null) {
                        mMessage.setValue("Error loading event: " + error.getMessage());
                        return;
                    }
                    if (snapshot != null && snapshot.exists()) {
                        Event event = snapshot.toObject(Event.class);
                        if (event != null) {
                            if (event.getUid() == null) {
                                event.setUid(snapshot.getId());
                            }
                            mEvent.setValue(event);
                        }
                    } else {
                        mMessage.setValue("Event not found");
                    }
                });
    }

    public void completeEvent() {
        FirebaseUser currentUser = mAuth.getCurrentUser();
        Event event = mEvent.getValue();

        if (currentUser == null) {
            mMessage.setValue("You must be logged in");
            return;
        }
        if (event == null || event.getUid() == null) {
            mMessage.setValue("Event not loaded");
            return;
        }
        if (event.isCompletion()) {
            mMessage.setValue("Event is already completed");
            return;
        }

        String uid = currentUser.getUid();
        if (event.getCreatedBy() != null && uid.equals(event.getCreatedBy())) {
            mMessage.setValue("You cannot complete an event you created");
            return;
        }

        mIsUpdating.setValue(true);

        DocumentReference eventRef = db.collection("events").document(event.getUid());
        DocumentReference userRef = db.collection("users").document(uid);

        Calendar cal = Calendar.getInstance();
        cal.add(Calendar.DAY_OF_MONTH, 30);
        Timestamp expiresAt = new Timestamp(cal.getTime());

        WriteBatch batch = db.batch();
        batch.update(
                eventRef,
                "completion", true,
                "completedBy", uid,
                "expiresAt", expiresAt
        );

        int points = Math.max(0, event.getPoints());
        if (points > 0 && event.getGroupId() != null && !event.getGroupId().trim().isEmpty()) {
            batch.update(
                    userRef,
                    "points." + event.getGroupId().trim(), FieldValue.increment(points)
            );
        }

        batch.commit()
                .addOnSuccessListener(unused -> {
                    mIsUpdating.setValue(false);
                    mMessage.setValue("Event completed! +" + points + " pts");
                    mCompletedAndClosed.setValue(true);
                })
                .addOnFailureListener(e -> {
                    mIsUpdating.setValue(false);
                    mMessage.setValue("Error completing event: " + e.getMessage());
                });
    }

    public void deleteEvent() {
        FirebaseUser currentUser = mAuth.getCurrentUser();
        Event event = mEvent.getValue();

        if (currentUser == null) {
            mMessage.setValue("You must be logged in");
            return;
        }
        if (event == null || event.getUid() == null || event.getUid().trim().isEmpty()) {
            mMessage.setValue("Event not loaded");
            return;
        }

        String uid = currentUser.getUid();
        if (event.getCreatedBy() == null || !uid.equals(event.getCreatedBy())) {
            mMessage.setValue("Only the event creator can delete this event");
            return;
        }

        mIsUpdating.setValue(true);

        String eventId = event.getUid().trim();
        DocumentReference eventRef = db.collection("events").document(eventId);

        eventRef.delete()
                .addOnSuccessListener(unused -> {
                    detachListener();
                    currentEventId = null;
                    mIsUpdating.setValue(false);
                    mMessage.setValue("Event deleted");
                    mCompletedAndClosed.setValue(true);
                })
                .addOnFailureListener(e -> {
                    mIsUpdating.setValue(false);
                    mMessage.setValue("Error deleting event: " + e.getMessage());
                });
    }


    private void detachListener() {
        if (eventListener != null) {
            eventListener.remove();
            eventListener = null;
        }
    }

    @Override
    protected void onCleared() {
        super.onCleared();
        detachListener();
    }
}

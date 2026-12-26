package com.example.familyapp.ui.event;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.familyapp.data.Event;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.List;

public class CompletedEventsViewModel extends ViewModel {

    private final FirebaseFirestore db = FirebaseFirestore.getInstance();
    private final MutableLiveData<List<Event>> mEvents = new MutableLiveData<>(new ArrayList<>());
    private final MutableLiveData<String> mMessage = new MutableLiveData<>();

    private ListenerRegistration listener;
    private String currentKey;

    public LiveData<List<Event>> getEvents() {
        return mEvents;
    }

    public LiveData<String> getMessage() {
        return mMessage;
    }

    public void clearMessage() {
        mMessage.setValue(null);
    }

    public void loadCompletedEvents(String groupId, String memberUid) {
        if (groupId == null || groupId.trim().isEmpty() || memberUid == null || memberUid.trim().isEmpty()) {
            mMessage.setValue("Missing group or member ID");
            return;
        }

        String key = groupId.trim() + "_" + memberUid.trim();
        if (key.equals(currentKey) && listener != null) {
            return;
        }

        detachListener();
        currentKey = key;

        listener = db.collection("events")
                .whereEqualTo("groupId", groupId.trim())
                .whereEqualTo("completedBy", memberUid.trim())
                .addSnapshotListener((snapshot, error) -> {
                    if (error != null) {
                        mMessage.setValue("Error loading completed events: " + error.getMessage());
                        return;
                    }

                    List<Event> result = new ArrayList<>();
                    if (snapshot != null) {
                        for (DocumentSnapshot doc : snapshot.getDocuments()) {
                            Event event = doc.toObject(Event.class);
                            if (event != null && event.isCompletion()) {
                                if (event.getUid() == null || event.getUid().trim().isEmpty()) {
                                    event.setUid(doc.getId());
                                }
                                result.add(event);
                            }
                        }
                    }

                    result.sort(Comparator.comparing(
                            Event::getEndingDate,
                            Comparator.nullsLast(Comparator.reverseOrder())
                    ));
                    mEvents.setValue(result);
                });
    }

    private void detachListener() {
        if (listener != null) {
            listener.remove();
            listener = null;
        }
    }

    @Override
    protected void onCleared() {
        super.onCleared();
        detachListener();
    }
}

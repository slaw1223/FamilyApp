package com.example.familyapp.ui.event;

import androidx.annotation.Nullable;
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
import com.google.firebase.firestore.QuerySnapshot;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

public class EventCreationViewModel extends ViewModel {

    private final FirebaseAuth mAuth;
    private final FirebaseFirestore db;

    private final MutableLiveData<List<Group>> mUserGroups = new MutableLiveData<>(new ArrayList<>());
    private final MutableLiveData<String> mMessage = new MutableLiveData<>();
    private final MutableLiveData<Boolean> mEventCreated = new MutableLiveData<>(false);
    private final MutableLiveData<Boolean> mIsSaving = new MutableLiveData<>(false);

    public static final String ASSIGNED_RANDOM = "__RANDOM__";
    private final Random random = new Random();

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
                            String groupId,
                            String assignedTo) {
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

        if (ASSIGNED_RANDOM.equals(assignedTo)) {
            assignRandomlyAndSave(
                    name.trim(),
                    content != null ? content.trim() : "",
                    startingDate,
                    endingDate,
                    currentUser.getUid(),
                    Math.max(0, points),
                    groupId.trim()
            );
            return;
        }
        saveEventDocument(
                name.trim(),
                content != null ? content.trim() : "",
                startingDate,
                endingDate,
                currentUser.getUid(),
                Math.max(0, points),
                groupId.trim(),
                assignedTo
        );
    }

    private void saveEventDocument(String name,
                                   String content,
                                   Date startingDate,
                                   Date endingDate,
                                   String creatorUid,
                                   int points,
                                   String groupId,
                                   @Nullable String assignedTo) {
        DocumentReference docRef = db.collection("events").document();
        String uid = docRef.getId();

        Event event = new Event(
                uid,
                name,
                content,
                startingDate,
                endingDate,
                creatorUid,
                points,
                groupId,
                assignedTo
        );

        docRef.set(event)
                .addOnSuccessListener(aVoid -> {
                    mIsSaving.setValue(false);
                    mMessage.setValue(assignedTo != null ? "Event created (assigned)" : "Event created");
                    mEventCreated.setValue(true);
                })
                .addOnFailureListener(e -> {
                    mIsSaving.setValue(false);
                    mMessage.setValue("Error creating event: " + e.getMessage());
                });
    }

    private void assignRandomlyAndSave(String name,
                                       String content,
                                       Date startingDate,
                                       Date endingDate,
                                       String creatorUid,
                                       int points,
                                       String groupId) {
        db.collection("groups").document(groupId)
                .get()
                .addOnSuccessListener(groupSnap -> {
                    Group group = groupSnap.exists() ? groupSnap.toObject(Group.class) : null;
                    List<String> candidates = extractCandidates(group, creatorUid);

                    if (candidates.isEmpty()) {
                        saveEventDocument(name, content, startingDate, endingDate, creatorUid, points, groupId, null);
                        return;
                    }

                    Calendar cal = Calendar.getInstance();
                    cal.add(Calendar.DAY_OF_MONTH, -2);
                    Date twoDaysAgo = cal.getTime();

                    db.collection("events")
                            .whereEqualTo("groupId", groupId)
                            .get()
                            .addOnSuccessListener(snapshot -> {
                                Map<String, Integer> loads = calculateRecentLoads(snapshot, candidates, twoDaysAgo);
                                String pickedUid = pickWeightedCandidate(candidates, loads);
                                saveEventDocument(name, content, startingDate, endingDate, creatorUid, points, groupId, pickedUid);
                            })
                            .addOnFailureListener(e -> {
                                String fallbackUid = candidates.get(random.nextInt(candidates.size()));
                                saveEventDocument(name, content, startingDate, endingDate, creatorUid, points, groupId, fallbackUid);
                            });
                })
                .addOnFailureListener(e -> {
                    mIsSaving.setValue(false);
                    mMessage.setValue("Error picking random member: " + e.getMessage());
                });
    }

    private List<String> extractCandidates(@Nullable Group group, String creatorUid) {
        if (group == null || group.getMembers() == null) {
            return Collections.emptyList();
        }
        Set<String> unique = new HashSet<>();
        for (String uid : group.getMembers()) {
            if (uid != null && !uid.trim().isEmpty() && !uid.equals(creatorUid)) {
                unique.add(uid.trim());
            }
        }
        return new ArrayList<>(unique);
    }

    private Map<String, Integer> calculateRecentLoads(QuerySnapshot snapshot,
                                                      List<String> candidates,
                                                      Date cutoff) {
        Map<String, Integer> loads = new HashMap<>();
        for (String uid : candidates) {
            loads.put(uid, 0);
        }

        if (snapshot == null) {
            return loads;
        }

        for (DocumentSnapshot doc : snapshot.getDocuments()) {
            Event event = doc.toObject(Event.class);
            if (event == null) {
                continue;
            }

            Date refDate = event.getEndingDate() != null
                    ? event.getEndingDate()
                    : event.getStartingDate();
            boolean isRecent = refDate != null && !refDate.before(cutoff);

            String assignedTo = event.getAssignedTo();
            if (assignedTo != null && loads.containsKey(assignedTo) && isRecent) {
                loads.put(assignedTo, loads.get(assignedTo) + 1);
            }

            if (event.isCompletion()) {
                String completedBy = event.getCompletedBy();
                Date completedRef = event.getExpiresAt() != null
                        ? new Date(event.getExpiresAt().toDate().getTime() - 30L * 24 * 60 * 60 * 1000)
                        : refDate;
                boolean completedRecently = completedRef != null && !completedRef.before(cutoff);

                if (completedBy != null && loads.containsKey(completedBy) && completedRecently) {
                    loads.put(completedBy, loads.get(completedBy) + 1);
                }
            }
        }
        return loads;
    }

    private String pickWeightedCandidate(List<String> candidates, Map<String, Integer> loads) {
        double totalWeight = 0.0;
        double[] weights = new double[candidates.size()];

        for (int i = 0; i < candidates.size(); i++) {
            int load = loads.getOrDefault(candidates.get(i), 0);
            // im więcej zadań (przypisanych/ukończonych w ostatnich 2 dniach), tym mniejsza waga
            double w = 1.0 / (1.0 + (load * load));
            weights[i] = w;
            totalWeight += w;
        }

        if (totalWeight <= 0.0) {
            return candidates.get(random.nextInt(candidates.size()));
        }

        double roll = random.nextDouble() * totalWeight;
        double cumulative = 0.0;
        for (int i = 0; i < candidates.size(); i++) {
            cumulative += weights[i];
            if (roll <= cumulative) {
                return candidates.get(i);
            }
        }
        return candidates.get(candidates.size() - 1);
    }

}

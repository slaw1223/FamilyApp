package com.example.familyapp.ui.home;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.familyapp.data.Event;
import com.example.familyapp.data.User;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentChange;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class HomeViewModel extends ViewModel {

    private static final int WHERE_IN_LIMIT = 30;

    private final FirebaseAuth mAuth;
    private final FirebaseFirestore db;

    private final MutableLiveData<String> mMessage = new MutableLiveData<>();
    private final MutableLiveData<List<Event>> mDayEvents = new MutableLiveData<>(new ArrayList<>());
    private final MutableLiveData<List<Event>> mMonthEvents = new MutableLiveData<>(new ArrayList<>());
    private final MutableLiveData<Date> mDayStart = new MutableLiveData<>();
    private final MutableLiveData<Date> mDayEnd = new MutableLiveData<>();

    private FirebaseAuth.AuthStateListener authStateListener;
    private ListenerRegistration userListener;

    private final List<ListenerRegistration> dayEventListeners = new ArrayList<>();
    private final List<ListenerRegistration> monthEventListeners = new ArrayList<>();

    // chunkIndex -> (eventDocId -> Event)
    private final Map<Integer, Map<String, Event>> dayEventsByChunk = new HashMap<>();
    private final Map<Integer, Map<String, Event>> monthEventsByChunk = new HashMap<>();

    private final List<String> activeCalendarGroupIds = new ArrayList<>();
    private Date currentDayStart;
    private Date currentDayEnd;
    private Date currentMonthStart;
    private Date currentMonthEnd;
    private String lastCleanupUid;

    public HomeViewModel() {
        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        setDayFromCalendar(Calendar.getInstance());
        setupAuthListener();
    }

    public LiveData<String> getMessage() {
        return mMessage;
    }

    public void clearMessage() {
        mMessage.setValue(null);
    }

    public LiveData<List<Event>> getDayEvents() {
        return mDayEvents;
    }

    public LiveData<List<Event>> getMonthEvents() {
        return mMonthEvents;
    }

    public LiveData<Date> getDayStart() {
        return mDayStart;
    }

    public LiveData<Date> getDayEnd() {
        return mDayEnd;
    }

    public void selectDate(int year, int month, int dayOfMonth) {
        Calendar cal = Calendar.getInstance();
        cal.set(Calendar.YEAR, year);
        cal.set(Calendar.MONTH, month);
        cal.set(Calendar.DAY_OF_MONTH, dayOfMonth);
        setDayFromCalendar(cal);
        attachDayEventListeners();
    }

    public void selectMonthRange(Date monthStart, Date monthEnd) {
        this.currentMonthStart = monthStart;
        this.currentMonthEnd = monthEnd;
        attachMonthEventListeners();
    }

    private void setDayFromCalendar(Calendar cal) {
        Calendar start = (Calendar) cal.clone();
        start.set(Calendar.HOUR_OF_DAY, 0);
        start.set(Calendar.MINUTE, 0);
        start.set(Calendar.SECOND, 0);
        start.set(Calendar.MILLISECOND, 0);

        Calendar end = (Calendar) start.clone();
        end.add(Calendar.DAY_OF_MONTH, 1);

        currentDayStart = start.getTime();
        currentDayEnd = end.getTime();
        mDayStart.setValue(currentDayStart);
        mDayEnd.setValue(currentDayEnd);
    }

    private void setupAuthListener() {
        authStateListener = auth -> {
            detachUserListener();
            detachDayEventListeners();
            detachMonthEventListeners();
            activeCalendarGroupIds.clear();

            FirebaseUser user = auth.getCurrentUser();
            if (user == null) {
                mDayEvents.setValue(new ArrayList<>());
                mMonthEvents.setValue(new ArrayList<>());
                return;
            }
            String uid = user.getUid();
            if (!uid.equals(lastCleanupUid)) {
                lastCleanupUid = uid;
                com.example.familyapp.data.ExpiredEventCleanup.cleanupExpiredCompletedEvents(db, uid);
            }


            userListener = db.collection("users").document(user.getUid())
                    .addSnapshotListener((snapshot, error) -> {
                        if (error != null) {
                            mMessage.setValue("Error loading calendar settings: " + error.getMessage());
                            return;
                        }

                        Set<String> uniqueGroups = new HashSet<>();
                        if (snapshot != null && snapshot.exists()) {
                            User profile = snapshot.toObject(User.class);
                            if (profile != null) {
                                List<String> userGroups = profile.getGroups();
                                Map<String, Boolean> selectedMap = profile.getGroupSelectedForCalendar();
                                if (userGroups != null && selectedMap != null) {
                                    for (String groupId : userGroups) {
                                        if (groupId != null) {
                                            String trimmed = groupId.trim();
                                            if (!trimmed.isEmpty() && Boolean.TRUE.equals(selectedMap.get(trimmed))) {
                                                uniqueGroups.add(trimmed);
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        activeCalendarGroupIds.clear();
                        activeCalendarGroupIds.addAll(uniqueGroups);
                        Collections.sort(activeCalendarGroupIds);

                        attachDayEventListeners();
                        attachMonthEventListeners();
                    });
        };
        mAuth.addAuthStateListener(authStateListener);
    }

    private void attachDayEventListeners() {
        detachDayEventListeners();

        if (currentDayStart == null || currentDayEnd == null || activeCalendarGroupIds.isEmpty()) {
            mDayEvents.setValue(new ArrayList<>());
            return;
        }

        List<List<String>> chunks = partition(activeCalendarGroupIds, WHERE_IN_LIMIT);
        for (int i = 0; i < chunks.size(); i++) {
            final int chunkIndex = i;
            List<String> chunk = chunks.get(i);
            dayEventsByChunk.put(chunkIndex, new HashMap<>());

            ListenerRegistration reg = db.collection("events")
                    .whereIn("groupId", chunk)
                    .whereLessThan("startingDate", currentDayEnd)
                    .addSnapshotListener((snapshot, error) -> {
                        if (error != null) {
                            mMessage.setValue("Error loading events: " + error.getMessage());
                            return;
                        }

                        Map<String, Event> chunkMap = dayEventsByChunk.computeIfAbsent(chunkIndex, k -> new HashMap<>());
                        if (snapshot != null) {
                            applySnapshotChanges(chunkMap, snapshot, currentDayStart, currentDayEnd);
                        }
                        publishMergedEvents(dayEventsByChunk, mDayEvents);
                    });

            dayEventListeners.add(reg);
        }
    }

    private void attachMonthEventListeners() {
        detachMonthEventListeners();

        if (currentMonthStart == null || currentMonthEnd == null || activeCalendarGroupIds.isEmpty()) {
            mMonthEvents.setValue(new ArrayList<>());
            return;
        }

        List<List<String>> chunks = partition(activeCalendarGroupIds, WHERE_IN_LIMIT);
        for (int i = 0; i < chunks.size(); i++) {
            final int chunkIndex = i;
            List<String> chunk = chunks.get(i);
            monthEventsByChunk.put(chunkIndex, new HashMap<>());

            ListenerRegistration reg = db.collection("events")
                    .whereIn("groupId", chunk)
                    .whereLessThan("startingDate", currentMonthEnd)
                    .addSnapshotListener((snapshot, error) -> {
                        if (error != null) {
                            mMessage.setValue("Error loading month events: " + error.getMessage());
                            return;
                        }

                        Map<String, Event> chunkMap = monthEventsByChunk.computeIfAbsent(chunkIndex, k -> new HashMap<>());
                        if (snapshot != null) {
                            applySnapshotChanges(chunkMap, snapshot, currentMonthStart, currentDayEndForMonth());
                        }
                        publishMergedEvents(monthEventsByChunk, mMonthEvents);
                    });

            monthEventListeners.add(reg);
        }
    }

    private Date currentDayEndForMonth() {
        return currentMonthEnd;
    }

    private void applySnapshotChanges(Map<String, Event> chunkMap,
                                      com.google.firebase.firestore.QuerySnapshot snapshot,
                                      Date rangeStart,
                                      Date rangeEnd) {
        for (DocumentChange change : snapshot.getDocumentChanges()) {
            DocumentSnapshot doc = change.getDocument();
            String docId = doc.getId();

            if (change.getType() == DocumentChange.Type.REMOVED) {
                chunkMap.remove(docId);
                continue;
            }

            Event event = doc.toObject(Event.class);
            if (event == null) {
                chunkMap.remove(docId);
                continue;
            }
            if (event.getUid() == null || event.getUid().trim().isEmpty()) {
                event.setUid(docId);
            }

            if (isEventVisibleInRange(event, rangeStart, rangeEnd)) {
                chunkMap.put(docId, event);
            } else {
                chunkMap.remove(docId);
            }
        }
    }

    private boolean isEventVisibleInRange(Event event, Date rangeStart, Date rangeEnd) {
        if (event.isCompletion()) {
            return false;
        }
        Date start = event.getStartingDate();
        if (start == null) {
            return false;
        }
        Date end = event.getEndingDate() != null ? event.getEndingDate() : start;
        return end.after(rangeStart) && start.before(rangeEnd);
    }

    private void publishMergedEvents(Map<Integer, Map<String, Event>> source,
                                     MutableLiveData<List<Event>> target) {
        Map<String, Event> merged = new LinkedHashMap<>();
        for (Map<String, Event> chunkMap : source.values()) {
            merged.putAll(chunkMap);
        }

        List<Event> result = new ArrayList<>(merged.values());
        result.sort(Comparator.comparing(
                Event::getStartingDate,
                Comparator.nullsLast(Date::compareTo)
        ));
        target.setValue(result);
    }

    private static List<List<String>> partition(List<String> items, int size) {
        List<List<String>> chunks = new ArrayList<>();
        for (int i = 0; i < items.size(); i += size) {
            chunks.add(items.subList(i, Math.min(i + size, items.size())));
        }
        return chunks;
    }

    private void detachUserListener() {
        if (userListener != null) {
            userListener.remove();
            userListener = null;
        }
    }

    private void detachDayEventListeners() {
        for (ListenerRegistration reg : dayEventListeners) {
            reg.remove();
        }
        dayEventListeners.clear();
        dayEventsByChunk.clear();
    }

    private void detachMonthEventListeners() {
        for (ListenerRegistration reg : monthEventListeners) {
            reg.remove();
        }
        monthEventListeners.clear();
        monthEventsByChunk.clear();
    }

    @Override
    protected void onCleared() {
        super.onCleared();
        if (authStateListener != null) {
            mAuth.removeAuthStateListener(authStateListener);
        }
        detachUserListener();
        detachDayEventListeners();
        detachMonthEventListeners();
    }
}

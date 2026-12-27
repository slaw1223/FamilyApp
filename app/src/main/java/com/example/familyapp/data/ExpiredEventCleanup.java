package com.example.familyapp.data;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.WriteBatch;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;

public class ExpiredEventCleanup {

    private static final int BATCH_LIMIT = 450;

    public static void cleanupExpiredCompletedEvents(FirebaseFirestore db, String creatorUid) {
        if (db == null || creatorUid == null || creatorUid.trim().isEmpty()) {
            return;
        }

        Date now = new Date();
        Calendar thirtyDaysAgoCal = Calendar.getInstance();
        thirtyDaysAgoCal.add(Calendar.DAY_OF_MONTH, -30);
        Date thirtyDaysAgo = thirtyDaysAgoCal.getTime();

        db.collection("events")
                .whereEqualTo("createdBy", creatorUid.trim())
                .whereEqualTo("completion", true)
                .get()
                .addOnSuccessListener(snapshot -> {
                    if (snapshot == null || snapshot.isEmpty()) {
                        return;
                    }

                    List<DocumentSnapshot> toDelete = new ArrayList<>();
                    for (DocumentSnapshot doc : snapshot.getDocuments()) {
                        if (isExpiredForCleanup(doc, now, thirtyDaysAgo)) {
                            toDelete.add(doc);
                        }
                    }

                    if (toDelete.isEmpty()) {
                        return;
                    }

                    for (int i = 0; i < toDelete.size(); i += BATCH_LIMIT) {
                        List<DocumentSnapshot> chunk = toDelete.subList(
                                i, Math.min(i + BATCH_LIMIT, toDelete.size())
                        );
                        WriteBatch batch = db.batch();
                        for (DocumentSnapshot doc : chunk) {
                            batch.delete(doc.getReference());
                        }
                        batch.commit();
                    }
                });
    }

    private static boolean isExpiredForCleanup(DocumentSnapshot doc, Date now, Date thirtyDaysAgo) {
        Timestamp expiresAt = doc.getTimestamp("expiresAt");
        if (expiresAt != null) {
            return !expiresAt.toDate().after(now);
        }

        Date fallbackDate = doc.getDate("endingDate");
        if (fallbackDate == null) {
            fallbackDate = doc.getDate("creationDate");
        }
        return fallbackDate != null && !fallbackDate.after(thirtyDaysAgo);
    }
}

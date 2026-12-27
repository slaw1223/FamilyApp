package com.example.familyapp.ui.shop;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.SetOptions;

import java.util.HashMap;
import java.util.Map;

public class ShopCreationViewModel extends ViewModel {

    private final FirebaseFirestore db = FirebaseFirestore.getInstance();
    private final FirebaseAuth auth = FirebaseAuth.getInstance();

    private final MutableLiveData<String> mMessage = new MutableLiveData<>();
    private final MutableLiveData<Boolean> mSaved = new MutableLiveData<>(false);

    public LiveData<String> getMessage() { return mMessage; }
    public void clearMessage() { mMessage.setValue(null); }

    public LiveData<Boolean> getSaved() { return mSaved; }
    public void clearSaved() { mSaved.setValue(false); }

    public void addOrUpdateItem(String groupId, String itemTitle, int price) {
        String uid = auth.getUid();
        if (uid == null || groupId == null || groupId.trim().isEmpty()) {
            mMessage.setValue("Missing user or group ID");
            return;
        }
        String title = itemTitle != null ? itemTitle.trim() : "";
        if (title.isEmpty() || price <= 0) {
            mMessage.setValue("Enter item name and price > 0");
            return;
        }

        String gid = groupId.trim();
        Map<String, Object> shopMeta = new HashMap<>();
        shopMeta.put("uid", gid);
        shopMeta.put("groupUid", gid);

        Map<String, Object> itemUpdate = new HashMap<>();
        itemUpdate.put("items." + title, price);

        db.collection("groups").document(gid).get()
                .addOnSuccessListener(groupSnap -> {
                    if (!groupSnap.exists() || !uid.equals(groupSnap.getString("admin"))) {
                        mMessage.setValue("Only group admin can manage the shop");
                        return;
                    }

                    db.collection("shops").document(gid)
                            .set(shopMeta, SetOptions.merge())
                            .addOnSuccessListener(unused -> db.collection("shops").document(gid)
                                    .update(itemUpdate)
                                    .addOnSuccessListener(u -> {
                                        mMessage.setValue("Item saved");
                                        mSaved.setValue(true);
                                    })
                                    .addOnFailureListener(e -> mMessage.setValue("Error: " + e.getMessage())))
                            .addOnFailureListener(e -> mMessage.setValue("Error: " + e.getMessage()));
                })
                .addOnFailureListener(e -> mMessage.setValue("Error: " + e.getMessage()));
    }

    public void removeItem(String groupId, String itemTitle) {
        if (groupId == null || itemTitle == null) return;
        Map<String, Object> updates = new HashMap<>();
        updates.put("items." + itemTitle, FieldValue.delete());
        db.collection("shops").document(groupId.trim()).update(updates);
    }
}

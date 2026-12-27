package com.example.familyapp.ui.shop;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.familyapp.data.Shop;
import com.example.familyapp.data.ShopPurchase;
import com.google.firebase.Timestamp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ShopViewModel extends ViewModel {

    private final FirebaseFirestore db = FirebaseFirestore.getInstance();
    private final FirebaseAuth auth = FirebaseAuth.getInstance();

    private final MutableLiveData<Shop> mShop = new MutableLiveData<>();
    private final MutableLiveData<List<ShopPurchase>> mPurchases = new MutableLiveData<>(new ArrayList<>());
    private final MutableLiveData<Boolean> mIsAdmin = new MutableLiveData<>(false);
    private final MutableLiveData<String> mMessage = new MutableLiveData<>();
    private final MutableLiveData<Integer> mUserPoints = new MutableLiveData<>(0);

    private ListenerRegistration shopListener;
    private ListenerRegistration purchasesListener;
    private ListenerRegistration groupListener;
    private ListenerRegistration userListener;

    public LiveData<Shop> getShop() { return mShop; }
    public LiveData<List<ShopPurchase>> getPurchases() { return mPurchases; }
    public LiveData<Boolean> getIsAdmin() { return mIsAdmin; }
    public LiveData<String> getMessage() { return mMessage; }
    public LiveData<Integer> getUserPoints() { return mUserPoints; }
    public void clearMessage() { mMessage.setValue(null); }

    public void loadShop(String groupId) {
        if (groupId == null || groupId.trim().isEmpty()) return;
        String gid = groupId.trim();
        String currentUid = auth.getUid();

        detachListeners();

        if (currentUid != null) {
            userListener = db.collection("users").document(currentUid)
                    .addSnapshotListener((snap, err) -> {
                        if (err != null || snap == null || !snap.exists()) return;
                        Map<String, Object> pointsMap = (Map<String, Object>) snap.get("points");
                        Object rawPts = pointsMap != null ? pointsMap.get(gid) : null;
                        int pts = rawPts instanceof Number ? ((Number) rawPts).intValue() : 0;
                        mUserPoints.setValue(pts);
                    });
        }


        groupListener = db.collection("groups").document(gid)
                .addSnapshotListener((snap, err) -> {
                    if (err == null && snap != null && snap.exists()) {
                        mIsAdmin.setValue(currentUid != null && currentUid.equals(snap.getString("admin")));
                    }
                });

        shopListener = db.collection("shops").document(gid)
                .addSnapshotListener((snap, err) -> {
                    if (err != null) {
                        mMessage.setValue("Shop error: " + err.getMessage());
                        return;
                    }
                    if (snap != null && snap.exists()) {
                        Shop shop = snap.toObject(Shop.class);
                        if (shop != null) {
                            if (shop.getUid() == null) shop.setUid(snap.getId());
                            mShop.setValue(shop);
                        }
                    } else {
                        mShop.setValue(null);
                    }
                });

        purchasesListener = db.collection("shops").document(gid)
                .collection("purchases")
                .orderBy("purchasedAt", Query.Direction.DESCENDING)
                .addSnapshotListener((snap, err) -> {
                    if (err != null || snap == null) return;
                    List<ShopPurchase> list = new ArrayList<>();
                    for (DocumentSnapshot doc : snap.getDocuments()) {
                        ShopPurchase p = doc.toObject(ShopPurchase.class);
                        if (p != null) {
                            if (p.getId() == null) p.setId(doc.getId());
                            list.add(p);
                        }
                    }
                    mPurchases.setValue(list);
                });
    }

    public void buyItem(String groupId, String itemTitle) {
        String uid = auth.getUid();
        if (uid == null || groupId == null || itemTitle == null) {
            mMessage.setValue("Cannot complete purchase");
            return;
        }

        String gid = groupId.trim();
        DocumentReference shopRef = db.collection("shops").document(gid);
        DocumentReference userRef = db.collection("users").document(uid);
        DocumentReference purchaseRef = shopRef.collection("purchases").document();

        db.runTransaction(transaction -> {
                    DocumentSnapshot shopSnap = transaction.get(shopRef);
                    DocumentSnapshot userSnap = transaction.get(userRef);

                    if (!shopSnap.exists() || !userSnap.exists()) {
                        throw new IllegalStateException("Shop or user not found");
                    }

                    @SuppressWarnings("unchecked")
                    Map<String, Object> items = (Map<String, Object>) shopSnap.get("items");
                    if (items == null || !items.containsKey(itemTitle)) {
                        throw new IllegalStateException("Item unavailable");
                    }

                    Object rawPrice = items.get(itemTitle);
                    int price = rawPrice instanceof Number ? ((Number) rawPrice).intValue() : -1;
                    if (price <= 0) {
                        throw new IllegalStateException("Invalid item price");
                    }

                    @SuppressWarnings("unchecked")
                    Map<String, Object> pointsMap = (Map<String, Object>) userSnap.get("points");
                    Object rawPts = pointsMap != null ? pointsMap.get(gid) : null;
                    int currentPoints = rawPts instanceof Number ? ((Number) rawPts).intValue() : 0;

                    if (currentPoints < price) {
                        throw new IllegalStateException("Not enough points");
                    }

                    String buyerName = userSnap.getString("name");
                    if (buyerName == null || buyerName.trim().isEmpty()) {
                        buyerName = userSnap.getString("email");
                    }

                    transaction.update(userRef, "points." + gid, currentPoints - price);

                    Map<String, Object> purchase = new HashMap<>();
                    purchase.put("id", purchaseRef.getId());
                    purchase.put("buyerUid", uid);
                    purchase.put("buyerName", buyerName != null ? buyerName : uid);
                    purchase.put("itemTitle", itemTitle);
                    purchase.put("price", price);
                    purchase.put("purchasedAt", Timestamp.now());
                    transaction.set(purchaseRef, purchase);

                    return price;
                }).addOnSuccessListener(price -> mMessage.setValue("Purchased " + itemTitle + " (-" + price + " pts)"))
                .addOnFailureListener(e -> mMessage.setValue(e.getMessage() != null ? e.getMessage() : "Purchase failed"));
    }

    private void detachListeners() {
        if (shopListener != null) { shopListener.remove(); shopListener = null; }
        if (purchasesListener != null) { purchasesListener.remove(); purchasesListener = null; }
        if (groupListener != null) { groupListener.remove(); groupListener = null; }
        if (userListener != null) { userListener.remove(); userListener = null; }
    }


    @Override
    protected void onCleared() {
        super.onCleared();
        detachListeners();
    }
}

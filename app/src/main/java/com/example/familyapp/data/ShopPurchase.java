package com.example.familyapp.data;

import com.google.firebase.Timestamp;

public class ShopPurchase {
    private String id;
    private String buyerUid;
    private String buyerName;
    private String itemTitle;
    private int price;
    private Timestamp purchasedAt;

    public ShopPurchase() {}

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getBuyerUid() { return buyerUid; }
    public void setBuyerUid(String buyerUid) { this.buyerUid = buyerUid; }

    public String getBuyerName() { return buyerName; }
    public void setBuyerName(String buyerName) { this.buyerName = buyerName; }

    public String getItemTitle() { return itemTitle; }
    public void setItemTitle(String itemTitle) { this.itemTitle = itemTitle; }

    public int getPrice() { return price; }
    public void setPrice(int price) { this.price = price; }

    public Timestamp getPurchasedAt() { return purchasedAt; }
    public void setPurchasedAt(Timestamp purchasedAt) { this.purchasedAt = purchasedAt; }
}

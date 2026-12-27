package com.example.familyapp.data;

import java.util.HashMap;
import java.util.Map;

public class Shop {
    private String uid;
    private String groupUid;
    private Map<String, Integer> items;

    public Shop() {}

    public Shop(String uid, String groupUid, Map<String, Integer> items){
        this.uid = uid;
        this.groupUid = groupUid;
        this.items = items != null ? items : new HashMap<>();
    }

    public String getUid() {
        return uid;
    }
    public void setUid(String uid) {
        this.uid = uid;
    }

    public String getGroupUid() {
        return groupUid;
    }
    public void setGroupUid(String groupUid) {
        this.groupUid = groupUid;
    }

    public Map<String, Integer> getItems() {
        return items;
    }
    public void setItems(Map<String, Integer> items) {
        this.items = items;
    }
    public void addItem(String title, Integer price) {
        if (this.items == null) {
            this.items = new HashMap<>();
        }
        this.items.put(title, price);
    }
}

package com.example.familyapp.data;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class User {
    private String uid;
    private String name;
    private String email;
    private List<String> groups;
    private Map<String, Integer> points;
    private Map<String, Boolean> groupSelectedForCalendar;

    public User() {}

    public User(String uid, String name, String email) {
        this.uid = uid;
        this.name = name;
        this.email = email;
        this.groups = null;
        this.points = null;
    }

    public String getUid() {
        return uid;
    }
    public void setUid(String uid) {
        this.uid = uid;
    }

    public String getName() {
        return name;
    }
    public void setName(String name) {
        this.name = name;
    }

    public String getEmail() {
        return email;
    }
    public void setEmail(String email) {
        this.email = email;
    }

    public List<String> getGroups(){
        return groups;
    }
    public void setGroups(List<String> groups){
        this.groups = groups;
    }
    public void addGroup(String groupId){
        if (this.groups == null){
            this.groups = new ArrayList<>();
        }
        if (!this.groups.contains(groupId)) {
            this.groups.add(groupId);
        }
    }

    public Map<String, Integer> getPoints(){
        return points;
    }
    public void setPoints(Map<String, Integer> points) {
        this.points = points;
    }
    public void addPoints(String groupId, Integer points){
        this.points.compute(groupId, (k, oldPoints) -> oldPoints + points);
    }

    public Map<String, Boolean> getGroupSelectedForCalendar() {
        return groupSelectedForCalendar;
    }
    public void setGroupSelectedForCalendar(Map<String, Boolean> groupSelectedForCalendar) {
        this.groupSelectedForCalendar = groupSelectedForCalendar;
    }
    public void setOneGroupSelectedForCalendar(String groupId, Boolean selectedForCalendar){
        if (this.groupSelectedForCalendar == null) {
            this.groupSelectedForCalendar = new HashMap<>();
        }
        this.groupSelectedForCalendar.put(groupId, selectedForCalendar);
    }
}
package com.example.familyapp.data;

import java.util.ArrayList;
import java.util.List;

public class Group {
    private String uid;
    private String name;
    private List<String> members;
    private String admin;
   // private boolean selectedForCalendar;
    private List<Event> events;

    public Group() {}

    public Group(String uid, String name, String admin){
        this.uid = uid;
        this.name = name;
        this.members = null;
        this.admin = admin;
        //this.selectedForCalendar = true;
        this.events = null;
    }

    public String getUid(){
        return uid;
    }
    public void setUid(String uid){
        this.uid = uid;
    }

    public String getName(){
        return name;
    }
    public void setName(String name){
        this.name = name;
    }

    public List<String> getMembers(){
        return members;
    }
    public void setMembers(List<String> members){
        this.members = members;
    }
    public void addMember(String memberId){
        if(this.members == null){
            this.members = new ArrayList<>();
        }
        if (!this.members.contains(memberId)) {
            this.members.add(memberId);
        }
        
    }

    public String getAdmin(){
        return admin;
    }
    public void setAdmin(String admin){
        this.admin = admin;
    }

//    public boolean getSelectedForCalendar() {
//        return selectedForCalendar;
//    }
//    public void setSelectedForCalendar(boolean selectedForCalendar) {
//        this.selectedForCalendar = selectedForCalendar;
//    }

    public List<Event> getEvents() {
        return events;
    }
    public void setEvents(List<Event> events) {
        this.events = events;
    }
}

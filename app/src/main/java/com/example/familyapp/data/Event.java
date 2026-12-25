package com.example.familyapp.data;

import com.google.firebase.Timestamp;
import java.util.Date;

public class Event {
    private String uid;
    private String name;
    private String content;
    private Date startingDate;
    private Date endingDate;
    private Date creationDate;
    private String createdBy;
    private boolean completion;
    private String completedBy;
    private int points;
    private String groupId;
    private Timestamp expiresAt;

    public Event() {}

    public Event(String uid, String name, String content, Date startingDate, Date endingDate, Date creationDate, String createdBy, int points, String groupId){
        this.uid = uid;
        this.name = name;
        this.content = content;
        this.startingDate = startingDate;
        this.endingDate = endingDate;
        this.creationDate = creationDate;
        this.createdBy = createdBy;
        this.completion = false;
        this.completedBy = null;
        this.points = points;
        this.groupId = groupId;
        this.expiresAt = null;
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

    public String getContent(){
        return content;
    }
    public void setContent(String content){
        this.content = content;
    }

    public Date getStartingDate(){
        return startingDate;
    }
    public void setStartingDate(Date startingDate){
        this.startingDate = startingDate;
    }

    public Date getEndingDate(){
        return endingDate;
    }
    public void setEndingDate(Date endingDate){
        this.endingDate = endingDate;
    }

    public Date getCreationDate(){
        return creationDate;
    }
    public void setCreationDate(Date creationDate){
        this.creationDate = creationDate;
    }

    public String getCreatedBy() {
        return createdBy;
    }
    public void setCreatedBy(String createdBy) {
        this.createdBy = createdBy;
    }

    public boolean isCompletion() {
        return completion;
    }
    public void setCompletion(boolean completion) {
        this.completion = completion;
    }

    public String getCompletedBy() {
        return completedBy;
    }
    public void setCompletedBy(String completedBy) {
        this.completedBy = completedBy;
    }

    public void setPoints(int points) {
        this.points = points;
    }
    public int getPoints() {
        return points;
    }

    public void setGroupId(String groupId) {
        this.groupId = groupId;
    }
    public String getGroupId() {
        return groupId;
    }

    public Timestamp getExpiresAt() {
        return expiresAt;
    }
    public void setExpiresAt(Timestamp expiresAt) {
        this.expiresAt = expiresAt;
    }
}

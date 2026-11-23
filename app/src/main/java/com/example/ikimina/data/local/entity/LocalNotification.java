package com.example.ikimina.data.local.entity;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "cached_notifications")
public class LocalNotification {

    @PrimaryKey(autoGenerate = true)
    private long id;

    private long userId;
    private long cooperativeId;
    private String type;
    private String title;
    private String message;
    private boolean isRead;
    private String createdAt;

    public LocalNotification() {
    }

    public LocalNotification(long id, long userId, long cooperativeId, String type,
                             String title, String message, boolean isRead, String createdAt) {
        this.id = id;
        this.userId = userId;
        this.cooperativeId = cooperativeId;
        this.type = type;
        this.title = title;
        this.message = message;
        this.isRead = isRead;
        this.createdAt = createdAt;
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public long getUserId() { return userId; }
    public void setUserId(long userId) { this.userId = userId; }

    public long getCooperativeId() { return cooperativeId; }
    public void setCooperativeId(long cooperativeId) { this.cooperativeId = cooperativeId; }

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }

    public boolean isRead() { return isRead; }
    public void setRead(boolean read) { isRead = read; }

    public String getCreatedAt() { return createdAt; }
    public void setCreatedAt(String createdAt) { this.createdAt = createdAt; }
}

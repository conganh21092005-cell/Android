package com.example.btl.data.entity;

import androidx.room.Entity;
import androidx.room.Ignore;
import androidx.room.PrimaryKey;

@Entity(tableName = "announcements")
public class Announcement {
    @PrimaryKey(autoGenerate = true)
    public int id;

    public int propertyId;
    public String title;
    public String content;
    public long createdAt;

    public Announcement() {}

    @Ignore
    public Announcement(int propertyId, String title, String content, long createdAt) {
        this.propertyId = propertyId;
        this.title = title;
        this.content = content;
        this.createdAt = createdAt;
    }
}

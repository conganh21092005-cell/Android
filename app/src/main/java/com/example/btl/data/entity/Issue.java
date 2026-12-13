package com.example.btl.data.entity;

import androidx.room.Entity;
import androidx.room.Ignore;
import androidx.room.PrimaryKey;

@Entity(tableName = "issues")
public class Issue {
    public static final String STATUS_RECEIVED = "RECEIVED";       // Đã tiếp nhận
    public static final String STATUS_IN_PROGRESS = "IN_PROGRESS"; // Đang sửa chữa
    public static final String STATUS_COMPLETED = "COMPLETED";     // Đã hoàn thành

    @PrimaryKey(autoGenerate = true)
    public int id;

    public int roomId;
    public String roomName;
    public int tenantId;
    public String tenantName;
    public String title;
    public String description;
    public String imagePath;
    public String status;
    public int rating;          // 0 (chưa đánh giá) hoặc 1..5 sao
    public String ratingComment;
    public long createdAt;

    public Issue() {}

    @Ignore
    public Issue(int roomId, String roomName, int tenantId, String tenantName,
                 String title, String description, String imagePath,
                 String status, int rating, long createdAt) {
        this.roomId = roomId;
        this.roomName = roomName;
        this.tenantId = tenantId;
        this.tenantName = tenantName;
        this.title = title;
        this.description = description;
        this.imagePath = imagePath;
        this.status = status;
        this.rating = rating;
        this.createdAt = createdAt;
    }
}

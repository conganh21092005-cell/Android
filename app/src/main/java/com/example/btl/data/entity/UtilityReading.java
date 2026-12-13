package com.example.btl.data.entity;

import androidx.room.Entity;
import androidx.room.Ignore;
import androidx.room.PrimaryKey;

@Entity(tableName = "utility_readings")
public class UtilityReading {
    @PrimaryKey(autoGenerate = true)
    public int id;

    public int roomId;
    public int month; // 1..12
    public int year;
    public int eOld;
    public int eNew;
    public int wOld;
    public int wNew;
    public String meterPhotoPath;
    public long createdAt;

    public UtilityReading() {}

    @Ignore
    public UtilityReading(int roomId, int month, int year,
                          int eOld, int eNew, int wOld, int wNew,
                          String meterPhotoPath, long createdAt) {
        this.roomId = roomId;
        this.month = month;
        this.year = year;
        this.eOld = eOld;
        this.eNew = eNew;
        this.wOld = wOld;
        this.wNew = wNew;
        this.meterPhotoPath = meterPhotoPath;
        this.createdAt = createdAt;
    }
}

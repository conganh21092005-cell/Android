package com.example.btl.data.entity;

import androidx.room.Entity;
import androidx.room.Ignore;
import androidx.room.PrimaryKey;

@Entity(tableName = "rooms")
public class Room {
    public static final String STATUS_AVAILABLE = "AVAILABLE";       // Trống
    public static final String STATUS_DEPOSITED = "DEPOSITED";       // Đã cọc
    public static final String STATUS_OCCUPIED = "OCCUPIED";         // Đang ở
    public static final String STATUS_MAINTENANCE = "MAINTENANCE";   // Đang sửa chữa

    @PrimaryKey(autoGenerate = true)
    public int id;

    public int propertyId;
    public String roomName;
    public int floor;
    public double price;
    public String status;
    public String assetsList;     // Danh sách tài sản & tình trạng
    public String assetImagePath; // Ảnh tài sản phòng

    public Room() {}

    @Ignore
    public Room(int propertyId, String roomName, int floor, double price,
                String status, String assetsList) {
        this.propertyId = propertyId;
        this.roomName = roomName;
        this.floor = floor;
        this.price = price;
        this.status = status;
        this.assetsList = assetsList;
    }
}

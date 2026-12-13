package com.example.btl.data.entity;

import androidx.room.Entity;
import androidx.room.Ignore;
import androidx.room.PrimaryKey;

@Entity(tableName = "properties")
public class Property {
    @PrimaryKey(autoGenerate = true)
    public int id;

    public int landlordId;
    public String name;
    public String address;
    public double electricPrice; // VNĐ / kWh
    public double waterPrice;    // VNĐ / m3
    public double servicePrice;  // Phí dịch vụ mặc định (wifi, rác...)

    public Property() {}

    @Ignore
    public Property(int landlordId, String name, String address,
                    double electricPrice, double waterPrice, double servicePrice) {
        this.landlordId = landlordId;
        this.name = name;
        this.address = address;
        this.electricPrice = electricPrice;
        this.waterPrice = waterPrice;
        this.servicePrice = servicePrice;
    }
}

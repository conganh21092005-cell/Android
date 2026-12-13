package com.example.btl.data.entity;

import androidx.room.Entity;
import androidx.room.Ignore;
import androidx.room.PrimaryKey;

@Entity(tableName = "contracts")
public class Contract {
    public static final String STATUS_ACTIVE = "ACTIVE";
    public static final String STATUS_ENDED = "ENDED";

    @PrimaryKey(autoGenerate = true)
    public int id;

    public int roomId;
    public String roomName;
    public int tenantId;
    public String tenantName;
    public String tenantPhone;
    public String roommates;       // Danh sách người ở ghép
    public String licensePlate;    // Biển số xe
    public String startDate;       // yyyy-MM-dd
    public String endDate;         // yyyy-MM-dd
    public double rentPrice;
    public double deposit;
    public double serviceFee;
    public String cccdFrontPath;
    public String cccdBackPath;
    public String signaturePath;   // Ảnh chữ ký tay
    public String status;          // ACTIVE hoặc ENDED
    public String liquidationNote; // Ghi chú thanh lý / hoàn cọc

    public Contract() {}

    @Ignore
    public Contract(int roomId, String roomName, int tenantId, String tenantName, String tenantPhone,
                    String roommates, String licensePlate, String startDate, String endDate,
                    double rentPrice, double deposit, double serviceFee, String status) {
        this.roomId = roomId;
        this.roomName = roomName;
        this.tenantId = tenantId;
        this.tenantName = tenantName;
        this.tenantPhone = tenantPhone;
        this.roommates = roommates;
        this.licensePlate = licensePlate;
        this.startDate = startDate;
        this.endDate = endDate;
        this.rentPrice = rentPrice;
        this.deposit = deposit;
        this.serviceFee = serviceFee;
        this.status = status;
    }
}

package com.example.btl.data.entity;

import androidx.room.Entity;
import androidx.room.Ignore;
import androidx.room.PrimaryKey;

@Entity(tableName = "invoices")
public class Invoice {
    public static final String STATUS_UNPAID = "UNPAID";
    public static final String STATUS_PAID = "PAID";

    @PrimaryKey(autoGenerate = true)
    public int id;

    public int contractId;
    public int roomId;
    public String roomName;
    public int tenantId;
    public String month; // VD: "11/2026"
    public double roomFee;
    public int electricOld;
    public int electricNew;
    public double electricFee;
    public int waterOld;
    public int waterNew;
    public double waterFee;
    public double serviceFee;
    public double extraFee; // Chi phí phát sinh (+/-)
    public double totalAmount;
    public String meterPhotoPath;
    public String qrData;   // URL ảnh VietQR động
    public String status;   // UNPAID hoặc PAID
    public long createdAt;
    public long paidAt;

    public Invoice() {}

    @Ignore
    public Invoice(int contractId, int roomId, String roomName, int tenantId, String month,
                   double roomFee, int electricOld, int electricNew, double electricFee,
                   int waterOld, int waterNew, double waterFee,
                   double serviceFee, double extraFee, double totalAmount,
                   String meterPhotoPath, String qrData, String status, long createdAt) {
        this.contractId = contractId;
        this.roomId = roomId;
        this.roomName = roomName;
        this.tenantId = tenantId;
        this.month = month;
        this.roomFee = roomFee;
        this.electricOld = electricOld;
        this.electricNew = electricNew;
        this.electricFee = electricFee;
        this.waterOld = waterOld;
        this.waterNew = waterNew;
        this.waterFee = waterFee;
        this.serviceFee = serviceFee;
        this.extraFee = extraFee;
        this.totalAmount = totalAmount;
        this.meterPhotoPath = meterPhotoPath;
        this.qrData = qrData;
        this.status = status;
        this.createdAt = createdAt;
    }
}

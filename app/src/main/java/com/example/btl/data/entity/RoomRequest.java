package com.example.btl.data.entity;

import androidx.room.Entity;
import androidx.room.Ignore;
import androidx.room.PrimaryKey;

@Entity(tableName = "room_requests")
public class RoomRequest {
    public static final String TYPE_NEW_CONTRACT = "NEW_CONTRACT";
    public static final String TYPE_TRANSFER = "TRANSFER";
    public static final String TYPE_LEAVE = "LEAVE";

    public static final String STATUS_PENDING = "PENDING";
    public static final String STATUS_APPROVED = "APPROVED";
    public static final String STATUS_REJECTED = "REJECTED";

    @PrimaryKey(autoGenerate = true)
    public int id;

    public String type;            // NEW_CONTRACT, TRANSFER, LEAVE
    public int tenantId;
    public String tenantName;
    public String tenantEmail;
    public int currentContractId;  // 0 nếu là yêu cầu tạo HĐ mới
    public int currentRoomId;      // 0 nếu là yêu cầu tạo HĐ mới
    public String currentRoomName;
    public int targetRoomId;       // 0 nếu là yêu cầu rời phòng
    public String targetRoomName;
    public String note;
    public boolean depositRefundable; // true = đúng hạn HĐ (nhận cọc), false = trước hạn (mất cọc)
    public double depositAmount;
    public String status;          // PENDING, APPROVED, REJECTED
    public long createdAt;

    public RoomRequest() {}

    @Ignore
    public RoomRequest(String type, int tenantId, String tenantName, String tenantEmail,
                       int currentContractId, int currentRoomId, String currentRoomName,
                       int targetRoomId, String targetRoomName, String note,
                       boolean depositRefundable, double depositAmount,
                       String status, long createdAt) {
        this.type = type;
        this.tenantId = tenantId;
        this.tenantName = tenantName;
        this.tenantEmail = tenantEmail;
        this.currentContractId = currentContractId;
        this.currentRoomId = currentRoomId;
        this.currentRoomName = currentRoomName;
        this.targetRoomId = targetRoomId;
        this.targetRoomName = targetRoomName;
        this.note = note;
        this.depositRefundable = depositRefundable;
        this.depositAmount = depositAmount;
        this.status = status;
        this.createdAt = createdAt;
    }
}

package com.example.btl.data.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import com.example.btl.data.entity.Announcement;
import com.example.btl.data.entity.Contract;
import com.example.btl.data.entity.Invoice;
import com.example.btl.data.entity.Issue;
import com.example.btl.data.entity.Property;
import com.example.btl.data.entity.Room;
import com.example.btl.data.entity.RoomRequest;
import com.example.btl.data.entity.User;
import com.example.btl.data.entity.UtilityReading;

import java.util.List;

@Dao
public interface AppDao {

    // ===== 1. USERS =====
    @Insert
    long insertUser(User user);

    @Update
    void updateUser(User user);

    @Query("SELECT * FROM users WHERE ((role = 'LANDLORD' AND LOWER(username) = LOWER(:account)) OR (role = 'TENANT' AND (LOWER(username) = LOWER(:account) OR (phone != '' AND phone = :account) OR (email != '' AND LOWER(email) = LOWER(:account))))) AND password = :password LIMIT 1")
    User login(String account, String password);

    @Query("SELECT * FROM users WHERE LOWER(username) = LOWER(:username) OR phone = :username LIMIT 1")
    User getUserByUsername(String username);

    @Query("SELECT * FROM users WHERE LOWER(email) = LOWER(:email) LIMIT 1")
    User getUserByEmail(String email);

    @Query("SELECT * FROM users WHERE phone = :phone LIMIT 1")
    User getUserByPhone(String phone);

    @Query("SELECT * FROM users WHERE id = :id LIMIT 1")
    User getUserById(int id);

    @Query("SELECT * FROM users WHERE role = 'LANDLORD' LIMIT 1")
    User getFirstLandlord();

    @Query("SELECT * FROM users WHERE role = 'TENANT' ORDER BY fullName ASC")
    LiveData<List<User>> getAllTenants();

    @Query("SELECT * FROM users WHERE role = 'TENANT' ORDER BY fullName ASC")
    List<User> getAllTenantsSync();

    @Query("SELECT COUNT(*) FROM users")
    int countUsers();

    // ===== 2. PROPERTIES (KHU TRỌ) =====
    @Insert
    long insertProperty(Property property);

    @Update
    void updateProperty(Property property);

    @Query("SELECT * FROM properties ORDER BY id ASC")
    LiveData<List<Property>> getAllProperties();

    @Query("SELECT * FROM properties ORDER BY id ASC")
    List<Property> getAllPropertiesSync();

    @Query("SELECT * FROM properties WHERE id = :id LIMIT 1")
    Property getPropertyById(int id);

    // ===== 3. ROOMS (PHÒNG) =====
    @Insert
    long insertRoom(Room room);

    @Update
    void updateRoom(Room room);

    @Delete
    void deleteRoom(Room room);

    @Query("SELECT * FROM rooms ORDER BY floor ASC, roomName ASC")
    LiveData<List<Room>> getAllRooms();

    @Query("SELECT * FROM rooms ORDER BY floor ASC, roomName ASC")
    List<Room> getAllRoomsSync();

    @Query("SELECT * FROM rooms WHERE id = :roomId LIMIT 1")
    Room getRoomById(int roomId);

    @Query("UPDATE rooms SET status = :status WHERE id = :roomId")
    void updateRoomStatus(int roomId, String status);

    // ===== 4. CONTRACTS (HỢP ĐỒNG) =====
    @Insert
    long insertContract(Contract contract);

    @Update
    void updateContract(Contract contract);

    @Query("SELECT * FROM contracts ORDER BY CASE WHEN status = 'ACTIVE' THEN 0 ELSE 1 END, id DESC")
    LiveData<List<Contract>> getAllContracts();

    @Query("SELECT * FROM contracts WHERE status = 'ACTIVE' ORDER BY roomName ASC")
    List<Contract> getActiveContractsSync();

    @Query("SELECT * FROM contracts WHERE tenantId = :tenantId AND status = 'ACTIVE' LIMIT 1")
    LiveData<Contract> getActiveContractByTenant(int tenantId);

    @Query("SELECT * FROM contracts WHERE tenantId = :tenantId AND status = 'ACTIVE' LIMIT 1")
    Contract getActiveContractByTenantSync(int tenantId);

    @Query("SELECT * FROM contracts WHERE roomId = :roomId AND status = 'ACTIVE' LIMIT 1")
    Contract getActiveContractByRoomSync(int roomId);

    @Query("SELECT * FROM contracts WHERE id = :contractId LIMIT 1")
    Contract getContractByIdSync(int contractId);

    // ===== 5. UTILITY READINGS (CHỈ SỐ ĐIỆN NƯỚC) =====
    @Insert
    long insertReading(UtilityReading reading);

    @Query("SELECT * FROM utility_readings WHERE roomId = :roomId ORDER BY year DESC, month DESC, id DESC LIMIT 1")
    UtilityReading getLatestReadingForRoom(int roomId);

    @Query("SELECT * FROM utility_readings ORDER BY year ASC, month ASC, id ASC")
    LiveData<List<UtilityReading>> getAllReadings();

    // ===== 6. INVOICES (HÓA ĐƠN) =====
    @Insert
    long insertInvoice(Invoice invoice);

    @Update
    void updateInvoice(Invoice invoice);

    @Query("SELECT * FROM invoices ORDER BY id DESC")
    LiveData<List<Invoice>> getAllInvoices();

    @Query("SELECT * FROM invoices WHERE tenantId = :tenantId ORDER BY id DESC")
    LiveData<List<Invoice>> getInvoicesByTenant(int tenantId);

    @Query("SELECT * FROM invoices WHERE status = 'UNPAID' ORDER BY id DESC")
    LiveData<List<Invoice>> getUnpaidInvoices();

    @Query("UPDATE invoices SET status = 'PAID', paidAt = :paidAt WHERE id = :invoiceId")
    void markInvoicePaid(int invoiceId, long paidAt);

    // ===== 7. ISSUES (SỰ CỐ / SỬA CHỮA) =====
    @Insert
    long insertIssue(Issue issue);

    @Update
    void updateIssue(Issue issue);

    @Query("SELECT * FROM issues ORDER BY id DESC")
    LiveData<List<Issue>> getAllIssues();

    @Query("SELECT * FROM issues WHERE tenantId = :tenantId ORDER BY id DESC")
    LiveData<List<Issue>> getIssuesByTenant(int tenantId);

    // ===== 8. ANNOUNCEMENTS (BẢNG TIN) =====
    @Insert
    long insertAnnouncement(Announcement announcement);

    @Delete
    void deleteAnnouncement(Announcement announcement);

    @Query("SELECT * FROM announcements ORDER BY createdAt DESC")
    LiveData<List<Announcement>> getAllAnnouncements();

    // ===== 9. ROOM REQUESTS (YÊU CẦU THUÊ / CHUYỂN / RỜI PHÒNG) =====
    @Insert
    long insertRoomRequest(RoomRequest request);

    @Update
    void updateRoomRequest(RoomRequest request);

    @Query("SELECT * FROM room_requests ORDER BY CASE WHEN status = 'PENDING' THEN 0 ELSE 1 END, createdAt DESC")
    LiveData<List<RoomRequest>> getAllRoomRequests();

    @Query("SELECT * FROM room_requests WHERE tenantId = :tenantId ORDER BY createdAt DESC")
    LiveData<List<RoomRequest>> getRoomRequestsByTenant(int tenantId);

    @Query("SELECT COUNT(*) FROM room_requests WHERE status = 'PENDING'")
    LiveData<Integer> getPendingRoomRequestCount();

    @Query("SELECT * FROM room_requests WHERE status = 'PENDING' ORDER BY createdAt DESC")
    List<RoomRequest> getPendingRoomRequestsSync();

    @Query("SELECT * FROM room_requests WHERE tenantId = :tenantId AND type = :type AND status = 'PENDING' LIMIT 1")
    RoomRequest getPendingRequestByTenantAndTypeSync(int tenantId, String type);
}

package com.example.btl.data;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import androidx.lifecycle.LiveData;

import com.example.btl.data.dao.AppDao;
import com.example.btl.data.entity.Announcement;
import com.example.btl.data.entity.Contract;
import com.example.btl.data.entity.Invoice;
import com.example.btl.data.entity.Issue;
import com.example.btl.data.entity.Property;
import com.example.btl.data.entity.Room;
import com.example.btl.data.entity.RoomRequest;
import com.example.btl.data.entity.User;
import com.example.btl.data.entity.UtilityReading;
import com.example.btl.util.FormatUtils;
import com.example.btl.util.VietQrHelper;

import java.util.List;
import java.util.Locale;

/**
 * Tầng Repository (MVVM): trung gian giữa ViewModel và Room Database.
 * Mọi thao tác ghi/truy vấn đồng bộ được chạy trên luồng nền (DB_EXECUTOR)
 * và trả kết quả về Main Thread qua Callback.
 */
public class AppRepository {

    public interface Callback<T> {
        void onResult(T result);
    }

    private final AppDao dao;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    public AppRepository(Context context) {
        this.dao = AppDatabase.getInstance(context).appDao();
    }

    private <T> void post(Callback<T> cb, T value) {
        if (cb != null) mainHandler.post(() -> cb.onResult(value));
    }

    // ===== AUTH / USERS =====
    public void login(String account, String password, Callback<User> cb) {
        AppDatabase.DB_EXECUTOR.execute(() -> post(cb, dao.login(account, password)));
    }

    public void register(User user, Callback<String> cb) {
        AppDatabase.DB_EXECUTOR.execute(() -> {
            // Chỉ cho phép đăng ký tài khoản khách thuê
            user.role = User.ROLE_TENANT;
            if (user.username != null && (user.username.equalsIgnoreCase("admin")
                    || (!user.username.isEmpty() && dao.getUserByUsername(user.username) != null))) {
                post(cb, "Tên đăng nhập đã tồn tại!");
                return;
            }
            if (user.email != null && !user.email.isEmpty() && dao.getUserByEmail(user.email) != null) {
                post(cb, "Email đã được đăng ký!");
                return;
            }
            dao.insertUser(user);
            post(cb, null); // null = thành công
        });
    }

    public LiveData<List<User>> getAllTenants() {
        return dao.getAllTenants();
    }

    public void getAllTenantsSync(Callback<List<User>> cb) {
        AppDatabase.DB_EXECUTOR.execute(() -> post(cb, dao.getAllTenantsSync()));
    }

    public void getFirstLandlord(Callback<User> cb) {
        AppDatabase.DB_EXECUTOR.execute(() -> post(cb, dao.getFirstLandlord()));
    }

    public void getUserById(int userId, Callback<User> cb) {
        AppDatabase.DB_EXECUTOR.execute(() -> post(cb, dao.getUserById(userId)));
    }

    // ===== PROPERTIES =====
    public LiveData<List<Property>> getAllProperties() {
        return dao.getAllProperties();
    }

    public void saveProperty(Property property, Callback<Boolean> cb) {
        AppDatabase.DB_EXECUTOR.execute(() -> {
            if (property.id == 0) dao.insertProperty(property);
            else dao.updateProperty(property);
            post(cb, true);
        });
    }

    // ===== ROOMS =====
    public LiveData<List<Room>> getAllRooms() {
        return dao.getAllRooms();
    }

    public void getRoomById(int roomId, Callback<Room> cb) {
        AppDatabase.DB_EXECUTOR.execute(() -> post(cb, dao.getRoomById(roomId)));
    }

    public void saveRoom(Room room, Callback<Boolean> cb) {
        AppDatabase.DB_EXECUTOR.execute(() -> {
            if (room.id == 0) dao.insertRoom(room);
            else dao.updateRoom(room);
            post(cb, true);
        });
    }

    public void deleteRoom(Room room, Callback<String> cb) {
        AppDatabase.DB_EXECUTOR.execute(() -> {
            Contract active = dao.getActiveContractByRoomSync(room.id);
            if (active != null) {
                post(cb, "Không thể xóa phòng " + room.roomName + " vì đang có hợp đồng hiệu lực (khách: " + active.tenantName + "). Hãy thanh lý hợp đồng trước!");
                return;
            }
            dao.deleteRoom(room);
            post(cb, null);
        });
    }

    // ===== CONTRACTS =====
    public LiveData<List<Contract>> getAllContracts() {
        return dao.getAllContracts();
    }

    public LiveData<Contract> getActiveContractByTenant(int tenantId) {
        return dao.getActiveContractByTenant(tenantId);
    }

    public void getActiveContractsSync(Callback<List<Contract>> cb) {
        AppDatabase.DB_EXECUTOR.execute(() -> post(cb, dao.getActiveContractsSync()));
    }

    /** Tạo hợp đồng mới, kiểm tra trùng hợp đồng hiệu lực, cập nhật họ tên/SĐT khách và đổi trạng thái phòng sang Đang ở */
    public void createContract(Contract contract, Callback<String> cb) {
        AppDatabase.DB_EXECUTOR.execute(() -> {
            Contract roomActive = dao.getActiveContractByRoomSync(contract.roomId);
            if (roomActive != null) {
                post(cb, "Phòng " + contract.roomName + " hiện đang có hợp đồng hiệu lực với " + roomActive.tenantName + "!");
                return;
            }
            Contract tenantActive = dao.getActiveContractByTenantSync(contract.tenantId);
            if (tenantActive != null) {
                post(cb, "Khách thuê này hiện đang có hợp đồng ở phòng " + tenantActive.roomName + "! Hãy thanh lý hoặc duyệt chuyển phòng trước.");
                return;
            }
            dao.insertContract(contract);
            dao.updateRoomStatus(contract.roomId, Room.STATUS_OCCUPIED);
            syncTenantInfo(contract);
            post(cb, null);
        });
    }

    /** Thanh lý hợp đồng và trả trạng thái phòng về Trống (AVAILABLE) */
    public void terminateContract(Contract contract, String note, Callback<Boolean> cb) {
        AppDatabase.DB_EXECUTOR.execute(() -> {
            contract.status = Contract.STATUS_ENDED;
            contract.liquidationNote = note;
            dao.updateContract(contract);
            dao.updateRoomStatus(contract.roomId, Room.STATUS_AVAILABLE);
            post(cb, true);
        });
    }

    // ===== UTILITY READINGS & INVOICES =====
    public LiveData<List<UtilityReading>> getAllReadings() {
        return dao.getAllReadings();
    }

    public LiveData<List<Invoice>> getAllInvoices() {
        return dao.getAllInvoices();
    }

    public LiveData<List<Invoice>> getInvoicesByTenant(int tenantId) {
        return dao.getInvoicesByTenant(tenantId);
    }

    public LiveData<List<Invoice>> getUnpaidInvoices() {
        return dao.getUnpaidInvoices();
    }

    public void getLatestReading(int roomId, Callback<UtilityReading> cb) {
        AppDatabase.DB_EXECUTOR.execute(() -> post(cb, dao.getLatestReadingForRoom(roomId)));
    }

    /**
     * Chốt chỉ số điện nước và tự động tính hóa đơn theo đúng công thức:
     * Tổng tiền = Tiền phòng + (Điện mới - Điện cũ)*Giá điện + (Nước mới - Nước cũ)*Giá nước + Phí dịch vụ ± Phát sinh
     */
    public void createReadingAndInvoice(Contract contract, int month, int year,
                                        int eOld, int eNew, int wOld, int wNew,
                                        double extraFee, String meterPhotoPath,
                                        Callback<Invoice> cb) {
        AppDatabase.DB_EXECUTOR.execute(() -> {
            Room room = dao.getRoomById(contract.roomId);
            Property prop = room != null ? dao.getPropertyById(room.propertyId) : null;
            User landlord = dao.getFirstLandlord();

            double electricPrice = prop != null ? prop.electricPrice : 3500;
            double waterPrice = prop != null ? prop.waterPrice : 25000;

            long now = System.currentTimeMillis();
            dao.insertReading(new UtilityReading(
                    contract.roomId, month, year, eOld, eNew, wOld, wNew, meterPhotoPath, now
            ));

            double electricFee = (eNew - eOld) * electricPrice;
            double waterFee = (wNew - wOld) * waterPrice;
            double total = Math.max(0, contract.rentPrice + electricFee + waterFee + contract.serviceFee + extraFee);
            String monthLabel = String.format(Locale.getDefault(), "%02d/%d", month, year);
            String note = contract.roomName + " T" + month + " " + year;

            String bankId = landlord != null ? landlord.bankId : "MB";
            String bankAcc = landlord != null ? landlord.bankAccount : "0901234567";
            String bankName = landlord != null ? landlord.bankAccountName : "CHU TRO";
            String qrUrl = VietQrHelper.buildQrUrl(bankId, bankAcc, bankName, total, note);

            Invoice invoice = new Invoice(
                    contract.id, contract.roomId, contract.roomName, contract.tenantId, monthLabel,
                    contract.rentPrice, eOld, eNew, electricFee, wOld, wNew, waterFee,
                    contract.serviceFee, extraFee, total, meterPhotoPath, qrUrl,
                    Invoice.STATUS_UNPAID, now
            );
            invoice.id = (int) dao.insertInvoice(invoice);
            post(cb, invoice);
        });
    }

    public void markInvoicePaid(int invoiceId, Callback<Boolean> cb) {
        AppDatabase.DB_EXECUTOR.execute(() -> {
            dao.markInvoicePaid(invoiceId, System.currentTimeMillis());
            post(cb, true);
        });
    }

    // ===== ISSUES =====
    public LiveData<List<Issue>> getAllIssues() {
        return dao.getAllIssues();
    }

    public LiveData<List<Issue>> getIssuesByTenant(int tenantId) {
        return dao.getIssuesByTenant(tenantId);
    }

    public void createIssue(Issue issue, Callback<Boolean> cb) {
        AppDatabase.DB_EXECUTOR.execute(() -> {
            dao.insertIssue(issue);
            post(cb, true);
        });
    }

    public void updateIssue(Issue issue, Callback<Boolean> cb) {
        AppDatabase.DB_EXECUTOR.execute(() -> {
            dao.updateIssue(issue);
            post(cb, true);
        });
    }

    // ===== ANNOUNCEMENTS =====
    public LiveData<List<Announcement>> getAllAnnouncements() {
        return dao.getAllAnnouncements();
    }

    public void createAnnouncement(Announcement announcement, Callback<Boolean> cb) {
        AppDatabase.DB_EXECUTOR.execute(() -> {
            dao.insertAnnouncement(announcement);
            post(cb, true);
        });
    }

    public void deleteAnnouncement(Announcement announcement) {
        AppDatabase.DB_EXECUTOR.execute(() -> dao.deleteAnnouncement(announcement));
    }

    // ===== ROOM REQUESTS (YÊU CẦU THUÊ / CHUYỂN / RỜI PHÒNG) =====
    public LiveData<List<RoomRequest>> getAllRoomRequests() {
        return dao.getAllRoomRequests();
    }

    public LiveData<List<RoomRequest>> getRoomRequestsByTenant(int tenantId) {
        return dao.getRoomRequestsByTenant(tenantId);
    }

    public LiveData<Integer> getPendingRoomRequestCount() {
        return dao.getPendingRoomRequestCount();
    }

    public void getPendingRoomRequestsSync(Callback<List<RoomRequest>> cb) {
        AppDatabase.DB_EXECUTOR.execute(() -> post(cb, dao.getPendingRoomRequestsSync()));
    }

    /** Khách gửi yêu cầu tạo hợp đồng mới / chuyển phòng / rời phòng */
    public void createRoomRequest(RoomRequest request, Callback<String> cb) {
        AppDatabase.DB_EXECUTOR.execute(() -> {
            RoomRequest existing = dao.getPendingRequestByTenantAndTypeSync(request.tenantId, request.type);
            if (existing != null) {
                post(cb, "Bạn đã có một yêu cầu cùng loại đang chờ chủ trọ duyệt!");
                return;
            }
            dao.insertRoomRequest(request);
            post(cb, null); // null = thành công
        });
    }

    public void rejectRoomRequest(RoomRequest request, Callback<Boolean> cb) {
        AppDatabase.DB_EXECUTOR.execute(() -> {
            request.status = RoomRequest.STATUS_REJECTED;
            dao.updateRoomRequest(request);
            post(cb, true);
        });
    }

    /** Duyệt yêu cầu tạo hợp đồng mới: kiểm tra phòng & khách chưa có HĐ trùng, tạo hợp đồng, đổi phòng sang Đang ở */
    public void approveNewContractRequest(RoomRequest request, Contract newContract, Callback<String> cb) {
        AppDatabase.DB_EXECUTOR.execute(() -> {
            Contract roomActive = dao.getActiveContractByRoomSync(newContract.roomId);
            if (roomActive != null) {
                post(cb, "Phòng " + newContract.roomName + " hiện đã có hợp đồng hiệu lực với " + roomActive.tenantName + "!");
                return;
            }
            Contract tenantActive = dao.getActiveContractByTenantSync(newContract.tenantId);
            if (tenantActive != null) {
                post(cb, "Khách thuê này hiện đã có hợp đồng ở phòng " + tenantActive.roomName + "!");
                return;
            }
            dao.insertContract(newContract);
            dao.updateRoomStatus(newContract.roomId, Room.STATUS_OCCUPIED);
            syncTenantInfo(newContract);
            request.status = RoomRequest.STATUS_APPROVED;
            dao.updateRoomRequest(request);
            post(cb, null);
        });
    }

    /** Duyệt yêu cầu chuyển phòng: kiểm tra phòng mới chưa bị thuê, thanh lý hợp đồng cũ (hoàn/mất cọc), tạo hợp đồng mới */
    public void approveTransferRequest(RoomRequest request, Contract newContract, Callback<String> cb) {
        AppDatabase.DB_EXECUTOR.execute(() -> {
            Contract targetActive = dao.getActiveContractByRoomSync(newContract.roomId);
            if (targetActive != null) {
                post(cb, "Phòng đích " + newContract.roomName + " hiện đã có người thuê!");
                return;
            }
            Contract oldContract = request.currentContractId > 0
                    ? dao.getContractByIdSync(request.currentContractId)
                    : dao.getActiveContractByTenantSync(request.tenantId);
            if (oldContract != null) {
                boolean refund = FormatUtils.isContractTermCompleted(oldContract.endDate);
                oldContract.status = Contract.STATUS_ENDED;
                oldContract.liquidationNote = refund
                        ? "Chuyển sang phòng " + newContract.roomName + " đúng hạn hợp đồng → Hoàn lại tiền cọc " + FormatUtils.money(oldContract.deposit)
                        : "Chuyển sang phòng " + newContract.roomName + " trước hạn hợp đồng (" + oldContract.endDate + ") → Mất tiền cọc " + FormatUtils.money(oldContract.deposit);
                dao.updateContract(oldContract);
                dao.updateRoomStatus(oldContract.roomId, Room.STATUS_AVAILABLE);
            }
            dao.insertContract(newContract);
            dao.updateRoomStatus(newContract.roomId, Room.STATUS_OCCUPIED);
            syncTenantInfo(newContract);
            request.status = RoomRequest.STATUS_APPROVED;
            dao.updateRoomRequest(request);
            post(cb, null);
        });
    }

    /** Duyệt yêu cầu rời phòng: thanh lý hợp đồng hiện tại theo đúng quy định hoàn/mất cọc và trả phòng về Trống */
    public void approveLeaveRequest(RoomRequest request, Callback<String> cb) {
        AppDatabase.DB_EXECUTOR.execute(() -> {
            Contract oldContract = request.currentContractId > 0
                    ? dao.getContractByIdSync(request.currentContractId)
                    : dao.getActiveContractByTenantSync(request.tenantId);
            String resultNote;
            if (oldContract != null) {
                boolean refund = FormatUtils.isContractTermCompleted(oldContract.endDate);
                resultNote = refund
                        ? "Rời phòng đúng hạn hợp đồng → Hoàn lại tiền cọc " + FormatUtils.money(oldContract.deposit)
                        : "Rời phòng trước hạn hợp đồng (" + oldContract.endDate + ") → Mất tiền cọc " + FormatUtils.money(oldContract.deposit);
                oldContract.status = Contract.STATUS_ENDED;
                oldContract.liquidationNote = resultNote;
                dao.updateContract(oldContract);
                dao.updateRoomStatus(oldContract.roomId, Room.STATUS_AVAILABLE);
            } else {
                resultNote = "Đã duyệt yêu cầu rời phòng";
            }
            request.status = RoomRequest.STATUS_APPROVED;
            dao.updateRoomRequest(request);
            post(cb, resultNote);
        });
    }

    private void syncTenantInfo(Contract contract) {
        User tenant = dao.getUserById(contract.tenantId);
        if (tenant != null) {
            if (contract.tenantName != null && !contract.tenantName.isEmpty()) {
                tenant.fullName = contract.tenantName;
            }
            if (contract.tenantPhone != null && !contract.tenantPhone.isEmpty()) {
                tenant.phone = contract.tenantPhone;
            }
            dao.updateUser(tenant);
        }
    }
}

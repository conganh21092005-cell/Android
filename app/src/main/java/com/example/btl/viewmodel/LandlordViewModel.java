package com.example.btl.viewmodel;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;

import com.example.btl.data.AppRepository;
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

/**
 * ViewModel dùng chung cho toàn bộ phân hệ Chủ trọ.
 */
public class LandlordViewModel extends AndroidViewModel {
    private final AppRepository repo;

    public LandlordViewModel(@NonNull Application application) {
        super(application);
        repo = new AppRepository(application);
    }

    public LiveData<List<Property>> getProperties() { return repo.getAllProperties(); }
    public LiveData<List<Room>> getRooms() { return repo.getAllRooms(); }
    public LiveData<List<Contract>> getContracts() { return repo.getAllContracts(); }
    public LiveData<List<Invoice>> getInvoices() { return repo.getAllInvoices(); }
    public LiveData<List<Invoice>> getUnpaidInvoices() { return repo.getUnpaidInvoices(); }
    public LiveData<List<UtilityReading>> getReadings() { return repo.getAllReadings(); }
    public LiveData<List<Issue>> getIssues() { return repo.getAllIssues(); }
    public LiveData<List<Announcement>> getAnnouncements() { return repo.getAllAnnouncements(); }
    public LiveData<List<User>> getTenants() { return repo.getAllTenants(); }

    public void saveProperty(Property p, AppRepository.Callback<Boolean> cb) { repo.saveProperty(p, cb); }
    public void saveRoom(Room r, AppRepository.Callback<Boolean> cb) { repo.saveRoom(r, cb); }
    public void deleteRoom(Room r, AppRepository.Callback<String> cb) { repo.deleteRoom(r, cb); }

    public void getAllTenantsSync(AppRepository.Callback<List<User>> cb) { repo.getAllTenantsSync(cb); }
    public void createContract(Contract c, AppRepository.Callback<String> cb) { repo.createContract(c, cb); }
    public void terminateContract(Contract c, String note, AppRepository.Callback<Boolean> cb) { repo.terminateContract(c, note, cb); }

    public void getActiveContractsSync(AppRepository.Callback<List<Contract>> cb) { repo.getActiveContractsSync(cb); }
    public void getLatestReading(int roomId, AppRepository.Callback<UtilityReading> cb) { repo.getLatestReading(roomId, cb); }

    public void createReadingAndInvoice(Contract contract, int month, int year,
                                        int eOld, int eNew, int wOld, int wNew,
                                        double extraFee, String meterPhotoPath,
                                        AppRepository.Callback<Invoice> cb) {
        repo.createReadingAndInvoice(contract, month, year, eOld, eNew, wOld, wNew, extraFee, meterPhotoPath, cb);
    }

    public void markInvoicePaid(int invoiceId, AppRepository.Callback<Boolean> cb) {
        repo.markInvoicePaid(invoiceId, cb);
    }

    public void updateIssue(Issue issue, AppRepository.Callback<Boolean> cb) {
        repo.updateIssue(issue, cb);
    }

    public void createAnnouncement(Announcement a, AppRepository.Callback<Boolean> cb) {
        repo.createAnnouncement(a, cb);
    }

    public void deleteAnnouncement(Announcement a) {
        repo.deleteAnnouncement(a);
    }

    public LiveData<List<RoomRequest>> getRoomRequests() {
        return repo.getAllRoomRequests();
    }

    public LiveData<Integer> getPendingRoomRequestCount() {
        return repo.getPendingRoomRequestCount();
    }

    public void getPendingRoomRequestsSync(AppRepository.Callback<List<RoomRequest>> cb) {
        repo.getPendingRoomRequestsSync(cb);
    }

    public void approveNewContractRequest(RoomRequest request, Contract c, AppRepository.Callback<String> cb) {
        repo.approveNewContractRequest(request, c, cb);
    }

    public void approveTransferRequest(RoomRequest request, Contract c, AppRepository.Callback<String> cb) {
        repo.approveTransferRequest(request, c, cb);
    }

    public void approveLeaveRequest(RoomRequest request, AppRepository.Callback<String> cb) {
        repo.approveLeaveRequest(request, cb);
    }

    public void rejectRoomRequest(RoomRequest request, AppRepository.Callback<Boolean> cb) {
        repo.rejectRoomRequest(request, cb);
    }
}

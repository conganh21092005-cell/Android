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

import java.util.List;

/**
 * ViewModel dùng chung cho phân hệ Khách thuê.
 */
public class TenantViewModel extends AndroidViewModel {
    private final AppRepository repo;

    public TenantViewModel(@NonNull Application application) {
        super(application);
        repo = new AppRepository(application);
    }

    public LiveData<Contract> getMyContract(int tenantId) {
        return repo.getActiveContractByTenant(tenantId);
    }

    public LiveData<List<Room>> getAllRooms() {
        return repo.getAllRooms();
    }

    public LiveData<List<Property>> getAllProperties() {
        return repo.getAllProperties();
    }

    public LiveData<List<RoomRequest>> getMyRequests(int tenantId) {
        return repo.getRoomRequestsByTenant(tenantId);
    }

    public void createRoomRequest(RoomRequest request, AppRepository.Callback<String> cb) {
        repo.createRoomRequest(request, cb);
    }

    public void getRoomById(int roomId, AppRepository.Callback<Room> cb) {
        repo.getRoomById(roomId, cb);
    }

    public void getLandlordInfo(AppRepository.Callback<User> cb) {
        repo.getFirstLandlord(cb);
    }

    public void getUserById(int userId, AppRepository.Callback<User> cb) {
        repo.getUserById(userId, cb);
    }

    public LiveData<List<Invoice>> getMyInvoices(int tenantId) {
        return repo.getInvoicesByTenant(tenantId);
    }

    public void confirmInvoicePaid(int invoiceId, AppRepository.Callback<Boolean> cb) {
        repo.markInvoicePaid(invoiceId, cb);
    }

    public LiveData<List<Issue>> getMyIssues(int tenantId) {
        return repo.getIssuesByTenant(tenantId);
    }

    public void createIssue(Issue issue, AppRepository.Callback<Boolean> cb) {
        repo.createIssue(issue, cb);
    }

    public void rateIssue(Issue issue, int stars, String comment, AppRepository.Callback<Boolean> cb) {
        issue.rating = stars;
        issue.ratingComment = comment;
        repo.updateIssue(issue, cb);
    }

    public LiveData<List<Announcement>> getAnnouncements() {
        return repo.getAllAnnouncements();
    }
}

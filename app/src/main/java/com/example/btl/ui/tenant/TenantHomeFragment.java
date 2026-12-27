package com.example.btl.ui.tenant;

import android.app.AlertDialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.example.btl.R;
import com.example.btl.data.entity.Contract;
import com.example.btl.data.entity.RoomRequest;
import com.example.btl.util.FormatUtils;
import com.example.btl.util.ImageHelper;
import com.example.btl.util.NotificationHelper;
import com.example.btl.util.PdfHelper;
import com.example.btl.util.SessionManager;
import com.example.btl.viewmodel.TenantViewModel;

/**
 * Tab 1 Khách thuê: Xem thông tin phòng đang thuê, hợp đồng, tài sản bàn giao,
 * gửi yêu cầu chuyển phòng / rời phòng (tính hoàn hoặc mất cọc) và theo dõi yêu cầu đã gửi.
 */
public class TenantHomeFragment extends Fragment {

    private TenantViewModel viewModel;
    private SessionManager session;
    private Contract activeContract;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_tenant_home, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        viewModel = new ViewModelProvider(requireActivity()).get(TenantViewModel.class);
        session = new SessionManager(requireContext());

        TextView tvGreeting = view.findViewById(R.id.tvTenantGreeting);
        TextView tvRoomTitle = view.findViewById(R.id.tvTenantRoomTitle);
        TextView tvRent = view.findViewById(R.id.tvTenantRent);
        TextView tvBody = view.findViewById(R.id.tvTenantContractBody);
        View layoutRoomPhoto = view.findViewById(R.id.layoutTenantRoomPhoto);
        ImageView imgRoomPhoto = view.findViewById(R.id.imgTenantRoomPhoto);
        TextView tvLandlord = view.findViewById(R.id.tvLandlordContact);
        Button btnBrowseRooms = view.findViewById(R.id.btnTenantBrowseRooms);
        Button btnExport = view.findViewById(R.id.btnTenantExportContract);
        View layoutContractActions = view.findViewById(R.id.layoutContractActions);
        Button btnTransfer = view.findViewById(R.id.btnTenantRequestTransfer);
        Button btnLeave = view.findViewById(R.id.btnTenantRequestLeave);
        View cardMyRequests = view.findViewById(R.id.cardMyRequests);
        TextView tvMyRequestsBody = view.findViewById(R.id.tvMyRequestsBody);

        String phone = session.getPhone();
        tvGreeting.setText(phone != null && !phone.isEmpty()
                ? "Xin chào, " + session.getFullName() + " (" + phone + ")"
                : "Xin chào, " + session.getFullName());

        viewModel.getUserById(session.getUserId(), freshUser -> {
            if (!isAdded() || freshUser == null) return;
            session.saveUser(freshUser);
            String p = freshUser.phone != null ? freshUser.phone : "";
            tvGreeting.setText(!p.isEmpty()
                    ? "Xin chào, " + freshUser.fullName + " (" + p + ")"
                    : "Xin chào, " + freshUser.fullName);
        });

        viewModel.getMyContract(session.getUserId()).observe(getViewLifecycleOwner(), contract -> {
            activeContract = contract;
            if (contract == null) {
                tvRoomTitle.setText("Bạn chưa có hợp đồng thuê phòng");
                tvRent.setText("Hãy xem danh sách phòng và gửi yêu cầu tạo hợp đồng với chủ trọ.");
                tvBody.setText("Chưa có thông tin hợp đồng. Bạn có thể xem tất cả phòng trọ và chọn phòng trống để gửi yêu cầu thuê.");
                layoutRoomPhoto.setVisibility(View.GONE);
                btnBrowseRooms.setVisibility(View.VISIBLE);
                btnExport.setVisibility(View.GONE);
                layoutContractActions.setVisibility(View.GONE);
                return;
            }
            btnBrowseRooms.setVisibility(View.GONE);
            btnExport.setVisibility(View.VISIBLE);
            btnExport.setEnabled(true);
            layoutContractActions.setVisibility(View.VISIBLE);
            tvRoomTitle.setText("Phòng " + contract.roomName);
            tvRent.setText("Giá thuê: " + FormatUtils.money(contract.rentPrice) + "/tháng");

            viewModel.getRoomById(contract.roomId, room -> {
                if (!isAdded()) return;
                String assets = (room != null && room.assetsList != null) ? room.assetsList : "Chưa cập nhật";
                String floor = room != null ? "Tầng " + room.floor : "";
                String info = "Khu vực: " + contract.roomName + " (" + floor + ")"
                        + "\nThời hạn hợp đồng: " + contract.startDate + " → " + contract.endDate
                        + "\nTiền đặt cọc: " + FormatUtils.money(contract.deposit)
                        + "\nPhí dịch vụ: " + FormatUtils.money(contract.serviceFee) + "/tháng"
                        + "\nNgười ở ghép: " + (contract.roommates == null || contract.roommates.isEmpty() ? "Ở một mình" : contract.roommates)
                        + "\nBiển số xe: " + (contract.licensePlate == null || contract.licensePlate.isEmpty() ? "Không" : contract.licensePlate)
                        + "\n\nTài sản bàn giao:\n" + assets;
                tvBody.setText(info);

                if (room != null && ImageHelper.hasImage(requireContext(), room.assetImagePath)) {
                    layoutRoomPhoto.setVisibility(View.VISIBLE);
                    ImageHelper.loadInto(requireContext(), room.assetImagePath, imgRoomPhoto, R.drawable.bg_room_placeholder);
                    imgRoomPhoto.setOnClickListener(v ->
                            ImageHelper.showZoomDialog(requireContext(), "Ảnh phòng " + contract.roomName, room.assetImagePath));
                } else {
                    layoutRoomPhoto.setVisibility(View.GONE);
                }
            });
        });

        viewModel.getMyRequests(session.getUserId()).observe(getViewLifecycleOwner(), requests -> {
            if (requests == null || requests.isEmpty()) {
                cardMyRequests.setVisibility(View.GONE);
                return;
            }
            cardMyRequests.setVisibility(View.VISIBLE);
            StringBuilder sb = new StringBuilder();
            int limit = Math.min(requests.size(), 5);
            for (int i = 0; i < limit; i++) {
                RoomRequest r = requests.get(i);
                if (i > 0) sb.append("\n\n");
                sb.append("• ");
                if (RoomRequest.TYPE_NEW_CONTRACT.equals(r.type)) {
                    sb.append("Thuê phòng ").append(r.targetRoomName);
                } else if (RoomRequest.TYPE_TRANSFER.equals(r.type)) {
                    sb.append("Chuyển phòng ").append(r.currentRoomName).append(" → ").append(r.targetRoomName);
                } else {
                    sb.append("Rời phòng ").append(r.currentRoomName);
                }
                sb.append(" — ").append(statusLabel(r.status));
                if (!RoomRequest.TYPE_NEW_CONTRACT.equals(r.type)) {
                    sb.append("\n   ").append(r.depositRefundable
                            ? "Đúng hạn HĐ → Hoàn cọc " + FormatUtils.money(r.depositAmount)
                            : "Trước hạn HĐ → Mất cọc " + FormatUtils.money(r.depositAmount));
                }
            }
            tvMyRequestsBody.setText(sb.toString());
        });

        viewModel.getLandlordInfo(landlord -> {
            if (!isAdded() || landlord == null) return;
            tvLandlord.setText("Chủ trọ: " + landlord.fullName
                    + "\nSố điện thoại: " + landlord.phone
                    + "\nNgân hàng nhận tiền: " + landlord.bankId + " - STK: " + landlord.bankAccount
                    + "\nChủ tài khoản: " + landlord.bankAccountName);
        });

        btnBrowseRooms.setOnClickListener(v -> {
            if (getActivity() instanceof TenantMainActivity) {
                ((TenantMainActivity) getActivity()).openRoomsTab();
            }
        });

        btnTransfer.setOnClickListener(v -> {
            if (getActivity() instanceof TenantMainActivity) {
                Toast.makeText(getContext(), "Chọn phòng Trống bạn muốn chuyển sang!", Toast.LENGTH_SHORT).show();
                ((TenantMainActivity) getActivity()).openRoomsTab();
            }
        });

        btnLeave.setOnClickListener(v -> showLeaveRoomDialog());

        btnExport.setOnClickListener(v -> {
            if (activeContract != null) {
                PdfHelper.exportAndOpenContractPdf(requireContext(), activeContract);
            } else {
                Toast.makeText(getContext(), "Chưa có hợp đồng để xuất PDF", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void showLeaveRoomDialog() {
        if (activeContract == null) return;
        boolean refundable = FormatUtils.isContractTermCompleted(activeContract.endDate);
        long daysLeft = FormatUtils.daysUntil(activeContract.endDate);

        View view = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_room_request_note, null);
        TextView tvBanner = view.findViewById(R.id.tvRequestDepositBanner);
        EditText edtNote = view.findViewById(R.id.edtRequestNote);

        tvBanner.setVisibility(View.VISIBLE);
        if (refundable) {
            tvBanner.setBackgroundColor(ContextCompat.getColor(requireContext(), R.color.status_available_bg));
            tvBanner.setTextColor(ContextCompat.getColor(requireContext(), R.color.status_available));
            tvBanner.setText("✓ Đúng thời hạn hợp đồng (hết hạn " + activeContract.endDate
                    + ") → Bạn ĐƯỢC HOÀN LẠI TIỀN CỌC: " + FormatUtils.money(activeContract.deposit));
        } else {
            tvBanner.setBackgroundColor(ContextCompat.getColor(requireContext(), R.color.status_maintenance_bg));
            tvBanner.setTextColor(ContextCompat.getColor(requireContext(), R.color.status_maintenance));
            tvBanner.setText("⚠ Chưa đúng hạn hợp đồng (hết hạn " + activeContract.endDate
                    + ", còn " + daysLeft + " ngày) → Bạn sẽ MẤT TIỀN CỌC: " + FormatUtils.money(activeContract.deposit));
        }

        new AlertDialog.Builder(requireContext())
                .setTitle("Yêu cầu rời phòng " + activeContract.roomName)
                .setMessage("Gửi yêu cầu trả phòng hiện tại tới chủ trọ để làm thủ tục thanh lý hợp đồng.")
                .setView(view)
                .setPositiveButton("Gửi yêu cầu rời phòng", (d, w) -> {
                    String note = edtNote.getText().toString().trim();
                    RoomRequest req = new RoomRequest(
                            RoomRequest.TYPE_LEAVE,
                            session.getUserId(),
                            session.getFullName(),
                            session.getEmail(),
                            activeContract.id,
                            activeContract.roomId,
                            activeContract.roomName,
                            0, "",
                            note,
                            refundable,
                            activeContract.deposit,
                            RoomRequest.STATUS_PENDING,
                            System.currentTimeMillis()
                    );
                    viewModel.createRoomRequest(req, err -> {
                        if (!isAdded()) return;
                        if (err != null) {
                            Toast.makeText(getContext(), err, Toast.LENGTH_LONG).show();
                        } else {
                            Toast.makeText(getContext(), "Đã gửi yêu cầu rời phòng " + activeContract.roomName + " tới chủ trọ!", Toast.LENGTH_LONG).show();
                            NotificationHelper.send(requireContext(),
                                    "Yêu cầu rời phòng " + activeContract.roomName,
                                    "Khách " + session.getFullName() + " yêu cầu rời phòng ("
                                            + (refundable ? "đúng hạn - hoàn cọc" : "trước hạn - mất cọc") + ")");
                        }
                    });
                })
                .setNegativeButton("Hủy", null)
                .show();
    }

    private String statusLabel(String status) {
        if (RoomRequest.STATUS_APPROVED.equals(status)) return "Đã duyệt ✓";
        if (RoomRequest.STATUS_REJECTED.equals(status)) return "Đã từ chối ✗";
        return "Chờ chủ trọ duyệt ⏳";
    }
}

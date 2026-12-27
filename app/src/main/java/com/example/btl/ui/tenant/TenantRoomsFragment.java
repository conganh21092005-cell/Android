package com.example.btl.ui.tenant;

import android.app.AlertDialog;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.btl.R;
import com.example.btl.data.entity.Contract;
import com.example.btl.data.entity.Property;
import com.example.btl.data.entity.Room;
import com.example.btl.data.entity.RoomRequest;
import com.example.btl.ui.common.adapter.RoomAdapter;
import com.example.btl.util.FormatUtils;
import com.example.btl.util.ImageHelper;
import com.example.btl.util.NotificationHelper;
import com.example.btl.util.SessionManager;
import com.example.btl.viewmodel.TenantViewModel;
import com.google.android.material.chip.ChipGroup;

import java.util.ArrayList;
import java.util.List;

/**
 * Tab Xem phòng của Khách thuê:
 * - Khách mới tạo xem được tất cả phòng, chọn phòng trống để gửi yêu cầu tạo hợp đồng tới chủ trọ.
 * - Khách đang thuê vẫn xem được tất cả phòng, gửi yêu cầu chuyển sang phòng trống khác hoặc rời phòng hiện tại.
 */
public class TenantRoomsFragment extends Fragment {

    private TenantViewModel viewModel;
    private SessionManager session;
    private RoomAdapter adapter;

    private final List<Property> allProperties = new ArrayList<>();
    private final List<Room> allRooms = new ArrayList<>();
    private Contract activeContract;

    private int selectedPropertyId = -1;
    private String selectedStatus = "ALL";
    private String searchQuery = "";
    private TextView tvGuide;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_tenant_rooms, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        viewModel = new ViewModelProvider(requireActivity()).get(TenantViewModel.class);
        session = new SessionManager(requireContext());

        tvGuide = view.findViewById(R.id.tvTenantRoomsGuide);
        Spinner spnProperty = view.findViewById(R.id.spnTenantProperty);
        EditText edtSearch = view.findViewById(R.id.edtTenantSearchRoom);
        ChipGroup chipGroup = view.findViewById(R.id.chipGroupTenantStatus);
        RecyclerView rvRooms = view.findViewById(R.id.rvTenantRooms);

        adapter = new RoomAdapter(this::showRoomDetailDialog);
        rvRooms.setLayoutManager(new GridLayoutManager(requireContext(), 2));
        rvRooms.setAdapter(adapter);

        viewModel.getMyContract(session.getUserId()).observe(getViewLifecycleOwner(), contract -> {
            activeContract = contract;
            if (contract == null) {
                tvGuide.setText("Bạn chưa thuê phòng. Hãy chọn phòng Trống để gửi yêu cầu tạo hợp đồng với chủ trọ!");
            } else {
                tvGuide.setText("Bạn đang thuê phòng " + contract.roomName
                        + " (hết hạn " + contract.endDate + "). Chọn phòng Trống để yêu cầu chuyển phòng hoặc chọn phòng "
                        + contract.roomName + " để yêu cầu rời phòng.");
            }
        });

        viewModel.getAllProperties().observe(getViewLifecycleOwner(), props -> {
            allProperties.clear();
            if (props != null) allProperties.addAll(props);
            List<String> names = new ArrayList<>();
            names.add("Tất cả khu trọ (" + allProperties.size() + ")");
            for (Property p : allProperties) names.add(p.name);
            spnProperty.setAdapter(new ArrayAdapter<>(requireContext(),
                    android.R.layout.simple_spinner_dropdown_item, names));
        });

        spnProperty.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View v, int pos, long id) {
                selectedPropertyId = (pos == 0) ? -1 : allProperties.get(pos - 1).id;
                applyFilter();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });

        edtSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                searchQuery = s.toString().trim().toLowerCase();
                applyFilter();
            }
            @Override public void afterTextChanged(Editable s) {}
        });

        chipGroup.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) return;
            int id = checkedIds.get(0);
            if (id == R.id.chipTenantAvailable) selectedStatus = Room.STATUS_AVAILABLE;
            else if (id == R.id.chipTenantDeposited) selectedStatus = Room.STATUS_DEPOSITED;
            else if (id == R.id.chipTenantOccupied) selectedStatus = Room.STATUS_OCCUPIED;
            else if (id == R.id.chipTenantMaintenance) selectedStatus = Room.STATUS_MAINTENANCE;
            else selectedStatus = "ALL";
            applyFilter();
        });

        viewModel.getAllRooms().observe(getViewLifecycleOwner(), rooms -> {
            allRooms.clear();
            if (rooms != null) allRooms.addAll(rooms);
            applyFilter();
        });
    }

    private void applyFilter() {
        List<Room> filtered = new ArrayList<>();
        for (Room r : allRooms) {
            if (selectedPropertyId != -1 && r.propertyId != selectedPropertyId) continue;
            if (!"ALL".equals(selectedStatus) && !selectedStatus.equals(r.status)) continue;
            if (!searchQuery.isEmpty()) {
                String hay = (r.roomName + " tầng " + r.floor + " " + (r.assetsList == null ? "" : r.assetsList)).toLowerCase();
                if (!hay.contains(searchQuery)) continue;
            }
            filtered.add(r);
        }
        adapter.submitList(filtered);
    }

    private Property findProperty(int propertyId) {
        for (Property p : allProperties) {
            if (p.id == propertyId) return p;
        }
        return null;
    }

    private void showRoomDetailDialog(Room room) {
        Property prop = findProperty(room.propertyId);
        StringBuilder msg = new StringBuilder();
        if (prop != null) {
            msg.append("Khu trọ: ").append(prop.name);
            if (prop.address != null && !prop.address.isEmpty()) {
                msg.append("\nĐịa chỉ: ").append(prop.address);
            }
        }
        msg.append("\nTầng: ").append(room.floor)
                .append("\nTrạng thái: ").append(FormatUtils.roomStatusLabel(room.status))
                .append("\nGiá thuê: ").append(FormatUtils.money(room.price)).append("/tháng");
        if (prop != null) {
            msg.append("\nGiá điện: ").append(FormatUtils.money(prop.electricPrice)).append("/kWh")
                    .append("\nGiá nước: ").append(FormatUtils.money(prop.waterPrice)).append("/m³")
                    .append("\nPhí dịch vụ: ").append(FormatUtils.money(prop.servicePrice)).append("/tháng");
        }
        msg.append("\n\nTài sản & tiện nghi:\n")
                .append(room.assetsList == null || room.assetsList.isEmpty() ? "Chưa cập nhật" : room.assetsList);

        View dialogView = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_room_detail_photo, null);
        View layoutPhoto = dialogView.findViewById(R.id.layoutDetailPhotoContainer);
        ImageView imgPhoto = dialogView.findViewById(R.id.imgDetailRoomPhoto);
        TextView tvBody = dialogView.findViewById(R.id.tvDetailInfoBody);

        if (ImageHelper.hasImage(requireContext(), room.assetImagePath)) {
            layoutPhoto.setVisibility(View.VISIBLE);
            ImageHelper.loadInto(requireContext(), room.assetImagePath, imgPhoto, R.drawable.bg_room_placeholder);
            imgPhoto.setOnClickListener(v ->
                    ImageHelper.showZoomDialog(requireContext(), "Ảnh phòng " + room.roomName, room.assetImagePath));
        } else {
            layoutPhoto.setVisibility(View.GONE);
        }

        AlertDialog.Builder builder = new AlertDialog.Builder(requireContext())
                .setTitle("Thông tin phòng " + room.roomName)
                .setView(dialogView)
                .setNegativeButton("Đóng", null);

        if (activeContract == null) {
            // Khách mới / chưa thuê phòng
            if (Room.STATUS_AVAILABLE.equals(room.status) || Room.STATUS_DEPOSITED.equals(room.status)) {
                builder.setPositiveButton("Yêu cầu tạo hợp đồng", (d, w) -> showNewContractRequestDialog(room));
            } else {
                msg.append("\n\n(Phòng hiện không trống, vui lòng chọn phòng Trống khác để gửi yêu cầu tạo hợp đồng.)");
            }
        } else {
            // Khách đã có hợp đồng thuê phòng
            if (room.id == activeContract.roomId) {
                msg.append("\n\n★ Đây là phòng bạn đang thuê (hạn HĐ: ")
                        .append(activeContract.endDate).append(").");
                builder.setPositiveButton("Yêu cầu rời phòng hiện tại", (d, w) -> showLeaveOrTransferDialog(null));
            } else if (Room.STATUS_AVAILABLE.equals(room.status)) {
                builder.setPositiveButton("Yêu cầu chuyển sang phòng này", (d, w) -> showLeaveOrTransferDialog(room));
            } else {
                msg.append("\n\n(Phòng hiện không trống để chuyển sang.)");
            }
        }

        tvBody.setText(msg.toString().trim());
        builder.show();
    }

    private void showNewContractRequestDialog(Room room) {
        View view = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_room_request_note, null);
        EditText edtNote = view.findViewById(R.id.edtRequestNote);

        new AlertDialog.Builder(requireContext())
                .setTitle("Yêu cầu tạo hợp đồng - " + room.roomName)
                .setMessage("Gửi yêu cầu thuê phòng " + room.roomName + " (" + FormatUtils.money(room.price)
                        + "/tháng) tới chủ trọ. Chủ trọ sẽ nhận thông báo và lập hợp đồng cho bạn.")
                .setView(view)
                .setPositiveButton("Gửi yêu cầu", (d, w) -> {
                    String note = edtNote.getText().toString().trim();
                    RoomRequest req = new RoomRequest(
                            RoomRequest.TYPE_NEW_CONTRACT,
                            session.getUserId(),
                            session.getFullName(),
                            session.getEmail(),
                            0, 0, "",
                            room.id, room.roomName,
                            note,
                            false, 0,
                            RoomRequest.STATUS_PENDING,
                            System.currentTimeMillis()
                    );
                    viewModel.createRoomRequest(req, err -> {
                        if (!isAdded()) return;
                        if (err != null) {
                            Toast.makeText(getContext(), err, Toast.LENGTH_LONG).show();
                        } else {
                            Toast.makeText(getContext(), "Đã gửi yêu cầu tạo hợp đồng phòng " + room.roomName + " tới chủ trọ!", Toast.LENGTH_LONG).show();
                            NotificationHelper.send(requireContext(),
                                    "Yêu cầu tạo hợp đồng mới",
                                    "Khách " + session.getFullName() + " yêu cầu thuê phòng " + room.roomName);
                        }
                    });
                })
                .setNegativeButton("Hủy", null)
                .show();
    }

    /** targetRoom == null -> Rời phòng hiện tại; targetRoom != null -> Chuyển sang phòng mới */
    private void showLeaveOrTransferDialog(@Nullable Room targetRoom) {
        if (activeContract == null) return;
        boolean isTransfer = (targetRoom != null);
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

        String title = isTransfer
                ? "Yêu cầu chuyển sang phòng " + targetRoom.roomName
                : "Yêu cầu rời phòng " + activeContract.roomName;
        String message = isTransfer
                ? "Chuyển từ phòng " + activeContract.roomName + " sang phòng " + targetRoom.roomName
                + " (" + FormatUtils.money(targetRoom.price) + "/tháng)."
                : "Bạn xác nhận gửi yêu cầu rời/trả phòng " + activeContract.roomName + " tới chủ trọ?";

        new AlertDialog.Builder(requireContext())
                .setTitle(title)
                .setMessage(message)
                .setView(view)
                .setPositiveButton("Gửi yêu cầu", (d, w) -> {
                    String note = edtNote.getText().toString().trim();
                    RoomRequest req = new RoomRequest(
                            isTransfer ? RoomRequest.TYPE_TRANSFER : RoomRequest.TYPE_LEAVE,
                            session.getUserId(),
                            session.getFullName(),
                            session.getEmail(),
                            activeContract.id,
                            activeContract.roomId,
                            activeContract.roomName,
                            isTransfer ? targetRoom.id : 0,
                            isTransfer ? targetRoom.roomName : "",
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
                            String notifTitle = isTransfer ? "Yêu cầu chuyển phòng" : "Yêu cầu rời phòng";
                            String notifBody = isTransfer
                                    ? "Khách " + session.getFullName() + " yêu cầu chuyển từ " + activeContract.roomName + " sang " + targetRoom.roomName
                                    : "Khách " + session.getFullName() + " yêu cầu rời phòng " + activeContract.roomName;
                            Toast.makeText(getContext(), "Đã gửi " + notifTitle.toLowerCase() + " tới chủ trọ!", Toast.LENGTH_LONG).show();
                            NotificationHelper.send(requireContext(), notifTitle, notifBody);
                        }
                    });
                })
                .setNegativeButton("Hủy", null)
                .show();
    }
}

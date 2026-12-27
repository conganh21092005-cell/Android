package com.example.btl.ui.landlord;

import android.app.AlertDialog;
import android.graphics.Bitmap;
import android.os.Bundle;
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

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.btl.R;
import com.example.btl.data.entity.Contract;
import com.example.btl.data.entity.Room;
import com.example.btl.data.entity.RoomRequest;
import com.example.btl.data.entity.User;
import com.example.btl.ui.common.SignatureView;
import com.example.btl.ui.common.adapter.ContractAdapter;
import com.example.btl.ui.common.adapter.RoomRequestAdapter;
import com.example.btl.util.FormatUtils;
import com.example.btl.util.ImageHelper;
import com.example.btl.util.NotificationHelper;
import com.example.btl.util.PdfHelper;
import com.example.btl.util.ValidationUtils;
import com.example.btl.viewmodel.LandlordViewModel;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.tabs.TabLayout;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

/**
 * Tab 2 Chủ trọ: Quản lý Hợp đồng điện tử, duyệt yêu cầu tạo hợp đồng / chuyển phòng / rời phòng từ khách,
 * Chụp CCCD 2 mặt, Ký tay trực tiếp, Xuất PDF & Thanh lý.
 */
public class ContractsFragment extends Fragment {

    private LandlordViewModel viewModel;
    private ContractAdapter contractAdapter;
    private RoomRequestAdapter requestAdapter;
    private RecyclerView rvList;
    private TextView tvEmpty;
    private FloatingActionButton fabAdd;

    private final List<Room> allRooms = new ArrayList<>();
    private final List<User> allTenants = new ArrayList<>();
    private final List<Contract> allContracts = new ArrayList<>();
    private final List<RoomRequest> allRequests = new ArrayList<>();
    private int currentTab = 0;

    private String cccdFrontPath = "";
    private String cccdBackPath = "";
    private boolean capturingFront = true;
    private TextView activeCccdStatusTv;
    private View activeCccdPreviewRow;
    private View activeCccdFrontCard;
    private View activeCccdBackCard;
    private ImageView activeCccdFrontImg;
    private ImageView activeCccdBackImg;

    private final ActivityResultLauncher<Void> cccdCameraLauncher = registerForActivityResult(
            new ActivityResultContracts.TakePicturePreview(),
            bitmap -> {
                if (bitmap != null && getContext() != null) {
                    String path = ImageHelper.saveBitmap(getContext(), bitmap, capturingFront ? "cccd_front" : "cccd_back");
                    if (!path.isEmpty()) {
                        if (capturingFront) cccdFrontPath = path;
                        else cccdBackPath = path;
                        refreshCccdPreview();
                    }
                }
            }
    );

    private final ActivityResultLauncher<String> cccdGalleryLauncher = registerForActivityResult(
            new ActivityResultContracts.GetContent(),
            uri -> {
                if (uri != null && getContext() != null) {
                    String path = ImageHelper.copyFromUri(getContext(), uri, capturingFront ? "cccd_front" : "cccd_back");
                    if (!path.isEmpty()) {
                        if (capturingFront) cccdFrontPath = path;
                        else cccdBackPath = path;
                        refreshCccdPreview();
                    } else {
                        Toast.makeText(getContext(), "Không thể đọc ảnh đã chọn!", Toast.LENGTH_SHORT).show();
                    }
                }
            }
    );

    private void refreshCccdPreview() {
        if (getContext() == null) return;
        boolean hasFront = ImageHelper.hasImage(getContext(), cccdFrontPath);
        boolean hasBack = ImageHelper.hasImage(getContext(), cccdBackPath);

        if (activeCccdStatusTv != null) {
            if (!hasFront && !hasBack) {
                activeCccdStatusTv.setText("CCCD: Chưa chọn ảnh");
            } else {
                activeCccdStatusTv.setText("CCCD: Mặt trước " + (hasFront ? "✓" : "✗")
                        + " | Mặt sau " + (hasBack ? "✓" : "✗") + " (chạm ảnh để phóng to)");
            }
        }
        if (activeCccdPreviewRow != null) {
            activeCccdPreviewRow.setVisibility((hasFront || hasBack) ? View.VISIBLE : View.GONE);
        }
        if (activeCccdFrontCard != null && activeCccdFrontImg != null) {
            if (hasFront) {
                activeCccdFrontCard.setVisibility(View.VISIBLE);
                ImageHelper.loadInto(getContext(), cccdFrontPath, activeCccdFrontImg, R.drawable.bg_room_placeholder);
                activeCccdFrontImg.setOnClickListener(v ->
                        ImageHelper.showZoomDialog(requireContext(), "CCCD mặt trước", cccdFrontPath));
            } else {
                activeCccdFrontCard.setVisibility(View.GONE);
                activeCccdFrontImg.setImageDrawable(null);
                activeCccdFrontImg.setOnClickListener(null);
            }
        }
        if (activeCccdBackCard != null && activeCccdBackImg != null) {
            if (hasBack) {
                activeCccdBackCard.setVisibility(View.VISIBLE);
                ImageHelper.loadInto(getContext(), cccdBackPath, activeCccdBackImg, R.drawable.bg_room_placeholder);
                activeCccdBackImg.setOnClickListener(v ->
                        ImageHelper.showZoomDialog(requireContext(), "CCCD mặt sau", cccdBackPath));
            } else {
                activeCccdBackCard.setVisibility(View.GONE);
                activeCccdBackImg.setImageDrawable(null);
                activeCccdBackImg.setOnClickListener(null);
            }
        }
    }

    private void showCccdSourceDialog(boolean isFront) {
        capturingFront = isFront;
        String currentPath = isFront ? cccdFrontPath : cccdBackPath;
        boolean hasCurrent = getContext() != null && ImageHelper.hasImage(getContext(), currentPath);
        String title = isFront ? "Ảnh CCCD mặt trước" : "Ảnh CCCD mặt sau";

        String[] options = hasCurrent
                ? new String[]{"Chọn ảnh từ thư viện", "Chụp ảnh bằng Camera", "Xóa ảnh này"}
                : new String[]{"Chọn ảnh từ thư viện", "Chụp ảnh bằng Camera"};

        new AlertDialog.Builder(requireContext())
                .setTitle(title)
                .setItems(options, (d, which) -> {
                    if (which == 0) {
                        cccdGalleryLauncher.launch("image/*");
                    } else if (which == 1) {
                        cccdCameraLauncher.launch(null);
                    } else if (which == 2) {
                        if (isFront) cccdFrontPath = "";
                        else cccdBackPath = "";
                        refreshCccdPreview();
                    }
                })
                .setNegativeButton("Hủy", null)
                .show();
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_contracts, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        viewModel = new ViewModelProvider(requireActivity()).get(LandlordViewModel.class);

        TabLayout tabLayout = view.findViewById(R.id.tabContracts);
        rvList = view.findViewById(R.id.rvList);
        tvEmpty = view.findViewById(R.id.tvEmptyHint);
        fabAdd = view.findViewById(R.id.fabAdd);

        contractAdapter = new ContractAdapter(new ContractAdapter.ContractActions() {
            @Override
            public void onExportPdf(Contract contract) {
                PdfHelper.exportAndOpenContractPdf(requireContext(), contract);
            }

            @Override
            public void onTerminate(Contract contract) {
                showTerminateDialog(contract);
            }

            @Override
            public void onDetail(Contract contract) {
                showDetailDialog(contract);
            }
        });

        requestAdapter = new RoomRequestAdapter(new RoomRequestAdapter.RequestActions() {
            @Override
            public void onApprove(RoomRequest request) {
                handleApproveRequest(request);
            }

            @Override
            public void onReject(RoomRequest request) {
                handleRejectRequest(request);
            }
        });

        rvList.setLayoutManager(new LinearLayoutManager(requireContext()));
        rvList.setAdapter(contractAdapter);

        tabLayout.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                currentTab = tab.getPosition();
                updateTabUi();
            }

            @Override public void onTabUnselected(TabLayout.Tab tab) {}
            @Override public void onTabReselected(TabLayout.Tab tab) {}
        });

        fabAdd.setOnClickListener(v -> showCreateContractDialog(null));

        viewModel.getRooms().observe(getViewLifecycleOwner(), list -> {
            allRooms.clear();
            if (list != null) allRooms.addAll(list);
        });
        viewModel.getTenants().observe(getViewLifecycleOwner(), list -> {
            allTenants.clear();
            if (list != null) allTenants.addAll(list);
        });
        viewModel.getContracts().observe(getViewLifecycleOwner(), list -> {
            allContracts.clear();
            if (list != null) allContracts.addAll(list);
            contractAdapter.submitList(allContracts);
            if (currentTab == 0) updateEmptyState();
        });
        viewModel.getRoomRequests().observe(getViewLifecycleOwner(), list -> {
            allRequests.clear();
            if (list != null) allRequests.addAll(list);
            requestAdapter.submitList(allRequests);

            int pending = 0;
            for (RoomRequest r : allRequests) {
                if (RoomRequest.STATUS_PENDING.equals(r.status)) pending++;
            }
            TabLayout.Tab reqTab = tabLayout.getTabAt(1);
            if (reqTab != null) {
                reqTab.setText(pending > 0 ? "Yêu cầu từ khách (" + pending + ")" : "Yêu cầu từ khách");
            }
            if (currentTab == 1) updateEmptyState();
        });
    }

    private void updateTabUi() {
        if (currentTab == 0) {
            rvList.setAdapter(contractAdapter);
            fabAdd.setVisibility(View.VISIBLE);
        } else {
            rvList.setAdapter(requestAdapter);
            fabAdd.setVisibility(View.GONE);
        }
        updateEmptyState();
    }

    private void updateEmptyState() {
        if (currentTab == 0) {
            tvEmpty.setText("Chưa có hợp đồng nào. Nhấn + để lập hợp đồng mới.");
            tvEmpty.setVisibility(allContracts.isEmpty() ? View.VISIBLE : View.GONE);
        } else {
            tvEmpty.setText("Chưa có yêu cầu thuê / chuyển / rời phòng nào từ khách.");
            tvEmpty.setVisibility(allRequests.isEmpty() ? View.VISIBLE : View.GONE);
        }
    }

    private void handleApproveRequest(RoomRequest req) {
        if (RoomRequest.TYPE_NEW_CONTRACT.equals(req.type)) {
            showCreateContractDialog(req);
        } else if (RoomRequest.TYPE_TRANSFER.equals(req.type)) {
            String depositMsg = req.depositRefundable
                    ? "Đúng hạn hợp đồng → Hoàn lại cọc cũ: " + FormatUtils.money(req.depositAmount)
                    : "Chưa đúng hạn hợp đồng → Mất cọc cũ: " + FormatUtils.money(req.depositAmount);
            new AlertDialog.Builder(requireContext())
                    .setTitle("Duyệt chuyển phòng " + req.currentRoomName + " → " + req.targetRoomName)
                    .setMessage("Khách: " + req.tenantName
                            + "\n" + depositMsg
                            + "\n\nTiếp tục lập hợp đồng cho phòng mới " + req.targetRoomName
                            + " (hợp đồng phòng " + req.currentRoomName + " sẽ tự động thanh lý và trả về Trống).")
                    .setPositiveButton("Lập hợp đồng mới", (d, w) -> showCreateContractDialog(req))
                    .setNegativeButton("Hủy", null)
                    .show();
        } else {
            // TYPE_LEAVE
            String depositMsg = req.depositRefundable
                    ? "✓ Đúng hạn hợp đồng → Hoàn lại đủ tiền cọc: " + FormatUtils.money(req.depositAmount)
                    : "⚠ Trước hạn hợp đồng → Khách MẤT tiền cọc: " + FormatUtils.money(req.depositAmount);
            new AlertDialog.Builder(requireContext())
                    .setTitle("Duyệt rời phòng " + req.currentRoomName)
                    .setMessage("Khách: " + req.tenantName
                            + "\n" + depositMsg
                            + "\n\nXác nhận thanh lý hợp đồng và chuyển phòng " + req.currentRoomName + " về Trống?")
                    .setPositiveButton("Xác nhận duyệt", (d, w) ->
                            viewModel.approveLeaveRequest(req, resultNote -> {
                                if (!isAdded()) return;
                                Toast.makeText(getContext(), resultNote, Toast.LENGTH_LONG).show();
                                NotificationHelper.send(requireContext(),
                                        "Đã duyệt rời phòng " + req.currentRoomName,
                                        resultNote);
                            }))
                    .setNegativeButton("Hủy", null)
                    .show();
        }
    }

    private void handleRejectRequest(RoomRequest req) {
        new AlertDialog.Builder(requireContext())
                .setTitle("Từ chối yêu cầu")
                .setMessage("Bạn chắc chắn muốn từ chối yêu cầu của khách " + req.tenantName + "?")
                .setPositiveButton("Từ chối", (d, w) ->
                        viewModel.rejectRoomRequest(req, ok -> {
                            if (!isAdded()) return;
                            Toast.makeText(getContext(), "Đã từ chối yêu cầu", Toast.LENGTH_SHORT).show();
                        }))
                .setNegativeButton("Hủy", null)
                .show();
    }

    private void showCreateContractDialog(@Nullable RoomRequest pendingRequest) {
        List<Room> availableRooms = new ArrayList<>();
        for (Room r : allRooms) {
            if (Room.STATUS_AVAILABLE.equals(r.status) || Room.STATUS_DEPOSITED.equals(r.status)) {
                availableRooms.add(r);
            }
        }
        if (availableRooms.isEmpty()) {
            Toast.makeText(getContext(), "Hiện không có phòng Trống hoặc Đã cọc để lập hợp đồng!", Toast.LENGTH_LONG).show();
            return;
        }
        if (allTenants.isEmpty()) {
            Toast.makeText(getContext(), "Chưa có tài khoản Khách thuê nào!", Toast.LENGTH_SHORT).show();
            return;
        }

        cccdFrontPath = "";
        cccdBackPath = "";

        View view = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_contract, null);
        Spinner spnRoom = view.findViewById(R.id.spnContractRoom);
        Spinner spnTenant = view.findViewById(R.id.spnContractTenant);
        EditText edtTenantName = view.findViewById(R.id.edtContractTenantName);
        EditText edtTenantPhone = view.findViewById(R.id.edtContractTenantPhone);
        EditText edtRoommates = view.findViewById(R.id.edtRoommates);
        EditText edtPlate = view.findViewById(R.id.edtLicensePlate);
        EditText edtStart = view.findViewById(R.id.edtStartDate);
        EditText edtEnd = view.findViewById(R.id.edtEndDate);
        EditText edtRent = view.findViewById(R.id.edtRentPrice);
        EditText edtDeposit = view.findViewById(R.id.edtDeposit);
        EditText edtService = view.findViewById(R.id.edtServiceFee);
        SignatureView signatureView = view.findViewById(R.id.signatureView);
        activeCccdStatusTv = view.findViewById(R.id.tvCccdStatus);
        activeCccdPreviewRow = view.findViewById(R.id.layoutCccdPreviewRow);
        activeCccdFrontCard = view.findViewById(R.id.cardCccdFrontPreview);
        activeCccdBackCard = view.findViewById(R.id.cardCccdBackPreview);
        activeCccdFrontImg = view.findViewById(R.id.imgCccdFrontPreview);
        activeCccdBackImg = view.findViewById(R.id.imgCccdBackPreview);
        refreshCccdPreview();

        List<String> roomNames = new ArrayList<>();
        int preselectRoomIdx = 0;
        boolean targetRoomAvailable = false;
        for (int i = 0; i < availableRooms.size(); i++) {
            Room r = availableRooms.get(i);
            roomNames.add(r.roomName + " (" + FormatUtils.money(r.price) + ")");
            if (pendingRequest != null && r.id == pendingRequest.targetRoomId) {
                preselectRoomIdx = i;
                targetRoomAvailable = true;
            }
        }
        if (pendingRequest != null && !targetRoomAvailable) {
            Toast.makeText(getContext(),
                    "Lưu ý: Phòng " + pendingRequest.targetRoomName + " hiện không còn trống. Bạn có thể chọn phòng trống khác hoặc từ chối yêu cầu.",
                    Toast.LENGTH_LONG).show();
        }
        spnRoom.setAdapter(new ArrayAdapter<>(requireContext(), android.R.layout.simple_spinner_dropdown_item, roomNames));

        List<String> tenantLabels = new ArrayList<>();
        int preselectTenantIdx = 0;
        for (int i = 0; i < allTenants.size(); i++) {
            User u = allTenants.get(i);
            String main = (u.fullName != null && !u.fullName.isEmpty()) ? u.fullName
                    : (u.username != null ? u.username : "");
            String sub = (u.email != null && !u.email.isEmpty()) ? u.email
                    : (u.phone != null ? u.phone : "");
            tenantLabels.add(!sub.isEmpty() ? main + " (" + sub + ")" : main);
            if (pendingRequest != null && u.id == pendingRequest.tenantId) {
                preselectTenantIdx = i;
            }
        }
        spnTenant.setAdapter(new ArrayAdapter<>(requireContext(), android.R.layout.simple_spinner_dropdown_item, tenantLabels));

        // Tự động gợi ý họ tên & SĐT nếu tài khoản khách thuê đã có sẵn thông tin hợp lệ
        spnTenant.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View v, int pos, long id) {
                User u = allTenants.get(pos);
                boolean hasRealName = u.fullName != null
                        && ValidationUtils.validateVietnameseFullName(u.fullName) == null;
                edtTenantName.setText(hasRealName ? u.fullName : "");
                edtTenantPhone.setText(u.phone != null ? u.phone : "");
                edtTenantName.setError(null);
                edtTenantPhone.setError(null);
            }
            @Override public void onNothingSelected(AdapterView<?> parent) {}
        });

        // Tự động điền giá phòng & tiền cọc khi chọn phòng
        spnRoom.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View v, int pos, long id) {
                Room r = availableRooms.get(pos);
                String p = String.valueOf(Math.round(r.price));
                edtRent.setText(p);
                edtDeposit.setText(p);
            }
            @Override public void onNothingSelected(AdapterView<?> parent) {}
        });

        spnRoom.setSelection(preselectRoomIdx);
        spnTenant.setSelection(preselectTenantIdx);

        // Tự động điền ngày hôm nay -> 6 tháng sau
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
        Calendar cal = Calendar.getInstance();
        edtStart.setText(sdf.format(cal.getTime()));
        cal.add(Calendar.MONTH, 6);
        edtEnd.setText(sdf.format(cal.getTime()));

        view.findViewById(R.id.btnCccdFront).setOnClickListener(v -> showCccdSourceDialog(true));
        view.findViewById(R.id.btnCccdBack).setOnClickListener(v -> showCccdSourceDialog(false));
        view.findViewById(R.id.btnClearSig).setOnClickListener(v -> signatureView.clear());

        String dialogTitle = "Tạo hợp đồng thuê phòng";
        if (pendingRequest != null) {
            dialogTitle = RoomRequest.TYPE_TRANSFER.equals(pendingRequest.type)
                    ? "Chuyển phòng " + pendingRequest.currentRoomName + " → " + pendingRequest.targetRoomName
                    : "Tạo hợp đồng theo yêu cầu (" + pendingRequest.targetRoomName + ")";
        }

        AlertDialog dialog = new AlertDialog.Builder(requireContext())
                .setTitle(dialogTitle)
                .setView(view)
                .setPositiveButton("Ký & Lưu hợp đồng", null)
                .setNegativeButton("Hủy", null)
                .create();
        dialog.setCanceledOnTouchOutside(false);

        dialog.setOnShowListener(d -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String tenantName = ValidationUtils.normalizeVietnameseName(edtTenantName.getText().toString());
            String tenantPhone = edtTenantPhone.getText().toString().trim();
            String startDate = edtStart.getText().toString().trim();
            String endDate = edtEnd.getText().toString().trim();

            edtTenantName.setError(null);
            edtTenantPhone.setError(null);
            edtStart.setError(null);
            edtEnd.setError(null);
            edtRent.setError(null);
            edtDeposit.setError(null);
            edtService.setError(null);

            EditText firstInvalid = null;
            String firstErrorMsg = null;

            String nameErr = ValidationUtils.validateVietnameseFullName(tenantName);
            if (nameErr != null) {
                edtTenantName.setError(nameErr);
                firstInvalid = edtTenantName;
                firstErrorMsg = nameErr;
            }

            String phoneErr = ValidationUtils.validatePhone(tenantPhone);
            if (phoneErr != null) {
                edtTenantPhone.setError(phoneErr);
                if (firstInvalid == null) {
                    firstInvalid = edtTenantPhone;
                    firstErrorMsg = phoneErr;
                }
            }

            String dateErr = ValidationUtils.validateDateRange(startDate, endDate);
            if (dateErr != null) {
                if (dateErr.toLowerCase().contains("bắt đầu")) {
                    edtStart.setError(dateErr);
                    if (firstInvalid == null) {
                        firstInvalid = edtStart;
                        firstErrorMsg = dateErr;
                    }
                } else {
                    edtEnd.setError(dateErr);
                    if (firstInvalid == null) {
                        firstInvalid = edtEnd;
                        firstErrorMsg = dateErr;
                    }
                }
            }

            double rentPrice = parseDouble(edtRent.getText().toString(), -1);
            double deposit = parseDouble(edtDeposit.getText().toString(), -1);
            double serviceFee = parseDouble(edtService.getText().toString(), -1);
            if (rentPrice <= 0) {
                edtRent.setError("Tiền phòng phải > 0");
                if (firstInvalid == null) {
                    firstInvalid = edtRent;
                    firstErrorMsg = "Tiền phòng phải lớn hơn 0";
                }
            }
            if (deposit < 0) {
                edtDeposit.setError("Tiền cọc không được âm");
                if (firstInvalid == null) {
                    firstInvalid = edtDeposit;
                    firstErrorMsg = "Tiền đặt cọc không được âm";
                }
            }
            if (serviceFee < 0) {
                edtService.setError("Phí dịch vụ không được âm");
                if (firstInvalid == null) {
                    firstInvalid = edtService;
                    firstErrorMsg = "Phí dịch vụ không được âm";
                }
            }

            if (firstInvalid != null) {
                firstInvalid.requestFocus();
                Toast.makeText(getContext(), firstErrorMsg, Toast.LENGTH_LONG).show();
                return;
            }

            Room room = availableRooms.get(spnRoom.getSelectedItemPosition());
            User tenant = allTenants.get(spnTenant.getSelectedItemPosition());

            String sigPath = "";
            Bitmap sigBmp = signatureView.exportBitmap();
            if (sigBmp != null) {
                sigPath = ImageHelper.saveBitmap(requireContext(), sigBmp, "sig_" + room.roomName);
                sigBmp.recycle();
            }

            Contract c = new Contract(
                    room.id, room.roomName, tenant.id, tenantName, tenantPhone,
                    edtRoommates.getText().toString().trim(),
                    edtPlate.getText().toString().trim(),
                    startDate,
                    endDate,
                    rentPrice,
                    deposit,
                    serviceFee,
                    Contract.STATUS_ACTIVE
            );
            c.cccdFrontPath = cccdFrontPath;
            c.cccdBackPath = cccdBackPath;
            c.signaturePath = sigPath;

            if (pendingRequest != null && RoomRequest.TYPE_TRANSFER.equals(pendingRequest.type)) {
                viewModel.approveTransferRequest(pendingRequest, c, err -> {
                    if (!isAdded()) return;
                    if (err != null) {
                        Toast.makeText(getContext(), err, Toast.LENGTH_LONG).show();
                        return;
                    }
                    Toast.makeText(getContext(), "Đã duyệt chuyển phòng sang " + room.roomName, Toast.LENGTH_LONG).show();
                    NotificationHelper.send(requireContext(),
                            "Chuyển phòng thành công",
                            "Khách " + tenantName + " đã chuyển từ " + pendingRequest.currentRoomName + " sang " + room.roomName);
                    dialog.dismiss();
                });
            } else if (pendingRequest != null) {
                viewModel.approveNewContractRequest(pendingRequest, c, err -> {
                    if (!isAdded()) return;
                    if (err != null) {
                        Toast.makeText(getContext(), err, Toast.LENGTH_LONG).show();
                        return;
                    }
                    Toast.makeText(getContext(), "Đã lập hợp đồng phòng " + room.roomName + " cho " + tenantName, Toast.LENGTH_LONG).show();
                    NotificationHelper.send(requireContext(),
                            "Hợp đồng mới đã được tạo",
                            "Hợp đồng phòng " + room.roomName + " cho khách " + tenantName + " đã có hiệu lực.");
                    dialog.dismiss();
                });
            } else {
                viewModel.createContract(c, err -> {
                    if (!isAdded()) return;
                    if (err != null) {
                        Toast.makeText(getContext(), err, Toast.LENGTH_LONG).show();
                        return;
                    }
                    Toast.makeText(getContext(), "Đã lập hợp đồng phòng " + room.roomName, Toast.LENGTH_SHORT).show();
                    dialog.dismiss();
                });
            }
        }));
        dialog.setOnDismissListener(d -> {
            activeCccdStatusTv = null;
            activeCccdPreviewRow = null;
            activeCccdFrontCard = null;
            activeCccdBackCard = null;
            activeCccdFrontImg = null;
            activeCccdBackImg = null;
        });
        dialog.show();
    }

    private void showTerminateDialog(Contract c) {
        boolean refundable = FormatUtils.isContractTermCompleted(c.endDate);
        long daysLeft = FormatUtils.daysUntil(c.endDate);
        View view = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_terminate_contract, null);
        EditText edtNote = view.findViewById(R.id.edtTerminateNote);
        edtNote.setText(refundable
                ? "Đúng hạn hợp đồng → Hoàn lại đủ tiền cọc " + FormatUtils.money(c.deposit)
                : "Chưa đúng hạn hợp đồng (hết hạn " + c.endDate + ", còn " + daysLeft + " ngày) → Mất tiền cọc " + FormatUtils.money(c.deposit));

        new AlertDialog.Builder(requireContext())
                .setTitle("Thanh lý hợp đồng " + c.roomName)
                .setMessage("Trả phòng sẽ chuyển trạng thái phòng " + c.roomName + " về Trống.\n"
                        + (refundable
                        ? "✓ Đúng hạn hợp đồng → Hoàn lại tiền cọc: " + FormatUtils.money(c.deposit)
                        : "⚠ Trước hạn hợp đồng → Mất tiền cọc: " + FormatUtils.money(c.deposit)))
                .setView(view)
                .setPositiveButton("Xác nhận thanh lý", (d, w) ->
                        viewModel.terminateContract(c, edtNote.getText().toString().trim(), ok -> {
                            if (!isAdded()) return;
                            Toast.makeText(getContext(), "Đã thanh lý hợp đồng phòng " + c.roomName, Toast.LENGTH_SHORT).show();
                        }))
                .setNegativeButton("Hủy", null)
                .show();
    }

    private void showDetailDialog(Contract c) {
        String msg = "Phòng: " + c.roomName
                + "\nKhách thuê: " + c.tenantName + " (" + c.tenantPhone + ")"
                + "\nNgười ở ghép: " + (c.roommates == null || c.roommates.isEmpty() ? "Không" : c.roommates)
                + "\nBiển số xe: " + (c.licensePlate == null || c.licensePlate.isEmpty() ? "Không" : c.licensePlate)
                + "\nThời hạn: " + c.startDate + " → " + c.endDate
                + "\nTiền phòng: " + FormatUtils.money(c.rentPrice)
                + "\nTiền cọc: " + FormatUtils.money(c.deposit)
                + "\nPhí dịch vụ: " + FormatUtils.money(c.serviceFee)
                + (c.liquidationNote != null && !c.liquidationNote.isEmpty() ? "\nThanh lý: " + c.liquidationNote : "");

        Room matchingRoom = null;
        for (Room r : allRooms) {
            if (r.id == c.roomId) {
                matchingRoom = r;
                break;
            }
        }

        View dialogView = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_room_detail_photo, null);
        View layoutPhoto = dialogView.findViewById(R.id.layoutDetailPhotoContainer);
        TextView tvPhotoLabel = dialogView.findViewById(R.id.tvDetailPhotoLabel);
        ImageView imgPhoto = dialogView.findViewById(R.id.imgDetailRoomPhoto);
        TextView tvBody = dialogView.findViewById(R.id.tvDetailInfoBody);
        tvBody.setText(msg);

        if (matchingRoom != null && ImageHelper.hasImage(requireContext(), matchingRoom.assetImagePath)) {
            final String photoPath = matchingRoom.assetImagePath;
            layoutPhoto.setVisibility(View.VISIBLE);
            tvPhotoLabel.setText("Ảnh phòng " + c.roomName + " (chạm để phóng to):");
            ImageHelper.loadInto(requireContext(), photoPath, imgPhoto, R.drawable.bg_room_placeholder);
            imgPhoto.setOnClickListener(v ->
                    ImageHelper.showZoomDialog(requireContext(), "Ảnh phòng " + c.roomName, photoPath));
        } else {
            layoutPhoto.setVisibility(View.GONE);
        }

        View layoutCccd = dialogView.findViewById(R.id.layoutDetailCccdContainer);
        View cardCccdFront = dialogView.findViewById(R.id.cardDetailCccdFront);
        View cardCccdBack = dialogView.findViewById(R.id.cardDetailCccdBack);
        ImageView imgCccdFront = dialogView.findViewById(R.id.imgDetailCccdFront);
        ImageView imgCccdBack = dialogView.findViewById(R.id.imgDetailCccdBack);
        boolean hasCccdFront = ImageHelper.hasImage(requireContext(), c.cccdFrontPath);
        boolean hasCccdBack = ImageHelper.hasImage(requireContext(), c.cccdBackPath);
        if (hasCccdFront || hasCccdBack) {
            layoutCccd.setVisibility(View.VISIBLE);
            if (hasCccdFront) {
                cardCccdFront.setVisibility(View.VISIBLE);
                ImageHelper.loadInto(requireContext(), c.cccdFrontPath, imgCccdFront, R.drawable.bg_room_placeholder);
                imgCccdFront.setOnClickListener(v ->
                        ImageHelper.showZoomDialog(requireContext(), "CCCD mặt trước - " + c.tenantName, c.cccdFrontPath));
            } else {
                cardCccdFront.setVisibility(View.GONE);
            }
            if (hasCccdBack) {
                cardCccdBack.setVisibility(View.VISIBLE);
                ImageHelper.loadInto(requireContext(), c.cccdBackPath, imgCccdBack, R.drawable.bg_room_placeholder);
                imgCccdBack.setOnClickListener(v ->
                        ImageHelper.showZoomDialog(requireContext(), "CCCD mặt sau - " + c.tenantName, c.cccdBackPath));
            } else {
                cardCccdBack.setVisibility(View.GONE);
            }
        } else {
            layoutCccd.setVisibility(View.GONE);
        }

        AlertDialog.Builder b = new AlertDialog.Builder(requireContext())
                .setTitle("Chi tiết hợp đồng HD-" + c.id)
                .setView(dialogView)
                .setPositiveButton("Xuất PDF", (d, w) -> PdfHelper.exportAndOpenContractPdf(requireContext(), c))
                .setNegativeButton("Đóng", null);

        if (ImageHelper.hasImage(requireContext(), c.signaturePath)) {
            b.setNeutralButton("Xem chữ ký", (d, w) ->
                    ImageHelper.showZoomDialog(requireContext(), "Chữ ký hợp đồng " + c.roomName, c.signaturePath));
        }
        b.show();
    }

    private double parseDouble(String s, double fallback) {
        try { return Double.parseDouble(s.trim()); } catch (Exception e) { return fallback; }
    }
}

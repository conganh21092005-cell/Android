package com.example.btl.ui.landlord;

import android.app.AlertDialog;
import android.graphics.Bitmap;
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
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.btl.R;
import com.example.btl.data.entity.Property;
import com.example.btl.data.entity.Room;
import com.example.btl.ui.common.adapter.RoomAdapter;
import com.example.btl.util.ImageHelper;
import com.example.btl.util.SessionManager;
import com.example.btl.viewmodel.LandlordViewModel;
import com.google.android.material.chip.ChipGroup;

import java.util.ArrayList;
import java.util.List;

/**
 * Tab 1 Chủ trọ: Quản lý Khu trọ, Phòng theo tầng (lưới 4 trạng thái màu), lọc/tìm kiếm và Tài sản phòng.
 */
public class RoomsFragment extends Fragment {

    private LandlordViewModel viewModel;
    private RoomAdapter adapter;
    private final List<Property> allProperties = new ArrayList<>();
    private final List<Room> allRooms = new ArrayList<>();

    private int selectedPropertyId = -1; // -1 = tất cả khu trọ
    private String selectedStatus = "ALL";
    private String searchKeyword = "";

    private Spinner spnProperty;
    private String pendingPhotoPath = "";
    private View activePreviewContainer;
    private ImageView activePreviewImage;
    private String activePreviewRoomTitle = "Ảnh phòng";

    private final ActivityResultLauncher<Void> cameraLauncher = registerForActivityResult(
            new ActivityResultContracts.TakePicturePreview(),
            bitmap -> {
                if (bitmap != null && getContext() != null) {
                    String saved = ImageHelper.saveBitmap(getContext(), bitmap, "room");
                    if (!saved.isEmpty()) {
                        pendingPhotoPath = saved;
                        refreshRoomPhotoPreview();
                    }
                }
            }
    );

    private final ActivityResultLauncher<String> galleryLauncher = registerForActivityResult(
            new ActivityResultContracts.GetContent(),
            uri -> {
                if (uri != null && getContext() != null) {
                    String saved = ImageHelper.copyFromUri(getContext(), uri, "room");
                    if (!saved.isEmpty()) {
                        pendingPhotoPath = saved;
                        refreshRoomPhotoPreview();
                    } else {
                        Toast.makeText(getContext(), "Không đọc được ảnh đã chọn", Toast.LENGTH_SHORT).show();
                    }
                }
            }
    );

    private void refreshRoomPhotoPreview() {
        if (activePreviewContainer == null || activePreviewImage == null || getContext() == null) return;
        if (ImageHelper.hasImage(getContext(), pendingPhotoPath)) {
            activePreviewContainer.setVisibility(View.VISIBLE);
            ImageHelper.loadInto(getContext(), pendingPhotoPath, activePreviewImage, R.drawable.bg_room_placeholder);
            activePreviewImage.setOnClickListener(v ->
                    ImageHelper.showZoomDialog(requireContext(), activePreviewRoomTitle, pendingPhotoPath));
        } else {
            activePreviewContainer.setVisibility(View.GONE);
            activePreviewImage.setImageDrawable(null);
            activePreviewImage.setOnClickListener(null);
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_rooms, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        viewModel = new ViewModelProvider(requireActivity()).get(LandlordViewModel.class);

        spnProperty = view.findViewById(R.id.spnProperty);
        EditText edtSearch = view.findViewById(R.id.edtSearchRoom);
        ChipGroup chipGroup = view.findViewById(R.id.chipGroupStatus);
        RecyclerView rvRooms = view.findViewById(R.id.rvRooms);

        adapter = new RoomAdapter(this::showRoomDialog);
        rvRooms.setLayoutManager(new GridLayoutManager(requireContext(), 2));
        rvRooms.setAdapter(adapter);

        view.findViewById(R.id.btnAddProperty).setOnClickListener(v -> showAddPropertyDialog());
        view.findViewById(R.id.fabAddRoom).setOnClickListener(v -> showRoomDialog(null));

        edtSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                searchKeyword = s.toString().trim().toLowerCase();
                applyFilter();
            }
            @Override public void afterTextChanged(Editable s) {}
        });

        chipGroup.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) return;
            int id = checkedIds.get(0);
            if (id == R.id.chipAvailable) selectedStatus = Room.STATUS_AVAILABLE;
            else if (id == R.id.chipDeposited) selectedStatus = Room.STATUS_DEPOSITED;
            else if (id == R.id.chipOccupied) selectedStatus = Room.STATUS_OCCUPIED;
            else if (id == R.id.chipMaintenance) selectedStatus = Room.STATUS_MAINTENANCE;
            else selectedStatus = "ALL";
            applyFilter();
        });

        viewModel.getProperties().observe(getViewLifecycleOwner(), properties -> {
            allProperties.clear();
            if (properties != null) allProperties.addAll(properties);
            setupPropertySpinner();
        });

        viewModel.getRooms().observe(getViewLifecycleOwner(), rooms -> {
            allRooms.clear();
            if (rooms != null) allRooms.addAll(rooms);
            applyFilter();
        });
    }

    private void setupPropertySpinner() {
        List<String> names = new ArrayList<>();
        names.add("Tất cả khu trọ (" + allProperties.size() + ")");
        for (Property p : allProperties) {
            names.add(p.name);
        }
        ArrayAdapter<String> spnAdapter = new ArrayAdapter<>(requireContext(),
                android.R.layout.simple_spinner_dropdown_item, names);
        spnProperty.setAdapter(spnAdapter);
        spnProperty.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int pos, long id) {
                selectedPropertyId = (pos == 0) ? -1 : allProperties.get(pos - 1).id;
                applyFilter();
            }
            @Override public void onNothingSelected(AdapterView<?> parent) {}
        });
    }

    private void applyFilter() {
        List<Room> filtered = new ArrayList<>();
        for (Room r : allRooms) {
            if (selectedPropertyId != -1 && r.propertyId != selectedPropertyId) continue;
            if (!"ALL".equals(selectedStatus) && !selectedStatus.equals(r.status)) continue;
            if (!searchKeyword.isEmpty()) {
                String text = (r.roomName + " tang " + r.floor + " " + (r.assetsList == null ? "" : r.assetsList)).toLowerCase();
                if (!text.contains(searchKeyword)) continue;
            }
            filtered.add(r);
        }
        adapter.submitList(filtered);
    }

    private void showAddPropertyDialog() {
        View view = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_property, null);
        EditText edtName = view.findViewById(R.id.edtPropName);
        EditText edtAddr = view.findViewById(R.id.edtPropAddress);
        EditText edtElec = view.findViewById(R.id.edtPropElectric);
        EditText edtWater = view.findViewById(R.id.edtPropWater);
        EditText edtService = view.findViewById(R.id.edtPropService);
        edtElec.setText("3500");
        edtWater.setText("25000");
        edtService.setText("150000");

        AlertDialog dialog = new AlertDialog.Builder(requireContext())
                .setTitle("Thêm khu trọ / tòa nhà")
                .setView(view)
                .setPositiveButton("Lưu", null)
                .setNegativeButton("Hủy", null)
                .create();

        dialog.setOnShowListener(d -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String name = edtName.getText().toString().trim();
            if (name.isEmpty()) {
                edtName.setError("Vui lòng nhập tên khu trọ");
                edtName.requestFocus();
                return;
            }
            double elec = parseDouble(edtElec.getText().toString(), -1);
            double water = parseDouble(edtWater.getText().toString(), -1);
            double service = parseDouble(edtService.getText().toString(), -1);
            if (elec < 0 || water < 0 || service < 0) {
                Toast.makeText(getContext(), "Giá điện, nước và dịch vụ không được âm!", Toast.LENGTH_SHORT).show();
                return;
            }
            int landlordId = new SessionManager(requireContext()).getUserId();
            Property p = new Property(
                    landlordId, name, edtAddr.getText().toString().trim(),
                    elec, water, service
            );
            viewModel.saveProperty(p, ok -> {
                if (!isAdded()) return;
                Toast.makeText(getContext(), "Đã thêm khu trọ " + name, Toast.LENGTH_SHORT).show();
                dialog.dismiss();
            });
        }));
        dialog.show();
    }

    private void showRoomDialog(@Nullable Room existing) {
        if (allProperties.isEmpty()) {
            Toast.makeText(getContext(), "Hãy tạo ít nhất 1 khu trọ trước!", Toast.LENGTH_SHORT).show();
            return;
        }
        View view = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_room, null);
        Spinner spnProp = view.findViewById(R.id.spnRoomProperty);
        EditText edtName = view.findViewById(R.id.edtRoomName);
        EditText edtFloor = view.findViewById(R.id.edtRoomFloor);
        EditText edtPrice = view.findViewById(R.id.edtRoomPrice);
        Spinner spnStatus = view.findViewById(R.id.spnRoomStatus);
        EditText edtAssets = view.findViewById(R.id.edtRoomAssets);
        View layoutPreview = view.findViewById(R.id.layoutRoomPhotoPreview);
        ImageView imgPreview = view.findViewById(R.id.imgRoomAssetPreview);

        activePreviewContainer = layoutPreview;
        activePreviewImage = imgPreview;
        activePreviewRoomTitle = existing != null ? "Ảnh phòng " + existing.roomName : "Ảnh phòng mới";
        pendingPhotoPath = (existing != null && existing.assetImagePath != null) ? existing.assetImagePath : "";

        List<String> propNames = new ArrayList<>();
        int propIdx = 0;
        for (int i = 0; i < allProperties.size(); i++) {
            propNames.add(allProperties.get(i).name);
            if (existing != null && allProperties.get(i).id == existing.propertyId) propIdx = i;
        }
        spnProp.setAdapter(new ArrayAdapter<>(requireContext(), android.R.layout.simple_spinner_dropdown_item, propNames));
        spnProp.setSelection(propIdx);

        String[] statusLabels = {"Trống", "Đã cọc", "Đang ở", "Đang sửa chữa"};
        String[] statusCodes = {Room.STATUS_AVAILABLE, Room.STATUS_DEPOSITED, Room.STATUS_OCCUPIED, Room.STATUS_MAINTENANCE};
        spnStatus.setAdapter(new ArrayAdapter<>(requireContext(), android.R.layout.simple_spinner_dropdown_item, statusLabels));

        if (existing != null) {
            edtName.setText(existing.roomName);
            edtFloor.setText(String.valueOf(existing.floor));
            edtPrice.setText(String.valueOf(Math.round(existing.price)));
            edtAssets.setText(existing.assetsList);
            for (int i = 0; i < statusCodes.length; i++) {
                if (statusCodes[i].equals(existing.status)) spnStatus.setSelection(i);
            }
        } else {
            edtFloor.setText("1");
            edtPrice.setText("3500000");
        }
        refreshRoomPhotoPreview();

        view.findViewById(R.id.btnPickRoomPhoto).setOnClickListener(v -> galleryLauncher.launch("image/*"));
        view.findViewById(R.id.btnTakeAssetPhoto).setOnClickListener(v -> cameraLauncher.launch(null));
        view.findViewById(R.id.btnRemoveRoomPhoto).setOnClickListener(v -> {
            pendingPhotoPath = "";
            refreshRoomPhotoPreview();
        });

        AlertDialog.Builder builder = new AlertDialog.Builder(requireContext())
                .setTitle(existing == null ? "Thêm phòng mới" : "Chi tiết & Sửa phòng " + existing.roomName)
                .setView(view)
                .setPositiveButton("Lưu", null)
                .setNegativeButton("Đóng", null);

        if (existing != null) {
            builder.setNeutralButton("Xóa phòng", (d, w) ->
                    new AlertDialog.Builder(requireContext())
                            .setTitle("Xác nhận xóa phòng " + existing.roomName)
                            .setMessage("Bạn chắc chắn muốn xóa phòng " + existing.roomName + "?")
                            .setPositiveButton("Xóa", (d2, w2) ->
                                    viewModel.deleteRoom(existing, err -> {
                                        if (!isAdded()) return;
                                        if (err != null) {
                                            Toast.makeText(getContext(), err, Toast.LENGTH_LONG).show();
                                        } else {
                                            Toast.makeText(getContext(), "Đã xóa phòng " + existing.roomName, Toast.LENGTH_SHORT).show();
                                        }
                                    }))
                            .setNegativeButton("Hủy", null)
                            .show());
        }
        AlertDialog dialog = builder.create();
        dialog.setOnShowListener(d -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String name = edtName.getText().toString().trim();
            if (name.isEmpty()) {
                edtName.setError("Vui lòng nhập tên phòng");
                edtName.requestFocus();
                return;
            }
            int floor = (int) parseDouble(edtFloor.getText().toString(), 0);
            if (floor <= 0) {
                edtFloor.setError("Tầng phải >= 1");
                edtFloor.requestFocus();
                return;
            }
            double price = parseDouble(edtPrice.getText().toString(), 0);
            if (price <= 0) {
                edtPrice.setError("Giá phòng phải > 0");
                edtPrice.requestFocus();
                return;
            }
            Room room = existing != null ? existing : new Room();
            room.propertyId = allProperties.get(spnProp.getSelectedItemPosition()).id;
            room.roomName = name;
            room.floor = floor;
            room.price = price;
            room.status = statusCodes[spnStatus.getSelectedItemPosition()];
            room.assetsList = edtAssets.getText().toString().trim();
            room.assetImagePath = pendingPhotoPath;

            viewModel.saveRoom(room, ok -> {
                if (!isAdded()) return;
                Toast.makeText(getContext(), "Đã lưu phòng " + name, Toast.LENGTH_SHORT).show();
                dialog.dismiss();
            });
        }));
        dialog.setOnDismissListener(d -> {
            activePreviewContainer = null;
            activePreviewImage = null;
        });
        dialog.show();
    }

    private double parseDouble(String s, double fallback) {
        try { return Double.parseDouble(s.trim()); } catch (Exception e) { return fallback; }
    }
}

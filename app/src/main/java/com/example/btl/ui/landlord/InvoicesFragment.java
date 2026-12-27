package com.example.btl.ui.landlord;

import android.app.AlertDialog;
import android.os.Bundle;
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
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.btl.R;
import com.example.btl.data.entity.Contract;
import com.example.btl.data.entity.Invoice;
import com.example.btl.ui.common.adapter.InvoiceAdapter;
import com.example.btl.util.FormatUtils;
import com.example.btl.util.ImageHelper;
import com.example.btl.util.NotificationHelper;
import com.example.btl.util.PdfHelper;
import com.example.btl.viewmodel.LandlordViewModel;
import com.google.android.material.chip.ChipGroup;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

/**
 * Tab 3 Chủ trọ: Chốt chỉ số điện nước (tự điền số cũ, cảnh báo nhập bất thường, chụp công tơ),
 * tự động lập hóa đơn, xuất PDF, xác nhận thu tiền và gửi thông báo nhắc nợ.
 */
public class InvoicesFragment extends Fragment {

    private LandlordViewModel viewModel;
    private InvoiceAdapter adapter;
    private final List<Invoice> allInvoices = new ArrayList<>();
    private String filterStatus = "ALL";

    private String meterPhotoPath = "";
    private View activeMeterPreviewContainer;
    private ImageView activeMeterPreview;

    private final ActivityResultLauncher<Void> meterCameraLauncher = registerForActivityResult(
            new ActivityResultContracts.TakePicturePreview(),
            bitmap -> {
                if (bitmap != null && getContext() != null) {
                    String saved = ImageHelper.saveBitmap(getContext(), bitmap, "meter");
                    if (!saved.isEmpty()) {
                        meterPhotoPath = saved;
                        refreshMeterPhotoPreview();
                    }
                }
            }
    );

    private final ActivityResultLauncher<String> meterGalleryLauncher = registerForActivityResult(
            new ActivityResultContracts.GetContent(),
            uri -> {
                if (uri != null && getContext() != null) {
                    String saved = ImageHelper.copyFromUri(getContext(), uri, "meter");
                    if (!saved.isEmpty()) {
                        meterPhotoPath = saved;
                        refreshMeterPhotoPreview();
                    } else {
                        Toast.makeText(getContext(), "Không thể đọc ảnh đã chọn!", Toast.LENGTH_SHORT).show();
                    }
                }
            }
    );

    private void refreshMeterPhotoPreview() {
        if (activeMeterPreviewContainer == null || activeMeterPreview == null || getContext() == null) return;
        if (ImageHelper.hasImage(getContext(), meterPhotoPath)) {
            activeMeterPreviewContainer.setVisibility(View.VISIBLE);
            ImageHelper.loadInto(getContext(), meterPhotoPath, activeMeterPreview, R.drawable.bg_room_placeholder);
            activeMeterPreview.setOnClickListener(v ->
                    ImageHelper.showZoomDialog(requireContext(), "Ảnh công tơ điện/nước", meterPhotoPath));
        } else {
            activeMeterPreviewContainer.setVisibility(View.GONE);
            activeMeterPreview.setImageDrawable(null);
            activeMeterPreview.setOnClickListener(null);
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_invoices, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        viewModel = new ViewModelProvider(requireActivity()).get(LandlordViewModel.class);

        RecyclerView rv = view.findViewById(R.id.rvInvoices);
        ChipGroup chipGroup = view.findViewById(R.id.chipGroupInvoice);

        adapter = new InvoiceAdapter(true, new InvoiceAdapter.InvoiceActions() {
            @Override
            public void onPrimaryClick(Invoice invoice) {
                new AlertDialog.Builder(requireContext())
                        .setTitle("Xác nhận đã thu tiền")
                        .setMessage("Đánh dấu hóa đơn phòng " + invoice.roomName + " (" + FormatUtils.money(invoice.totalAmount) + ") là ĐÃ THANH TOÁN?")
                        .setPositiveButton("Xác nhận", (d, w) ->
                                viewModel.markInvoicePaid(invoice.id, ok -> {
                                    if (!isAdded()) return;
                                    Toast.makeText(getContext(), "Đã xác nhận thu tiền!", Toast.LENGTH_SHORT).show();
                                }))
                        .setNegativeButton("Hủy", null)
                        .show();
            }

            @Override
            public void onSecondaryClick(Invoice invoice) {
                PdfHelper.exportAndOpenInvoicePdf(requireContext(), invoice);
            }

            @Override
            public void onCardClick(Invoice invoice) {
                if (ImageHelper.hasImage(requireContext(), invoice.meterPhotoPath)) {
                    ImageHelper.showZoomDialog(requireContext(), "Ảnh công tơ " + invoice.roomName + " (" + invoice.month + ")", invoice.meterPhotoPath);
                } else {
                    Toast.makeText(getContext(), "Hóa đơn này chưa có ảnh công tơ đính kèm.", Toast.LENGTH_SHORT).show();
                }
            }
        });

        rv.setLayoutManager(new LinearLayoutManager(requireContext()));
        rv.setAdapter(adapter);

        chipGroup.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) return;
            int id = checkedIds.get(0);
            if (id == R.id.chipInvUnpaid) filterStatus = Invoice.STATUS_UNPAID;
            else if (id == R.id.chipInvPaid) filterStatus = Invoice.STATUS_PAID;
            else filterStatus = "ALL";
            applyFilter();
        });

        view.findViewById(R.id.btnRemindDebt).setOnClickListener(v -> remindAllDebt());
        view.findViewById(R.id.fabAddInvoice).setOnClickListener(v -> openCreateInvoiceDialog());

        viewModel.getInvoices().observe(getViewLifecycleOwner(), list -> {
            allInvoices.clear();
            if (list != null) allInvoices.addAll(list);
            applyFilter();
        });
    }

    private void applyFilter() {
        List<Invoice> result = new ArrayList<>();
        for (Invoice inv : allInvoices) {
            if ("ALL".equals(filterStatus) || filterStatus.equals(inv.status)) {
                result.add(inv);
            }
        }
        adapter.submitList(result);
    }

    private void remindAllDebt() {
        List<String> rooms = new ArrayList<>();
        for (Invoice inv : allInvoices) {
            if (Invoice.STATUS_UNPAID.equals(inv.status)) {
                rooms.add(inv.roomName + " (" + FormatUtils.money(inv.totalAmount) + ")");
            }
        }
        if (rooms.isEmpty()) {
            Toast.makeText(getContext(), "Tất cả phòng đã thanh toán đủ!", Toast.LENGTH_SHORT).show();
            return;
        }
        String msg = "Nhắc thanh toán tiền phòng: " + String.join(", ", rooms);
        NotificationHelper.send(requireContext(), "Nhắc nợ tiền phòng trọ", msg);
        Toast.makeText(getContext(), "Đã gửi thông báo nhắc nợ cho " + rooms.size() + " hóa đơn!", Toast.LENGTH_SHORT).show();
    }

    private void openCreateInvoiceDialog() {
        viewModel.getActiveContractsSync(contracts -> {
            if (!isAdded()) return;
            if (contracts == null || contracts.isEmpty()) {
                Toast.makeText(getContext(), "Chưa có hợp đồng nào đang hoạt động!", Toast.LENGTH_SHORT).show();
                return;
            }
            showMeterDialog(contracts);
        });
    }

    private void showMeterDialog(List<Contract> contracts) {
        meterPhotoPath = "";
        View view = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_meter_invoice, null);
        Spinner spnContract = view.findViewById(R.id.spnMeterContract);
        EditText edtMonth = view.findViewById(R.id.edtMeterMonth);
        EditText edtYear = view.findViewById(R.id.edtMeterYear);
        EditText edtEOld = view.findViewById(R.id.edtElectricOld);
        EditText edtENew = view.findViewById(R.id.edtElectricNew);
        EditText edtWOld = view.findViewById(R.id.edtWaterOld);
        EditText edtWNew = view.findViewById(R.id.edtWaterNew);
        EditText edtExtra = view.findViewById(R.id.edtExtraFee);
        activeMeterPreviewContainer = view.findViewById(R.id.layoutMeterPhotoPreview);
        activeMeterPreview = view.findViewById(R.id.imgMeterPreview);
        refreshMeterPhotoPreview();

        Calendar cal = Calendar.getInstance();
        edtMonth.setText(String.valueOf(cal.get(Calendar.MONTH) + 1));
        edtYear.setText(String.valueOf(cal.get(Calendar.YEAR)));

        List<String> labels = new ArrayList<>();
        for (Contract c : contracts) labels.add(c.roomName + " - " + c.tenantName);
        spnContract.setAdapter(new ArrayAdapter<>(requireContext(), android.R.layout.simple_spinner_dropdown_item, labels));

        // Tự động điền chỉ số điện/nước cũ từ lần chốt gần nhất
        spnContract.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View v, int pos, long id) {
                Contract c = contracts.get(pos);
                viewModel.getLatestReading(c.roomId, reading -> {
                    if (!isAdded()) return;
                    if (reading != null) {
                        edtEOld.setText(String.valueOf(reading.eNew));
                        edtWOld.setText(String.valueOf(reading.wNew));
                    } else {
                        edtEOld.setText("0");
                        edtWOld.setText("0");
                    }
                });
            }
            @Override public void onNothingSelected(AdapterView<?> parent) {}
        });

        view.findViewById(R.id.btnPickMeterPhoto).setOnClickListener(v -> meterGalleryLauncher.launch("image/*"));
        view.findViewById(R.id.btnTakeMeterPhoto).setOnClickListener(v -> meterCameraLauncher.launch(null));
        view.findViewById(R.id.btnRemoveMeterPhoto).setOnClickListener(v -> {
            meterPhotoPath = "";
            refreshMeterPhotoPreview();
        });

        AlertDialog dialog = new AlertDialog.Builder(requireContext())
                .setTitle("Chốt điện nước & Lập hóa đơn")
                .setView(view)
                .setPositiveButton("Tính tiền & Lưu", null)
                .setNegativeButton("Hủy", null)
                .create();

        dialog.setOnShowListener(d -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            Contract c = contracts.get(spnContract.getSelectedItemPosition());
            int month = parseInt(edtMonth.getText().toString(), -1);
            int year = parseInt(edtYear.getText().toString(), -1);
            int eOld = parseInt(edtEOld.getText().toString(), -1);
            int eNew = parseInt(edtENew.getText().toString(), -1);
            int wOld = parseInt(edtWOld.getText().toString(), -1);
            int wNew = parseInt(edtWNew.getText().toString(), -1);
            double extra = parseDouble(edtExtra.getText().toString(), 0);

            if (month < 1 || month > 12) {
                edtMonth.setError("Tháng phải từ 1 đến 12");
                edtMonth.requestFocus();
                return;
            }
            if (year < 2000 || year > 2100) {
                edtYear.setError("Năm không hợp lệ");
                edtYear.requestFocus();
                return;
            }
            if (eOld < 0 || eNew < 0 || wOld < 0 || wNew < 0) {
                Toast.makeText(getContext(), "Vui lòng nhập đầy đủ chỉ số điện và nước (không âm)!", Toast.LENGTH_LONG).show();
                return;
            }

            // Kiểm tra chỉ số mới nhỏ hơn chỉ số cũ
            if (eNew < eOld || wNew < wOld) {
                Toast.makeText(getContext(), "Lỗi: Chỉ số mới phải lớn hơn hoặc bằng chỉ số cũ!", Toast.LENGTH_LONG).show();
                return;
            }

            // Cảnh báo nếu tiêu thụ tăng đột biến bất thường (> 500 kWh hoặc > 50 m³)
            int eUsed = eNew - eOld;
            int wUsed = wNew - wOld;
            if (eUsed > 500 || wUsed > 50) {
                new AlertDialog.Builder(requireContext())
                        .setTitle("Cảnh báo chỉ số tăng đột biến!")
                        .setMessage("Tiêu thụ kỳ này khá cao (Điện: " + eUsed + " kWh, Nước: " + wUsed + " m³).\nBạn có chắc chắn muốn lập hóa đơn không?")
                        .setPositiveButton("Vẫn lập hóa đơn", (d2, w2) -> {
                            saveInvoice(c, month, year, eOld, eNew, wOld, wNew, extra);
                            dialog.dismiss();
                        })
                        .setNegativeButton("Kiểm tra lại", null)
                        .show();
            } else {
                saveInvoice(c, month, year, eOld, eNew, wOld, wNew, extra);
                dialog.dismiss();
            }
        }));
        dialog.setOnDismissListener(d -> {
            activeMeterPreviewContainer = null;
            activeMeterPreview = null;
        });
        dialog.show();
    }

    private void saveInvoice(Contract c, int month, int year, int eOld, int eNew,
                             int wOld, int wNew, double extra) {
        viewModel.createReadingAndInvoice(c, month, year, eOld, eNew, wOld, wNew, extra, meterPhotoPath, inv -> {
            if (!isAdded()) return;
            Toast.makeText(getContext(), "Đã lập hóa đơn " + inv.roomName + ": " + FormatUtils.money(inv.totalAmount), Toast.LENGTH_LONG).show();
            NotificationHelper.send(requireContext(),
                    "Hóa đơn mới - " + inv.roomName,
                    "Kỳ " + inv.month + " - Tổng: " + FormatUtils.money(inv.totalAmount));
        });
    }

    private int parseInt(String s, int fallback) {
        try { return Integer.parseInt(s.trim()); } catch (Exception e) { return fallback; }
    }

    private double parseDouble(String s, double fallback) {
        try { return Double.parseDouble(s.trim()); } catch (Exception e) { return fallback; }
    }
}

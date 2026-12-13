package com.example.btl.ui.tenant;

import android.app.AlertDialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.btl.R;
import com.example.btl.data.entity.Invoice;
import com.example.btl.ui.common.adapter.InvoiceAdapter;
import com.example.btl.util.FormatUtils;
import com.example.btl.util.ImageHelper;
import com.example.btl.util.NotificationHelper;
import com.example.btl.util.PdfHelper;
import com.example.btl.util.SessionManager;
import com.example.btl.viewmodel.TenantViewModel;

import java.io.File;

/**
 * Tab 2 Khách thuê: Đối chiếu hóa đơn chi tiết, xem ảnh công tơ, xuất PDF và thanh toán bằng VietQR động.
 */
public class TenantInvoicesFragment extends Fragment {

    private TenantViewModel viewModel;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_list_fab, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        viewModel = new ViewModelProvider(requireActivity()).get(TenantViewModel.class);
        SessionManager session = new SessionManager(requireContext());

        view.findViewById(R.id.fabAdd).setVisibility(View.GONE);
        TextView tvEmpty = view.findViewById(R.id.tvEmptyHint);
        RecyclerView rv = view.findViewById(R.id.rvList);

        InvoiceAdapter adapter = new InvoiceAdapter(false, new InvoiceAdapter.InvoiceActions() {
            @Override
            public void onPrimaryClick(Invoice invoice) {
                showVietQrDialog(invoice);
            }

            @Override
            public void onSecondaryClick(Invoice invoice) {
                PdfHelper.exportAndOpenInvoicePdf(requireContext(), invoice);
            }

            @Override
            public void onCardClick(Invoice invoice) {
                if (invoice.meterPhotoPath != null && !invoice.meterPhotoPath.isEmpty()
                        && new File(invoice.meterPhotoPath).exists()) {
                    ImageHelper.showZoomDialog(requireContext(),
                            "Ảnh công tơ phòng " + invoice.roomName + " (" + invoice.month + ")",
                            invoice.meterPhotoPath);
                } else {
                    Toast.makeText(getContext(), "Chạm nút Quét VietQR để thanh toán hoặc Xuất PDF để lưu hóa đơn.", Toast.LENGTH_SHORT).show();
                }
            }
        });

        rv.setLayoutManager(new LinearLayoutManager(requireContext()));
        rv.setAdapter(adapter);

        viewModel.getMyInvoices(session.getUserId()).observe(getViewLifecycleOwner(), list -> {
            adapter.submitList(list);
            tvEmpty.setText("Bạn chưa có hóa đơn nào.");
            tvEmpty.setVisibility(list == null || list.isEmpty() ? View.VISIBLE : View.GONE);
        });
    }

    private void showVietQrDialog(Invoice invoice) {
        View view = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_vietqr, null);
        TextView tvHeader = view.findViewById(R.id.tvQrHeader);
        ImageView imgQr = view.findViewById(R.id.imgVietQr);
        TextView tvInfo = view.findViewById(R.id.tvQrInfo);

        tvHeader.setText("Thanh toán " + invoice.roomName + " - Kỳ " + invoice.month);
        Glide.with(requireContext()).load(invoice.qrData).into(imgQr);

        String note = invoice.roomName + " T" + invoice.month.replace("/", " ");
        tvInfo.setText("Số tiền: " + FormatUtils.money(invoice.totalAmount)
                + "\nNội dung CK: " + note);

        new AlertDialog.Builder(requireContext())
                .setView(view)
                .setPositiveButton("Xác nhận đã chuyển khoản", (d, w) ->
                        viewModel.confirmInvoicePaid(invoice.id, ok -> {
                            Toast.makeText(getContext(), "Thanh toán thành công! Đã lưu vào lịch sử.", Toast.LENGTH_LONG).show();
                            NotificationHelper.send(requireContext(),
                                    "Thanh toán thành công",
                                    "Đã xác nhận thanh toán hóa đơn " + invoice.roomName + " (" + FormatUtils.money(invoice.totalAmount) + ")");
                        }))
                .setNegativeButton("Đóng", null)
                .show();
    }
}

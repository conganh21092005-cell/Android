package com.example.btl.ui.common.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.btl.R;
import com.example.btl.data.entity.Invoice;
import com.example.btl.util.FormatUtils;

import java.util.ArrayList;
import java.util.List;

public class InvoiceAdapter extends RecyclerView.Adapter<InvoiceAdapter.VH> {

    public interface InvoiceActions {
        void onPrimaryClick(Invoice invoice);   // Chủ trọ: Xác nhận thu | Khách: Thanh toán VietQR
        void onSecondaryClick(Invoice invoice); // Chủ trọ: Xuất PDF | Khách: Xem ảnh / PDF
        void onCardClick(Invoice invoice);      // Xem chi tiết & ảnh công tơ
    }

    private final List<Invoice> items = new ArrayList<>();
    private final boolean isLandlordMode;
    private final InvoiceActions actions;

    public InvoiceAdapter(boolean isLandlordMode, InvoiceActions actions) {
        this.isLandlordMode = isLandlordMode;
        this.actions = actions;
    }

    public void submitList(List<Invoice> list) {
        items.clear();
        if (list != null) items.addAll(list);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_invoice, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        Invoice inv = items.get(position);
        Context ctx = h.itemView.getContext();
        boolean isPaid = Invoice.STATUS_PAID.equals(inv.status);

        h.tvTitle.setText(inv.roomName + " - Kỳ " + inv.month);
        h.tvStatus.setText(isPaid ? "Đã thanh toán" : "Chưa thanh toán");
        h.tvStatus.setTextColor(ContextCompat.getColor(ctx,
                isPaid ? R.color.status_available : R.color.status_maintenance));

        int eUsed = inv.electricNew - inv.electricOld;
        int wUsed = inv.waterNew - inv.waterOld;
        String detail = "Tiền phòng: " + FormatUtils.money(inv.roomFee)
                + "\nĐiện: " + inv.electricOld + " → " + inv.electricNew + " (" + eUsed + " kWh = " + FormatUtils.money(inv.electricFee) + ")"
                + "\nNước: " + inv.waterOld + " → " + inv.waterNew + " (" + wUsed + " m³ = " + FormatUtils.money(inv.waterFee) + ")"
                + "\nDịch vụ: " + FormatUtils.money(inv.serviceFee)
                + (inv.extraFee != 0 ? " | Phát sinh: " + FormatUtils.money(inv.extraFee) : "");
        h.tvDetail.setText(detail);
        h.tvTotal.setText("Tổng: " + FormatUtils.money(inv.totalAmount));

        h.btnSecondary.setText("Xuất PDF");
        h.btnSecondary.setOnClickListener(v -> actions.onSecondaryClick(inv));

        if (isPaid) {
            h.btnPrimary.setVisibility(View.GONE);
        } else {
            h.btnPrimary.setVisibility(View.VISIBLE);
            h.btnPrimary.setText(isLandlordMode ? "Xác nhận thu" : "Quét VietQR");
            h.btnPrimary.setOnClickListener(v -> actions.onPrimaryClick(inv));
        }

        h.itemView.setOnClickListener(v -> actions.onCardClick(inv));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        TextView tvTitle, tvStatus, tvDetail, tvTotal;
        Button btnSecondary, btnPrimary;

        VH(View v) {
            super(v);
            tvTitle = v.findViewById(R.id.tvInvTitle);
            tvStatus = v.findViewById(R.id.tvInvStatus);
            tvDetail = v.findViewById(R.id.tvInvDetail);
            tvTotal = v.findViewById(R.id.tvInvTotal);
            btnSecondary = v.findViewById(R.id.btnInvSecondary);
            btnPrimary = v.findViewById(R.id.btnInvPrimary);
        }
    }
}

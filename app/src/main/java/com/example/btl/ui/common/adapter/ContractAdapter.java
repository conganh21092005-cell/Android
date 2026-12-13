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
import com.example.btl.data.entity.Contract;
import com.example.btl.util.FormatUtils;

import java.util.ArrayList;
import java.util.List;

public class ContractAdapter extends RecyclerView.Adapter<ContractAdapter.VH> {

    public interface ContractActions {
        void onExportPdf(Contract contract);
        void onTerminate(Contract contract);
        void onDetail(Contract contract);
    }

    private final List<Contract> items = new ArrayList<>();
    private final ContractActions actions;

    public ContractAdapter(ContractActions actions) {
        this.actions = actions;
    }

    public void submitList(List<Contract> list) {
        items.clear();
        if (list != null) items.addAll(list);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_contract, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        Contract c = items.get(position);
        Context ctx = h.itemView.getContext();
        boolean isActive = Contract.STATUS_ACTIVE.equals(c.status);

        h.tvTitle.setText(c.roomName + " - " + c.tenantName);
        h.tvStatus.setText(isActive ? "Đang hiệu lực" : "Đã thanh lý");
        h.tvStatus.setTextColor(ContextCompat.getColor(ctx,
                isActive ? R.color.status_available : R.color.text_secondary));

        // Cảnh báo hợp đồng sắp hết hạn trong vòng 30 ngày
        long daysLeft = FormatUtils.daysUntil(c.endDate);
        if (isActive && daysLeft <= 30) {
            h.tvWarning.setVisibility(View.VISIBLE);
            h.tvWarning.setText(daysLeft < 0
                    ? "Cảnh báo: Hợp đồng đã quá hạn " + Math.abs(daysLeft) + " ngày!"
                    : "Cảnh báo: Hợp đồng sắp hết hạn (còn " + daysLeft + " ngày)!");
        } else {
            h.tvWarning.setVisibility(View.GONE);
        }

        String info = "SĐT: " + c.tenantPhone
                + "\nThời hạn: " + c.startDate + " → " + c.endDate
                + "\nGiá phòng: " + FormatUtils.money(c.rentPrice) + " | Cọc: " + FormatUtils.money(c.deposit);
        if (c.licensePlate != null && !c.licensePlate.isEmpty()) {
            info += "\nBiển số xe: " + c.licensePlate;
        }
        h.tvInfo.setText(info);

        h.btnTerminate.setVisibility(isActive ? View.VISIBLE : View.GONE);
        h.btnPdf.setOnClickListener(v -> actions.onExportPdf(c));
        h.btnTerminate.setOnClickListener(v -> actions.onTerminate(c));
        h.itemView.setOnClickListener(v -> actions.onDetail(c));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        TextView tvTitle, tvStatus, tvWarning, tvInfo;
        Button btnPdf, btnTerminate;

        VH(View v) {
            super(v);
            tvTitle = v.findViewById(R.id.tvContractTitle);
            tvStatus = v.findViewById(R.id.tvContractStatus);
            tvWarning = v.findViewById(R.id.tvContractWarning);
            tvInfo = v.findViewById(R.id.tvContractInfo);
            btnPdf = v.findViewById(R.id.btnContractPdf);
            btnTerminate = v.findViewById(R.id.btnContractTerminate);
        }
    }
}

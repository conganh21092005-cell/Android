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
import com.example.btl.data.entity.RoomRequest;
import com.example.btl.util.FormatUtils;

import java.util.ArrayList;
import java.util.List;

public class RoomRequestAdapter extends RecyclerView.Adapter<RoomRequestAdapter.VH> {

    public interface RequestActions {
        void onApprove(RoomRequest request);
        void onReject(RoomRequest request);
    }

    private final List<RoomRequest> items = new ArrayList<>();
    private final RequestActions actions;

    public RoomRequestAdapter(RequestActions actions) {
        this.actions = actions;
    }

    public void submitList(List<RoomRequest> list) {
        items.clear();
        if (list != null) items.addAll(list);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_room_request, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        RoomRequest r = items.get(position);
        Context ctx = h.itemView.getContext();

        if (RoomRequest.TYPE_NEW_CONTRACT.equals(r.type)) {
            h.tvType.setText("YÊU CẦU TẠO HỢP ĐỒNG MỚI");
            h.tvType.setTextColor(ContextCompat.getColor(ctx, R.color.primary));
            h.tvRoom.setText("Phòng muốn thuê: " + r.targetRoomName);
            h.tvDepositInfo.setVisibility(View.GONE);
            h.btnApprove.setText("Tạo hợp đồng");
        } else if (RoomRequest.TYPE_TRANSFER.equals(r.type)) {
            h.tvType.setText("YÊU CẦU CHUYỂN PHÒNG");
            h.tvType.setTextColor(ContextCompat.getColor(ctx, R.color.status_deposited));
            h.tvRoom.setText("Chuyển phòng: " + r.currentRoomName + " → " + r.targetRoomName);
            h.tvDepositInfo.setVisibility(View.VISIBLE);
            bindDepositBanner(ctx, h.tvDepositInfo, r);
            h.btnApprove.setText("Duyệt & Tạo HĐ mới");
        } else {
            h.tvType.setText("YÊU CẦU RỜI PHÒNG HIỆN TẠI");
            h.tvType.setTextColor(ContextCompat.getColor(ctx, R.color.status_maintenance));
            h.tvRoom.setText("Rời phòng: " + r.currentRoomName);
            h.tvDepositInfo.setVisibility(View.VISIBLE);
            bindDepositBanner(ctx, h.tvDepositInfo, r);
            h.btnApprove.setText("Duyệt trả phòng");
        }

        String tenantInfo = "Khách: " + r.tenantName;
        if (r.tenantEmail != null && !r.tenantEmail.isEmpty()) {
            tenantInfo += " (" + r.tenantEmail + ")";
        }
        h.tvTenant.setText(tenantInfo);

        if (r.note != null && !r.note.isEmpty()) {
            h.tvNote.setVisibility(View.VISIBLE);
            h.tvNote.setText("Ghi chú: " + r.note);
        } else {
            h.tvNote.setVisibility(View.GONE);
        }

        h.tvTime.setText("Gửi lúc: " + FormatUtils.dateTime(r.createdAt));

        boolean pending = RoomRequest.STATUS_PENDING.equals(r.status);
        if (pending) {
            h.tvStatus.setText("Chờ duyệt");
            h.tvStatus.setTextColor(ContextCompat.getColor(ctx, R.color.status_deposited));
            h.layoutActions.setVisibility(View.VISIBLE);
        } else if (RoomRequest.STATUS_APPROVED.equals(r.status)) {
            h.tvStatus.setText("Đã duyệt ✓");
            h.tvStatus.setTextColor(ContextCompat.getColor(ctx, R.color.status_available));
            h.layoutActions.setVisibility(View.GONE);
        } else {
            h.tvStatus.setText("Đã từ chối");
            h.tvStatus.setTextColor(ContextCompat.getColor(ctx, R.color.status_maintenance));
            h.layoutActions.setVisibility(View.GONE);
        }

        h.btnApprove.setOnClickListener(v -> actions.onApprove(r));
        h.btnReject.setOnClickListener(v -> actions.onReject(r));
    }

    private void bindDepositBanner(Context ctx, TextView tv, RoomRequest r) {
        if (r.depositRefundable) {
            tv.setBackgroundColor(ContextCompat.getColor(ctx, R.color.status_available_bg));
            tv.setTextColor(ContextCompat.getColor(ctx, R.color.status_available));
            tv.setText("✓ Đúng hạn hợp đồng → Hoàn lại cọc: " + FormatUtils.money(r.depositAmount));
        } else {
            tv.setBackgroundColor(ContextCompat.getColor(ctx, R.color.status_maintenance_bg));
            tv.setTextColor(ContextCompat.getColor(ctx, R.color.status_maintenance));
            tv.setText("⚠ Chưa đúng hạn hợp đồng → Mất cọc: " + FormatUtils.money(r.depositAmount));
        }
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        TextView tvType, tvStatus, tvRoom, tvTenant, tvDepositInfo, tvNote, tvTime;
        View layoutActions;
        Button btnApprove, btnReject;

        VH(View v) {
            super(v);
            tvType = v.findViewById(R.id.tvReqType);
            tvStatus = v.findViewById(R.id.tvReqStatus);
            tvRoom = v.findViewById(R.id.tvReqRoom);
            tvTenant = v.findViewById(R.id.tvReqTenant);
            tvDepositInfo = v.findViewById(R.id.tvReqDepositInfo);
            tvNote = v.findViewById(R.id.tvReqNote);
            tvTime = v.findViewById(R.id.tvReqTime);
            layoutActions = v.findViewById(R.id.layoutReqActions);
            btnApprove = v.findViewById(R.id.btnReqApprove);
            btnReject = v.findViewById(R.id.btnReqReject);
        }
    }
}

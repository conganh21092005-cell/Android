package com.example.btl.ui.common.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.btl.R;
import com.example.btl.data.entity.Room;
import com.example.btl.util.FormatUtils;
import com.example.btl.util.ImageHelper;
import com.google.android.material.card.MaterialCardView;

import java.util.ArrayList;
import java.util.List;

public class RoomAdapter extends RecyclerView.Adapter<RoomAdapter.VH> {

    public interface OnRoomClick {
        void onClick(Room room);
    }

    private final List<Room> items = new ArrayList<>();
    private final OnRoomClick listener;

    public RoomAdapter(OnRoomClick listener) {
        this.listener = listener;
    }

    public void submitList(List<Room> list) {
        items.clear();
        if (list != null) items.addAll(list);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_room, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        Room r = items.get(position);
        Context ctx = h.itemView.getContext();

        int color = FormatUtils.roomStatusColor(ctx, r.status);
        int bgColor = FormatUtils.roomStatusBgColor(ctx, r.status);

        h.card.setStrokeColor(color);
        h.card.setCardBackgroundColor(bgColor);
        ImageHelper.loadInto(ctx, r.assetImagePath, h.imgThumb, R.drawable.bg_room_placeholder);
        h.tvName.setText(r.roomName);
        h.tvFloor.setText("Tầng " + r.floor);
        h.tvStatus.setText(FormatUtils.roomStatusLabel(r.status));
        h.tvStatus.setTextColor(color);
        h.tvPrice.setText(FormatUtils.money(r.price) + "/tháng");
        h.tvAssets.setText(r.assetsList == null || r.assetsList.isEmpty() ? "Chưa ghi tài sản" : r.assetsList);

        h.itemView.setOnClickListener(v -> listener.onClick(r));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        MaterialCardView card;
        ImageView imgThumb;
        TextView tvName, tvFloor, tvStatus, tvPrice, tvAssets;

        VH(View v) {
            super(v);
            card = v.findViewById(R.id.cardRoom);
            imgThumb = v.findViewById(R.id.imgRoomThumb);
            tvName = v.findViewById(R.id.tvRoomName);
            tvFloor = v.findViewById(R.id.tvRoomFloor);
            tvStatus = v.findViewById(R.id.tvRoomStatus);
            tvPrice = v.findViewById(R.id.tvRoomPrice);
            tvAssets = v.findViewById(R.id.tvRoomAssets);
        }
    }
}

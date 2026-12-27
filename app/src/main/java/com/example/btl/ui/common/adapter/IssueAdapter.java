package com.example.btl.ui.common.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.btl.R;
import com.example.btl.data.entity.Issue;
import com.example.btl.util.FormatUtils;
import com.example.btl.util.ImageHelper;

import java.util.ArrayList;
import java.util.List;

public class IssueAdapter extends RecyclerView.Adapter<IssueAdapter.VH> {

    public interface IssueAction {
        void onActionClick(Issue issue);
    }

    private final List<Issue> items = new ArrayList<>();
    private final boolean isLandlordMode;
    private final IssueAction action;

    public IssueAdapter(boolean isLandlordMode, IssueAction action) {
        this.isLandlordMode = isLandlordMode;
        this.action = action;
    }

    public void submitList(List<Issue> list) {
        items.clear();
        if (list != null) items.addAll(list);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_issue, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        Issue item = items.get(position);
        Context ctx = h.itemView.getContext();

        h.tvTitle.setText(item.title);
        h.tvStatus.setText(FormatUtils.issueStatusLabel(item.status));
        h.tvStatus.setTextColor(FormatUtils.issueStatusColor(ctx, item.status));
        h.tvMeta.setText(item.roomName + " - " + item.tenantName + " • " + FormatUtils.dateTime(item.createdAt));
        h.tvDesc.setText(item.description);

        if (ImageHelper.hasImage(ctx, item.imagePath)) {
            h.imgPhoto.setVisibility(View.VISIBLE);
            ImageHelper.loadInto(ctx, item.imagePath, h.imgPhoto, R.drawable.bg_room_placeholder);
            h.imgPhoto.setOnClickListener(v -> ImageHelper.showZoomDialog(ctx, item.title, item.imagePath));
        } else {
            h.imgPhoto.setVisibility(View.GONE);
            h.imgPhoto.setImageDrawable(null);
            h.imgPhoto.setOnClickListener(null);
        }

        if (item.rating > 0) {
            h.tvRating.setVisibility(View.VISIBLE);
            StringBuilder stars = new StringBuilder();
            for (int i = 1; i <= 5; i++) stars.append(i <= item.rating ? "★" : "☆");
            String cmt = (item.ratingComment != null && !item.ratingComment.isEmpty())
                    ? " - " + item.ratingComment : "";
            h.tvRating.setText("Đánh giá: " + stars + cmt);
        } else {
            h.tvRating.setVisibility(View.GONE);
        }

        if (isLandlordMode) {
            if (Issue.STATUS_COMPLETED.equals(item.status)) {
                h.btnAction.setVisibility(View.GONE);
            } else {
                h.btnAction.setVisibility(View.VISIBLE);
                h.btnAction.setText(Issue.STATUS_RECEIVED.equals(item.status)
                        ? "Chuyển: Đang sửa" : "Chuyển: Hoàn thành");
                h.btnAction.setOnClickListener(v -> action.onActionClick(item));
            }
        } else {
            // Khách thuê: chỉ hiện nút đánh giá khi sự cố đã hoàn thành và chưa đánh giá
            if (Issue.STATUS_COMPLETED.equals(item.status) && item.rating == 0) {
                h.btnAction.setVisibility(View.VISIBLE);
                h.btnAction.setText("Đánh giá (1-5★)");
                h.btnAction.setOnClickListener(v -> action.onActionClick(item));
            } else {
                h.btnAction.setVisibility(View.GONE);
            }
        }
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        TextView tvTitle, tvStatus, tvMeta, tvDesc, tvRating;
        ImageView imgPhoto;
        Button btnAction;

        VH(View v) {
            super(v);
            tvTitle = v.findViewById(R.id.tvIssueTitle);
            tvStatus = v.findViewById(R.id.tvIssueStatus);
            tvMeta = v.findViewById(R.id.tvIssueMeta);
            tvDesc = v.findViewById(R.id.tvIssueDesc);
            tvRating = v.findViewById(R.id.tvIssueRating);
            imgPhoto = v.findViewById(R.id.imgIssuePhoto);
            btnAction = v.findViewById(R.id.btnIssueAction);
        }
    }
}

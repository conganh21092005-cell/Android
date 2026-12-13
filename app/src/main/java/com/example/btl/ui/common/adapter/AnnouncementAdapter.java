package com.example.btl.ui.common.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.btl.R;
import com.example.btl.data.entity.Announcement;
import com.example.btl.util.FormatUtils;

import java.util.ArrayList;
import java.util.List;

public class AnnouncementAdapter extends RecyclerView.Adapter<AnnouncementAdapter.VH> {

    private final List<Announcement> items = new ArrayList<>();

    public void submitList(List<Announcement> list) {
        items.clear();
        if (list != null) items.addAll(list);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_announcement, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        Announcement a = items.get(position);
        h.tvTitle.setText(a.title);
        h.tvDate.setText(FormatUtils.dateTime(a.createdAt));
        h.tvContent.setText(a.content);
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        TextView tvTitle, tvDate, tvContent;

        VH(View v) {
            super(v);
            tvTitle = v.findViewById(R.id.tvNewsTitle);
            tvDate = v.findViewById(R.id.tvNewsDate);
            tvContent = v.findViewById(R.id.tvNewsContent);
        }
    }
}

package com.example.btl.ui.landlord;

import android.app.AlertDialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.btl.R;
import com.example.btl.data.entity.Announcement;
import com.example.btl.data.entity.Issue;
import com.example.btl.ui.common.adapter.AnnouncementAdapter;
import com.example.btl.ui.common.adapter.IssueAdapter;
import com.example.btl.util.FormatUtils;
import com.example.btl.util.NotificationHelper;
import com.example.btl.viewmodel.LandlordViewModel;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.tabs.TabLayout;

/**
 * Tab 4 Chủ trọ: Xử lý Sự cố sửa chữa theo 3 bước & Đăng thông báo Bảng tin khu trọ.
 */
public class LandlordIssuesFragment extends Fragment {

    private LandlordViewModel viewModel;
    private IssueAdapter issueAdapter;
    private AnnouncementAdapter announcementAdapter;
    private RecyclerView rvContent;
    private FloatingActionButton fabAdd;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_landlord_issues, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        viewModel = new ViewModelProvider(requireActivity()).get(LandlordViewModel.class);

        rvContent = view.findViewById(R.id.rvContent);
        fabAdd = view.findViewById(R.id.fabAddAnnouncement);
        TabLayout tabLayout = view.findViewById(R.id.tabLayout);

        issueAdapter = new IssueAdapter(true, this::advanceIssueStatus);
        announcementAdapter = new AnnouncementAdapter();

        rvContent.setLayoutManager(new LinearLayoutManager(requireContext()));
        rvContent.setAdapter(issueAdapter);

        tabLayout.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                if (tab.getPosition() == 0) {
                    rvContent.setAdapter(issueAdapter);
                    fabAdd.setVisibility(View.GONE);
                } else {
                    rvContent.setAdapter(announcementAdapter);
                    fabAdd.setVisibility(View.VISIBLE);
                }
            }
            @Override public void onTabUnselected(TabLayout.Tab tab) {}
            @Override public void onTabReselected(TabLayout.Tab tab) {}
        });

        fabAdd.setOnClickListener(v -> showCreateAnnouncementDialog());

        viewModel.getIssues().observe(getViewLifecycleOwner(), issueAdapter::submitList);
        viewModel.getAnnouncements().observe(getViewLifecycleOwner(), announcementAdapter::submitList);
    }

    private void advanceIssueStatus(Issue issue) {
        String nextStatus = Issue.STATUS_RECEIVED.equals(issue.status)
                ? Issue.STATUS_IN_PROGRESS
                : Issue.STATUS_COMPLETED;
        issue.status = nextStatus;
        viewModel.updateIssue(issue, ok -> {
            if (!isAdded()) return;
            String label = FormatUtils.issueStatusLabel(nextStatus);
            Toast.makeText(getContext(), "Đã cập nhật trạng thái: " + label, Toast.LENGTH_SHORT).show();
            NotificationHelper.send(requireContext(),
                    "Cập nhật sự cố " + issue.roomName,
                    issue.title + " → " + label);
        });
    }

    private void showCreateAnnouncementDialog() {
        View view = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_create_announcement, null);
        EditText edtTitle = view.findViewById(R.id.edtAnnouncementTitle);
        EditText edtContent = view.findViewById(R.id.edtAnnouncementContent);

        AlertDialog dialog = new AlertDialog.Builder(requireContext())
                .setTitle("Đăng bảng tin khu trọ")
                .setView(view)
                .setPositiveButton("Đăng ngay", null)
                .setNegativeButton("Hủy", null)
                .create();

        dialog.setOnShowListener(d -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String title = edtTitle.getText().toString().trim();
            String content = edtContent.getText().toString().trim();
            if (title.isEmpty()) {
                edtTitle.setError("Vui lòng nhập tiêu đề");
                edtTitle.requestFocus();
                return;
            }
            if (content.isEmpty()) {
                edtContent.setError("Vui lòng nhập nội dung");
                edtContent.requestFocus();
                return;
            }
            Announcement a = new Announcement(1, title, content, System.currentTimeMillis());
            viewModel.createAnnouncement(a, ok -> {
                if (!isAdded()) return;
                Toast.makeText(getContext(), "Đã đăng bảng tin!", Toast.LENGTH_SHORT).show();
                NotificationHelper.send(requireContext(), "Thông báo khu trọ: " + title, content);
                dialog.dismiss();
            });
        }));
        dialog.show();
    }
}

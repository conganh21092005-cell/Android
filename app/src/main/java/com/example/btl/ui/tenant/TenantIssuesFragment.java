package com.example.btl.ui.tenant;

import android.app.AlertDialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.RatingBar;
import android.widget.TextView;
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
import com.example.btl.data.entity.Issue;
import com.example.btl.ui.common.adapter.IssueAdapter;
import com.example.btl.util.ImageHelper;
import com.example.btl.util.SessionManager;
import com.example.btl.viewmodel.TenantViewModel;

/**
 * Tab 3 Khách thuê: Gửi yêu cầu sửa chữa sự cố kèm ảnh chụp Camera, theo dõi 3 trạng thái & đánh giá 1-5 sao.
 */
public class TenantIssuesFragment extends Fragment {

    private TenantViewModel viewModel;
    private SessionManager session;
    private Contract myContract;

    private String issuePhotoPath = "";
    private View activePreviewContainer;
    private ImageView activePreview;

    private final ActivityResultLauncher<Void> issueCameraLauncher = registerForActivityResult(
            new ActivityResultContracts.TakePicturePreview(),
            bitmap -> {
                if (bitmap != null && getContext() != null) {
                    String saved = ImageHelper.saveBitmap(getContext(), bitmap, "issue");
                    if (!saved.isEmpty()) {
                        issuePhotoPath = saved;
                        refreshIssuePhotoPreview();
                    }
                }
            }
    );

    private final ActivityResultLauncher<String> issueGalleryLauncher = registerForActivityResult(
            new ActivityResultContracts.GetContent(),
            uri -> {
                if (uri != null && getContext() != null) {
                    String saved = ImageHelper.copyFromUri(getContext(), uri, "issue");
                    if (!saved.isEmpty()) {
                        issuePhotoPath = saved;
                        refreshIssuePhotoPreview();
                    } else {
                        Toast.makeText(getContext(), "Không thể đọc ảnh đã chọn!", Toast.LENGTH_SHORT).show();
                    }
                }
            }
    );

    private void refreshIssuePhotoPreview() {
        if (activePreviewContainer == null || activePreview == null || getContext() == null) return;
        if (ImageHelper.hasImage(getContext(), issuePhotoPath)) {
            activePreviewContainer.setVisibility(View.VISIBLE);
            ImageHelper.loadInto(getContext(), issuePhotoPath, activePreview, R.drawable.bg_room_placeholder);
            activePreview.setOnClickListener(v ->
                    ImageHelper.showZoomDialog(requireContext(), "Ảnh minh họa sự cố", issuePhotoPath));
        } else {
            activePreviewContainer.setVisibility(View.GONE);
            activePreview.setImageDrawable(null);
            activePreview.setOnClickListener(null);
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_list_fab, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        viewModel = new ViewModelProvider(requireActivity()).get(TenantViewModel.class);
        session = new SessionManager(requireContext());

        TextView tvEmpty = view.findViewById(R.id.tvEmptyHint);
        RecyclerView rv = view.findViewById(R.id.rvList);

        IssueAdapter adapter = new IssueAdapter(false, this::showRateDialog);
        rv.setLayoutManager(new LinearLayoutManager(requireContext()));
        rv.setAdapter(adapter);

        view.findViewById(R.id.fabAdd).setOnClickListener(v -> showCreateIssueDialog());

        viewModel.getMyContract(session.getUserId()).observe(getViewLifecycleOwner(), c -> myContract = c);
        viewModel.getMyIssues(session.getUserId()).observe(getViewLifecycleOwner(), list -> {
            adapter.submitList(list);
            tvEmpty.setText("Chưa có báo cáo sự cố nào. Bấm + để gửi yêu cầu sửa chữa.");
            tvEmpty.setVisibility(list == null || list.isEmpty() ? View.VISIBLE : View.GONE);
        });
    }

    private void showCreateIssueDialog() {
        issuePhotoPath = "";
        View view = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_create_issue, null);
        EditText edtTitle = view.findViewById(R.id.edtIssueTitle);
        EditText edtDesc = view.findViewById(R.id.edtIssueDesc);
        activePreviewContainer = view.findViewById(R.id.layoutIssuePhotoPreview);
        activePreview = view.findViewById(R.id.imgIssuePreview);
        refreshIssuePhotoPreview();

        view.findViewById(R.id.btnPickIssuePhoto).setOnClickListener(v -> issueGalleryLauncher.launch("image/*"));
        view.findViewById(R.id.btnTakeIssuePhoto).setOnClickListener(v -> issueCameraLauncher.launch(null));
        view.findViewById(R.id.btnRemoveIssuePhoto).setOnClickListener(v -> {
            issuePhotoPath = "";
            refreshIssuePhotoPreview();
        });

        AlertDialog dialog = new AlertDialog.Builder(requireContext())
                .setTitle("Báo cáo sự cố / yêu cầu sửa chữa")
                .setView(view)
                .setPositiveButton("Gửi yêu cầu", null)
                .setNegativeButton("Hủy", null)
                .create();

        dialog.setOnShowListener(d -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String title = edtTitle.getText().toString().trim();
            String desc = edtDesc.getText().toString().trim();
            if (title.isEmpty()) {
                edtTitle.setError("Vui lòng nhập tiêu đề sự cố");
                edtTitle.requestFocus();
                return;
            }
            int roomId = myContract != null ? myContract.roomId : 0;
            String roomName = myContract != null ? myContract.roomName : "Phòng chung";

            Issue issue = new Issue(
                    roomId, roomName, session.getUserId(), session.getFullName(),
                    title, desc, issuePhotoPath, Issue.STATUS_RECEIVED, 0, System.currentTimeMillis()
            );
            viewModel.createIssue(issue, ok -> {
                if (!isAdded()) return;
                Toast.makeText(getContext(), "Đã gửi báo cáo sự cố tới chủ trọ!", Toast.LENGTH_SHORT).show();
                dialog.dismiss();
            });
        }));
        dialog.setOnDismissListener(d -> {
            activePreviewContainer = null;
            activePreview = null;
        });
        dialog.show();
    }

    private void showRateDialog(Issue issue) {
        View view = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_rate_issue, null);
        RatingBar ratingBar = view.findViewById(R.id.ratingBar);
        EditText edtComment = view.findViewById(R.id.edtRatingComment);

        new AlertDialog.Builder(requireContext())
                .setTitle("Đánh giá sửa chữa: " + issue.title)
                .setView(view)
                .setPositiveButton("Gửi đánh giá", (d, w) -> {
                    int stars = Math.max(1, Math.round(ratingBar.getRating()));
                    String cmt = edtComment.getText().toString().trim();
                    viewModel.rateIssue(issue, stars, cmt, ok -> {
                        if (!isAdded()) return;
                        Toast.makeText(getContext(), "Cảm ơn bạn đã đánh giá " + stars + " sao!", Toast.LENGTH_SHORT).show();
                    });
                })
                .setNegativeButton("Hủy", null)
                .show();
    }
}

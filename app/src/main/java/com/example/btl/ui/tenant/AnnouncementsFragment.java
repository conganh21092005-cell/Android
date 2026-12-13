package com.example.btl.ui.tenant;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.btl.R;
import com.example.btl.ui.common.adapter.AnnouncementAdapter;
import com.example.btl.viewmodel.TenantViewModel;

/**
 * Tab 4 Khách thuê: Xem bảng tin & thông báo mới từ Chủ trọ.
 */
public class AnnouncementsFragment extends Fragment {

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_list_fab, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        TenantViewModel viewModel = new ViewModelProvider(requireActivity()).get(TenantViewModel.class);

        view.findViewById(R.id.fabAdd).setVisibility(View.GONE);
        TextView tvEmpty = view.findViewById(R.id.tvEmptyHint);
        RecyclerView rv = view.findViewById(R.id.rvList);

        AnnouncementAdapter adapter = new AnnouncementAdapter();
        rv.setLayoutManager(new LinearLayoutManager(requireContext()));
        rv.setAdapter(adapter);

        viewModel.getAnnouncements().observe(getViewLifecycleOwner(), list -> {
            adapter.submitList(list);
            tvEmpty.setText("Chưa có thông báo nào từ chủ trọ.");
            tvEmpty.setVisibility(list == null || list.isEmpty() ? View.VISIBLE : View.GONE);
        });
    }
}

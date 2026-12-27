package com.example.btl.ui.landlord;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.example.btl.R;
import com.example.btl.ui.auth.LoginActivity;
import com.example.btl.util.NotificationHelper;
import com.example.btl.util.SessionManager;
import com.example.btl.viewmodel.LandlordViewModel;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.badge.BadgeDrawable;
import com.google.android.material.bottomnavigation.BottomNavigationView;

public class LandlordMainActivity extends AppCompatActivity {

    private SessionManager session;
    private MaterialToolbar toolbar;
    private int lastNotifiedPendingCount = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main_container);

        session = new SessionManager(this);
        LandlordViewModel viewModel = new ViewModelProvider(this).get(LandlordViewModel.class);

        toolbar = findViewById(R.id.toolbar);
        WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView())
                .setAppearanceLightStatusBars(false);
        ViewCompat.setOnApplyWindowInsetsListener(toolbar, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.statusBars());
            v.setPadding(v.getPaddingLeft(), bars.top, v.getPaddingRight(), v.getPaddingBottom());
            return insets;
        });
        toolbar.setTitle("Chủ trọ: " + session.getFullName());
        toolbar.inflateMenu(R.menu.menu_top_logout);
        toolbar.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == R.id.action_logout) {
                session.logout();
                startActivity(new Intent(this, LoginActivity.class));
                finish();
                return true;
            }
            return false;
        });

        BottomNavigationView bottomNav = findViewById(R.id.bottomNav);
        bottomNav.inflateMenu(R.menu.menu_landlord_nav);
        bottomNav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_rooms) {
                openFragment(new RoomsFragment(), "Quản lý phòng & khu trọ");
            } else if (id == R.id.nav_contracts) {
                openFragment(new ContractsFragment(), "Hợp đồng & Yêu cầu khách thuê");
            } else if (id == R.id.nav_invoices) {
                openFragment(new InvoicesFragment(), "Chốt điện nước & Hóa đơn");
            } else if (id == R.id.nav_issues) {
                openFragment(new LandlordIssuesFragment(), "Sự cố & Bảng tin");
            } else if (id == R.id.nav_stats) {
                openFragment(new StatsFragment(), "Thống kê & Công nợ");
            }
            return true;
        });

        // Hiển thị badge số yêu cầu chờ duyệt trên tab Hợp đồng và gửi thông báo cho chủ trọ
        viewModel.getPendingRoomRequestCount().observe(this, count -> {
            int pending = count != null ? count : 0;
            if (pending > 0) {
                BadgeDrawable badge = bottomNav.getOrCreateBadge(R.id.nav_contracts);
                badge.setVisible(true);
                badge.setNumber(pending);
                if (pending > lastNotifiedPendingCount) {
                    String msg = "Bạn có " + pending + " yêu cầu thuê / chuyển / rời phòng đang chờ duyệt trong mục Hợp đồng.";
                    NotificationHelper.send(this, "Thông báo yêu cầu từ khách thuê", msg);
                    Toast.makeText(this, msg, Toast.LENGTH_LONG).show();
                }
            } else {
                bottomNav.removeBadge(R.id.nav_contracts);
            }
            lastNotifiedPendingCount = pending;
        });

        if (savedInstanceState == null) {
            bottomNav.setSelectedItemId(R.id.nav_rooms);
        }
    }

    private void openFragment(Fragment fragment, String subtitle) {
        toolbar.setSubtitle(subtitle);
        getSupportFragmentManager().beginTransaction()
                .replace(R.id.fragmentContainer, fragment)
                .commit();
    }
}

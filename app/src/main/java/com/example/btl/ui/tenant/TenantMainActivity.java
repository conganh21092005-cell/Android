package com.example.btl.ui.tenant;

import android.content.Intent;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;

import com.example.btl.R;
import com.example.btl.ui.auth.LoginActivity;
import com.example.btl.util.SessionManager;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.bottomnavigation.BottomNavigationView;

public class TenantMainActivity extends AppCompatActivity {

    private SessionManager session;
    private MaterialToolbar toolbar;
    private BottomNavigationView bottomNav;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main_container);

        session = new SessionManager(this);
        toolbar = findViewById(R.id.toolbar);
        toolbar.setTitle("Khách thuê: " + session.getFullName());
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

        bottomNav = findViewById(R.id.bottomNav);
        bottomNav.inflateMenu(R.menu.menu_tenant_nav);
        bottomNav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_tenant_home) {
                openFragment(new TenantHomeFragment(), "Thông tin phòng & hợp đồng");
            } else if (id == R.id.nav_tenant_rooms) {
                openFragment(new TenantRoomsFragment(), "Danh sách tất cả phòng trọ");
            } else if (id == R.id.nav_tenant_invoices) {
                openFragment(new TenantInvoicesFragment(), "Hóa đơn & Thanh toán VietQR");
            } else if (id == R.id.nav_tenant_issues) {
                openFragment(new TenantIssuesFragment(), "Báo cáo sự cố & Đánh giá");
            } else if (id == R.id.nav_tenant_news) {
                openFragment(new AnnouncementsFragment(), "Bảng tin khu trọ");
            }
            return true;
        });

        if (savedInstanceState == null) {
            bottomNav.setSelectedItemId(R.id.nav_tenant_home);
        }
    }

    public void openRoomsTab() {
        if (bottomNav != null) {
            bottomNav.setSelectedItemId(R.id.nav_tenant_rooms);
        }
    }

    private void openFragment(Fragment fragment, String subtitle) {
        toolbar.setSubtitle(subtitle);
        getSupportFragmentManager().beginTransaction()
                .replace(R.id.fragmentContainer, fragment)
                .commit();
    }
}

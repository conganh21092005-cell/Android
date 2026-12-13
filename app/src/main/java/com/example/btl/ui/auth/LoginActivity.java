package com.example.btl.ui.auth;

import android.Manifest;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.ViewModelProvider;

import com.example.btl.R;
import com.example.btl.data.AppDatabase;
import com.example.btl.data.entity.User;
import com.example.btl.ui.landlord.LandlordMainActivity;
import com.example.btl.ui.tenant.TenantMainActivity;
import com.example.btl.util.SessionManager;
import com.example.btl.util.ValidationUtils;
import com.example.btl.viewmodel.AuthViewModel;

public class LoginActivity extends AppCompatActivity {

    private AuthViewModel viewModel;
    private SessionManager session;
    private EditText edtPhone, edtPassword;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Khởi tạo sẵn CSDL + dữ liệu mẫu
        AppDatabase.getInstance(this);
        session = new SessionManager(this);

        // Nếu đã đăng nhập trước đó -> vào thẳng màn hình theo vai trò
        if (session.isLoggedIn()) {
            goToHome();
            return;
        }

        setContentView(R.layout.activity_login);
        requestNotificationPermission();

        viewModel = new ViewModelProvider(this).get(AuthViewModel.class);
        edtPhone = findViewById(R.id.edtPhone);
        edtPassword = findViewById(R.id.edtPassword);

        findViewById(R.id.btnLogin).setOnClickListener(v -> doLogin());
        findViewById(R.id.btnRegister).setOnClickListener(v -> showRegisterDialog());

        // Nút điền nhanh để dễ demo 2 vai trò
        findViewById(R.id.btnQuickLandlord).setOnClickListener(v -> {
            edtPhone.setText("admin");
            edtPassword.setText("123456");
            doLogin();
        });
        findViewById(R.id.btnQuickTenant).setOnClickListener(v -> {
            edtPhone.setText("0912345678");
            edtPassword.setText("123456");
            doLogin();
        });
    }

    private void doLogin() {
        String account = edtPhone.getText().toString().trim();
        String pass = edtPassword.getText().toString().trim();
        if (account.isEmpty() || pass.isEmpty()) {
            Toast.makeText(this, "Vui lòng nhập tên đăng nhập và mật khẩu", Toast.LENGTH_SHORT).show();
            return;
        }
        viewModel.login(account, pass, user -> {
            if (user == null) {
                Toast.makeText(this, "Sai tên đăng nhập hoặc mật khẩu!", Toast.LENGTH_SHORT).show();
            } else {
                session.saveUser(user);
                goToHome();
            }
        });
    }

    private void showRegisterDialog() {
        View view = LayoutInflater.from(this).inflate(R.layout.dialog_register, null);
        EditText edtUsername = view.findViewById(R.id.edtRegUsername);
        EditText edtEmail = view.findViewById(R.id.edtRegEmail);
        EditText edtPass = view.findViewById(R.id.edtRegPass);

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("Đăng ký tài khoản khách thuê")
                .setView(view)
                .setPositiveButton("Đăng ký", null)
                .setNegativeButton("Hủy", null)
                .create();
        dialog.setCanceledOnTouchOutside(false);

        dialog.setOnShowListener(d -> {
            View btnRegister = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
            btnRegister.setOnClickListener(v -> {
                String username = edtUsername.getText().toString().trim();
                String email = edtEmail.getText().toString().trim();
                String pass = edtPass.getText().toString().trim();

                edtUsername.setError(null);
                edtEmail.setError(null);
                edtPass.setError(null);

                EditText firstEmpty = null;
                if (username.isEmpty()) {
                    edtUsername.setError("Vui lòng nhập tên đăng nhập");
                    firstEmpty = edtUsername;
                }
                if (email.isEmpty()) {
                    edtEmail.setError("Vui lòng nhập email");
                    if (firstEmpty == null) firstEmpty = edtEmail;
                }
                if (pass.isEmpty()) {
                    edtPass.setError("Vui lòng nhập mật khẩu");
                    if (firstEmpty == null) firstEmpty = edtPass;
                }

                if (firstEmpty != null) {
                    firstEmpty.requestFocus();
                    Toast.makeText(this, "Vui lòng nhập đầy đủ thông tin", Toast.LENGTH_SHORT).show();
                    return;
                }

                EditText firstInvalid = null;
                String firstErrorMsg = null;

                String usernameErr = ValidationUtils.validateUsername(username);
                if (usernameErr != null) {
                    edtUsername.setError(usernameErr);
                    firstInvalid = edtUsername;
                    firstErrorMsg = usernameErr;
                }

                String emailErr = ValidationUtils.validateEmail(email);
                if (emailErr != null) {
                    edtEmail.setError(emailErr);
                    if (firstInvalid == null) {
                        firstInvalid = edtEmail;
                        firstErrorMsg = emailErr;
                    }
                }

                String passErr = ValidationUtils.validatePassword(pass);
                if (passErr != null) {
                    edtPass.setError(passErr);
                    if (firstInvalid == null) {
                        firstInvalid = edtPass;
                        firstErrorMsg = passErr;
                    }
                }

                if (firstInvalid != null) {
                    firstInvalid.requestFocus();
                    Toast.makeText(this, firstErrorMsg, Toast.LENGTH_LONG).show();
                    return;
                }

                btnRegister.setEnabled(false);
                User newUser = new User(username, "", pass, email, User.ROLE_TENANT, "", "", "");
                newUser.username = username;
                viewModel.register(newUser, error -> {
                    btnRegister.setEnabled(true);
                    if (error != null) {
                        if (error.toLowerCase().contains("email")) {
                            edtEmail.setError(error);
                            edtEmail.requestFocus();
                        } else {
                            edtUsername.setError(error);
                            edtUsername.requestFocus();
                        }
                        Toast.makeText(this, error, Toast.LENGTH_SHORT).show();
                    } else {
                        Toast.makeText(this, "Đăng ký thành công! Hãy đăng nhập.", Toast.LENGTH_SHORT).show();
                        this.edtPhone.setText(username);
                        this.edtPassword.setText(pass);
                        dialog.dismiss();
                    }
                });
            });
        });

        dialog.show();
    }

    private void goToHome() {
        Intent intent = session.isLandlord()
                ? new Intent(this, LandlordMainActivity.class)
                : new Intent(this, TenantMainActivity.class);
        startActivity(intent);
        finish();
    }

    private void requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this,
                        new String[]{Manifest.permission.POST_NOTIFICATIONS}, 100);
            }
        }
    }
}

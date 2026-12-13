package com.example.btl.data.entity;

import androidx.room.Entity;
import androidx.room.Ignore;
import androidx.room.PrimaryKey;

@Entity(tableName = "users")
public class User {
    public static final String ROLE_LANDLORD = "LANDLORD";
    public static final String ROLE_TENANT = "TENANT";

    @PrimaryKey(autoGenerate = true)
    public int id;

    public String username;
    public String fullName;
    public String phone;
    public String password;
    public String email;
    public String role; // LANDLORD hoặc TENANT
    public String cccdFrontPath;
    public String cccdBackPath;
    public String bankId;          // VD: MB, VCB, TCB (dùng cho VietQR)
    public String bankAccount;     // Số tài khoản nhận tiền của chủ trọ
    public String bankAccountName; // Tên chủ tài khoản

    public User() {}

    @Ignore
    public User(String fullName, String phone, String password, String email, String role,
                String bankId, String bankAccount, String bankAccountName) {
        this.username = phone;
        this.fullName = fullName;
        this.phone = phone;
        this.password = password;
        this.email = email;
        this.role = role;
        this.bankId = bankId;
        this.bankAccount = bankAccount;
        this.bankAccountName = bankAccountName;
    }
}

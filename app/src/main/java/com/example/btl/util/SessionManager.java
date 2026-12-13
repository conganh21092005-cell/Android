package com.example.btl.util;

import android.content.Context;
import android.content.SharedPreferences;

import com.example.btl.data.entity.User;

public class SessionManager {
    private static final String PREF_NAME = "btl_session";
    private static final String KEY_USER_ID = "user_id";
    private static final String KEY_ROLE = "role";
    private static final String KEY_NAME = "full_name";
    private static final String KEY_PHONE = "phone";
    private static final String KEY_EMAIL = "email";

    private final SharedPreferences prefs;

    public SessionManager(Context context) {
        prefs = context.getApplicationContext().getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    public void saveUser(User user) {
        prefs.edit()
                .putInt(KEY_USER_ID, user.id)
                .putString(KEY_ROLE, user.role)
                .putString(KEY_NAME, user.fullName)
                .putString(KEY_PHONE, user.phone == null ? "" : user.phone)
                .putString(KEY_EMAIL, user.email == null ? "" : user.email)
                .apply();
    }

    public boolean isLoggedIn() {
        return getUserId() > 0;
    }

    public int getUserId() {
        return prefs.getInt(KEY_USER_ID, -1);
    }

    public String getRole() {
        return prefs.getString(KEY_ROLE, "");
    }

    public String getFullName() {
        return prefs.getString(KEY_NAME, "");
    }

    public String getPhone() {
        return prefs.getString(KEY_PHONE, "");
    }

    public String getEmail() {
        return prefs.getString(KEY_EMAIL, "");
    }

    public boolean isLandlord() {
        return User.ROLE_LANDLORD.equals(getRole());
    }

    public void logout() {
        prefs.edit().clear().apply();
    }
}

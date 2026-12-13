package com.example.btl.viewmodel;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;

import com.example.btl.data.AppRepository;
import com.example.btl.data.entity.User;

public class AuthViewModel extends AndroidViewModel {
    private final AppRepository repo;

    public AuthViewModel(@NonNull Application application) {
        super(application);
        repo = new AppRepository(application);
    }

    public void login(String phone, String password, AppRepository.Callback<User> cb) {
        repo.login(phone, password, cb);
    }

    public void register(User user, AppRepository.Callback<String> cb) {
        repo.register(user, cb);
    }
}

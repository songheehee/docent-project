package com.scsa.docent.ui.home;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.scsa.docent.di.ServiceLocator;
import com.scsa.docent.data.model.Hall;
import com.scsa.docent.data.model.User;
import com.scsa.docent.ui.common.LiveDataCallback;

import java.util.List;

public class HomeViewModel extends ViewModel {
    private final MutableLiveData<User> user = new MutableLiveData<>();
    private final MutableLiveData<List<Hall>> halls = new MutableLiveData<>();
    private final MutableLiveData<String> error = new MutableLiveData<>();

    public LiveData<User> getUser() {
        return user;
    }

    public LiveData<List<Hall>> getHalls() {
        return halls;
    }

    public LiveData<String> getError() {
        return error;
    }

    public void load() {
        error.setValue(null);
        ServiceLocator.userRepository().getMe(new LiveDataCallback<>(user, error));
        ServiceLocator.hallRepository().getMyHalls(new LiveDataCallback<>(halls, error));
    }
}

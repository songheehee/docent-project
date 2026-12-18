package com.scsa.docent.ui.my;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.scsa.docent.data.model.Hall;
import com.scsa.docent.di.ServiceLocator;
import com.scsa.docent.ui.common.LiveDataCallback;

import java.util.List;

public class MyHallsViewModel extends ViewModel {
    String selectedHallId;

    private final MutableLiveData<List<Hall>> halls = new MutableLiveData<>();
    private final MutableLiveData<String> error = new MutableLiveData<>();

    LiveData<List<Hall>> getHalls() {
        return halls;
    }

    LiveData<String> getError() {
        return error;
    }

    void load() {
        error.setValue(null);
        ServiceLocator.hallRepository().getMyHalls(new LiveDataCallback<>(halls, error));
    }
}

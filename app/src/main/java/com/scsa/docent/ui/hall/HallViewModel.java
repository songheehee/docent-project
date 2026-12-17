package com.scsa.docent.ui.hall;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.scsa.docent.di.ServiceLocator;
import com.scsa.docent.data.model.Exhibit;
import com.scsa.docent.data.model.Hall;
import com.scsa.docent.data.model.Member;
import com.scsa.docent.ui.common.GuideSample;
import com.scsa.docent.ui.common.LiveDataCallback;

import java.util.List;

public class HallViewModel extends ViewModel {
    private final MutableLiveData<Hall> hall = new MutableLiveData<>();
    private final MutableLiveData<List<Exhibit>> exhibits = new MutableLiveData<>();
    private final MutableLiveData<String> error = new MutableLiveData<>();
    private final MutableLiveData<List<Member>> members = new MutableLiveData<>();

    LiveData<List<Member>> getMembers() {
        return members;
    }

    public LiveData<Hall> getHall() {
        return hall;
    }

    public LiveData<List<Exhibit>> getExhibits() {
        return exhibits;
    }

    public LiveData<String> getError() {
        return error;
    }

    public void load(String hallId) {
        if (GuideSample.is(hallId)) {
            hall.setValue(GuideSample.hall());
            exhibits.setValue(GuideSample.exhibits());
            return;
        }
        ServiceLocator.hallRepository().getHall(hallId, new LiveDataCallback<>(hall, error));
        ServiceLocator.hallRepository().getMembers(hallId, new LiveDataCallback<>(members, error));
        ServiceLocator.exhibitRepository().getExhibits(hallId, new LiveDataCallback<>(exhibits, error));
    }
}

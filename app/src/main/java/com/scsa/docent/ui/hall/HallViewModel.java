package com.scsa.docent.ui.hall;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.scsa.docent.di.ServiceLocator;
import com.scsa.docent.data.model.Exhibit;
import com.scsa.docent.data.model.Hall;
import com.scsa.docent.data.model.User;
import com.scsa.docent.data.model.Memory;
import com.scsa.docent.ui.common.LiveDataCallback;

import java.util.List;

public class HallViewModel extends ViewModel {
    private final MutableLiveData<User> me = new MutableLiveData<>();
    private final MutableLiveData<Hall> hall = new MutableLiveData<>();
    private final MutableLiveData<List<Exhibit>> exhibits = new MutableLiveData<>();
    private final MutableLiveData<List<Memory>> memories = new MutableLiveData<>();
    private final MutableLiveData<String> error = new MutableLiveData<>();

    /** 다른 화면에 다녀와도 보던 탭과 펼친 사람을 유지한다. */
    boolean voicesTabSelected;
    String expandedVoice;

    public LiveData<User> getMe() {
        return me;
    }

    public LiveData<Hall> getHall() {
        return hall;
    }

    public LiveData<List<Exhibit>> getExhibits() {
        return exhibits;
    }

    public LiveData<List<Memory>> getMemories() {
        return memories;
    }

    public LiveData<String> getError() {
        return error;
    }

    public void load(String hallId) {
        ServiceLocator.userRepository().getMe(new LiveDataCallback<>(me, error));
        ServiceLocator.hallRepository().getHall(hallId, new LiveDataCallback<>(hall, error));
        ServiceLocator.exhibitRepository().getExhibits(hallId, new LiveDataCallback<>(exhibits, error));
        ServiceLocator.memoryRepository().getHallMemories(hallId, new LiveDataCallback<>(memories, error));
    }
}

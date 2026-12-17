package com.scsa.docent.ui.record;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.scsa.docent.data.model.Exhibit;
import com.scsa.docent.data.model.Hall;
import com.scsa.docent.data.repository.ResultCallback;
import com.scsa.docent.di.ServiceLocator;

/** 전시품이 있는 전시관에서 쓰는 내 호칭. 정하지 않았거나 불러오지 못하면 값이 없고, 화면은 기본 호칭을 보여준다. */
final class HallNickname {
    private final MutableLiveData<String> nickname = new MutableLiveData<>();
    private boolean loaded;

    LiveData<String> get() {
        return nickname;
    }

    void load(String exhibitId) {
        if (loaded) return;
        loaded = true;
        ServiceLocator.exhibitRepository().getExhibit(exhibitId, new ResultCallback<>() {
            @Override
            public void onSuccess(Exhibit exhibit) {
                loadHall(exhibit.getHallId());
            }

            @Override
            public void onError(Exception e) {
                loaded = false;
            }
        });
    }

    private void loadHall(String hallId) {
        ServiceLocator.hallRepository().getHall(hallId, new ResultCallback<>() {
            @Override
            public void onSuccess(Hall hall) {
                nickname.setValue(hall.getMyNickname());
            }

            @Override
            public void onError(Exception e) {
                loaded = false;
            }
        });
    }
}

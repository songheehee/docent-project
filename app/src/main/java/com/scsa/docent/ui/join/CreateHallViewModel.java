package com.scsa.docent.ui.join;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.SavedStateHandle;

import com.scsa.docent.R;
import com.scsa.docent.data.model.Hall;
import com.scsa.docent.data.repository.ResultCallback;
import com.scsa.docent.di.ServiceLocator;
import com.scsa.docent.ui.common.HallColors;
import com.scsa.docent.util.UiUtil;

public class CreateHallViewModel extends AndroidViewModel {
    /** 고른 표지 색. 화면을 돌려도 남는다 */
    final MutableLiveData<String> color;
    private final MutableLiveData<Boolean> saving = new MutableLiveData<>(false);
    private final MutableLiveData<Hall> created = new MutableLiveData<>();
    private final MutableLiveData<String> error = new MutableLiveData<>();

    public CreateHallViewModel(@NonNull Application app, @NonNull SavedStateHandle state) {
        super(app);
        color = state.getLiveData("color", HallColors.KEYS.get(0));
    }

    LiveData<Boolean> getSaving() {
        return saving;
    }

    LiveData<Hall> getCreated() {
        return created;
    }

    LiveData<String> getError() {
        return error;
    }

    /** @param nickname 이 전시관에서의 호칭. null 이면 기본 호칭 */
    void save(String name, String nickname) {
        if (Boolean.TRUE.equals(saving.getValue())) return;
        if (name.isEmpty()) {
            error.setValue(getApplication().getString(R.string.create_need_name));
            return;
        }
        error.setValue(null);
        saving.setValue(true);
        ServiceLocator.hallRepository().createHall(name, nickname, color.getValue(), new ResultCallback<>() {
            @Override
            public void onSuccess(Hall hall) {
                created.setValue(hall);
            }

            @Override
            public void onError(Exception e) {
                saving.setValue(false);
                error.setValue(UiUtil.message(getApplication(), e));
            }
        });
    }
}

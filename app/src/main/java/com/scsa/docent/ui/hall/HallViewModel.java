package com.scsa.docent.ui.hall;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.SavedStateHandle;
import androidx.lifecycle.ViewModel;

import com.scsa.docent.di.ServiceLocator;
import com.scsa.docent.data.model.Exhibit;
import com.scsa.docent.data.model.Hall;
import com.scsa.docent.data.repository.ResultCallback;
import com.scsa.docent.data.model.Member;
import com.scsa.docent.ui.common.GuideSample;
import com.scsa.docent.ui.common.LiveDataCallback;

import java.util.List;

public class HallViewModel extends ViewModel {
    private final SavedStateHandle state;

    public HallViewModel(SavedStateHandle state) {
        this.state = state;
    }

    boolean takeInviteRequest() {
        if (!Boolean.TRUE.equals(state.get("showInviteOnCreate"))) return false;
        state.set("showInviteOnCreate", false);
        return true;
    }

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

    private final MutableLiveData<Boolean> regenerating = new MutableLiveData<>(false);

    LiveData<Boolean> getRegenerating() {
        return regenerating;
    }

    /** 초대 코드 창 안에서 보여 줄 오류. 전시관 화면의 오류와 따로 둔다 */
    private final MutableLiveData<String> inviteError = new MutableLiveData<>();

    LiveData<String> getInviteError() {
        return inviteError;
    }

    void clearInviteError() {
        inviteError.setValue(null);
    }

    void regenerateCode() {
        Hall current = hall.getValue();
        if (current == null || !current.isAdmin() || Boolean.TRUE.equals(regenerating.getValue())) return;
        regenerating.setValue(true);
        inviteError.setValue(null);
        ServiceLocator.hallRepository().regenerateInviteCode(current.getId(), new ResultCallback<>() {
            @Override
            public void onSuccess(Hall updated) {
                regenerating.setValue(false);
                hall.setValue(updated);
            }

            @Override
            public void onError(Exception e) {
                regenerating.setValue(false);
                inviteError.setValue(e.getMessage());
            }
        });
    }

    public LiveData<List<Exhibit>> getExhibits() {
        return exhibits;
    }

    public LiveData<String> getError() {
        return error;
    }

    public void load(String hallId) {
        error.setValue(null);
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

package com.scsa.docent.ui.join;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.scsa.docent.data.model.Hall;
import com.scsa.docent.data.model.HallRequests.InvitePreview;
import com.scsa.docent.data.repository.ResultCallback;
import com.scsa.docent.di.ServiceLocator;
import com.scsa.docent.util.UiUtil;

public class JoinHallViewModel extends AndroidViewModel {
    private static final int CODE_LENGTH = 6;

    private final MutableLiveData<InvitePreview> preview = new MutableLiveData<>();
    private final MutableLiveData<Boolean> joining = new MutableLiveData<>(false);
    private final MutableLiveData<String> joinedHallId = new MutableLiveData<>();
    private final MutableLiveData<String> error = new MutableLiveData<>();
    private final MutableLiveData<String> lookupError = new MutableLiveData<>();

    LiveData<String> getLookupError() {
        return lookupError;
    }

    void retryLookup() {
        lookupError.setValue(null);
        if (code.length() == CODE_LENGTH) lookup(code);
    }

    private String code = "";

    public JoinHallViewModel(@NonNull Application app) {
        super(app);
    }

    /** 코드로 찾은 전시관. 아직 못 찾았으면 null. */
    LiveData<InvitePreview> getPreview() {
        return preview;
    }

    LiveData<Boolean> getJoining() {
        return joining;
    }

    LiveData<String> getJoinedHallId() {
        return joinedHallId;
    }

    LiveData<String> getError() {
        return error;
    }

    /** 여섯 자리를 모두 적으면 바로 전시관을 찾는다. */
    void setCode(String entered) {
        if (entered.equals(code)) return;
        code = entered;
        preview.setValue(null);
        error.setValue(null);
        lookupError.setValue(null);
        if (entered.length() == CODE_LENGTH) lookup(entered);
    }

    private void lookup(String entered) {
        ServiceLocator.hallRepository().findInvite(entered, new ResultCallback<>() {
            @Override
            public void onSuccess(InvitePreview found) {
                // 찾는 동안 코드를 고쳤으면 버린다
                if (entered.equals(code)) preview.setValue(found);
            }

            @Override
            public void onError(Exception e) {
                if (!entered.equals(code)) return;
                String message = UiUtil.message(getApplication(), e);
                if (message.equals(getApplication().getString(com.scsa.docent.R.string.error_network))) {
                    lookupError.setValue(message);
                } else {
                    error.setValue(message);
                }
            }
        });
    }

    /**
     * 이미 구성원이면 참여하지 않고 전시관만 연다.
     * @param nickname 이 전시관에서의 호칭. null 이면 기본 호칭
     */
    void join(String nickname) {
        InvitePreview found = preview.getValue();
        if (found == null || Boolean.TRUE.equals(joining.getValue())) return;
        if (found.isAlreadyMember()) {
            joinedHallId.setValue(found.getHallId());
            return;
        }
        error.setValue(null);
        joining.setValue(true);
        ServiceLocator.hallRepository().joinHall(code, nickname, new ResultCallback<>() {
            @Override
            public void onSuccess(Hall hall) {
                joinedHallId.setValue(hall.getId());
            }

            @Override
            public void onError(Exception e) {
                joining.setValue(false);
                error.setValue(UiUtil.message(getApplication(), e));
            }
        });
    }
}

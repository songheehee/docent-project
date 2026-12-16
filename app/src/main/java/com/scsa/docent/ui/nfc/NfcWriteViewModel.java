package com.scsa.docent.ui.nfc;

import android.nfc.Tag;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.scsa.docent.di.ServiceLocator;
import com.scsa.docent.data.model.Exhibit;
import com.scsa.docent.nfc.NfcTags;
import com.scsa.docent.ui.common.LiveDataCallback;

public class NfcWriteViewModel extends ViewModel {
    private final MutableLiveData<Exhibit> exhibit = new MutableLiveData<>();
    private final MutableLiveData<NfcTags.WriteResult> result = new MutableLiveData<>();
    private final MutableLiveData<String> error = new MutableLiveData<>();
    private volatile boolean overwrite;

    LiveData<Exhibit> getExhibit() {
        return exhibit;
    }

    /** 확인 창을 다시 띄우지 않도록, 처리한 결과는 clearResult 로 비운다. */
    LiveData<NfcTags.WriteResult> getResult() {
        return result;
    }

    LiveData<String> getError() {
        return error;
    }

    void load(String exhibitId) {
        if (exhibit.getValue() == null) {
            ServiceLocator.exhibitRepository().getExhibit(exhibitId, new LiveDataCallback<>(exhibit, error));
        }
    }

    void clearResult() {
        result.setValue(null);
    }

    void allowOverwrite() {
        overwrite = true;
    }

    /** NFC 스레드에서 호출된다. */
    void write(Tag tag) {
        Exhibit e = exhibit.getValue();
        if (e == null || result.getValue() == NfcTags.WriteResult.DONE) return;
        result.postValue(NfcTags.write(tag, e.getHallId(), e.getId(), overwrite));
    }
}

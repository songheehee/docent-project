package com.scsa.docent.ui.nfc;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.scsa.docent.di.ServiceLocator;
import com.scsa.docent.data.model.ExhibitRequests.ExhibitEntry;
import com.scsa.docent.ui.common.LiveDataCallback;

public class NfcReadViewModel extends ViewModel {
    private final MutableLiveData<ExhibitEntry> entry = new MutableLiveData<>();
    private final MutableLiveData<String> error = new MutableLiveData<>();

    LiveData<ExhibitEntry> getEntry() {
        return entry;
    }

    LiveData<String> getError() {
        return error;
    }

    void showError(String message) {
        error.setValue(message);
    }

    void load(String exhibitId) {
        error.setValue(null);
        ServiceLocator.exhibitRepository().getEntry(exhibitId, new LiveDataCallback<>(entry, error));
    }
}

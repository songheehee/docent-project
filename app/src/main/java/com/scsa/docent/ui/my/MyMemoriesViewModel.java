package com.scsa.docent.ui.my;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.scsa.docent.data.model.Memory;
import com.scsa.docent.data.repository.ResultCallback;
import com.scsa.docent.di.ServiceLocator;
import com.scsa.docent.ui.common.LiveDataCallback;

import java.util.List;

public class MyMemoriesViewModel extends ViewModel {
    private final MutableLiveData<List<Memory>> memories = new MutableLiveData<>();
    private final MutableLiveData<String> error = new MutableLiveData<>();

    LiveData<List<Memory>> getMemories() {
        return memories;
    }

    LiveData<String> getError() {
        return error;
    }

    void errorShown() {
        error.setValue(null);
    }

    void load() {
        ServiceLocator.memoryRepository().getMyMemories(new LiveDataCallback<>(memories, error));
    }

    void rename(Memory memory, String title) {
        ServiceLocator.memoryRepository().updateTitle(memory.getId(), title, thenLoad());
    }

    void delete(Memory memory) {
        ServiceLocator.memoryRepository().deleteMemory(memory.getId(), thenLoad());
    }

    private <T> ResultCallback<T> thenLoad() {
        return new ResultCallback<>() {
            @Override
            public void onSuccess(T result) {
                load();
            }

            @Override
            public void onError(Exception e) {
                error.setValue(e.getMessage());
            }
        };
    }
}

package com.scsa.docent.ui.join;

import android.app.Application;
import android.net.Uri;

import androidx.annotation.NonNull;
import androidx.annotation.StringRes;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.scsa.docent.R;
import com.scsa.docent.data.model.Hall;
import com.scsa.docent.data.repository.ResultCallback;
import com.scsa.docent.di.ServiceLocator;
import com.scsa.docent.ui.common.Photos;
import com.scsa.docent.util.UiUtil;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class CreateHallViewModel extends AndroidViewModel {
    private final MutableLiveData<String> coverPath = new MutableLiveData<>();
    private final MutableLiveData<Boolean> coverLoading = new MutableLiveData<>(false);
    private final MutableLiveData<Boolean> saving = new MutableLiveData<>(false);
    private final MutableLiveData<Hall> created = new MutableLiveData<>();
    private final MutableLiveData<String> error = new MutableLiveData<>();
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    public CreateHallViewModel(@NonNull Application app) {
        super(app);
    }

    LiveData<String> getCoverPath() {
        return coverPath;
    }

    LiveData<Boolean> getCoverLoading() {
        return coverLoading;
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

    void useCover(Uri uri) {
        error.setValue(null);
        coverLoading.setValue(true);
        executor.execute(() -> {
            try {
                coverPath.postValue(Photos.shrink(getApplication(), uri).getAbsolutePath());
            } catch (IOException | ExecutionException e) {
                postError(R.string.register_photo_failed);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            coverLoading.postValue(false);
        });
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
        String path = coverPath.getValue();
        executor.execute(() -> {
            try {
                byte[] cover = path == null ? null : Files.readAllBytes(new File(path).toPath());
                upload(name, nickname, cover);
            } catch (IOException e) {
                saving.postValue(false);
                postError(R.string.register_photo_failed);
            }
        });
    }

    private void upload(String name, String nickname, byte[] cover) {
        ServiceLocator.hallRepository().createHall(name, nickname, cover, new ResultCallback<>() {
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

    private void postError(@StringRes int message) {
        error.postValue(getApplication().getString(message));
    }

    @Override
    protected void onCleared() {
        executor.shutdown();
    }
}

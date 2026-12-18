package com.scsa.docent.ui.exhibit;

import android.os.Bundle;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.scsa.docent.audio.Playback;
import com.scsa.docent.capsule.CapsuleAlarms;
import com.scsa.docent.data.model.Exhibit;
import com.scsa.docent.data.model.Hall;
import com.scsa.docent.data.model.Memory;
import com.scsa.docent.data.repository.ResultCallback;
import com.scsa.docent.di.ServiceLocator;
import com.scsa.docent.ui.common.GuideSample;
import com.scsa.docent.ui.common.LiveDataCallback;

import java.util.List;

public class ExhibitViewModel extends ViewModel {
    private final MutableLiveData<Exhibit> exhibit = new MutableLiveData<>();
    private final MutableLiveData<List<Memory>> memories = new MutableLiveData<>();
    private final MutableLiveData<Hall> hall = new MutableLiveData<>();
    private final MutableLiveData<Boolean> deleted = new MutableLiveData<>();
    private final MutableLiveData<String> error = new MutableLiveData<>();

    LiveData<Exhibit> getExhibit() {
        return exhibit;
    }

    LiveData<List<Memory>> getMemories() {
        return memories;
    }

    LiveData<Boolean> getDeleted() {
        return deleted;
    }

    LiveData<String> getError() {
        return error;
    }

    LiveData<Hall> getHall() {
        return hall;
    }

    private boolean editing;
    private final MutableLiveData<String> loadError = new MutableLiveData<>();

    LiveData<String> getLoadError() {
        return loadError;
    }

    /** 내가 남긴 추억은 내가, 큐레이터는 모든 추억을 지울 수 있다. 실제 권한은 서버가 다시 검사한다. */
    boolean canDelete(Memory memory) {
        Hall current = hall.getValue();
        return memory.isMine() || (current != null && current.isAdmin());
    }

    void rename(Memory memory, String title) {
        if (editing || !memory.isMine()) return;
        editing = true;
        ServiceLocator.memoryRepository().updateTitle(memory.getId(), title, new ResultCallback<>() {
            @Override
            public void onSuccess(Memory updated) {
                editing = false;
                Exhibit current = exhibit.getValue();
                if (current == null) return;
                ServiceLocator.memoryRepository().getMemories(
                        current.getId(), new LiveDataCallback<>(memories, loadError));
            }

            @Override
            public void onError(Exception e) {
                editing = false;
                error.setValue(e.getMessage());
            }
        });
    }

    void deleteMemory(Memory memory) {
        if (editing || !canDelete(memory)) return;
        editing = true;
        ServiceLocator.memoryRepository().deleteMemory(memory.getId(), new ResultCallback<>() {
            @Override
            public void onSuccess(Void unused) {
                editing = false;
                Playback.get().removeMemory(memory.getId());
                List<Memory> items = memories.getValue();
                if (items != null) {
                    List<Memory> remaining = new java.util.ArrayList<>(items);
                    remaining.removeIf(item -> item.getId().equals(memory.getId()));
                    memories.setValue(remaining);
                }
            }

            @Override
            public void onError(Exception e) {
                editing = false;
                error.setValue(e.getMessage());
            }
        });
    }

    void load(String exhibitId) {
        loadError.setValue(null);
        if (GuideSample.is(exhibitId)) {
            exhibit.setValue(GuideSample.exhibit());
            memories.setValue(GuideSample.memories());
            return;
        }
        ServiceLocator.exhibitRepository().getExhibit(exhibitId, new ResultCallback<>() {
            @Override
            public void onSuccess(Exhibit data) {
                exhibit.setValue(data);
                // 잠긴 타임캡슐이면 목록만 오고 소리는 받을 수 없다
                ServiceLocator.memoryRepository().getMemories(
                        exhibitId, new LiveDataCallback<>(memories, loadError));
                ServiceLocator.hallRepository().getHall(
                        data.getHallId(), new LiveDataCallback<>(hall, loadError));
            }

            @Override
            public void onError(Exception e) {
                loadError.setValue(e.getMessage());
            }
        });
    }

    /** 수정은 올린 사람만 할 수 있다. */
    boolean canEdit() {
        return exhibit.getValue() != null && exhibit.getValue().isMine();
    }

    /** 수정 화면에 넘길 값 */
    Bundle editArgs() {
        Bundle args = new Bundle();
        args.putString("hallId", exhibit.getValue().getHallId());
        args.putString("exhibitId", exhibit.getValue().getId());
        Hall current = hall.getValue();
        if (current != null) args.putString("hallColor", current.getColor());
        return args;
    }

    /** 삭제 메뉴를 보여줄지. 실제 권한은 서버가 다시 검사한다. */
    boolean canDelete() {
        return exhibit.getValue() != null && (exhibit.getValue().isMine()
                || (hall.getValue() != null && hall.getValue().isAdmin()));
    }

    void delete() {
        if (editing || exhibit.getValue() == null) return;
        editing = true;
        ServiceLocator.exhibitRepository().deleteExhibit(
                exhibit.getValue().getId(), new ResultCallback<>() {
            @Override
            public void onSuccess(Void data) {
                deleted.setValue(true);
                CapsuleAlarms.sync();
            }

            @Override
            public void onError(Exception e) {
                editing = false;
                error.setValue(e.getMessage());
            }
        });
    }
}

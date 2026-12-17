package com.scsa.docent.ui.hall;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.scsa.docent.data.model.Hall;
import com.scsa.docent.data.model.Member;
import com.scsa.docent.data.model.Memory;
import com.scsa.docent.data.repository.HallRepository;
import com.scsa.docent.data.repository.ResultCallback;
import com.scsa.docent.di.ServiceLocator;
import com.scsa.docent.ui.common.LiveDataCallback;

import java.util.ArrayList;
import java.util.List;

public class HallSettingsViewModel extends ViewModel {
    private final HallRepository halls = ServiceLocator.hallRepository();
    private final MutableLiveData<Hall> hall = new MutableLiveData<>();
    private final MutableLiveData<List<Member>> members = new MutableLiveData<>();
    private final MutableLiveData<List<Memory>> visitorMemories = new MutableLiveData<>();
    private final MutableLiveData<Boolean> busy = new MutableLiveData<>(false);
    private final MutableLiveData<Boolean> left = new MutableLiveData<>();
    private final MutableLiveData<Boolean> deleted = new MutableLiveData<>();
    private final MutableLiveData<String> error = new MutableLiveData<>();
    private String hallId;

    /** 방문자 추억 목록을 펼쳤는지. */
    boolean visitorsExpanded;

    LiveData<Hall> getHall() {
        return hall;
    }

    LiveData<List<Member>> getMembers() {
        return members;
    }

    LiveData<List<Memory>> getVisitorMemories() {
        return visitorMemories;
    }

    /** 요청을 보내고 기다리는 중. 그동안 버튼을 막아 두 번 보내지 않는다. */
    LiveData<Boolean> getBusy() {
        return busy;
    }

    LiveData<Boolean> getLeft() {
        return left;
    }

    LiveData<Boolean> getDeleted() {
        return deleted;
    }

    LiveData<String> getError() {
        return error;
    }

    void errorShown() {
        error.setValue(null);
    }

    void load(String id) {
        hallId = id;
        halls.getHall(id, new LiveDataCallback<>(hall, error));
        loadMembers();
        loadVisitorMemories();
    }

    private void loadMembers() {
        halls.getMembers(hallId, new LiveDataCallback<>(members, error));
    }

    private void loadVisitorMemories() {
        ServiceLocator.memoryRepository().getHallMemories(hallId, new ResultCallback<>() {
            @Override
            public void onSuccess(List<Memory> all) {
                List<Memory> visitors = new ArrayList<>();
                for (Memory m : all) if (m.isVisitor()) visitors.add(m);
                visitorMemories.setValue(visitors);
            }

            @Override
            public void onError(Exception e) {
                error.setValue(e.getMessage());
            }
        });
    }

    void regenerateCode() {
        if (start()) halls.regenerateInviteCode(hallId, then(hall::setValue));
    }

    void updateName(String name) {
        if (start()) halls.updateHallName(hallId, name, then(hall::setValue));
    }

    /** 내 역할도 바뀌므로 전시관 정보(초대 코드·관리 메뉴)를 다시 받는다 */
    void transferAdmin(Member member) {
        if (start()) {
            halls.transferAdmin(hallId, member.getUserId(), then(done -> {
                halls.getHall(hallId, new LiveDataCallback<>(hall, error));
                loadMembers();
            }));
        }
    }

    void remove(Member member) {
        if (start()) halls.removeMember(hallId, member.getUserId(), then(done -> loadMembers()));
    }

    void deleteMemory(Memory memory) {
        if (start()) {
            ServiceLocator.memoryRepository().deleteMemory(
                    memory.getId(), then(done -> loadVisitorMemories()));
        }
    }

    void leave(boolean deleteMemories) {
        if (start()) halls.leaveHall(hallId, deleteMemories, then(done -> left.setValue(true)));
    }

    /** 관리자 혼자 남았을 때만. 전시품·추억도 모두 지워진다 */
    void deleteHall() {
        if (start()) halls.deleteHall(hallId, then(done -> deleted.setValue(true)));
    }

    private boolean start() {
        if (Boolean.TRUE.equals(busy.getValue())) return false;
        busy.setValue(true);
        return true;
    }

    private interface Next<T> {
        void accept(T data);
    }

    private <T> ResultCallback<T> then(Next<T> next) {
        return new ResultCallback<>() {
            @Override
            public void onSuccess(T data) {
                busy.setValue(false);
                next.accept(data);
            }

            @Override
            public void onError(Exception e) {
                busy.setValue(false);
                error.setValue(e.getMessage());
            }
        };
    }
}

package com.scsa.docent.data.fake;

import com.scsa.docent.data.model.Hall;
import com.scsa.docent.data.model.HallRequests.InvitePreview;
import com.scsa.docent.data.model.Member;
import com.scsa.docent.data.model.Subject;
import com.scsa.docent.data.repository.HallRepository;
import com.scsa.docent.data.repository.ResultCallback;

import java.util.List;

public class FakeHallRepository implements HallRepository {
    private final FakeStore store;
    private final FakeExecutor executor = new FakeExecutor();

    public FakeHallRepository(FakeStore store) {
        this.store = store;
    }

    @Override
    public void createHall(String name, String nickname, byte[] coverJpeg,
                           ResultCallback<Hall> callback) {
        executor.run(() -> store.createHall(name, nickname, coverJpeg), callback);
    }

    @Override
    public void getMyHalls(ResultCallback<List<Hall>> callback) {
        executor.run(store::getMyHalls, callback);
    }

    @Override
    public void getHall(String hallId, ResultCallback<Hall> callback) {
        executor.run(() -> store.getHall(hallId), callback);
    }

    @Override
    public void updateHallName(String hallId, String name, ResultCallback<Hall> callback) {
        executor.run(() -> store.updateHallName(hallId, name), callback);
    }

    @Override
    public void updateCover(String hallId, byte[] coverJpeg, ResultCallback<Hall> callback) {
        executor.run(() -> store.updateCover(hallId, coverJpeg), callback);
    }

    @Override
    public void regenerateInviteCode(String hallId, ResultCallback<Hall> callback) {
        executor.run(() -> store.regenerateInviteCode(hallId), callback);
    }

    @Override
    public void findInvite(String code, ResultCallback<InvitePreview> callback) {
        executor.run(() -> store.findInvite(code), callback);
    }

    @Override
    public void joinHall(String code, String nickname, ResultCallback<Hall> callback) {
        executor.run(() -> store.joinHall(code, nickname), callback);
    }

    @Override
    public void updateMyNickname(String hallId, String nickname, ResultCallback<Hall> callback) {
        executor.run(() -> store.updateMyNickname(hallId, nickname), callback);
    }

    @Override
    public void getMembers(String hallId, ResultCallback<List<Member>> callback) {
        executor.run(() -> store.getMembers(hallId), callback);
    }

    @Override
    public void transferAdmin(String hallId, String userId, ResultCallback<Void> callback) {
        executor.runVoid(() -> store.transferAdmin(hallId, userId), callback);
    }

    @Override
    public void deleteHall(String hallId, ResultCallback<Void> callback) {
        executor.runVoid(() -> store.deleteHall(hallId), callback);
    }

    @Override
    public void removeMember(String hallId, String userId, ResultCallback<Void> callback) {
        executor.runVoid(() -> store.removeMember(hallId, userId), callback);
    }

    @Override
    public void leaveHall(String hallId, boolean deleteMemories, ResultCallback<Void> callback) {
        executor.runVoid(() -> store.leaveHall(hallId, deleteMemories), callback);
    }

    @Override
    public void getSubjects(String hallId, ResultCallback<List<Subject>> callback) {
        executor.run(() -> store.getSubjects(hallId), callback);
    }

    @Override
    public void addSubject(String hallId, String name, String periodStart, String periodEnd,
                           byte[] photoJpeg, ResultCallback<Subject> callback) {
        executor.run(() -> store.addSubject(hallId, name, periodStart, periodEnd, photoJpeg),
                callback);
    }

    @Override
    public void deleteSubject(String subjectId, ResultCallback<Void> callback) {
        executor.runVoid(() -> store.deleteSubject(subjectId), callback);
    }
}

package com.scsa.docent.data.repository.remote;

import com.scsa.docent.data.model.Hall;
import com.scsa.docent.data.model.HallRequests.HallInfoRequest;
import com.scsa.docent.data.model.HallRequests.InvitePreview;
import com.scsa.docent.data.model.HallRequests.NicknameRequest;
import com.scsa.docent.data.model.Member;
import com.scsa.docent.data.model.Subject;
import com.scsa.docent.data.repository.HallRepository;
import com.scsa.docent.data.repository.ResultCallback;
import com.scsa.docent.network.ApiService;

import java.util.List;

public class RemoteHallRepository implements HallRepository {

    private final ApiService api;

    public RemoteHallRepository(ApiService api) {
        this.api = api;
    }

    // ── 전시관 ──

    @Override
    public void createHall(String name, String nickname, byte[] coverJpeg,
                           ResultCallback<Hall> callback) {
        RemoteCall.enqueue(api.createHall(RemoteCall.text(name),
                RemoteCall.text(nickname), RemoteCall.jpeg("cover", coverJpeg)), callback);
    }

    @Override
    public void getMyHalls(ResultCallback<List<Hall>> callback) {
        RemoteCall.enqueue(api.getMyHalls(), new ResultCallback<>() {
            @Override
            public void onSuccess(List<Hall> halls) {
                callback.onSuccess(Hall.sortedByName(halls));
            }

            @Override
            public void onError(Exception e) {
                callback.onError(e);
            }
        });
    }

    @Override
    public void getHall(String hallId, ResultCallback<Hall> callback) {
        RemoteCall.enqueue(api.getHall(hallId), callback);
    }

    @Override
    public void updateHallName(String hallId, String name, ResultCallback<Hall> callback) {
        RemoteCall.enqueue(api.updateHall(hallId, new HallInfoRequest(name)), callback);
    }

    @Override
    public void updateCover(String hallId, byte[] coverJpeg, ResultCallback<Hall> callback) {
        RemoteCall.enqueue(api.updateCover(hallId, RemoteCall.jpeg("cover", coverJpeg)), callback);
    }

    // ── 초대 코드 ──

    @Override
    public void regenerateInviteCode(String hallId, ResultCallback<Hall> callback) {
        RemoteCall.enqueue(api.regenerateInviteCode(hallId), callback);
    }

    @Override
    public void findInvite(String code, ResultCallback<InvitePreview> callback) {
        RemoteCall.enqueue(api.findInvite(code.trim()), callback);
    }

    @Override
    public void joinHall(String code, String nickname, ResultCallback<Hall> callback) {
        RemoteCall.enqueue(api.joinHall(code.trim(), new NicknameRequest(nickname)), callback);
    }

    // ── 구성원 ──

    @Override
    public void updateMyNickname(String hallId, String nickname, ResultCallback<Hall> callback) {
        RemoteCall.enqueue(api.updateMyNickname(hallId, new NicknameRequest(nickname)), callback);
    }

    @Override
    public void getMembers(String hallId, ResultCallback<List<Member>> callback) {
        RemoteCall.enqueue(api.getMembers(hallId), callback);
    }

    @Override
    public void transferAdmin(String hallId, String userId, ResultCallback<Void> callback) {
        RemoteCall.enqueue(api.transferAdmin(hallId, userId), callback);
    }

    @Override
    public void deleteHall(String hallId, ResultCallback<Void> callback) {
        RemoteCall.enqueue(api.deleteHall(hallId), callback);
    }

    @Override
    public void removeMember(String hallId, String userId, ResultCallback<Void> callback) {
        RemoteCall.enqueue(api.removeMember(hallId, userId), callback);
    }

    @Override
    public void leaveHall(String hallId, boolean deleteMemories, ResultCallback<Void> callback) {
        RemoteCall.enqueue(api.leaveHall(hallId, deleteMemories), callback);
    }

    // ── 주인공 ──

    @Override
    public void getSubjects(String hallId, ResultCallback<List<Subject>> callback) {
        RemoteCall.enqueue(api.getSubjects(hallId), callback);
    }

    @Override
    public void addSubject(String hallId, String name, String periodStart, String periodEnd,
                           byte[] photoJpeg, ResultCallback<Subject> callback) {
        RemoteCall.enqueue(api.addSubject(hallId, RemoteCall.text(name), RemoteCall.text(periodStart),
                RemoteCall.text(periodEnd), RemoteCall.jpeg("photo", photoJpeg)), callback);
    }

    @Override
    public void deleteSubject(String subjectId, ResultCallback<Void> callback) {
        RemoteCall.enqueue(api.deleteSubject(subjectId), callback);
    }
}

package com.scsa.docent.data.repository;

import com.scsa.docent.data.model.Hall;
import com.scsa.docent.data.model.HallRequests.InvitePreview;
import com.scsa.docent.data.model.Member;
import com.scsa.docent.data.model.Subject;

import java.util.List;

/** 전시관, 초대 코드, 구성원, 주인공 */
public interface HallRepository {

    // ── 전시관 ──

    /** 전시관 열기. 연 사람이 ADMIN, 초대 코드는 서버가 만든다. nickname 과 coverJpeg 는 선택(null 가능) */
    void createHall(String name, String nickname, byte[] coverJpeg, ResultCallback<Hall> callback);

    void getMyHalls(ResultCallback<List<Hall>> callback);

    void getHall(String hallId, ResultCallback<Hall> callback);

    /** ADMIN */
    void updateHallName(String hallId, String name, ResultCallback<Hall> callback);

    /** ADMIN */
    void updateCover(String hallId, byte[] coverJpeg, ResultCallback<Hall> callback);

    // ── 초대 코드 ──

    /** ADMIN: 초대 코드 다시 만들기 */
    void regenerateInviteCode(String hallId, ResultCallback<Hall> callback);

    /** 6자리 코드로 전시관 찾기 (없는 코드면 404 오류) */
    void findInvite(String code, ResultCallback<InvitePreview> callback);

    /** 초대 코드로 참여 → MEMBER. nickname 은 이 전시관에서의 호칭(null 이면 기본 호칭) */
    void joinHall(String code, String nickname, ResultCallback<Hall> callback);

    // ── 구성원 ──

    /** 이 전시관에서의 내 호칭. null 이면 기본 호칭으로 돌아간다 */
    void updateMyNickname(String hallId, String nickname, ResultCallback<Hall> callback);

    void getMembers(String hallId, ResultCallback<List<Member>> callback);

    /** ADMIN: 관리자 넘기기. 관리자는 한 명이라 나는 일반 구성원이 된다 */
    void transferAdmin(String hallId, String userId, ResultCallback<Void> callback);

    /** ADMIN: 전시관 삭제. 관리자 혼자 남았을 때만 (아니면 409) */
    void deleteHall(String hallId, ResultCallback<Void> callback);

    /** ADMIN: 구성원 내보내기 */
    void removeMember(String hallId, String userId, ResultCallback<Void> callback);

    /** 전시관 나가기 (마지막 관리자는 나갈 수 없음). deleteMemories 면 내가 남긴 추억도 지운다 */
    void leaveHall(String hallId, boolean deleteMemories, ResultCallback<Void> callback);

    // ── 주인공 (앱을 쓰지 않는 대상) ──

    void getSubjects(String hallId, ResultCallback<List<Subject>> callback);

    /** periodStart/periodEnd("yyyy-MM-dd"), photoJpeg 는 선택(null 가능) */
    void addSubject(String hallId, String name, String periodStart, String periodEnd,
                    byte[] photoJpeg, ResultCallback<Subject> callback);

    void deleteSubject(String subjectId, ResultCallback<Void> callback);
}

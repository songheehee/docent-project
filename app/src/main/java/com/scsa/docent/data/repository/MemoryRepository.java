package com.scsa.docent.data.repository;

import com.scsa.docent.data.model.ExhibitRequests.Visit;
import com.scsa.docent.data.model.Memory;

import java.io.File;
import java.util.List;

/** 추억 (목소리·소리 녹음) */
public interface MemoryRepository {

    /** 구성원 추억 남기기. 남긴 사람은 항상 로그인한 본인. type: VOICE / SOUND / IMPORTED */
    void addMemory(String exhibitId, File audioFile, long durationMs, String type, String title,
                   ResultCallback<Memory> callback);

    /** 방문자 추억 남기기: 이름 + 녹음 */
    void addVisitorMemory(String exhibitId, File audioFile, long durationMs, String visitorName,
                          ResultCallback<Void> callback);

    /** 방문자 화면: 사진, 추억 개수, 내가 방문자로 남긴 추억 */
    void getVisit(String exhibitId, ResultCallback<Visit> callback);

    /** 전시품의 추억 목록 (구성원만, 최신순). 잠긴 타임캡슐이면 소리는 받을 수 없다 */
    void getMemories(String exhibitId, ResultCallback<List<Memory>> callback);

    /** 전시관 전체 추억 (목소리 탭) */
    void getHallMemories(String hallId, ResultCallback<List<Memory>> callback);

    /** 내가 녹음한 추억 (마이 탭) */
    void getMyMemories(ResultCallback<List<Memory>> callback);

    /** 재생할 음성을 캐시 폴더에 받는다 (서버가 구성원·타임캡슐 잠금을 확인) */
    void downloadAudio(Memory memory, File cacheDir, ResultCallback<File> callback);

    /** 본인만 */
    void updateTitle(String memoryId, String title, ResultCallback<Memory> callback);

    /** 본인 또는 ADMIN (방문자 추억 포함) */
    void deleteMemory(String memoryId, ResultCallback<Void> callback);
}

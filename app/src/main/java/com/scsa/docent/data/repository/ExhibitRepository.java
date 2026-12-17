package com.scsa.docent.data.repository;

import com.scsa.docent.data.model.Exhibit;
import com.scsa.docent.data.model.ExhibitRequests.ExhibitEntry;
import com.scsa.docent.data.model.ExhibitRequests.ExhibitForm;

import java.util.List;

/** 전시품 */
public interface ExhibitRepository {

    /** 전시품 등록: 사진(JPEG) + 제목·설명·주인공·나만보기·타임캡슐 */
    void createExhibit(String hallId, ExhibitForm form, byte[] photoJpeg, ResultCallback<Exhibit> callback);

    /** 전시관의 전시품 중 내가 볼 수 있는 것 (공개 + 내 나만보기) */
    void getExhibits(String hallId, ResultCallback<List<Exhibit>> callback);

    void getExhibit(String exhibitId, ResultCallback<Exhibit> callback);

    /** 올린 사람만 */
    void updateExhibit(String exhibitId, ExhibitForm form, ResultCallback<Exhibit> callback);

    /** 올린 사람 또는 ADMIN */
    void deleteExhibit(String exhibitId, ResultCallback<Void> callback);

    /** 시험용: 잠긴 타임캡슐을 30초 뒤에 연다. 올린 사람만 */
    void testOpenCapsule(String exhibitId, ResultCallback<Void> callback);

    /** NFC 태그로 들어왔을 때: 구성원 화면인지 방문자 화면인지 */
    void getEntry(String exhibitId, ResultCallback<ExhibitEntry> callback);
}

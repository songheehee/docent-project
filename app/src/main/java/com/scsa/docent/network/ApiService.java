package com.scsa.docent.network;

import com.scsa.docent.data.model.AuthRequests.LoginRequest;
import com.scsa.docent.data.model.AuthRequests.LoginResponse;
import com.scsa.docent.data.model.AuthRequests.ProfileRequest;
import com.scsa.docent.data.model.AuthRequests.ResetCodeRequest;
import com.scsa.docent.data.model.AuthRequests.ResetPasswordRequest;
import com.scsa.docent.data.model.AuthRequests.SignupRequest;
import com.scsa.docent.data.model.Exhibit;
import com.scsa.docent.data.model.ExhibitRequests.ExhibitEntry;
import com.scsa.docent.data.model.ExhibitRequests.ExhibitForm;
import com.scsa.docent.data.model.ExhibitRequests.Visit;
import com.scsa.docent.data.model.Hall;
import com.scsa.docent.data.model.HallRequests.HallInfoRequest;
import com.scsa.docent.data.model.HallRequests.InvitePreview;
import com.scsa.docent.data.model.HallRequests.NicknameRequest;
import com.scsa.docent.data.model.Member;
import com.scsa.docent.data.model.Memory;
import com.scsa.docent.data.model.Subject;
import com.scsa.docent.data.model.User;

import java.util.List;

import okhttp3.MultipartBody;
import okhttp3.RequestBody;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.DELETE;
import retrofit2.http.GET;
import retrofit2.http.Multipart;
import retrofit2.http.POST;
import retrofit2.http.PUT;
import retrofit2.http.Part;
import retrofit2.http.Path;
import retrofit2.http.Query;

/**
 * remuse-backend API 명세. 로그인 토큰은 ApiClient 가 모든 요청에 자동으로 붙인다.
 *   @Body : json 을 http body 에 전송   @Path : url pathVariable   @Part : multipart (사진·음성 파일)
 * 사진·음성 파일 주소(photoUrl, audioUrl 등)는 서버 응답에 들어 있으므로 여기 따로 두지 않는다.
 */
public interface ApiService {

    // ───────── ② 로그인 / 내 호칭 ─────────

    @POST("/api/auth/signup")
    Call<LoginResponse> signup(@Body SignupRequest request);

    @POST("/api/auth/login")
    Call<LoginResponse> login(@Body LoginRequest request);

    /** 비밀번호 찾기: 인증번호 메일 보내기 */
    @POST("/api/auth/password/code")
    Call<Void> sendResetCode(@Body ResetCodeRequest request);

    /** 비밀번호 찾기: 새 비밀번호로 바꾸기 */
    @POST("/api/auth/password/reset")
    Call<Void> resetPassword(@Body ResetPasswordRequest request);

    @GET("/api/users/me")
    Call<User> getMe();

    @PUT("/api/users/me")
    Call<User> updateProfile(@Body ProfileRequest request);

    @Multipart
    @POST("/api/users/me/photo")
    Call<User> uploadProfilePhoto(@Part MultipartBody.Part photo);

    @DELETE("/api/users/me/photo")
    Call<User> deleteProfilePhoto();

    // ───────── ③ 전시관 / 초대 코드 / 구성원 ─────────

    /** 전시관 열기 (대표 사진은 선택) */
    @Multipart
    @POST("/api/halls")
    Call<Hall> createHall(@Part("name") RequestBody name,
                          @Part("nickname") RequestBody nickname,
                          @Part MultipartBody.Part cover);

    @GET("/api/halls")
    Call<List<Hall>> getMyHalls();

    @GET("/api/halls/{hallId}")
    Call<Hall> getHall(@Path("hallId") String hallId);

    @PUT("/api/halls/{hallId}")
    Call<Hall> updateHall(@Path("hallId") String hallId, @Body HallInfoRequest request);

    @Multipart
    @POST("/api/halls/{hallId}/cover")
    Call<Hall> updateCover(@Path("hallId") String hallId, @Part MultipartBody.Part cover);

    /** 초대 코드 다시 만들기 (ADMIN) */
    @POST("/api/halls/{hallId}/invite-code")
    Call<Hall> regenerateInviteCode(@Path("hallId") String hallId);

    /** 6자리 코드로 전시관 찾기 */
    @GET("/api/invites/{code}")
    Call<InvitePreview> findInvite(@Path("code") String code);

    /** 초대 코드로 참여 → MEMBER */
    @POST("/api/invites/{code}/join")
    Call<Hall> joinHall(@Path("code") String code, @Body NicknameRequest request);

    /** 이 전시관에서의 내 호칭 */
    @PUT("/api/halls/{hallId}/members/me/nickname")
    Call<Hall> updateMyNickname(@Path("hallId") String hallId, @Body NicknameRequest request);

    @GET("/api/halls/{hallId}/members")
    Call<List<Member>> getMembers(@Path("hallId") String hallId);

    /** 관리자 넘기기 (ADMIN). 나는 MEMBER 가 된다 */
    @POST("/api/halls/{hallId}/members/{userId}/transfer-admin")
    Call<Void> transferAdmin(@Path("hallId") String hallId, @Path("userId") String userId);

    /** 전시관 삭제 (ADMIN, 혼자 남았을 때만. 아니면 409) */
    @DELETE("/api/halls/{hallId}")
    Call<Void> deleteHall(@Path("hallId") String hallId);

    /** 구성원 내보내기 (ADMIN) */
    @DELETE("/api/halls/{hallId}/members/{userId}")
    Call<Void> removeMember(@Path("hallId") String hallId, @Path("userId") String userId);

    /** 전시관 나가기 (마지막 ADMIN 은 409). deleteMemories 면 내가 남긴 추억도 지운다 */
    @DELETE("/api/halls/{hallId}/members/me")
    Call<Void> leaveHall(@Path("hallId") String hallId, @Query("deleteMemories") boolean deleteMemories);

    @GET("/api/halls/{hallId}/subjects")
    Call<List<Subject>> getSubjects(@Path("hallId") String hallId);

    /** 주인공 추가 (기간·사진은 선택) */
    @Multipart
    @POST("/api/halls/{hallId}/subjects")
    Call<Subject> addSubject(@Path("hallId") String hallId,
                             @Part("name") RequestBody name,
                             @Part("periodStart") RequestBody periodStart,
                             @Part("periodEnd") RequestBody periodEnd,
                             @Part MultipartBody.Part photo);

    @DELETE("/api/subjects/{subjectId}")
    Call<Void> deleteSubject(@Path("subjectId") String subjectId);

    // ───────── ④ 전시품 ─────────

    /** 전시품 등록: 사진 + 값들 (주인공 목록은 같은 이름의 part 를 여러 번 보낸다) */
    @Multipart
    @POST("/api/halls/{hallId}/exhibits")
    Call<Exhibit> createExhibit(@Path("hallId") String hallId,
                                @Part MultipartBody.Part photo,
                                @Part("title") RequestBody title,
                                @Part("description") RequestBody description,
                                @Part("privateExhibit") RequestBody privateExhibit,
                                @Part("openDate") RequestBody openDate,
                                @Part("recipientId") RequestBody recipientId,
                                @Part("subjectUserIds") List<RequestBody> subjectUserIds,
                                @Part("subjectIds") List<RequestBody> subjectIds);

    @GET("/api/halls/{hallId}/exhibits")
    Call<List<Exhibit>> getExhibits(@Path("hallId") String hallId);

    @GET("/api/exhibits/{exhibitId}")
    Call<Exhibit> getExhibit(@Path("exhibitId") String exhibitId);

    @PUT("/api/exhibits/{exhibitId}")
    Call<Exhibit> updateExhibit(@Path("exhibitId") String exhibitId, @Body ExhibitForm form);

    @DELETE("/api/exhibits/{exhibitId}")
    Call<Void> deleteExhibit(@Path("exhibitId") String exhibitId);

    /** 시험용: 타임캡슐을 30초 뒤에 열기 (올린 사람) */
    @POST("/api/exhibits/{exhibitId}/test-open")
    Call<Void> testOpenCapsule(@Path("exhibitId") String exhibitId);

    // ───────── ⑤ NFC 태그로 들어왔을 때 ─────────

    /** 구성원이면 MEMBER(전시품 화면), 아니거나 남의 나만보기면 VISITOR(제목만) */
    @GET("/api/exhibits/{exhibitId}/entry")
    Call<ExhibitEntry> getEntry(@Path("exhibitId") String exhibitId);

    // ───────── ⑥⑦ 추억 ─────────

    /** 구성원 추억 남기기 */
    @Multipart
    @POST("/api/exhibits/{exhibitId}/memories")
    Call<Memory> addMemory(@Path("exhibitId") String exhibitId,
                           @Part MultipartBody.Part audio,
                           @Part("durationMs") RequestBody durationMs,
                           @Part("title") RequestBody title);

    /** 방문자 추억 남기기 (이름 + 녹음만) */
    @Multipart
    @POST("/api/exhibits/{exhibitId}/visitor-memories")
    Call<Void> addVisitorMemory(@Path("exhibitId") String exhibitId,
                                @Part MultipartBody.Part audio,
                                @Part("durationMs") RequestBody durationMs,
                                @Part("visitorName") RequestBody visitorName);

    /** 방문자 화면: 사진, 추억 개수, 내가 남긴 추억 */
    @GET("/api/exhibits/{exhibitId}/visit")
    Call<Visit> getVisit(@Path("exhibitId") String exhibitId);

    /** 전시품의 추억 목록 (구성원만) */
    @GET("/api/exhibits/{exhibitId}/memories")
    Call<List<Memory>> getMemories(@Path("exhibitId") String exhibitId);

    /** 전시관의 모든 추억 (목소리 탭) */
    @GET("/api/halls/{hallId}/memories")
    Call<List<Memory>> getHallMemories(@Path("hallId") String hallId);

    /** 내가 녹음한 추억 (마이 탭) */
    @GET("/api/users/me/memories")
    Call<List<Memory>> getMyMemories();

    @PUT("/api/memories/{memoryId}")
    Call<Memory> updateMemoryTitle(@Path("memoryId") String memoryId, @Body Memory.TitleRequest request);

    /** 본인 또는 ADMIN (방문자 추억 포함) */
    @DELETE("/api/memories/{memoryId}")
    Call<Void> deleteMemory(@Path("memoryId") String memoryId);
}

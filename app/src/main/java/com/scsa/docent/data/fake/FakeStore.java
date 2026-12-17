package com.scsa.docent.data.fake;

import com.google.gson.Gson;
import com.scsa.docent.data.model.Exhibit;
import com.scsa.docent.data.model.ExhibitRequests.ExhibitEntry;
import com.scsa.docent.data.model.ExhibitRequests.ExhibitForm;
import com.scsa.docent.data.model.ExhibitRequests.Visit;
import com.scsa.docent.data.model.Hall;
import com.scsa.docent.data.model.HallRequests.InvitePreview;
import com.scsa.docent.data.model.Member;
import com.scsa.docent.data.model.Memory;
import com.scsa.docent.data.model.Subject;
import com.scsa.docent.data.model.User;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;

/**
 * 서버 없이 화면을 확인할 때 서버 역할을 대신하는 메모리 저장소.
 * 나만보기, 타임캡슐, 방문자 규칙은 기획서의 권한 정책을 그대로 따른다.
 * 실패는 사용자 안내 문구를 담은 IllegalStateException 으로 알린다.
 */
public class FakeStore {
    static final String ME = "user-me";
    private static final String MOM = "user-mom";
    private static final String DAD = "user-dad";
    private static final String SISTER = "user-sister";
    private static final String STRANGER = "user-stranger";
    private static final String SUMMER_PHOTO =
            "android.resource://com.scsa.docent/drawable/sample_summer";
    private static final Gson GSON = new Gson();

    private static final class HallRow {
        String id, name, inviteCode, coverUrl;
        final Map<String, String> roles = new LinkedHashMap<>(); // userId → ADMIN / MEMBER
        final Map<String, String> nicknames = new HashMap<>();   // 이 전시관에서만 쓰는 호칭
        final Map<String, Subject> subjects = new LinkedHashMap<>();
    }

    private static final class ExhibitRow {
        String id, hallId, photoUrl, uploaderId, createdAt;
        ExhibitForm form;
    }

    private static final class MemoryRow {
        String id, exhibitId, authorId, visitorName, title, createdAt;
        long durationMs;
        File audio; // 예시 추억은 null
    }

    private final LocalDate today;
    private final Map<String, String> nicknames = new HashMap<>();
    private final Map<String, HallRow> halls = new LinkedHashMap<>();
    private final Map<String, ExhibitRow> exhibits = new LinkedHashMap<>();
    private final Map<String, MemoryRow> memories = new LinkedHashMap<>();
    private String myName = "송희";
    private String myPhotoUrl;
    private int nextId = 1;

    public FakeStore(LocalDate today) {
        this.today = today;
        seed();
    }

    // ---- 사용자 ----

    User getMe() {
        return make(User.class, "id", ME, "email", "remuse@example.com",
                "nickname", nicknames.get(ME), "name", myName, "photoUrl", myPhotoUrl);
    }

    User updateProfile(String nickname, String name) {
        nicknames.put(ME, nickname);
        myName = name;
        return getMe();
    }

    User updatePhoto(byte[] jpeg) {
        myPhotoUrl = save(jpeg);
        return getMe();
    }

    // ---- 전시관 ----

    List<Hall> getMyHalls() {
        List<Hall> result = new ArrayList<>();
        for (HallRow row : halls.values()) {
            if (row.roles.containsKey(ME)) result.add(toHall(row));
        }
        return Hall.sortedByName(result);
    }

    Hall getHall(String hallId) {
        return toHall(requireMember(hallId));
    }

    Hall createHall(String name, String nickname, byte[] cover) {
        HallRow row = addHall(newId("hall"), name, newInviteCode());
        row.coverUrl = save(cover);
        row.roles.put(ME, Hall.ROLE_ADMIN);
        row.nicknames.put(ME, nickname);
        return toHall(row);
    }

    Hall updateHallName(String hallId, String name) {
        HallRow row = requireAdmin(hallId);
        row.name = name;
        return toHall(row);
    }

    Hall updateCover(String hallId, byte[] cover) {
        HallRow row = requireAdmin(hallId);
        row.coverUrl = save(cover);
        return toHall(row);
    }

    Hall regenerateInviteCode(String hallId) {
        HallRow row = requireAdmin(hallId);
        row.inviteCode = newInviteCode();
        return toHall(row);
    }

    InvitePreview findInvite(String code) {
        HallRow row = findByCode(code);
        return make(InvitePreview.class, "hallId", row.id, "hallName", row.name,
                "memberCount", row.roles.size(),
                "alreadyMember", row.roles.containsKey(ME));
    }

    Hall joinHall(String code, String nickname) {
        HallRow row = findByCode(code);
        if (row.roles.putIfAbsent(ME, Hall.ROLE_MEMBER) == null) row.nicknames.put(ME, nickname);
        return toHall(row);
    }

    Hall updateMyNickname(String hallId, String nickname) {
        HallRow row = requireMember(hallId);
        row.nicknames.put(ME, nickname);
        return toHall(row);
    }

    /** 전시관별로 정하지 않았으면 기본 호칭 */
    private String nickname(String hallId, String userId) {
        String own = halls.get(hallId).nicknames.get(userId);
        return own != null ? own : nicknames.get(userId);
    }

    List<Member> getMembers(String hallId) {
        List<Member> result = new ArrayList<>();
        requireMember(hallId).roles.forEach((userId, role) -> result.add(make(Member.class,
                "userId", userId, "nickname", nickname(hallId, userId), "role", role,
                "photoUrl", userId.equals(ME) ? myPhotoUrl : null, "me", userId.equals(ME))));
        return result;
    }

    /** 관리자는 한 명. 넘기면 나는 일반 구성원이 된다 */
    void transferAdmin(String hallId, String userId) {
        HallRow row = requireAdmin(hallId);
        if (ME.equals(userId) || !row.roles.containsKey(userId)) {
            throw new IllegalArgumentException("관리자를 넘길 구성원을 다시 골라 주세요.");
        }
        row.roles.put(ME, Hall.ROLE_MEMBER);
        row.roles.put(userId, Hall.ROLE_ADMIN);
    }

    /** 관리자 혼자 남았을 때만. 전시품·추억도 함께 지운다 */
    void deleteHall(String hallId) {
        HallRow row = requireAdmin(hallId);
        if (row.roles.size() > 1) {
            throw new IllegalStateException("다른 구성원이 모두 나간 뒤에 삭제할 수 있어요.");
        }
        memories.values().removeIf(m -> exhibits.get(m.exhibitId).hallId.equals(hallId));
        exhibits.values().removeIf(e -> e.hallId.equals(hallId));
        halls.remove(hallId);
    }

    void removeMember(String hallId, String userId) {
        HallRow row = requireAdmin(hallId);
        requireAnotherAdmin(row, userId);
        row.roles.remove(userId);
    }

    void leaveHall(String hallId, boolean deleteMemories) {
        HallRow row = requireMember(hallId);
        requireAnotherAdmin(row, ME);
        row.roles.remove(ME);
        row.nicknames.remove(ME);
        if (deleteMemories) {
            memories.values().removeIf(m -> isMine(m)
                    && exhibits.get(m.exhibitId).hallId.equals(hallId));
        }
    }

    List<Subject> getSubjects(String hallId) {
        return new ArrayList<>(requireMember(hallId).subjects.values());
    }

    Subject addSubject(String hallId, String name, String start, String end, byte[] photo) {
        return putSubject(requireMember(hallId), newId("subject"), name, start, end, save(photo));
    }

    void deleteSubject(String subjectId) {
        for (HallRow row : halls.values()) row.subjects.remove(subjectId);
    }

    // ---- 전시품 ----

    /** 다른 사람의 나만보기 전시품은 목록에서 뺀다. */
    List<Exhibit> getExhibits(String hallId) {
        requireMember(hallId);
        List<Exhibit> result = new ArrayList<>();
        for (ExhibitRow e : exhibits.values()) {
            if (e.hallId.equals(hallId) && !hiddenFromMe(e)) result.add(toExhibit(e));
        }
        return result;
    }

    Exhibit getExhibit(String exhibitId) {
        return toExhibit(requireReadable(exhibitId));
    }

    Exhibit createExhibit(String hallId, ExhibitForm form, byte[] photo) {
        requireMember(hallId);
        return toExhibit(putExhibit(newId("exhibit"), hallId, form, ME, today.toString(),
                save(photo)));
    }

    Exhibit updateExhibit(String exhibitId, ExhibitForm form) {
        ExhibitRow e = requireReadable(exhibitId);
        if (!e.uploaderId.equals(ME)) throw new IllegalStateException("올린 사람만 고칠 수 있어요.");
        // 잠긴 동안에는 설명이 보이지 않으므로 비어 있으면 원래 설명을 둔다
        if (isLocked(e) && (form.description == null || form.description.isEmpty())) {
            form.description = e.form.description;
        }
        e.form = form;
        return toExhibit(e);
    }

    void deleteExhibit(String exhibitId) {
        ExhibitRow e = requireReadable(exhibitId);
        requireOwnerOrAdmin(e.uploaderId, e.hallId);
        exhibits.remove(exhibitId);
        memories.values().removeIf(m -> m.exhibitId.equals(exhibitId));
    }

    /** 예시 데이터에서는 기다리지 않고 바로 연다. */
    void openCapsule(String exhibitId) {
        requireExhibit(exhibitId).form.openDate = today.toString();
    }

    /** 구성원이 아니거나 남의 나만보기면 방문자로 본다. */
    ExhibitEntry getEntry(String exhibitId) {
        ExhibitRow e = requireExhibit(exhibitId);
        boolean member = isMember(e.hallId) && !hiddenFromMe(e);
        return make(ExhibitEntry.class,
                "mode", member ? ExhibitEntry.MODE_MEMBER : ExhibitEntry.MODE_VISITOR,
                "hallId", e.hallId, "exhibitId", e.id, "title", e.form.title,
                "locked", member && isLocked(e));
    }

    // ---- 추억 ----

    Memory addMemory(String exhibitId, File audio, long durationMs, String title) {
        requireReadable(exhibitId);
        return toMemory(putMemory(newId("memory"), exhibitId, ME, null, title, durationMs,
                today.toString(), keep(audio)));
    }

    void addVisitorMemory(String exhibitId, File audio, long durationMs, String visitorName) {
        requireExhibit(exhibitId);
        putMemory(newId("memory"), exhibitId, ME, visitorName, null,
                durationMs, today.toString(), keep(audio));
    }

    /** 방문자 화면. 나만보기와 아직 열리지 않은 타임캡슐의 사진은 주지 않는다. */
    Visit getVisit(String exhibitId) {
        ExhibitRow e = requireExhibit(exhibitId);
        boolean photoOpen = !e.form.privateExhibit && (e.form.openDate == null || daysLeft(e) <= 0);
        int count = 0;
        List<Memory> mine = new ArrayList<>();
        for (MemoryRow m : memories.values()) {
            if (!m.exhibitId.equals(exhibitId)) continue;
            count++;
            if (m.visitorName != null && ME.equals(m.authorId)) mine.add(0, toMemory(m));
        }
        return make(Visit.class, "exhibitId", exhibitId, "title", e.form.title,
                "photoUrl", photoOpen ? e.photoUrl : null, "memoryCount", count, "memories", mine);
    }

    List<Memory> getMemories(String exhibitId) {
        return newestFirst(Collections.singletonList(requireReadable(exhibitId)));
    }

    /** 잠긴 타임캡슐의 추억은 목소리 탭에도 나오지 않는다. */
    List<Memory> getHallMemories(String hallId) {
        requireMember(hallId);
        List<ExhibitRow> readable = new ArrayList<>();
        for (ExhibitRow e : exhibits.values()) {
            if (e.hallId.equals(hallId) && !hiddenFromMe(e) && !isLocked(e)) readable.add(e);
        }
        return newestFirst(readable);
    }

    List<Memory> getMyMemories() {
        List<Memory> result = newestFirst(new ArrayList<>(exhibits.values()));
        result.removeIf(m -> !m.isMine());
        return result;
    }

    File getAudio(String memoryId) {
        MemoryRow m = requireMemory(memoryId);
        boolean myVisit = m.visitorName != null && ME.equals(m.authorId);
        if (!myVisit && isLocked(requireReadable(m.exhibitId))) {
            throw new IllegalStateException("아직 열리지 않은 타임캡슐이에요.");
        }
        if (m.audio != null) return m.audio;
        try {
            return SampleAudio.create(m.id, m.durationMs);
        } catch (IOException e) {
            throw new IllegalStateException("예시 소리를 만들지 못했어요.");
        }
    }

    Memory updateTitle(String memoryId, String title) {
        MemoryRow m = requireMemory(memoryId);
        if (!isMine(m)) throw new IllegalStateException("남긴 사람만 고칠 수 있어요.");
        m.title = title;
        return toMemory(m);
    }

    void deleteMemory(String memoryId) {
        MemoryRow m = requireMemory(memoryId);
        requireOwnerOrAdmin(isMine(m) ? ME : null, requireReadable(m.exhibitId).hallId);
        memories.remove(memoryId);
    }

    // ---- 규칙 ----

    /** 방문자로 남긴 추억은 내 것으로 고치거나 지울 수 없다. */
    private static boolean isMine(MemoryRow m) {
        return m.visitorName == null && ME.equals(m.authorId);
    }

    private boolean isMember(String hallId) {
        return halls.get(hallId).roles.containsKey(ME);
    }

    private static boolean hiddenFromMe(ExhibitRow e) {
        return e.form.privateExhibit && !e.uploaderId.equals(ME);
    }

    /** 받는 사람이 지정되면 그 사람에게만 잠긴다. */
    private boolean isLocked(ExhibitRow e) {
        return e.form.openDate != null && daysLeft(e) > 0
                && (e.form.recipientId == null || e.form.recipientId.equals(ME));
    }

    private long daysLeft(ExhibitRow e) {
        return ChronoUnit.DAYS.between(today, LocalDate.parse(e.form.openDate));
    }

    private HallRow requireMember(String hallId) {
        HallRow row = halls.get(hallId);
        if (row == null) throw new IllegalStateException("전시관을 찾을 수 없어요.");
        if (!row.roles.containsKey(ME)) throw new IllegalStateException("전시관 구성원만 볼 수 있어요.");
        return row;
    }

    private HallRow requireAdmin(String hallId) {
        HallRow row = requireMember(hallId);
        if (!Hall.ROLE_ADMIN.equals(row.roles.get(ME))) {
            throw new IllegalStateException("관리자만 할 수 있어요.");
        }
        return row;
    }

    private static void requireAnotherAdmin(HallRow row, String userId) {
        for (Map.Entry<String, String> other : row.roles.entrySet()) {
            if (!other.getKey().equals(userId) && Hall.ROLE_ADMIN.equals(other.getValue())) return;
        }
        throw new IllegalStateException("다른 관리자를 먼저 정해 주세요.");
    }

    private ExhibitRow requireExhibit(String exhibitId) {
        ExhibitRow e = exhibits.get(exhibitId);
        if (e == null) throw new IllegalStateException("전시품을 찾을 수 없어요.");
        return e;
    }

    private ExhibitRow requireReadable(String exhibitId) {
        ExhibitRow e = requireExhibit(exhibitId);
        requireMember(e.hallId);
        if (hiddenFromMe(e)) throw new IllegalStateException("올린 사람만 볼 수 있어요.");
        return e;
    }

    private MemoryRow requireMemory(String memoryId) {
        MemoryRow m = memories.get(memoryId);
        if (m == null) throw new IllegalStateException("추억을 찾을 수 없어요.");
        return m;
    }

    private void requireOwnerOrAdmin(String ownerId, String hallId) {
        if (!ME.equals(ownerId) && !Hall.ROLE_ADMIN.equals(halls.get(hallId).roles.get(ME))) {
            throw new IllegalStateException("남긴 사람이나 관리자만 삭제할 수 있어요.");
        }
    }

    // ---- 응답 만들기 ----

    /** 서버 응답과 같은 방법(JSON → 객체)으로 모델을 만든다. 값은 이름, 값 순서로 번갈아 넣는다. */
    private static <T> T make(Class<T> type, Object... namesAndValues) {
        Map<String, Object> json = new HashMap<>();
        for (int i = 0; i < namesAndValues.length; i += 2) {
            json.put((String) namesAndValues[i], namesAndValues[i + 1]);
        }
        return GSON.fromJson(GSON.toJsonTree(json), type);
    }

    private Hall toHall(HallRow row) {
        int exhibitCount = 0;
        for (ExhibitRow e : exhibits.values()) {
            if (e.hallId.equals(row.id) && !hiddenFromMe(e)) exhibitCount++;
        }
        String role = row.roles.get(ME);
        return make(Hall.class, "id", row.id, "name", row.name,
                "coverUrl", row.coverUrl, "memberCount", row.roles.size(),
                "exhibitCount", exhibitCount, "myRole", role, "myNickname", row.nicknames.get(ME),
                "inviteCode", Hall.ROLE_ADMIN.equals(role) ? row.inviteCode : null);
    }

    private Exhibit toExhibit(ExhibitRow e) {
        boolean locked = isLocked(e);
        int memoryCount = 0;
        for (MemoryRow m : memories.values()) if (m.exhibitId.equals(e.id)) memoryCount++;
        List<Map<String, String>> subjects = new ArrayList<>();
        for (String id : e.form.subjectUserIds) {
            subjects.add(subject(Exhibit.SubjectRef.TYPE_USER, id, nickname(e.hallId, id), null, null));
        }
        for (String id : e.form.subjectIds) {
            Subject s = halls.get(e.hallId).subjects.get(id);
            if (s != null) {
                subjects.add(subject(Exhibit.SubjectRef.TYPE_SUBJECT, id, s.getName(),
                        s.getPeriodStart(), s.getPeriodEnd()));
            }
        }
        ExhibitForm f = e.form;
        return make(Exhibit.class, "id", e.id, "hallId", e.hallId, "title", f.title,
                "description", locked ? null : f.description,
                "photoUrl", locked ? null : e.photoUrl, "privateExhibit", f.privateExhibit,
                "mine", e.uploaderId.equals(ME), "openDate", f.openDate,
                "recipientId", f.recipientId, "recipientNickname", nickname(e.hallId, f.recipientId),
                "locked", locked, "daysLeft", locked ? daysLeft(e) : 0, "memoryCount", memoryCount,
                "uploaderNickname", nickname(e.hallId, e.uploaderId), "subjects", subjects,
                "createdAt", e.createdAt);
    }

    private static Map<String, String> subject(String type, String id, String name,
                                               String start, String end) {
        Map<String, String> json = new HashMap<>();
        json.put("type", type);
        json.put("id", id);
        json.put("name", name);
        json.put("periodStart", start);
        json.put("periodEnd", end);
        return json;
    }

    /** 호칭을 바꾸면 이미 남긴 추억에도 새 호칭이 보인다. */
    private Memory toMemory(MemoryRow m) {
        ExhibitRow e = exhibits.get(m.exhibitId);
        boolean visitor = m.visitorName != null;
        return make(Memory.class, "id", m.id, "exhibitId", e.id, "exhibitTitle", e.form.title,
                "hallId", e.hallId, "authorId", visitor ? null : m.authorId,
                "authorNickname", visitor ? m.visitorName : nickname(e.hallId, m.authorId),
                "visitor", visitor, "title", m.title, "durationMs", m.durationMs,
                "audioUrl", isLocked(e) ? null : "fake", "mine", isMine(m),
                "createdAt", m.createdAt);
    }

    private List<Memory> newestFirst(List<ExhibitRow> from) {
        List<Memory> result = new ArrayList<>();
        for (MemoryRow m : memories.values()) {
            if (from.contains(exhibits.get(m.exhibitId))) result.add(toMemory(m));
        }
        result.sort((a, b) -> b.getCreatedAt().compareTo(a.getCreatedAt()));
        return result;
    }

    private HallRow findByCode(String code) {
        for (HallRow row : halls.values()) {
            if (row.inviteCode.equals(code.trim())) return row;
        }
        throw new IllegalStateException("초대 코드를 다시 확인해 주세요.");
    }

    private String newId(String prefix) {
        return prefix + "-new-" + nextId++;
    }

    private static String newInviteCode() {
        return String.format(Locale.ROOT, "%06d", new Random().nextInt(1_000_000));
    }

    /** 화면은 등록이 끝나면 녹음 파일을 지우므로 서버처럼 따로 보관한다. */
    private static File keep(File audio) {
        if (audio == null) return null;
        try {
            File copy = File.createTempFile("fake-audio", ".m4a");
            Files.copy(audio.toPath(), copy.toPath(), StandardCopyOption.REPLACE_EXISTING);
            return copy;
        } catch (IOException e) {
            throw new IllegalStateException("추억을 저장하지 못했어요.");
        }
    }

    /** 올린 사진을 앱 캐시에 저장하고 그 경로를 주소로 쓴다. */
    private static String save(byte[] jpeg) {
        if (jpeg == null) return null;
        try {
            File file = File.createTempFile("fake-photo", ".jpg");
            try (FileOutputStream out = new FileOutputStream(file)) {
                out.write(jpeg);
            }
            return file.getAbsolutePath();
        } catch (IOException e) {
            throw new IllegalStateException("사진을 저장하지 못했어요.");
        }
    }

    // ---- 저장 ----

    private HallRow addHall(String id, String name, String inviteCode) {
        HallRow row = new HallRow();
        row.id = id;
        row.name = name;
        row.inviteCode = inviteCode;
        halls.put(id, row);
        return row;
    }

    private static Subject putSubject(HallRow hall, String id, String name, String start,
                                      String end, String photoUrl) {
        Subject subject = make(Subject.class, "id", id, "name", name, "periodStart", start,
                "periodEnd", end, "photoUrl", photoUrl);
        hall.subjects.put(id, subject);
        return subject;
    }

    private ExhibitRow putExhibit(String id, String hallId, ExhibitForm form, String uploaderId,
                                  String createdAt, String photoUrl) {
        ExhibitRow e = new ExhibitRow();
        e.id = id;
        e.hallId = hallId;
        e.form = form;
        e.uploaderId = uploaderId;
        e.createdAt = createdAt;
        e.photoUrl = photoUrl;
        exhibits.put(id, e);
        return e;
    }

    private MemoryRow putMemory(String id, String exhibitId, String authorId, String visitorName,
                                String title, long durationMs, String createdAt,
                                File audio) {
        MemoryRow m = new MemoryRow();
        m.id = id;
        m.exhibitId = exhibitId;
        m.authorId = authorId;
        m.visitorName = visitorName;
        m.title = title;
        m.durationMs = durationMs;
        m.createdAt = createdAt;
        m.audio = audio;
        memories.put(id, m);
        return m;
    }

    // ---- 예시 데이터 ----

    private static ExhibitForm form(String title, String description, String... userIds) {
        ExhibitForm form = new ExhibitForm();
        form.title = title;
        form.description = description;
        form.subjectUserIds = Arrays.asList(userIds);
        return form;
    }

    private void seedMemory(String id, String exhibitId, String authorId, String title,
                            int seconds, String createdAt) {
        putMemory(id, exhibitId, authorId, null, title, seconds * 1000L,
                createdAt, null);
    }

    private void seed() {
        nicknames.put(ME, "막내딸");
        nicknames.put(MOM, "엄마");
        nicknames.put(DAD, "아빠");
        nicknames.put(SISTER, "큰언니");
        nicknames.put(STRANGER, "지수");

        HallRow family = addHall("hall-family", "우리 가족의 이야기", "482917");
        family.roles.put(ME, Hall.ROLE_ADMIN);
        family.roles.put(MOM, Hall.ROLE_MEMBER);
        family.roles.put(DAD, Hall.ROLE_MEMBER);
        family.roles.put(SISTER, Hall.ROLE_MEMBER);

        HallRow grandma = addHall("hall-grandma", "할머니 추모관", "130425");
        grandma.roles.put(MOM, Hall.ROLE_ADMIN);
        grandma.roles.put(ME, Hall.ROLE_MEMBER);
        putSubject(grandma, "subject-grandma", "할머니", "1938-04-02", "2021-11-20", null);

        // 내가 구성원이 아닌 전시관. 방문자 화면과 초대 코드 참여를 확인할 때 쓴다.
        HallRow friends = addHall("hall-friends", "스물둘의 우리", "220815");
        friends.roles.put(STRANGER, Hall.ROLE_ADMIN);

        putExhibit("exhibit-summer", family.id, form("우리의 여름날",
                "그날의 햇살과 웃음소리를 기억하며. 처음으로 온 가족이 함께 떠난 바다 여행이었어요."
                        + " 해가 질 때까지 모래사장에 앉아 있었죠.", MOM, DAD),
                ME, "2022-08-15", SUMMER_PHOTO);
        putExhibit("exhibit-trip", family.id, form("가족여행", "", ME, SISTER),
                DAD, "2021-07-24", null);
        ExhibitForm letter = form("스무 살의 송희에게", "", ME);
        letter.openDate = "2046-03-02";
        letter.recipientId = ME;
        putExhibit("exhibit-letter", family.id, letter, MOM, "2026-03-02", null);
        ExhibitForm first = form("첫 돌", "", ME);
        first.privateExhibit = true;
        putExhibit("exhibit-first", family.id, first, ME, "2026-03-11", null);
        ExhibitForm secret = form("아빠의 비밀 사진", "", DAD);
        secret.privateExhibit = true;
        putExhibit("exhibit-secret", family.id, secret, DAD, "2026-04-01", null);
        ExhibitForm spring = form("할머니의 봄", "마당에 목련이 피던 날.");
        spring.subjectIds = Arrays.asList("subject-grandma");
        putExhibit("exhibit-grandma", grandma.id, spring, MOM, "2022-04-05", null);
        putExhibit("exhibit-graduation", friends.id, form("졸업하던 날", "", STRANGER),
                STRANGER, "2022-02-18", SUMMER_PHOTO);

        seedMemory("summer-mom", "exhibit-summer", MOM, "그날 우리가 나눈 이야기", 84, "2026-03-02");
        seedMemory("summer-dad", "exhibit-summer", DAD, "처음으로 함께 갔던 바다", 135, "2026-03-05");
        seedMemory("summer-me", "exhibit-summer", ME, "잊지 못할 여름의 기억", 58, "2026-03-11");
        putMemory("summer-visitor", "exhibit-summer", null, "이모", null,
                32_000, "2026-04-20", null);
        seedMemory("trip-dad", "exhibit-trip", DAD, "길을 잃었던 밤", 102, "2026-03-07");
        seedMemory("trip-sister", "exhibit-trip", SISTER, "휴게소 우동 이야기", 47, "2026-03-09");
        seedMemory("letter-mom", "exhibit-letter", MOM, "스무 살이 된 너에게", 160, "2026-03-02");
        seedMemory("first-me", "exhibit-first", ME, null, 25, "2026-03-11");
        seedMemory("grandma-mom", "exhibit-grandma", MOM, "엄마의 목련", 91, "2026-04-05");
        seedMemory("grandma-me", "exhibit-grandma", ME, "할머니 손을 잡고", 66, "2026-04-06");
        seedMemory("graduation-owner", "exhibit-graduation", STRANGER, "비가 왔던 졸업식", 40, "2026-02-18");
    }
}

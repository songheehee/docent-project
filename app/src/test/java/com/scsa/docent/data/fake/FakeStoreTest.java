package com.scsa.docent.data.fake;

import static org.junit.Assert.*;

import com.scsa.docent.data.model.Exhibit;
import com.scsa.docent.data.model.ExhibitRequests.ExhibitEntry;
import com.scsa.docent.data.model.ExhibitRequests.ExhibitForm;
import com.scsa.docent.data.model.ExhibitRequests.Visit;
import com.scsa.docent.data.model.Hall;
import com.scsa.docent.data.model.Memory;
import com.scsa.docent.data.model.Subject;

import org.junit.Test;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** 예시 데이터 저장소가 기획서의 권한 정책대로 동작하는지 확인한다. */
public class FakeStoreTest {
    private final FakeStore store = new FakeStore(LocalDate.of(2026, 12, 16));

    private static void assertEntry(FakeStore store, String id, boolean member, boolean locked) {
        ExhibitEntry entry = store.getEntry(id);
        assertEquals(id, member, entry.isMember());
        assertEquals(id, locked, entry.isLocked());
    }

    @Test
    public void entryFollowsAccessRules() {
        assertEntry(store, "exhibit-summer", true, false);
        assertEntry(store, "exhibit-first", true, false);
        assertEntry(store, "exhibit-secret", false, false);
        assertEntry(store, "exhibit-graduation", false, false);
        assertEntry(store, "exhibit-letter", true, true);
        assertEquals(7016, store.getExhibit("exhibit-letter").getDaysLeft());
    }

    @Test
    public void capsuleOpensOnOpenDate() {
        FakeStore later = new FakeStore(LocalDate.of(2046, 3, 2));
        assertEntry(later, "exhibit-letter", true, false);
        assertEquals(1, later.getMemories("exhibit-letter").size());
    }

    @Test
    public void lockedCapsuleListsMemoriesWithoutAudio() {
        assertFalse(store.getMemories("exhibit-letter").isEmpty());
        assertThrows(IllegalStateException.class, () -> store.getAudio("letter-mom"));
        for (Memory m : store.getHallMemories("hall-family")) {
            assertNotEquals("exhibit-letter", m.getExhibitId());
        }
    }

    @Test
    public void othersPrivateExhibitIsNotListedOrReadable() {
        for (Exhibit e : store.getExhibits("hall-family")) {
            assertNotEquals("exhibit-secret", e.getId());
        }
        assertThrows(IllegalStateException.class, () -> store.getExhibit("exhibit-secret"));
    }

    @Test
    public void visitorHearsOnlyOwnMemory() throws IOException {
        store.addVisitorMemory("exhibit-graduation", null, 1000, "송희", null);
        assertThrows(IllegalStateException.class, () -> store.getMemories("exhibit-graduation"));
        assertThrows(IllegalStateException.class, () -> store.getAudio("graduation-owner"));
        Visit visit = store.getVisit("exhibit-graduation");
        assertEquals(2, visit.getMemoryCount());
        assertEquals(1, visit.getMemories().size());
        assertTrue(store.getAudio(visit.getMemories().get(0).getId()).length() > 0);
        assertFalse(visit.getMemories().get(0).isMine());
        store.joinHall("220815", null);
        Memory m = store.getMemories("exhibit-graduation").get(0);
        assertTrue(m.isVisitor());
        assertEquals("송희", m.getAuthorNickname());
    }

    @Test
    public void visitorSeesPhotoOnlyWhenItIsOpen() {
        assertNotNull(store.getVisit("exhibit-graduation").getPhotoUrl());
        ExhibitForm form = new ExhibitForm();
        form.title = "비밀";
        form.privateExhibit = true;
        String id = store.createExhibit("hall-family", form, new byte[]{1}).getId();
        assertNull(store.getVisit(id).getPhotoUrl());
        form.privateExhibit = false;
        form.openDate = "2026-12-17";
        assertNull(store.getVisit(id).getPhotoUrl());
        form.openDate = "2026-12-16";
        assertNotNull(store.getVisit(id).getPhotoUrl());
    }

    @Test
    public void hallsAreSortedByName() {
        store.joinHall("220815", null);
        store.createHall("가나다", null, null);
        List<String> names = new ArrayList<>();
        for (Hall hall : store.getMyHalls()) names.add(hall.getName());
        assertEquals(Arrays.asList("가나다", "스물둘의 우리", "우리 가족의 이야기", "할머니 추모관"), names);
    }

    @Test
    public void hallNicknameAppliesOnlyToThatHall() {
        assertEquals("반장", store.joinHall("220815", "반장").getMyNickname());
        store.updateMyNickname("hall-family", "둘째");
        for (Memory m : store.getMyMemories()) {
            assertEquals("hall-family".equals(m.getHallId()) ? "둘째" : "막내딸", m.getAuthorNickname());
        }
        store.updateMyNickname("hall-family", null);
        for (Memory m : store.getMyMemories()) assertEquals("막내딸", m.getAuthorNickname());
    }

    @Test
    public void newExhibitAppearsInHallWithAddedSubject() {
        Subject dog = store.addSubject("hall-family", "콩이", "2012-05-01", null, null);
        ExhibitForm form = new ExhibitForm();
        form.title = "산책";
        form.openDate = "2026-12-17";
        form.subjectIds.add(dog.getId());
        Exhibit created = store.createExhibit("hall-family", form, null);
        assertTrue(created.isLocked());
        assertEquals(1, created.getDaysLeft());
        assertEquals("콩이", created.getSubjects().get(0).getName());
        assertEquals(5, store.getExhibits("hall-family").size());
    }

    @Test
    public void recordedAudioIsKeptAfterTheScreenDeletesIt() throws IOException {
        File recording = File.createTempFile("recording", ".m4a");
        Files.write(recording.toPath(), new byte[]{1, 2, 3});
        Memory m = store.addMemory("exhibit-summer", recording, 3000, "파도 소리");
        assertTrue(recording.delete());
        assertEquals(3, store.getAudio(m.getId()).length());
        assertEquals("파도 소리", store.getMemories("exhibit-summer").get(0).getTitle());
    }

    @Test
    public void joiningByCodeMakesMeMember() {
        assertFalse(store.findInvite("220815").isAlreadyMember());
        assertEquals(Hall.ROLE_MEMBER, store.joinHall("220815", null).getMyRole());
        assertEntry(store, "exhibit-graduation", true, false);
    }

    @Test
    public void lastAdminCannotLeave() {
        assertThrows(IllegalStateException.class, () -> store.leaveHall("hall-family", true));
        store.transferAdmin("hall-family", "user-mom");
        assertEquals(Hall.ROLE_MEMBER, store.getHall("hall-family").getMyRole());
        store.leaveHall("hall-family", false);
        assertEquals(1, store.getMyHalls().size());
    }

    @Test
    public void leavingKeepsOrDeletesMyMemories() {
        // 초대 코드는 관리자에게만 보이므로 넘기기 전에 받아 둔다
        String code = store.getHall("hall-family").getInviteCode();
        store.transferAdmin("hall-family", "user-mom");
        int all = store.getMemories("exhibit-summer").size();

        store.leaveHall("hall-family", false);
        store.joinHall(code, null);
        assertEquals(all, store.getMemories("exhibit-summer").size());

        store.leaveHall("hall-family", true);
        store.joinHall(code, null);
        List<Memory> left = store.getMemories("exhibit-summer");
        assertEquals(all - 1, left.size());
        for (Memory m : left) assertFalse(m.isMine());
    }

    @Test
    public void nicknameChangeAppliesToExistingMemories() {
        store.updateProfile("막둥이", "송희");
        for (Memory m : store.getMyMemories()) assertEquals("막둥이", m.getAuthorNickname());
    }

    @Test
    public void onlyAuthorOrAdminCanDelete() {
        assertThrows(IllegalStateException.class, () -> store.deleteMemory("grandma-mom"));
        store.deleteMemory("grandma-me");
        store.deleteMemory("summer-mom");
        assertEquals(3, store.getMemories("exhibit-summer").size());
    }
}

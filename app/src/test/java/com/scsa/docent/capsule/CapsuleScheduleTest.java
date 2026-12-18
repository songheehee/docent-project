package com.scsa.docent.capsule;

import static org.junit.Assert.assertEquals;

import com.scsa.docent.capsule.CapsuleSchedule.Capsule;

import org.junit.Test;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class CapsuleScheduleTest {
    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 17, 15, 30);

    /** "2026-12-25" 는 시각 없이(00:00), "2026-12-25 09:10" 은 그 시각에 열린다 */
    private static List<Capsule> capsules(String... times) {
        List<Capsule> list = new ArrayList<>();
        for (String t : times) {
            String[] parts = t.split(" ");
            list.add(new Capsule("id-" + t, "title", parts[0], parts.length > 1 ? parts[1] : null));
        }
        return list;
    }

    private static String times(List<Capsule> list) {
        StringBuilder text = new StringBuilder();
        for (Capsule c : list) {
            text.append(c.openDate).append(c.openTime == null ? "" : " " + c.openTime).append(", ");
        }
        return text.length() == 0 ? "" : text.substring(0, text.length() - 2);
    }

    @Test
    public void alarmIsAtTheFirstOpeningInKoreanTime() {
        long time = CapsuleSchedule.nextOpening(capsules("2027-03-02", "2026-12-25 09:10", "2026-12-25 20:00"));
        assertEquals(Instant.parse("2026-12-25T00:10:00Z").toEpochMilli(), time);
        assertEquals(-1, CapsuleSchedule.nextOpening(Collections.emptyList()));
    }

    @Test
    public void capsuleWithoutTimeOpensAtMidnight() {
        assertEquals(Instant.parse("2026-12-24T15:00:00Z").toEpochMilli(),
                CapsuleSchedule.nextOpening(capsules("2026-12-25")));
    }

    @Test
    public void capsuleOpensAtItsTime() {
        assertEquals("2026-12-16, 2026-12-17, 2026-12-17 15:30", times(CapsuleSchedule.open(
                capsules("2026-12-16", "2026-12-17", "2026-12-17 15:30", "2026-12-17 15:31", "2026-12-18"), NOW)));
    }

    @Test
    public void mergeReplacesWaitingAndKeepsUnannounced() {
        // 12-17 은 아직 알리지 못한 것, 12-20 은 그 사이 지워진 것
        assertEquals("2026-12-17, 2026-12-17 16:00, 2026-12-31", times(CapsuleSchedule.merge(
                capsules("2026-12-17", "2026-12-20"), capsules("2026-12-17 16:00", "2026-12-31"), NOW)));
        // 이미 알린 것이 서버에서 아직 잠겨 있다고 와도 다시 알리지 않는다
        assertEquals("", times(CapsuleSchedule.merge(
                Collections.emptyList(), capsules("2026-12-17 15:00"), NOW)));
    }
}

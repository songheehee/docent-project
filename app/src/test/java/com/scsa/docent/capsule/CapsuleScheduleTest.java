package com.scsa.docent.capsule;

import static org.junit.Assert.assertEquals;

import com.scsa.docent.capsule.CapsuleSchedule.Capsule;

import org.junit.Test;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class CapsuleScheduleTest {
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 17);

    private static List<Capsule> capsules(String... dates) {
        List<Capsule> list = new ArrayList<>();
        for (String date : dates) list.add(new Capsule("id-" + date, "title", date));
        return list;
    }

    private static String dates(List<Capsule> list) {
        StringBuilder text = new StringBuilder();
        for (Capsule c : list) text.append(c.openDate).append(' ');
        return text.toString().trim();
    }

    @Test
    public void alarmIsAtKoreanMidnightOfTheFirstOpening() {
        long time = CapsuleSchedule.nextOpening(capsules("2027-03-02", "2026-12-25"));
        assertEquals(Instant.parse("2026-12-24T15:00:00Z").toEpochMilli(), time);
        assertEquals(-1, CapsuleSchedule.nextOpening(Collections.emptyList()));
    }

    @Test
    public void capsuleOpensOnItsDate() {
        assertEquals("2026-12-16 2026-12-17", dates(CapsuleSchedule.open(
                capsules("2026-12-16", "2026-12-17", "2026-12-18"), TODAY)));
    }

    @Test
    public void mergeReplacesWaitingAndKeepsUnannounced() {
        // 12-17 은 아직 알리지 못한 것, 12-20 은 그 사이 지워진 것
        assertEquals("2026-12-17 2026-12-31", dates(CapsuleSchedule.merge(
                capsules("2026-12-17", "2026-12-20"), capsules("2026-12-31"), TODAY)));
        // 이미 알린 것이 서버에서 아직 잠겨 있다고 와도 다시 알리지 않는다
        assertEquals("", dates(CapsuleSchedule.merge(
                Collections.emptyList(), capsules("2026-12-17"), TODAY)));
    }
}

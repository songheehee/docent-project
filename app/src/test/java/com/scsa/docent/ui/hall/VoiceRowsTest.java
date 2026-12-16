package com.scsa.docent.ui.hall;

import static org.junit.Assert.*;

import com.google.gson.Gson;
import com.scsa.docent.data.model.Memory;

import org.junit.Test;

import java.util.Arrays;
import java.util.List;

public class VoiceRowsTest {
    private static Memory memory(String authorId, String name) {
        return new Gson().fromJson(String.format(
                "{exhibitId:'e', authorId:%s, authorNickname:'%s', visitor:%b}",
                authorId, name, authorId == null), Memory.class);
    }

    private final List<VoiceGroup> groups = VoiceRows.group(Arrays.asList(
            memory(null, "이모"), memory("me", "나"), memory(null, "수진"),
            memory("mom", "엄마"), memory("mom", "엄마"), memory(null, "이모")));

    @Test
    public void memoriesAreGroupedByPerson() {
        assertEquals(3, groups.size());
        assertEquals(3, groups.get(0).memories.size());
        assertEquals(1, groups.get(2).exhibitCount());
    }

    @Test
    public void othersComeFirstThenMeThenVisitors() {
        List<VoiceRows.Row> rows = VoiceRows.build(groups, "me", null);
        assertEquals(3, rows.size());
        assertEquals("mom", rows.get(0).group.userId);
        assertTrue(rows.get(1).isMe);
        assertNull(rows.get(2).group.userId);
        assertFalse(rows.get(2).isMe);
    }

    @Test
    public void expandedPersonIsFollowedByTheirMemories() {
        List<VoiceRows.Row> rows = VoiceRows.build(groups, "me", "mom");
        assertEquals(5, rows.size());
        assertNull(rows.get(0).memory);
        assertNotNull(rows.get(1).memory);
        assertNotNull(rows.get(2).memory);
        assertNull(rows.get(3).memory);
    }

    @Test
    public void visitorNamesAreCountedOnce() {
        assertEquals(Arrays.asList("이모", "수진"), VoiceRows.visitorNames(groups.get(0)));
    }
}

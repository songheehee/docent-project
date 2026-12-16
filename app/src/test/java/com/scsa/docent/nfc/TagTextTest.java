package com.scsa.docent.nfc;

import static org.junit.Assert.*;

import org.junit.Test;

public class TagTextTest {

    @Test
    public void readsBackWhatWasWritten() {
        assertEquals("exhibit-1", TagText.exhibitId(TagText.of("hall-1", "exhibit-1")));
    }

    @Test
    public void rejectsOtherTags() {
        assertNull(TagText.exhibitId(null));
        assertNull(TagText.exhibitId(""));
        assertNull(TagText.exhibitId("https://example.com"));
        assertNull(TagText.exhibitId("docent:hall-only"));
        assertNull(TagText.exhibitId("docent:hall:"));
        assertNull(TagText.exhibitId("docent:a:b:c"));
    }
}

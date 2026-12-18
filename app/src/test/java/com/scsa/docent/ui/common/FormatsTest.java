package com.scsa.docent.ui.common;

import static org.junit.Assert.*;

import org.junit.Test;

public class FormatsTest {

    @Test
    public void datesAndDurations() {
        assertEquals("2022.08.15", Formats.date("2022-08-15"));
        assertEquals("2022년 8월 5일", Formats.longDate("2022-08-05"));
        assertEquals("08.15", Formats.monthDay("2022-08-15"));
        assertEquals("2022.08.15", Formats.date("2022-08-15T10:20:30"));
        assertEquals("2022년 8월 15일", Formats.longDate("2022-08-15T10:20:30"));
        assertEquals("01:24", Formats.duration(84_000));
    }

    @Test
    public void initialKeepsEmojiWhole() {
        assertEquals("막", Formats.initial("막내딸"));
        assertEquals("🐶", Formats.initial("🐶콩이"));
        assertEquals("", Formats.initial(""));
    }
}

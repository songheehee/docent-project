package com.scsa.docent.ui.gallery;

import com.google.gson.Gson;
import com.scsa.docent.data.model.Exhibit;

import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;

public class MyCapsulesTest {
    private final Gson gson = new Gson();

    @Test public void excludesOrdinaryPhotosAndOtherMembersCapsules() {
        Exhibit photo = gson.fromJson("{'mine':true}", Exhibit.class);
        Exhibit other = gson.fromJson("{'openDate':'2046-03-02'}", Exhibit.class);
        Exhibit mine = capsule("2046-03-02", "14:00", true);
        GalleryViewModel.Content content = new GalleryViewModel.Content(
                List.of(), List.of(photo, other, mine));
        assertEquals(List.of(mine), content.myCapsules());
    }

    @Test public void upcomingByTimeThenOpenedNewestFirst() {
        Exhibit noon = capsule("2046-03-02", "12:00", true);
        Exhibit morning = capsule("2046-03-02", "09:00", true);
        Exhibit older = capsule("2025-01-01", "00:00", false);
        Exhibit newer = capsule("2026-01-01", "12:00", false);
        GalleryViewModel.Content content = new GalleryViewModel.Content(
                List.of(), List.of(older, noon, newer, morning));
        assertEquals(List.of(morning, noon, newer, older), content.myCapsules());
    }

    private Exhibit capsule(String day, String time, boolean locked) {
        return gson.fromJson("{'mine':true,'openDate':'" + day + "','openTime':'"
                + time + "','locked':" + locked + "}", Exhibit.class);
    }
}

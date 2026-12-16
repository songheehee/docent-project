package com.scsa.docent.ui.gallery;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.scsa.docent.data.model.Exhibit;
import com.scsa.docent.data.model.Hall;
import com.scsa.docent.data.repository.ResultCallback;
import com.scsa.docent.di.ServiceLocator;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** 참여한 전시관마다 전시품을 받아 하나로 모은다. */
public class GalleryViewModel extends ViewModel {

    static final class Content {
        final List<Hall> halls;
        /** 모든 전시관의 전시품, 최신순 */
        final List<Exhibit> exhibits;

        Content(List<Hall> halls, List<Exhibit> exhibits) {
            this.halls = halls;
            this.exhibits = exhibits;
        }

        /** @param hallId null 이면 모든 전시관 */
        List<Exhibit> of(String hallId) {
            if (hallId == null) return exhibits;
            List<Exhibit> result = new ArrayList<>();
            for (Exhibit e : exhibits) if (hallId.equals(e.getHallId())) result.add(e);
            return result;
        }

        boolean hasHall(String hallId) {
            for (Hall h : halls) if (h.getId().equals(hallId)) return true;
            return false;
        }
    }

    private final MutableLiveData<Content> content = new MutableLiveData<>();
    private final MutableLiveData<String> error = new MutableLiveData<>();
    private int lastLoad;

    /** 골라 보는 전시관. null 이면 전체 */
    String selectedHallId;

    LiveData<Content> getContent() {
        return content;
    }

    LiveData<String> getError() {
        return error;
    }

    void load() {
        int load = ++lastLoad;
        ServiceLocator.hallRepository().getMyHalls(new ResultCallback<>() {
            @Override
            public void onSuccess(List<Hall> halls) {
                if (load == lastLoad) loadExhibits(load, halls);
            }

            @Override
            public void onError(Exception e) {
                fail(load, e);
            }
        });
    }

    private void loadExhibits(int load, List<Hall> halls) {
        List<Exhibit> all = new ArrayList<>();
        if (halls.isEmpty()) content.setValue(new Content(halls, all));
        int[] waiting = {halls.size()};
        for (Hall hall : halls) {
            ServiceLocator.exhibitRepository().getExhibits(hall.getId(), new ResultCallback<>() {
                @Override
                public void onSuccess(List<Exhibit> exhibits) {
                    if (load != lastLoad) return;
                    all.addAll(exhibits);
                    if (--waiting[0] > 0) return;
                    all.sort(Comparator.comparing(Exhibit::getCreatedAt).reversed());
                    content.setValue(new Content(halls, all));
                }

                @Override
                public void onError(Exception e) {
                    fail(load, e);
                }
            });
        }
    }

    /** 그 뒤에 도착하는 나머지 응답은 무시한다. */
    private void fail(int load, Exception e) {
        if (load != lastLoad) return;
        lastLoad++;
        error.setValue(e.getMessage());
    }
}

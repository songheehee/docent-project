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

    public static final class Content {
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

        /** 내가 등록한 타임캡슐. 공개 예정은 가까운 순, 공개된 것은 최신순. */
        public List<Exhibit> myCapsules() {
            List<Exhibit> result = new ArrayList<>();
            for (Exhibit e : exhibits) {
                if (e.isMine() && e.getOpenDate() != null) result.add(e);
            }
            Comparator<Exhibit> date = Comparator.comparing(Exhibit::getOpenDate)
                    .thenComparing(e -> e.getOpenTime() == null ? "00:00" : e.getOpenTime());
            result.sort((a, b) -> {
                if (a.isLocked() != b.isLocked()) return a.isLocked() ? -1 : 1;
                return a.isLocked() ? date.compare(a, b) : date.compare(b, a);
            });
            return result;
        }

        public String hallName(String id) {
            for (Hall hall : halls) if (hall.getId().equals(id)) return hall.getName();
            return "";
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

    public LiveData<Content> getContent() {
        return content;
    }

    public LiveData<String> getError() {
        return error;
    }

    private final MutableLiveData<Boolean> loading = new MutableLiveData<>(false);

    LiveData<Boolean> getLoading() {
        return loading;
    }

    public void load() {
        loading.setValue(true);
        error.setValue(null);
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
        if (halls.isEmpty()) {
            content.setValue(new Content(halls, all));
            loading.setValue(false);
            return;
        }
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
                    loading.setValue(false);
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
        loading.setValue(false);
        error.setValue(e.getMessage());
    }
}

package com.scsa.docent.data.fake;

import com.scsa.docent.data.model.Exhibit;
import com.scsa.docent.data.model.ExhibitRequests.ExhibitEntry;
import com.scsa.docent.data.model.ExhibitRequests.ExhibitForm;
import com.scsa.docent.data.repository.ExhibitRepository;
import com.scsa.docent.data.repository.ResultCallback;

import java.util.List;

public class FakeExhibitRepository implements ExhibitRepository {
    private final FakeStore store;
    private final FakeExecutor executor = new FakeExecutor();

    public FakeExhibitRepository(FakeStore store) {
        this.store = store;
    }

    @Override
    public void createExhibit(String hallId, ExhibitForm form, byte[] photoJpeg,
                              ResultCallback<Exhibit> callback) {
        executor.run(() -> store.createExhibit(hallId, form, photoJpeg), callback);
    }

    @Override
    public void getExhibits(String hallId, ResultCallback<List<Exhibit>> callback) {
        executor.run(() -> store.getExhibits(hallId), callback);
    }

    @Override
    public void getExhibit(String exhibitId, ResultCallback<Exhibit> callback) {
        executor.run(() -> store.getExhibit(exhibitId), callback);
    }

    @Override
    public void updateExhibit(String exhibitId, ExhibitForm form, ResultCallback<Exhibit> callback) {
        executor.run(() -> store.updateExhibit(exhibitId, form), callback);
    }

    @Override
    public void deleteExhibit(String exhibitId, ResultCallback<Void> callback) {
        executor.runVoid(() -> store.deleteExhibit(exhibitId), callback);
    }

    @Override
    public void testOpenCapsule(String exhibitId, ResultCallback<Void> callback) {
        executor.runVoid(() -> store.openCapsule(exhibitId), callback);
    }

    @Override
    public void getEntry(String exhibitId, ResultCallback<ExhibitEntry> callback) {
        executor.run(() -> store.getEntry(exhibitId), callback);
    }
}

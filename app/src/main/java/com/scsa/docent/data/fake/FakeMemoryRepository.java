package com.scsa.docent.data.fake;

import com.scsa.docent.data.model.ExhibitRequests.Visit;
import com.scsa.docent.data.model.Memory;
import com.scsa.docent.data.repository.MemoryRepository;
import com.scsa.docent.data.repository.ResultCallback;

import java.io.File;
import java.util.List;

public class FakeMemoryRepository implements MemoryRepository {
    private final FakeStore store;
    private final FakeExecutor executor = new FakeExecutor();

    public FakeMemoryRepository(FakeStore store) {
        this.store = store;
    }

    @Override
    public void addMemory(String exhibitId, File audioFile, long durationMs,
                          String title, ResultCallback<Memory> callback) {
        executor.run(() -> store.addMemory(exhibitId, audioFile, durationMs, title), callback);
    }

    @Override
    public void addVisitorMemory(String exhibitId, File audioFile, long durationMs,
                                 String visitorName, String title, ResultCallback<Void> callback) {
        executor.runVoid(() -> store.addVisitorMemory(exhibitId, audioFile, durationMs, visitorName, title),
                callback);
    }

    @Override
    public void getVisit(String exhibitId, ResultCallback<Visit> callback) {
        executor.run(() -> store.getVisit(exhibitId), callback);
    }

    @Override
    public void getMemories(String exhibitId, ResultCallback<List<Memory>> callback) {
        executor.run(() -> store.getMemories(exhibitId), callback);
    }

    @Override
    public void getHallMemories(String hallId, ResultCallback<List<Memory>> callback) {
        executor.run(() -> store.getHallMemories(hallId), callback);
    }

    @Override
    public void getMyMemories(ResultCallback<List<Memory>> callback) {
        executor.run(store::getMyMemories, callback);
    }

    @Override
    public void downloadAudio(Memory memory, File cacheDir, ResultCallback<File> callback) {
        executor.run(() -> store.getAudio(memory.getId()), callback);
    }

    @Override
    public void updateTitle(String memoryId, String title, ResultCallback<Memory> callback) {
        executor.run(() -> store.updateTitle(memoryId, title), callback);
    }

    @Override
    public void deleteMemory(String memoryId, ResultCallback<Void> callback) {
        executor.runVoid(() -> store.deleteMemory(memoryId), callback);
    }
}

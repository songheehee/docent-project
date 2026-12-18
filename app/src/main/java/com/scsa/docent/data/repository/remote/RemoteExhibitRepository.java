package com.scsa.docent.data.repository.remote;

import com.scsa.docent.data.model.Exhibit;
import com.scsa.docent.data.model.ExhibitRequests.ExhibitEntry;
import com.scsa.docent.data.model.ExhibitRequests.ExhibitForm;
import com.scsa.docent.data.repository.ExhibitRepository;
import com.scsa.docent.data.repository.ResultCallback;
import com.scsa.docent.network.ApiService;

import java.util.ArrayList;
import java.util.List;

import okhttp3.RequestBody;

public class RemoteExhibitRepository implements ExhibitRepository {

    private final ApiService api;

    public RemoteExhibitRepository(ApiService api) {
        this.api = api;
    }

    @Override
    public void createExhibit(String hallId, ExhibitForm form, byte[] photoJpeg, ResultCallback<Exhibit> callback) {
        RemoteCall.enqueue(api.createExhibit(hallId,
                RemoteCall.jpeg("photo", photoJpeg),
                RemoteCall.text(form.title),
                RemoteCall.text(form.description),
                RemoteCall.text(String.valueOf(form.privateExhibit)),
                RemoteCall.text(form.openDate),
                RemoteCall.text(form.openTime),
                RemoteCall.text(form.recipientId),
                texts(form.subjectUserIds),
                texts(form.subjectIds)), callback);
    }

    @Override
    public void getExhibits(String hallId, ResultCallback<List<Exhibit>> callback) {
        RemoteCall.enqueue(api.getExhibits(hallId), callback);
    }

    @Override
    public void getExhibit(String exhibitId, ResultCallback<Exhibit> callback) {
        RemoteCall.enqueue(api.getExhibit(exhibitId), callback);
    }

    @Override
    public void updateExhibit(String exhibitId, ExhibitForm form, ResultCallback<Exhibit> callback) {
        RemoteCall.enqueue(api.updateExhibit(exhibitId, form), callback);
    }

    @Override
    public void deleteExhibit(String exhibitId, ResultCallback<Void> callback) {
        RemoteCall.enqueue(api.deleteExhibit(exhibitId), callback);
    }

    @Override
    public void testOpenCapsule(String exhibitId, ResultCallback<Void> callback) {
        RemoteCall.enqueue(api.testOpenCapsule(exhibitId), callback);
    }

    @Override
    public void getEntry(String exhibitId, ResultCallback<ExhibitEntry> callback) {
        RemoteCall.enqueue(api.getEntry(exhibitId), callback);
    }

    /** 같은 이름의 part 를 여러 개 보내기 위해 문자열 목록을 RequestBody 목록으로 바꾼다 */
    private static List<RequestBody> texts(List<String> values) {
        List<RequestBody> parts = new ArrayList<>();
        if (values != null) {
            for (String v : values) parts.add(RemoteCall.text(v));
        }
        return parts;
    }
}

package com.scsa.docent.ui.register;

import android.app.Application;
import android.net.Uri;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.SavedStateHandle;

import com.scsa.docent.R;
import com.scsa.docent.di.ServiceLocator;
import com.scsa.docent.data.model.Exhibit;
import com.scsa.docent.data.model.ExhibitRequests.ExhibitForm;
import com.scsa.docent.data.model.Member;
import com.scsa.docent.data.model.Subject;
import com.scsa.docent.data.repository.ResultCallback;
import com.scsa.docent.ui.common.LiveDataCallback;
import com.scsa.docent.ui.common.Photos;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * 전시품 등록·수정에 입력한 값. 카메라를 여는 동안 앱이 종료되어도 이어서 쓸 수 있게
 * 고른 값은 SavedStateHandle 에 둔다.
 */
public class ExhibitRegisterViewModel extends AndroidViewModel {
    private static final String CAMERA_PATH = "cameraPath";

    /** 수정할 때는 서버에 있는 사진 주소 */
    final MutableLiveData<String> photoPath;
    final MutableLiveData<String> kind;
    final MutableLiveData<Boolean> isPrivate;
    final MutableLiveData<Boolean> isCapsule;
    final MutableLiveData<String> openDate;
    final MutableLiveData<String> recipientId;
    final MutableLiveData<ArrayList<String>> subjectKeys;

    /** 수정할 전시품의 원래 값이 채워졌는지 */
    private final MutableLiveData<Boolean> filled;
    private final MutableLiveData<Exhibit> original = new MutableLiveData<>();
    private final MutableLiveData<Exhibit> updated = new MutableLiveData<>();
    private final MutableLiveData<List<Member>> members = new MutableLiveData<>();
    private final MutableLiveData<List<Subject>> subjects = new MutableLiveData<>();
    private final MediatorLiveData<List<Person>> people = new MediatorLiveData<>();
    private final MutableLiveData<Boolean> photoLoading = new MutableLiveData<>(false);
    private final MutableLiveData<Boolean> saving = new MutableLiveData<>(false);
    private final MutableLiveData<Exhibit> created = new MutableLiveData<>();
    private final MutableLiveData<String> error = new MutableLiveData<>();

    private final SavedStateHandle state;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    public ExhibitRegisterViewModel(@NonNull Application app, @NonNull SavedStateHandle state) {
        super(app);
        this.state = state;
        photoPath = state.getLiveData("photoPath", null);
        kind = state.getLiveData("kind", Exhibit.KIND_PHOTO);
        isPrivate = state.getLiveData("isPrivate", false);
        isCapsule = state.getLiveData("isCapsule", false);
        openDate = state.getLiveData("openDate", null);
        recipientId = state.getLiveData("recipientId", null);
        subjectKeys = state.getLiveData("subjectKeys", new ArrayList<>());
        filled = state.getLiveData("filled", false);
        people.addSource(members, loaded -> combinePeople());
        people.addSource(subjects, loaded -> combinePeople());
    }

    /** 주인공 후보. 구성원 다음에 앱을 쓰지 않는 주인공이 온다. */
    LiveData<List<Person>> getPeople() {
        return people;
    }

    private void combinePeople() {
        if (members.getValue() == null || subjects.getValue() == null) return;
        List<Person> all = new ArrayList<>();
        for (Member m : members.getValue()) all.add(new Person(m));
        for (Subject s : subjects.getValue()) all.add(new Person(s));
        people.setValue(all);
    }

    LiveData<Boolean> getPhotoLoading() {
        return photoLoading;
    }

    LiveData<Boolean> getSaving() {
        return saving;
    }

    LiveData<Boolean> getFilled() {
        return filled;
    }

    /** 입력칸을 채울 원래 값. 한 번 채우면 originalShown 으로 비운다. */
    LiveData<Exhibit> getOriginal() {
        return original;
    }

    void originalShown() {
        original.setValue(null);
    }

    LiveData<Exhibit> getUpdated() {
        return updated;
    }

    LiveData<Exhibit> getCreated() {
        return created;
    }

    LiveData<String> getError() {
        return error;
    }

    void showError(int message) {
        error.setValue(getApplication().getString(message));
    }

    void loadPeople(String hallId) {
        ServiceLocator.hallRepository().getMembers(hallId, new LiveDataCallback<>(members, error));
        loadSubjects(hallId);
    }

    private void loadSubjects(String hallId) {
        ServiceLocator.hallRepository().getSubjects(hallId, new LiveDataCallback<>(subjects, error));
    }

    /** 추가한 주인공은 바로 골라진 상태가 된다. */
    void addSubject(String hallId, String name, String start, String end) {
        ServiceLocator.hallRepository().addSubject(hallId, name, start, end, null, new ResultCallback<>() {
            @Override
            public void onSuccess(Subject added) {
                ArrayList<String> keys = new ArrayList<>(subjectKeys.getValue());
                keys.add(added.getId());
                subjectKeys.setValue(keys);
                loadSubjects(hallId);
            }

            @Override
            public void onError(Exception e) {
                error.setValue(e.getMessage());
            }
        });
    }

    // ---- 수정 ----

    /** 화면을 다시 만들 때 고치던 값을 덮어쓰지 않도록 한 번만 채운다. */
    void loadOriginal(String exhibitId) {
        if (Boolean.TRUE.equals(filled.getValue())) return;
        ServiceLocator.exhibitRepository().getExhibit(exhibitId, new ResultCallback<>() {
            @Override
            public void onSuccess(Exhibit e) {
                if (Boolean.TRUE.equals(filled.getValue())) return;
                photoPath.setValue(e.isLocked() ? e.getBlurPhotoUrl() : e.getPhotoUrl());
                kind.setValue(e.getKind());
                isPrivate.setValue(e.isPrivateExhibit());
                isCapsule.setValue(e.getOpenDate() != null);
                openDate.setValue(e.getOpenDate());
                recipientId.setValue(e.getRecipientId());
                ArrayList<String> keys = new ArrayList<>();
                for (Exhibit.SubjectRef s : e.getSubjects()) keys.add(s.getId());
                subjectKeys.setValue(keys);
                original.setValue(e);
                filled.setValue(true);
            }

            @Override
            public void onError(Exception e) {
                error.setValue(e.getMessage());
            }
        });
    }

    void update(String exhibitId, String title, String description) {
        if (Boolean.TRUE.equals(saving.getValue()) || !isValid(title)) return;
        error.setValue(null);
        saving.setValue(true);
        ServiceLocator.exhibitRepository().updateExhibit(
                exhibitId, form(title, description), savedTo(updated));
    }

    // ---- 사진 ----

    File newCameraFile() throws IOException {
        File file = Photos.newFile(getApplication());
        state.set(CAMERA_PATH, file.getAbsolutePath());
        return file;
    }

    void onCameraResult(boolean taken) {
        String path = state.remove(CAMERA_PATH);
        if (path == null) return;
        File original = new File(path);
        if (taken) usePhoto(Uri.fromFile(original), original);
        else original.delete();
    }

    void onGalleryResult(Uri uri) {
        usePhoto(uri, null);
    }

    /** @param original 줄인 뒤 지울 촬영 원본. 갤러리 사진이면 null */
    private void usePhoto(Uri source, File original) {
        photoLoading.setValue(true);
        error.setValue(null);
        executor.execute(() -> {
            try {
                photoPath.postValue(Photos.shrink(getApplication(), source).getAbsolutePath());
            } catch (IOException | ExecutionException e) {
                error.postValue(getApplication().getString(R.string.register_photo_failed));
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } finally {
                if (original != null) original.delete();
                photoLoading.postValue(false);
            }
        });
    }

    // ---- 등록 ----

    void save(String hallId, String title, String description) {
        if (Boolean.TRUE.equals(saving.getValue())) return;
        if (photoPath.getValue() == null) {
            showError(R.string.register_need_photo);
            return;
        }
        if (!isValid(title)) return;

        error.setValue(null);
        saving.setValue(true);
        ExhibitForm form = form(title, description);
        File photo = new File(photoPath.getValue());
        executor.execute(() -> {
            try {
                upload(hallId, form, Files.readAllBytes(photo.toPath()));
            } catch (IOException e) {
                saving.postValue(false);
                error.postValue(getApplication().getString(R.string.register_photo_failed));
            }
        });
    }

    private boolean isValid(String title) {
        if (title.isEmpty()) {
            showError(R.string.register_need_title);
            return false;
        }
        if (Boolean.TRUE.equals(isCapsule.getValue()) && openDate.getValue() == null) {
            showError(R.string.register_need_date);
            return false;
        }
        return true;
    }

    private ExhibitForm form(String title, String description) {
        boolean capsule = Boolean.TRUE.equals(isCapsule.getValue());
        boolean onlyMe = Boolean.TRUE.equals(isPrivate.getValue());
        ExhibitForm form = new ExhibitForm();
        form.title = title;
        form.description = description;
        form.kind = kind.getValue();
        form.privateExhibit = onlyMe;
        form.openDate = capsule ? openDate.getValue() : null;
        // 나만보기는 다른 사람이 볼 수 없으므로 받는 사람도 없다
        Person recipient = capsule && !onlyMe ? recipient() : null;
        form.recipientId = recipient == null ? null : recipient.id;
        for (Person p : selectedPeople()) {
            (p.isMember ? form.subjectUserIds : form.subjectIds).add(p.id);
        }
        return form;
    }

    /** 타임캡슐을 받는 구성원. 모두이거나 전시관에서 나간 사람이면 null */
    Person recipient() {
        if (people.getValue() == null) return null;
        for (Person p : people.getValue()) {
            if (p.isMember && p.id.equals(recipientId.getValue())) return p;
        }
        return null;
    }

    private void upload(String hallId, ExhibitForm form, byte[] photo) {
        ServiceLocator.exhibitRepository().createExhibit(hallId, form, photo, savedTo(created));
    }

    private ResultCallback<Exhibit> savedTo(MutableLiveData<Exhibit> target) {
        return new ResultCallback<>() {
            @Override
            public void onSuccess(Exhibit data) {
                target.setValue(data);
            }

            @Override
            public void onError(Exception e) {
                saving.setValue(false);
                error.setValue(e.getMessage());
            }
        };
    }

    List<Person> selectedPeople() {
        List<Person> result = new ArrayList<>();
        if (people.getValue() == null) return result;
        for (Person p : people.getValue()) {
            if (subjectKeys.getValue().contains(p.id)) result.add(p);
        }
        return result;
    }

    @Override
    protected void onCleared() {
        executor.shutdown();
    }
}

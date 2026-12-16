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
 * 전시품 등록에 입력한 값. 카메라를 여는 동안 앱이 종료되어도 이어서 쓸 수 있게
 * 고른 값은 SavedStateHandle 에 둔다.
 */
public class ExhibitRegisterViewModel extends AndroidViewModel {
    private static final String CAMERA_PATH = "cameraPath";

    final MutableLiveData<String> photoPath;
    final MutableLiveData<String> kind;
    final MutableLiveData<Boolean> isPrivate;
    final MutableLiveData<Boolean> isCapsule;
    final MutableLiveData<String> openDate;
    final MutableLiveData<String> recipientId;
    final MutableLiveData<ArrayList<String>> subjectKeys;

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
        boolean capsule = Boolean.TRUE.equals(isCapsule.getValue());
        if (photoPath.getValue() == null) {
            showError(R.string.register_need_photo);
            return;
        }
        if (title.isEmpty()) {
            showError(R.string.register_need_title);
            return;
        }
        if (capsule && openDate.getValue() == null) {
            showError(R.string.register_need_date);
            return;
        }

        error.setValue(null);
        saving.setValue(true);
        boolean onlyMe = Boolean.TRUE.equals(isPrivate.getValue());
        ExhibitForm form = new ExhibitForm();
        form.title = title;
        form.description = description;
        form.kind = kind.getValue();
        form.privateExhibit = onlyMe;
        form.openDate = capsule ? openDate.getValue() : null;
        // 나만보기는 다른 사람이 볼 수 없으므로 받는 사람도 없다
        form.recipientId = capsule && !onlyMe ? recipientId.getValue() : null;
        for (Person p : selectedPeople()) {
            (p.isMember ? form.subjectUserIds : form.subjectIds).add(p.id);
        }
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

    private void upload(String hallId, ExhibitForm form, byte[] photo) {
        ServiceLocator.exhibitRepository().createExhibit(hallId, form, photo, new ResultCallback<>() {
            @Override
            public void onSuccess(Exhibit data) {
                created.setValue(data);
            }

            @Override
            public void onError(Exception e) {
                saving.setValue(false);
                error.setValue(e.getMessage());
            }
        });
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

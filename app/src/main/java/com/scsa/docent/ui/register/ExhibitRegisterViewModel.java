package com.scsa.docent.ui.register;

import android.app.Application;
import android.net.Uri;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.SavedStateHandle;

import com.scsa.docent.R;
import com.scsa.docent.capsule.CapsuleAlarms;
import com.scsa.docent.di.ServiceLocator;
import com.scsa.docent.data.model.Exhibit;
import com.scsa.docent.data.model.ExhibitRequests.ExhibitForm;
import com.scsa.docent.data.model.Member;
import com.scsa.docent.data.repository.ResultCallback;
import com.scsa.docent.ui.common.LiveDataCallback;
import com.scsa.docent.ui.common.Photos;
import com.scsa.docent.util.UiUtil;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.LocalDateTime;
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
    private final MutableLiveData<String> recipientId;
    private final MutableLiveData<ArrayList<String>> subjectUserIds;
    private final MutableLiveData<ArrayList<String>> subjectIds;
    final MutableLiveData<Boolean> isPrivate;
    final MutableLiveData<Boolean> isCapsule;
    final MutableLiveData<String> openDate;
    /** 열리는 시각 HH:mm */
    final MutableLiveData<String> openTime;
    /** 시험용: 저장하고 30초 뒤에 연다. 그때까지의 공개일은 내일로 둔다 */
    final MutableLiveData<Boolean> testOpen;

    /** 수정할 전시품의 원래 값이 채워졌는지 */
    private final MutableLiveData<Boolean> filled;
    private final MutableLiveData<Exhibit> original = new MutableLiveData<>();
    private final MutableLiveData<Exhibit> updated = new MutableLiveData<>();
    private final MutableLiveData<List<Member>> members = new MutableLiveData<>();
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
        isPrivate = state.getLiveData("isPrivate", false);
        isCapsule = state.getLiveData("isCapsule", false);
        openDate = state.getLiveData("openDate", null);
        openTime = state.getLiveData("openTime", null);
        testOpen = state.getLiveData("testOpen", false);
        recipientId = state.getLiveData("recipientId", null);
        subjectUserIds = state.getLiveData("subjectUserIds", new ArrayList<>());
        subjectIds = state.getLiveData("subjectIds", new ArrayList<>());
        filled = state.getLiveData("filled", false);
    }

    LiveData<List<Member>> getMembers() {
        return members;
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

    void pickOpenDate(String date) {
        testOpen.setValue(false);
        openDate.setValue(date);
        if (openTime.getValue() == null) openTime.setValue(defaultTime(date));
    }

    void pickOpenTime(String time) {
        testOpen.setValue(false);
        openTime.setValue(time);
    }

    /** 오늘이면 다음 정시, 다른 날이면 그날 00:00 */
    static String defaultTime(String date) {
        LocalDateTime now = LocalDateTime.now(CapsuleAlarms.ZONE);
        if (!LocalDate.parse(date).equals(now.toLocalDate()) || now.getHour() == 23) return "00:00";
        return LocalTime.of(now.getHour() + 1, 0).toString();
    }

    void pickTestOpen() {
        openDate.setValue(LocalDate.now().plusDays(1).toString());
        openTime.setValue(null);
        testOpen.setValue(true);
    }

    void loadMembers(String hallId) {
        ServiceLocator.hallRepository().getMembers(hallId, new LiveDataCallback<>(members, error));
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
                isPrivate.setValue(e.isPrivateExhibit());
                isCapsule.setValue(e.getOpenDate() != null);
                openDate.setValue(e.getOpenDate());
                openTime.setValue(e.getOpenDate() == null ? null
                        : e.getOpenTime() == null ? "00:00" : e.getOpenTime());
                recipientId.setValue(e.getRecipientId());
                ArrayList<String> userIds = new ArrayList<>();
                ArrayList<String> otherIds = new ArrayList<>();
                for (Exhibit.SubjectRef s : e.getSubjects()) {
                    (Exhibit.SubjectRef.TYPE_USER.equals(s.getType()) ? userIds : otherIds).add(s.getId());
                }
                subjectUserIds.setValue(userIds);
                subjectIds.setValue(otherIds);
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

    private LocalDateTime openAt() {
        String time = openTime.getValue();
        return LocalDate.parse(openDate.getValue()).atTime(time == null ? LocalTime.MIDNIGHT : LocalTime.parse(time));
    }

    /** 이미 열린 타임캡슐을 고칠 때는 열리는 때를 바꾸지 않았으면 지나 있어도 된다 */
    private boolean isOpenAtChanged() {
        Exhibit e = original.getValue();
        if (e == null || e.getOpenDate() == null) return true;
        String time = e.getOpenTime() == null ? "00:00" : e.getOpenTime();
        return !e.getOpenDate().equals(openDate.getValue()) || !time.equals(openTime.getValue());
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
        if (Boolean.TRUE.equals(isCapsule.getValue()) && !Boolean.TRUE.equals(testOpen.getValue())
                && isOpenAtChanged() && !openAt().isAfter(LocalDateTime.now(CapsuleAlarms.ZONE))) {
            showError(R.string.register_need_future);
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
        form.privateExhibit = onlyMe;
        form.openDate = capsule ? openDate.getValue() : null;
        form.openTime = capsule ? openTime.getValue() : null;
        // 나만보기는 다른 사람이 볼 수 없으므로 받는 사람도 없다
        Member recipient = capsule && !onlyMe ? recipient() : null;
        form.recipientId = recipient == null ? null : recipient.getUserId();
        for (String id : subjectUserIds.getValue()) {
            if (member(id) != null) form.subjectUserIds.add(id);   // 전시관에서 나간 사람은 뺀다
        }
        form.subjectIds.addAll(subjectIds.getValue());
        return form;
    }

    /** 타임캡슐을 받는 구성원. 모두이거나 전시관에서 나간 사람이면 null */
    private Member recipient() {
        return member(recipientId.getValue());
    }

    private Member member(String userId) {
        if (members.getValue() == null) return null;
        for (Member m : members.getValue()) {
            if (m.getUserId().equals(userId)) return m;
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
                if (Boolean.TRUE.equals(testOpen.getValue()) && data.isLocked()) {
                    startTestOpen(data, target);
                } else {
                    finish(data, target);
                }
            }

            @Override
            public void onError(Exception e) {
                saving.setValue(false);
                error.setValue(e.getMessage());
            }
        };
    }

    private void startTestOpen(Exhibit capsule, MutableLiveData<Exhibit> target) {
        ServiceLocator.exhibitRepository().testOpenCapsule(capsule.getId(), new ResultCallback<>() {
            @Override
            public void onSuccess(Void done) {
                CapsuleAlarms.scheduleTest(capsule);
                finish(capsule, target);
            }

            /** 전시품은 이미 저장되었으므로 다시 등록하지 않게 다음으로 넘어간다. */
            @Override
            public void onError(Exception e) {
                UiUtil.toast(getApplication(), R.string.register_test_failed);
                finish(capsule, target);
            }
        });
    }

    private static void finish(Exhibit saved, MutableLiveData<Exhibit> target) {
        target.setValue(saved);
        CapsuleAlarms.sync();
    }

    @Override
    protected void onCleared() {
        executor.shutdown();
    }
}

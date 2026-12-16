package com.scsa.docent.data.fake;

import com.scsa.docent.data.model.User;
import com.scsa.docent.data.repository.ResultCallback;
import com.scsa.docent.data.repository.UserRepository;

public class FakeUserRepository implements UserRepository {
    private final FakeStore store;
    private final FakeExecutor executor = new FakeExecutor();

    public FakeUserRepository(FakeStore store) {
        this.store = store;
    }

    @Override
    public void getMe(ResultCallback<User> callback) {
        executor.run(store::getMe, callback);
    }

    @Override
    public void updateProfile(String nickname, String name, ResultCallback<User> callback) {
        executor.run(() -> store.updateProfile(nickname, name), callback);
    }

    @Override
    public void uploadPhoto(byte[] jpeg, ResultCallback<User> callback) {
        executor.run(() -> store.updatePhoto(jpeg), callback);
    }

    @Override
    public void deletePhoto(ResultCallback<User> callback) {
        executor.run(() -> store.updatePhoto(null), callback);
    }
}

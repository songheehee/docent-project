package com.scsa.docent.data.repository.remote;

import com.scsa.docent.data.model.AuthRequests.ProfileRequest;
import com.scsa.docent.data.model.User;
import com.scsa.docent.data.repository.ResultCallback;
import com.scsa.docent.data.repository.UserRepository;
import com.scsa.docent.network.ApiService;

public class RemoteUserRepository implements UserRepository {

    private final ApiService api;

    public RemoteUserRepository(ApiService api) {
        this.api = api;
    }

    @Override
    public void getMe(ResultCallback<User> callback) {
        RemoteCall.enqueue(api.getMe(), callback);
    }

    @Override
    public void updateProfile(String nickname, String name, ResultCallback<User> callback) {
        RemoteCall.enqueue(api.updateProfile(new ProfileRequest(nickname, name)), callback);
    }

    @Override
    public void uploadPhoto(byte[] jpeg, ResultCallback<User> callback) {
        RemoteCall.enqueue(api.uploadProfilePhoto(RemoteCall.jpeg("photo", jpeg)), callback);
    }

    @Override
    public void deletePhoto(ResultCallback<User> callback) {
        RemoteCall.enqueue(api.deleteProfilePhoto(), callback);
    }
}

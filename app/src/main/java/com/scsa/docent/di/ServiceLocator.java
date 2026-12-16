package com.scsa.docent.di;

import com.scsa.docent.data.repository.AuthRepository;
import com.scsa.docent.data.repository.ExhibitRepository;
import com.scsa.docent.data.repository.HallRepository;
import com.scsa.docent.data.repository.MemoryRepository;
import com.scsa.docent.data.repository.UserRepository;
import com.scsa.docent.data.repository.remote.RemoteAuthRepository;
import com.scsa.docent.data.repository.remote.RemoteExhibitRepository;
import com.scsa.docent.data.repository.remote.RemoteHallRepository;
import com.scsa.docent.data.repository.remote.RemoteMemoryRepository;
import com.scsa.docent.data.repository.remote.RemoteUserRepository;
import com.scsa.docent.network.ApiClient;

/**
 * Hilt 없이 Repository 를 하나씩만 만들어 제공한다.
 * ViewModel 은 인터페이스 타입으로만 받으므로, 나중에 구현체를 바꿔도 화면 코드는 그대로다.
 */
public final class ServiceLocator {

    private static AuthRepository authRepository;
    private static UserRepository userRepository;
    private static HallRepository hallRepository;
    private static ExhibitRepository exhibitRepository;
    private static MemoryRepository memoryRepository;

    private ServiceLocator() {
    }

    public static synchronized AuthRepository authRepository() {
        if (authRepository == null) authRepository = new RemoteAuthRepository(ApiClient.getApiService());
        return authRepository;
    }

    public static synchronized UserRepository userRepository() {
        if (userRepository == null) userRepository = new RemoteUserRepository(ApiClient.getApiService());
        return userRepository;
    }

    public static synchronized HallRepository hallRepository() {
        if (hallRepository == null) hallRepository = new RemoteHallRepository(ApiClient.getApiService());
        return hallRepository;
    }

    public static synchronized ExhibitRepository exhibitRepository() {
        if (exhibitRepository == null) exhibitRepository = new RemoteExhibitRepository(ApiClient.getApiService());
        return exhibitRepository;
    }

    public static synchronized MemoryRepository memoryRepository() {
        if (memoryRepository == null) {
            memoryRepository = new RemoteMemoryRepository(ApiClient.getApiService(), ApiClient.getClient());
        }
        return memoryRepository;
    }
}

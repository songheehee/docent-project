package com.scsa.docent.di;

import com.scsa.docent.BuildConfig;
import com.scsa.docent.data.fake.FakeAuthRepository;
import com.scsa.docent.data.fake.FakeExhibitRepository;
import com.scsa.docent.data.fake.FakeHallRepository;
import com.scsa.docent.data.fake.FakeMemoryRepository;
import com.scsa.docent.data.fake.FakeStore;
import com.scsa.docent.data.fake.FakeUserRepository;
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

import java.time.LocalDate;

/**
 * Hilt 없이 Repository 를 하나씩만 만들어 제공한다.
 * ViewModel 은 인터페이스 타입으로만 받으므로, 나중에 구현체를 바꿔도 화면 코드는 그대로다.
 */
public final class ServiceLocator {

    /** 서버 없이 화면을 확인할 때 쓰는 예시 데이터 (app/build.gradle.kts 의 remuse.fake) */
    private static final FakeStore FAKE =
            BuildConfig.USE_FAKE ? new FakeStore(LocalDate.now()) : null;

    private static AuthRepository authRepository;
    private static UserRepository userRepository;
    private static HallRepository hallRepository;
    private static ExhibitRepository exhibitRepository;
    private static MemoryRepository memoryRepository;

    private ServiceLocator() {
    }

    public static synchronized AuthRepository authRepository() {
        if (authRepository == null) {
            authRepository = FAKE != null ? new FakeAuthRepository(FAKE)
                    : new RemoteAuthRepository(ApiClient.getApiService());
        }
        return authRepository;
    }

    public static synchronized UserRepository userRepository() {
        if (userRepository == null) {
            userRepository = FAKE != null ? new FakeUserRepository(FAKE)
                    : new RemoteUserRepository(ApiClient.getApiService());
        }
        return userRepository;
    }

    public static synchronized HallRepository hallRepository() {
        if (hallRepository == null) {
            hallRepository = FAKE != null ? new FakeHallRepository(FAKE)
                    : new RemoteHallRepository(ApiClient.getApiService());
        }
        return hallRepository;
    }

    public static synchronized ExhibitRepository exhibitRepository() {
        if (exhibitRepository == null) {
            exhibitRepository = FAKE != null ? new FakeExhibitRepository(FAKE)
                    : new RemoteExhibitRepository(ApiClient.getApiService());
        }
        return exhibitRepository;
    }

    public static synchronized MemoryRepository memoryRepository() {
        if (memoryRepository == null) {
            memoryRepository = FAKE != null ? new FakeMemoryRepository(FAKE)
                    : new RemoteMemoryRepository(ApiClient.getApiService(), ApiClient.getClient());
        }
        return memoryRepository;
    }
}

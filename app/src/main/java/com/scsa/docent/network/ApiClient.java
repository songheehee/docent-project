package com.scsa.docent.network;

import com.bumptech.glide.load.model.GlideUrl;
import com.bumptech.glide.load.model.LazyHeaders;
import com.scsa.docent.App;
import com.scsa.docent.BuildConfig;

import java.util.concurrent.TimeUnit;

import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.logging.HttpLoggingInterceptor;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

/** Retrofit 싱글턴 클라이언트 (remuse-backend 서버). */
public final class ApiClient {

    // ~/.gradle/gradle.properties 의 remuse.server 로 정한다 (app/build.gradle.kts).
    //   USB 로 연결한 폰: http://localhost:8888 + "adb reverse tcp:8888 tcp:8888"
    //   같은 와이파이의 폰: http://PC의 사설 IP:8888   에뮬레이터: http://10.0.2.2:8888
    public static final String BASE_URL = BuildConfig.SERVER_URL;

    private static OkHttpClient client;
    private static ApiService apiService;

    private ApiClient() { }

    /** 로그인 토큰을 모든 요청에 "Authorization: Bearer 토큰" 으로 붙이는 OkHttp 클라이언트 */
    public static synchronized OkHttpClient getClient() {
        if (client == null) {
            HttpLoggingInterceptor logging = new HttpLoggingInterceptor(); // HTTP 요청/응답 내용을 Logcat에 출력
            logging.setLevel(HttpLoggingInterceptor.Level.BASIC);          // 사진·음성 파일이 많아서 BODY 대신 BASIC

            client = new OkHttpClient.Builder()
                    .addInterceptor(chain -> {
                        Request.Builder builder = chain.request().newBuilder();
                        String token = App.getInstance().getToken();
                        if (token != null) {
                            builder.header("Authorization", "Bearer " + token);
                        }
                        return chain.proceed(builder.build());
                    })
                    .addInterceptor(logging)
                    .connectTimeout(10, TimeUnit.SECONDS)
                    .readTimeout(30, TimeUnit.SECONDS)   // 음성 파일 업로드·다운로드가 있어서 넉넉하게
                    .writeTimeout(30, TimeUnit.SECONDS)
                    .build();
        }
        return client;
    }

    public static synchronized ApiService getApiService() {
        if (apiService == null) {
            Retrofit retrofit = new Retrofit.Builder()
                    .baseUrl(BASE_URL)
                    .client(getClient())
                    .addConverterFactory(GsonConverterFactory.create()) // Spring 서버의 JSON ↔ Java 객체
                    .build();
            apiService = retrofit.create(ApiService.class);
        }
        return apiService;
    }

    /**
     * 서버가 준 사진 주소(예: "/api/exhibits/{id}/photo")를 Glide 로 불러올 때 쓴다.
     * 사진 API 도 구성원 확인을 하므로 토큰 헤더를 붙여야 한다.
     *   Glide.with(view).load(ApiClient.imageUrl(exhibit.getPhotoUrl())).into(imageView);
     */
    public static GlideUrl imageUrl(String path) {
        if (path == null) return null;
        String token = App.getInstance().getToken();
        LazyHeaders.Builder headers = new LazyHeaders.Builder();
        if (token != null) headers.addHeader("Authorization", "Bearer " + token);
        return new GlideUrl(BASE_URL + path, headers.build());
    }
}

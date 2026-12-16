package com.scsa.docent.data.repository.remote;

import androidx.annotation.NonNull;

import com.google.gson.Gson;
import com.scsa.docent.App;
import com.scsa.docent.data.model.ErrorResponse;
import com.scsa.docent.data.repository.ResultCallback;

import java.io.File;

import okhttp3.MediaType;
import okhttp3.MultipartBody;
import okhttp3.RequestBody;
import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * Retrofit 호출 결과를 ResultCallback 으로 넘겨 주는 도우미.
 * (Retrofit 은 Android 에서 onResponse/onFailure 를 메인 스레드로 불러 준다)
 *   실패 응답이면 서버 ErrorResponse 의 message 를 꺼내 Exception 메시지로 넣는다.
 *   401 이면 토큰이 만료된 것이므로 저장된 로그인 정보를 지운다.
 */
final class RemoteCall {

    private static final Gson GSON = new Gson();
    private static final MediaType TEXT = MediaType.parse("text/plain; charset=utf-8");
    private static final MediaType JPEG = MediaType.parse("image/jpeg");
    private static final MediaType AUDIO = MediaType.parse("audio/mp4");

    private RemoteCall() {
    }

    static <T> void enqueue(Call<T> call, ResultCallback<T> callback) {
        call.enqueue(new Callback<T>() {
            @Override
            public void onResponse(@NonNull Call<T> call, @NonNull Response<T> response) {
                if (response.isSuccessful()) {
                    callback.onSuccess(response.body());
                } else {
                    if (response.code() == 401) App.getInstance().expireSession();
                    callback.onError(new ApiException(response.code(), errorMessage(response)));
                }
            }

            @Override
            public void onFailure(@NonNull Call<T> call, @NonNull Throwable t) {
                callback.onError(new ApiException(0, "서버에 연결할 수 없어요. 인터넷 연결을 확인해 주세요."));
            }
        });
    }

    static String errorMessage(Response<?> response) {
        try (ResponseBody body = response.errorBody()) {
            if (body != null) {
                ErrorResponse error = GSON.fromJson(body.charStream(), ErrorResponse.class);
                if (error != null && error.getMessage() != null) return error.getMessage();
            }
        } catch (Exception ignored) {
            // 서버가 JSON 이 아닌 응답을 준 경우
        }
        return "요청을 처리하지 못했어요. (" + response.code() + ")";
    }

    // ── multipart 만들기 (null 이면 null 을 돌려주고, Retrofit 은 null part 를 보내지 않는다) ──

    static RequestBody text(String value) {
        return value == null ? null : RequestBody.create(TEXT, value);
    }

    static MultipartBody.Part jpeg(String partName, byte[] jpeg) {
        if (jpeg == null) return null;
        return MultipartBody.Part.createFormData(partName, partName + ".jpg", RequestBody.create(JPEG, jpeg));
    }

    static MultipartBody.Part audio(String partName, File file) {
        if (file == null) return null;
        return MultipartBody.Part.createFormData(partName, file.getName(), RequestBody.create(AUDIO, file));
    }

    /** 서버가 실패를 알린 경우. code 0 은 네트워크 오류 */
    static class ApiException extends Exception {
        final int code;

        ApiException(int code, String message) {
            super(message);
            this.code = code;
        }
    }
}

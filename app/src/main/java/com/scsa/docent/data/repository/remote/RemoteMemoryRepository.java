package com.scsa.docent.data.repository.remote;

import android.os.Handler;
import android.os.Looper;

import androidx.annotation.NonNull;

import com.scsa.docent.App;
import com.scsa.docent.data.model.ExhibitRequests.Visit;
import com.scsa.docent.data.model.Memory;
import com.scsa.docent.data.repository.MemoryRepository;
import com.scsa.docent.data.repository.ResultCallback;
import com.scsa.docent.network.ApiClient;
import com.scsa.docent.network.ApiService;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.List;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.ResponseBody;

public class RemoteMemoryRepository implements MemoryRepository {

    private final ApiService api;
    private final OkHttpClient client;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    public RemoteMemoryRepository(ApiService api, OkHttpClient client) {
        this.api = api;
        this.client = client;
    }

    @Override
    public void addMemory(String exhibitId, File audioFile, long durationMs, String type, String title,
                          ResultCallback<Memory> callback) {
        RemoteCall.enqueue(api.addMemory(exhibitId,
                RemoteCall.audio("audio", audioFile),
                RemoteCall.text(String.valueOf(durationMs)),
                RemoteCall.text(type),
                RemoteCall.text(title)), callback);
    }

    @Override
    public void addVisitorMemory(String exhibitId, File audioFile, long durationMs, String visitorName,
                                 ResultCallback<Void> callback) {
        RemoteCall.enqueue(api.addVisitorMemory(exhibitId,
                RemoteCall.audio("audio", audioFile),
                RemoteCall.text(String.valueOf(durationMs)),
                RemoteCall.text(visitorName)), callback);
    }

    @Override
    public void getVisit(String exhibitId, ResultCallback<Visit> callback) {
        RemoteCall.enqueue(api.getVisit(exhibitId), callback);
    }

    @Override
    public void getMemories(String exhibitId, ResultCallback<List<Memory>> callback) {
        RemoteCall.enqueue(api.getMemories(exhibitId), callback);
    }

    @Override
    public void getHallMemories(String hallId, ResultCallback<List<Memory>> callback) {
        RemoteCall.enqueue(api.getHallMemories(hallId), callback);
    }

    @Override
    public void getMyMemories(ResultCallback<List<Memory>> callback) {
        RemoteCall.enqueue(api.getMyMemories(), callback);
    }

    /**
     * 음성 파일을 cacheDir/audio/{memoryId}.m4a 로 받는다. 이미 받아 둔 파일이 있으면 그대로 쓴다.
     * 토큰은 ApiClient 의 OkHttp 클라이언트가 붙여 준다.
     */
    @Override
    public void downloadAudio(Memory memory, File cacheDir, ResultCallback<File> callback) {
        File dir = new File(cacheDir, "audio");
        File target = new File(dir, memory.getId() + ".m4a");
        if (target.exists() && target.length() > 0) {
            callback.onSuccess(target);
            return;
        }
        if (memory.getAudioUrl() == null) {
            callback.onError(new RemoteCall.ApiException(403, "이 추억은 아직 들을 수 없어요."));
            return;
        }

        Request request = new Request.Builder().url(ApiClient.BASE_URL + memory.getAudioUrl()).build();
        client.newCall(request).enqueue(new Callback() {   // OkHttp 콜백은 백그라운드 스레드
            @Override
            public void onResponse(@NonNull Call call, @NonNull Response response) {
                try (ResponseBody body = response.body()) {
                    if (!response.isSuccessful() || body == null) {
                        if (response.code() == 401) App.getInstance().expireSession();
                        String message = response.code() == 403
                                ? "이 추억은 들을 수 없어요." : "추억을 불러오지 못했어요. (" + response.code() + ")";
                        postError(callback, new RemoteCall.ApiException(response.code(), message));
                        return;
                    }
                    if (!dir.exists() && !dir.mkdirs()) throw new IOException("캐시 폴더를 만들 수 없어요.");
                    File temp = new File(dir, memory.getId() + ".part");
                    try (InputStream in = body.byteStream(); OutputStream out = new FileOutputStream(temp)) {
                        byte[] buffer = new byte[8192];
                        int read;
                        while ((read = in.read(buffer)) != -1) out.write(buffer, 0, read);
                    }
                    if (!temp.renameTo(target)) throw new IOException("파일을 저장할 수 없어요.");
                    mainHandler.post(() -> callback.onSuccess(target));
                } catch (IOException e) {
                    postError(callback, new RemoteCall.ApiException(0, "추억을 불러오지 못했어요."));
                }
            }

            @Override
            public void onFailure(@NonNull Call call, @NonNull IOException e) {
                postError(callback, new RemoteCall.ApiException(0, "서버에 연결할 수 없어요. 인터넷 연결을 확인해 주세요."));
            }
        });
    }

    @Override
    public void updateTitle(String memoryId, String title, ResultCallback<Memory> callback) {
        RemoteCall.enqueue(api.updateMemoryTitle(memoryId, new Memory.TitleRequest(title)), callback);
    }

    @Override
    public void deleteMemory(String memoryId, ResultCallback<Void> callback) {
        RemoteCall.enqueue(api.deleteMemory(memoryId), callback);
    }

    private void postError(ResultCallback<?> callback, Exception e) {
        mainHandler.post(() -> callback.onError(e));
    }
}

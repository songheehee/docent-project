package com.scsa.docent.ui.exhibit;

import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.provider.MediaStore;

import com.scsa.docent.R;
import com.scsa.docent.network.ApiClient;
import com.scsa.docent.util.UiUtil;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.HashSet;
import java.util.Set;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.Request;
import okhttp3.Response;

final class PhotoDownload {
    private static final Set<String> active = new HashSet<>();

    static void save(Context context, String id, Uri document) {
        Context app = context.getApplicationContext();
        if (!active.add(id)) {
            UiUtil.toast(app, R.string.photo_saving);
            return;
        }
        Request request = new Request.Builder().url(ApiClient.BASE_URL + "/api/exhibits/" + id + "/photo").build();
        ApiClient.getClient().newCall(request).enqueue(new Callback() {
            private void finish(int message) {
                new Handler(Looper.getMainLooper()).post(() -> {
                    active.remove(id);
                    UiUtil.toast(app, message);
                });
            }

            @Override public void onFailure(Call call, IOException e) {
                finish(R.string.photo_save_failed);
            }

            @Override public void onResponse(Call call, Response response) {
                try (Response result = response) {
                    if (!result.isSuccessful() || result.body() == null) throw new IOException();
                    String mime = result.header("Content-Type", "").split(";")[0];
                    if (!mime.equals("image/jpeg") && !mime.equals("image/png")) throw new IOException();
                    write(app.getContentResolver(), document, id, mime, result.body().byteStream());
                    finish(R.string.photo_downloaded);
                } catch (IOException | RuntimeException e) {
                    finish(R.string.photo_save_failed);
                }
            }
        });
    }

    private static void write(ContentResolver resolver, Uri document, String id, String mime,
                              InputStream input) throws IOException {
        Uri target = document;
        ContentValues values = new ContentValues();
        if (Build.VERSION.SDK_INT >= 29 && target == null) {
            values.put(MediaStore.Images.Media.DISPLAY_NAME, "REMUSE_" + id + "_"
                    + System.currentTimeMillis() + (mime.equals("image/png") ? ".png" : ".jpg"));
            values.put(MediaStore.Images.Media.MIME_TYPE, mime);
            values.put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/REMUSE");
            values.put(MediaStore.Images.Media.IS_PENDING, 1);
            target = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values);
        }
        if (target == null) throw new IOException();
        try {
            try (OutputStream out = resolver.openOutputStream(target)) {
                if (out == null) throw new IOException();
                byte[] buffer = new byte[16384];
                int count;
                long total = 0;
                while ((count = input.read(buffer)) != -1) {
                    out.write(buffer, 0, count);
                    total += count;
                }
                if (total == 0) throw new IOException();
            }
            if (Build.VERSION.SDK_INT >= 29 && document == null) {
                values.clear();
                values.put(MediaStore.Images.Media.IS_PENDING, 0);
                if (resolver.update(target, values, null, null) != 1) throw new IOException();
            }
        } catch (IOException | RuntimeException e) {
            if (document == null) resolver.delete(target, null, null);
            throw e;
        }
    }
}

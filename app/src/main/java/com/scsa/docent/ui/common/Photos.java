package com.scsa.docent.ui.common;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.net.Uri;
import android.widget.ImageView;

import androidx.annotation.DrawableRes;
import androidx.core.content.ContextCompat;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.DecodeFormat;
import com.bumptech.glide.request.FutureTarget;
import com.scsa.docent.R;
import com.scsa.docent.network.ApiClient;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.util.UUID;
import java.util.concurrent.ExecutionException;

/** 사진 보여주기와 업로드용 줄이기. 서버 사진에는 로그인 토큰을 붙인다. */
public final class Photos {
    private static final int MAX_SIZE = 2048;
    private static final int JPEG_QUALITY = 88;

    private Photos() {
    }

    /** url 이 없으면 placeholder 아이콘을 보여준다. */
    public static void show(ImageView view, String url, @DrawableRes int placeholder) {
        if (url == null) {
            Glide.with(view).clear(view);
            view.setScaleType(ImageView.ScaleType.CENTER);
            view.setImageTintList(ColorStateList.valueOf(
                    ContextCompat.getColor(view.getContext(), R.color.hwangto)));
            view.setImageResource(placeholder);
        } else {
            view.setImageTintList(null);
            view.setScaleType(ImageView.ScaleType.CENTER_CROP);
            Glide.with(view).load(source(url)).into(view);
        }
    }

    /** Glide 에 넘길 주소. 서버 사진에는 토큰을 붙이고, 폰에 있는 사진은 그대로 쓴다. */
    public static Object source(String url) {
        return url.startsWith("/api/") ? ApiClient.imageUrl(url) : url;
    }

    /** 촬영과 업로드에 쓸 새 파일. file_paths.xml 의 photos 폴더와 같아야 한다. */
    public static File newFile(Context context) throws IOException {
        File dir = new File(context.getCacheDir(), "photos");
        if (!dir.isDirectory() && !dir.mkdirs()) throw new IOException("Cannot create " + dir);
        return new File(dir, UUID.randomUUID() + ".jpg");
    }

    /** 긴 쪽을 2048px 이하로 줄이고 회전을 바로잡은 JPEG 로 저장한다. 백그라운드에서 호출해야 한다. */
    public static File shrink(Context context, Uri source)
            throws IOException, ExecutionException, InterruptedException {
        FutureTarget<Bitmap> target = Glide.with(context).asBitmap().load(source)
                .format(DecodeFormat.PREFER_ARGB_8888)
                .override(MAX_SIZE).centerInside()
                .skipMemoryCache(true)
                .submit();
        try {
            Bitmap bitmap = target.get();
            File file = newFile(context);
            try (OutputStream out = new FileOutputStream(file)) {
                if (!bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)) {
                    throw new IOException("Cannot write " + file);
                }
            }
            return file;
        } finally {
            Glide.with(context).clear(target);
        }
    }
}

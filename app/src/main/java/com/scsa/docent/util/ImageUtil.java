package com.scsa.docent.util;

import android.content.Context;
import android.graphics.Bitmap;
import android.net.Uri;
import android.widget.ImageView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.bumptech.glide.load.resource.bitmap.DownsampleStrategy;
import com.scsa.docent.R;
import com.scsa.docent.network.ApiClient;

import java.io.ByteArrayOutputStream;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** 사진 불러오기(Glide)와 업로드용 JPEG 만들기 */
public final class ImageUtil {

    /** 프로필 사진 업로드 크기 (긴 쪽) */
    public static final int PROFILE_MAX_SIDE = 1024;
    /** 전시품·대표 사진 업로드 크기 (긴 쪽) */
    public static final int PHOTO_MAX_SIDE = 2048;

    /** 사진 변환처럼 오래 걸리는 일을 메인 스레드 밖에서 처리 */
    public static final ExecutorService IO = Executors.newSingleThreadExecutor();

    private ImageUtil() {
    }

    /** 원형 프로필 사진. 사진이 없으면 사진 자리 원만 보인다 */
    public static void loadAvatar(ImageView view, String photoUrl) {
        if (photoUrl == null) {
            Glide.with(view).clear(view);
            view.setImageResource(R.drawable.bg_avatar);
            return;
        }
        Glide.with(view)
                .load(ApiClient.imageUrl(photoUrl))
                .circleCrop()
                .placeholder(R.drawable.bg_avatar)
                .error(R.drawable.bg_avatar)
                .into(view);
    }

    /**
     * 갤러리에서 고른 사진을 업로드용 JPEG 로 바꾼다 (메인 스레드에서 부르면 안 됨).
     * Glide 가 사진 방향(EXIF)을 바로잡고 긴 쪽을 maxSide 이하로 줄여 준다 (작은 사진은 키우지 않음).
     */
    public static byte[] toJpeg(Context context, Uri uri, int maxSide) throws Exception {
        Bitmap bitmap = Glide.with(context.getApplicationContext())
                .asBitmap()
                .load(uri)
                .downsample(DownsampleStrategy.CENTER_INSIDE)
                .diskCacheStrategy(DiskCacheStrategy.NONE)
                .skipMemoryCache(true)
                .submit(maxSide, maxSide)
                .get();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        bitmap.compress(Bitmap.CompressFormat.JPEG, 85, out);
        return out.toByteArray();
    }
}

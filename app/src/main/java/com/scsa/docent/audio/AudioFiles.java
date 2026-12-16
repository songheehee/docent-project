package com.scsa.docent.audio;

import android.content.Context;
import android.media.MediaMetadataRetriever;
import android.net.Uri;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.util.UUID;

/** 등록하기 전까지 앱 캐시에만 두는 오디오 파일. */
public final class AudioFiles {
    private AudioFiles() {
    }

    static File newFile(Context context) throws IOException {
        File dir = new File(context.getCacheDir(), "recordings");
        if (!dir.isDirectory() && !dir.mkdirs()) throw new IOException("Cannot create " + dir);
        return new File(dir, UUID.randomUUID() + ".m4a");
    }

    /** 고른 파일을 앱 캐시로 복사한다. 소리가 없는 파일이면 실패한다. 백그라운드에서 호출해야 한다. */
    public static Recording importFrom(Context context, Uri source) throws IOException {
        File file = newFile(context);
        try {
            try (InputStream in = context.getContentResolver().openInputStream(source)) {
                if (in == null) throw new FileNotFoundException(source.toString());
                Files.copy(in, file.toPath());
            }
            return new Recording(file, durationOf(file), true);
        } catch (IOException | RuntimeException e) {
            file.delete();
            throw new IOException("Cannot import " + source, e);
        }
    }

    private static long durationOf(File file) throws IOException {
        MediaMetadataRetriever retriever = new MediaMetadataRetriever();
        try {
            retriever.setDataSource(file.getAbsolutePath());
            String hasAudio = retriever.extractMetadata(
                    MediaMetadataRetriever.METADATA_KEY_HAS_AUDIO);
            String duration = retriever.extractMetadata(
                    MediaMetadataRetriever.METADATA_KEY_DURATION);
            if (hasAudio == null || duration == null) throw new IOException("No audio in " + file);
            return Long.parseLong(duration);
        } finally {
            retriever.release();
        }
    }
}

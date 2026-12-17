package com.scsa.docent.audio;

import android.content.Context;

import java.io.File;
import java.io.IOException;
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
}

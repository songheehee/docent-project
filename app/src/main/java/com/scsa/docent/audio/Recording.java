package com.scsa.docent.audio;

import java.io.File;

/** 등록하기 전의 추억 오디오. */
public final class Recording {
    public final File file;
    public final long durationMs;

    public Recording(File file, long durationMs) {
        this.file = file;
        this.durationMs = durationMs;
    }
}

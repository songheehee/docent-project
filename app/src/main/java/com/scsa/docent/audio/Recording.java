package com.scsa.docent.audio;

import java.io.File;

/** 등록하기 전의 추억 오디오. 직접 녹음했거나 폰에 있던 파일을 가져온 것. */
public final class Recording {
    public final File file;
    public final long durationMs;
    public final boolean imported;

    public Recording(File file, long durationMs, boolean imported) {
        this.file = file;
        this.durationMs = durationMs;
        this.imported = imported;
    }
}

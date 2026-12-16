package com.scsa.docent.data.fake;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;

/** 예시 추억을 재생해 볼 수 있도록 길이에 맞는 잔잔한 멜로디 WAV 를 만든다. 서버와 연결하면 필요 없다. */
final class SampleAudio {
    private static final int RATE = 8000;
    private static final int HEADER = 44;
    private static final double[] SCALE = {261.6, 293.7, 329.6, 392.0, 440.0, 523.3};
    private static final int[] TUNE = {0, 2, 3, 4, 3, 2, 1, 2, 0, 3, 5, 4, 3, 1, 2, 0};

    private SampleAudio() {
    }

    /** @param name 추억마다 다른 높낮이로 들리게 하는 값이자 파일 이름 */
    static File create(String name, long durationMs) throws IOException {
        // 안드로이드에서는 앱 캐시 폴더를 가리킨다
        File file = new File(System.getProperty("java.io.tmpdir"), "sample-" + name + ".wav");
        int samples = (int) (durationMs * RATE / 1000);
        if (file.length() == HEADER + samples) return file;
        try (FileOutputStream out = new FileOutputStream(file)) {
            out.write(wav(samples, 0.75 + Math.floorMod(name.hashCode(), 5) * 0.12));
        }
        return file;
    }

    /** 8kHz, 8비트, 모노 */
    static byte[] wav(int samples, double pitch) {
        ByteBuffer b = ByteBuffer.allocate(HEADER + samples).order(ByteOrder.LITTLE_ENDIAN);
        b.put(ascii("RIFF")).putInt(HEADER - 8 + samples).put(ascii("WAVEfmt ")).putInt(16)
                .putShort((short) 1).putShort((short) 1).putInt(RATE).putInt(RATE)
                .putShort((short) 1).putShort((short) 8).put(ascii("data")).putInt(samples);
        int noteLength = RATE / 2;
        for (int i = 0; i < samples; i++) {
            double frequency = SCALE[TUNE[i / noteLength % TUNE.length]] * pitch;
            double t = (i % noteLength) / (double) RATE;
            double volume = Math.min(1, t * 100) * Math.exp(-4 * t);
            b.put((byte) (128 + 60 * volume * Math.sin(2 * Math.PI * frequency * t)));
        }
        return b.array();
    }

    private static byte[] ascii(String text) {
        return text.getBytes(StandardCharsets.US_ASCII);
    }
}

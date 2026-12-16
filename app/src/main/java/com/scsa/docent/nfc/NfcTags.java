package com.scsa.docent.nfc;

import android.content.Intent;
import android.nfc.FormatException;
import android.nfc.NdefMessage;
import android.nfc.NdefRecord;
import android.nfc.NfcAdapter;
import android.nfc.Tag;
import android.nfc.tech.Ndef;
import android.nfc.tech.NdefFormatable;
import android.os.Parcelable;

import androidx.core.content.IntentCompat;

import com.scsa.docent.BuildConfig;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

/** 태그 읽기와 쓰기. 태그와 통신하는 메서드는 메인 스레드에서 부르면 안 된다. */
public final class NfcTags {

    public enum WriteResult {
        DONE,
        /** 다른 전시품이 이미 연결되어 있어 쓰지 않았다 */
        LINKED_TO_OTHER,
        READ_ONLY,
        TOO_SMALL,
        UNSUPPORTED,
        LOST
    }

    private NfcTags() {
    }

    // ---- 읽기 ----

    /** 포그라운드에서 읽은 태그의 전시품 ID. 리뮤즈 태그가 아니면 null */
    public static String readExhibitId(Tag tag) {
        Ndef ndef = Ndef.get(tag);
        return ndef == null ? null : exhibitId(ndef.getCachedNdefMessage());
    }

    /** 태그 때문에 앱이 열렸을 때의 전시품 ID. 다른 이유로 열렸으면 null */
    public static String readExhibitId(Intent intent) {
        if (intent == null || !NfcAdapter.ACTION_NDEF_DISCOVERED.equals(intent.getAction())) {
            return null;
        }
        // 최근 앱 목록에서 다시 열면 예전 태그 인텐트가 그대로 온다
        if ((intent.getFlags() & Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY) != 0) return null;
        Parcelable[] messages = IntentCompat.getParcelableArrayExtra(
                intent, NfcAdapter.EXTRA_NDEF_MESSAGES, NdefMessage.class);
        if (messages == null || messages.length == 0) return null;
        return exhibitId((NdefMessage) messages[0]);
    }

    private static String exhibitId(NdefMessage message) {
        return message == null ? null : TagText.exhibitId(text(message.getRecords()[0]));
    }

    private static String text(NdefRecord record) {
        byte[] payload = record.getPayload();
        if (record.getTnf() != NdefRecord.TNF_WELL_KNOWN
                || !Arrays.equals(record.getType(), NdefRecord.RTD_TEXT)
                || payload.length == 0) {
            return null;
        }
        // 첫 바이트의 아래 6비트가 언어 코드 길이
        int start = 1 + (payload[0] & 0x3F);
        if (start > payload.length) return null;
        return new String(payload, start, payload.length - start, StandardCharsets.UTF_8);
    }

    // ---- 쓰기 ----

    /** @param overwrite 다른 전시품이 연결된 태그도 바꿔 쓸지 */
    public static WriteResult write(Tag tag, String hallId, String exhibitId, boolean overwrite) {
        String current = readExhibitId(tag);
        if (current != null && !current.equals(exhibitId) && !overwrite) {
            return WriteResult.LINKED_TO_OTHER;
        }
        NdefMessage message = message(hallId, exhibitId);
        try {
            Ndef ndef = Ndef.get(tag);
            if (ndef != null) return writeNdef(ndef, message);
            NdefFormatable blank = NdefFormatable.get(tag);
            if (blank != null) return format(blank, message);
            return WriteResult.UNSUPPORTED;
        } catch (FormatException e) {
            return WriteResult.UNSUPPORTED;
        } catch (IOException | SecurityException e) {
            // 쓰는 도중 떨어지면 TagLostException(IOException), 다른 태그로 바뀌면 SecurityException
            return WriteResult.LOST;
        }
    }

    static NdefMessage message(String hallId, String exhibitId) {
        return new NdefMessage(
                NdefRecord.createTextRecord("ko", TagText.of(hallId, exhibitId)),
                // 앱이 없으면 스토어로, 있으면 다른 앱 대신 리뮤즈로 연다
                NdefRecord.createApplicationRecord(BuildConfig.APPLICATION_ID));
    }

    private static WriteResult writeNdef(Ndef ndef, NdefMessage message)
            throws IOException, FormatException {
        try (ndef) {
            ndef.connect();
            if (!ndef.isWritable()) return WriteResult.READ_ONLY;
            if (ndef.getMaxSize() < message.getByteArrayLength()) return WriteResult.TOO_SMALL;
            ndef.writeNdefMessage(message);
            return WriteResult.DONE;
        }
    }

    private static WriteResult format(NdefFormatable blank, NdefMessage message)
            throws IOException, FormatException {
        try (blank) {
            blank.connect();
            blank.format(message);
            return WriteResult.DONE;
        }
    }
}

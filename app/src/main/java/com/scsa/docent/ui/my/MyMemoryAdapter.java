package com.scsa.docent.ui.my;

import android.annotation.SuppressLint;
import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.scsa.docent.R;
import com.scsa.docent.audio.Playback;
import com.scsa.docent.data.model.Memory;
import com.scsa.docent.databinding.ItemMyMemoryBinding;
import com.scsa.docent.ui.common.Formats;

import java.util.Collections;
import java.util.List;

/** 내가 녹음한 추억 목록. 최신순으로 받은 그대로 보여준다. */
class MyMemoryAdapter extends RecyclerView.Adapter<MyMemoryAdapter.Holder> {

    interface Listener {
        void onPlay(Memory memory);

        void onMore(View anchor, Memory memory);
    }

    private final Listener listener;
    private List<Memory> memories = Collections.emptyList();
    private Playback.State now;

    MyMemoryAdapter(Listener listener) {
        this.listener = listener;
    }

    @SuppressLint("NotifyDataSetChanged")
    void submit(List<Memory> newMemories) {
        memories = newMemories;
        notifyDataSetChanged();
    }

    /** 듣고 있는 추억은 멈춤 모양으로 보여준다. */
    @SuppressLint("NotifyDataSetChanged")
    void setNowPlaying(Playback.State state) {
        now = state;
        notifyDataSetChanged();
    }

    static String titleOf(Context context, Memory m) {
        return m.getTitle() == null || m.getTitle().isEmpty()
                ? context.getString(R.string.memory_untitled) : m.getTitle();
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Holder(ItemMyMemoryBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        Memory m = memories.get(position);
        ItemMyMemoryBinding b = holder.binding;
        Context context = b.getRoot().getContext();
        String title = titleOf(context, m);
        // 잠긴 타임캡슐에 남긴 추억은 나도 아직 들을 수 없다
        b.playIcon.setImageResource(m.getAudioUrl() == null ? R.drawable.ic_lock
                : now != null && now.isPlaying(m) ? R.drawable.ic_pause : R.drawable.ic_play);
        boolean playing = now != null && now.isPlaying(m);
        b.titleText.setTextColor(context.getColor(playing ? R.color.daechu : R.color.ink));
        b.playIcon.setBackgroundTintList(android.content.res.ColorStateList.valueOf(
                context.getColor(playing ? R.color.ssuk_text : R.color.button_walnut)));
        b.titleText.setText(title);
        b.infoText.setText(context.getString(R.string.my_memory_info, m.getExhibitTitle(),
                Formats.date(m.getCreatedAt())));
        b.durationText.setText(Formats.duration(m.getDurationMs()));
        b.getRoot().setOnClickListener(v -> listener.onPlay(m));
        b.moreButton.setContentDescription(context.getString(R.string.my_memory_more, title));
        b.moreButton.setOnClickListener(v -> listener.onMore(b.getRoot(), m));
    }

    @Override
    public int getItemCount() {
        return memories.size();
    }

    static class Holder extends RecyclerView.ViewHolder {
        final ItemMyMemoryBinding binding;

        Holder(ItemMyMemoryBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}

package com.scsa.docent.ui.exhibit;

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
import com.scsa.docent.databinding.ItemMemoryBinding;
import com.scsa.docent.ui.common.Formats;

import java.util.Collections;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/** 전시품에 남겨진 추억 목록. */
class MemoryAdapter extends RecyclerView.Adapter<MemoryAdapter.Holder> {
    private final Consumer<Memory> onClick;
    private List<Memory> memories = Collections.emptyList();
    private Playback.State now;

    private final BiConsumer<View, Memory> onManage;
    private boolean curator;
    /** 사용 가이드의 예시 추억은 고치거나 지울 수 없다 */
    private boolean editable = true;

    @SuppressLint("NotifyDataSetChanged")
    void setEditable(boolean enabled) {
        if (editable == enabled) return;
        editable = enabled;
        notifyDataSetChanged();
    }

    MemoryAdapter(Consumer<Memory> onClick, BiConsumer<View, Memory> onManage) {
        this.onClick = onClick;
        this.onManage = onManage;
    }

    @SuppressLint("NotifyDataSetChanged")
    void setCurator(boolean enabled) {
        if (curator == enabled) return;
        curator = enabled;
        notifyDataSetChanged();
    }

    @SuppressLint("NotifyDataSetChanged")
    void submit(List<Memory> newMemories) {
        memories = newMemories;
        notifyDataSetChanged();
    }

    List<Memory> getMemories() {
        return memories;
    }

    /** 듣고 있는 추억은 멈춤 모양으로 보여준다. */
    @SuppressLint("NotifyDataSetChanged")
    void setNowPlaying(Playback.State state) {
        now = state;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Holder(ItemMemoryBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        Memory m = memories.get(position);
        ItemMemoryBinding b = holder.binding;
        Context context = b.getRoot().getContext();
        String title = m.getTitle() == null || m.getTitle().isEmpty()
                ? context.getString(R.string.memory_untitled) : m.getTitle();
        b.nameText.setText(Formats.nickname(context, m.getAuthorNickname(), m.isMine()));
        b.visitorTag.setVisibility(m.isVisitor() ? View.VISIBLE : View.GONE);
        b.infoText.setText(context.getString(
                R.string.memory_info, title, Formats.shortDate(m.getCreatedAt())));
        b.durationText.setText(Formats.duration(m.getDurationMs()));
        boolean playing = now != null && now.isPlaying(m);
        b.getRoot().setBackgroundResource(playing ? R.drawable.bg_playing : R.drawable.bg_night_item);
        b.durationText.setTextColor(context.getColor(playing ? R.color.gold : R.color.night_sub));
        b.playIcon.setImageResource(playing
                ? R.drawable.ic_pause_small : R.drawable.ic_play_small);
        b.getRoot().setContentDescription(
                (playing ? context.getString(R.string.mini_pause) + ", " + m.getAuthorNickname()
                        : context.getString(R.string.memory_play, m.getAuthorNickname())) + ", " + title);
        b.getRoot().setOnClickListener(v -> onClick.accept(m));
        // 내 추억은 제목 수정·삭제, 큐레이터는 누구의 추억이든 삭제
        boolean manageable = editable && (m.isMine() || curator);
        b.manageButton.setVisibility(manageable ? View.VISIBLE : View.GONE);
        b.manageButton.setContentDescription(m.isMine()
                ? context.getString(R.string.my_memory_more, title)
                : context.getString(R.string.settings_visitor_delete, m.getAuthorNickname()));
        b.manageButton.setOnClickListener(v -> onManage.accept(v, m));
    }

    @Override
    public int getItemCount() {
        return memories.size();
    }

    static class Holder extends RecyclerView.ViewHolder {
        final ItemMemoryBinding binding;

        Holder(ItemMemoryBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}

package com.scsa.docent.ui.hall;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;
import androidx.viewbinding.ViewBinding;

import com.scsa.docent.R;
import com.scsa.docent.audio.Playback;
import com.scsa.docent.data.model.Memory;
import com.scsa.docent.data.model.User;
import com.scsa.docent.databinding.ItemVoiceBinding;
import com.scsa.docent.databinding.ItemVoiceMemoryBinding;
import com.scsa.docent.ui.common.Formats;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;

/** 목소리 탭. 사람을 누르면 그 사람이 남긴 추억이 아래로 펼쳐진다. */
class VoiceAdapter extends RecyclerView.Adapter<VoiceAdapter.Holder> {
    private static final int TYPE_PERSON = 0;
    private static final int TYPE_MEMORY = 1;

    private final Consumer<VoiceGroup> onPersonClick;
    private final Consumer<Memory> onMemoryClick;
    private List<VoiceRows.Row> rows = Collections.emptyList();
    private User me;
    private Playback.State now;

    VoiceAdapter(Consumer<VoiceGroup> onPersonClick, Consumer<Memory> onMemoryClick) {
        this.onPersonClick = onPersonClick;
        this.onMemoryClick = onMemoryClick;
    }

    @SuppressLint("NotifyDataSetChanged")
    void submit(List<VoiceRows.Row> newRows, User newMe) {
        rows = newRows;
        me = newMe;
        notifyDataSetChanged();
    }

    /** 펼쳐 놓은 추억들. 하나를 누르면 이 순서대로 이어 듣는다. */
    List<Memory> shownMemories() {
        List<Memory> list = new ArrayList<>();
        for (VoiceRows.Row row : rows) if (row.memory != null) list.add(row.memory);
        return list;
    }

    @SuppressLint("NotifyDataSetChanged")
    void setNowPlaying(Playback.State state) {
        now = state;
        notifyDataSetChanged();
    }

    @Override
    public int getItemViewType(int position) {
        return rows.get(position).memory == null ? TYPE_PERSON : TYPE_MEMORY;
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inflater = LayoutInflater.from(parent.getContext());
        return new Holder(viewType == TYPE_PERSON
                ? ItemVoiceBinding.inflate(inflater, parent, false)
                : ItemVoiceMemoryBinding.inflate(inflater, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        VoiceRows.Row row = rows.get(position);
        if (row.memory == null) bindPerson((ItemVoiceBinding) holder.binding, row);
        else bindMemory((ItemVoiceMemoryBinding) holder.binding, row.memory);
    }

    private void bindPerson(ItemVoiceBinding b, VoiceRows.Row row) {
        Context context = b.getRoot().getContext();
        VoiceGroup group = row.group;
        boolean visitor = group.userId == null;

        b.visitorHeader.setVisibility(visitor ? View.VISIBLE : View.GONE);
        b.card.setBackgroundResource(visitor ? R.drawable.bg_item_visitor : R.drawable.bg_item);
        b.waveIcon.setVisibility(visitor ? View.VISIBLE : View.GONE);
        b.initialText.setVisibility(visitor ? View.GONE : View.VISIBLE);
        int avatar = visitor ? R.color.hanji_light : row.isMe ? R.color.ssuk_bg : R.color.photo;
        b.avatar.setBackgroundTintList(
                ColorStateList.valueOf(ContextCompat.getColor(context, avatar)));
        b.initialText.setTextColor(ContextCompat.getColor(context,
                row.isMe ? R.color.ssuk_text : R.color.avatar_text));

        if (visitor) {
            b.nameText.setText(context.getString(
                    R.string.voice_visitor_count, group.memories.size()));
            b.countText.setText(visitorSummary(context, group));
        } else {
            b.initialText.setText(Formats.initial(row.isMe ? Formats.displayName(me) : group.name));
            b.nameText.setText(Formats.nickname(context, group.name, row.isMe));
            b.countText.setText(context.getString(
                    R.string.voice_counts, group.memories.size(), group.exhibitCount()));
        }
        b.arrowIcon.setRotation(row.expanded ? 90 : 0);
        b.card.setOnClickListener(v -> onPersonClick.accept(group));
    }

    private void bindMemory(ItemVoiceMemoryBinding b, Memory m) {
        Context context = b.getRoot().getContext();
        b.titleText.setText(m.getTitle() == null || m.getTitle().isEmpty()
                ? context.getString(R.string.memory_untitled) : m.getTitle());
        String exhibit = m.getExhibitTitle();
        b.exhibitText.setText(m.isVisitor() ? m.getAuthorNickname() + " · " + exhibit : exhibit);
        b.durationText.setText(Formats.duration(m.getDurationMs()));
        b.playIcon.setImageResource(now != null && now.isPlaying(m)
                ? R.drawable.ic_pause : R.drawable.ic_play);
        b.getRoot().setOnClickListener(v -> onMemoryClick.accept(m));
    }

    private static String visitorSummary(Context context, VoiceGroup group) {
        List<String> names = VoiceRows.visitorNames(group);
        if (names.size() <= 2) return String.join(", ", names);
        return context.getString(R.string.voice_visitor_more,
                String.join(", ", names.subList(0, 2)), names.size() - 2);
    }

    @Override
    public int getItemCount() {
        return rows.size();
    }

    static class Holder extends RecyclerView.ViewHolder {
        final ViewBinding binding;

        Holder(ViewBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}

package com.scsa.docent.ui.exhibit;

import android.annotation.SuppressLint;
import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.scsa.docent.R;
import com.scsa.docent.data.model.Memory;
import com.scsa.docent.databinding.ItemMemoryBinding;
import com.scsa.docent.ui.common.Formats;

import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;

/** 전시품에 남겨진 추억 목록. */
class MemoryAdapter extends RecyclerView.Adapter<MemoryAdapter.Holder> {
    private final Consumer<Memory> onClick;
    private List<Memory> memories = Collections.emptyList();

    MemoryAdapter(Consumer<Memory> onClick) {
        this.onClick = onClick;
    }

    @SuppressLint("NotifyDataSetChanged")
    void submit(List<Memory> newMemories) {
        memories = newMemories;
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
                R.string.memory_info, title, Formats.monthDay(m.getCreatedAt())));
        b.durationText.setText(Formats.duration(m.getDurationMs()));
        b.getRoot().setContentDescription(
                context.getString(R.string.memory_play, m.getAuthorNickname()) + ", " + title);
        b.getRoot().setOnClickListener(v -> onClick.accept(m));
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

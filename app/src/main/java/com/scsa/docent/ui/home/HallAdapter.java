package com.scsa.docent.ui.home;

import android.annotation.SuppressLint;
import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.scsa.docent.R;
import com.scsa.docent.data.model.Hall;
import com.scsa.docent.databinding.ItemHallBinding;
import com.scsa.docent.ui.common.Photos;

import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;

/** 전시관 카드 목록. 첫 번째 전시관만 대표 사진을 크게 보여준다. */
public class HallAdapter extends RecyclerView.Adapter<HallAdapter.Holder> {
    private final Consumer<Hall> onClick;
    private List<Hall> halls = Collections.emptyList();

    public HallAdapter(Consumer<Hall> onClick) {
        this.onClick = onClick;
    }

    @SuppressLint("NotifyDataSetChanged") // 전시관은 몇 개 되지 않아 통째로 다시 그린다
    public void submit(List<Hall> newHalls) {
        halls = newHalls;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Holder(ItemHallBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        Hall hall = halls.get(position);
        ItemHallBinding b = holder.binding;
        b.coverImage.setVisibility(position == 0 ? View.VISIBLE : View.GONE);
        Photos.show(b.coverImage, hall.getCoverUrl(), R.drawable.ic_picture);
        b.nameText.setText(hall.getName());
        Context context = b.getRoot().getContext();
        b.countText.setText(context.getString(
                R.string.home_hall_counts, hall.getExhibitCount(), hall.getMemberCount()));
        b.getRoot().setOnClickListener(v -> onClick.accept(hall));
    }

    @Override
    public int getItemCount() {
        return halls.size();
    }

    public static class Holder extends RecyclerView.ViewHolder {
        final ItemHallBinding binding;

        Holder(ItemHallBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}

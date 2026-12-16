package com.scsa.docent.ui.hall;

import android.annotation.SuppressLint;
import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.scsa.docent.R;
import com.scsa.docent.data.model.Exhibit;
import com.scsa.docent.databinding.ItemExhibitBinding;
import com.scsa.docent.ui.common.Formats;
import com.scsa.docent.ui.common.Photos;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/** 전시품의 2열 사진 그리드. 전시관의 전시품 탭과 갤러리 탭에서 쓴다. 잠긴 타임캡슐은 점선 타일로 보여준다. */
public class ExhibitAdapter extends RecyclerView.Adapter<ExhibitAdapter.Holder> {
    private final Consumer<Exhibit> onClick;
    private final Consumer<Exhibit> onLongClick;
    private List<Exhibit> exhibits = Collections.emptyList();
    private Map<String, String> hallNames;

    public ExhibitAdapter(Consumer<Exhibit> onClick, Consumer<Exhibit> onLongClick) {
        this.onClick = onClick;
        this.onLongClick = onLongClick;
    }

    void submit(List<Exhibit> newExhibits) {
        submit(newExhibits, null);
    }

    /** @param newHallNames 여러 전시관을 모아 볼 때 전시품 아래에 보여줄 전시관 이름 (hallId → 이름) */
    @SuppressLint("NotifyDataSetChanged")
    public void submit(List<Exhibit> newExhibits, Map<String, String> newHallNames) {
        exhibits = newExhibits;
        hallNames = newHallNames;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Holder(ItemExhibitBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        Exhibit e = exhibits.get(position);
        ItemExhibitBinding b = holder.binding;
        Context context = b.getRoot().getContext();

        // 타일 크기가 사진의 비율을 따르므로 잠겨 있어도 GONE 으로 두지 않는다
        boolean blurred = e.isLocked() && hallNames != null && e.getBlurPhotoUrl() != null;
        b.photoImage.setVisibility(e.isLocked() && !blurred ? View.INVISIBLE : View.VISIBLE);
        b.capsuleTile.setBackgroundResource(
                blurred ? R.drawable.bg_capsule_blur : R.drawable.bg_capsule_tile);
        b.capsuleTile.setVisibility(e.isLocked() ? View.VISIBLE : View.GONE);
        b.privateTag.setVisibility(e.isPrivateExhibit() ? View.VISIBLE : View.GONE);
        Photos.show(b.photoImage, blurred ? e.getBlurPhotoUrl() : e.getPhotoUrl(), R.drawable.ic_picture_small);
        b.titleText.setText(e.getTitle());
        if (e.isLocked()) {
            b.daysLeftText.setText(context.getString(R.string.hall_days_left, e.getDaysLeft()));
            b.infoText.setText(context.getString(
                    R.string.hall_capsule_info, e.getOpenDate().substring(0, 4)));
        } else {
            b.infoText.setText(context.getString(
                    R.string.hall_exhibit_info, e.getMemoryCount(), Formats.date(e.getCreatedAt())));
        }
        if (hallNames != null) b.infoText.setText(hallNames.get(e.getHallId()));
        b.getRoot().setOnClickListener(v -> onClick.accept(e));
        b.getRoot().setOnLongClickListener(v -> {
            onLongClick.accept(e);
            return true;
        });
    }

    @Override
    public int getItemCount() {
        return exhibits.size();
    }

    public static class Holder extends RecyclerView.ViewHolder {
        final ItemExhibitBinding binding;

        Holder(ItemExhibitBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}

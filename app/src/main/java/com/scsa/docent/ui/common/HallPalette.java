package com.scsa.docent.ui.common;

import android.content.Context;
import android.content.res.ColorStateList;
import android.util.AttributeSet;
import android.view.LayoutInflater;
import android.widget.LinearLayout;

import com.scsa.docent.R;
import com.scsa.docent.databinding.ItemHallColorBinding;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** 생성 화면과 개인 표지 설정 양쪽에서 쓰는 색상 선택기. */
public final class HallPalette extends LinearLayout {
    private static final int COLUMNS = 4;
    private final List<ItemHallColorBinding> items = new ArrayList<>();
    private Consumer<String> onPick;

    public HallPalette(Context context, AttributeSet attrs) {
        super(context, attrs);
        setOrientation(VERTICAL);
        LayoutInflater inflater = LayoutInflater.from(context);
        for (int start = 0; start < HallColors.KEYS.size(); start += COLUMNS) {
            LinearLayout row = new LinearLayout(context);
            row.setBaselineAligned(false);
            addView(row, LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
            for (int i = start; i < Math.min(start + COLUMNS, HallColors.KEYS.size()); i++) {
                String key = HallColors.KEYS.get(i);
                ItemHallColorBinding item = ItemHallColorBinding.inflate(inflater, row, true);
                items.add(item);
                item.swatch.setBackgroundTintList(ColorStateList.valueOf(context.getColor(HallColors.color(key))));
                item.label.setText(HallColors.name(key));
                item.getRoot().setContentDescription(item.label.getText());
                item.getRoot().setOnClickListener(v -> {
                    if (onPick != null) onPick.accept(key);
                });
            }
        }
    }

    public void setOnPick(Consumer<String> listener) {
        onPick = listener;
    }

    public void select(String key) {
        int index = Math.max(0, HallColors.KEYS.indexOf(key));
        for (int i = 0; i < items.size(); i++) {
            ItemHallColorBinding item = items.get(i);
            boolean selected = i == index;
            item.getRoot().setSelected(selected);
            item.ring.setBackgroundResource(selected ? R.drawable.bg_color_ring : 0);
            item.swatch.setImageResource(selected ? R.drawable.ic_check : 0);
            item.label.setTextColor(getContext().getColor(selected ? R.color.muk : R.color.muk_light));
        }
    }
}

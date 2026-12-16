package com.scsa.docent.ui.gallery;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.scsa.docent.databinding.FragmentGalleryBinding;

/** 갤러리 탭 (⑩ 단계에서 참여한 전시관의 전시품을 모아 보여 준다) */
public class GalleryFragment extends Fragment {

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return FragmentGalleryBinding.inflate(inflater, container, false).getRoot();
    }
}

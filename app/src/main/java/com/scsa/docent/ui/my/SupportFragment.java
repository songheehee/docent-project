package com.scsa.docent.ui.my;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;

import com.scsa.docent.R;
import com.scsa.docent.databinding.FragmentSupportBinding;
import com.scsa.docent.databinding.ItemQuestionBinding;

/** 마이 → 고객센터. 자주 묻는 질문을 누르면 답이 펼쳐진다. */
public class SupportFragment extends Fragment {

    public SupportFragment() {
        super(R.layout.fragment_support);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        FragmentSupportBinding binding = FragmentSupportBinding.bind(view);
        binding.backButton.setOnClickListener(v -> NavHostFragment.findNavController(this).popBackStack());

        String[] questions = getResources().getStringArray(R.array.support_questions);
        String[] answers = getResources().getStringArray(R.array.support_answers);
        for (int i = 0; i < questions.length; i++) {
            ItemQuestionBinding item = ItemQuestionBinding.inflate(
                    getLayoutInflater(), binding.questions, true);
            item.questionText.setText(questions[i]);
            item.answerText.setText(answers[i]);
            item.getRoot().setOnClickListener(v -> {
                boolean open = item.answerText.getVisibility() != View.VISIBLE;
                item.answerText.setVisibility(open ? View.VISIBLE : View.GONE);
                item.arrowIcon.setRotation(open ? 90 : 0);
            });
        }
    }
}

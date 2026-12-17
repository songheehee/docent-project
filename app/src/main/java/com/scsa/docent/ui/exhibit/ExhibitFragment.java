package com.scsa.docent.ui.exhibit;

import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import androidx.appcompat.widget.PopupMenu;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavController;
import androidx.navigation.NavOptions;
import androidx.navigation.fragment.NavHostFragment;

import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.scsa.docent.R;
import com.scsa.docent.audio.Playback;
import com.scsa.docent.data.model.Exhibit;
import com.scsa.docent.data.model.Memory;
import com.scsa.docent.data.model.User;
import com.scsa.docent.databinding.FragmentExhibitBinding;
import com.scsa.docent.databinding.ItemSubjectBinding;
import com.scsa.docent.ui.common.CoachMarks;
import com.scsa.docent.ui.common.Formats;
import com.scsa.docent.ui.common.MeViewModel;
import com.scsa.docent.ui.common.Photos;
import com.scsa.docent.ui.common.Screens;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;

/** 13. 전시품 · 추억 고르기. 사진 위에 끌어올리는 시트가 놓인다. */
public class ExhibitFragment extends Fragment {
    private FragmentExhibitBinding binding;
    private ExhibitViewModel viewModel;
    private MeViewModel meViewModel;
    private NavController nav;
    private BottomSheetBehavior<View> sheet;
    private MemoryAdapter adapter;
    private String exhibitId;
    private Insets bars = Insets.NONE;

    /** 시트가 펼쳐져 있으면 뒤로 가기로 먼저 접는다. */
    private final OnBackPressedCallback collapseOnBack = new OnBackPressedCallback(false) {
        @Override
        public void handleOnBackPressed() {
            sheet.setState(BottomSheetBehavior.STATE_COLLAPSED);
        }
    };

    public ExhibitFragment() {
        super(R.layout.fragment_exhibit);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        binding = FragmentExhibitBinding.bind(view);
        viewModel = new ViewModelProvider(this).get(ExhibitViewModel.class);
        meViewModel = new ViewModelProvider(requireActivity()).get(MeViewModel.class);
        nav = NavHostFragment.findNavController(this);
        exhibitId = requireArguments().getString("exhibitId");

        // 누른 추억부터 이 전시품의 추억을 차례로 듣는다
        adapter = new MemoryAdapter(memory -> Playback.get().play(adapter.getMemories(), memory),
                this::showGuestMenu);
        viewModel.getHall().observe(getViewLifecycleOwner(), hall ->
                adapter.setCurator(hall != null && hall.isAdmin()));
        binding.memoryList.setAdapter(adapter);
        Playback.get().getState().observe(getViewLifecycleOwner(), adapter::setNowPlaying);
        binding.backButton.setOnClickListener(v -> nav.popBackStack());
        binding.moreButton.setOnClickListener(v -> showMenu());
        binding.recordButton.setOnClickListener(v -> open(R.id.recordFragment));
        setUpSheet();

        viewModel.getExhibit().observe(getViewLifecycleOwner(), this::showExhibit);
        meViewModel.getMe().observe(getViewLifecycleOwner(), me -> {
            Exhibit exhibit = viewModel.getExhibit().getValue();
            if (exhibit != null && !exhibit.isLocked()) showSubjects(exhibit);
        });
        meViewModel.loadIfNeeded();
        viewModel.getMemories().observe(getViewLifecycleOwner(), this::showMemories);
        viewModel.getDeleted().observe(getViewLifecycleOwner(), done -> nav.popBackStack());
        viewModel.getError().observe(getViewLifecycleOwner(), message ->
                Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show());
    }

    /** 추억을 남기고 돌아왔을 수 있어 다시 불러온다. */
    @Override
    public void onStart() {
        super.onStart();
        viewModel.load(exhibitId);
    }

    @Override
    public void onDestroyView() {
        binding = null;
        super.onDestroyView();
    }

    // ---- 시트 ----

    private void setUpSheet() {
        sheet = BottomSheetBehavior.from(binding.sheet);
        sheet.addBottomSheetCallback(new BottomSheetBehavior.BottomSheetCallback() {
            @Override
            public void onStateChanged(@NonNull View view, int state) {
                if (binding == null) return;
                boolean expanded = state == BottomSheetBehavior.STATE_EXPANDED;
                collapseOnBack.setEnabled(expanded);
                binding.handle.setContentDescription(getString(
                        expanded ? R.string.exhibit_collapse : R.string.exhibit_expand));
                if (state == BottomSheetBehavior.STATE_COLLAPSED) binding.scroll.scrollTo(0, 0);
            }

            @Override
            public void onSlide(@NonNull View view, float offset) {
                if (binding != null) followSheet(offset);
            }
        });
        binding.header.setOnClickListener(v -> toggleSheet());
        binding.peekText.setOnClickListener(v -> toggleSheet());
        binding.handle.setOnClickListener(v -> toggleSheet());
        requireActivity().getOnBackPressedDispatcher()
                .addCallback(getViewLifecycleOwner(), collapseOnBack);

        Screens.onBars(binding.getRoot(), insets -> {
            if (binding == null) return;
            bars = insets;
            binding.topBar.setPadding(binding.topBar.getPaddingLeft(), bars.top + dp(8),
                    binding.topBar.getPaddingRight(), 0);
            binding.footer.setPadding(binding.footer.getPaddingLeft(),
                    binding.footer.getPaddingTop(), binding.footer.getPaddingRight(), bars.bottom);
        });
        View.OnLayoutChangeListener relayout = (v, l, t, r, b, ol, ot, or, ob) -> {
            if (b - t != ob - ot) v.post(this::sizeSheet);
        };
        binding.getRoot().addOnLayoutChangeListener(relayout);
        binding.header.addOnLayoutChangeListener(relayout);
        binding.storyHeader.addOnLayoutChangeListener((v, left, top, right, bottom,
                oldLeft, oldTop, oldRight, oldBottom) -> {
            if (top != oldTop) v.post(this::sizeSheet);
        });
        binding.peekText.addOnLayoutChangeListener(relayout);
        binding.footer.addOnLayoutChangeListener(relayout);
    }

    private void toggleSheet() {
        sheet.setState(sheet.getState() == BottomSheetBehavior.STATE_EXPANDED
                ? BottomSheetBehavior.STATE_COLLAPSED : BottomSheetBehavior.STATE_EXPANDED);
    }

    /** 설명 아래의 안내까지 보여주되 긴 설명은 펼쳐서 스크롤할 수 있게 한다. */
    private void sizeSheet() {
        if (binding == null) return;
        int height = binding.getRoot().getHeight();
        int expanded = height - bars.top - dp(60);
        int fixedHeight = binding.header.getHeight() + binding.footer.getHeight();
        int preview = Math.min(binding.storyHeader.getTop() + binding.peekText.getHeight(), height / 4);
        int peek = Math.min(expanded, fixedHeight + preview);
        setHeight(binding.sheet, expanded);
        // 시트의 둥근 모서리 뒤까지 사진이 이어지게 조금 겹친다
        setHeight(binding.photoImage, height - peek + dp(30));
        sheet.setPeekHeight(peek);
        binding.scrollContent.setPadding(binding.scrollContent.getPaddingLeft(),
                binding.scrollContent.getPaddingTop(), binding.scrollContent.getPaddingRight(),
                binding.footer.getHeight());
        binding.sheet.post(() -> {
            if (binding == null) return;
            followSheet(sheet.getState() == BottomSheetBehavior.STATE_EXPANDED ? 1 : 0);
            binding.pills.setVisibility(View.VISIBLE);
        });
    }

    /** @param offset 접힘 0, 펼침 1 */
    private void followSheet(float offset) {
        float open = Math.max(0, Math.min(1, offset));
        binding.dim.setAlpha(open * 0.45f);
        binding.pills.setY(binding.sheet.getTop() - dp(44));
        binding.pills.setAlpha(1 - open);
        // 같은 자리에서 펼치기 안내와 추억 목록을 전환한다.
        binding.peekText.setAlpha(1 - open);
        binding.memoryList.setAlpha(open);
        binding.peekText.setVisibility(open == 1 ? View.INVISIBLE : View.VISIBLE);
        binding.memoryList.setVisibility(open == 0 ? View.INVISIBLE : View.VISIBLE);
    }

    private static void setHeight(View view, int height) {
        ViewGroup.LayoutParams params = view.getLayoutParams();
        if (params.height == height) return;
        params.height = height;
        view.setLayoutParams(params);
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    // ---- 내용 ----

    private void showExhibit(Exhibit e) {
        // 수정하면서 타임캡슐로 바꿨으면 잠금 화면으로 옮긴다
        if (e.isLocked()) {
            Bundle args = new Bundle();
            args.putString("exhibitId", exhibitId);
            nav.navigate(R.id.capsuleFragment, args, new NavOptions.Builder()
                    .setPopUpTo(R.id.exhibitFragment, true).build());
            return;
        }
        Photos.show(binding.photoImage, e.getPhotoUrl(), R.drawable.ic_picture);
        binding.titleText.setText(e.getTitle());
        binding.datePill.setText(Formats.longDate(e.getCreatedAt()));
        binding.descriptionText.setText(e.getDescription());
        binding.descriptionText.setVisibility(
                e.getDescription() == null || e.getDescription().isEmpty() ? View.GONE : View.VISIBLE);
        binding.moreButton.setVisibility(View.VISIBLE);
        showSubjects(e);
        CoachMarks.showOnce(this, CoachMarks.EXHIBIT, guide());
    }

    /** 처음 온 사람에게 밝혀서 알려 줄 버튼들 */
    private List<CoachMarks.Step> guide() {
        return Arrays.asList(
                new CoachMarks.Step(() -> binding.recordButton,
                        R.string.guide_exhibit_record_title, R.string.guide_exhibit_record_body),
                new CoachMarks.Step(() -> binding.header,
                        R.string.guide_exhibit_list_title, R.string.guide_exhibit_list_body),
                new CoachMarks.Step(() -> binding.moreButton,
                        R.string.guide_exhibit_more_title, R.string.guide_exhibit_more_body));
    }

    private void showMemories(List<Memory> memories) {
        int count = memories.size();
        binding.countPill.setText(getString(R.string.exhibit_memory_count, count));
        binding.peekText.setText(count == 0 ? getString(R.string.exhibit_peek_empty)
                : getString(R.string.exhibit_peek, count));
        adapter.submit(memories);
    }

    private void showSubjects(Exhibit e) {
        binding.subjects.removeAllViews();
        binding.subjects.setVisibility(e.getSubjects().isEmpty() ? View.GONE : View.VISIBLE);
        User me = meViewModel.getMe().getValue();
        int years = 0;
        for (Exhibit.SubjectRef s : e.getSubjects()) {
            ItemSubjectBinding item = ItemSubjectBinding.inflate(
                    getLayoutInflater(), binding.subjects, true);
            item.initialText.setText(Formats.initial(s.getName()));
            boolean isMe = me != null && Exhibit.SubjectRef.TYPE_USER.equals(s.getType())
                    && me.getId().equals(s.getId());
            item.nameText.setText(Formats.nickname(requireContext(), s.getName(), isMe));
            if (years == 0 && s.getPeriodStart() != null) {
                years = Formats.years(s.getPeriodStart(), s.getPeriodEnd(), LocalDate.now());
            }
        }
        // 떠나보낸 분이라는 표시 없이 함께한 기간만 조용히 보여준다
        if (years > 0) {
            TextView text = new TextView(requireContext());
            text.setTextAppearance(R.style.Text_Remuse_Sub);
            text.setTextColor(ContextCompat.getColor(requireContext(), R.color.night_sub));
            text.setText(getString(R.string.exhibit_years, years));
            text.setGravity(Gravity.CENTER_VERTICAL);
            binding.subjects.addView(text, ViewGroup.LayoutParams.WRAP_CONTENT, dp(34));
        }
    }

    private void showGuestMenu(View anchor, Memory memory) {
        PopupMenu menu = new PopupMenu(requireContext(), anchor);
        menu.getMenu().add(R.string.delete).setOnMenuItemClickListener(item -> {
            new MaterialAlertDialogBuilder(requireContext())
                    .setTitle(R.string.settings_visitor_delete_title)
                    .setMessage(getString(R.string.settings_visitor_delete_body, memory.getAuthorNickname()))
                    .setNegativeButton(R.string.cancel, null)
                    .setPositiveButton(R.string.delete, (dialog, which) -> viewModel.deleteGuest(memory))
                    .show();
            return true;
        });
        menu.show();
    }

    private void showMenu() {
        PopupMenu menu = new PopupMenu(requireContext(), binding.moreButton);
        menu.inflate(R.menu.menu_exhibit);
        menu.getMenu().findItem(R.id.editExhibit).setVisible(viewModel.canEdit());
        menu.getMenu().findItem(R.id.delete).setVisible(viewModel.canDelete());
        menu.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == R.id.editExhibit) {
                nav.navigate(R.id.exhibitRegisterFragment, viewModel.editArgs());
            } else if (item.getItemId() == R.id.linkTag) open(R.id.nfcWriteFragment);
            else confirmDelete();
            return true;
        });
        menu.show();
    }

    private void confirmDelete() {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.exhibit_delete_title)
                .setMessage(getString(R.string.exhibit_delete_body, binding.titleText.getText()))
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.delete, (dialog, which) -> viewModel.delete())
                .show();
    }

    private void open(int destination) {
        Bundle args = new Bundle();
        args.putString("exhibitId", exhibitId);
        nav.navigate(destination, args);
    }
}

package com.scsa.docent.ui.gallery;

import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.fragment.NavHostFragment;

import com.scsa.docent.R;
import com.scsa.docent.ui.common.LoadFeedback;
import com.scsa.docent.data.model.Exhibit;
import com.scsa.docent.data.model.Hall;
import com.scsa.docent.databinding.FragmentGalleryBinding;
import com.scsa.docent.ui.hall.ExhibitAdapter;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** 갤러리 탭. 참여한 모든 전시관의 전시품을 모아 보여 준다. */
public class GalleryFragment extends Fragment {
    private FragmentGalleryBinding binding;
    private GalleryViewModel viewModel;
    private ExhibitAdapter adapter;

    public GalleryFragment() {
        super(R.layout.fragment_gallery);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        binding = FragmentGalleryBinding.bind(view);
        viewModel = new ViewModelProvider(this).get(GalleryViewModel.class);
        adapter = new ExhibitAdapter(
                e -> open(e.isLocked() ? R.id.capsuleFragment : R.id.exhibitFragment, e),
                e -> open(R.id.nfcWriteFragment, e));
        binding.exhibitList.setAdapter(adapter);
        binding.refreshLayout.setColorSchemeResources(R.color.muk);
        binding.refreshLayout.setProgressBackgroundColorSchemeResource(R.color.hanji_light);
        binding.refreshLayout.setOnRefreshListener(viewModel::load);
        viewModel.getLoading().observe(getViewLifecycleOwner(), loading -> {
            if (!loading) binding.refreshLayout.setRefreshing(false);
        });

        viewModel.getContent().observe(getViewLifecycleOwner(), this::show);
        LoadFeedback.observe(this, viewModel.getError(), viewModel::load);
    }

    /** 전시품을 올리거나 지우고 돌아왔을 수 있어 다시 불러온다. */
    @Override
    public void onStart() {
        super.onStart();
        viewModel.load();
    }

    @Override
    public void onDestroyView() {
        binding = null;
        super.onDestroyView();
    }

    private void show(GalleryViewModel.Content content) {
        // 골라 보던 전시관에서 나왔으면 전체로 돌아간다
        if (!content.hasHall(viewModel.selectedHallId)) viewModel.selectedHallId = null;

        Map<String, String> names = new HashMap<>();
        for (Hall hall : content.halls) names.put(hall.getId(), hall.getName());
        List<Exhibit> exhibits = content.of(viewModel.selectedHallId);
        adapter.submit(exhibits, viewModel.selectedHallId == null ? names : null);
        showChips(content);
        showMessage(exhibits.isEmpty() ? getString(R.string.gallery_empty) : null);
    }

    /** 전시관이 하나뿐이면 고를 것이 없어 숨긴다. */
    private void showChips(GalleryViewModel.Content content) {
        binding.hallFilter.setVisibility(content.halls.size() > 1 ? View.VISIBLE : View.GONE);
        binding.hallChips.removeAllViews();
        addChip(content, null, getString(R.string.gallery_all));
        for (Hall hall : content.halls) addChip(content, hall.getId(), hall.getName());
    }

    private void addChip(GalleryViewModel.Content content, String hallId, String name) {
        TextView chip = (TextView) getLayoutInflater()
                .inflate(R.layout.item_category, binding.hallChips, false);
        chip.setText(name);
        chip.setMaxWidth(getResources().getDimensionPixelSize(R.dimen.hall_chip_max));
        chip.setSelected(hallId == null ? viewModel.selectedHallId == null
                : hallId.equals(viewModel.selectedHallId));
        chip.setOnClickListener(v -> {
            viewModel.selectedHallId = hallId;
            show(content);
            binding.exhibitList.scrollToPosition(0);
        });
        LinearLayout.LayoutParams params = (LinearLayout.LayoutParams) chip.getLayoutParams();
        params.setMarginEnd(getResources().getDimensionPixelSize(R.dimen.space_s));
        binding.hallChips.addView(chip, params);
    }

    private void showMessage(@Nullable String message) {
        binding.loading.setVisibility(View.GONE);
        boolean empty = binding.getRoot().getContext().getString(R.string.gallery_empty).equals(message);
        binding.messageText.setCompoundDrawablesWithIntrinsicBounds(
                0, empty ? R.drawable.ic_empty_frame : 0, 0, 0);
        binding.messageText.setText(message);
        binding.messageText.setVisibility(message == null ? View.GONE : View.VISIBLE);
    }

    private void open(int destination, Exhibit exhibit) {
        Bundle args = new Bundle();
        args.putString("exhibitId", exhibit.getId());
        NavHostFragment.findNavController(this).navigate(destination, args);
    }
}

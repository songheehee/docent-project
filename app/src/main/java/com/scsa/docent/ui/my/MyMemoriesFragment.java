package com.scsa.docent.ui.my;

import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import com.scsa.docent.data.model.Hall;
import java.util.ArrayList;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.widget.PopupMenu;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.scsa.docent.R;
import com.scsa.docent.ui.common.LoadFeedback;
import com.scsa.docent.audio.Playback;
import com.scsa.docent.data.model.Memory;
import com.scsa.docent.databinding.DialogMemoryTitleBinding;
import com.scsa.docent.databinding.FragmentMyListBinding;
import com.scsa.docent.util.UiUtil;

import java.util.List;

/** 마이 → 녹음한 추억. 듣고, 제목을 고치고, 지운다. */
public class MyMemoriesFragment extends Fragment implements MyMemoryAdapter.Listener {
    private MyMemoriesViewModel viewModel;
    private NavController nav;
    private MyHallsViewModel filter;
    private List<Memory> visible = List.of();

    public MyMemoriesFragment() {
        super(R.layout.fragment_my_list);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        FragmentMyListBinding binding = FragmentMyListBinding.bind(view);
        nav = NavHostFragment.findNavController(this);
        viewModel = new ViewModelProvider(this).get(MyMemoriesViewModel.class);

        binding.titleText.setText(R.string.my_memories);
        binding.backButton.setOnClickListener(v -> nav.popBackStack());
        MyMemoryAdapter adapter = new MyMemoryAdapter(this);
        binding.list.setAdapter(adapter);
        Playback.get().getState().observe(getViewLifecycleOwner(), adapter::setNowPlaying);

        filter = new ViewModelProvider(this).get(MyHallsViewModel.class);
        filter.getHalls().observe(getViewLifecycleOwner(), halls -> {
            if (halls.stream().noneMatch(h -> h.getId().equals(filter.selectedHallId))) {
                filter.selectedHallId = null;
            }
            binding.hallFilter.setVisibility(halls.size() > 1 ? View.VISIBLE : View.GONE);
            binding.hallChips.removeAllViews();
            addFilter(binding, adapter, null, getString(R.string.gallery_all));
            for (Hall hall : halls) addFilter(binding, adapter, hall.getId(), hall.getName());
            showMemories(binding, adapter);
        });
        viewModel.getMemories().observe(getViewLifecycleOwner(), items -> showMemories(binding, adapter));
        LoadFeedback.observe(this, filter.getError(), () -> {
            filter.load();
            viewModel.load();
        });
        LoadFeedback.observe(this, viewModel.getLoadError(), () -> {
            filter.load();
            viewModel.load();
        });
        filter.load();
        viewModel.getError().observe(getViewLifecycleOwner(), message -> {
            if (message == null) return;
            binding.loading.setVisibility(View.GONE);
            if (viewModel.getMemories().getValue() == null) {
                binding.messageText.setText(message);
                binding.messageText.setVisibility(View.VISIBLE);
            } else {
                UiUtil.toast(requireContext(), message);
            }
            viewModel.errorShown();
        });
    }

    private void addFilter(FragmentMyListBinding binding, MyMemoryAdapter adapter,
                           @Nullable String id, String label) {
        TextView chip = (TextView) getLayoutInflater().inflate(
                R.layout.item_category, binding.hallChips, false);
        chip.setText(label);
        chip.setMaxWidth(getResources().getDimensionPixelSize(R.dimen.hall_chip_max));
        chip.setSelected(java.util.Objects.equals(filter.selectedHallId, id));
        chip.setOnClickListener(v -> {
            filter.selectedHallId = id;
            for (int i = 0; i < binding.hallChips.getChildCount(); i++) {
                View other = binding.hallChips.getChildAt(i);
                other.setSelected(other == v);
            }
            showMemories(binding, adapter);
            binding.list.scrollToPosition(0);
        });
        LinearLayout.LayoutParams params = (LinearLayout.LayoutParams) chip.getLayoutParams();
        params.setMarginEnd(getResources().getDimensionPixelSize(R.dimen.space_s));
        binding.hallChips.addView(chip, params);
    }

    private void showMemories(FragmentMyListBinding binding, MyMemoryAdapter adapter) {
        List<Memory> all = viewModel.getMemories().getValue();
        if (all == null) return;
        visible = new ArrayList<>();
        for (Memory m : all) {
            if (filter.selectedHallId == null || filter.selectedHallId.equals(m.getHallId())) visible.add(m);
        }
        adapter.submit(visible);
        binding.loading.setVisibility(View.GONE);
        binding.messageText.setCompoundDrawablesWithIntrinsicBounds(0, R.drawable.ic_empty_mic, 0, 0);
        binding.messageText.setText(R.string.my_memories_empty);
        binding.messageText.setVisibility(visible.isEmpty() ? View.VISIBLE : View.GONE);
    }

    @Override
    public void onStart() {
        super.onStart();
        viewModel.load();
    }

    @Override
    public void onPlay(Memory memory) {
        if (memory.getAudioUrl() == null) {
            UiUtil.toast(requireContext(), R.string.my_memory_locked);
            return;
        }
        Playback.get().play(visible, memory);
    }

    @Override
    public void onMore(View anchor, Memory memory) {
        PopupMenu menu = new PopupMenu(requireContext(), anchor, android.view.Gravity.END);
        if (memory.getExhibitId() != null) {
            menu.getMenu().add(R.string.memory_open_photo).setOnMenuItemClickListener(item -> {
                Bundle args = new Bundle();
                args.putString("exhibitId", memory.getExhibitId());
                nav.navigate(memory.getAudioUrl() == null ? R.id.capsuleFragment : R.id.exhibitFragment, args);
                return true;
            });
        }
        menu.getMenu().add(R.string.my_memory_rename).setOnMenuItemClickListener(item -> {
            rename(memory);
            return true;
        });
        menu.getMenu().add(R.string.delete).setOnMenuItemClickListener(item -> {
            confirmDelete(memory);
            return true;
        });
        menu.show();
    }

    private void rename(Memory memory) {
        DialogMemoryTitleBinding content = DialogMemoryTitleBinding.inflate(getLayoutInflater());
        content.titleInput.setText(memory.getTitle());
        content.titleInput.setSelection(content.titleInput.length());
        AlertDialog dialog = new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.my_memory_rename)
                .setView(content.getRoot())
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.action_save, null)
                .show();
        // 제목이 비어 있으면 창을 닫지 않기 위해 버튼 동작을 직접 정한다
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String title = UiUtil.text(content.titleInput);
            if (title.isEmpty()) {
                UiUtil.toast(requireContext(), R.string.register_need_title);
                return;
            }
            viewModel.rename(memory, title);
            dialog.dismiss();
        });
    }

    private void confirmDelete(Memory memory) {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.my_memory_delete_title)
                .setMessage(getString(R.string.my_memory_delete_body,
                        MyMemoryAdapter.titleOf(requireContext(), memory)))
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.delete, (dialog, which) -> viewModel.delete(memory))
                .show();
    }
}

package com.scsa.docent.ui.my;

import android.os.Bundle;
import android.view.View;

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

        viewModel.getMemories().observe(getViewLifecycleOwner(), memories -> {
            adapter.submit(memories);
            binding.messageText.setText(R.string.my_memories_empty);
            binding.messageText.setVisibility(memories.isEmpty() ? View.VISIBLE : View.GONE);
        });
        viewModel.getError().observe(getViewLifecycleOwner(), message -> {
            if (message == null) return;
            UiUtil.toast(requireContext(), message);
            viewModel.errorShown();
        });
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
        List<Memory> memories = viewModel.getMemories().getValue();
        Playback.get().play(memories == null ? List.of(memory) : memories, memory);
    }

    @Override
    public void onMore(View anchor, Memory memory) {
        PopupMenu menu = new PopupMenu(requireContext(), anchor);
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

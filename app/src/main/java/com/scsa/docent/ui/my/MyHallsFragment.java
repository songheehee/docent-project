package com.scsa.docent.ui.my;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.recyclerview.widget.RecyclerView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;

import com.scsa.docent.R;
import com.scsa.docent.databinding.FragmentMyListBinding;
import com.scsa.docent.data.model.Exhibit;
import com.scsa.docent.databinding.ItemMyCapsuleBinding;
import com.scsa.docent.ui.common.Formats;
import com.scsa.docent.ui.gallery.GalleryViewModel;

import java.util.List;

/** 참여 중인 전시관에서 내가 등록한 타임캡슐을 모아 본다. */
public class MyHallsFragment extends Fragment {
    private GalleryViewModel viewModel;

    public MyHallsFragment() {
        super(R.layout.fragment_my_list);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        FragmentMyListBinding binding = FragmentMyListBinding.bind(view);
        NavController nav = NavHostFragment.findNavController(this);
        viewModel = new ViewModelProvider(this).get(GalleryViewModel.class);

        binding.titleText.setText(R.string.my_capsules);
        binding.backButton.setOnClickListener(v -> nav.popBackStack());
        viewModel.getError().observe(getViewLifecycleOwner(), message -> {
            binding.list.setAdapter(null);
            showMessage(binding, message);
        });
        viewModel.getContent().observe(getViewLifecycleOwner(), content -> {
            List<Exhibit> items = content.myCapsules();
            showMessage(binding, items.isEmpty() ? getString(R.string.my_capsules_empty) : null);
            binding.list.setAdapter(new RecyclerView.Adapter<CapsuleHolder>() {
                @NonNull @Override
                public CapsuleHolder onCreateViewHolder(@NonNull ViewGroup parent, int type) {
                    return new CapsuleHolder(ItemMyCapsuleBinding.inflate(
                            LayoutInflater.from(parent.getContext()), parent, false));
                }

                @Override
                public void onBindViewHolder(@NonNull CapsuleHolder holder, int position) {
                    Exhibit e = items.get(position);
                    ItemMyCapsuleBinding row = holder.row;
                    String status = getString(R.string.my_capsule_open);
                    if (e.isLocked()) {
                        status = e.getDaysLeft() > 0 ? getString(R.string.capsule_days, e.getDaysLeft())
                                : getString(R.string.capsule_d_day);
                    }
                    row.status.setText(status);
                    row.titleText.setText(e.getTitle());
                    String when = Formats.openAt(e.getOpenDate(), e.getOpenTime());
                    row.infoText.setText(content.hallName(e.getHallId()) + " · "
                            + getString(R.string.hall_capsule_info, when));
                    row.getRoot().setOnClickListener(v -> {
                        Bundle args = new Bundle();
                        args.putString("exhibitId", e.getId());
                        nav.navigate(e.isLocked() ? R.id.capsuleFragment : R.id.exhibitFragment, args);
                    });
                }

                @Override public int getItemCount() { return items.size(); }
            });
        });
    }

    private static final class CapsuleHolder extends RecyclerView.ViewHolder {
        final ItemMyCapsuleBinding row;

        CapsuleHolder(ItemMyCapsuleBinding row) {
            super(row.getRoot());
            this.row = row;
        }
    }

    @Override
    public void onStart() {
        super.onStart();
        viewModel.load();
    }

    private static void showMessage(FragmentMyListBinding binding, @Nullable String message) {
        binding.loading.setVisibility(View.GONE);
        boolean empty = binding.getRoot().getContext().getString(R.string.my_capsules_empty).equals(message);
        binding.messageText.setCompoundDrawablesWithIntrinsicBounds(
                0, empty ? R.drawable.ic_empty_capsule : 0, 0, 0);
        binding.messageText.setText(message);
        binding.messageText.setVisibility(message == null ? View.GONE : View.VISIBLE);
    }
}

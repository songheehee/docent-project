package com.scsa.docent.ui.auth;

import android.os.Bundle;
import android.text.Editable;
import android.util.Patterns;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.fragment.NavHostFragment;

import com.scsa.docent.R;
import com.scsa.docent.ui.common.DraftExit;
import com.scsa.docent.databinding.FragmentPasswordResetBinding;
import com.scsa.docent.util.Resource;
import com.scsa.docent.util.UiUtil;

/** 2-1 비밀번호 찾기. 가입한 이메일로 받은 인증번호를 넣고 새 비밀번호를 정한다 */
public class PasswordResetFragment extends Fragment {

    private FragmentPasswordResetBinding binding;
    private PasswordResetViewModel viewModel;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentPasswordResetBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        viewModel = new ViewModelProvider(this).get(PasswordResetViewModel.class);

        DraftExit.bind(this, binding.buttonBack, viewModel::isLoading);
        binding.buttonSendCode.setOnClickListener(v -> sendCode());
        binding.buttonReset.setOnClickListener(v -> reset());

        viewModel.getCodeSent().observe(getViewLifecycleOwner(), sent -> {
            binding.buttonReset.setVisibility(Boolean.TRUE.equals(sent) ? View.VISIBLE : View.GONE);
            binding.codeForm.setVisibility(Boolean.TRUE.equals(sent) ? View.VISIBLE : View.GONE);
            binding.buttonSendCode.setText(Boolean.TRUE.equals(sent)
                    ? R.string.reset_resend_code : R.string.reset_send_code);
        });
        viewModel.getCodeResult().observe(getViewLifecycleOwner(), event -> {
            Resource<Void> r = event.peek();
            showLoading();
            if (r.isLoading() || event.getIfNotHandled() == null) return;
            if (r.isSuccess()) {
                showError(null);
                UiUtil.toast(requireContext(), R.string.reset_code_sent);
                binding.editCode.requestFocus();
            } else {
                showError(UiUtil.message(requireContext(), r.error));
            }
        });
        viewModel.getResetResult().observe(getViewLifecycleOwner(), event -> {
            Resource<Void> r = event.peek();
            showLoading();
            if (r.isLoading() || event.getIfNotHandled() == null) return;
            if (r.isSuccess()) {
                UiUtil.toast(requireContext(), R.string.reset_done);
                NavHostFragment.findNavController(this).navigateUp();
            } else {
                showError(UiUtil.message(requireContext(), r.error));
            }
        });
    }

    private void sendCode() {
        String email = UiUtil.text(binding.editEmail);
        binding.layoutEmail.setError(null);
        showError(null);
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            binding.layoutEmail.setError(getString(R.string.error_email));
            return;
        }
        UiUtil.hideKeyboard(binding.getRoot());
        viewModel.sendCode(email);
    }

    private void reset() {
        String email = UiUtil.text(binding.editEmail);
        String code = UiUtil.text(binding.editCode);
        String password = raw(binding.editPassword.getText());
        String confirm = raw(binding.editPasswordConfirm.getText());

        binding.layoutCode.setError(null);
        binding.layoutPassword.setError(null);
        binding.layoutPasswordConfirm.setError(null);
        showError(null);
        boolean ok = true;
        if (code.isEmpty()) {
            binding.layoutCode.setError(getString(R.string.error_required));
            ok = false;
        }
        if (password.isEmpty()) {
            binding.layoutPassword.setError(getString(R.string.error_required));
            ok = false;
        } else if (!password.equals(confirm)) {
            binding.layoutPasswordConfirm.setError(getString(R.string.error_password_mismatch));
            ok = false;
        }
        if (!ok) return;

        UiUtil.hideKeyboard(binding.getRoot());
        viewModel.reset(email, code, password);
    }

    private static String raw(@Nullable Editable text) {
        return text == null ? "" : text.toString();
    }

    private void showLoading() {
        boolean loading = viewModel.isLoading();
        binding.progress.setVisibility(loading ? View.VISIBLE : View.GONE);
        binding.buttonSendCode.setEnabled(!loading);
        binding.buttonReset.setEnabled(!loading);
        binding.editEmail.setEnabled(!loading);
    }

    private void showError(@Nullable String message) {
        binding.textError.setText(message);
        binding.textError.setVisibility(message == null ? View.GONE : View.VISIBLE);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}

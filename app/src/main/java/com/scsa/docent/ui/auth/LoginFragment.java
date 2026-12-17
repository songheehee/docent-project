package com.scsa.docent.ui.auth;

import android.os.Bundle;
import android.util.Patterns;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.fragment.NavHostFragment;

import com.scsa.docent.R;
import com.scsa.docent.data.model.User;
import com.scsa.docent.databinding.FragmentLoginBinding;
import com.scsa.docent.util.Resource;
import com.scsa.docent.util.UiUtil;

/** 2 로그인 */
public class LoginFragment extends Fragment {

    private FragmentLoginBinding binding;
    private AuthViewModel viewModel;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentLoginBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        viewModel = new ViewModelProvider(this).get(AuthViewModel.class);

        binding.buttonLogin.setOnClickListener(v -> submit());
        binding.editPassword.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                submit();
                return true;
            }
            return false;
        });
        binding.buttonGoSignup.setOnClickListener(v ->
                NavHostFragment.findNavController(this).navigate(R.id.action_login_to_signup));
        binding.buttonGoReset.setOnClickListener(v ->
                NavHostFragment.findNavController(this).navigate(R.id.action_login_to_reset));

        viewModel.getResult().observe(getViewLifecycleOwner(), event -> {
            Resource<User> r = event.peek();
            showLoading(r.isLoading());
            if (r.isLoading()) return;
            if (event.getIfNotHandled() == null) return;   // 화면 회전 등으로 다시 온 결과는 무시
            if (r.isSuccess()) {
                NavHostFragment.findNavController(this).navigate(R.id.action_login_to_home);
            } else {
                showError(UiUtil.message(requireContext(), r.error));
            }
        });
    }

    private void submit() {
        String email = UiUtil.text(binding.editEmail);
        String password = binding.editPassword.getText() == null ? "" : binding.editPassword.getText().toString();

        binding.layoutEmail.setError(null);
        binding.layoutPassword.setError(null);
        showError(null);
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            binding.layoutEmail.setError(getString(R.string.error_email));
            return;
        }
        if (password.isEmpty()) {
            binding.layoutPassword.setError(getString(R.string.error_required));
            return;
        }
        UiUtil.hideKeyboard(binding.getRoot());
        viewModel.login(email, password);
    }

    private void showLoading(boolean loading) {
        binding.progress.setVisibility(loading ? View.VISIBLE : View.GONE);
        binding.buttonLogin.setText(loading ? "" : getString(R.string.login));
        binding.buttonLogin.setEnabled(!loading);
        binding.buttonGoSignup.setEnabled(!loading);
        binding.buttonGoReset.setEnabled(!loading);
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

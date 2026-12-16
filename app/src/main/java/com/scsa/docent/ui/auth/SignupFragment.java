package com.scsa.docent.ui.auth;

import android.os.Bundle;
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
import com.scsa.docent.data.model.User;
import com.scsa.docent.databinding.FragmentSignupBinding;
import com.scsa.docent.util.Resource;
import com.scsa.docent.util.UiUtil;

/** 2 가입 (내 호칭도 함께 정한다) */
public class SignupFragment extends Fragment {

    private static final int MIN_PASSWORD = 6;

    private FragmentSignupBinding binding;
    private AuthViewModel viewModel;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentSignupBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        viewModel = new ViewModelProvider(this).get(AuthViewModel.class);

        binding.buttonBack.setOnClickListener(v -> NavHostFragment.findNavController(this).navigateUp());
        binding.buttonGoLogin.setOnClickListener(v -> NavHostFragment.findNavController(this).navigateUp());
        binding.buttonSignup.setOnClickListener(v -> submit());

        viewModel.getResult().observe(getViewLifecycleOwner(), event -> {
            Resource<User> r = event.peek();
            showLoading(r.isLoading());
            if (r.isLoading()) return;
            if (event.getIfNotHandled() == null) return;
            if (r.isSuccess()) {
                NavHostFragment.findNavController(this).navigate(R.id.action_signup_to_home);
            } else {
                showError(UiUtil.message(requireContext(), r.error));
            }
        });
    }

    private void submit() {
        String email = UiUtil.text(binding.editEmail);
        String password = raw(binding.editPassword.getText());
        String confirm = raw(binding.editPasswordConfirm.getText());
        String nickname = UiUtil.text(binding.editNickname);
        String name = UiUtil.text(binding.editName);

        binding.layoutEmail.setError(null);
        binding.layoutPassword.setError(null);
        binding.layoutPasswordConfirm.setError(null);
        binding.layoutNickname.setError(null);
        showError(null);

        boolean ok = true;
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            binding.layoutEmail.setError(getString(R.string.error_email));
            ok = false;
        }
        if (password.length() < MIN_PASSWORD) {
            binding.layoutPassword.setError(getString(R.string.error_password_length));
            ok = false;
        } else if (!password.equals(confirm)) {
            binding.layoutPasswordConfirm.setError(getString(R.string.error_password_mismatch));
            ok = false;
        }
        if (nickname.isEmpty()) {
            binding.layoutNickname.setError(getString(R.string.error_required));
            ok = false;
        }
        if (!ok) return;

        UiUtil.hideKeyboard(binding.getRoot());
        viewModel.signUp(email, password, nickname, name.isEmpty() ? null : name);
    }

    private static String raw(@Nullable CharSequence text) {
        return text == null ? "" : text.toString();
    }

    private void showLoading(boolean loading) {
        binding.progress.setVisibility(loading ? View.VISIBLE : View.GONE);
        binding.buttonSignup.setText(loading ? "" : getString(R.string.signup));
        binding.buttonSignup.setEnabled(!loading);
        binding.buttonBack.setEnabled(!loading);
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

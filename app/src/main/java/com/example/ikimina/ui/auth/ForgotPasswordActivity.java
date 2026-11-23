package com.example.ikimina.ui.auth;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.ikimina.R;
import com.example.ikimina.data.repository.IkiminaRepository;
import com.example.ikimina.databinding.ActivityForgotPasswordBinding;
import com.google.gson.JsonObject;

public class ForgotPasswordActivity extends com.example.ikimina.ui.common.BaseActivity {

    private ActivityForgotPasswordBinding binding;
    private IkiminaRepository repository;
    private long recoveredUserId = 0L;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityForgotPasswordBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        repository = IkiminaRepository.getInstance(this);

        binding.btnBack.setOnClickListener(v -> finish());
        binding.tvBackToLogin.setOnClickListener(v -> finish());

        binding.btnRequestCode.setOnClickListener(v -> handleRequestCode());
        binding.btnResetPassword.setOnClickListener(v -> handleResetPassword());
    }

    private void handleRequestCode() {
        String identifier = binding.etIdentifier.getText() != null
                ? binding.etIdentifier.getText().toString().trim()
                : "";

        if (TextUtils.isEmpty(identifier)) {
            binding.tilIdentifier.setError("Please enter your registered Email, Phone, or National ID");
            Toast.makeText(this, "Please enter your Email, Phone, or National ID", Toast.LENGTH_SHORT).show();
            return;
        }
        binding.tilIdentifier.setError(null);

        binding.pbLoading.setVisibility(View.VISIBLE);
        binding.btnRequestCode.setEnabled(false);

        repository.requestPasswordResetCode(identifier, new IkiminaRepository.RepositoryCallback<JsonObject>() {
            @Override
            public void onSuccess(JsonObject data) {
                runOnUiThread(() -> {
                    binding.pbLoading.setVisibility(View.GONE);
                    binding.btnRequestCode.setEnabled(true);

                    if (data != null && data.has("user_id")) {
                        recoveredUserId = data.get("user_id").getAsLong();
                        String name = data.has("full_name") ? data.get("full_name").getAsString() : "Member";
                        String contact = data.has("masked_email") ? data.get("masked_email").getAsString() : "";
                        String role = data.has("role") ? data.get("role").getAsString() : "MEMBER";

                        binding.tvVerifiedUserName.setText("Account: " + name + " (" + role + ")");
                        binding.tvVerifiedUserContact.setText("A 6-digit verification code was sent to " + contact + ". Check your email inbox and enter it below.");
                        binding.etVerificationCode.setText("");
                        binding.etVerificationCode.requestFocus();

                        binding.layoutStep1.setVisibility(View.GONE);
                        binding.layoutStep2.setVisibility(View.VISIBLE);

                        Toast.makeText(ForgotPasswordActivity.this, "Code sent to " + contact + "! Please check your email.", Toast.LENGTH_LONG).show();
                    } else {
                        Toast.makeText(ForgotPasswordActivity.this, "Account verified. Please enter the recovery code sent to your email.", Toast.LENGTH_SHORT).show();
                    }
                });
            }

            @Override
            public void onError(String error) {
                runOnUiThread(() -> {
                    binding.pbLoading.setVisibility(View.GONE);
                    binding.btnRequestCode.setEnabled(true);
                    binding.tilIdentifier.setError(error);

                    if (error != null && (error.toLowerCase().contains("admin") || error.toLowerCase().contains("administrator"))) {
                        new com.google.android.material.dialog.MaterialAlertDialogBuilder(ForgotPasswordActivity.this)
                                .setTitle("Administrator Account")
                                .setMessage(error)
                                .setIcon(R.drawable.ic_shield)
                                .setPositiveButton(R.string.btn_ok, null)
                                .show();
                    } else {
                        Toast.makeText(ForgotPasswordActivity.this, error != null ? error : "Verification Error", Toast.LENGTH_LONG).show();
                    }
                });
            }
        });
    }

    private void handleResetPassword() {
        String code = binding.etVerificationCode.getText() != null
                ? binding.etVerificationCode.getText().toString().trim()
                : "";
        String newPassword = binding.etNewPassword.getText() != null
                ? binding.etNewPassword.getText().toString().trim()
                : "";
        String confirmPassword = binding.etConfirmPassword.getText() != null
                ? binding.etConfirmPassword.getText().toString().trim()
                : "";

        if (TextUtils.isEmpty(code) || code.length() < 6) {
            binding.tilVerificationCode.setError("Enter the 6-digit recovery code");
            Toast.makeText(this, "Enter 6-digit code", Toast.LENGTH_SHORT).show();
            return;
        }
        binding.tilVerificationCode.setError(null);

        if (TextUtils.isEmpty(newPassword) || newPassword.length() < 6) {
            binding.tilNewPassword.setError("New password must be at least 6 characters");
            Toast.makeText(this, "Password must be at least 6 characters", Toast.LENGTH_SHORT).show();
            return;
        }
        binding.tilNewPassword.setError(null);

        if (!newPassword.equals(confirmPassword)) {
            binding.tilConfirmPassword.setError("Passwords do not match");
            Toast.makeText(this, "Passwords do not match", Toast.LENGTH_SHORT).show();
            return;
        }
        binding.tilConfirmPassword.setError(null);

        binding.pbLoading.setVisibility(View.VISIBLE);
        binding.btnResetPassword.setEnabled(false);

        repository.confirmPasswordResetWithCode(recoveredUserId, code, newPassword, new IkiminaRepository.RepositoryCallback<String>() {
            @Override
            public void onSuccess(String message) {
                runOnUiThread(() -> {
                    binding.pbLoading.setVisibility(View.GONE);
                    binding.btnResetPassword.setEnabled(true);
                    Toast.makeText(ForgotPasswordActivity.this, "Password reset successfully! Please log in with your new password.", Toast.LENGTH_LONG).show();
                    finish();
                });
            }

            @Override
            public void onError(String error) {
                runOnUiThread(() -> {
                    binding.pbLoading.setVisibility(View.GONE);
                    binding.btnResetPassword.setEnabled(true);
                    Toast.makeText(ForgotPasswordActivity.this, "Reset Error: " + error, Toast.LENGTH_LONG).show();
                });
            }
        });
    }
}

package com.example.ikimina.ui.common;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.ikimina.data.repository.IkiminaRepository;
import com.example.ikimina.data.session.SecureSessionManager;
import com.example.ikimina.databinding.ActivityChangePasswordBinding;
import com.example.ikimina.ui.admin.AdminDashboardActivity;
import com.example.ikimina.ui.auth.LoginActivity;
import com.example.ikimina.ui.member.MemberDashboardActivity;
import com.example.ikimina.ui.president.PresidentDashboardActivity;
import com.example.ikimina.util.Constants;

public class ChangePasswordActivity extends com.example.ikimina.ui.common.BaseActivity {

    private ActivityChangePasswordBinding binding;
    private IkiminaRepository repository;
    private SecureSessionManager sessionManager;
    private boolean isMandatoryFirstLogin = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityChangePasswordBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        repository = IkiminaRepository.getInstance(this);
        sessionManager = SecureSessionManager.getInstance(this);

        isMandatoryFirstLogin = getIntent().getBooleanExtra("is_mandatory_first_login", false)
                || sessionManager.isMustChangePassword();

        if (isMandatoryFirstLogin) {
            binding.btnBack.setVisibility(View.GONE);
            binding.cardMandatoryNotice.setVisibility(View.VISIBLE);
            binding.btnCancelLogout.setVisibility(View.VISIBLE);
            binding.btnCancelLogout.setOnClickListener(v -> handleLogout());
            binding.etCurrentPassword.setText("123");
        } else {
            binding.btnBack.setVisibility(View.VISIBLE);
            binding.cardMandatoryNotice.setVisibility(View.GONE);
            binding.btnCancelLogout.setVisibility(View.GONE);
            binding.btnBack.setOnClickListener(v -> finish());
        }

        binding.btnSubmitPasswordChange.setOnClickListener(v -> attemptPasswordChange());
    }

    private void handleLogout() {
        sessionManager.clearSession();
        Intent intent = new Intent(this, LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finishAffinity();
    }

    @Override
    public void onBackPressed() {
        if (isMandatoryFirstLogin) {
            Toast.makeText(this, "Please change your temporary password or tap Cancel & Log Out.", Toast.LENGTH_SHORT).show();
            return;
        }
        super.onBackPressed();
    }

    private void attemptPasswordChange() {
        binding.tilCurrentPassword.setError(null);
        binding.tilNewPassword.setError(null);
        binding.tilConfirmPassword.setError(null);
        binding.tvStatusMessage.setVisibility(View.GONE);

        String currentPassword = binding.etCurrentPassword.getText() != null ? binding.etCurrentPassword.getText().toString().trim() : "";
        String newPassword = binding.etNewPassword.getText() != null ? binding.etNewPassword.getText().toString().trim() : "";
        String confirmPassword = binding.etConfirmPassword.getText() != null ? binding.etConfirmPassword.getText().toString().trim() : "";

        if (TextUtils.isEmpty(currentPassword)) {
            binding.tilCurrentPassword.setError("Current password is required");
            binding.etCurrentPassword.requestFocus();
            return;
        }

        if (TextUtils.isEmpty(newPassword)) {
            binding.tilNewPassword.setError("New password is required");
            binding.etNewPassword.requestFocus();
            return;
        }

        if (newPassword.length() < 6) {
            binding.tilNewPassword.setError("Password must be at least 6 characters");
            binding.etNewPassword.requestFocus();
            return;
        }

        if (newPassword.equals(currentPassword)) {
            binding.tilNewPassword.setError("New password cannot be the same as current password");
            binding.etNewPassword.requestFocus();
            return;
        }

        if (!newPassword.equals(confirmPassword)) {
            binding.tilConfirmPassword.setError("Passwords do not match");
            binding.etConfirmPassword.requestFocus();
            return;
        }

        long userId = sessionManager.getUserId();
        if (userId <= 0) {
            Toast.makeText(this, "Session invalid. Please log in again.", Toast.LENGTH_SHORT).show();
            handleLogout();
            return;
        }

        binding.btnSubmitPasswordChange.setEnabled(false);
        binding.progressBar.setVisibility(View.VISIBLE);

        repository.changePassword(userId, currentPassword, newPassword, confirmPassword, new IkiminaRepository.RepositoryCallback<String>() {
            @Override
            public void onSuccess(String message) {
                runOnUiThread(() -> {
                    binding.btnSubmitPasswordChange.setEnabled(true);
                    binding.progressBar.setVisibility(View.GONE);
                    Toast.makeText(ChangePasswordActivity.this, "Password updated successfully!", Toast.LENGTH_LONG).show();

                    sessionManager.setMustChangePassword(false);

                    if (isMandatoryFirstLogin) {
                        String role = sessionManager.getUserRole();
                        Intent intent;
                        if (Constants.ROLE_ADMIN.equals(role)) {
                            intent = new Intent(ChangePasswordActivity.this, AdminDashboardActivity.class);
                        } else if (Constants.ROLE_PRESIDENT.equals(role)) {
                            intent = new Intent(ChangePasswordActivity.this, PresidentDashboardActivity.class);
                        } else {
                            intent = new Intent(ChangePasswordActivity.this, MemberDashboardActivity.class);
                        }
                        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                        startActivity(intent);
                        finish();
                    } else {
                        finish();
                    }
                });
            }

            @Override
            public void onError(String error) {
                runOnUiThread(() -> {
                    binding.btnSubmitPasswordChange.setEnabled(true);
                    binding.progressBar.setVisibility(View.GONE);
                    binding.tvStatusMessage.setText(error);
                    binding.tvStatusMessage.setVisibility(View.VISIBLE);
                });
            }
        });
    }
}

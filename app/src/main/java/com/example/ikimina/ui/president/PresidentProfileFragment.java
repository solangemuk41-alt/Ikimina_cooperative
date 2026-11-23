package com.example.ikimina.ui.president;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.ikimina.R;
import com.example.ikimina.data.session.SecureSessionManager;
import com.example.ikimina.databinding.FragmentPresidentProfileBinding;
import com.example.ikimina.ui.admin.AdminEditUserActivity;
import com.example.ikimina.ui.auth.LoginActivity;
import com.example.ikimina.ui.common.ChangePasswordActivity;
import com.example.ikimina.util.ImageLoaderHelper;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

public class PresidentProfileFragment extends Fragment {

    private FragmentPresidentProfileBinding binding;
    private SecureSessionManager sessionManager;

    private final ActivityResultLauncher<Intent> editProfileLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == android.app.Activity.RESULT_OK) {
                    loadProfile();
                }
            });

    private void openEditProfile() {
        Intent intent = new Intent(requireContext(), AdminEditUserActivity.class);
        intent.putExtra("user_id", sessionManager.getUserId());
        intent.putExtra("full_name", sessionManager.getUserName());
        intent.putExtra("email", sessionManager.getUserEmail());
        intent.putExtra("role", sessionManager.getUserRole());
        intent.putExtra("cooperative_id", sessionManager.getCooperativeId() != null ? sessionManager.getCooperativeId() : 1L);
        intent.putExtra("member_number", sessionManager.getMemberNumber());
        intent.putExtra("profile_photo", sessionManager.getProfilePhoto());
        intent.putExtra("national_id", sessionManager.getNationalId());
        intent.putExtra("province", sessionManager.getProvince());
        intent.putExtra("district", sessionManager.getDistrict());
        intent.putExtra("sector", sessionManager.getSector());
        intent.putExtra("cell", sessionManager.getCell());
        intent.putExtra("village", sessionManager.getVillage());
        editProfileLauncher.launch(intent);
    }

    private void refreshProfileDisplay() {
        if (binding == null) return;
        String name = sessionManager.getUserName();
        String coop = sessionManager.getCooperativeName();
        String email = sessionManager.getUserEmail();

        if (name != null && !name.isEmpty()) binding.tvPresidentProfileName.setText(name);
        if (coop != null && !coop.isEmpty()) binding.tvPresidentProfileCoop.setText(coop);
        if (email != null && !email.isEmpty()) binding.tvPresidentProfileEmail.setText(email);
        ImageLoaderHelper.loadImage(sessionManager.getProfilePhoto(), binding.ivPresidentPicture, R.drawable.ic_member_avatar);
    }

    public void loadProfile() {
        refreshProfileDisplay();
        if (sessionManager == null) return;
        long userId = sessionManager.getUserId();
        if (userId <= 0) return;

        com.example.ikimina.data.repository.IkiminaRepository.getInstance(requireContext())
                .loadMemberProfile(userId, new com.example.ikimina.data.repository.IkiminaRepository.RepositoryCallback<com.google.gson.JsonObject>() {
            @Override
            public void onSuccess(com.google.gson.JsonObject data) {
                if (!isAdded() || binding == null) return;
                requireActivity().runOnUiThread(() -> {
                    String name = data.has("full_name") && !data.get("full_name").isJsonNull() ? data.get("full_name").getAsString() : sessionManager.getUserName();
                    String email = data.has("email") && !data.get("email").isJsonNull() ? data.get("email").getAsString() : sessionManager.getUserEmail();
                    String coop = data.has("cooperative_name") && !data.get("cooperative_name").isJsonNull() ? data.get("cooperative_name").getAsString() : sessionManager.getCooperativeName();

                    if (name != null && !name.isEmpty()) binding.tvPresidentProfileName.setText(name);
                    if (coop != null && !coop.isEmpty()) binding.tvPresidentProfileCoop.setText(coop);
                    if (email != null && !email.isEmpty()) binding.tvPresidentProfileEmail.setText(email);

                    if (data.has("profile_photo") && !data.get("profile_photo").isJsonNull() && !data.get("profile_photo").getAsString().trim().isEmpty() && !"null".equalsIgnoreCase(data.get("profile_photo").getAsString().trim())) {
                        String photo = data.get("profile_photo").getAsString().trim();
                        sessionManager.setProfilePhoto(photo);
                        ImageLoaderHelper.loadImage(photo, binding.ivPresidentPicture, R.drawable.ic_member_avatar);
                    } else {
                        sessionManager.setProfilePhoto(null);
                        ImageLoaderHelper.loadImage(null, binding.ivPresidentPicture, R.drawable.ic_member_avatar);
                    }
                });
            }

            @Override
            public void onError(String error) {
                if (!isAdded() || binding == null) return;
                requireActivity().runOnUiThread(() -> refreshProfileDisplay());
            }
        });
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentPresidentProfileBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        sessionManager = SecureSessionManager.getInstance(requireContext());

        loadProfile();

        binding.ivPresidentPicture.setOnClickListener(v -> openEditProfile());
        binding.btnPresidentChangePhoto.setOnClickListener(v -> openEditProfile());
        binding.cardPresidentEditProfile.setOnClickListener(v -> openEditProfile());

        setupBiometricSetting();

        binding.cardPresidentChangePassword.setOnClickListener(v -> {
            Intent intent = new Intent(requireContext(), ChangePasswordActivity.class);
            startActivity(intent);
        });

        binding.cardPresidentLoanPortfolio.setOnClickListener(v -> {
            Intent intent = new Intent(requireContext(), PresidentLoanPortfolioActivity.class);
            startActivity(intent);
        });

        binding.cardPresidentCoopInfo.setOnClickListener(v -> {
            Intent intent = new Intent(requireContext(), PresidentCooperativeInfoActivity.class);
            startActivity(intent);
        });

        binding.cardPresidentReports.setOnClickListener(v -> {
            Intent intent = new Intent(requireContext(), PresidentReportsActivity.class);
            startActivity(intent);
        });

        binding.cardPresidentPolicies.setOnClickListener(v -> {
            Intent intent = new Intent(requireContext(), PresidentPoliciesActivity.class);
            startActivity(intent);
        });

        binding.cardPresidentSyncStatus.setOnClickListener(v -> {
            Intent intent = new Intent(requireContext(), com.example.ikimina.ui.common.SyncStatusActivity.class);
            startActivity(intent);
        });

        binding.cardPresidentLanguage.setOnClickListener(v -> {
            String current = com.example.ikimina.util.LocaleHelper.getLanguage(requireContext());
            int idx = com.example.ikimina.util.LocaleHelper.LANGUAGE_KINYARWANDA.equalsIgnoreCase(current) ? 1 : 0;
            new MaterialAlertDialogBuilder(requireContext())
                    .setTitle(com.example.ikimina.R.string.language_selector_title)
                    .setSingleChoiceItems(new String[]{
                            getString(com.example.ikimina.R.string.language_english),
                            getString(com.example.ikimina.R.string.language_kinyarwanda)
                    }, idx, (d, which) -> {
                        String chosen = which == 1 ? com.example.ikimina.util.LocaleHelper.LANGUAGE_KINYARWANDA : com.example.ikimina.util.LocaleHelper.LANGUAGE_ENGLISH;
                        d.dismiss();
                        if (!chosen.equalsIgnoreCase(current)) {
                            com.example.ikimina.util.LocaleHelper.switchLanguageAndRecreate(requireActivity(), chosen, 4);
                        }
                    })
                    .setNegativeButton(com.example.ikimina.R.string.action_cancel, null)
                    .show();
        });

        binding.btnPresidentSignOut.setOnClickListener(v -> {
            sessionManager.clearSession();
            Intent intent = new Intent(requireContext(), LoginActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            requireActivity().finishAffinity();
        });

        binding.btnProfileLogout.setOnClickListener(v -> binding.btnPresidentSignOut.performClick());
    }

    @Override
    public void onResume() {
        super.onResume();
        loadProfile();
    }

    private void setupBiometricSetting() {
        if (binding == null || binding.switchPresidentBiometric == null) return;
        boolean isEnabled = sessionManager.isBiometricEnabled();
        String registeredEmail = sessionManager.getBiometricOwnerEmail();
        String currentEmail = sessionManager.getUserEmail();
        boolean isCurrentOwner = isEnabled && currentEmail.equalsIgnoreCase(registeredEmail);

        binding.switchPresidentBiometric.setOnCheckedChangeListener(null);
        binding.switchPresidentBiometric.setChecked(isCurrentOwner);
        updateBiometricStatusText(isCurrentOwner);
        attachBiometricListener();
    }

    private void attachBiometricListener() {
        if (binding == null || binding.switchPresidentBiometric == null) return;
        binding.switchPresidentBiometric.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (isChecked) {
                triggerBiometricEnrollment();
            } else {
                sessionManager.disableBiometrics();
                updateBiometricStatusText(false);
                Toast.makeText(requireContext(), R.string.biometric_disabled_success, Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void updateBiometricStatusText(boolean isCurrentOwner) {
        if (binding.tvPresidentBiometricOwnerStatus == null) return;
        if (isCurrentOwner) {
            String ownerName = sessionManager.getBiometricOwnerName();
            String ownerRole = sessionManager.getBiometricOwnerRole();
            binding.tvPresidentBiometricOwnerStatus.setText(getString(R.string.setting_biometric_registered_desc, ownerName, ownerRole));
            binding.tvPresidentBiometricOwnerStatus.setTextColor(Color.parseColor("#1B5E20"));
        } else {
            binding.tvPresidentBiometricOwnerStatus.setText(R.string.setting_biometric_desc);
            binding.tvPresidentBiometricOwnerStatus.setTextColor(Color.parseColor("#666666"));
        }
    }

    private void triggerBiometricEnrollment() {
        final long userId = sessionManager.getUserId();
        final String email = sessionManager.getUserEmail();
        final String name = sessionManager.getUserName();
        final String role = sessionManager.getUserRole();
        final Long coopId = sessionManager.getCooperativeId();
        final String coopName = sessionManager.getCooperativeName();
        final String memberNo = sessionManager.getMemberNumber();
        final String token = sessionManager.getAuthToken();

        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
            try {
                android.hardware.biometrics.BiometricPrompt prompt = new android.hardware.biometrics.BiometricPrompt.Builder(requireContext())
                        .setTitle(getString(R.string.biometric_prompt_enroll_title))
                        .setSubtitle(name + " (" + role + ")")
                        .setDescription(getString(R.string.biometric_prompt_enroll_subtitle))
                        .setNegativeButton(getString(R.string.action_cancel), requireActivity().getMainExecutor(), (dialog, which) -> {
                            binding.switchPresidentBiometric.setOnCheckedChangeListener(null);
                            binding.switchPresidentBiometric.setChecked(false);
                            attachBiometricListener();
                        })
                        .build();

                prompt.authenticate(new android.os.CancellationSignal(), requireActivity().getMainExecutor(), new android.hardware.biometrics.BiometricPrompt.AuthenticationCallback() {
                    @Override
                    public void onAuthenticationSucceeded(android.hardware.biometrics.BiometricPrompt.AuthenticationResult result) {
                        super.onAuthenticationSucceeded(result);
                        completeEnrollment(userId, email, name, role, coopId, coopName, memberNo, token);
                    }

                    @Override
                    public void onAuthenticationFailed() {
                        super.onAuthenticationFailed();
                        Toast.makeText(requireContext(), "Fingerprint not recognized", Toast.LENGTH_SHORT).show();
                    }

                    @Override
                    public void onAuthenticationError(int errorCode, CharSequence errString) {
                        super.onAuthenticationError(errorCode, errString);
                        showFallbackEnrollmentDialog(userId, email, name, role, coopId, coopName, memberNo, token);
                    }
                });
                return;
            } catch (Exception ignored) {
                showFallbackEnrollmentDialog(userId, email, name, role, coopId, coopName, memberNo, token);
                return;
            }
        }
        showFallbackEnrollmentDialog(userId, email, name, role, coopId, coopName, memberNo, token);
    }

    private void showFallbackEnrollmentDialog(long userId, String email, String name, String role,
                                              Long coopId, String coopName, String memberNo, String token) {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.biometric_prompt_enroll_title)
                .setIcon(R.drawable.ic_fingerprint)
                .setMessage("Register fingerprint sensor match to link account:\n\n• " + name + "\n• Role: " + role + "\n• Email: " + email)
                .setPositiveButton("Verify & Link", (dialog, which) -> {
                    completeEnrollment(userId, email, name, role, coopId, coopName, memberNo, token);
                })
                .setNegativeButton(R.string.action_cancel, (dialog, which) -> {
                    binding.switchPresidentBiometric.setOnCheckedChangeListener(null);
                    binding.switchPresidentBiometric.setChecked(false);
                    attachBiometricListener();
                })
                .show();
    }

    private void completeEnrollment(long userId, String email, String name, String role,
                                    Long coopId, String coopName, String memberNo, String token) {
        sessionManager.registerBiometricOwner(userId, email, name, role, coopId, coopName, memberNo, token);
        binding.switchPresidentBiometric.setOnCheckedChangeListener(null);
        binding.switchPresidentBiometric.setChecked(true);
        updateBiometricStatusText(true);
        attachBiometricListener();
        Toast.makeText(requireContext(), getString(R.string.biometric_enrolled_success, name, role), Toast.LENGTH_SHORT).show();
    }
}

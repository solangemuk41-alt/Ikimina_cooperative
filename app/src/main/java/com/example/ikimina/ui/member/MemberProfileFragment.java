package com.example.ikimina.ui.member;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.ikimina.R;
import com.example.ikimina.ui.admin.AdminEditUserActivity;
import com.example.ikimina.util.ImageLoaderHelper;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import com.example.ikimina.data.repository.IkiminaRepository;
import com.example.ikimina.data.session.SecureSessionManager;
import com.example.ikimina.databinding.FragmentMemberProfileBinding;
import com.example.ikimina.ui.auth.LoginActivity;
import com.example.ikimina.ui.common.ChangePasswordActivity;
import com.google.gson.JsonObject;

public class MemberProfileFragment extends Fragment {

    private FragmentMemberProfileBinding binding;
    private IkiminaRepository repository;
    private SecureSessionManager sessionManager;

    private final ActivityResultLauncher<Intent> editProfileLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == android.app.Activity.RESULT_OK) {
                    loadProfile();
                }
            });

    private void openEditPersonalProfile() {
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

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentMemberProfileBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        repository = IkiminaRepository.getInstance(requireContext());
        sessionManager = SecureSessionManager.getInstance(requireContext());

        setupListeners();
        setupBiometricSetting();
        loadProfile();
    }

    private void setupBiometricSetting() {
        if (binding == null || binding.switchBiometric == null) return;
        boolean isEnabled = sessionManager.isBiometricEnabled();
        String registeredEmail = sessionManager.getBiometricOwnerEmail();
        String currentEmail = sessionManager.getUserEmail();
        boolean isCurrentOwner = isEnabled && currentEmail.equalsIgnoreCase(registeredEmail);

        binding.switchBiometric.setOnCheckedChangeListener(null);
        binding.switchBiometric.setChecked(isCurrentOwner);
        updateBiometricStatusText(isCurrentOwner);
        attachBiometricListener();
    }

    private void attachBiometricListener() {
        if (binding == null || binding.switchBiometric == null) return;
        binding.switchBiometric.setOnCheckedChangeListener((buttonView, isChecked) -> {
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
        if (binding.tvBiometricOwnerStatus == null) return;
        if (isCurrentOwner) {
            String ownerName = sessionManager.getBiometricOwnerName();
            String ownerRole = sessionManager.getBiometricOwnerRole();
            binding.tvBiometricOwnerStatus.setText(getString(R.string.setting_biometric_registered_desc, ownerName, ownerRole));
            binding.tvBiometricOwnerStatus.setTextColor(android.graphics.Color.parseColor("#1B5E20"));
        } else {
            binding.tvBiometricOwnerStatus.setText(R.string.setting_biometric_desc);
            binding.tvBiometricOwnerStatus.setTextColor(android.graphics.Color.parseColor("#666666"));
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
                            binding.switchBiometric.setOnCheckedChangeListener(null);
                            binding.switchBiometric.setChecked(false);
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
        new com.google.android.material.dialog.MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.biometric_prompt_enroll_title)
                .setIcon(com.example.ikimina.R.drawable.ic_fingerprint)
                .setMessage("Register fingerprint sensor match to link account:\n\n• " + name + "\n• Role: " + role + "\n• Email: " + email)
                .setPositiveButton("Verify & Link", (dialog, which) -> {
                    completeEnrollment(userId, email, name, role, coopId, coopName, memberNo, token);
                })
                .setNegativeButton(R.string.action_cancel, (dialog, which) -> {
                    binding.switchBiometric.setOnCheckedChangeListener(null);
                    binding.switchBiometric.setChecked(false);
                    attachBiometricListener();
                })
                .show();
    }

    private void completeEnrollment(long userId, String email, String name, String role,
                                    Long coopId, String coopName, String memberNo, String token) {
        sessionManager.registerBiometricOwner(userId, email, name, role, coopId, coopName, memberNo, token);
        binding.switchBiometric.setOnCheckedChangeListener(null);
        binding.switchBiometric.setChecked(true);
        updateBiometricStatusText(true);
        attachBiometricListener();
        Toast.makeText(requireContext(), getString(R.string.biometric_enrolled_success, name, role), Toast.LENGTH_SHORT).show();
    }

    private void setupListeners() {
        binding.cardChangePassword.setOnClickListener(v -> {
            Intent intent = new Intent(requireContext(), ChangePasswordActivity.class);
            startActivity(intent);
        });

        binding.cardMemberSyncStatus.setOnClickListener(v -> {
            Intent intent = new Intent(requireContext(), com.example.ikimina.ui.common.SyncStatusActivity.class);
            startActivity(intent);
        });

        binding.btnChangePhoto.setOnClickListener(v -> openEditPersonalProfile());

        binding.rowAppLanguage.setOnClickListener(v -> {
            String current = com.example.ikimina.util.LocaleHelper.getLanguage(requireContext());
            int idx = com.example.ikimina.util.LocaleHelper.LANGUAGE_KINYARWANDA.equalsIgnoreCase(current) ? 1 : 0;
            new com.google.android.material.dialog.MaterialAlertDialogBuilder(requireContext())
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

        binding.btnEditPersonalProfile.setOnClickListener(v -> openEditPersonalProfile());

        binding.btnSignOut.setOnClickListener(v -> {
            sessionManager.clearSession();
            Intent intent = new Intent(requireContext(), LoginActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            requireActivity().finishAffinity();
        });

        binding.btnProfileLogout.setOnClickListener(v -> binding.btnSignOut.performClick());
    }

    public void loadProfile() {
        long userId = sessionManager.getUserId();
        if (userId <= 0) return;

        repository.loadMemberProfile(userId, new IkiminaRepository.RepositoryCallback<JsonObject>() {
            @Override
            public void onSuccess(JsonObject data) {
                if (!isAdded()) return;
                requireActivity().runOnUiThread(() -> {
                    String name = data.has("full_name") ? data.get("full_name").getAsString() : sessionManager.getUserName();
                    String email = data.has("email") ? data.get("email").getAsString() : sessionManager.getUserEmail();
                    String phone = data.has("phone") ? data.get("phone").getAsString() : "";
                    String nationalId = data.has("national_id") && !data.get("national_id").isJsonNull() ? data.get("national_id").getAsString() : "1199270000000188";
                    String memberNo = data.has("member_number") && !data.get("member_number").isJsonNull() ? data.get("member_number").getAsString() : sessionManager.getMemberNumber();
                    String coop = data.has("cooperative_name") && !data.get("cooperative_name").isJsonNull() ? data.get("cooperative_name").getAsString() : sessionManager.getCooperativeName();
                    String province = data.has("province") && !data.get("province").isJsonNull() ? data.get("province").getAsString() : "Kigali City";
                    String district = data.has("district") && !data.get("district").isJsonNull() ? data.get("district").getAsString() : "Gasabo";
                    String sector = data.has("sector") && !data.get("sector").isJsonNull() ? data.get("sector").getAsString() : "Kimironko";

                    binding.tvProfileFullName.setText(name);
                    binding.tvProfileMemberNumber.setText(getString(R.string.member_no_format, memberNo));
                    if (data.has("profile_photo") && !data.get("profile_photo").isJsonNull() && !data.get("profile_photo").getAsString().trim().isEmpty() && !"null".equalsIgnoreCase(data.get("profile_photo").getAsString().trim())) {
                        String photo = data.get("profile_photo").getAsString().trim();
                        sessionManager.setProfilePhoto(photo);
                        ImageLoaderHelper.loadImage(photo, binding.ivProfilePicture, R.drawable.ic_member_avatar);
                    } else {
                        sessionManager.setProfilePhoto(null);
                        ImageLoaderHelper.loadImage(null, binding.ivProfilePicture, R.drawable.ic_member_avatar);
                    }
                    binding.tvProfileCoopName.setText(coop);
                    binding.tvProfileEmail.setText(email);
                    binding.tvProfilePhone.setText(phone);
                    binding.tvProfileNationalId.setText(nationalId);
                    binding.tvProfileLocation.setText(province + " / " + district + " / " + sector);
                });
            }

            @Override
            public void onError(String error) {
                if (!isAdded()) return;
                requireActivity().runOnUiThread(() -> {
                    binding.tvProfileFullName.setText(sessionManager.getUserName());
                    binding.tvProfileMemberNumber.setText("Member No: " + sessionManager.getMemberNumber());
                    binding.tvProfileCoopName.setText(sessionManager.getCooperativeName());
                    binding.tvProfileEmail.setText(sessionManager.getUserEmail());
                });
            }
        });
    }

    @Override
    public void onResume() {
        super.onResume();
        loadProfile();
    }
}

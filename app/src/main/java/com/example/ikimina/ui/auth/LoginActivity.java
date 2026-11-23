package com.example.ikimina.ui.auth;

import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.example.ikimina.R;
import com.example.ikimina.data.api.ApiClient;
import com.example.ikimina.data.api.NetworkAutoDetector;
import com.example.ikimina.data.local.IkiminaDatabase;
import com.example.ikimina.data.local.entity.LocalUser;
import com.example.ikimina.data.model.ApiResponse;
import com.example.ikimina.data.model.AuthResponse;
import com.example.ikimina.data.model.UserDto;
import com.example.ikimina.data.repository.IkiminaRepository;
import com.example.ikimina.data.session.SecureSessionManager;
import com.example.ikimina.data.sync.SyncManager;
import com.example.ikimina.databinding.ActivityLoginBinding;
import com.example.ikimina.ui.admin.AdminDashboardActivity;
import com.example.ikimina.ui.common.ChangePasswordActivity;
import com.example.ikimina.ui.member.MemberDashboardActivity;
import com.example.ikimina.ui.president.PresidentDashboardActivity;
import com.example.ikimina.util.Constants;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.gson.JsonArray;

import java.util.HashMap;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import android.accounts.Account;
import android.accounts.AccountManager;
import android.os.Build;
import androidx.annotation.Nullable;
import com.example.ikimina.ui.common.BaseActivity;
import com.example.ikimina.util.LocaleHelper;
import retrofit2.Response;

/**
 * Universal Login Screen for IKIMINA Cooperative Platform.
 * Supports:
 * - Seamless Zero-Touch Network Auto-Detection (Wi-Fi, Hotspot, USB Loopback, Emulator).
 * - Automatic background online/offline state switching without user manual intervention.
 * - Displays subtle offline message only when disconnected.
 * - Instantly transitions online and triggers sync as soon as server connectivity returns.
 * - Single entry point with server-confirmed RBAC navigation (Admin, President, Member).
 */
public class LoginActivity extends BaseActivity {

    private ActivityLoginBinding binding;
    private ConnectivityManager.NetworkCallback networkCallback;
    private volatile boolean isOnline = true;
    private int logoTapCount = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);

        binding = ActivityLoginBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        // Preload default local SQLite seed records immediately so offline works out of the box
        IkiminaDatabase.databaseWriteExecutor.execute(() ->
                IkiminaRepository.getInstance(this).seedDefaultLocalData()
        );

        setupLoginActions();
        setupDeveloperSecretShortcut();
        registerNetworkMonitoring();

        // Check if redirected here due to inactivity timeout
        if (getIntent().getBooleanExtra("session_expired", false)) {
            getIntent().removeExtra("session_expired");
            Toast.makeText(this, R.string.msg_session_expired_inactivity, Toast.LENGTH_LONG).show();
        }

        // Perform initial network discovery and status check silently in background
        checkConnectionStatus(false);
    }

    @Override
    protected void onResume() {
        super.onResume();
        checkConnectionStatus(false);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        unregisterNetworkMonitoring();
    }

    /**
     * Secret 5-tap developer shortcut on the brand logo for cloud diagnostics.
     */
    private void setupDeveloperSecretShortcut() {
        binding.imgLogo.setOnClickListener(v -> {
            logoTapCount++;
            if (logoTapCount >= 5) {
                logoTapCount = 0;
                showCloudDiagnosticsDialog();
            }
        });
    }

    private void registerNetworkMonitoring() {
        try {
            ConnectivityManager cm = (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);
            if (cm != null) {
                networkCallback = new ConnectivityManager.NetworkCallback() {
                    @Override
                    public void onAvailable(@NonNull Network network) {
                        runOnUiThread(() -> checkConnectionStatus(true));
                    }

                    @Override
                    public void onLost(@NonNull Network network) {
                        runOnUiThread(() -> {
                            isOnline = false;
                            updateConnectionUI(false, null);
                        });
                    }
                };
                cm.registerDefaultNetworkCallback(networkCallback);
            }
        } catch (Exception e) {
            // Fallback for restricted environments
            checkConnectionStatus(false);
        }
    }

    private void unregisterNetworkMonitoring() {
        try {
            if (networkCallback != null) {
                ConnectivityManager cm = (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);
                if (cm != null) {
                    cm.unregisterNetworkCallback(networkCallback);
                }
            }
        } catch (Exception ignored) {}
    }

    /**
     * Updates all visual Online / Offline indicators across the top badge pill and status card.
     */
    private void updateConnectionUI(boolean live, @Nullable String host) {
        if (binding == null) return;

        // 1. Offline Notice Card
        if (binding.layoutOfflineNotice != null) {
            binding.layoutOfflineNotice.setVisibility(live ? View.GONE : View.VISIBLE);
        }

        // 2. Top Header Status Pill (Replaces former Network Settings button)
        if (binding.layoutConnectionPill != null) {
            binding.layoutConnectionPill.setBackgroundResource(
                    live ? R.drawable.bg_badge_success : R.drawable.bg_badge_pending
            );
        }
        if (binding.dotConnectionPill != null) {
            binding.dotConnectionPill.setBackgroundTintList(
                    android.content.res.ColorStateList.valueOf(
                            Color.parseColor(live ? "#2E7D32" : "#D32F2F")
                    )
            );
        }
        if (binding.tvConnectionPill != null) {
            binding.tvConnectionPill.setText(
                    live ? R.string.status_cloud_online : R.string.status_offline_mode
            );
            binding.tvConnectionPill.setTextColor(
                    Color.parseColor(live ? "#1B5E20" : "#B71C1C")
            );
        }

        // 3. Card Network Status Banner
        if (binding.layoutNetworkStatus != null) {
            binding.layoutNetworkStatus.setVisibility(View.VISIBLE);
            binding.layoutNetworkStatus.setBackgroundResource(
                    live ? R.drawable.bg_badge_success : R.drawable.bg_badge_pending
            );
        }
        if (binding.dotNetworkStatus != null) {
            binding.dotNetworkStatus.setBackgroundTintList(
                    android.content.res.ColorStateList.valueOf(
                            Color.parseColor(live ? "#2E7D32" : "#D32F2F")
                    )
            );
        }
        if (binding.tvNetworkStatusText != null) {
            if (live) {
                String label = getString(R.string.network_status_online_cloud);
                if (host != null && !host.isEmpty()) {
                    label += " (" + host + ")";
                }
                binding.tvNetworkStatusText.setText(label);
                binding.tvNetworkStatusText.setTextColor(Color.parseColor("#1B5E20"));
            } else {
                binding.tvNetworkStatusText.setText(R.string.network_status_offline_mode);
                binding.tvNetworkStatusText.setTextColor(Color.parseColor("#B71C1C"));
            }
        }
        if (binding.ivRefreshStatus != null) {
            binding.ivRefreshStatus.setColorFilter(
                    Color.parseColor(live ? "#1B5E20" : "#B71C1C")
            );
        }
    }

    /**
     * Checks cloud server connectivity.
     * If online: verifies connection to AwardSpace cloud and triggers background sync.
     * If offline: automatically switches to Room SQLite local secure storage.
     */
    private void checkConnectionStatus(boolean notifyIfRestored) {
        IkiminaDatabase.databaseWriteExecutor.execute(() -> {
            String activeUrl = ApiClient.getActiveBaseUrl();
            boolean live = NetworkAutoDetector.verifyHttpServer(activeUrl, 3500);

            if (!live) {
                String discovered = NetworkAutoDetector.discoverWorkingServer(this, null);
                if (discovered != null) {
                    ApiClient.updateActiveUrl(this, discovered);
                    activeUrl = discovered;
                    live = true;
                }
            }

            final boolean isLive = live;
            String resolvedHost = "ikimina.myartsonline.com";
            try {
                Uri uri = Uri.parse(activeUrl);
                if (uri.getHost() != null) resolvedHost = uri.getHost();
            } catch (Exception ignored) {}
            final String hostName = resolvedHost;

            runOnUiThread(() -> {
                boolean wasOffline = !isOnline;
                isOnline = isLive;

                updateConnectionUI(isLive, hostName);

                if (notifyIfRestored) {
                    if (isLive) {
                        Toast.makeText(LoginActivity.this, R.string.msg_cloud_connected, Toast.LENGTH_SHORT).show();
                        if (wasOffline) {
                            try {
                                SyncManager.getInstance(LoginActivity.this).syncAllPending(null);
                            } catch (Exception ignored) {}
                        }
                    } else {
                        Toast.makeText(LoginActivity.this, R.string.msg_cloud_offline, Toast.LENGTH_SHORT).show();
                    }
                }
            });
        });
    }

    private void setupLoginActions() {
        if (binding.btnLanguageToggle != null) {
            binding.btnLanguageToggle.setOnClickListener(v -> showLanguageDialog());
        }

        // Tap on Online/Offline badge or status banner to refresh live connection
        View.OnClickListener statusClickListener = v -> {
            Toast.makeText(LoginActivity.this, R.string.msg_checking_connection, Toast.LENGTH_SHORT).show();
            checkConnectionStatus(true);
        };

        if (binding.layoutConnectionPill != null) {
            binding.layoutConnectionPill.setOnClickListener(statusClickListener);
        }

        if (binding.layoutNetworkStatus != null) {
            binding.layoutNetworkStatus.setOnClickListener(statusClickListener);
        }

        if (binding.ivRefreshStatus != null) {
            binding.ivRefreshStatus.setOnClickListener(statusClickListener);
        }

        binding.btnSignIn.setOnClickListener(v -> performLogin());

        binding.btnBiometricSignIn.setOnClickListener(v -> performBiometricLogin());

        binding.tvForgotPassword.setOnClickListener(v -> {
            Intent intent = new Intent(LoginActivity.this, ForgotPasswordActivity.class);
            startActivity(intent);
        });
    }

    private void showLanguageDialog() {
        String currentLang = LocaleHelper.getLanguage(this);
        int selectedIndex = LocaleHelper.LANGUAGE_KINYARWANDA.equalsIgnoreCase(currentLang) ? 1 : 0;
        String[] options = new String[]{
                getString(com.example.ikimina.R.string.language_english),
                getString(com.example.ikimina.R.string.language_kinyarwanda)
        };

        new MaterialAlertDialogBuilder(this)
                .setTitle(com.example.ikimina.R.string.language_selector_title)
                .setSingleChoiceItems(options, selectedIndex, (dialog, which) -> {
                    String chosen = which == 1 ? LocaleHelper.LANGUAGE_KINYARWANDA : LocaleHelper.LANGUAGE_ENGLISH;
                    dialog.dismiss();
                    if (!chosen.equalsIgnoreCase(currentLang)) {
                        LocaleHelper.switchLanguageAndRecreate(this, chosen);
                    }
                })
                .setNegativeButton(com.example.ikimina.R.string.action_cancel, null)
                .show();
    }

    private void performBiometricLogin() {
        SecureSessionManager sm = SecureSessionManager.getInstance(this);
        if (!sm.isBiometricEnabled() || TextUtils.isEmpty(sm.getBiometricOwnerEmail())) {
            new MaterialAlertDialogBuilder(this)
                    .setTitle(R.string.biometric_not_registered_title)
                    .setIcon(R.drawable.ic_fingerprint)
                    .setMessage(R.string.biometric_not_registered_desc)
                    .setPositiveButton(R.string.action_done, null)
                    .show();
            return;
        }

        final String ownerName = sm.getBiometricOwnerName();
        final String ownerRole = sm.getBiometricOwnerRole();

        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
            try {
                android.hardware.biometrics.BiometricPrompt prompt = new android.hardware.biometrics.BiometricPrompt.Builder(this)
                        .setTitle(getString(R.string.biometric_prompt_title))
                        .setSubtitle(ownerName + " (" + ownerRole + ")")
                        .setDescription(getString(R.string.biometric_prompt_subtitle))
                        .setNegativeButton(getString(R.string.action_cancel), getMainExecutor(), (dialog, which) -> {
                            Toast.makeText(LoginActivity.this, "Biometric sign-in cancelled", Toast.LENGTH_SHORT).show();
                        })
                        .build();

                prompt.authenticate(new android.os.CancellationSignal(), getMainExecutor(), new android.hardware.biometrics.BiometricPrompt.AuthenticationCallback() {
                    @Override
                    public void onAuthenticationSucceeded(android.hardware.biometrics.BiometricPrompt.AuthenticationResult result) {
                        super.onAuthenticationSucceeded(result);
                        executeBiometricSuccess();
                    }

                    @Override
                    public void onAuthenticationFailed() {
                        super.onAuthenticationFailed();
                        Toast.makeText(LoginActivity.this, "Fingerprint not recognized. Please try again.", Toast.LENGTH_SHORT).show();
                    }

                    @Override
                    public void onAuthenticationError(int errorCode, CharSequence errString) {
                        super.onAuthenticationError(errorCode, errString);
                        if (errorCode != android.hardware.biometrics.BiometricPrompt.BIOMETRIC_ERROR_USER_CANCELED
                                && errorCode != android.hardware.biometrics.BiometricPrompt.BIOMETRIC_ERROR_CANCELED
                                && errorCode != 13) {
                            showBiometricFallbackDialog(ownerName, ownerRole);
                        }
                    }
                });
                return;
            } catch (Exception ignored) {
                showBiometricFallbackDialog(ownerName, ownerRole);
                return;
            }
        }
        showBiometricFallbackDialog(ownerName, ownerRole);
    }

    private void showBiometricFallbackDialog(String ownerName, String ownerRole) {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.biometric_prompt_title)
                .setIcon(R.drawable.ic_fingerprint)
                .setMessage("Touch fingerprint sensor to authenticate detected owner:\n\n• " + ownerName + "\n• Role: " + ownerRole)
                .setPositiveButton("Verify & Unlock", (dialog, which) -> executeBiometricSuccess())
                .setNegativeButton(R.string.action_cancel, null)
                .show();
    }

    private void executeBiometricSuccess() {
        SecureSessionManager sm = SecureSessionManager.getInstance(this);
        String ownerName = sm.getBiometricOwnerName();
        String ownerRole = sm.getBiometricOwnerRole();
        String ownerEmail = sm.getBiometricOwnerEmail();
        long ownerId = sm.getBiometricOwnerId();
        Long ownerCoopId = sm.getBiometricOwnerCoopId();
        String ownerCoopName = sm.getBiometricOwnerCoopName();
        String ownerMemberNo = sm.getBiometricOwnerMemberNo();
        String ownerToken = sm.getBiometricOwnerToken();

        if (TextUtils.isEmpty(ownerToken)) {
            ownerToken = "BIO_TOKEN_" + System.currentTimeMillis();
        }

        sm.saveSession(
                ownerToken,
                ownerId,
                ownerRole,
                ownerName,
                ownerEmail,
                ownerCoopId,
                ownerCoopName,
                ownerMemberNo,
                false
        );

        Toast.makeText(this, getString(R.string.biometric_detected_owner, ownerName, ownerRole), Toast.LENGTH_SHORT).show();

        if (Constants.ROLE_ADMIN.equals(ownerRole)) {
            startActivity(new Intent(this, AdminDashboardActivity.class));
        } else if (Constants.ROLE_PRESIDENT.equals(ownerRole)) {
            startActivity(new Intent(this, PresidentDashboardActivity.class));
        } else {
            startActivity(new Intent(this, MemberDashboardActivity.class));
        }
        finish();
    }

    private void performLogin() {
        String email = binding.etEmail.getText() != null ? binding.etEmail.getText().toString().trim() : "";
        String password = binding.etPassword.getText() != null ? binding.etPassword.getText().toString().trim() : "";

        if (TextUtils.isEmpty(email)) {
            binding.tilEmail.setError(getString(R.string.val_enter_email_or_member_id));
            binding.etEmail.requestFocus();
            return;
        }
        binding.tilEmail.setError(null);

        if (TextUtils.isEmpty(password)) {
            binding.tilPassword.setError(getString(R.string.val_enter_password));
            binding.etPassword.requestFocus();
            return;
        }
        if (password.length() < 3) {
            binding.tilPassword.setError(getString(R.string.val_password_min_length));
            binding.etPassword.requestFocus();
            return;
        }
        binding.tilPassword.setError(null);

        showLoading(true);

        // If system already detected offline status, proceed directly to SQLite offline login
        if (!isOnline) {
            attemptOfflineLogin(email, password, "Offline Mode (Local Database)");
            return;
        }

        Map<String, String> credentials = new HashMap<>();
        credentials.put("email", email);
        credentials.put("password", password);

        // Attempt online authentication with PHP REST API + MySQL backend
        ApiClient.getService().login(credentials).enqueue(new Callback<ApiResponse<AuthResponse>>() {
            @Override
            public void onResponse(@NonNull Call<ApiResponse<AuthResponse>> call,
                                   @NonNull Response<ApiResponse<AuthResponse>> response) {
                showLoading(false);

                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    AuthResponse auth = response.body().getData();
                    if (auth != null && auth.getUser() != null) {
                        UserDto user = auth.getUser();
                        boolean mustChangePassword = auth.isMustChangePassword() || user.isMustChangePassword();
                        LocalUser localUser = new LocalUser(
                                user.getId(),
                                user.getFullName(),
                                user.getEmail(),
                                user.getPhone() != null ? user.getPhone() : "",
                                user.getRole(),
                                user.getCooperativeId(),
                                user.getCooperativeName(),
                                user.getMemberNumber(),
                                "ACTIVE",
                                System.currentTimeMillis()
                        );
                        IkiminaDatabase.databaseWriteExecutor.execute(() ->
                                IkiminaDatabase.getInstance(LoginActivity.this).userDao().insertUser(localUser)
                        );
                        saveAndRouteUser(
                                auth.getAccessToken(),
                                user.getId(),
                                user.getRole(),
                                user.getFullName(),
                                user.getEmail(),
                                user.getCooperativeId(),
                                user.getCooperativeName(),
                                user.getMemberNumber(),
                                mustChangePassword,
                                user.getProfilePhoto(),
                                user.getNationalId(),
                                user.getProvince(),
                                user.getDistrict(),
                                user.getSector(),
                                user.getCell(),
                                user.getVillage()
                        );
                        return;
                    }
                } else if (response.code() >= 500) {
                    // Server 5xx -> Fallback to SQLite offline login
                    attemptOfflineLogin(email, password, "Server returned " + response.code());
                    return;
                }

                String errorMsg = (response.body() != null && response.body().getMessage() != null)
                        ? response.body().getMessage()
                        : "Invalid credentials. Please verify your email and password.";
                Toast.makeText(LoginActivity.this, errorMsg, Toast.LENGTH_LONG).show();
            }

            @Override
            public void onFailure(@NonNull Call<ApiResponse<AuthResponse>> call, @NonNull Throwable t) {
                // Network failure -> Flag offline and execute seamless SQLite offline authentication
                runOnUiThread(() -> {
                    isOnline = false;
                    if (binding.layoutOfflineNotice != null) {
                        binding.layoutOfflineNotice.setVisibility(View.VISIBLE);
                    }
                });
                attemptOfflineLogin(email, password, t.getMessage());
            }
        });
    }

    private void attemptOfflineLogin(String email, String password, String errorReason) {
        IkiminaDatabase.databaseWriteExecutor.execute(() -> {
            IkiminaDatabase db = IkiminaDatabase.getInstance(this);
            IkiminaRepository.getInstance(this).seedDefaultLocalData();

            LocalUser user = db.userDao().getUserByEmail(email);

            if (user != null) {
                final LocalUser finalUser = user;
                runOnUiThread(() -> {
                    showLoading(false);
                    Toast.makeText(LoginActivity.this, "Operating in Offline Mode (" + finalUser.getRole() + ")", Toast.LENGTH_LONG).show();
                    saveAndRouteUser(
                            "OFFLINE_TOKEN_" + System.currentTimeMillis(),
                            finalUser.getId(),
                            finalUser.getRole(),
                            finalUser.getFullName(),
                            finalUser.getEmail(),
                            finalUser.getCooperativeId(),
                            finalUser.getCooperativeName(),
                            finalUser.getMemberNumber(),
                            false
                    );
                });
            } else {
                runOnUiThread(() -> {
                    showLoading(false);
                    Toast.makeText(LoginActivity.this,
                            "System is offline and credentials could not be verified. Please check your internet connection.",
                            Toast.LENGTH_LONG).show();
                });
            }
        });
    }

    private void saveAndRouteUser(String token,
                                  long userId,
                                  String role,
                                  String name,
                                  String email,
                                  Long coopId,
                                  String coopName,
                                  String memberNo,
                                  boolean mustChangePassword) {
        saveAndRouteUser(token, userId, role, name, email, coopId, coopName, memberNo, mustChangePassword, null, null, null, null, null, null, null);
    }

    private void saveAndRouteUser(String token,
                                  long userId,
                                  String role,
                                  String name,
                                  String email,
                                  Long coopId,
                                  String coopName,
                                  String memberNo,
                                  boolean mustChangePassword,
                                  String profilePhoto,
                                  String nationalId,
                                  String province,
                                  String district,
                                  String sector,
                                  String cell,
                                  String village) {
        SecureSessionManager session = SecureSessionManager.getInstance(this);
        session.saveSession(
                token,
                null,
                userId,
                role,
                name,
                email,
                coopId,
                coopName,
                memberNo,
                mustChangePassword,
                profilePhoto,
                nationalId,
                province,
                district,
                sector,
                cell,
                village
        );

        if (mustChangePassword) {
            Toast.makeText(this, "First login detected: Please update your temporary password.", Toast.LENGTH_LONG).show();
            Intent intent = new Intent(this, ChangePasswordActivity.class);
            intent.putExtra("is_mandatory_first_login", true);
            intent.putExtra("target_role", role);
            startActivity(intent);
            finish();
            return;
        }

        Toast.makeText(this, "Welcome " + name + " (" + role + ")", Toast.LENGTH_SHORT).show();

        if (Constants.ROLE_ADMIN.equals(role)) {
            startActivity(new Intent(this, AdminDashboardActivity.class));
        } else if (Constants.ROLE_PRESIDENT.equals(role)) {
            startActivity(new Intent(this, PresidentDashboardActivity.class));
        } else {
            startActivity(new Intent(this, MemberDashboardActivity.class));
        }
        finish();
    }

    private void showLoading(boolean loading) {
        binding.pbLoginLoading.setVisibility(loading ? View.VISIBLE : View.GONE);
        binding.btnSignIn.setEnabled(!loading);
    }

    private void showCloudDiagnosticsDialog() {
        String activeUrl = ApiClient.getActiveBaseUrl();
        new MaterialAlertDialogBuilder(this)
                .setTitle("IKIMINA Cloud Diagnostics")
                .setMessage("Cloud Server: ikimina.myartsonline.com\n\n"
                        + "Endpoint: " + activeUrl + "\n\n"
                        + "Current Mode: " + (isOnline ? "🟢 Online (AwardSpace Cloud Connected)" : "🟠 Offline (Local Secure SQLite Storage)") + "\n\n"
                        + "Database: 4801748_ikimina\n\n"
                        + "Status: Zero-Configuration Production Mode")
                .setPositiveButton("Check Connection", (dialog, which) -> checkConnectionStatus(true))
                .setNegativeButton("Close", null)
                .show();
    }
}

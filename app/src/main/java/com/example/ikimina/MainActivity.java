package com.example.ikimina;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.ikimina.databinding.ActivityMainBinding;
import com.example.ikimina.ui.common.BaseActivity;
import com.example.ikimina.databinding.DialogLogoutConfirmationBinding;
import com.example.ikimina.ui.admin.AdminDashboardActivity;
import com.example.ikimina.ui.auth.LoginActivity;
import com.example.ikimina.ui.member.MemberDashboardActivity;
import com.example.ikimina.ui.president.PresidentDashboardActivity;
import com.example.ikimina.util.Constants;
import com.example.ikimina.util.ThemeHelper;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

/**
 * Main Activity for IKIMINA Cooperative.
 * Serves as the interactive Phase 1 architecture verification hub:
 * - Dynamic preview of the three core user roles (Member, President, Admin)
 * - ViewBinding integration
 * - Adaptive layout rendering (Phone vs Tablet sw600dp)
 * - Dynamic theme customization (Light / Dark / Follow System)
 * - BiometricPrompt integration for member security
 * - Universal Logout confirmation modal based on Figma Screen 05
 */
public class MainActivity extends BaseActivity {

    private ActivityMainBinding binding;
    private String selectedRole = Constants.ROLE_MEMBER;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);

        // ViewBinding inflation
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        // Apply system bar insets
        ViewCompat.setOnApplyWindowInsetsListener(binding.getRoot(), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        setupDeviceModeIndicator();
        setupRoleSelector();
        setupDashboardLauncher();
        setupThemeControls();
        setupLogoutDialogPreview();
    }

    private void setupDeviceModeIndicator() {
        boolean isTablet = getResources().getDimension(R.dimen.is_tablet) > 0.5f;
        String modeText = isTablet ? "TABLET ADAPTIVE LAYOUT (sw600dp+)" : "PHONE RESPONSIVE LAYOUT";
        if (binding.tvDeviceModeBadge != null) {
            binding.tvDeviceModeBadge.setText(modeText);
        }
    }

    private void setupRoleSelector() {
        binding.btnRoleMember.setOnClickListener(v -> selectRole(Constants.ROLE_MEMBER));
        binding.btnRolePresident.setOnClickListener(v -> selectRole(Constants.ROLE_PRESIDENT));
        binding.btnRoleAdmin.setOnClickListener(v -> selectRole(Constants.ROLE_ADMIN));

        // Default to Member role
        selectRole(Constants.ROLE_MEMBER);
    }

    private void selectRole(String role) {
        this.selectedRole = role;

        // Visual button state update
        binding.btnRoleMember.setAlpha(Constants.ROLE_MEMBER.equals(role) ? 1.0f : 0.65f);
        binding.btnRolePresident.setAlpha(Constants.ROLE_PRESIDENT.equals(role) ? 1.0f : 0.65f);
        binding.btnRoleAdmin.setAlpha(Constants.ROLE_ADMIN.equals(role) ? 1.0f : 0.65f);

        switch (role) {
            case Constants.ROLE_ADMIN:
                binding.tvRolePreviewTitle.setText("Admin Platform Governance Architecture");
                binding.tvRolePreviewSubtitle.setText("Multi-cooperative administration, registration lifecycle & audit trails.");
                binding.ivStat1Icon.setImageResource(R.drawable.ic_dashboard);
                binding.tvStat1.setText("Cooperatives: 12 Registered (11 Active, 1 Under Review)");
                binding.ivStat2Icon.setImageResource(R.drawable.ic_users);
                binding.tvStat2.setText("Total Platform Members: 1,480 Registered Across Cooperatives");
                binding.ivStat3Icon.setImageResource(R.drawable.ic_check_green);
                binding.tvStat3.setText("Add Cooperative: 7-Step Registration Workflow & Document Verification");
                binding.ivStat4Icon.setImageResource(R.drawable.ic_shield);
                binding.tvStat4.setText("Governance: President Assignment, Security Logs & System Health");
                break;

            case Constants.ROLE_PRESIDENT:
                binding.tvRolePreviewTitle.setText("President Dashboard Architecture");
                binding.tvRolePreviewSubtitle.setText("Assigned: Abadahemuka Savings Coop • Approvals, members & liquidity.");
                binding.ivStat1Icon.setImageResource(R.drawable.ic_users);
                binding.tvStat1.setText("Total Members: 248 Active Members (Roster Directory)");
                binding.ivStat2Icon.setImageResource(R.drawable.ic_savings);
                binding.tvStat2.setText("Confirmed Liquidity: 48,250,000 RWF Treasury Reserves");
                binding.ivStat3Icon.setImageResource(R.drawable.ic_dashboard);
                binding.tvStat3.setText("Approvals Hub: 5 Pending (3 Loans, 2 Emergency Withdrawals)");
                binding.ivStat4Icon.setImageResource(R.drawable.ic_shield);
                binding.tvStat4.setText("Governance: Board Resolution Enforced for >500,000 RWF Requests");
                break;

            case Constants.ROLE_MEMBER:
            default:
                binding.tvRolePreviewTitle.setText("Member Dashboard Architecture");
                binding.tvRolePreviewSubtitle.setText("Personal savings, loan applications, repayments & dividend tracking.");
                binding.ivStat1Icon.setImageResource(R.drawable.ic_savings);
                binding.tvStat1.setText("Confirmed Savings: 1,450,000 RWF (Min 10,000 RWF/mo)");
                binding.ivStat2Icon.setImageResource(R.drawable.ic_loan);
                binding.tvStat2.setText("Active Loan: 124,750 RWF (9.0% P.A. Prorated Simple Interest)");
                binding.ivStat3Icon.setImageResource(R.drawable.ic_check_green);
                binding.tvStat3.setText("Dividend Eligibility: 8/8 Qualifying Loans (100% Satisfied)");
                binding.ivStat4Icon.setImageResource(R.drawable.ic_shield);
                binding.tvStat4.setText("Share Capital: 10,000 RWF / Share (Separated from Savings Balance)");
                break;
        }
    }

    private void setupThemeControls() {
        int currentTheme = ThemeHelper.getThemeMode(this);
        updateThemeButtonSelection(currentTheme);

        binding.btnThemeLight.setOnClickListener(v -> {
            ThemeHelper.setThemeMode(MainActivity.this, ThemeHelper.THEME_LIGHT);
            updateThemeButtonSelection(ThemeHelper.THEME_LIGHT);
            Toast.makeText(this, "Light Theme Activated", Toast.LENGTH_SHORT).show();
        });

        binding.btnThemeDark.setOnClickListener(v -> {
            ThemeHelper.setThemeMode(MainActivity.this, ThemeHelper.THEME_DARK);
            updateThemeButtonSelection(ThemeHelper.THEME_DARK);
            Toast.makeText(this, "Dark Theme Activated", Toast.LENGTH_SHORT).show();
        });

        binding.btnThemeSystem.setOnClickListener(v -> {
            ThemeHelper.setThemeMode(MainActivity.this, ThemeHelper.THEME_SYSTEM);
            updateThemeButtonSelection(ThemeHelper.THEME_SYSTEM);
            Toast.makeText(this, "Follow System Theme Activated", Toast.LENGTH_SHORT).show();
        });
    }

    private void updateThemeButtonSelection(int themeMode) {
        binding.btnThemeLight.setAlpha(themeMode == ThemeHelper.THEME_LIGHT ? 1.0f : 0.65f);
        binding.btnThemeDark.setAlpha(themeMode == ThemeHelper.THEME_DARK ? 1.0f : 0.65f);
        binding.btnThemeSystem.setAlpha(themeMode == ThemeHelper.THEME_SYSTEM ? 1.0f : 0.65f);
    }

    private void setupDashboardLauncher() {
        if (binding.btnLaunchRoleDashboard != null) {
            binding.btnLaunchRoleDashboard.setOnClickListener(v -> {
                if (Constants.ROLE_ADMIN.equals(selectedRole)) {
                    startActivity(new Intent(MainActivity.this, AdminDashboardActivity.class));
                } else if (Constants.ROLE_PRESIDENT.equals(selectedRole)) {
                    startActivity(new Intent(MainActivity.this, PresidentDashboardActivity.class));
                } else {
                    startActivity(new Intent(MainActivity.this, MemberDashboardActivity.class));
                }
            });
        }

        if (binding.btnOpenAuthFlow != null) {
            binding.btnOpenAuthFlow.setOnClickListener(v ->
                    startActivity(new Intent(MainActivity.this, LoginActivity.class))
            );
        }
    }

    private void setupLogoutDialogPreview() {
        binding.btnTestLogoutDialog.setOnClickListener(v -> showLogoutConfirmationDialog());
    }

    /**
     * Shows the official Figma Screen 05 Universal Logout Confirmation Modal.
     */
    private void showLogoutConfirmationDialog() {
        DialogLogoutConfirmationBinding dialogBinding = DialogLogoutConfirmationBinding.inflate(
                LayoutInflater.from(this)
        );

        dialogBinding.tvLogoutMessage.setText(
                "You are currently viewing " + selectedRole + " Architecture. End active demonstration session?"
        );

        AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setView(dialogBinding.getRoot())
                .setCancelable(true)
                .create();

        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        }

        dialogBinding.btnConfirmLogout.setOnClickListener(btn -> {
            dialog.dismiss();
            Toast.makeText(this, "Session Terminated (Figma Screen 05 Triggered)", Toast.LENGTH_SHORT).show();
        });

        dialogBinding.btnCancelLogout.setOnClickListener(btn -> dialog.dismiss());

        dialog.show();
    }
}

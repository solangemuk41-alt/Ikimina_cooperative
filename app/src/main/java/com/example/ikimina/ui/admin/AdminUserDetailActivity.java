package com.example.ikimina.ui.admin;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import android.widget.EditText;
import android.widget.LinearLayout;
import java.util.Map;
import java.util.HashMap;

import com.example.ikimina.R;
import com.example.ikimina.util.ImageLoaderHelper;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import com.example.ikimina.data.repository.IkiminaRepository;
import com.example.ikimina.databinding.ActivityUserDetailBinding;
import com.example.ikimina.ui.common.DialogMemberPassbook;
import com.example.ikimina.ui.common.DialogMemberQrCard;

import java.util.Collections;

/**
 * Universal User Profile & Role Governance Activity for Platform Admins.
 * Tailors the displayed governance view dynamically according to role:
 * - PRESIDENT: Executive powers, cooperative oversight, assign/replace, and audits.
 * - MEMBER: Passbook records, digital QR card, statutory borrowing limits, and compliance.
 * - ADMIN: Platform security clearance, audit logs, and database system health.
 */
public class AdminUserDetailActivity extends com.example.ikimina.ui.common.BaseActivity {

    private ActivityUserDetailBinding binding;
    private IkiminaRepository repository;

    private long userId;
    private String currentStatus = "ACTIVE";
    private String userRole = "MEMBER";
    private String memberNumber = "";
    private String fullName = "User";
    private String email = "";
    private String phone = "";
    private String nationalId = "";
    private String cooperativeName = "Platform";
    private String profilePhoto = "";
    private String province = "";
    private String district = "";
    private String sector = "";
    private String cell = "";
    private String village = "";

    private final ActivityResultLauncher<Intent> editUserLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                    Intent data = result.getData();
                    fullName = data.getStringExtra("full_name") != null ? data.getStringExtra("full_name") : fullName;
                    phone = data.getStringExtra("phone") != null ? data.getStringExtra("phone") : phone;
                    email = data.getStringExtra("email") != null ? data.getStringExtra("email") : email;
                    nationalId = data.getStringExtra("national_id") != null ? data.getStringExtra("national_id") : nationalId;
                    memberNumber = data.getStringExtra("member_number") != null ? data.getStringExtra("member_number") : memberNumber;
                    if (data.getStringExtra("province") != null) province = data.getStringExtra("province");
                    if (data.getStringExtra("district") != null) district = data.getStringExtra("district");
                    if (data.getStringExtra("sector") != null) sector = data.getStringExtra("sector");
                    if (data.getStringExtra("cell") != null) cell = data.getStringExtra("cell");
                    if (data.getStringExtra("village") != null) village = data.getStringExtra("village");
                    String newPhoto = data.getStringExtra("profile_photo");
                    profilePhoto = newPhoto != null ? newPhoto : "";
                    ImageLoaderHelper.loadImage(profilePhoto, binding.ivUserDetailAvatar, R.drawable.ic_member_avatar);

                    binding.tvUserDetailName.setText(fullName);
                    binding.tvUserDetailPhone.setText(phone);
                    binding.tvUserDetailEmail.setText(email.isEmpty() ? "N/A" : email);
                    binding.tvUserDetailNid.setText(nationalId.isEmpty() ? "N/A" : nationalId);

                    setResult(RESULT_OK);
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityUserDetailBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        repository = IkiminaRepository.getInstance(this);

        binding.btnBack.setOnClickListener(v -> finish());

        userId = getIntent().getLongExtra("user_id", 1L);
        fullName = getIntent().getStringExtra("full_name");
        email = getIntent().getStringExtra("email");
        phone = getIntent().getStringExtra("phone");
        nationalId = getIntent().getStringExtra("national_id");
        userRole = getIntent().getStringExtra("role");
        currentStatus = getIntent().getStringExtra("status");
        memberNumber = getIntent().getStringExtra("member_number");
        cooperativeName = getIntent().getStringExtra("cooperative_name");
        profilePhoto = getIntent().getStringExtra("profile_photo");
        String prov = getIntent().getStringExtra("province");
        String dist = getIntent().getStringExtra("district");
        String sect = getIntent().getStringExtra("sector");
        String cl = getIntent().getStringExtra("cell");
        String vil = getIntent().getStringExtra("village");
        if (prov != null) province = prov;
        if (dist != null) district = dist;
        if (sect != null) sector = sect;
        if (cl != null) cell = cl;
        if (vil != null) village = vil;

        ImageLoaderHelper.loadImage(profilePhoto, binding.ivUserDetailAvatar, R.drawable.ic_member_avatar);

        if (fullName == null || fullName.isEmpty()) fullName = "Cooperative User";
        if (email == null) email = "";
        if (phone == null) phone = "";
        if (nationalId == null) nationalId = "";
        if (userRole == null || userRole.isEmpty()) userRole = "MEMBER";
        if (currentStatus == null || currentStatus.isEmpty()) currentStatus = "ACTIVE";
        if (memberNumber == null) memberNumber = "";
        if (cooperativeName == null || cooperativeName.isEmpty()) cooperativeName = "Platform Administrator";

        binding.tvUserDetailName.setText(fullName);
        binding.tvUserDetailEmail.setText(email.isEmpty() ? "N/A" : email);
        binding.tvUserDetailPhone.setText(phone.isEmpty() ? "N/A" : phone);
        binding.tvUserDetailNid.setText(nationalId.isEmpty() ? "N/A" : nationalId);
        binding.tvUserDetailRole.setText(userRole.toUpperCase());
        binding.tvUserDetailCoop.setText(cooperativeName);

        setupRoleSpecificView();
        updateStatusUi();

        binding.btnToggleUserStatus.setOnClickListener(v -> toggleUserStatus());
        binding.btnEditUserProfile.setOnClickListener(v -> showEditUserDialog());
        binding.btnTrashUserAccount.setOnClickListener(v -> showTrashConfirmationDialog());
    }

    private void setupRoleSpecificView() {
        String roleUpper = userRole.toUpperCase().trim();

        if ("PRESIDENT".equals(roleUpper)) {
            // VIEW PRESIDENT
            binding.layoutPresidentSection.setVisibility(View.VISIBLE);
            binding.layoutMemberSection.setVisibility(View.GONE);
            binding.layoutAdminSection.setVisibility(View.GONE);

            binding.tvUserDetailRole.setBackgroundResource(R.drawable.bg_badge_pending);
            binding.tvUserDetailRole.setTextColor(ContextCompat.getColor(this, R.color.primary_gold));

            binding.btnViewPresidentGovernance.setOnClickListener(v -> {
                Intent intent = new Intent(this, AdminPresidentManagementActivity.class);
                startActivity(intent);
            });

            binding.btnReplacePresident.setOnClickListener(v -> {
                Intent intent = new Intent(this, AdminAssignPresidentActivity.class);
                startActivity(intent);
            });

            binding.btnPresidentAuditTrail.setOnClickListener(v -> {
                Intent intent = new Intent(this, AdminAuditLogsActivity.class);
                startActivity(intent);
            });

        } else if ("ADMIN".equals(roleUpper)) {
            // VIEW ADMIN
            binding.layoutPresidentSection.setVisibility(View.GONE);
            binding.layoutMemberSection.setVisibility(View.GONE);
            binding.layoutAdminSection.setVisibility(View.VISIBLE);

            binding.tvUserDetailRole.setBackgroundResource(R.drawable.bg_badge_primary);
            binding.tvUserDetailRole.setTextColor(ContextCompat.getColor(this, R.color.primary_gold));

            binding.btnViewSystemAuditLogs.setOnClickListener(v -> {
                Intent intent = new Intent(this, AdminAuditLogsActivity.class);
                startActivity(intent);
            });

            binding.btnViewSystemHealth.setOnClickListener(v -> {
                Intent intent = new Intent(this, AdminSystemHealthActivity.class);
                startActivity(intent);
            });

        } else {
            // VIEW MEMBER
            binding.layoutPresidentSection.setVisibility(View.GONE);
            binding.layoutMemberSection.setVisibility(View.VISIBLE);
            binding.layoutAdminSection.setVisibility(View.GONE);

            binding.tvUserDetailRole.setBackgroundResource(R.drawable.bg_badge_processing);
            binding.tvUserDetailRole.setTextColor(ContextCompat.getColor(this, R.color.status_processing));

            String displayMemberNo = memberNumber.isEmpty() ? ("MEM-2024-" + String.format("%04d", userId)) : memberNumber;
            binding.tvMemberDetailNo.setText(displayMemberNo);

            binding.btnViewMemberPassbook.setOnClickListener(v -> {
                new DialogMemberPassbook(
                        this,
                        userId,
                        fullName,
                        displayMemberNo,
                        nationalId,
                        cooperativeName,
                        0.0,
                        0.0,
                        0,
                        0.0,
                        Collections.emptyList()
                ).show();
            });

            binding.btnViewMemberQr.setOnClickListener(v -> {
                new DialogMemberQrCard(
                        this,
                        fullName,
                        displayMemberNo,
                        cooperativeName,
                        userId
                ).show();
            });
        }
    }

    private void updateStatusUi() {
        binding.tvUserDetailStatus.setText(currentStatus.toUpperCase());
        if ("ACTIVE".equalsIgnoreCase(currentStatus)) {
            binding.tvUserDetailStatus.setBackgroundResource(R.drawable.bg_badge_success);
            binding.tvUserDetailStatus.setTextColor(ContextCompat.getColor(this, R.color.status_success));
            binding.btnToggleUserStatus.setText(getString(R.string.lbl_suspend_user_account));
            binding.btnToggleUserStatus.setTextColor(ContextCompat.getColor(this, R.color.status_rejected));
            binding.btnToggleUserStatus.setStrokeColor(ContextCompat.getColorStateList(this, R.color.status_rejected));
        } else {
            binding.tvUserDetailStatus.setBackgroundResource(R.drawable.bg_badge_rejected);
            binding.tvUserDetailStatus.setTextColor(ContextCompat.getColor(this, R.color.status_rejected));
            binding.btnToggleUserStatus.setText("Re-Activate User Account");
            binding.btnToggleUserStatus.setTextColor(ContextCompat.getColor(this, R.color.status_success));
            binding.btnToggleUserStatus.setStrokeColor(ContextCompat.getColorStateList(this, R.color.status_success));
        }
    }

    private void toggleUserStatus() {
        String newStatus = "ACTIVE".equalsIgnoreCase(currentStatus) ? "SUSPENDED" : "ACTIVE";
        binding.btnToggleUserStatus.setEnabled(false);
        binding.pbUserDetailLoading.setVisibility(View.VISIBLE);

        repository.updateAdminUserStatus(userId, newStatus, new IkiminaRepository.RepositoryCallback<String>() {
            @Override
            public void onSuccess(String message) {
                runOnUiThread(() -> {
                    binding.btnToggleUserStatus.setEnabled(true);
                    binding.pbUserDetailLoading.setVisibility(View.GONE);
                    currentStatus = newStatus;
                    updateStatusUi();
                    Toast.makeText(AdminUserDetailActivity.this, "User status updated to " + newStatus + " in MySQL!", Toast.LENGTH_LONG).show();
                    setResult(RESULT_OK);
                });
            }

            @Override
            public void onError(String error) {
                runOnUiThread(() -> {
                    binding.btnToggleUserStatus.setEnabled(true);
                    binding.pbUserDetailLoading.setVisibility(View.GONE);
                    Toast.makeText(AdminUserDetailActivity.this, "Error: " + error, Toast.LENGTH_LONG).show();
                });
            }
        });
    }

    private void showEditUserDialog() {
        Intent intent = new Intent(this, AdminEditUserActivity.class);
        intent.putExtra("user_id", userId);
        intent.putExtra("full_name", fullName);
        intent.putExtra("phone", phone);
        intent.putExtra("email", email);
        intent.putExtra("national_id", nationalId);
        intent.putExtra("member_number", memberNumber);
        intent.putExtra("role", userRole);
        intent.putExtra("status", currentStatus);
        intent.putExtra("profile_photo", profilePhoto);
        intent.putExtra("province", province);
        intent.putExtra("district", district);
        intent.putExtra("sector", sector);
        intent.putExtra("cell", cell);
        intent.putExtra("village", village);
        editUserLauncher.launch(intent);
    }

    private void legacyDialogStub() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle(getString(R.string.dialog_edit_user_title));

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(50, 40, 50, 10);

        final EditText etName = new EditText(this);
        etName.setHint("Full Name");
        etName.setText(fullName);
        layout.addView(etName);

        final EditText etPhone = new EditText(this);
        etPhone.setHint("Phone Number");
        etPhone.setText(phone);
        layout.addView(etPhone);

        final EditText etEmail = new EditText(this);
        etEmail.setHint("Email Address");
        etEmail.setText(email);
        layout.addView(etEmail);

        final EditText etNid = new EditText(this);
        etNid.setHint("National ID");
        etNid.setText(nationalId);
        layout.addView(etNid);

        builder.setView(layout);

        builder.setPositiveButton("Save Changes", (dialog, which) -> {
            String updatedName = etName.getText().toString().trim();
            String updatedPhone = etPhone.getText().toString().trim();
            String updatedEmail = etEmail.getText().toString().trim();
            String updatedNid = etNid.getText().toString().trim();

            if (updatedName.isEmpty() || updatedPhone.isEmpty()) {
                Toast.makeText(this, "Name and Phone cannot be empty", Toast.LENGTH_SHORT).show();
                return;
            }

            Map<String, Object> body = new HashMap<>();
            body.put("full_name", updatedName);
            body.put("phone", updatedPhone);
            body.put("email", updatedEmail);
            body.put("national_id", updatedNid);
            body.put("member_number", memberNumber);

            binding.pbUserDetailLoading.setVisibility(View.VISIBLE);
            repository.updateUser(userId, body, new IkiminaRepository.RepositoryCallback<String>() {
                @Override
                public void onSuccess(String message) {
                    runOnUiThread(() -> {
                        binding.pbUserDetailLoading.setVisibility(View.GONE);
                        fullName = updatedName;
                        phone = updatedPhone;
                        email = updatedEmail;
                        nationalId = updatedNid;

                        binding.tvUserDetailName.setText(fullName);
                        binding.tvUserDetailPhone.setText(phone);
                        binding.tvUserDetailEmail.setText(email.isEmpty() ? "N/A" : email);
                        binding.tvUserDetailNid.setText(nationalId.isEmpty() ? "N/A" : nationalId);

                        Toast.makeText(AdminUserDetailActivity.this, "Profile updated in MySQL!", Toast.LENGTH_SHORT).show();
                        setResult(RESULT_OK);
                    });
                }

                @Override
                public void onError(String error) {
                    runOnUiThread(() -> {
                        binding.pbUserDetailLoading.setVisibility(View.GONE);
                        Toast.makeText(AdminUserDetailActivity.this, "Error: " + error, Toast.LENGTH_LONG).show();
                    });
                }
            });
        });

        builder.setNegativeButton("Cancel", null);
        builder.show();
    }

    private void showTrashConfirmationDialog() {
        new AlertDialog.Builder(this)
                .setTitle("Move to Recycle Bin?")
                .setMessage("Are you sure you want to move " + fullName + " to the Recycle Bin?\n\nNotice: Only accounts with zero financial activity in the ledger can be removed. Active contributors or borrowers will be protected.")
                .setPositiveButton("Yes, Move to Trash", (dialog, which) -> {
                    binding.pbUserDetailLoading.setVisibility(View.VISIBLE);
                    repository.trashUser(userId, new IkiminaRepository.RepositoryCallback<String>() {
                        @Override
                        public void onSuccess(String message) {
                            runOnUiThread(() -> {
                                binding.pbUserDetailLoading.setVisibility(View.GONE);
                                Toast.makeText(AdminUserDetailActivity.this, "Account moved to Recycle Bin safely.", Toast.LENGTH_LONG).show();
                                setResult(RESULT_OK);
                                finish();
                            });
                        }

                        @Override
                        public void onError(String error) {
                            runOnUiThread(() -> {
                                binding.pbUserDetailLoading.setVisibility(View.GONE);
                                new AlertDialog.Builder(AdminUserDetailActivity.this)
                                        .setTitle("Deletion Blocked by Financial Policy")
                                        .setMessage(error)
                                        .setIcon(android.R.drawable.ic_dialog_alert)
                                        .setPositiveButton("OK", null)
                                        .show();
                            });
                        }
                    });
                })
                .setNegativeButton("Cancel", null)
                .show();
    }
}

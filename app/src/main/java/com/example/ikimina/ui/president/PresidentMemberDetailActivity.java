package com.example.ikimina.ui.president;

import android.os.Bundle;
import android.view.View;
import android.widget.Toast;
import android.widget.EditText;
import android.widget.LinearLayout;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.example.ikimina.R;
import com.example.ikimina.ui.admin.AdminEditUserActivity;
import com.example.ikimina.util.ImageLoaderHelper;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import android.content.Intent;
import com.example.ikimina.data.repository.IkiminaRepository;
import com.example.ikimina.data.session.SecureSessionManager;
import com.example.ikimina.data.local.IkiminaDatabase;
import com.example.ikimina.data.local.entity.LocalLoan;
import com.example.ikimina.data.local.entity.LocalSavings;
import com.example.ikimina.databinding.ActivityMemberDetailBinding;
import com.example.ikimina.ui.common.DialogLoanRepayment;
import com.example.ikimina.ui.common.DialogMemberPassbook;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.gson.JsonObject;

import java.text.NumberFormat;
import java.util.Locale;
import java.util.Map;
import java.util.HashMap;

public class PresidentMemberDetailActivity extends com.example.ikimina.ui.common.BaseActivity {

    private ActivityMemberDetailBinding binding;
    private IkiminaRepository repository;
    private final NumberFormat currencyFormat = NumberFormat.getNumberInstance(Locale.US);

    private long memberId = 0L;
    private String memberName = "Member";
    private String memberNo = "";
    private String email = "";
    private String phone = "";
    private String nationalId = "";
    private String currentStatus = "ACTIVE";
    private String profilePhoto = "";
    private String province = "";
    private String district = "";
    private String sector = "";
    private String cell = "";
    private String village = "";

    private double currentSavings = 0.0;
    private double currentSharesAmount = 0.0;
    private int currentSharesCount = 0;
    private double currentLoan = 0.0;
    private long currentLoanId = 0L;
    private String currentLoanRef = "";
    private double currentMonthlyInstallment = 0.0;

    private final ActivityResultLauncher<Intent> editMemberLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                    Intent data = result.getData();
                    memberName = data.getStringExtra("full_name") != null ? data.getStringExtra("full_name") : memberName;
                    phone = data.getStringExtra("phone") != null ? data.getStringExtra("phone") : phone;
                    email = data.getStringExtra("email") != null ? data.getStringExtra("email") : email;
                    nationalId = data.getStringExtra("national_id") != null ? data.getStringExtra("national_id") : nationalId;
                    memberNo = data.getStringExtra("member_number") != null ? data.getStringExtra("member_number") : memberNo;
                    if (data.getStringExtra("province") != null) province = data.getStringExtra("province");
                    if (data.getStringExtra("district") != null) district = data.getStringExtra("district");
                    if (data.getStringExtra("sector") != null) sector = data.getStringExtra("sector");
                    if (data.getStringExtra("cell") != null) cell = data.getStringExtra("cell");
                    if (data.getStringExtra("village") != null) village = data.getStringExtra("village");
                    String newPhoto = data.getStringExtra("profile_photo");
                    profilePhoto = newPhoto != null ? newPhoto : "";
                    ImageLoaderHelper.loadImage(profilePhoto, binding.ivMemberDetailAvatar, R.drawable.ic_member_avatar);

                    binding.tvHeaderMemberName.setText(memberName);
                    binding.tvDetailName.setText(memberName);
                    binding.tvDetailPhone.setText(phone);
                    binding.tvDetailEmail.setText(email.isEmpty() ? "N/A" : email);
                    binding.tvDetailNationalId.setText(nationalId.isEmpty() ? "N/A" : nationalId);

                    setResult(RESULT_OK);
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMemberDetailBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        repository = IkiminaRepository.getInstance(this);

        binding.btnBack.setOnClickListener(v -> finish());

        memberId = getIntent().getLongExtra("user_id", 0L);
        String name = getIntent().getStringExtra("full_name");
        String mNo = getIntent().getStringExtra("member_number");
        String em = getIntent().getStringExtra("email");
        String ph = getIntent().getStringExtra("phone");
        String nid = getIntent().getStringExtra("national_id");
        currentSavings = getIntent().getDoubleExtra("savings_balance", 0.0);
        currentLoan = getIntent().getDoubleExtra("loan_balance", 0.0);
        currentSharesCount = getIntent().getIntExtra("shares_count", 0);
        currentSharesAmount = getIntent().getDoubleExtra("shares_amount", 0.0);
        String status = getIntent().getStringExtra("status");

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

        ImageLoaderHelper.loadImage(profilePhoto, binding.ivMemberDetailAvatar, R.drawable.ic_member_avatar);

        if (name != null) memberName = name;
        if (mNo != null) memberNo = mNo;
        if (em != null) email = em;
        if (ph != null) phone = ph;
        if (nid != null) nationalId = nid;
        if (status != null) currentStatus = status;

        binding.tvHeaderMemberName.setText(memberName);
        binding.tvDetailName.setText(memberName);
        binding.tvHeaderMemberNo.setText(getString(R.string.lbl_member_no_prefix, memberNo.isEmpty() ? "N/A" : memberNo));
        binding.tvDetailMemberNo.setText(memberNo.isEmpty() ? "N/A" : memberNo);
        binding.tvDetailEmail.setText(email.isEmpty() ? "N/A" : email);
        binding.tvDetailPhone.setText(phone.isEmpty() ? "N/A" : phone);
        binding.tvDetailNationalId.setText(nationalId.isEmpty() ? "N/A" : nationalId);

        updateStatusUi();
        updateFinancialUi();
        loadMemberFinancials();

        binding.btnViewPassbook.setOnClickListener(v -> {
            String coop = SecureSessionManager.getInstance(PresidentMemberDetailActivity.this).getCooperativeName();
            new DialogMemberPassbook(
                    PresidentMemberDetailActivity.this,
                    memberId,
                    memberName,
                    memberNo.isEmpty() ? "N/A" : memberNo,
                    nationalId.isEmpty() ? "N/A" : nationalId,
                    coop,
                    currentSavings,
                    currentSharesAmount,
                    currentSharesCount,
                    currentLoan,
                    null
            ).show();
        });

        binding.btnEditMemberDetails.setOnClickListener(v -> showEditMemberDialog());
        binding.btnResetMemberPassword.setOnClickListener(v -> confirmPasswordReset());
        binding.btnToggleMemberStatus.setOnClickListener(v -> toggleMemberStatus());
        binding.btnTrashMemberAccount.setOnClickListener(v -> showTrashConfirmationDialog());
    }

    private void updateFinancialUi() {
        binding.tvDetailSavings.setText(currencyFormat.format(currentSavings) + " RWF");
        binding.tvDetailShares.setText(currencyFormat.format(currentSharesAmount) + " RWF (" + currentSharesCount + " shares)");
        binding.tvDetailLoan.setText(currencyFormat.format(currentLoan) + " RWF");

        if (currentLoan > 0) {
            binding.btnPayMemberLoan.setVisibility(View.VISIBLE);
            binding.btnPayMemberLoan.setOnClickListener(v -> {
                new DialogLoanRepayment(
                        PresidentMemberDetailActivity.this,
                        memberId,
                        memberName,
                        memberNo,
                        currentLoanId,
                        currentLoanRef,
                        currentLoan,
                        currentMonthlyInstallment,
                        true,
                        (amountPaid, remainingBalance, txnRef) -> {
                            currentLoan = remainingBalance;
                            updateFinancialUi();
                            loadMemberFinancials();
                            Toast.makeText(PresidentMemberDetailActivity.this, "Loan repayment recorded successfully!", Toast.LENGTH_LONG).show();
                            setResult(RESULT_OK);
                        }
                ).show();
            });
        } else {
            binding.btnPayMemberLoan.setVisibility(View.GONE);
        }
    }

    private void loadMemberFinancials() {
        if (memberId <= 0) return;
        repository.loadMemberDashboard(memberId, new IkiminaRepository.RepositoryCallback<JsonObject>() {
            @Override
            public void onSuccess(JsonObject data) {
                runOnUiThread(() -> {
                    if (data == null) return;
                    if (data.has("savings") && !data.get("savings").isJsonNull()) {
                        JsonObject sav = data.getAsJsonObject("savings");
                        if (sav.has("confirmed_balance")) {
                            currentSavings = sav.get("confirmed_balance").getAsDouble();
                        }
                        if (sav.has("share_balance")) {
                            currentSharesAmount = sav.get("share_balance").getAsDouble();
                        }
                        if (sav.has("shares_count")) {
                            currentSharesCount = sav.get("shares_count").getAsInt();
                        }
                    }
                    if (data.has("active_loan") && !data.get("active_loan").isJsonNull()) {
                        JsonObject loanObj = data.getAsJsonObject("active_loan");
                        currentLoan = loanObj.has("outstanding_balance") ? loanObj.get("outstanding_balance").getAsDouble() : 0.0;
                        currentLoanId = loanObj.has("id") ? loanObj.get("id").getAsLong() : 0L;
                        currentLoanRef = loanObj.has("loan_reference") ? loanObj.get("loan_reference").getAsString() : "LN-" + currentLoanId;
                        currentMonthlyInstallment = loanObj.has("monthly_installment") ? loanObj.get("monthly_installment").getAsDouble() : 0.0;
                    } else {
                        currentLoan = 0.0;
                        currentLoanId = 0L;
                        currentLoanRef = "";
                        currentMonthlyInstallment = 0.0;
                    }
                    updateFinancialUi();
                });
            }

            @Override
            public void onError(String error) {
                loadMemberFinancialsFromLocalDb();
            }
        });
    }

    private void loadMemberFinancialsFromLocalDb() {
        IkiminaDatabase.databaseWriteExecutor.execute(() -> {
            try {
                LocalSavings sav = repository.getDatabase().financialDao().getSavingsByUserId(memberId);
                LocalLoan activeL = repository.getDatabase().financialDao().getActiveLoanByUserId(memberId);

                runOnUiThread(() -> {
                    if (sav != null) {
                        currentSavings = sav.getConfirmedBalance();
                        currentSharesAmount = sav.getShareBalance();
                        currentSharesCount = sav.getSharesCount();
                    }
                    if (activeL != null && activeL.getOutstandingBalance() > 0) {
                        currentLoan = activeL.getOutstandingBalance();
                        currentLoanId = activeL.getId();
                        currentLoanRef = activeL.getLoanReference();
                        currentMonthlyInstallment = activeL.getMonthlyInstallment();
                    } else {
                        currentLoan = 0.0;
                        currentLoanId = 0L;
                        currentLoanRef = "";
                        currentMonthlyInstallment = 0.0;
                    }
                    updateFinancialUi();
                });
            } catch (Exception ignored) {}
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadMemberFinancials();
    }

    private void updateStatusUi() {
        binding.tvDetailStatus.setText(currentStatus.toUpperCase());
        if ("ACTIVE".equalsIgnoreCase(currentStatus)) {
            binding.tvDetailStatus.setBackgroundResource(R.drawable.bg_badge_success);
            binding.tvDetailStatus.setTextColor(ContextCompat.getColor(this, R.color.status_success));
            binding.btnToggleMemberStatus.setText("Suspend Member Account");
            binding.btnToggleMemberStatus.setTextColor(ContextCompat.getColor(this, R.color.status_rejected));
            binding.btnToggleMemberStatus.setStrokeColor(ContextCompat.getColorStateList(this, R.color.status_rejected));
        } else {
            binding.tvDetailStatus.setBackgroundResource(R.drawable.bg_badge_rejected);
            binding.tvDetailStatus.setTextColor(ContextCompat.getColor(this, R.color.status_rejected));
            binding.btnToggleMemberStatus.setText("Re-Activate Member Account");
            binding.btnToggleMemberStatus.setTextColor(ContextCompat.getColor(this, R.color.status_success));
            binding.btnToggleMemberStatus.setStrokeColor(ContextCompat.getColorStateList(this, R.color.status_success));
        }
    }

    private void confirmPasswordReset() {
        new MaterialAlertDialogBuilder(this)
                .setTitle("Reset Member Password")
                .setMessage("Reset password for " + memberName + " to temporary default '123'?\n\nThe member must set a new password on their next login.")
                .setPositiveButton("Reset Password", (dialog, which) -> {
                    performPasswordReset();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void performPasswordReset() {
        if (memberId <= 0) {
            Toast.makeText(this, "Cannot reset: Invalid member ID", Toast.LENGTH_SHORT).show();
            return;
        }

        binding.pbMemberActionLoading.setVisibility(View.VISIBLE);
        binding.btnResetMemberPassword.setEnabled(false);

        repository.resetMemberPassword(memberId, new IkiminaRepository.RepositoryCallback<String>() {
            @Override
            public void onSuccess(String message) {
                runOnUiThread(() -> {
                    binding.pbMemberActionLoading.setVisibility(View.GONE);
                    binding.btnResetMemberPassword.setEnabled(true);
                    Toast.makeText(PresidentMemberDetailActivity.this, "Member password reset to '123' successfully!", Toast.LENGTH_LONG).show();
                });
            }

            @Override
            public void onError(String error) {
                runOnUiThread(() -> {
                    binding.pbMemberActionLoading.setVisibility(View.GONE);
                    binding.btnResetMemberPassword.setEnabled(true);
                    Toast.makeText(PresidentMemberDetailActivity.this, "Password reset failed: " + error, Toast.LENGTH_LONG).show();
                });
            }
        });
    }

    private void toggleMemberStatus() {
        if (memberId <= 0) {
            Toast.makeText(this, "Cannot change status: Invalid member ID", Toast.LENGTH_SHORT).show();
            return;
        }

        String newStatus = "ACTIVE".equalsIgnoreCase(currentStatus) ? "SUSPENDED" : "ACTIVE";
        binding.pbMemberActionLoading.setVisibility(View.VISIBLE);
        binding.btnToggleMemberStatus.setEnabled(false);

        repository.updateMemberStatus(memberId, newStatus, new IkiminaRepository.RepositoryCallback<String>() {
            @Override
            public void onSuccess(String message) {
                runOnUiThread(() -> {
                    binding.pbMemberActionLoading.setVisibility(View.GONE);
                    binding.btnToggleMemberStatus.setEnabled(true);
                    currentStatus = newStatus;
                    updateStatusUi();
                    Toast.makeText(PresidentMemberDetailActivity.this, "Member status updated to " + newStatus + "!", Toast.LENGTH_LONG).show();
                });
            }

            @Override
            public void onError(String error) {
                runOnUiThread(() -> {
                    binding.pbMemberActionLoading.setVisibility(View.GONE);
                    binding.btnToggleMemberStatus.setEnabled(true);
                    Toast.makeText(PresidentMemberDetailActivity.this, "Status update failed: " + error, Toast.LENGTH_LONG).show();
                });
            }
        });
    }

    private void showEditMemberDialog() {
        Intent intent = new Intent(this, AdminEditUserActivity.class);
        intent.putExtra("user_id", memberId);
        intent.putExtra("full_name", memberName);
        intent.putExtra("phone", phone);
        intent.putExtra("email", email);
        intent.putExtra("national_id", nationalId);
        intent.putExtra("member_number", memberNo);
        intent.putExtra("role", "MEMBER");
        intent.putExtra("status", currentStatus);
        intent.putExtra("profile_photo", profilePhoto);
        intent.putExtra("province", province);
        intent.putExtra("district", district);
        intent.putExtra("sector", sector);
        intent.putExtra("cell", cell);
        intent.putExtra("village", village);
        editMemberLauncher.launch(intent);
    }

    private void legacyMemberDialogStub() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle(R.string.dialog_edit_user_title);

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(48, 24, 48, 16);

        final EditText etName = new EditText(this);
        etName.setHint("Full Name");
        etName.setText(memberName);
        layout.addView(etName);

        final EditText etPhone = new EditText(this);
        etPhone.setHint("Phone Number (+250...)");
        etPhone.setText(phone);
        layout.addView(etPhone);

        final EditText etEmail = new EditText(this);
        etEmail.setHint("Email Address (Optional)");
        etEmail.setText(email);
        layout.addView(etEmail);

        final EditText etNid = new EditText(this);
        etNid.setHint("National ID (16 digits)");
        etNid.setText(nationalId);
        layout.addView(etNid);

        builder.setView(layout);

        builder.setPositiveButton("Save Changes", (dialog, which) -> {
            String updatedName = etName.getText().toString().trim();
            String updatedPhone = etPhone.getText().toString().trim();
            String updatedEmail = etEmail.getText().toString().trim();
            String updatedNid = etNid.getText().toString().trim();

            if (updatedName.isEmpty() || updatedPhone.isEmpty()) {
                Toast.makeText(this, R.string.val_name_phone_not_empty, Toast.LENGTH_SHORT).show();
                return;
            }

            Map<String, Object> body = new HashMap<>();
            body.put("full_name", updatedName);
            body.put("phone", updatedPhone);
            body.put("email", updatedEmail);
            body.put("national_id", updatedNid);
            body.put("member_number", memberNo);

            binding.pbMemberActionLoading.setVisibility(View.VISIBLE);
            repository.updateUser(memberId, body, new IkiminaRepository.RepositoryCallback<String>() {
                @Override
                public void onSuccess(String message) {
                    runOnUiThread(() -> {
                        binding.pbMemberActionLoading.setVisibility(View.GONE);
                        memberName = updatedName;
                        phone = updatedPhone;
                        email = updatedEmail;
                        nationalId = updatedNid;

                        binding.tvHeaderMemberName.setText(memberName);
                        binding.tvDetailName.setText(memberName);
                        binding.tvDetailPhone.setText(phone);
                        binding.tvDetailEmail.setText(email.isEmpty() ? "N/A" : email);
                        binding.tvDetailNationalId.setText(nationalId.isEmpty() ? "N/A" : nationalId);

                        Toast.makeText(PresidentMemberDetailActivity.this, R.string.msg_member_updated_success, Toast.LENGTH_SHORT).show();
                        setResult(RESULT_OK);
                    });
                }

                @Override
                public void onError(String error) {
                    runOnUiThread(() -> {
                        binding.pbMemberActionLoading.setVisibility(View.GONE);
                        Toast.makeText(PresidentMemberDetailActivity.this, "Error: " + error, Toast.LENGTH_LONG).show();
                    });
                }
            });
        });

        builder.setNegativeButton("Cancel", null);
        builder.show();
    }

    private void showTrashConfirmationDialog() {
        new AlertDialog.Builder(this)
                .setTitle("Move Member to Recycle Bin?")
                .setMessage("Are you sure you want to move " + memberName + " to the Recycle Bin?\n\nStrict Financial Policy: Only member accounts with zero financial ledger transactions and loans can be moved. Active contributors, borrowers, or shareowners will be protected.")
                .setPositiveButton("Yes, Move to Trash", (dialog, which) -> {
                    binding.pbMemberActionLoading.setVisibility(View.VISIBLE);
                    repository.trashUser(memberId, new IkiminaRepository.RepositoryCallback<String>() {
                        @Override
                        public void onSuccess(String message) {
                            runOnUiThread(() -> {
                                binding.pbMemberActionLoading.setVisibility(View.GONE);
                                Toast.makeText(PresidentMemberDetailActivity.this, "Member moved to Recycle Bin safely.", Toast.LENGTH_LONG).show();
                                setResult(RESULT_OK);
                                finish();
                            });
                        }

                        @Override
                        public void onError(String error) {
                            runOnUiThread(() -> {
                                binding.pbMemberActionLoading.setVisibility(View.GONE);
                                new AlertDialog.Builder(PresidentMemberDetailActivity.this)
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
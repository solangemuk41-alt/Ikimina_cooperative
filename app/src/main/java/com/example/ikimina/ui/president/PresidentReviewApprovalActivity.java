package com.example.ikimina.ui.president;

import android.graphics.Color;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.ikimina.R;
import com.example.ikimina.data.repository.IkiminaRepository;
import com.example.ikimina.data.session.SecureSessionManager;
import com.example.ikimina.databinding.ActivityReviewApprovalBinding;
import com.example.ikimina.ui.common.BaseActivity;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.text.NumberFormat;
import java.util.Locale;

public class PresidentReviewApprovalActivity extends BaseActivity {

    private ActivityReviewApprovalBinding binding;
    private IkiminaRepository repository;
    private final NumberFormat currencyFormat = NumberFormat.getNumberInstance(Locale.US);

    private long requestId;
    private String requestType; // "WITHDRAWAL" or "LOAN"
    private double amount = 0.0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityReviewApprovalBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        repository = IkiminaRepository.getInstance(this);

        binding.btnBack.setOnClickListener(v -> finish());

        requestId = getIntent().getLongExtra("id", 1L);
        requestType = getIntent().getStringExtra("type");
        String reference = getIntent().getStringExtra("reference");
        amount = getIntent().getDoubleExtra("amount", 0.0);
        String memberName = getIntent().getStringExtra("member_name");
        String memberNo = getIntent().getStringExtra("member_number");
        String reason = getIntent().getStringExtra("reason");
        String destination = getIntent().getStringExtra("destination");

        if (reference != null) binding.tvReviewRef.setText(reference);
        if (amount > 0) binding.tvReviewAmount.setText(currencyFormat.format(amount) + " RWF");
        if (memberName != null) binding.tvReviewMember.setText(memberName + " • " + (memberNo != null ? memberNo : ""));
        if (reason != null) binding.tvReviewReason.setText(getString(R.string.lbl_reason_prefix, reason));
        if (destination != null) binding.tvReviewDestination.setText(getString(R.string.lbl_disbursement_destination_format, destination));

        double rawSavings = getIntent().getDoubleExtra("savings_balance", 0.0);
        double applicantSavings = rawSavings > 0 ? rawSavings : amount;
        binding.tvReviewSavings.setText(getString(R.string.lbl_confirmed_member_savings_format, currencyFormat.format(applicantSavings)));

        boolean focusReject = getIntent().getBooleanExtra("focus_reject", false);
        if (focusReject) {
            binding.etDecisionComment.requestFocus();
            binding.tilDecisionComment.setHelperText("Rejection mode: Provide clear reason for member audit trail.");
        }

        String status = getIntent().getStringExtra("status");
        String pastDecisionComment = getIntent().getStringExtra("decision_comment");
        if (status != null && ("REJECTED".equalsIgnoreCase(status) || "APPROVED".equalsIgnoreCase(status) || "DECLINED".equalsIgnoreCase(status) || "FAILED".equalsIgnoreCase(status))) {
            binding.btnApproveRequest.setVisibility(View.GONE);
            binding.btnRejectRequest.setVisibility(View.GONE);
            binding.tilDecisionComment.setEnabled(false);
            if (pastDecisionComment != null && !pastDecisionComment.isEmpty()) {
                binding.etDecisionComment.setText(pastDecisionComment);
            }
            binding.tilDecisionComment.setHelperText("Audit Status: " + status.toUpperCase(Locale.US) + " • This application was finalized.");
        }

        // President approves directly without PIN as requested
        binding.btnApproveRequest.setOnClickListener(v -> {
            new MaterialAlertDialogBuilder(this)
                    .setTitle(R.string.title_confirm_approval)
                    .setIcon(R.drawable.ic_check_green)
                    .setMessage(getString(R.string.confirm_approval_prompt, currencyFormat.format(amount), memberName != null ? memberName : "Member"))
                    .setPositiveButton(R.string.action_approve, (dialog, which) -> approve())
                    .setNegativeButton(R.string.action_cancel, null)
                    .show();
        });
        binding.btnRejectRequest.setOnClickListener(v -> reject());
    }

    private void approve() {
        SecureSessionManager sm = SecureSessionManager.getInstance(this);
        String approverName = sm.getUserName() != null ? sm.getUserName() : "President";
        String approverRole = sm.getUserRole() != null ? sm.getUserRole() : "PRESIDENT";
        long approverId = sm.getUserId();

        String rawComment = binding.etDecisionComment.getText() != null ? binding.etDecisionComment.getText().toString().trim() : "";
        String comment = !rawComment.isEmpty() ? rawComment : "Approved by " + approverName;

        binding.btnApproveRequest.setEnabled(false);
        binding.btnRejectRequest.setEnabled(false);
        binding.pbLoading.setVisibility(View.VISIBLE);

        IkiminaRepository.RepositoryCallback<String> approveCallback = new IkiminaRepository.RepositoryCallback<String>() {
            @Override
            public void onSuccess(String message) {
                runOnUiThread(() -> {
                    Toast.makeText(PresidentReviewApprovalActivity.this, message != null ? message : getString(R.string.msg_approval_success), Toast.LENGTH_LONG).show();
                    setResult(RESULT_OK);
                    finish();
                });
            }

            @Override
            public void onError(String error) {
                runOnUiThread(() -> {
                    binding.btnApproveRequest.setEnabled(true);
                    binding.btnRejectRequest.setEnabled(true);
                    binding.pbLoading.setVisibility(View.GONE);
                    Toast.makeText(PresidentReviewApprovalActivity.this, getString(R.string.err_generic) + ": " + error, Toast.LENGTH_LONG).show();
                });
            }
        };

        if ("LOAN".equalsIgnoreCase(requestType)) {
            repository.approveLoan(requestId, comment, approveCallback);
        } else if ("CONTRIBUTION".equalsIgnoreCase(requestType)) {
            repository.approveContribution(requestId, comment, approveCallback);
        } else if ("LOAN_REPAYMENT".equalsIgnoreCase(requestType)) {
            repository.approveLoanRepayment(requestId, comment, approveCallback);
        } else {
            repository.approveWithdrawal(requestId, comment, approveCallback);
        }
    }

    private void reject() {
        String comment = binding.etDecisionComment.getText() != null ? binding.etDecisionComment.getText().toString().trim() : "Rejected by President";
        if (TextUtils.isEmpty(comment)) {
            binding.tilDecisionComment.setError(getString(R.string.err_rejection_reason_mandatory));
            return;
        }

        binding.btnApproveRequest.setEnabled(false);
        binding.btnRejectRequest.setEnabled(false);
        binding.pbLoading.setVisibility(View.VISIBLE);

        IkiminaRepository.RepositoryCallback<String> rejectCallback = new IkiminaRepository.RepositoryCallback<String>() {
            @Override
            public void onSuccess(String message) {
                runOnUiThread(() -> {
                    Toast.makeText(PresidentReviewApprovalActivity.this, message != null ? message : getString(R.string.msg_rejection_success), Toast.LENGTH_LONG).show();
                    setResult(RESULT_OK);
                    finish();
                });
            }

            @Override
            public void onError(String error) {
                runOnUiThread(() -> {
                    binding.btnApproveRequest.setEnabled(true);
                    binding.btnRejectRequest.setEnabled(true);
                    binding.pbLoading.setVisibility(View.GONE);
                    Toast.makeText(PresidentReviewApprovalActivity.this, getString(R.string.err_generic) + ": " + error, Toast.LENGTH_LONG).show();
                });
            }
        };

        if ("LOAN".equalsIgnoreCase(requestType)) {
            repository.rejectLoan(requestId, comment, rejectCallback);
        } else if ("CONTRIBUTION".equalsIgnoreCase(requestType)) {
            repository.rejectContribution(requestId, comment, rejectCallback);
        } else if ("LOAN_REPAYMENT".equalsIgnoreCase(requestType)) {
            repository.rejectLoanRepayment(requestId, comment, rejectCallback);
        } else {
            repository.rejectWithdrawal(requestId, comment, rejectCallback);
        }
    }
}

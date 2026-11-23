package com.example.ikimina.ui.member;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.ikimina.R;
import com.example.ikimina.data.local.entity.LocalTransaction;
import com.example.ikimina.data.repository.IkiminaRepository;
import com.example.ikimina.data.session.SecureSessionManager;
import com.example.ikimina.databinding.FragmentMemberDashboardBinding;
import com.example.ikimina.ui.adapter.TransactionAdapter;
import com.example.ikimina.ui.auth.LoginActivity;
import com.example.ikimina.ui.common.DialogDividendCalculator;
import com.example.ikimina.util.ImageLoaderHelper;
import android.os.CountDownTimer;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.example.ikimina.data.model.ApiResponse;
import androidx.core.content.ContextCompat;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class MemberDashboardFragment extends Fragment {

    private FragmentMemberDashboardBinding binding;
    private IkiminaRepository repository;
    private SecureSessionManager sessionManager;
    private TransactionAdapter transactionAdapter;
    private final NumberFormat currencyFormat = NumberFormat.getNumberInstance(Locale.US);

    private double currentSavingsBalance = 0.0;
    private double currentLoanBalance = 0.0;
    private long activeLoanId = 0L;
    private String activeLoanRef = null;
    private double activeLoanMonthly = 0.0;
    private double activeLoanPrincipal = 0.0;
    private double activeLoanRepaid = 0.0;
    private double currentShareBalance = 0.0;
    private int currentSharesCount = 0;
    private boolean isContributionPeriodOpen = false;
    private boolean isWithdrawalPeriodOpen = false;
    private double memberContributionLimit = 0.0;
    private boolean canApplyLoan = true;
    private String loanRestrictionReason = null;
    private boolean hasPendingLoan = false;
    private String pendingLoanRef = null;
    private CountDownTimer periodCountDownTimer = null;
    private final List<LocalTransaction> currentTransactionsList = new ArrayList<>();
    private boolean isBalanceHidden = false;
    private final Handler periodPollHandler = new Handler(Looper.getMainLooper());
    private final Runnable periodPollRunnable = new Runnable() {
        @Override
        public void run() {
            checkContributionAndWithdrawalPeriodLocks();
            periodPollHandler.postDelayed(this, 15000);
        }
    };

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentMemberDashboardBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        repository = IkiminaRepository.getInstance(requireContext());
        sessionManager = SecureSessionManager.getInstance(requireContext());

        setupHeader();
        setupRecyclerView();
        setupQuickActions();
        setupInnovationFeatures();
        setupBalanceToggle();

        binding.swipeRefreshMember.setOnRefreshListener(() -> {
            loadDashboardData();
            checkContributionAndWithdrawalPeriodLocks();
            Toast.makeText(requireContext(), R.string.msg_refreshing_member_dashboard, Toast.LENGTH_SHORT).show();
        });

        loadDashboardData();
        checkContributionAndWithdrawalPeriodLocks();
    }

    private void setupBalanceToggle() {
        if (binding.ivToggleBalance != null) {
            binding.ivToggleBalance.setOnClickListener(v -> {
                isBalanceHidden = !isBalanceHidden;
                updateBalanceDisplay();
            });
        }
    }

    private void updateBalanceDisplay() {
        if (binding == null) return;
        if (isBalanceHidden) {
            binding.tvSavingsAmount.setText("•••••••• RWF");
            if (binding.ivToggleBalance != null) {
                binding.ivToggleBalance.setImageResource(com.example.ikimina.R.drawable.ic_visibility_off);
            }
        } else {
            binding.tvSavingsAmount.setText(currencyFormat.format(currentSavingsBalance) + " RWF");
            if (binding.ivToggleBalance != null) {
                binding.ivToggleBalance.setImageResource(com.example.ikimina.R.drawable.ic_visibility);
            }
        }
    }

    private void setupInnovationFeatures() {
        if (binding.btnCalculateDividend != null) {
            binding.btnCalculateDividend.setOnClickListener(v -> {
                new DialogDividendCalculator(
                        requireContext(),
                        false,
                        sessionManager.getUserName(),
                        currentSavingsBalance,
                        currentSharesCount
                ).show();
            });
        }
    }

    private void setupHeader() {
        String name = sessionManager.getUserName();
        String coop = sessionManager.getCooperativeName();
        String memberNo = sessionManager.getMemberNumber();

        if (name != null && !name.isEmpty()) binding.tvMemberName.setText(name);
        if (coop != null && !coop.isEmpty()) binding.tvCooperativeName.setText(coop);
        if (memberNo != null && !memberNo.isEmpty()) binding.tvMemberNo.setText(getString(R.string.member_no_format, memberNo));

        if (binding.ivAvatar != null) {
            ImageLoaderHelper.loadImage(sessionManager.getProfilePhoto(), binding.ivAvatar, R.drawable.ic_member_avatar);
        }

        binding.ivNotificationBell.setOnClickListener(v -> {
            Intent intent = new Intent(requireContext(), com.example.ikimina.ui.common.NotificationsActivity.class);
            startActivity(intent);
        });
        if (binding.flNotificationContainer != null) {
            binding.flNotificationContainer.setOnClickListener(v -> {
                Intent intent = new Intent(requireContext(), com.example.ikimina.ui.common.NotificationsActivity.class);
                startActivity(intent);
            });
        }

        binding.btnHeaderLogout.setOnClickListener(v -> {
            sessionManager.clearSession();
            Intent intent = new Intent(requireContext(), LoginActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            requireActivity().finishAffinity();
        });

        binding.tvViewAllHistory.setOnClickListener(v -> {
            if (getActivity() instanceof MemberDashboardActivity) {
                ((MemberDashboardActivity) getActivity()).navigateToTab(1); // 1 = History
            }
        });
    }

    private void setupRecyclerView() {
        transactionAdapter = new TransactionAdapter(requireContext(), txn -> {
            Intent intent = new Intent(requireContext(), TransactionDetailActivity.class);
            intent.putExtra("reference", txn.getTransactionReference());
            intent.putExtra("amount", txn.getAmount());
            intent.putExtra("type", txn.getType());
            intent.putExtra("date", txn.getCreatedAt());
            intent.putExtra("method", txn.getPaymentMethod());
            intent.putExtra("status", txn.getStatus());
            intent.putExtra("description", txn.getDescription());
            intent.putExtra("cooperative", sessionManager.getCooperativeName());
            startActivity(intent);
        });

        binding.rvMemberTransactions.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvMemberTransactions.setAdapter(transactionAdapter);
    }

    private void setupQuickActions() {
        binding.btnQuickContribute.setOnClickListener(v -> {
            if (!isContributionPeriodOpen) {
                new MaterialAlertDialogBuilder(requireContext())
                        .setTitle("🔒 " + getString(R.string.btn_contribute_locked))
                        .setIcon(R.drawable.ic_lock)
                        .setMessage(R.string.msg_period_closed_dialog)
                        .setPositiveButton(R.string.btn_close, null)
                        .show();
                return;
            }
            Intent intent = new Intent(requireContext(), MakeContributionActivity.class);
            startActivity(intent);
        });

        binding.btnQuickWithdraw.setOnClickListener(v -> {
            if (!isWithdrawalPeriodOpen) {
                new MaterialAlertDialogBuilder(requireContext())
                        .setTitle("🔒 " + getString(R.string.btn_withdraw_locked))
                        .setIcon(R.drawable.ic_lock)
                        .setMessage(R.string.msg_withdrawal_locked_dialog)
                        .setPositiveButton(R.string.btn_close, null)
                        .show();
                return;
            }
            Intent intent = new Intent(requireContext(), RequestWithdrawalActivity.class);
            startActivity(intent);
        });

        binding.btnApplyNewLoan.setOnClickListener(v -> {
            if (!canApplyLoan) {
                new MaterialAlertDialogBuilder(requireContext())
                        .setTitle(R.string.title_loan_not_allowed)
                        .setIcon(R.drawable.ic_lock)
                        .setMessage(!TextUtils.isEmpty(loanRestrictionReason) ? loanRestrictionReason : getString(R.string.msg_loan_not_allowed_desc))
                        .setPositiveButton(R.string.btn_close, null)
                        .show();
                return;
            }
            Intent intent = new Intent(requireContext(), ApplyLoanActivity.class);
            startActivity(intent);
        });

        binding.btnMakeRepayment.setOnClickListener(v -> {
            Intent intent = new Intent(requireContext(), RepayLoanActivity.class);
            if (activeLoanId > 0 && currentLoanBalance > 0) {
                intent.putExtra("loan_id", activeLoanId);
                intent.putExtra("loan_reference", activeLoanRef);
                intent.putExtra("outstanding_balance", currentLoanBalance);
                intent.putExtra("monthly_installment", activeLoanMonthly);
                intent.putExtra("principal_amount", activeLoanPrincipal);
                intent.putExtra("amount_repaid", activeLoanRepaid);
            }
            startActivity(intent);
        });
    }

    private void checkContributionAndWithdrawalPeriodLocks() {
        long coopId = sessionManager.getCooperativeId() != null ? sessionManager.getCooperativeId() : 1L;
        long userId = sessionManager.getUserId();

        // 1. Check Contribution Period Lock with real-time metadata
        repository.getApiService().getActiveContributionPeriod(coopId, userId).enqueue(new Callback<ApiResponse<JsonObject>>() {
            @Override
            public void onResponse(Call<ApiResponse<JsonObject>> call, Response<ApiResponse<JsonObject>> response) {
                if (!isAdded() || binding == null) return;
                boolean open = false;
                String periodName = null;
                String deadline = null;
                double sharePrice = 10000.0;

                long secondsRemaining = 0L;
                if (response.isSuccessful() && response.body() != null) {
                    ApiResponse<JsonObject> body = response.body();
                    JsonObject root = body.getData();
                    open = body.hasActivePeriod() ||
                            (root != null && root.has("status") && "OPEN".equalsIgnoreCase(root.get("status").getAsString()));
                    if (open && root != null) {
                        periodName = root.has("name") ? root.get("name").getAsString() : null;
                        deadline = root.has("deadline_formatted") ? root.get("deadline_formatted").getAsString() : null;
                        if (root.has("share_price")) {
                            sharePrice = root.get("share_price").getAsDouble();
                        }
                        if (root.has("seconds_remaining") && !root.get("seconds_remaining").isJsonNull()) {
                            secondsRemaining = root.get("seconds_remaining").getAsLong();
                        }
                    }
                }
                isContributionPeriodOpen = open;
                applyContributionButtonState(open, periodName, deadline, sharePrice, secondsRemaining);
            }

            @Override
            public void onFailure(Call<ApiResponse<JsonObject>> call, Throwable t) {
                if (!isAdded() || binding == null) return;
                applyContributionButtonState(isContributionPeriodOpen, null, null, 10000.0, 0L);
            }
        });

        // 2. Check Withdrawal Period Lock
        repository.getApiService().getActiveWithdrawalPeriod(coopId).enqueue(new Callback<ApiResponse<JsonObject>>() {
            @Override
            public void onResponse(Call<ApiResponse<JsonObject>> call, Response<ApiResponse<JsonObject>> response) {
                if (!isAdded() || binding == null) return;
                boolean open = false;
                if (response.isSuccessful() && response.body() != null) {
                    ApiResponse<JsonObject> body = response.body();
                    open = Boolean.TRUE.equals(body.hasActivePeriod()) ||
                            (body.getData() != null && body.getData().has("status") && "OPEN".equalsIgnoreCase(body.getData().get("status").getAsString()));
                }
                isWithdrawalPeriodOpen = open;
                applyWithdrawalButtonState(open);
            }

            @Override
            public void onFailure(Call<ApiResponse<JsonObject>> call, Throwable t) {
                if (!isAdded() || binding == null) return;
                applyWithdrawalButtonState(isWithdrawalPeriodOpen);
            }
        });
    }

    private void applyContributionButtonState(boolean isOpen, String periodName, String deadline, double sharePrice, long secondsRemaining) {
        if (!isAdded() || binding == null) return;
        requireActivity().runOnUiThread(() -> {
            if (periodCountDownTimer != null) {
                periodCountDownTimer.cancel();
                periodCountDownTimer = null;
            }

            if (isOpen) {
                // Button in OPEN state: High-visibility gold background, dark green text, no lock icon
                binding.btnQuickContribute.setIcon(null);
                binding.btnQuickContribute.setText(R.string.dashboard_btn_contribute);
                binding.btnQuickContribute.setBackgroundTintList(
                        ContextCompat.getColorStateList(requireContext(), R.color.primary_gold));
                binding.btnQuickContribute.setTextColor(
                        ContextCompat.getColor(requireContext(), R.color.main_dark_green));
                binding.btnQuickContribute.setAlpha(1.0f);

                // Update Active Period Communication Banner
                if (binding.cardPeriodBanner != null) {
                    binding.cardPeriodBanner.setVisibility(View.VISIBLE);
                    binding.ivPeriodStatusDot.setImageResource(R.drawable.ic_check_green);
                    binding.ivPeriodStatusDot.setColorFilter(
                            ContextCompat.getColor(requireContext(), R.color.status_success));
                    String title = (periodName != null && !periodName.isEmpty())
                            ? getString(R.string.lbl_period_open_badge) + ": " + periodName
                            : getString(R.string.lbl_period_open_badge);
                    binding.tvPeriodStatusBannerTitle.setText(title);

                    if (secondsRemaining > 0) {
                        periodCountDownTimer = new CountDownTimer(secondsRemaining * 1000L, 1000L) {
                            @Override
                            public void onTick(long millisUntilFinished) {
                                if (!isAdded() || binding == null) return;
                                long totalSec = millisUntilFinished / 1000L;
                                long days = totalSec / 86400L;
                                long hours = (totalSec % 86400L) / 3600L;
                                long mins = (totalSec % 3600L) / 60L;
                                long secs = totalSec % 60L;
                                String countdown = getString(R.string.lbl_countdown_remaining_format, days, hours, mins, secs);
                                binding.tvPeriodStatusBannerSubtitle.setText(countdown);
                            }

                            @Override
                            public void onFinish() {
                                if (!isAdded() || binding == null) return;
                                isContributionPeriodOpen = false;
                                applyContributionButtonState(false, null, null, sharePrice, 0L);
                                Toast.makeText(requireContext(), R.string.lbl_period_closed_auto_locked, Toast.LENGTH_LONG).show();
                            }
                        }.start();
                    } else if (deadline != null && !deadline.isEmpty()) {
                        binding.tvPeriodStatusBannerSubtitle.setText(getString(R.string.lbl_period_open_desc) + " • " + deadline);
                    } else {
                        binding.tvPeriodStatusBannerSubtitle.setText(getString(R.string.lbl_period_open_desc));
                    }
                }
            } else {
                // Button in CLOSED / LOCKED state: Lock icon clearly visible, locked text, muted styling
                binding.btnQuickContribute.setIconResource(R.drawable.ic_lock);
                binding.btnQuickContribute.setIconGravity(MaterialButton.ICON_GRAVITY_TEXT_START);
                binding.btnQuickContribute.setIconTint(
                        ContextCompat.getColorStateList(requireContext(), R.color.main_dark_green));
                binding.btnQuickContribute.setText(R.string.btn_contribute_locked_compact);
                binding.btnQuickContribute.setBackgroundTintList(
                        ContextCompat.getColorStateList(requireContext(), R.color.divider_soft_gray));
                binding.btnQuickContribute.setTextColor(
                        ContextCompat.getColor(requireContext(), R.color.main_dark_green));
                binding.btnQuickContribute.setAlpha(0.95f);

                // Update Closed Period Communication Banner
                if (binding.cardPeriodBanner != null) {
                    binding.cardPeriodBanner.setVisibility(View.VISIBLE);
                    binding.ivPeriodStatusDot.setImageResource(R.drawable.ic_lock);
                    binding.ivPeriodStatusDot.setColorFilter(
                            ContextCompat.getColor(requireContext(), R.color.status_error));
                    binding.tvPeriodStatusBannerTitle.setText(R.string.lbl_period_closed_badge);
                    binding.tvPeriodStatusBannerSubtitle.setText(R.string.lbl_period_closed_notice);
                }
            }
        });
    }

    private void applyWithdrawalButtonState(boolean isOpen) {
        if (!isAdded() || binding == null) return;
        requireActivity().runOnUiThread(() -> {
            if (isOpen) {
                binding.btnQuickWithdraw.setIcon(null);
                binding.btnQuickWithdraw.setText(R.string.dashboard_btn_withdraw);
                binding.btnQuickWithdraw.setAlpha(1.0f);
            } else {
                binding.btnQuickWithdraw.setIconResource(R.drawable.ic_lock);
                binding.btnQuickWithdraw.setIconGravity(MaterialButton.ICON_GRAVITY_TEXT_START);
                binding.btnQuickWithdraw.setIconTint(ContextCompat.getColorStateList(requireContext(), R.color.primary_gold));
                binding.btnQuickWithdraw.setText(R.string.btn_withdraw_locked);
                binding.btnQuickWithdraw.setAlpha(0.85f);
            }
        });
    }

    public void loadDashboardData() {
        long userId = sessionManager.getUserId();
        if (userId <= 0) return;

        repository.loadMemberDashboard(userId, new IkiminaRepository.RepositoryCallback<JsonObject>() {
            @Override
            public void onSuccess(JsonObject data) {
                if (!isAdded()) return;
                requireActivity().runOnUiThread(() -> {
                    // Refresh and display user's own profile photo from database
                    if (data.has("user") && !data.get("user").isJsonNull()) {
                        JsonObject uObj = data.getAsJsonObject("user");
                        if (uObj.has("profile_photo")) {
                            String pPhoto = !uObj.get("profile_photo").isJsonNull() ? uObj.get("profile_photo").getAsString().trim() : null;
                            if (pPhoto != null && !pPhoto.isEmpty() && !"null".equalsIgnoreCase(pPhoto)) {
                                sessionManager.setProfilePhoto(pPhoto);
                                if (binding.ivAvatar != null) {
                                    ImageLoaderHelper.loadImage(pPhoto, binding.ivAvatar, R.drawable.ic_member_avatar);
                                }
                            } else {
                                sessionManager.setProfilePhoto(null);
                                if (binding.ivAvatar != null) {
                                    ImageLoaderHelper.loadImage(null, binding.ivAvatar, R.drawable.ic_member_avatar);
                                }
                            }
                        }
                    }

                    double balance = 0.0;
                    double shareBal = 0.0;
                    int shares = 0;

                    if (data.has("savings")) {
                        JsonObject sav = data.getAsJsonObject("savings");
                        balance = sav.has("confirmed_balance") ? sav.get("confirmed_balance").getAsDouble() : 0.0;
                        shareBal = sav.has("share_balance") ? sav.get("share_balance").getAsDouble() : 0.0;
                        shares = sav.has("shares_count") ? sav.get("shares_count").getAsInt() : 0;

                        currentSavingsBalance = balance;
                        currentShareBalance = shareBal;
                        currentSharesCount = shares;
                        updateBalanceDisplay();
                        binding.tvShareCapitalInfo.setText(getString(R.string.share_capital_format, currencyFormat.format(shareBal), shares));
                    } else {
                        currentSavingsBalance = balance;
                        updateBalanceDisplay();
                    }

                    // Parse loan eligibility
                    if (data.has("loan_eligibility") && !data.get("loan_eligibility").isJsonNull()) {
                        JsonObject elig = data.getAsJsonObject("loan_eligibility");
                        canApplyLoan = elig.has("can_apply") && elig.get("can_apply").getAsBoolean();
                        loanRestrictionReason = elig.has("restriction_reason") && !elig.get("restriction_reason").isJsonNull()
                                ? elig.get("restriction_reason").getAsString() : null;
                        hasPendingLoan = elig.has("has_pending_loan") && elig.get("has_pending_loan").getAsBoolean();
                        pendingLoanRef = elig.has("pending_loan_reference") && !elig.get("pending_loan_reference").isJsonNull()
                                ? elig.get("pending_loan_reference").getAsString() : null;
                        if (elig.has("total_contribution") && !elig.get("total_contribution").isJsonNull()) {
                            memberContributionLimit = elig.get("total_contribution").getAsDouble();
                        } else if (elig.has("max_loan_limit") && !elig.get("max_loan_limit").isJsonNull()) {
                            memberContributionLimit = elig.get("max_loan_limit").getAsDouble();
                        }
                    }

                    double outBal = 0.0;
                    if (data.has("active_loan") && !data.get("active_loan").isJsonNull()) {
                        JsonObject loan = data.getAsJsonObject("active_loan");
                        activeLoanId = loan.has("id") ? loan.get("id").getAsLong() : 1L;
                        outBal = loan.has("outstanding_balance") ? loan.get("outstanding_balance").getAsDouble() : 0.0;
                        double origPrincipal = loan.has("principal_amount") ? loan.get("principal_amount").getAsDouble() : 0.0;
                        activeLoanPrincipal = origPrincipal;
                        double monthly = loan.has("monthly_installment") ? loan.get("monthly_installment").getAsDouble() : 0.0;
                        activeLoanMonthly = monthly;
                        activeLoanRepaid = loan.has("amount_repaid") ? loan.get("amount_repaid").getAsDouble() : 0.0;
                        String ref = loan.has("loan_reference") ? loan.get("loan_reference").getAsString() : "LOAN";
                        activeLoanRef = ref;
                        String loanStatus = loan.has("status") ? loan.get("status").getAsString() : "ACTIVE";
                        boolean isSettled = outBal <= 0.01
                                || "COMPLETED".equalsIgnoreCase(loanStatus)
                                || "PAID".equalsIgnoreCase(loanStatus)
                                || "CLOSED".equalsIgnoreCase(loanStatus)
                                || (origPrincipal > 0 && activeLoanRepaid >= (origPrincipal * 1.09 - 1.0));

                        binding.tvLoanTitle.setText(getString(R.string.active_loan_title_ref_fmt, ref));
                        if (isSettled) {
                            binding.tvLoanStatusBadge.setText(R.string.lbl_loan_settled_badge);
                            binding.tvLoanStatusBadge.setBackgroundResource(R.drawable.bg_badge_success);
                            binding.tvLoanStatusBadge.setTextColor(ContextCompat.getColor(requireContext(), R.color.status_success));
                            binding.tvLoanBalance.setText("0 RWF");
                            binding.tvLoanBalance.setTextColor(ContextCompat.getColor(requireContext(), R.color.status_success));
                            binding.tvLoanMeta.setText(R.string.lbl_loan_settled_no_pending);
                            binding.btnMakeRepayment.setVisibility(View.GONE);
                            binding.btnApplyNewLoan.setVisibility(View.VISIBLE);
                            binding.btnApplyNewLoan.setText(R.string.dashboard_btn_apply_loan);
                        } else {
                            binding.tvLoanStatusBadge.setText(loanStatus);
                            binding.tvLoanStatusBadge.setBackgroundResource(R.drawable.bg_badge_pending);
                            binding.tvLoanStatusBadge.setTextColor(ContextCompat.getColor(requireContext(), R.color.status_warning));
                            binding.tvLoanBalance.setText(currencyFormat.format(outBal) + " RWF");
                            binding.tvLoanBalance.setTextColor(ContextCompat.getColor(requireContext(), R.color.main_text_charcoal));
                            binding.tvLoanMeta.setText(getString(R.string.loan_meta_detail_format, currencyFormat.format(origPrincipal)));
                            binding.btnMakeRepayment.setVisibility(View.VISIBLE);
                            binding.btnMakeRepayment.setText(getString(R.string.btn_make_repayment_format, currencyFormat.format(monthly)));
                            binding.btnApplyNewLoan.setVisibility(View.VISIBLE);
                            binding.btnApplyNewLoan.setText(R.string.dashboard_btn_apply_loan);
                        }

                        final double currentOutBal = isSettled ? 0.0 : outBal;
                        final String finalStatus = isSettled ? "COMPLETED" : loanStatus;
                        binding.cardActiveLoan.setOnClickListener(v -> {
                            Intent intent = new Intent(requireContext(), com.example.ikimina.ui.common.LoanDetailActivity.class);
                            intent.putExtra("loan_id", activeLoanId);
                            intent.putExtra("loan_reference", ref);
                            intent.putExtra("borrower_name", sessionManager.getUserName());
                            intent.putExtra("principal", origPrincipal);
                            intent.putExtra("outstanding", currentOutBal);
                            intent.putExtra("status", finalStatus);
                            intent.putExtra("purpose", "Cooperative Credit Facility");
                            intent.putExtra("term_months", 6);
                            intent.putExtra("monthly_installment", monthly);
                            intent.putExtra("amount_repaid", activeLoanRepaid);
                            startActivity(intent);
                        });
                    } else if (data.has("pending_loan") && !data.get("pending_loan").isJsonNull()) {
                        JsonObject pLoan = data.getAsJsonObject("pending_loan");
                        String pRef = pLoan.has("loan_reference") ? pLoan.get("loan_reference").getAsString() : "LOAN";
                        double pPrincipal = pLoan.has("principal_amount") ? pLoan.get("principal_amount").getAsDouble() : 0.0;
                        binding.tvLoanTitle.setText(getString(R.string.lbl_loan_application_ref_format, pRef));
                        binding.tvLoanStatusBadge.setText(R.string.status_pending_review_badge);
                        binding.tvLoanStatusBadge.setBackgroundResource(R.drawable.bg_badge_pending);
                        binding.tvLoanStatusBadge.setTextColor(ContextCompat.getColor(requireContext(), R.color.status_warning));
                        binding.tvLoanBalance.setText(currencyFormat.format(pPrincipal) + " RWF");
                        binding.tvLoanMeta.setText(R.string.lbl_loan_under_review_president);
                        binding.btnMakeRepayment.setVisibility(View.GONE);
                        binding.btnApplyNewLoan.setVisibility(View.VISIBLE);
                        binding.btnApplyNewLoan.setText(R.string.lbl_application_pending_btn);
                    } else {
                        double eligibleBorrowingCeiling = memberContributionLimit > 0 ? memberContributionLimit : (balance > 0 ? balance : 0.0);
                        binding.tvLoanTitle.setText(R.string.coop_credit_facility_title);
                        if (!canApplyLoan) {
                            binding.tvLoanStatusBadge.setText(R.string.status_locked_badge);
                            binding.tvLoanStatusBadge.setBackgroundResource(R.drawable.bg_badge_pending);
                            binding.tvLoanStatusBadge.setTextColor(ContextCompat.getColor(requireContext(), R.color.danger_red));
                            binding.tvLoanBalance.setText(currencyFormat.format(eligibleBorrowingCeiling) + " RWF");
                            binding.tvLoanMeta.setText(loanRestrictionReason != null ? loanRestrictionReason : getString(R.string.lbl_loan_requests_not_permitted));
                            binding.btnMakeRepayment.setVisibility(View.GONE);
                            binding.btnApplyNewLoan.setVisibility(View.VISIBLE);
                            binding.btnApplyNewLoan.setText(R.string.lbl_loans_locked_btn);
                        } else {
                            binding.tvLoanStatusBadge.setText(R.string.status_no_active_loan);
                            binding.tvLoanStatusBadge.setBackgroundResource(R.drawable.bg_badge_success);
                            binding.tvLoanStatusBadge.setTextColor(ContextCompat.getColor(requireContext(), R.color.status_success));
                            binding.tvLoanBalance.setText(currencyFormat.format(eligibleBorrowingCeiling) + " RWF");
                            if (eligibleBorrowingCeiling <= 0) {
                                binding.tvLoanMeta.setText(R.string.lbl_loan_no_eligible_contribution_required);
                            } else {
                                binding.tvLoanMeta.setText(R.string.lbl_eligible_limit_100_percent);
                            }
                            binding.btnMakeRepayment.setVisibility(View.GONE);
                            binding.btnApplyNewLoan.setVisibility(View.VISIBLE);
                            binding.btnApplyNewLoan.setText(R.string.dashboard_btn_apply_loan);
                        }
                    }
                    currentLoanBalance = outBal;

                    int txnCount = 0;
                    List<LocalTransaction> list = new ArrayList<>();
                    if (data.has("recent_transactions") && data.get("recent_transactions").isJsonArray()) {
                        JsonArray arr = data.getAsJsonArray("recent_transactions");
                        for (JsonElement el : arr) {
                            JsonObject t = el.getAsJsonObject();
                            list.add(new LocalTransaction(
                                    t.get("id").getAsLong(),
                                    t.get("transaction_reference").getAsString(),
                                    sessionManager.getCooperativeId() != null ? sessionManager.getCooperativeId() : 1L,
                                    userId,
                                    t.get("type").getAsString(),
                                    t.get("amount").getAsDouble(),
                                    t.has("payment_method") ? t.get("payment_method").getAsString() : "MTN Mobile Money",
                                    t.has("status") ? t.get("status").getAsString() : "COMPLETED",
                                    t.has("description") ? t.get("description").getAsString() : "",
                                    t.has("created_at") ? t.get("created_at").getAsString() : "Just now"
                            ));
                        }
                        txnCount = list.size();
                        currentTransactionsList.clear();
                        currentTransactionsList.addAll(list);
                        transactionAdapter.setItems(list);
                        binding.tvEmptyTransactions.setVisibility(list.isEmpty() ? View.VISIBLE : View.GONE);
                    }

                    // Save confirmed savings & transactions to local Room SQLite cache for offline mode & audit
                    final double finalBal = balance;
                    final double finalShareBal = shareBal;
                    final int finalShares = shares;
                    final List<LocalTransaction> finalTransactions = new ArrayList<>(list);
                    com.example.ikimina.data.local.IkiminaDatabase.databaseWriteExecutor.execute(() -> {
                        try {
                            com.example.ikimina.data.local.IkiminaDatabase db = com.example.ikimina.data.local.IkiminaDatabase.getInstance(requireContext());
                            db.financialDao().insertSavings(new com.example.ikimina.data.local.entity.LocalSavings(
                                    userId,
                                    sessionManager.getCooperativeId() != null ? sessionManager.getCooperativeId() : 1L,
                                    finalBal,
                                    finalShareBal,
                                    finalShares,
                                    "ACTIVE",
                                    System.currentTimeMillis()
                            ));
                            if (!finalTransactions.isEmpty()) {
                                db.financialDao().insertTransactions(finalTransactions);
                            }
                        } catch (Exception ignored) {}
                    });

                    binding.swipeRefreshMember.setRefreshing(false);
                    updateNotificationBadge();
                });
            }

            @Override
            public void onError(String error) {
                if (!isAdded()) return;
                requireActivity().runOnUiThread(() -> {
                    binding.swipeRefreshMember.setRefreshing(false);
                    Toast.makeText(requireContext(), "Status: " + error, Toast.LENGTH_SHORT).show();
                });
            }
        });
    }

    private void updateNotificationBadge() {
        long userId = sessionManager.getUserId() > 0 ? sessionManager.getUserId() : 1L;
        repository.loadMemberNotifications(userId, "ALL", new IkiminaRepository.RepositoryCallback<JsonObject>() {
            @Override
            public void onSuccess(JsonObject data) {
                if (!isAdded()) return;
                requireActivity().runOnUiThread(() -> {
                    int unread = data != null && data.has("unread_count") ? data.get("unread_count").getAsInt() : 0;
                    if (binding.tvNotificationBadge != null) {
                        if (unread > 0) {
                            binding.tvNotificationBadge.setVisibility(View.VISIBLE);
                            binding.tvNotificationBadge.setText(unread > 9 ? "9+" : String.valueOf(unread));
                        } else {
                            binding.tvNotificationBadge.setVisibility(View.GONE);
                        }
                    }
                });
            }

            @Override
            public void onError(String error) {}
        });
    }

    @Override
    public void onResume() {
        super.onResume();
        if (binding != null && binding.ivAvatar != null && sessionManager != null) {
            ImageLoaderHelper.loadImage(sessionManager.getProfilePhoto(), binding.ivAvatar, R.drawable.ic_member_avatar);
        }
        loadDashboardData();
        checkContributionAndWithdrawalPeriodLocks();
        periodPollHandler.removeCallbacks(periodPollRunnable);
        periodPollHandler.postDelayed(periodPollRunnable, 15000);
    }

    @Override
    public void onPause() {
        super.onPause();
        periodPollHandler.removeCallbacks(periodPollRunnable);
        if (periodCountDownTimer != null) {
            periodCountDownTimer.cancel();
            periodCountDownTimer = null;
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        periodPollHandler.removeCallbacks(periodPollRunnable);
        if (periodCountDownTimer != null) {
            periodCountDownTimer.cancel();
            periodCountDownTimer = null;
        }
    }
}

package com.example.ikimina.ui.president;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.ikimina.R;
import com.example.ikimina.data.model.PeriodMemberProgressItem;
import com.example.ikimina.data.repository.IkiminaRepository;
import com.example.ikimina.data.session.SecureSessionManager;
import com.example.ikimina.databinding.ActivityPresidentPeriodProgressBinding;
import com.example.ikimina.ui.adapter.PeriodMemberProgressAdapter;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class PresidentPeriodProgressActivity extends com.example.ikimina.ui.common.BaseActivity implements PeriodMemberProgressAdapter.OnMemberProgressActionListener {

    private ActivityPresidentPeriodProgressBinding binding;
    private IkiminaRepository repository;
    private SecureSessionManager sessionManager;
    private PeriodMemberProgressAdapter adapter;

    private long periodId = 1L;
    private String periodName = "Contribution Period";
    private String periodStatus = "OPEN";
    private double sharePrice = 10000.0;
    private boolean periodIsOpen = true;

    private final List<PeriodMemberProgressItem> fullMemberList = new ArrayList<>();
    private final DecimalFormat currencyFormat = new DecimalFormat("#,##0");

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityPresidentPeriodProgressBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        repository = IkiminaRepository.getInstance(this);
        sessionManager = SecureSessionManager.getInstance(this);

        extractIntentData();
        setupToolbar();
        setupRecyclerView();
        setupFiltersAndSearch();

        binding.swipeRefreshProgress.setOnRefreshListener(this::loadProgressData);
        binding.btnRefreshProgress.setOnClickListener(v -> loadProgressData());

        loadProgressData();
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadProgressData();
    }

    private void extractIntentData() {
        Intent intent = getIntent();
        periodId = intent.getLongExtra("period_id", 0L);
        if (intent.hasExtra("period_name")) {
            periodName = intent.getStringExtra("period_name");
            binding.tvHeaderPeriodTitle.setText(periodName);
        }
        if (intent.hasExtra("period_dates")) {
            binding.tvHeaderPeriodDates.setText(intent.getStringExtra("period_dates"));
        }
        if (intent.hasExtra("period_status")) {
            periodStatus = intent.getStringExtra("period_status");
            updatePeriodStatusBadge(periodStatus);
        }
    }

    private void setupToolbar() {
        binding.btnBack.setOnClickListener(v -> finish());
    }

    private void updatePeriodStatusBadge(String status) {
        if (status == null) status = "OPEN";
        periodStatus = status.toUpperCase(Locale.ROOT);
        periodIsOpen = "OPEN".equalsIgnoreCase(periodStatus);

        binding.tvHeaderPeriodStatus.setText(periodStatus);
        if (periodIsOpen) {
            binding.tvHeaderPeriodStatus.setBackgroundResource(R.drawable.bg_badge_success);
            binding.tvHeaderPeriodStatus.setTextColor(ContextCompat.getColor(this, R.color.status_success));
        } else {
            binding.tvHeaderPeriodStatus.setBackgroundResource(R.drawable.bg_badge_primary);
            binding.tvHeaderPeriodStatus.setTextColor(ContextCompat.getColor(this, R.color.primary_gold));
        }
    }

    private void setupRecyclerView() {
        adapter = new PeriodMemberProgressAdapter(this, this);
        binding.rvMemberProgressList.setLayoutManager(new LinearLayoutManager(this));
        binding.rvMemberProgressList.setAdapter(adapter);
    }

    private void setupFiltersAndSearch() {
        // Real-time Search TextWatcher
        binding.etSearchMemberProgress.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                applyCurrentFilters();
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        // Filter Chips Listener
        binding.chipGroupProgressFilter.setOnCheckedChangeListener((group, checkedId) -> {
            applyCurrentFilters();
        });

        // Quick Filter Buttons inside Penalties Overview Card
        binding.btnQuickFilterPenaltiesToPay.setOnClickListener(v -> {
            binding.chipGroupProgressFilter.check(R.id.chipFilterPenaltiesToPay);
            applyCurrentFilters();
        });

        binding.btnQuickFilterPenaltiesPaid.setOnClickListener(v -> {
            binding.chipGroupProgressFilter.check(R.id.chipFilterPenaltiesPaid);
            applyCurrentFilters();
        });
    }

    private int getSelectedFilterMode() {
        int checkedId = binding.chipGroupProgressFilter.getCheckedChipId();
        if (checkedId == R.id.chipFilterContributed) {
            return PeriodMemberProgressAdapter.FILTER_CONTRIBUTED;
        } else if (checkedId == R.id.chipFilterNotContributed) {
            return PeriodMemberProgressAdapter.FILTER_NOT_CONTRIBUTED;
        } else if (checkedId == R.id.chipFilterPending) {
            return PeriodMemberProgressAdapter.FILTER_PENDING;
        } else if (checkedId == R.id.chipFilterPenaltiesToPay) {
            return PeriodMemberProgressAdapter.FILTER_PENALTIES_TO_PAY;
        } else if (checkedId == R.id.chipFilterPenaltiesPaid) {
            return PeriodMemberProgressAdapter.FILTER_PENALTIES_PAID;
        }
        return PeriodMemberProgressAdapter.FILTER_ALL;
    }

    private void applyCurrentFilters() {
        String query = binding.etSearchMemberProgress.getText() != null
                ? binding.etSearchMemberProgress.getText().toString().trim() : "";
        int mode = getSelectedFilterMode();

        adapter.filter(query, mode);
        updateFilteredCountUI();
    }

    private void updateFilteredCountUI() {
        int count = adapter.getDisplayedCount();
        binding.tvFilteredCount.setText(count == 1
                ? getString(R.string.lbl_filter_roster_single_format)
                : getString(R.string.lbl_filter_roster_count_format, count));
        binding.layoutEmptyProgress.setVisibility(count == 0 ? View.VISIBLE : View.GONE);
    }

    private void loadProgressData() {
        binding.pbLoadingProgress.setVisibility(View.VISIBLE);
        binding.swipeRefreshProgress.setRefreshing(true);

        repository.fetchContributionPeriodProgress(periodId, new IkiminaRepository.RepositoryCallback<JsonObject>() {
            @Override
            public void onSuccess(JsonObject root) {
                runOnUiThread(() -> {
                    binding.pbLoadingProgress.setVisibility(View.GONE);
                    binding.swipeRefreshProgress.setRefreshing(false);

                    if (root == null) return;
                    final JsonObject dataObj = (root.has("data") && root.get("data").isJsonObject())
                            ? root.getAsJsonObject("data")
                            : root;

                    // 1. Period Details
                    if (dataObj.has("period") && dataObj.get("period").isJsonObject()) {
                        JsonObject pObj = dataObj.getAsJsonObject("period");
                        if (pObj.has("id")) {
                            periodId = pObj.get("id").getAsLong();
                        }
                        periodName = pObj.has("name") ? pObj.get("name").getAsString() : periodName;
                        String start = pObj.has("start_datetime") ? pObj.get("start_datetime").getAsString() : "";
                        String end = pObj.has("end_datetime") ? pObj.get("end_datetime").getAsString() : "";
                        String status = pObj.has("status") ? pObj.get("status").getAsString() : periodStatus;
                        sharePrice = pObj.has("share_price") ? pObj.get("share_price").getAsDouble() : 10000.0;

                        binding.tvHeaderPeriodTitle.setText(periodName);
                        binding.tvHeaderPeriodDates.setText(start + " — " + end);
                        updatePeriodStatusBadge(status);
                    }

                    // 2. Summary & KPI Metrics
                    int totalMembers = 0;
                    int contributorsCount = 0;
                    int pendingCount = 0;
                    int nonContributorsCount = 0;
                    double totalCollected = 0.0;
                    double targetAmount = 0.0;
                    double collectionRate = 0.0;

                    int unpaidPenaltiesCount = 0;
                    double unpaidPenaltiesAmount = 0.0;
                    int paidPenaltiesCount = 0;
                    double paidPenaltiesAmount = 0.0;
                    int totalPenaltiesCount = 0;
                    double totalPenaltiesAmount = 0.0;

                    if (dataObj.has("summary") && dataObj.get("summary").isJsonObject()) {
                        JsonObject sObj = dataObj.getAsJsonObject("summary");
                        totalMembers = sObj.has("total_active_members") ? sObj.get("total_active_members").getAsInt() : 0;
                        contributorsCount = sObj.has("contributors_count") ? sObj.get("contributors_count").getAsInt() : 0;
                        pendingCount = sObj.has("pending_count") ? sObj.get("pending_count").getAsInt() : 0;
                        nonContributorsCount = sObj.has("non_contributors_count") ? sObj.get("non_contributors_count").getAsInt() : 0;
                        totalCollected = sObj.has("total_amount") ? sObj.get("total_amount").getAsDouble() : 0.0;
                        targetAmount = sObj.has("target_amount") ? sObj.get("target_amount").getAsDouble() : (totalMembers * sharePrice);
                        collectionRate = sObj.has("collection_rate") ? sObj.get("collection_rate").getAsDouble() : 0.0;

                        unpaidPenaltiesCount = sObj.has("unpaid_penalties_count") ? sObj.get("unpaid_penalties_count").getAsInt() : 0;
                        unpaidPenaltiesAmount = sObj.has("unpaid_penalties_amount") ? sObj.get("unpaid_penalties_amount").getAsDouble() : 0.0;
                        paidPenaltiesCount = sObj.has("paid_penalties_count") ? sObj.get("paid_penalties_count").getAsInt() : 0;
                        paidPenaltiesAmount = sObj.has("paid_penalties_amount") ? sObj.get("paid_penalties_amount").getAsDouble() : 0.0;
                        totalPenaltiesCount = sObj.has("total_penalties_count") ? sObj.get("total_penalties_count").getAsInt() : (unpaidPenaltiesCount + paidPenaltiesCount);
                        totalPenaltiesAmount = sObj.has("total_penalties_amount") ? sObj.get("total_penalties_amount").getAsDouble() : (unpaidPenaltiesAmount + paidPenaltiesAmount);
                    }

                    double outstanding = Math.max(0.0, targetAmount - totalCollected);

                    // Update Overview UI
                    binding.pbCollectionRate.setProgress((int) Math.round(collectionRate));
                    binding.tvCollectionRatePercent.setText(String.format(Locale.US, "%.1f%%", collectionRate));
                    binding.tvProgressRatioText.setText(contributorsCount + " of " + totalMembers + " Contributed • " + pendingCount + " Pending Approval • " + nonContributorsCount + " Not Contributed");
                    binding.tvTotalCollectedAmount.setText(currencyFormat.format(totalCollected) + " RWF");
                    binding.tvTargetAmount.setText(currencyFormat.format(targetAmount) + " RWF");
                    binding.tvOutstandingAmount.setText(currencyFormat.format(outstanding) + " RWF");

                    // Update Penalties Overview Card
                    binding.tvUnpaidPenaltiesAmount.setText(currencyFormat.format(unpaidPenaltiesAmount) + " RWF");
                    binding.tvUnpaidPenaltiesCount.setText(getString(R.string.lbl_unpaid_members_count_format, unpaidPenaltiesCount));

                    binding.tvPaidPenaltiesAmount.setText(currencyFormat.format(paidPenaltiesAmount) + " RWF");
                    binding.tvPaidPenaltiesCount.setText(getString(R.string.lbl_paid_members_count_format, paidPenaltiesCount));

                    binding.tvTotalPenaltiesBadge.setText(getString(R.string.lbl_total_penalties_badge_format,
                            totalPenaltiesCount, currencyFormat.format(totalPenaltiesAmount)));

                    // Prominent Pending Approval Notice Card
                    if (pendingCount > 0) {
                        binding.cardPendingNoticeBanner.setVisibility(View.VISIBLE);
                        binding.tvPendingNoticeTitle.setText(getString(R.string.lbl_pending_banner_title, pendingCount));
                        binding.tvPendingNoticeSubtitle.setText(getString(R.string.lbl_pending_banner_desc));
                        binding.btnQuickFilterPending.setText(getString(R.string.lbl_pending_approval_filter) + " (" + pendingCount + ")");
                        binding.btnQuickFilterPending.setOnClickListener(v -> {
                            binding.chipGroupProgressFilter.check(R.id.chipFilterPending);
                            applyCurrentFilters();
                        });
                    } else {
                        binding.cardPendingNoticeBanner.setVisibility(View.GONE);
                    }

                    // Update Filter Chips labels with accurate counts
                    binding.chipFilterAll.setText(getString(R.string.lbl_all_members_filter) + " (" + totalMembers + ")");
                    binding.chipFilterPending.setText(getString(R.string.lbl_pending_approval_filter) + " (" + pendingCount + ")");
                    binding.chipFilterContributed.setText(getString(R.string.lbl_contributed_filter) + " (" + contributorsCount + ")");
                    binding.chipFilterNotContributed.setText(getString(R.string.lbl_not_contributed_filter) + " (" + nonContributorsCount + ")");
                    binding.chipFilterPenaltiesToPay.setText(getString(R.string.lbl_filter_penalties_to_pay_count, unpaidPenaltiesCount));
                    binding.chipFilterPenaltiesPaid.setText(getString(R.string.lbl_filter_penalties_paid_count, paidPenaltiesCount));

                    // 3. Parse Members
                    fullMemberList.clear();

                    // Parse Pending Contributors (Awaiting President Approval)
                    if (dataObj.has("pending_contributors") && dataObj.get("pending_contributors").isJsonArray()) {
                        JsonArray pArr = dataObj.getAsJsonArray("pending_contributors");
                        for (JsonElement el : pArr) {
                            JsonObject p = el.getAsJsonObject();
                            long uId = p.has("user_id") ? p.get("user_id").getAsLong() : (p.has("id") ? p.get("id").getAsLong() : 0L);
                            long cId = p.has("contribution_id") ? p.get("contribution_id").getAsLong() : (p.has("id") ? p.get("id").getAsLong() : 0L);
                            String cRef = p.has("contribution_reference") && !p.get("contribution_reference").isJsonNull() ? p.get("contribution_reference").getAsString() : "";
                            String name = p.has("full_name") ? p.get("full_name").getAsString() : "Member";
                            String mNo = p.has("member_number") && !p.get("member_number").isJsonNull() ? p.get("member_number").getAsString() : "";
                            String phone = p.has("phone") && !p.get("phone").isJsonNull() ? p.get("phone").getAsString() : "";
                            String photo = p.has("profile_photo") && !p.get("profile_photo").isJsonNull() ? p.get("profile_photo").getAsString() : null;
                            int shares = p.has("shares_count") ? p.get("shares_count").getAsInt() : 1;
                            double amt = p.has("amount") ? p.get("amount").getAsDouble() : sharePrice;
                            String method = p.has("payment_method") && !p.get("payment_method").isJsonNull() ? p.get("payment_method").getAsString() : "MTN Mobile Money";
                            String date = p.has("created_at") && !p.get("created_at").isJsonNull() ? p.get("created_at").getAsString() : "";
                            boolean isLate = p.has("is_late") && p.get("is_late").getAsInt() == 1;

                            String penStatus = p.has("penalty_status") && !p.get("penalty_status").isJsonNull() ? p.get("penalty_status").getAsString() : "NONE";
                            double penAmt = p.has("penalty_amount") && !p.get("penalty_amount").isJsonNull() ? p.get("penalty_amount").getAsDouble() : 0.0;
                            String penReason = p.has("penalty_reason") && !p.get("penalty_reason").isJsonNull() ? p.get("penalty_reason").getAsString() : "";
                            String penRef = p.has("penalty_reference") && !p.get("penalty_reference").isJsonNull() ? p.get("penalty_reference").getAsString() : "";
                            String penPaidAt = p.has("penalty_paid_at") && !p.get("penalty_paid_at").isJsonNull() ? p.get("penalty_paid_at").getAsString() : "";

                            fullMemberList.add(new PeriodMemberProgressItem(
                                    uId, name, mNo, phone, photo, true, shares, amt, method, date, isLate,
                                    penStatus, penAmt, "NONE", true, cId, cRef,
                                    penReason, penRef, penPaidAt
                            ));
                        }
                    }

                    // Parse Contributors
                    if (dataObj.has("contributors") && dataObj.get("contributors").isJsonArray()) {
                        JsonArray cArr = dataObj.getAsJsonArray("contributors");
                        for (JsonElement el : cArr) {
                            JsonObject c = el.getAsJsonObject();
                            long uId = c.has("user_id") ? c.get("user_id").getAsLong() : (c.has("id") ? c.get("id").getAsLong() : 0L);
                            String name = c.has("full_name") ? c.get("full_name").getAsString() : "Member";
                            String mNo = c.has("member_number") && !c.get("member_number").isJsonNull() ? c.get("member_number").getAsString() : "";
                            String phone = c.has("phone") && !c.get("phone").isJsonNull() ? c.get("phone").getAsString() : "";
                            String photo = c.has("profile_photo") && !c.get("profile_photo").isJsonNull() ? c.get("profile_photo").getAsString() : null;
                            int shares = c.has("shares_count") ? c.get("shares_count").getAsInt() : 1;
                            double amt = c.has("amount") ? c.get("amount").getAsDouble() : sharePrice;
                            String method = c.has("payment_method") && !c.get("payment_method").isJsonNull() ? c.get("payment_method").getAsString() : "MTN Mobile Money";
                            String date = c.has("created_at") && !c.get("created_at").isJsonNull() ? c.get("created_at").getAsString() : "";
                            boolean isLate = c.has("is_late") && c.get("is_late").getAsInt() == 1;

                            String penStatus = c.has("penalty_status") && !c.get("penalty_status").isJsonNull() ? c.get("penalty_status").getAsString() : "NONE";
                            double penAmt = c.has("penalty_amount") && !c.get("penalty_amount").isJsonNull() ? c.get("penalty_amount").getAsDouble() : 0.0;
                            String penReason = c.has("penalty_reason") && !c.get("penalty_reason").isJsonNull() ? c.get("penalty_reason").getAsString() : "";
                            String penRef = c.has("penalty_reference") && !c.get("penalty_reference").isJsonNull() ? c.get("penalty_reference").getAsString() : "";
                            String penPaidAt = c.has("penalty_paid_at") && !c.get("penalty_paid_at").isJsonNull() ? c.get("penalty_paid_at").getAsString() : "";

                            fullMemberList.add(new PeriodMemberProgressItem(
                                    uId, name, mNo, phone, photo, true, shares, amt, method, date, isLate,
                                    penStatus, penAmt, "NONE", false, 0L, "",
                                    penReason, penRef, penPaidAt
                            ));
                        }
                    }

                    // Parse Non-Contributors
                    if (dataObj.has("non_contributors") && dataObj.get("non_contributors").isJsonArray()) {
                        JsonArray ncArr = dataObj.getAsJsonArray("non_contributors");
                        for (JsonElement el : ncArr) {
                            JsonObject nc = el.getAsJsonObject();
                            long uId = nc.has("id") ? nc.get("id").getAsLong() : 0L;
                            String name = nc.has("full_name") ? nc.get("full_name").getAsString() : "Member";
                            String mNo = nc.has("member_number") && !nc.get("member_number").isJsonNull() ? nc.get("member_number").getAsString() : "";
                            String phone = nc.has("phone") && !nc.get("phone").isJsonNull() ? nc.get("phone").getAsString() : "";
                            String photo = nc.has("profile_photo") && !nc.get("profile_photo").isJsonNull() ? nc.get("profile_photo").getAsString() : null;
                            String penStatus = nc.has("penalty_status") && !nc.get("penalty_status").isJsonNull() ? nc.get("penalty_status").getAsString() : "UNPAID";
                            double penAmt = nc.has("penalty_amount") && !nc.get("penalty_amount").isJsonNull() ? nc.get("penalty_amount").getAsDouble() : (sharePrice * 0.1);
                            String penReason = nc.has("penalty_reason") && !nc.get("penalty_reason").isJsonNull() ? nc.get("penalty_reason").getAsString() : "Missed contribution period";
                            String penRef = nc.has("penalty_reference") && !nc.get("penalty_reference").isJsonNull() ? nc.get("penalty_reference").getAsString() : "";
                            String penPaidAt = nc.has("penalty_paid_at") && !nc.get("penalty_paid_at").isJsonNull() ? nc.get("penalty_paid_at").getAsString() : "";
                            String lateReq = nc.has("late_request_status") && !nc.get("late_request_status").isJsonNull() ? nc.get("late_request_status").getAsString() : "NONE";

                            fullMemberList.add(new PeriodMemberProgressItem(
                                    uId, name, mNo, phone, photo, false, 0, 0.0, "", "", false,
                                    penStatus, penAmt, lateReq, false, 0L, "",
                                    penReason, penRef, penPaidAt
                            ));
                        }
                    }

                    // Populate Adapter
                    adapter.setItems(fullMemberList, sharePrice, periodIsOpen);
                    if (pendingCount > 0 && binding.chipGroupProgressFilter.getCheckedChipId() == R.id.chipFilterAll) {
                        binding.chipGroupProgressFilter.check(R.id.chipFilterPending);
                    }
                    applyCurrentFilters();
                });
            }

            @Override
            public void onError(String error) {
                runOnUiThread(() -> {
                    binding.pbLoadingProgress.setVisibility(View.GONE);
                    binding.swipeRefreshProgress.setRefreshing(false);
                    Toast.makeText(PresidentPeriodProgressActivity.this, "Error: " + error, Toast.LENGTH_SHORT).show();
                });
            }
        });
    }

    @Override
    public void onCallMember(PeriodMemberProgressItem item) {
        if (item == null || TextUtils.isEmpty(item.getPhone())) {
            Toast.makeText(this, "No phone number available for this member", Toast.LENGTH_SHORT).show();
            return;
        }
        try {
            Intent dialIntent = new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + item.getPhone()));
            startActivity(dialIntent);
        } catch (Exception e) {
            Toast.makeText(this, "Could not launch dialer: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    public void onRemindMember(PeriodMemberProgressItem item) {
        if (item == null || item.getUserId() <= 0) {
            Toast.makeText(this, "No valid member selected", Toast.LENGTH_SHORT).show();
            return;
        }

        binding.pbLoadingProgress.setVisibility(View.VISIBLE);
        long presidentId = sessionManager.getUserId() > 0 ? sessionManager.getUserId() : 2L;

        repository.remindMemberToContribute(periodId, item.getUserId(), presidentId, new IkiminaRepository.RepositoryCallback<JsonObject>() {
            @Override
            public void onSuccess(JsonObject data) {
                runOnUiThread(() -> {
                    binding.pbLoadingProgress.setVisibility(View.GONE);
                    new MaterialAlertDialogBuilder(PresidentPeriodProgressActivity.this)
                            .setTitle(R.string.reminder_sent_title)
                            .setMessage(getString(R.string.reminder_sent_message, item.getFullName()))
                            .setIcon(R.drawable.ic_check_green)
                            .setPositiveButton(R.string.btn_ok, null)
                            .setNeutralButton(R.string.lbl_send_sms_also, (d, w) -> sendSmsReminderFallback(item))
                            .show();
                });
            }

            @Override
            public void onError(String error) {
                runOnUiThread(() -> {
                    binding.pbLoadingProgress.setVisibility(View.GONE);
                    Toast.makeText(PresidentPeriodProgressActivity.this, "Reminder Error: " + error, Toast.LENGTH_LONG).show();
                });
            }
        });
    }

    private void sendSmsReminderFallback(PeriodMemberProgressItem item) {
        if (item == null || TextUtils.isEmpty(item.getPhone())) {
            Toast.makeText(this, "No phone number available for this member", Toast.LENGTH_SHORT).show();
            return;
        }

        String coopName = sessionManager.getCooperativeName();
        if (TextUtils.isEmpty(coopName)) coopName = "IKIMINA";

        String expectedAmountStr = currencyFormat.format(sharePrice);
        String reminderMsg = getString(R.string.sms_reminder_template,
                item.getFullName(), coopName, expectedAmountStr, periodName);

        try {
            Intent smsIntent = new Intent(Intent.ACTION_VIEW);
            smsIntent.setData(Uri.parse("sms:" + item.getPhone()));
            smsIntent.putExtra("sms_body", reminderMsg);
            startActivity(smsIntent);
        } catch (Exception e) {
            Toast.makeText(this, "Could not launch SMS app: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    public void onRecordPayment(PeriodMemberProgressItem item) {
        if (item == null || item.getUserId() <= 0) return;

        final String[] paymentMethods = new String[]{"CASH (Recorded by President)", "MTN Mobile Money", "Airtel Money"};
        final int[] selectedMethod = {0};

        String expectedAmtStr = currencyFormat.format(sharePrice);
        String prompt = getString(R.string.lbl_record_payment_prompt, expectedAmtStr, item.getFullName(), item.getMemberNumber());

        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.lbl_record_member_payment_title)
                .setMessage(prompt + "\n\nSelect Payment Method:")
                .setSingleChoiceItems(paymentMethods, 0, (dialog, which) -> selectedMethod[0] = which)
                .setPositiveButton(R.string.lbl_record_payment, (dialog, which) -> {
                    dialog.dismiss();
                    executeRecordContribution(item.getUserId(), item.getFullName(), sharePrice, 1, paymentMethods[selectedMethod[0]]);
                })
                .setNegativeButton(R.string.action_cancel, null)
                .show();
    }

    private void executeRecordContribution(long memberUserId, String memberName, double amount, int shares, String method) {
        binding.pbLoadingProgress.setVisibility(View.VISIBLE);

        repository.recordMemberContribution(memberUserId, periodId, amount, shares, method, new IkiminaRepository.RepositoryCallback<JsonObject>() {
            @Override
            public void onSuccess(JsonObject data) {
                runOnUiThread(() -> {
                    binding.pbLoadingProgress.setVisibility(View.GONE);
                    Toast.makeText(PresidentPeriodProgressActivity.this,
                            getString(R.string.msg_payment_recorded_success, memberName), Toast.LENGTH_LONG).show();
                    loadProgressData();
                });
            }

            @Override
            public void onError(String error) {
                runOnUiThread(() -> {
                    binding.pbLoadingProgress.setVisibility(View.GONE);
                    Toast.makeText(PresidentPeriodProgressActivity.this,
                            "Failed to record contribution: " + error, Toast.LENGTH_LONG).show();
                });
            }
        });
    }

    @Override
    public void onMemberClick(PeriodMemberProgressItem item) {
        if (item == null || item.getUserId() <= 0) return;

        Intent intent = new Intent(this, PresidentMemberDetailActivity.class);
        intent.putExtra("user_id", item.getUserId());
        intent.putExtra("full_name", item.getFullName());
        intent.putExtra("member_number", item.getMemberNumber());
        intent.putExtra("phone", item.getPhone());
        intent.putExtra("profile_photo", item.getProfilePhoto());
        startActivity(intent);
    }

    @Override
    public void onApproveContribution(PeriodMemberProgressItem item) {
        if (item == null || item.getContributionId() <= 0) {
            Toast.makeText(this, "No valid contribution ID found", Toast.LENGTH_SHORT).show();
            return;
        }

        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.title_confirm_contribution_approval)
                .setMessage(getString(R.string.msg_confirm_approve_contribution, item.getFullName(), currencyFormat.format(item.getAmount())))
                .setIcon(R.drawable.ic_check_green)
                .setPositiveButton(R.string.btn_approve_contribution, (dialog, which) -> {
                    binding.pbLoadingProgress.setVisibility(View.VISIBLE);
                    repository.approveContribution(item.getContributionId(), "Approved via Period Progress View", new IkiminaRepository.RepositoryCallback<String>() {
                        @Override
                        public void onSuccess(String message) {
                            runOnUiThread(() -> {
                                binding.pbLoadingProgress.setVisibility(View.GONE);
                                String successMsg = "Contribution of " + currencyFormat.format(item.getAmount()) + " RWF for " + item.getFullName() + " approved successfully.";
                                Toast.makeText(PresidentPeriodProgressActivity.this, successMsg, Toast.LENGTH_LONG).show();
                                loadProgressData();
                            });
                        }

                        @Override
                        public void onError(String error) {
                            runOnUiThread(() -> {
                                binding.pbLoadingProgress.setVisibility(View.GONE);
                                Toast.makeText(PresidentPeriodProgressActivity.this, "Approval failed: " + error, Toast.LENGTH_LONG).show();
                            });
                        }
                    });
                })
                .setNegativeButton(R.string.action_cancel, null)
                .show();
    }

    @Override
    public void onRejectContribution(PeriodMemberProgressItem item) {
        if (item == null || item.getContributionId() <= 0) {
            Toast.makeText(this, "No valid contribution ID found", Toast.LENGTH_SHORT).show();
            return;
        }

        android.widget.EditText inputReason = new android.widget.EditText(this);
        inputReason.setHint("Enter reason for rejection");

        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.action_reject)
                .setIcon(R.drawable.ic_alert_triangle)
                .setMessage("Reject contribution of " + currencyFormat.format(item.getAmount()) + " RWF for " + item.getFullName() + "?")
                .setView(inputReason)
                .setPositiveButton(R.string.btn_reject, (dialog, which) -> {
                    String reason = inputReason.getText() != null ? inputReason.getText().toString().trim() : "";
                    if (reason.isEmpty()) reason = "Rejected by President via Period Progress View";

                    repository.rejectContribution(item.getContributionId(), reason, new IkiminaRepository.RepositoryCallback<String>() {
                        @Override
                        public void onSuccess(String message) {
                            runOnUiThread(() -> {
                                Toast.makeText(PresidentPeriodProgressActivity.this, "Contribution rejected successfully", Toast.LENGTH_SHORT).show();
                                loadProgressData();
                            });
                        }

                        @Override
                        public void onError(String error) {
                            runOnUiThread(() -> {
                                Toast.makeText(PresidentPeriodProgressActivity.this, "Error: " + error, Toast.LENGTH_LONG).show();
                            });
                        }
                    });
                })
                .setNegativeButton(R.string.action_cancel, null)
                .show();
    }
}

package com.example.ikimina.ui.president;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.ikimina.R;
import com.example.ikimina.data.model.ApiResponse;
import com.example.ikimina.data.repository.IkiminaRepository;
import com.example.ikimina.data.session.SecureSessionManager;
import com.example.ikimina.databinding.ActivityPresidentContributionPeriodsBinding;
import com.example.ikimina.databinding.DialogContributionProgressBinding;
import com.example.ikimina.databinding.DialogCreateContributionPeriodBinding;
import com.example.ikimina.ui.adapter.ContributionPeriodAdapter;
import com.example.ikimina.ui.adapter.LateContributionAdapter;
import com.example.ikimina.ui.common.BaseActivity;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class PresidentContributionPeriodsActivity extends BaseActivity {

    private ActivityPresidentContributionPeriodsBinding binding;
    private IkiminaRepository repository;
    private SecureSessionManager sessionManager;

    private ContributionPeriodAdapter periodAdapter;
    private LateContributionAdapter lateAdapter;

    private final List<JsonObject> allPeriods = new ArrayList<>();
    private final List<JsonObject> allLateRequests = new ArrayList<>();
    private String currentFilter = "ALL";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityPresidentContributionPeriodsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        repository = IkiminaRepository.getInstance(this);
        sessionManager = SecureSessionManager.getInstance(this);

        binding.btnBack.setOnClickListener(v -> finish());
        binding.tvCoopSubtitle.setText(sessionManager.getCooperativeName() != null ? sessionManager.getCooperativeName() : "Cooperative Management");

        setupAdapters();
        setupFilters();

        binding.btnCreatePeriod.setOnClickListener(v -> showCreatePeriodDialog());
        binding.swipeRefresh.setOnRefreshListener(this::loadData);

        loadData();
    }

    private void setupAdapters() {
        binding.rvPeriods.setLayoutManager(new LinearLayoutManager(this));

        periodAdapter = new ContributionPeriodAdapter(this, new ContributionPeriodAdapter.OnPeriodActionCallback() {
            @Override
            public void onOpenPeriod(long periodId, String periodName) {
                confirmOpenPeriod(periodId, periodName);
            }

            @Override
            public void onClosePeriod(long periodId, String periodName) {
                confirmClosePeriod(periodId, periodName);
            }

            @Override
            public void onViewProgress(long periodId, String periodName, String status, String dates) {
                Intent intent = new Intent(PresidentContributionPeriodsActivity.this, PresidentPeriodProgressActivity.class);
                intent.putExtra("period_id", periodId);
                intent.putExtra("period_name", periodName);
                intent.putExtra("period_status", status);
                intent.putExtra("period_dates", dates);
                startActivity(intent);
            }

            @Override
            public void onEditPeriod(JsonObject period) {
                showEditPeriodDialog(period);
            }

            @Override
            public void onToggleLoans(long periodId, String periodName, boolean currentlyEnabled) {
                toggleLoans(periodId, periodName, currentlyEnabled);
            }
        });

        lateAdapter = new LateContributionAdapter(this, new LateContributionAdapter.OnLateRequestActionCallback() {
            @Override
            public void onApprove(long requestId, String memberName) {
                confirmReviewLateRequest(requestId, memberName, "APPROVE");
            }

            @Override
            public void onReject(long requestId, String memberName) {
                promptRejectLateRequest(requestId, memberName);
            }
        });

        binding.rvPeriods.setAdapter(periodAdapter);
    }

    private void setupFilters() {
        binding.chipGroupFilter.setOnCheckedChangeListener((group, checkedId) -> {
            if (checkedId == R.id.chipAll) {
                currentFilter = "ALL";
                binding.rvPeriods.setAdapter(periodAdapter);
                filterPeriods();
            } else if (checkedId == R.id.chipOpen) {
                currentFilter = "OPEN";
                binding.rvPeriods.setAdapter(periodAdapter);
                filterPeriods();
            } else if (checkedId == R.id.chipScheduled) {
                currentFilter = "SCHEDULED";
                binding.rvPeriods.setAdapter(periodAdapter);
                filterPeriods();
            } else if (checkedId == R.id.chipClosed) {
                currentFilter = "CLOSED";
                binding.rvPeriods.setAdapter(periodAdapter);
                filterPeriods();
            } else if (checkedId == R.id.chipLateRequests) {
                currentFilter = "LATE_REQUESTS";
                binding.rvPeriods.setAdapter(lateAdapter);
                loadLateRequests();
            }
        });
    }

    private void loadData() {
        if ("LATE_REQUESTS".equals(currentFilter)) {
            loadLateRequests();
        } else {
            loadPeriods();
        }
    }

    private void loadPeriods() {
        binding.pbLoading.setVisibility(View.VISIBLE);
        long coopId = sessionManager.getCooperativeId() != null ? sessionManager.getCooperativeId() : 1L;

        repository.getApiService().getContributionPeriods(coopId).enqueue(new Callback<ApiResponse<JsonArray>>() {
            @Override
            public void onResponse(Call<ApiResponse<JsonArray>> call, Response<ApiResponse<JsonArray>> response) {
                binding.pbLoading.setVisibility(View.GONE);
                binding.swipeRefresh.setRefreshing(false);

                if (response.isSuccessful() && response.body() != null && response.body().getData() != null) {
                    allPeriods.clear();
                    JsonArray arr = response.body().getData();
                    for (JsonElement el : arr) {
                        if (el.isJsonObject()) {
                            allPeriods.add(el.getAsJsonObject());
                        }
                    }
                    filterPeriods();
                } else {
                    Toast.makeText(PresidentContributionPeriodsActivity.this, R.string.err_failed_load_periods, Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<JsonArray>> call, Throwable t) {
                binding.pbLoading.setVisibility(View.GONE);
                binding.swipeRefresh.setRefreshing(false);
                Toast.makeText(PresidentContributionPeriodsActivity.this, "Network error: " + t.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void filterPeriods() {
        List<JsonObject> filtered = new ArrayList<>();
        for (JsonObject p : allPeriods) {
            String status = p.has("status") ? p.get("status").getAsString().toUpperCase() : "";
            if ("ALL".equals(currentFilter)) {
                filtered.add(p);
            } else if (status.equals(currentFilter)) {
                filtered.add(p);
            }
        }
        periodAdapter.setPeriods(filtered);
        binding.tvEmptyState.setVisibility(filtered.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void loadLateRequests() {
        binding.pbLoading.setVisibility(View.VISIBLE);
        long coopId = sessionManager.getCooperativeId() != null ? sessionManager.getCooperativeId() : 1L;

        repository.getApiService().getLateContributions(coopId, 0).enqueue(new Callback<ApiResponse<JsonArray>>() {
            @Override
            public void onResponse(Call<ApiResponse<JsonArray>> call, Response<ApiResponse<JsonArray>> response) {
                binding.pbLoading.setVisibility(View.GONE);
                binding.swipeRefresh.setRefreshing(false);

                if (response.isSuccessful() && response.body() != null && response.body().getData() != null) {
                    allLateRequests.clear();
                    JsonArray arr = response.body().getData();
                    for (JsonElement el : arr) {
                        if (el.isJsonObject()) {
                            allLateRequests.add(el.getAsJsonObject());
                        }
                    }
                    lateAdapter.setRequests(allLateRequests);
                    binding.tvEmptyState.setVisibility(allLateRequests.isEmpty() ? View.VISIBLE : View.GONE);
                    if (allLateRequests.isEmpty()) {
                        binding.tvEmptyState.setText(R.string.msg_no_late_requests_found);
                    }
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<JsonArray>> call, Throwable t) {
                binding.pbLoading.setVisibility(View.GONE);
                binding.swipeRefresh.setRefreshing(false);
            }
        });
    }

    private void confirmOpenPeriod(long periodId, String periodName) {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.title_open_period_dialog)
                .setMessage(getString(R.string.prompt_open_period, periodName))
                .setIcon(R.drawable.ic_notifications)
                .setPositiveButton(R.string.btn_open_period, (dialog, which) -> {
                    Map<String, Object> body = new HashMap<>();
                    body.put("president_id", sessionManager.getUserId());

                    repository.getApiService().openContributionPeriod(periodId, body).enqueue(new Callback<ApiResponse<JsonObject>>() {
                        @Override
                        public void onResponse(Call<ApiResponse<JsonObject>> call, Response<ApiResponse<JsonObject>> response) {
                            if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                                Toast.makeText(PresidentContributionPeriodsActivity.this, response.body().getMessage(), Toast.LENGTH_LONG).show();
                                loadPeriods();
                            } else {
                                String msg = response.body() != null ? response.body().getMessage() : "Failed to open period";
                                Toast.makeText(PresidentContributionPeriodsActivity.this, msg, Toast.LENGTH_LONG).show();
                            }
                        }

                        @Override
                        public void onFailure(Call<ApiResponse<JsonObject>> call, Throwable t) {
                            Toast.makeText(PresidentContributionPeriodsActivity.this, "Network error: " + t.getMessage(), Toast.LENGTH_SHORT).show();
                        }
                    });
                })
                .setNegativeButton(R.string.action_cancel, null)
                .show();
    }

    private void confirmClosePeriod(long periodId, String periodName) {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.title_close_period_dialog)
                .setMessage(getString(R.string.prompt_close_period, periodName))
                .setIcon(R.drawable.ic_alert_triangle)
                .setPositiveButton(R.string.btn_close_period, (dialog, which) -> {
                    Map<String, Object> body = new HashMap<>();
                    body.put("president_id", sessionManager.getUserId());

                    repository.getApiService().closeContributionPeriod(periodId, body).enqueue(new Callback<ApiResponse<JsonObject>>() {
                        @Override
                        public void onResponse(Call<ApiResponse<JsonObject>> call, Response<ApiResponse<JsonObject>> response) {
                            if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                                Toast.makeText(PresidentContributionPeriodsActivity.this, response.body().getMessage(), Toast.LENGTH_LONG).show();
                                loadPeriods();
                            } else {
                                String msg = response.body() != null ? response.body().getMessage() : "Failed to close period";
                                Toast.makeText(PresidentContributionPeriodsActivity.this, msg, Toast.LENGTH_LONG).show();
                            }
                        }

                        @Override
                        public void onFailure(Call<ApiResponse<JsonObject>> call, Throwable t) {
                            Toast.makeText(PresidentContributionPeriodsActivity.this, "Network error: " + t.getMessage(), Toast.LENGTH_SHORT).show();
                        }
                    });
                })
                .setNegativeButton(R.string.action_cancel, null)
                .show();
    }

    private void loadAndShowProgress(long periodId) {
        binding.pbLoading.setVisibility(View.VISIBLE);
        repository.getApiService().getContributionPeriodProgress(periodId).enqueue(new Callback<ApiResponse<JsonObject>>() {
            @Override
            public void onResponse(Call<ApiResponse<JsonObject>> call, Response<ApiResponse<JsonObject>> response) {
                binding.pbLoading.setVisibility(View.GONE);
                if (response.isSuccessful() && response.body() != null) {
                    JsonObject root = response.body().getData();
                    if (root != null) {
                        displayProgressDialog(root);
                    }
                } else {
                    Toast.makeText(PresidentContributionPeriodsActivity.this, "Could not load progress", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<JsonObject>> call, Throwable t) {
                binding.pbLoading.setVisibility(View.GONE);
                Toast.makeText(PresidentContributionPeriodsActivity.this, "Network error: " + t.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void displayProgressDialog(JsonObject root) {
        DialogContributionProgressBinding dialogBinding = DialogContributionProgressBinding.inflate(getLayoutInflater());
        AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setView(dialogBinding.getRoot())
                .create();

        JsonObject period = root.has("period") ? root.get("period").getAsJsonObject() : new JsonObject();
        JsonObject summary = root.has("summary") ? root.get("summary").getAsJsonObject() : new JsonObject();

        String name = period.has("name") ? period.get("name").getAsString() : "Contribution Progress";
        String start = period.has("start_datetime") ? period.get("start_datetime").getAsString() : "";
        String end = period.has("end_datetime") ? period.get("end_datetime").getAsString() : "";

        dialogBinding.tvProgressTitle.setText(name);
        dialogBinding.tvProgressDates.setText(start + " — " + end);

        int contribCount = summary.has("contributors_count") ? summary.get("contributors_count").getAsInt() : 0;
        int missedCount = summary.has("non_contributors_count") ? summary.get("non_contributors_count").getAsInt() : 0;
        int shares = summary.has("total_shares") ? summary.get("total_shares").getAsInt() : 0;
        double amt = summary.has("total_amount") ? summary.get("total_amount").getAsDouble() : 0.0;

        dialogBinding.tvMetricContributed.setText(contribCount + " Members");
        dialogBinding.tvMetricMissed.setText(missedCount + " Members");
        dialogBinding.tvMetricTotalRwf.setText(String.format(Locale.US, "%,.0f RWF (%d Shares)", amt, shares));

        // Format contributors list
        StringBuilder sb = new StringBuilder();
        if (root.has("contributors") && root.get("contributors").isJsonArray()) {
            JsonArray cArr = root.get("contributors").getAsJsonArray();
            for (JsonElement el : cArr) {
                JsonObject c = el.getAsJsonObject();
                String mName = c.has("full_name") ? c.get("full_name").getAsString() : "Member";
                int sh = c.has("shares_count") ? c.get("shares_count").getAsInt() : 1;
                double a = c.has("amount") ? c.get("amount").getAsDouble() : 10000.0;
                sb.append("• ").append(mName).append(": ").append(sh).append(" shares (").append(String.format(Locale.US, "%,.0f", a)).append(" RWF)\n");
            }
        }
        if (sb.length() == 0) sb.append("No contributions recorded yet.");
        dialogBinding.tvMembersListDetails.setText(sb.toString());

        dialogBinding.btnCloseProgress.setOnClickListener(v -> dialog.dismiss());
        dialog.show();
    }

    private void showCreatePeriodDialog() {
        DialogCreateContributionPeriodBinding dialogBinding = DialogCreateContributionPeriodBinding.inflate(getLayoutInflater());
        AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setView(dialogBinding.getRoot())
                .create();

        Calendar startCal = Calendar.getInstance();
        Calendar endCal = Calendar.getInstance();
        endCal.add(Calendar.DAY_OF_MONTH, 14); // 2-week default

        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:00", Locale.US);
        dialogBinding.etStartDate.setText(sdf.format(startCal.getTime()));
        dialogBinding.etEndDate.setText(sdf.format(endCal.getTime()));

        dialogBinding.etStartDate.setOnClickListener(v -> pickDateTime(dialogBinding.etStartDate, startCal));
        dialogBinding.etEndDate.setOnClickListener(v -> pickDateTime(dialogBinding.etEndDate, endCal));

        dialogBinding.btnCancel.setOnClickListener(v -> dialog.dismiss());
        dialogBinding.btnSavePeriod.setOnClickListener(v -> {
            String name = dialogBinding.etPeriodName.getText() != null ? dialogBinding.etPeriodName.getText().toString().trim() : "";
            String desc = dialogBinding.etPeriodDesc.getText() != null ? dialogBinding.etPeriodDesc.getText().toString().trim() : "";
            String startStr = dialogBinding.etStartDate.getText() != null ? dialogBinding.etStartDate.getText().toString().trim() : "";
            String endStr = dialogBinding.etEndDate.getText() != null ? dialogBinding.etEndDate.getText().toString().trim() : "";
            boolean enableLoans = dialogBinding.switchEnableLoans.isChecked();

            if (TextUtils.isEmpty(name)) {
                dialogBinding.tilPeriodName.setError("Period name is required");
                return;
            }

            long coopId = sessionManager.getCooperativeId() != null ? sessionManager.getCooperativeId() : 1L;
            long presidentId = sessionManager.getUserId();

            Map<String, Object> body = new HashMap<>();
            body.put("cooperative_id", coopId);
            body.put("president_id", presidentId);
            body.put("name", name);
            body.put("description", desc);
            body.put("start_datetime", startStr);
            body.put("end_datetime", endStr);
            body.put("enable_loans", enableLoans ? 1 : 0);

            double sharePrice = 10000.0;
            try {
                String spStr = dialogBinding.etSharePrice.getText() != null ? dialogBinding.etSharePrice.getText().toString().trim() : "";
                if (!TextUtils.isEmpty(spStr)) sharePrice = Double.parseDouble(spStr);
            } catch (Exception ignored) {}

            int minShares = 1;
            try {
                String msStr = dialogBinding.etMinShares.getText() != null ? dialogBinding.etMinShares.getText().toString().trim() : "";
                if (!TextUtils.isEmpty(msStr)) minShares = Integer.parseInt(msStr);
            } catch (Exception ignored) {}

            double penaltyAmount = 1000.0;
            try {
                String paStr = dialogBinding.etPenaltyAmount.getText() != null ? dialogBinding.etPenaltyAmount.getText().toString().trim() : "";
                if (!TextUtils.isEmpty(paStr)) penaltyAmount = Double.parseDouble(paStr);
            } catch (Exception ignored) {}

            body.put("share_price", sharePrice);
            body.put("min_shares", minShares);
            body.put("penalty_amount", penaltyAmount);

            dialogBinding.btnSavePeriod.setEnabled(false);

            repository.getApiService().createContributionPeriod(body).enqueue(new Callback<ApiResponse<JsonObject>>() {
                @Override
                public void onResponse(Call<ApiResponse<JsonObject>> call, Response<ApiResponse<JsonObject>> response) {
                    dialogBinding.btnSavePeriod.setEnabled(true);
                    if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                        Toast.makeText(PresidentContributionPeriodsActivity.this, "Contribution period scheduled successfully!", Toast.LENGTH_SHORT).show();
                        dialog.dismiss();
                        loadPeriods();
                    } else {
                        String msg = response.body() != null ? response.body().getMessage() : "Failed to create period";
                        Toast.makeText(PresidentContributionPeriodsActivity.this, msg, Toast.LENGTH_LONG).show();
                    }
                }

                @Override
                public void onFailure(Call<ApiResponse<JsonObject>> call, Throwable t) {
                    dialogBinding.btnSavePeriod.setEnabled(true);
                    Toast.makeText(PresidentContributionPeriodsActivity.this, "Network error: " + t.getMessage(), Toast.LENGTH_SHORT).show();
                }
            });
        });

        dialog.show();
    }

    private void pickDateTime(EditText target, Calendar cal) {
        new DatePickerDialog(this, (view, year, month, dayOfMonth) -> {
            cal.set(Calendar.YEAR, year);
            cal.set(Calendar.MONTH, month);
            cal.set(Calendar.DAY_OF_MONTH, dayOfMonth);

            new TimePickerDialog(this, (timeView, hourOfDay, minute) -> {
                cal.set(Calendar.HOUR_OF_DAY, hourOfDay);
                cal.set(Calendar.MINUTE, minute);
                cal.set(Calendar.SECOND, 0);

                SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:00", Locale.US);
                target.setText(sdf.format(cal.getTime()));
            }, cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE), true).show();

        }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show();
    }

    private void confirmReviewLateRequest(long reqId, String memberName, String action) {
        new MaterialAlertDialogBuilder(this)
                .setTitle("Authorize Late Contribution?")
                .setMessage("Authorize " + memberName + " to pay late contribution?\n\nThe member will be billed (Shares × 10,000) + 1,000 RWF penalty.")
                .setIcon(R.drawable.ic_security_check)
                .setPositiveButton("Authorize", (dialog, which) -> executeLateReview(reqId, "APPROVE", ""))
                .setNegativeButton(R.string.action_cancel, null)
                .show();
    }

    private void promptRejectLateRequest(long reqId, String memberName) {
        EditText inputReason = new EditText(this);
        inputReason.setHint("Enter reason for rejection");

        new MaterialAlertDialogBuilder(this)
                .setTitle("Reject Late Contribution")
                .setMessage("Enter the reason why " + memberName + "'s late request is rejected:")
                .setView(inputReason)
                .setPositiveButton("Reject Request", (dialog, which) -> {
                    String r = inputReason.getText().toString().trim();
                    if (TextUtils.isEmpty(r)) r = "Period already closed by cooperative policy.";
                    executeLateReview(reqId, "REJECT", r);
                })
                .setNegativeButton(R.string.action_cancel, null)
                .show();
    }

    private void executeLateReview(long reqId, String action, String reason) {
        Map<String, Object> body = new HashMap<>();
        body.put("president_id", sessionManager.getUserId());
        body.put("action", action);
        body.put("rejection_reason", reason);

        repository.getApiService().reviewLateContribution(reqId, body).enqueue(new Callback<ApiResponse<JsonObject>>() {
            @Override
            public void onResponse(Call<ApiResponse<JsonObject>> call, Response<ApiResponse<JsonObject>> response) {
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    Toast.makeText(PresidentContributionPeriodsActivity.this, "Late request " + action.toLowerCase() + "d successfully!", Toast.LENGTH_SHORT).show();
                    loadLateRequests();
                } else {
                    Toast.makeText(PresidentContributionPeriodsActivity.this, "Failed to update review", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<JsonObject>> call, Throwable t) {
                Toast.makeText(PresidentContributionPeriodsActivity.this, "Network error: " + t.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void showEditPeriodDialog(JsonObject period) {
        if (period == null) return;
        long periodId = period.has("id") ? period.get("id").getAsLong() : 0L;
        String curName = period.has("name") ? period.get("name").getAsString() : "";
        String curDesc = period.has("description") && !period.get("description").isJsonNull() ? period.get("description").getAsString() : "";
        String curStart = period.has("start_datetime") ? period.get("start_datetime").getAsString() : "";
        String curEnd = period.has("end_datetime") ? period.get("end_datetime").getAsString() : "";
        double curSharePrice = period.has("share_price") && !period.get("share_price").isJsonNull() ? period.get("share_price").getAsDouble() : 10000.0;
        int curMinShares = period.has("min_shares") && !period.get("min_shares").isJsonNull() ? period.get("min_shares").getAsInt() : 1;
        double curPenalty = period.has("penalty_amount") && !period.get("penalty_amount").isJsonNull() ? period.get("penalty_amount").getAsDouble() : 1000.0;
        boolean curLoans = period.has("enable_loans") && !period.get("enable_loans").isJsonNull() && period.get("enable_loans").getAsInt() == 1;

        DialogCreateContributionPeriodBinding dialogBinding = DialogCreateContributionPeriodBinding.inflate(getLayoutInflater());
        AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setView(dialogBinding.getRoot())
                .create();

        dialogBinding.tvDialogTitle.setText(R.string.lbl_edit_contribution_period);
        dialogBinding.btnSavePeriod.setText(R.string.btn_save_changes);

        dialogBinding.etPeriodName.setText(curName);
        dialogBinding.etPeriodDesc.setText(curDesc);
        dialogBinding.etStartDate.setText(curStart);
        dialogBinding.etEndDate.setText(curEnd);
        dialogBinding.etSharePrice.setText(String.format(Locale.US, "%.0f", curSharePrice));
        dialogBinding.etMinShares.setText(String.valueOf(curMinShares));
        dialogBinding.etPenaltyAmount.setText(String.format(Locale.US, "%.0f", curPenalty));
        dialogBinding.switchEnableLoans.setChecked(curLoans);

        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:00", Locale.US);
        Calendar startCal = Calendar.getInstance();
        try {
            if (!curStart.isEmpty()) startCal.setTime(sdf.parse(curStart));
        } catch (Exception ignored) {}

        Calendar endCal = Calendar.getInstance();
        try {
            if (!curEnd.isEmpty()) endCal.setTime(sdf.parse(curEnd));
        } catch (Exception ignored) {}

        dialogBinding.etStartDate.setOnClickListener(v -> pickDateTime(dialogBinding.etStartDate, startCal));
        dialogBinding.etEndDate.setOnClickListener(v -> pickDateTime(dialogBinding.etEndDate, endCal));

        dialogBinding.btnCancel.setOnClickListener(v -> dialog.dismiss());
        dialogBinding.btnSavePeriod.setOnClickListener(v -> {
            String name = dialogBinding.etPeriodName.getText() != null ? dialogBinding.etPeriodName.getText().toString().trim() : "";
            String desc = dialogBinding.etPeriodDesc.getText() != null ? dialogBinding.etPeriodDesc.getText().toString().trim() : "";
            String startStr = dialogBinding.etStartDate.getText() != null ? dialogBinding.etStartDate.getText().toString().trim() : "";
            String endStr = dialogBinding.etEndDate.getText() != null ? dialogBinding.etEndDate.getText().toString().trim() : "";
            boolean enableLoans = dialogBinding.switchEnableLoans.isChecked();

            if (TextUtils.isEmpty(name)) {
                dialogBinding.tilPeriodName.setError("Period name is required");
                return;
            }

            double sharePrice = curSharePrice;
            try {
                String spStr = dialogBinding.etSharePrice.getText() != null ? dialogBinding.etSharePrice.getText().toString().trim() : "";
                if (!TextUtils.isEmpty(spStr)) sharePrice = Double.parseDouble(spStr);
            } catch (Exception ignored) {}

            int minShares = curMinShares;
            try {
                String msStr = dialogBinding.etMinShares.getText() != null ? dialogBinding.etMinShares.getText().toString().trim() : "";
                if (!TextUtils.isEmpty(msStr)) minShares = Integer.parseInt(msStr);
            } catch (Exception ignored) {}

            double penaltyAmount = curPenalty;
            try {
                String paStr = dialogBinding.etPenaltyAmount.getText() != null ? dialogBinding.etPenaltyAmount.getText().toString().trim() : "";
                if (!TextUtils.isEmpty(paStr)) penaltyAmount = Double.parseDouble(paStr);
            } catch (Exception ignored) {}

            Map<String, Object> body = new HashMap<>();
            body.put("president_id", sessionManager.getUserId());
            body.put("name", name);
            body.put("description", desc);
            body.put("start_datetime", startStr);
            body.put("end_datetime", endStr);
            body.put("enable_loans", enableLoans ? 1 : 0);
            body.put("share_price", sharePrice);
            body.put("min_shares", minShares);
            body.put("penalty_amount", penaltyAmount);

            dialogBinding.btnSavePeriod.setEnabled(false);

            repository.getApiService().updateContributionPeriod(periodId, body).enqueue(new Callback<ApiResponse<JsonObject>>() {
                @Override
                public void onResponse(Call<ApiResponse<JsonObject>> call, Response<ApiResponse<JsonObject>> response) {
                    dialogBinding.btnSavePeriod.setEnabled(true);
                    if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                        Toast.makeText(PresidentContributionPeriodsActivity.this, getString(R.string.msg_period_updated_success, name), Toast.LENGTH_SHORT).show();
                        dialog.dismiss();
                        loadPeriods();
                    } else {
                        String msg = response.body() != null ? response.body().getMessage() : "Failed to update period";
                        Toast.makeText(PresidentContributionPeriodsActivity.this, msg, Toast.LENGTH_LONG).show();
                    }
                }

                @Override
                public void onFailure(Call<ApiResponse<JsonObject>> call, Throwable t) {
                    dialogBinding.btnSavePeriod.setEnabled(true);
                    Toast.makeText(PresidentContributionPeriodsActivity.this, "Network error: " + t.getMessage(), Toast.LENGTH_SHORT).show();
                }
            });
        });

        dialog.show();
    }

    private void toggleLoans(long periodId, String periodName, boolean currentlyEnabled) {
        String currentStatusStr = currentlyEnabled ? getString(R.string.lbl_loans_allowed_badge) : getString(R.string.lbl_loans_disabled_badge);
        String actionPrompt = getString(R.string.prompt_toggle_loans, periodName, currentStatusStr);

        new MaterialAlertDialogBuilder(this)
                .setTitle(currentlyEnabled ? R.string.lbl_disable_loans_action : R.string.lbl_enable_loans_action)
                .setIcon(currentlyEnabled ? R.drawable.ic_lock : R.drawable.ic_check_green)
                .setMessage(actionPrompt)
                .setPositiveButton(currentlyEnabled ? R.string.lbl_disable_loans_action : R.string.lbl_enable_loans_action, (dialog, which) -> {
                    Map<String, Object> body = new HashMap<>();
                    body.put("president_id", sessionManager.getUserId());
                    body.put("enable_loans", currentlyEnabled ? 0 : 1);

                    repository.getApiService().togglePeriodLoans(periodId, body).enqueue(new Callback<ApiResponse<JsonObject>>() {
                        @Override
                        public void onResponse(Call<ApiResponse<JsonObject>> call, Response<ApiResponse<JsonObject>> response) {
                            if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                                Toast.makeText(PresidentContributionPeriodsActivity.this, getString(R.string.msg_loans_policy_updated, periodName), Toast.LENGTH_SHORT).show();
                                loadPeriods();
                            } else {
                                String msg = response.body() != null ? response.body().getMessage() : "Failed to toggle loans";
                                Toast.makeText(PresidentContributionPeriodsActivity.this, msg, Toast.LENGTH_LONG).show();
                            }
                        }

                        @Override
                        public void onFailure(Call<ApiResponse<JsonObject>> call, Throwable t) {
                            Toast.makeText(PresidentContributionPeriodsActivity.this, "Network error: " + t.getMessage(), Toast.LENGTH_SHORT).show();
                        }
                    });
                })
                .setNegativeButton(R.string.action_cancel, null)
                .show();
    }
}

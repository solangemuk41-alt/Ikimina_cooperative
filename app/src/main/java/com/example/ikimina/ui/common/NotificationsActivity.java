package com.example.ikimina.ui.common;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.ikimina.R;
import com.example.ikimina.data.repository.IkiminaRepository;
import com.example.ikimina.data.session.SecureSessionManager;
import com.example.ikimina.databinding.ActivityNotificationsBinding;
import com.example.ikimina.ui.adapter.NotificationAdapter;
import com.example.ikimina.ui.president.PresidentContributionPeriodsActivity;
import com.example.ikimina.ui.president.PresidentPeriodProgressActivity;
import com.example.ikimina.ui.president.PresidentReviewApprovalActivity;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class NotificationsActivity extends com.example.ikimina.ui.common.BaseActivity {

    private ActivityNotificationsBinding binding;
    private IkiminaRepository repository;
    private SecureSessionManager sessionManager;
    private NotificationAdapter notificationAdapter;
    private final List<JsonObject> allNotifications = new ArrayList<>();
    private String currentCategory = "ALL";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityNotificationsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        repository = IkiminaRepository.getInstance(this);
        sessionManager = SecureSessionManager.getInstance(this);

        binding.btnBack.setOnClickListener(v -> finish());

        setupRecyclerView();
        setupFilters();
        setupRefreshLayout();

        binding.btnMarkAllRead.setOnClickListener(v -> markAllAsRead());

        loadNotifications();
    }

    private void setupRefreshLayout() {
        binding.swipeRefreshNotifications.setColorSchemeResources(R.color.primary_dark_green, R.color.primary_gold);
        binding.swipeRefreshNotifications.setOnRefreshListener(() -> {
            loadNotifications();
            Toast.makeText(this, "Refreshing notifications...", Toast.LENGTH_SHORT).show();
        });
    }

    private void setupRecyclerView() {
        notificationAdapter = new NotificationAdapter(this, notif -> {
            long id = notif.has("id") ? notif.get("id").getAsLong() : 0;
            String title = notif.has("title") ? notif.get("title").getAsString() : "Notification";
            String message = notif.has("message") ? notif.get("message").getAsString() : "";
            String type = notif.has("type") ? notif.get("type").getAsString() : "SYSTEM";
            String date = notif.has("created_at") ? notif.get("created_at").getAsString() : "";
            long periodId = notif.has("period_id") && !notif.get("period_id").isJsonNull() ? notif.get("period_id").getAsLong() : 0L;
            long refId = notif.has("reference_id") && !notif.get("reference_id").isJsonNull() ? notif.get("reference_id").getAsLong() : 0L;
            String refType = notif.has("reference_type") && !notif.get("reference_type").isJsonNull() ? notif.get("reference_type").getAsString() : type;

            if (id > 0) {
                long uid = sessionManager.getUserId() > 0 ? sessionManager.getUserId() : 1L;
                repository.markNotificationRead(uid, id, new IkiminaRepository.RepositoryCallback<String>() {
                    @Override
                    public void onSuccess(String data) {
                        runOnUiThread(() -> {
                            notif.addProperty("is_read", 1);
                            notificationAdapter.notifyDataSetChanged();
                        });
                    }

                    @Override
                    public void onError(String error) {}
                });
            }

            // Check if actionable for President
            String userRole = sessionManager.getUserRole();
            boolean isPresident = "PRESIDENT".equalsIgnoreCase(userRole);

            boolean isActionableApproval = isPresident && (
                    "CONTRIBUTION".equalsIgnoreCase(refType) ||
                    "CONTRIBUTION_PENDING".equalsIgnoreCase(refType) ||
                    "LOAN_REPAYMENT".equalsIgnoreCase(refType) ||
                    "LOAN_APPLICATION".equalsIgnoreCase(refType) ||
                    "WITHDRAWAL_REQUEST".equalsIgnoreCase(refType) ||
                    title.toLowerCase(Locale.ROOT).contains("awaiting approval") ||
                    title.toLowerCase(Locale.ROOT).contains("pending") ||
                    message.toLowerCase(Locale.ROOT).contains("verify and confirm")
            );

            boolean isContributionApproval = isPresident && (
                    "CONTRIBUTION".equalsIgnoreCase(refType) ||
                    "CONTRIBUTION_PENDING".equalsIgnoreCase(refType) ||
                    title.toLowerCase(Locale.ROOT).contains("contribution") ||
                    message.toLowerCase(Locale.ROOT).contains("contribution")
            );

            if (isActionableApproval && isContributionApproval) {
                // Direct navigation to Contribution Period Progress View to review & confirm pending contribution
                if (periodId > 0) {
                    Intent progressIntent = new Intent(NotificationsActivity.this, PresidentPeriodProgressActivity.class);
                    progressIntent.putExtra("period_id", periodId);
                    startActivity(progressIntent);
                } else {
                    Intent periodsIntent = new Intent(NotificationsActivity.this, PresidentContributionPeriodsActivity.class);
                    startActivity(periodsIntent);
                }
                return;
            } else if (isActionableApproval && refId > 0) {
                // Direct navigation to President Review / Confirmation screen for Loans, Repayments, and Withdrawals
                Intent reviewIntent = new Intent(NotificationsActivity.this, PresidentReviewApprovalActivity.class);
                reviewIntent.putExtra("id", refId);
                reviewIntent.putExtra("type", refType);
                reviewIntent.putExtra("reference", notif.has("reference_code") ? notif.get("reference_code").getAsString() : ("REF-" + refId));
                reviewIntent.putExtra("amount", notif.has("reference_amount") ? notif.get("reference_amount").getAsDouble() : 0.0);
                reviewIntent.putExtra("member_name", notif.has("member_name") ? notif.get("member_name").getAsString() : "");
                reviewIntent.putExtra("member_number", notif.has("member_number") ? notif.get("member_number").getAsString() : "");
                reviewIntent.putExtra("destination", notif.has("payment_method") ? notif.get("payment_method").getAsString() : "MTN Mobile Money");
                reviewIntent.putExtra("reason", message);
                startActivity(reviewIntent);
                return;
            }

            // Standard notification detail dialog
            new com.google.android.material.dialog.MaterialAlertDialogBuilder(NotificationsActivity.this)
                    .setTitle(title)
                    .setMessage(message + "\n\n[" + type + (date.isEmpty() ? "" : " • " + date) + "]")
                    .setIcon(R.drawable.ic_notifications)
                    .setPositiveButton(R.string.btn_ok, null)
                    .show();
        });

        binding.rvNotificationsList.setLayoutManager(new LinearLayoutManager(this));
        binding.rvNotificationsList.setAdapter(notificationAdapter);
    }

    private void setupFilters() {
        binding.chipGroupNotificationFilters.setOnCheckedChangeListener((group, checkedId) -> {
            if (checkedId == R.id.chipNotifSecurity) {
                currentCategory = "SECURITY";
            } else if (checkedId == R.id.chipNotifFinancial) {
                currentCategory = "CONTRIBUTION";
            } else if (checkedId == R.id.chipNotifGovernance) {
                currentCategory = "GOVERNANCE";
            } else {
                currentCategory = "ALL";
            }
            filterNotifications();
        });
    }

    private void filterNotifications() {
        if ("ALL".equalsIgnoreCase(currentCategory)) {
            notificationAdapter.setItems(allNotifications);
            binding.layoutEmptyNotifications.setVisibility(allNotifications.isEmpty() ? View.VISIBLE : View.GONE);
            return;
        }

        List<JsonObject> filtered = new ArrayList<>();
        for (JsonObject n : allNotifications) {
            String type = n.has("type") ? n.get("type").getAsString() : "";
            if (type.equalsIgnoreCase(currentCategory)) {
                filtered.add(n);
            }
        }
        notificationAdapter.setItems(filtered);
        binding.layoutEmptyNotifications.setVisibility(filtered.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void markAllAsRead() {
        long uid = sessionManager.getUserId() > 0 ? sessionManager.getUserId() : 1L;
        repository.markNotificationRead(uid, 0, new IkiminaRepository.RepositoryCallback<String>() {
            @Override
            public void onSuccess(String data) {
                runOnUiThread(() -> {
                    Toast.makeText(NotificationsActivity.this, "All notifications marked as read", Toast.LENGTH_SHORT).show();
                    loadNotifications();
                });
            }

            @Override
            public void onError(String error) {
                runOnUiThread(() -> Toast.makeText(NotificationsActivity.this, "Error: " + error, Toast.LENGTH_SHORT).show());
            }
        });
    }

    public void loadNotifications() {
        binding.pbNotificationsLoading.setVisibility(View.VISIBLE);
        long uid = sessionManager.getUserId() > 0 ? sessionManager.getUserId() : 1L;

        repository.loadMemberNotifications(uid, "ALL", new IkiminaRepository.RepositoryCallback<JsonObject>() {
            @Override
            public void onSuccess(JsonObject data) {
                runOnUiThread(() -> {
                    binding.pbNotificationsLoading.setVisibility(View.GONE);
                    binding.swipeRefreshNotifications.setRefreshing(false);
                    allNotifications.clear();

                    if (data != null && data.has("notifications")) {
                        JsonArray arr = data.getAsJsonArray("notifications");
                        for (JsonElement el : arr) {
                            allNotifications.add(el.getAsJsonObject());
                        }
                    }

                    int unread = data != null && data.has("unread_count") ? data.get("unread_count").getAsInt() : 0;
                    binding.tvNotificationCount.setText("Notifications (" + allNotifications.size() + ")" + (unread > 0 ? " • " + unread + " unread" : ""));

                    filterNotifications();
                });
            }

            @Override
            public void onError(String error) {
                runOnUiThread(() -> {
                    binding.pbNotificationsLoading.setVisibility(View.GONE);
                    binding.swipeRefreshNotifications.setRefreshing(false);
                    binding.layoutEmptyNotifications.setVisibility(allNotifications.isEmpty() ? View.VISIBLE : View.GONE);
                    Toast.makeText(NotificationsActivity.this, "Notice: " + error, Toast.LENGTH_SHORT).show();
                });
            }
        });
    }
}

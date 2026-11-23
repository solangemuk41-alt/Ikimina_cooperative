package com.example.ikimina.ui.president;

import android.content.Intent;
import android.os.Bundle;

import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentTransaction;

import com.example.ikimina.R;
import com.example.ikimina.data.session.SecureSessionManager;
import com.example.ikimina.data.sync.SyncBannerHelper;
import com.example.ikimina.databinding.ActivityPresidentDashboardBinding;
import com.example.ikimina.ui.auth.LoginActivity;
import com.example.ikimina.ui.common.BaseActivity;

public class PresidentDashboardActivity extends BaseActivity {

    private ActivityPresidentDashboardBinding binding;
    private SecureSessionManager session;

    private final PresidentDashboardFragment dashboardFragment = new PresidentDashboardFragment();
    private final PresidentMembersFragment membersFragment = new PresidentMembersFragment();
    private final PresidentTransactionsFragment transactionsFragment = new PresidentTransactionsFragment();
    private final PresidentApprovalsFragment approvalsFragment = new PresidentApprovalsFragment();
    private final PresidentProfileFragment profileFragment = new PresidentProfileFragment();

    private Fragment activeFragment = dashboardFragment;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityPresidentDashboardBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        session = SecureSessionManager.getInstance(this);

        if (!session.isLoggedIn()) {
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }

        if (session.isMustChangePassword()) {
            Intent intent = new Intent(this, com.example.ikimina.ui.common.ChangePasswordActivity.class);
            intent.putExtra("is_mandatory_first_login", true);
            startActivity(intent);
            finish();
            return;
        }

        setupFragments(savedInstanceState);
        setupBottomNavigation();
        setupBackNavigation();
        SyncBannerHelper.bind(this, binding.syncBanner.getRoot());

        if (getIntent().hasExtra("selected_tab")) {
            int targetTab = getIntent().getIntExtra("selected_tab", 0);
            navigateToTab(targetTab);
        }
    }

    private void setupFragments(Bundle savedInstanceState) {
        FragmentManager fm = getSupportFragmentManager();
        if (savedInstanceState == null) {
            FragmentTransaction transaction = fm.beginTransaction();
            transaction.add(R.id.fragment_container_president, profileFragment, "5").hide(profileFragment);
            transaction.add(R.id.fragment_container_president, approvalsFragment, "4").hide(approvalsFragment);
            transaction.add(R.id.fragment_container_president, transactionsFragment, "3").hide(transactionsFragment);
            transaction.add(R.id.fragment_container_president, membersFragment, "2").hide(membersFragment);
            transaction.add(R.id.fragment_container_president, dashboardFragment, "1");
            transaction.commit();
            activeFragment = dashboardFragment;
        } else {
            Fragment f1 = fm.findFragmentByTag("1");
            if (f1 != null && !f1.isHidden()) activeFragment = f1;
        }
    }

    private void setupBottomNavigation() {
        binding.presidentBottomNav.setOnItemSelectedListener(item -> {
            int itemId = item.getItemId();
            if (itemId == R.id.nav_president_dashboard) {
                switchFragment(dashboardFragment);
                return true;
            } else if (itemId == R.id.nav_president_members) {
                switchFragment(membersFragment);
                return true;
            } else if (itemId == R.id.nav_president_transactions) {
                switchFragment(transactionsFragment);
                return true;
            } else if (itemId == R.id.nav_president_approvals) {
                switchFragment(approvalsFragment);
                return true;
            } else if (itemId == R.id.nav_president_profile) {
                switchFragment(profileFragment);
                return true;
            }
            return false;
        });
    }

    private void switchFragment(Fragment target) {
        if (target != activeFragment) {
            getSupportFragmentManager().beginTransaction()
                    .hide(activeFragment)
                    .show(target)
                    .commit();
            activeFragment = target;
        }
    }

    public void navigateToTab(int tabIndex) {
        if (tabIndex == 0) {
            binding.presidentBottomNav.setSelectedItemId(R.id.nav_president_dashboard);
        } else if (tabIndex == 1) {
            binding.presidentBottomNav.setSelectedItemId(R.id.nav_president_members);
        } else if (tabIndex == 2) {
            binding.presidentBottomNav.setSelectedItemId(R.id.nav_president_transactions);
        } else if (tabIndex == 3) {
            binding.presidentBottomNav.setSelectedItemId(R.id.nav_president_approvals);
        } else if (tabIndex == 4) {
            binding.presidentBottomNav.setSelectedItemId(R.id.nav_president_profile);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshPendingApprovalsBadge();
    }

    public void updateApprovalsBadge(int count) {
        if (binding == null || binding.presidentBottomNav == null) return;
        try {
            com.google.android.material.badge.BadgeDrawable badge = binding.presidentBottomNav.getOrCreateBadge(R.id.nav_president_approvals);
            if (count > 0) {
                badge.setVisible(true);
                badge.setNumber(count);
                badge.setBackgroundColor(androidx.core.content.ContextCompat.getColor(this, R.color.danger_red));
            } else {
                badge.setVisible(false);
                badge.clearNumber();
            }
        } catch (Exception ignored) {}
    }

    public void refreshPendingApprovalsBadge() {
        if (session == null || !session.isLoggedIn()) return;
        long coopId = session.getCooperativeId() != null ? session.getCooperativeId() : 1L;
        com.example.ikimina.data.repository.IkiminaRepository.getInstance(this).loadPresidentApprovals(coopId, new com.example.ikimina.data.repository.IkiminaRepository.RepositoryCallback<com.google.gson.JsonObject>() {
            @Override
            public void onSuccess(com.google.gson.JsonObject data) {
                runOnUiThread(() -> {
                    if (data == null) return;
                    int count = 0;
                    if (data.has("pending_withdrawals") && data.get("pending_withdrawals").isJsonArray()) {
                        count += data.getAsJsonArray("pending_withdrawals").size();
                    } else if (data.has("withdrawals") && data.get("withdrawals").isJsonArray()) {
                        count += data.getAsJsonArray("withdrawals").size();
                    }
                    if (data.has("pending_loans") && data.get("pending_loans").isJsonArray()) {
                        count += data.getAsJsonArray("pending_loans").size();
                    } else if (data.has("loans") && data.get("loans").isJsonArray()) {
                        count += data.getAsJsonArray("loans").size();
                    }
                    if (data.has("pending_repayments") && data.get("pending_repayments").isJsonArray()) {
                        count += data.getAsJsonArray("pending_repayments").size();
                    }
                    if (data.has("pending_contributions") && data.get("pending_contributions").isJsonArray()) {
                        count += data.getAsJsonArray("pending_contributions").size();
                    }
                    updateApprovalsBadge(count);
                });
            }

            @Override
            public void onError(String error) {}
        });
    }

    private void setupBackNavigation() {
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (activeFragment != dashboardFragment) {
                    binding.presidentBottomNav.setSelectedItemId(R.id.nav_president_dashboard);
                } else {
                    finish();
                }
            }
        });
    }
}

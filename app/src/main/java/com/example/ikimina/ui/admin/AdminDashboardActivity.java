package com.example.ikimina.ui.admin;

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
import com.example.ikimina.databinding.ActivityAdminDashboardBinding;
import com.example.ikimina.ui.auth.LoginActivity;
import com.example.ikimina.ui.common.BaseActivity;

public class AdminDashboardActivity extends BaseActivity {

    private ActivityAdminDashboardBinding binding;
    private SecureSessionManager session;

    private final AdminDashboardFragment dashboardFragment = new AdminDashboardFragment();
    private final AdminCooperativesFragment cooperativesFragment = new AdminCooperativesFragment();
    private final AdminUsersFragment usersFragment = new AdminUsersFragment();
    private final AdminReportsFragment reportsFragment = new AdminReportsFragment();
    private final AdminProfileFragment profileFragment = new AdminProfileFragment();

    private Fragment activeFragment = dashboardFragment;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityAdminDashboardBinding.inflate(getLayoutInflater());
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
            transaction.add(R.id.fragment_container_admin, profileFragment, "5").hide(profileFragment);
            transaction.add(R.id.fragment_container_admin, reportsFragment, "4").hide(reportsFragment);
            transaction.add(R.id.fragment_container_admin, usersFragment, "3").hide(usersFragment);
            transaction.add(R.id.fragment_container_admin, cooperativesFragment, "2").hide(cooperativesFragment);
            transaction.add(R.id.fragment_container_admin, dashboardFragment, "1");
            transaction.commit();
            activeFragment = dashboardFragment;
        } else {
            Fragment f1 = fm.findFragmentByTag("1");
            if (f1 != null && !f1.isHidden()) activeFragment = f1;
        }
    }

    private void setupBottomNavigation() {
        binding.adminBottomNav.setOnItemSelectedListener(item -> {
            int itemId = item.getItemId();
            if (itemId == R.id.nav_admin_dashboard) {
                switchFragment(dashboardFragment);
                return true;
            } else if (itemId == R.id.nav_admin_cooperatives) {
                switchFragment(cooperativesFragment);
                return true;
            } else if (itemId == R.id.nav_admin_users) {
                switchFragment(usersFragment);
                return true;
            } else if (itemId == R.id.nav_admin_reports) {
                switchFragment(reportsFragment);
                return true;
            } else if (itemId == R.id.nav_admin_profile) {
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
            binding.adminBottomNav.setSelectedItemId(R.id.nav_admin_dashboard);
        } else if (tabIndex == 1) {
            binding.adminBottomNav.setSelectedItemId(R.id.nav_admin_cooperatives);
        } else if (tabIndex == 2) {
            binding.adminBottomNav.setSelectedItemId(R.id.nav_admin_users);
        } else if (tabIndex == 3) {
            binding.adminBottomNav.setSelectedItemId(R.id.nav_admin_reports);
        } else if (tabIndex == 4) {
            binding.adminBottomNav.setSelectedItemId(R.id.nav_admin_profile);
        }
    }

    private void setupBackNavigation() {
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (activeFragment != dashboardFragment) {
                    binding.adminBottomNav.setSelectedItemId(R.id.nav_admin_dashboard);
                } else {
                    finish();
                }
            }
        });
    }
}

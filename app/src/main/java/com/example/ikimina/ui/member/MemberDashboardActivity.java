package com.example.ikimina.ui.member;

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
import com.example.ikimina.databinding.ActivityMemberDashboardBinding;
import com.example.ikimina.ui.auth.LoginActivity;
import com.example.ikimina.ui.common.BaseActivity;

public class MemberDashboardActivity extends BaseActivity {

    private ActivityMemberDashboardBinding binding;
    private SecureSessionManager session;

    private final MemberDashboardFragment dashboardFragment = new MemberDashboardFragment();
    private final MemberHistoryFragment historyFragment = new MemberHistoryFragment();
    private final MemberLoansFragment loansFragment = new MemberLoansFragment();
    private final MemberNotificationsFragment notificationsFragment = new MemberNotificationsFragment();
    private final MemberProfileFragment profileFragment = new MemberProfileFragment();

    private Fragment activeFragment = dashboardFragment;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMemberDashboardBinding.inflate(getLayoutInflater());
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
            transaction.add(R.id.fragment_container_member, profileFragment, "5").hide(profileFragment);
            transaction.add(R.id.fragment_container_member, notificationsFragment, "4").hide(notificationsFragment);
            transaction.add(R.id.fragment_container_member, loansFragment, "3").hide(loansFragment);
            transaction.add(R.id.fragment_container_member, historyFragment, "2").hide(historyFragment);
            transaction.add(R.id.fragment_container_member, dashboardFragment, "1");
            transaction.commit();
            activeFragment = dashboardFragment;
        } else {
            Fragment f1 = fm.findFragmentByTag("1");
            if (f1 != null && !f1.isHidden()) activeFragment = f1;
        }
    }

    private void setupBottomNavigation() {
        binding.memberBottomNav.setOnItemSelectedListener(item -> {
            int itemId = item.getItemId();
            if (itemId == R.id.nav_member_home) {
                switchFragment(dashboardFragment);
                return true;
            } else if (itemId == R.id.nav_member_history) {
                switchFragment(historyFragment);
                return true;
            } else if (itemId == R.id.nav_member_loans) {
                switchFragment(loansFragment);
                return true;
            } else if (itemId == R.id.nav_member_notifications) {
                switchFragment(notificationsFragment);
                return true;
            } else if (itemId == R.id.nav_member_profile) {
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
            binding.memberBottomNav.setSelectedItemId(R.id.nav_member_home);
        } else if (tabIndex == 1) {
            binding.memberBottomNav.setSelectedItemId(R.id.nav_member_history);
        } else if (tabIndex == 2) {
            binding.memberBottomNav.setSelectedItemId(R.id.nav_member_loans);
        } else if (tabIndex == 3) {
            binding.memberBottomNav.setSelectedItemId(R.id.nav_member_notifications);
        } else if (tabIndex == 4) {
            binding.memberBottomNav.setSelectedItemId(R.id.nav_member_profile);
        }
    }

    private void setupBackNavigation() {
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (activeFragment != dashboardFragment) {
                    binding.memberBottomNav.setSelectedItemId(R.id.nav_member_home);
                } else {
                    finish();
                }
            }
        });
    }
}

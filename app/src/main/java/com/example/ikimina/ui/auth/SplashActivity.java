package com.example.ikimina.ui.auth;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;

import com.example.ikimina.data.session.SecureSessionManager;
import com.example.ikimina.databinding.ActivitySplashBinding;
import com.example.ikimina.ui.admin.AdminDashboardActivity;
import com.example.ikimina.ui.member.MemberDashboardActivity;
import com.example.ikimina.ui.president.PresidentDashboardActivity;
import com.example.ikimina.util.Constants;

/**
 * Screen 01: Splash Screen.
 * Displays official Rwandan Agaseke cooperative crest, initializes security,
 * and seamlessly routes to the appropriate dashboard if session exists, or LoginActivity.
 */
public class SplashActivity extends com.example.ikimina.ui.common.BaseActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);

        ActivitySplashBinding binding = ActivitySplashBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        new Handler(Looper.getMainLooper()).postDelayed(this::routeNextScreen, 1500);
    }

    private void routeNextScreen() {
        SecureSessionManager session = SecureSessionManager.getInstance(this);

        if (session.isLoggedIn()) {
            String role = session.getUserRole();
            if (Constants.ROLE_ADMIN.equals(role)) {
                startActivity(new Intent(this, AdminDashboardActivity.class));
            } else if (Constants.ROLE_PRESIDENT.equals(role)) {
                startActivity(new Intent(this, PresidentDashboardActivity.class));
            } else {
                startActivity(new Intent(this, MemberDashboardActivity.class));
            }
        } else {
            startActivity(new Intent(this, LoginActivity.class));
        }
        finish();
    }
}

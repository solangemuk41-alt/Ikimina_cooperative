package com.example.ikimina.data.session;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.widget.Toast;

import com.example.ikimina.R;
import com.example.ikimina.ui.auth.ForgotPasswordActivity;
import com.example.ikimina.ui.auth.LoginActivity;
import com.example.ikimina.ui.auth.SplashActivity;

import java.lang.ref.WeakReference;

/**
 * Enterprise Session Timeout Manager for IKIMINA Cooperative.
 * Automatically logs out users after a configurable period of inactivity (default: 5 minutes)
 * to comply with financial, banking, and data protection security standards.
 */
public class SessionTimeoutManager {

    private static final String TAG = "SessionTimeoutManager";
    public static final long DEFAULT_TIMEOUT_MS = 5 * 60 * 1000L; // 5 minutes inactivity

    private static SessionTimeoutManager instance;
    private final Context appContext;
    private final SecureSessionManager sessionManager;
    private final Handler handler = new Handler(Looper.getMainLooper());

    private WeakReference<Activity> currentActivityRef;
    private long lastInteractionTime = System.currentTimeMillis();
    private boolean isTimerRunning = false;
    private long timeoutMs = DEFAULT_TIMEOUT_MS;

    private final Runnable timeoutRunnable = new Runnable() {
        @Override
        public void run() {
            checkTimeoutAndLogout();
        }
    };

    private SessionTimeoutManager(Context context) {
        this.appContext = context.getApplicationContext();
        this.sessionManager = SecureSessionManager.getInstance(this.appContext);
        this.lastInteractionTime = System.currentTimeMillis();
    }

    public static synchronized SessionTimeoutManager getInstance(Context context) {
        if (instance == null) {
            instance = new SessionTimeoutManager(context);
        }
        return instance;
    }

    public void setTimeoutMinutes(int minutes) {
        if (minutes > 0) {
            this.timeoutMs = minutes * 60 * 1000L;
            rescheduleTimer();
        }
    }

    public long getTimeoutMs() {
        return timeoutMs;
    }

    public void recordInteraction() {
        lastInteractionTime = System.currentTimeMillis();
        sessionManager.recordUserInteraction();
        if (sessionManager.isLoggedIn() && isTimerRunning) {
            rescheduleTimer();
        }
    }

    public void onActivityResumed(Activity activity) {
        if (isAuthActivity(activity)) {
            stopTimer();
            currentActivityRef = new WeakReference<>(activity);
            return;
        }

        currentActivityRef = new WeakReference<>(activity);

        if (!sessionManager.isLoggedIn()) {
            stopTimer();
            return;
        }

        long elapsed = System.currentTimeMillis() - lastInteractionTime;
        if (elapsed >= timeoutMs) {
            Log.w(TAG, "Inactivity timeout exceeded on resume (" + elapsed + " ms >= " + timeoutMs + " ms). Triggering auto-logout.");
            performAutoLogout();
        } else {
            startTimer(timeoutMs - elapsed);
        }
    }

    public void onActivityPaused(Activity activity) {
        if (currentActivityRef != null && currentActivityRef.get() == activity) {
            currentActivityRef.clear();
        }
        stopTimer();
    }

    private void rescheduleTimer() {
        stopTimer();
        if (sessionManager.isLoggedIn()) {
            startTimer(timeoutMs);
        }
    }

    private void startTimer(long delayMs) {
        stopTimer();
        handler.postDelayed(timeoutRunnable, Math.max(1000L, delayMs));
        isTimerRunning = true;
    }

    private void stopTimer() {
        handler.removeCallbacks(timeoutRunnable);
        isTimerRunning = false;
    }

    private void checkTimeoutAndLogout() {
        if (!sessionManager.isLoggedIn()) {
            stopTimer();
            return;
        }

        long elapsed = System.currentTimeMillis() - lastInteractionTime;
        if (elapsed >= timeoutMs) {
            Log.w(TAG, "Inactivity timeout fired while app in foreground. Triggering auto-logout.");
            performAutoLogout();
        } else {
            startTimer(timeoutMs - elapsed);
        }
    }

    public void performAutoLogout() {
        stopTimer();

        if (!sessionManager.isLoggedIn()) {
            return;
        }

        Log.i(TAG, "Executing automatic logout due to user inactivity.");
        sessionManager.clearSession();

        Activity currentActivity = currentActivityRef != null ? currentActivityRef.get() : null;
        Context targetContext = currentActivity != null ? currentActivity : appContext;

        Intent loginIntent = new Intent(targetContext, LoginActivity.class);
        loginIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        loginIntent.putExtra("session_expired", true);

        targetContext.startActivity(loginIntent);

        if (currentActivity != null && !currentActivity.isFinishing()) {
            currentActivity.finish();
        }

        Toast.makeText(appContext, R.string.msg_session_expired_inactivity, Toast.LENGTH_LONG).show();
    }

    private boolean isAuthActivity(Activity activity) {
        return activity instanceof LoginActivity ||
                activity instanceof SplashActivity ||
                activity instanceof ForgotPasswordActivity;
    }
}

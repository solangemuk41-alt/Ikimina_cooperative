package com.example.ikimina;

import android.app.Application;

import com.example.ikimina.data.api.NetworkAutoDetector;
import com.example.ikimina.data.session.SecureSessionManager;
import com.example.ikimina.util.ThemeHelper;

/**
 * Main Application class for IKIMINA Cooperative.
 * Initializes theme, global configurations, and secure keystore storage.
 */
public class IkiminaApplication extends Application {

    private static IkiminaApplication instance;

    public static IkiminaApplication getInstance() {
        return instance;
    }

    @Override
    public void onCreate() {
        super.onCreate();
        instance = this;

        // Apply persisted user theme preference (Light, Dark, or System Default)
        ThemeHelper.applyTheme(this);

        // Pre-initialize Keystore-backed session manager and inactivity timeout monitor
        SecureSessionManager.getInstance(this);
        com.example.ikimina.data.session.SessionTimeoutManager.getInstance(this);

        // Apply persisted language/locale (English or Kinyarwanda)
        com.example.ikimina.util.LocaleHelper.wrapContext(this);

        registerActivityLifecycleCallbacks(new ActivityLifecycleCallbacks() {
            @Override
            public void onActivityCreated(android.app.Activity activity, android.os.Bundle savedInstanceState) {
                com.example.ikimina.util.LocaleHelper.applyLocale(activity, com.example.ikimina.util.LocaleHelper.getLanguage(activity));
            }
            @Override public void onActivityStarted(android.app.Activity activity) {}
            @Override public void onActivityResumed(android.app.Activity activity) {}
            @Override public void onActivityPaused(android.app.Activity activity) {}
            @Override public void onActivityStopped(android.app.Activity activity) {}
            @Override public void onActivitySaveInstanceState(android.app.Activity activity, android.os.Bundle outState) {}
            @Override public void onActivityDestroyed(android.app.Activity activity) {}
        });

        // Schedule WorkManager periodic synchronization (every 15 minutes)
        com.example.ikimina.data.sync.SyncWorker.schedulePeriodicSync(this);

        // Initialize zero-config automatic network detection & loopback discovery
        NetworkAutoDetector.init(this);
    }

    @Override
    protected void attachBaseContext(android.content.Context base) {
        super.attachBaseContext(com.example.ikimina.util.LocaleHelper.wrapContext(base));
    }

    @Override
    public void onConfigurationChanged(android.content.res.Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        com.example.ikimina.util.LocaleHelper.applyLocale(this, com.example.ikimina.util.LocaleHelper.getLanguage(this));
    }
}

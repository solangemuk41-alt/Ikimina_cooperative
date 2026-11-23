package com.example.ikimina.ui.common;

import android.content.Context;
import androidx.appcompat.app.AppCompatActivity;
import com.example.ikimina.util.LocaleHelper;

/**
 * Common Base Activity that wraps the base context with the user's selected language
 * (English or Kinyarwanda) before layout inflation.
 */
public abstract class BaseActivity extends AppCompatActivity {

    @Override
    protected void attachBaseContext(Context newBase) {
        super.attachBaseContext(LocaleHelper.wrapContext(newBase));
    }

    @Override
    protected void onCreate(android.os.Bundle savedInstanceState) {
        LocaleHelper.applyLocale(this, LocaleHelper.getLanguage(this));
        super.onCreate(savedInstanceState);
    }

    @Override
    public void onUserInteraction() {
        super.onUserInteraction();
        com.example.ikimina.data.session.SessionTimeoutManager.getInstance(this).recordInteraction();
    }

    @Override
    protected void onResume() {
        super.onResume();
        com.example.ikimina.data.session.SessionTimeoutManager.getInstance(this).onActivityResumed(this);
    }

    @Override
    protected void onPause() {
        super.onPause();
        com.example.ikimina.data.session.SessionTimeoutManager.getInstance(this).onActivityPaused(this);
    }
}

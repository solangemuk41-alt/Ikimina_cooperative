package com.example.ikimina.util;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.appcompat.app.AppCompatDelegate;

/**
 * Utility helper to manage and persist theme preferences (Light, Dark, Follow System).
 */
public final class ThemeHelper {

    public static final int THEME_LIGHT = 0;
    public static final int THEME_DARK = 1;
    public static final int THEME_SYSTEM = 2;

    private ThemeHelper() {
        // Prevent instantiation
    }

    /**
     * Applies the saved theme preference on application startup or when user changes preference.
     */
    public static void applyTheme(Context context) {
        // Enforce official high-contrast financial cooperative palette from Master Specification
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
    }

    /**
     * Updates and applies the selected theme mode.
     */
    public static void setThemeMode(Context context, int themeMode) {
        SharedPreferences prefs = context.getSharedPreferences(Constants.PREF_NAME_SETTINGS, Context.MODE_PRIVATE);
        prefs.edit().putInt(Constants.KEY_THEME_MODE, themeMode).apply();
        applyTheme(context);
    }

    /**
     * Returns the currently saved theme mode (defaults to THEME_SYSTEM).
     */
    public static int getThemeMode(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(Constants.PREF_NAME_SETTINGS, Context.MODE_PRIVATE);
        return prefs.getInt(Constants.KEY_THEME_MODE, THEME_SYSTEM);
    }
}

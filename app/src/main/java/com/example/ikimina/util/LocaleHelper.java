package com.example.ikimina.util;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.content.res.Resources;
import android.os.Build;
import android.os.LocaleList;
import android.util.DisplayMetrics;

import java.util.Locale;

/**
 * Universal Multi-Language & Locale Management Helper for IKIMINA Cooperative Platform.
 * Supports dynamic runtime switching between English (en) and Kinyarwanda (rw),
 * persisting the user's selected language across sessions, updating application-level
 * and activity-level resources, and executing seamless recreation.
 */
public class LocaleHelper {

    private static final String PREF_NAME = "ikimina_language_prefs";
    private static final String KEY_LANGUAGE = "app_language";

    public static final String LANGUAGE_ENGLISH = "en";
    public static final String LANGUAGE_KINYARWANDA = "rw";

    public static String getLanguage(Context context) {
        if (context == null) return LANGUAGE_ENGLISH;
        SharedPreferences prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        return prefs.getString(KEY_LANGUAGE, LANGUAGE_ENGLISH);
    }

    public static void setLanguage(Context context, String languageCode) {
        if (context == null || languageCode == null) return;
        SharedPreferences prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        prefs.edit().putString(KEY_LANGUAGE, languageCode).commit();
        applyLocale(context, languageCode);
        if (context.getApplicationContext() != null && context.getApplicationContext() != context) {
            applyLocale(context.getApplicationContext(), languageCode);
        }
    }

    public static Context wrapContext(Context context) {
        String lang = getLanguage(context);
        return applyLocale(context, lang);
    }

    public static Context applyLocale(Context context, String languageCode) {
        Locale targetLocale = new Locale(languageCode);
        Locale.setDefault(targetLocale);

        Resources res = context.getResources();
        Configuration config = new Configuration(res.getConfiguration());

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            config.setLocale(targetLocale);
            LocaleList localeList = new LocaleList(targetLocale);
            LocaleList.setDefault(localeList);
            config.setLocales(localeList);
            Context localizedContext = context.createConfigurationContext(config);
            try {
                res.updateConfiguration(config, res.getDisplayMetrics());
            } catch (Exception ignored) {}
            return localizedContext;
        } else {
            config.locale = targetLocale;
            res.updateConfiguration(config, res.getDisplayMetrics());
            return context;
        }
    }

    public static void switchLanguageAndRecreate(Activity activity, String newLang, int selectedTab) {
        if (activity == null || newLang == null) return;
        setLanguage(activity, newLang);
        applyLocale(activity, newLang);

        // Immediate seamless restart of the activity with clean new configuration
        Intent intent = new Intent(activity, activity.getClass());
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_NO_ANIMATION);
        if (selectedTab >= 0) {
            intent.putExtra("selected_tab", selectedTab);
        }
        activity.finish();
        activity.overridePendingTransition(0, 0);
        activity.startActivity(intent);
        activity.overridePendingTransition(0, 0);
    }

    public static void switchLanguageAndRecreate(Activity activity, String newLang) {
        switchLanguageAndRecreate(activity, newLang, -1);
    }

    public static boolean isKinyarwanda(Context context) {
        return LANGUAGE_KINYARWANDA.equalsIgnoreCase(getLanguage(context));
    }
}

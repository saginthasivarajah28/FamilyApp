package com.example.family_wallet.utils;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Configuration;

import java.util.Locale;

public class LanguageUtils {

    private static final String PREFS = "AccountSettingsPrefs";
    private static final String KEY_LANGUAGE = "language";

    // 🔹 Save selected language
    public static void saveLanguage(Context context, String languageCode) {
        SharedPreferences prefs =
                context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        prefs.edit().putString(KEY_LANGUAGE, languageCode).apply();
    }

    // 🔹 Get saved language
    public static String getSavedLanguage(Context context) {
        SharedPreferences prefs =
                context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        return prefs.getString(KEY_LANGUAGE, "en"); // default English
    }

    // 🔹 APPLY language (IMPORTANT – must return Context)
    public static Context applyLanguage(Context context) {
        String languageCode = getSavedLanguage(context);

        Locale locale = new Locale(languageCode);
        Locale.setDefault(locale);

        Configuration config = new Configuration(context.getResources().getConfiguration());
        config.setLocale(locale);

        return context.createConfigurationContext(config);
    }
}

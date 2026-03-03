package com.example.family_wallet.utils;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import androidx.appcompat.app.AppCompatDelegate;

public class AppThemeUtils {

    private static final String PREF_NAME = "AppThemePrefs";
    private static final String KEY_THEME = "app_theme";

    // Theme constants
    public static final String THEME_LIGHT = "Light";
    public static final String THEME_DARK = "Dark";
    public static final String THEME_AUTO = "Auto (Follow system)";

    /**
     * Save selected theme to SharedPreferences
     */
    public static void saveTheme(Context context, String themeName) {
        SharedPreferences prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        prefs.edit().putString(KEY_THEME, themeName).apply();
    }

    /**
     * Get saved theme from SharedPreferences
     */
    public static String getSavedTheme(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        return prefs.getString(KEY_THEME, THEME_LIGHT);
    }

    /**
     * Apply theme to the entire app
     */
    public static void applyTheme(String theme) {
        switch (theme) {
            case THEME_DARK:
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES);
                break;
            case THEME_LIGHT:
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
                break;
            case THEME_AUTO:
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
                break;
            default:
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
                break;
        }
    }

    /**
     * Apply saved theme to activity
     */
    public static void applyThemeToActivity(Context context) {
        String savedTheme = getSavedTheme(context);
        applyTheme(savedTheme);
    }

    /**
     * Check if current theme is dark mode
     */
    public static boolean isDarkMode(Context context) {
        String savedTheme = getSavedTheme(context);

        if (savedTheme.equals(THEME_DARK)) {
            return true;
        } else if (savedTheme.equals(THEME_AUTO)) {
            int nightModeFlags = context.getResources().getConfiguration().uiMode &
                    Configuration.UI_MODE_NIGHT_MASK;
            return nightModeFlags == Configuration.UI_MODE_NIGHT_YES;
        }

        // Light theme
        return false;
    }
}
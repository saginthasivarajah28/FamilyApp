package com.example.family_wallet;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.content.res.Resources;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.View;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.content.ContextCompat;

import com.example.family_wallet.utils.AppThemeUtils;
import com.example.family_wallet.utils.CurrencyManager;
import com.example.family_wallet.utils.CurrencyPreferences;
import com.example.family_wallet.utils.TranslationManager;

import java.util.Locale;

public abstract class BaseActivity extends AppCompatActivity {

    protected static final String TAG = "BaseActivity";
    private static final String LANGUAGE_PREFS = "AppLanguage";
    private static final String KEY_LANGUAGE_CODE = "language_code";
    private static final String KEY_LANGUAGE_NAME = "language_name";
    private static final String CURRENCY_PREFS = "AppCurrency";
    private static final String KEY_CURRENCY_CODE = "currency_code";
    private static final String KEY_CURRENCY_NAME = "currency_name";
    private static final String THEME_PREFS = "AppThemePrefs";
    private static final String KEY_THEME = "app_theme";

    protected TranslationManager translationManager;
    protected CurrencyManager currencyManager;
    protected CurrencyPreferences currencyPreferences;

    protected String currentLanguageCode = "en";
    protected String currentLanguageName = "English";
    protected String currentCurrencyCode = "LKR";
    protected String currentCurrencyName = "Sri Lankan Rupee";
    protected String currentTheme = "Light";

    protected Handler translationHandler = new Handler(Looper.getMainLooper());
    private static final long TRANSLATION_DELAY = 1000;

    private CurrencyUpdateReceiver currencyReceiver;
    private boolean isCurrencyReceiverRegistered = false;

    private boolean isProcessingCurrencyUpdate = false;
    private long lastCurrencyUpdateTime = 0;
    private static final long CURRENCY_UPDATE_COOLDOWN = 1000;
    private static final int MAX_CONSECUTIVE_UPDATES = 3;
    private int consecutiveCurrencyUpdates = 0;
    private long lastCurrencyToastTime = 0;
    private static final long TOAST_COOLDOWN = 2000;

    // Theme constants
    public static final String THEME_LIGHT = "Light";
    public static final String THEME_DARK = "Dark";
    public static final String THEME_AUTO = "Auto";

    @Override
    protected void attachBaseContext(Context base) {
        // Load preferences before super call
        SharedPreferences langPrefs = base.getSharedPreferences(LANGUAGE_PREFS, Context.MODE_PRIVATE);
        String lang = langPrefs.getString(KEY_LANGUAGE_CODE, "en");
        String langName = langPrefs.getString(KEY_LANGUAGE_NAME, "English");

        SharedPreferences currPrefs = base.getSharedPreferences(CURRENCY_PREFS, Context.MODE_PRIVATE);
        String currency = currPrefs.getString(KEY_CURRENCY_CODE, "LKR");
        String currencyName = currPrefs.getString(KEY_CURRENCY_NAME, "Sri Lankan Rupee");

        SharedPreferences themePrefs = base.getSharedPreferences(THEME_PREFS, Context.MODE_PRIVATE);
        String theme = themePrefs.getString(KEY_THEME, THEME_LIGHT);

        currentLanguageCode = lang;
        currentLanguageName = langName;
        currentCurrencyCode = currency;
        currentCurrencyName = currencyName;
        currentTheme = theme;

        Log.d(TAG, "attachBaseContext - Language: " + lang + ", Currency: " + currency + ", Theme: " + theme);

        // Apply locale to context
        Context updatedContext = updateBaseContextLocale(base, lang);
        super.attachBaseContext(updatedContext);
    }

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        // Apply theme BEFORE super.onCreate
        applyTheme();

        super.onCreate(savedInstanceState);

        try {
            // Re-load preferences (in case they changed)
            SharedPreferences langPrefs = getSharedPreferences(LANGUAGE_PREFS, MODE_PRIVATE);
            currentLanguageCode = langPrefs.getString(KEY_LANGUAGE_CODE, "en");
            currentLanguageName = langPrefs.getString(KEY_LANGUAGE_NAME, "English");

            SharedPreferences currPrefs = getSharedPreferences(CURRENCY_PREFS, MODE_PRIVATE);
            currentCurrencyCode = currPrefs.getString(KEY_CURRENCY_CODE, "LKR");
            currentCurrencyName = currPrefs.getString(KEY_CURRENCY_NAME, "Sri Lankan Rupee");

            SharedPreferences themePrefs = getSharedPreferences(THEME_PREFS, MODE_PRIVATE);
            currentTheme = themePrefs.getString(KEY_THEME, THEME_LIGHT);

            // Initialize managers
            translationManager = TranslationManager.getInstance(this);
            currencyManager = CurrencyManager.getInstance(this);
            currencyPreferences = CurrencyPreferences.getInstance(this);

            Log.d(TAG, "onCreate - Language: " + currentLanguageCode +
                    ", Currency: " + currentCurrencyCode + ", Theme: " + currentTheme);
        } catch (Exception e) {
            Log.e(TAG, "Error in onCreate: " + e.getMessage());
        }
    }

    /**
     * Apply the saved theme by setting the appropriate style.
     */
    private void applyTheme() {
        String theme = getSavedTheme();
        Log.d(TAG, "applyTheme() - applying: " + theme);

        if (THEME_DARK.equals(theme)) {
            setTheme(R.style.Theme_FamilyWallet_Dark);
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES);
        } else if (THEME_AUTO.equals(theme)) {
            setTheme(R.style.Theme_FamilyWallet);
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
        } else {
            setTheme(R.style.Theme_FamilyWallet);
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
        }
    }

    /**
     * Get the saved theme from SharedPreferences.
     */
    private String getSavedTheme() {
        return getSharedPreferences(THEME_PREFS, MODE_PRIVATE)
                .getString(KEY_THEME, THEME_LIGHT);
    }

    /**
     * Save the theme and recreate the activity to apply it.
     */
    public void saveTheme(String theme) {
        SharedPreferences.Editor editor = getSharedPreferences(THEME_PREFS, MODE_PRIVATE).edit();
        editor.putString(KEY_THEME, theme);
        editor.apply();

        this.currentTheme = theme;
        AppThemeUtils.saveTheme(this, theme); // if you have such a utility

        Log.d(TAG, "✅ Saved theme: " + theme);

        // Recreate to apply new theme
        recreate();
    }

    // ---------- Rest of your existing methods (unchanged) ----------

    @Override
    protected void onResume() {
        super.onResume();

        try {
            // Check for language changes
            SharedPreferences langPrefs = getSharedPreferences(LANGUAGE_PREFS, MODE_PRIVATE);
            String savedLangCode = langPrefs.getString(KEY_LANGUAGE_CODE, "en");
            String savedLangName = langPrefs.getString(KEY_LANGUAGE_NAME, "English");

            // Check for currency changes
            SharedPreferences currPrefs = getSharedPreferences(CURRENCY_PREFS, MODE_PRIVATE);
            String savedCurrCode = currPrefs.getString(KEY_CURRENCY_CODE, "LKR");
            String savedCurrName = currPrefs.getString(KEY_CURRENCY_NAME, "Sri Lankan Rupee");

            // Check for theme changes
            SharedPreferences themePrefs = getSharedPreferences(THEME_PREFS, MODE_PRIVATE);
            String savedTheme = themePrefs.getString(KEY_THEME, THEME_LIGHT);

            boolean languageChanged = !savedLangCode.equals(currentLanguageCode);
            boolean currencyChanged = !savedCurrCode.equals(currentCurrencyCode);
            boolean themeChanged = !savedTheme.equals(currentTheme);

            if (languageChanged || currencyChanged || themeChanged) {
                Log.d(TAG, "Language/Currency/Theme changed, recreating...");
                currentLanguageCode = savedLangCode;
                currentLanguageName = savedLangName;
                currentCurrencyCode = savedCurrCode;
                currentCurrencyName = savedCurrName;
                currentTheme = savedTheme;

                recreate();
                return;
            }

            // Register currency receiver
            registerCurrencyReceiver();

            // Start translation with delay
            translationHandler.removeCallbacksAndMessages(null);
            translationHandler.postDelayed(this::startSafeTranslation, TRANSLATION_DELAY);

        } catch (Exception e) {
            Log.e(TAG, "Error in onResume: " + e.getMessage());
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        translationHandler.removeCallbacksAndMessages(null);
        unregisterCurrencyReceiver();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        translationHandler.removeCallbacksAndMessages(null);
        unregisterCurrencyReceiver();
    }

    protected void registerCurrencyReceiver() {
        if (!isCurrencyReceiverRegistered) {
            try {
                currencyReceiver = new CurrencyUpdateReceiver();
                IntentFilter filter = new IntentFilter("CURRENCY_UPDATED");

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    registerReceiver(currencyReceiver, filter, Context.RECEIVER_EXPORTED);
                } else {
                    registerReceiver(currencyReceiver, filter);
                }

                isCurrencyReceiverRegistered = true;
                Log.d(TAG, "Currency receiver registered");
            } catch (Exception e) {
                Log.e(TAG, "Error registering currency receiver: " + e.getMessage());
            }
        }
    }

    protected void unregisterCurrencyReceiver() {
        if (isCurrencyReceiverRegistered && currencyReceiver != null) {
            try {
                unregisterReceiver(currencyReceiver);
                isCurrencyReceiverRegistered = false;
                Log.d(TAG, "Currency receiver unregistered");
            } catch (Exception e) {
                Log.e(TAG, "Error unregistering currency receiver: " + e.getMessage());
            }
        }
    }

    private class CurrencyUpdateReceiver extends BroadcastReceiver {
        @Override
        public void onReceive(Context context, Intent intent) {
            if ("CURRENCY_UPDATED".equals(intent.getAction())) {
                long currentTime = System.currentTimeMillis();

                if (currentTime - lastCurrencyUpdateTime < CURRENCY_UPDATE_COOLDOWN) {
                    Log.w(TAG, "Currency update too soon, ignoring (cooldown active)");
                    return;
                }
                if (isProcessingCurrencyUpdate) {
                    Log.w(TAG, "Currency update already in progress, ignoring");
                    return;
                }
                if (consecutiveCurrencyUpdates >= MAX_CONSECUTIVE_UPDATES) {
                    Log.e(TAG, "Too many consecutive currency updates, resetting");
                    consecutiveCurrencyUpdates = 0;
                    isProcessingCurrencyUpdate = false;
                    return;
                }

                isProcessingCurrencyUpdate = true;
                lastCurrencyUpdateTime = currentTime;
                consecutiveCurrencyUpdates++;

                runOnUiThread(() -> {
                    try {
                        String newCurrencyCode = intent.getStringExtra("currency_code");
                        String newCurrencyName = intent.getStringExtra("currency_name");

                        if (newCurrencyCode == null || newCurrencyCode.isEmpty()) {
                            Log.e(TAG, "Invalid currency code received");
                            isProcessingCurrencyUpdate = false;
                            return;
                        }

                        if (newCurrencyCode.equals(currentCurrencyCode)) {
                            Log.d(TAG, "Currency same, no update needed");
                            isProcessingCurrencyUpdate = false;
                            return;
                        }

                        currentCurrencyCode = newCurrencyCode;
                        currentCurrencyName = (newCurrencyName != null) ? newCurrencyName :
                                currencyPreferences.getCurrencyName(newCurrencyCode);

                        saveCurrencyInternal(newCurrencyCode, currentCurrencyName);
                        updateCurrencyDisplays();

                        if (currentTime - lastCurrencyToastTime >= TOAST_COOLDOWN) {
                            String msg = "Currency updated to " + newCurrencyCode;
                            Toast.makeText(BaseActivity.this, msg, Toast.LENGTH_SHORT).show();
                            lastCurrencyToastTime = currentTime;
                        }

                    } catch (Exception e) {
                        Log.e(TAG, "Error in CurrencyUpdateReceiver: " + e.getMessage());
                    } finally {
                        new Handler(Looper.getMainLooper()).postDelayed(() -> {
                            isProcessingCurrencyUpdate = false;
                        }, CURRENCY_UPDATE_COOLDOWN);
                    }
                });
            }
        }
    }

    private void saveCurrencyInternal(String currencyCode, String currencyName) {
        try {
            SharedPreferences.Editor editor = getSharedPreferences(CURRENCY_PREFS, MODE_PRIVATE).edit();
            editor.putString(KEY_CURRENCY_CODE, currencyCode);
            editor.putString(KEY_CURRENCY_NAME, currencyName);
            editor.apply();
        } catch (Exception e) {
            Log.e(TAG, "Error saving currency: " + e.getMessage());
        }
    }

    private void startSafeTranslation() {
        if ("en".equals(currentLanguageCode)) {
            onActivityTranslated();
            return;
        }
        // ... your translation logic (can be simplified)
        onActivityTranslated();
    }

    protected void onActivityTranslated() {
        // Override in child activities if needed
    }

    public void saveLanguage(String languageCode, String languageName) {
        try {
            SharedPreferences.Editor editor = getSharedPreferences(LANGUAGE_PREFS, MODE_PRIVATE).edit();
            editor.putString(KEY_LANGUAGE_CODE, languageCode);
            editor.putString(KEY_LANGUAGE_NAME, languageName);
            editor.apply();

            this.currentLanguageCode = languageCode;
            this.currentLanguageName = languageName;
            Log.d(TAG, "✅ Saved language: " + languageCode + " (" + languageName + ")");
        } catch (Exception e) {
            Log.e(TAG, "Error saving language: " + e.getMessage());
        }
    }

    public void saveCurrency(String currencyCode, String currencyName) {
        try {
            SharedPreferences.Editor editor = getSharedPreferences(CURRENCY_PREFS, MODE_PRIVATE).edit();
            editor.putString(KEY_CURRENCY_CODE, currencyCode);
            editor.putString(KEY_CURRENCY_NAME, currencyName);
            editor.apply();

            this.currentCurrencyCode = currencyCode;
            this.currentCurrencyName = currencyName;
            Log.d(TAG, "✅ Saved currency: " + currencyCode + " (" + currencyName + ")");
        } catch (Exception e) {
            Log.e(TAG, "Error saving currency: " + e.getMessage());
        }
    }

    protected String formatCurrency(double amount) {
        if (currencyManager != null) {
            return currencyManager.formatForDisplay(amount);
        }
        // Fallback
        String symbol = "₹";
        if ("LKR".equals(currentCurrencyCode)) symbol = "රු";
        else if ("USD".equals(currentCurrencyCode)) symbol = "$";
        else if ("EUR".equals(currentCurrencyCode)) symbol = "€";
        else if ("GBP".equals(currentCurrencyCode)) symbol = "£";
        return symbol + " " + String.format("%,.2f", amount);
    }

    protected void updateCurrencyDisplays() {
        // Implement in child activities
    }

    protected void broadcastCurrencyChange(String currencyCode, String currencyName) {
        Intent intent = new Intent("CURRENCY_UPDATED");
        intent.putExtra("currency_code", currencyCode);
        intent.putExtra("currency_name", currencyName);
        sendBroadcast(intent);
    }

    protected void restartAppCompletely() {
        Intent intent = new Intent(this, MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finishAffinity();
    }

    private Context updateBaseContextLocale(Context context, String languageCode) {
        Locale locale = new Locale(languageCode);
        Locale.setDefault(locale);
        Configuration config = new Configuration(context.getResources().getConfiguration());
        config.setLocale(locale);
        return context.createConfigurationContext(config);
    }

    public String getCurrentLanguageCode() { return currentLanguageCode; }
    public String getCurrentLanguageName() { return currentLanguageName; }
    public String getCurrentCurrencyCode() { return currentCurrencyCode; }
    public String getCurrentCurrencyName() { return currentCurrencyName; }
    public String getCurrentTheme() { return currentTheme; }

    public static String getSavedLanguageCode(Context context) {
        return context.getSharedPreferences(LANGUAGE_PREFS, MODE_PRIVATE)
                .getString(KEY_LANGUAGE_CODE, "en");
    }

    public static String getSavedLanguageName(Context context) {
        return context.getSharedPreferences(LANGUAGE_PREFS, MODE_PRIVATE)
                .getString(KEY_LANGUAGE_NAME, "English");
    }

    public static String getSavedCurrencyCode(Context context) {
        return context.getSharedPreferences(CURRENCY_PREFS, MODE_PRIVATE)
                .getString(KEY_CURRENCY_CODE, "LKR");
    }

    public static String getSavedCurrencyName(Context context) {
        return context.getSharedPreferences(CURRENCY_PREFS, MODE_PRIVATE)
                .getString(KEY_CURRENCY_NAME, "Sri Lankan Rupee");
    }

    public static String getSavedTheme(Context context) {
        return context.getSharedPreferences(THEME_PREFS, MODE_PRIVATE)
                .getString(KEY_THEME, THEME_LIGHT);
    }

    public interface CurrencyRefreshCallback {
        void onSuccess(java.util.Map<String, Double> rates);
        void onFailure(String error);
    }
}
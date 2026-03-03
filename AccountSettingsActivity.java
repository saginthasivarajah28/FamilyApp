package com.example.family_wallet;

import android.Manifest;
import android.content.ContentResolver;
import android.content.ContentUris;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.provider.MediaStore;
import android.provider.Settings;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.cardview.widget.CardView;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;

import com.example.family_wallet.utils.AppThemeUtils;
import com.example.family_wallet.utils.CurrencyManager;
import com.example.family_wallet.utils.CurrencyPreferences;
import com.example.family_wallet.utils.LanguageManager;
import com.example.family_wallet.utils.TranslationManager;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.switchmaterial.SwitchMaterial;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParser;
import com.google.gson.reflect.TypeToken;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.io.OutputStream;
import java.lang.reflect.Type;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class AccountSettingsActivity extends BaseActivity {

    // UI Components
    private ImageView backButton;
    private TextView titleText;

    // Account Preferences
    private TextView currencyValue, languageValue, themeValue;
    private CardView currencyCard, languageCard, themeCard;

    // Privacy & Security
    private CardView privacyCard;
    private CardView twoFactorCard;
    private CardView loginActivityCard;
    private SwitchMaterial twoFactorSwitch;
    private TextView twoFactorStatusText;

    // Data Management
    private CardView exportDataCard, clearCacheCard, storageCard;
    private TextView cacheSize, storageUsage;

    // Danger Zone
    private CardView deactivateAccountCard, deleteAccountCard;

    // Translation Settings
    private LinearLayout translationCard;
    private CardView translationOptionsCard;
    private SwitchMaterial translationSwitch;
    private TextView translationStatusText;

    // Firebase
    private FirebaseAuth mAuth;
    private FirebaseFirestore db;
    private FirebaseUser currentUser;

    // SharedPreferences
    private SharedPreferences prefs;
    private SharedPreferences currencyPrefs;

    // Language & Translation
    private LanguageManager languageManager;
    private TranslationManager translationManager;
    private Map<String, String> translationCache;
    private Gson gson;

    // Currency
    private CurrencyManager currencyManager;
    private CurrencyPreferences currencyPreferences;

    // Flags
    private boolean isCurrencySaveInProgress = false;
    private long lastCurrencySaveTime = 0;
    private static final long CURRENCY_SAVE_DELAY = 1000;
    private static final int PERMISSION_REQUEST_WRITE_EXTERNAL_STORAGE = 100;
    private static final int PERMISSION_REQUEST_READ_EXTERNAL_STORAGE = 101;

    // Constants
    private static final String TAG = "AccountSettingsActivity";
    private static final String PREFS_NAME = "AccountSettingsPrefs";
    private static final String CURRENCY_PREFS_NAME = "AppCurrency";
    private static final String KEY_CURRENCY = "currency";
    private static final String KEY_LANGUAGE = "language";
    private static final String KEY_THEME = "theme";
    private static final String KEY_TWO_FACTOR = "two_factor_enabled";
    private static final String KEY_TWO_FACTOR_SETUP = "two_factor_setup_completed";
    private static final String KEY_TWO_FACTOR_EMAIL = "two_factor_email";
    private static final String KEY_TWO_FACTOR_PHONE = "two_factor_phone";
    private static final String KEY_PRIVACY_SETTINGS = "privacy_settings";
    private static final String KEY_LOGIN_HISTORY_ENABLED = "login_history_enabled";
    private static final String KEY_TRANSLATIONS = "translations_cache";
    private static final String KEY_TRANSLATION_ENABLED = "translation_enabled";
    private static final String KEY_CURRENCY_CODE = "currency_code";
    private static final String KEY_CURRENCY_NAME = "currency_name";

    private final String[] themes = {
            AppThemeUtils.THEME_LIGHT,
            AppThemeUtils.THEME_DARK,
            AppThemeUtils.THEME_AUTO
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        // Apply saved theme BEFORE setContentView
        String savedTheme = AppThemeUtils.getSavedTheme(this);
        AppThemeUtils.applyTheme(savedTheme);

        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_account_settings);

        // Initialize Firebase
        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();
        currentUser = mAuth.getCurrentUser();

        // Initialize SharedPreferences
        prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        currencyPrefs = getSharedPreferences(CURRENCY_PREFS_NAME, MODE_PRIVATE);

        // Initialize managers
        initializeManagers();

        // Initialize UI
        initializeViews();
        setupClickListeners();
        loadSettings();
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Re-apply theme in case it was changed by system
        String savedTheme = AppThemeUtils.getSavedTheme(this);
        AppThemeUtils.applyTheme(savedTheme);

        // Refresh privacy and security settings
        loadPrivacySecuritySettings();
    }

    // Initialize managers
    private void initializeManagers() {
        this.gson = new Gson();
        loadTranslationCache();

        languageManager = new LanguageManager(this);
        translationManager = TranslationManager.getInstance(this);

        // Initialize currency managers
        currencyManager = CurrencyManager.getInstance(this);
        currencyPreferences = CurrencyPreferences.getInstance(this);
    }

    private void initializeViews() {
        // Header
        backButton = findViewById(R.id.back_button);
        titleText = findViewById(R.id.title_text);

        // Account Preferences
        currencyValue = findViewById(R.id.currency_value);
        languageValue = findViewById(R.id.language_value);
        themeValue = findViewById(R.id.theme_value);
        currencyCard = findViewById(R.id.currency_card);
        languageCard = findViewById(R.id.language_card);
        themeCard = findViewById(R.id.theme_card);

        // Translation Settings
        translationCard = findViewById(R.id.translation_card);
        translationOptionsCard = findViewById(R.id.translation_options_card);
        translationSwitch = findViewById(R.id.translation_switch);
        translationStatusText = findViewById(R.id.translation_status_text);

        // Privacy & Security
        privacyCard = findViewById(R.id.privacy_card);
        twoFactorCard = findViewById(R.id.two_factor_card);
        loginActivityCard = findViewById(R.id.login_activity_card);
        twoFactorSwitch = findViewById(R.id.two_factor_switch);
        twoFactorStatusText = findViewById(R.id.two_factor_status_text);

        // Data Management
        exportDataCard = findViewById(R.id.export_data_card);
        clearCacheCard = findViewById(R.id.clear_cache_card);
        storageCard = findViewById(R.id.storage_card);
        cacheSize = findViewById(R.id.cache_size);
        storageUsage = findViewById(R.id.storage_usage);

        // Danger Zone
        deactivateAccountCard = findViewById(R.id.deactivate_account_card);
        deleteAccountCard = findViewById(R.id.delete_account_card);
    }

    private void setupClickListeners() {
        // Back button
        backButton.setOnClickListener(v -> onBackPressed());

        // Account Preferences
        currencyCard.setOnClickListener(v -> showCurrencyDialog());
        languageCard.setOnClickListener(v -> showLanguageDialog());
        themeCard.setOnClickListener(v -> showThemeDialog());

        // Translation Settings
        translationCard.setOnClickListener(v -> toggleTranslationSwitch());
        translationSwitch.setOnCheckedChangeListener((buttonView, isChecked) -> {
            onTranslationSwitchChanged(isChecked);
        });
        translationOptionsCard.setOnClickListener(v -> showTranslationOptions());

        // Privacy & Security
        privacyCard.setOnClickListener(v -> navigateToPrivacySettings());
        twoFactorCard.setOnClickListener(v -> showTwoFactorOptions());
        twoFactorSwitch.setOnCheckedChangeListener((buttonView, isChecked) -> {
            onTwoFactorSwitchChanged(isChecked);
        });
        loginActivityCard.setOnClickListener(v -> navigateToLoginActivity());

        // Data Management
        exportDataCard.setOnClickListener(v -> showExportOptionsDialog());
        clearCacheCard.setOnClickListener(v -> clearCache());
        storageCard.setOnClickListener(v -> showStorageDetails());

        // Danger Zone
        deactivateAccountCard.setOnClickListener(v -> showDeactivateDialog());
        deleteAccountCard.setOnClickListener(v -> navigateToDeleteAccount());
    }

    private void loadSettings() {
        // Load from SharedPreferences with default values
        String defaultLanguage = "English";
        String defaultTheme = AppThemeUtils.getSavedTheme(this);

        String language = prefs.getString(KEY_LANGUAGE, defaultLanguage);
        String theme = prefs.getString(KEY_THEME, defaultTheme);
        boolean translationEnabled = prefs.getBoolean(KEY_TRANSLATION_ENABLED, true);

        // Set values
        languageValue.setText(language);
        themeValue.setText(theme);
        translationSwitch.setChecked(translationEnabled);
        updateTranslationStatusText(translationEnabled);

        // Load currency
        updateCurrencyDisplay();

        // Load cache size and storage usage
        calculateCacheSize();
        calculateStorageUsage();

        // Load Privacy & Security settings
        loadPrivacySecuritySettings();

        // Load from Firestore if user is logged in
        if (currentUser != null) {
            loadFromFirestore();
        }
    }

    // -----------------------------------------------
    // CURRENCY
    // -----------------------------------------------
    private void showCurrencyDialog() {
        String title = "Select Currency";
        String cancelText = "Cancel";

        if (currentLanguageCode.equals("ta")) {
            title = "நாணயத்தைத் தேர்ந்தெடுக்கவும்";
            cancelText = "ரத்து செய்";
        }

        String[] currencies = {
                "LKR - Sri Lankan Rupee",
                "USD - US Dollar",
                "EUR - Euro",
                "GBP - British Pound",
                "INR - Indian Rupee",
                "AUD - Australian Dollar",
                "CAD - Canadian Dollar",
                "JPY - Japanese Yen",
                "CNY - Chinese Yuan",
                "SGD - Singapore Dollar",
                "AED - UAE Dirham",
                "MYR - Malaysian Ringgit"
        };

        String currentCurrency = getCurrentCurrencyCode();
        int selectedIndex = 0;
        for (int i = 0; i < currencies.length; i++) {
            if (currencies[i].startsWith(currentCurrency)) {
                selectedIndex = i;
                break;
            }
        }

        new MaterialAlertDialogBuilder(this)
                .setTitle(title)
                .setSingleChoiceItems(currencies, selectedIndex, (dialog, which) -> {
                    String selectedCurrency = currencies[which];
                    String currencyCode = selectedCurrency.substring(0, 3);
                    String currencyName = selectedCurrency.substring(6);
                    onCurrencySelected(currencyCode, currencyName);
                    dialog.dismiss();
                })
                .setNegativeButton(cancelText, null)
                .show();
    }

    private void onCurrencySelected(String currencyCode, String currencyName) {
        // Save using BaseActivity method
        saveCurrency(currencyCode, currencyName);

        // Update UI
        updateCurrencyDisplay();

        // Show confirmation
        String message = "Currency changed to " + currencyCode;
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();

        // Save to Firestore if user is logged in
        if (currentUser != null) {
            saveCurrencyToFirestore(currencyCode, currencyName);
        }

        // Broadcast change to other activities
        broadcastCurrencyChange(currencyCode, currencyName);
    }

    private void saveCurrencyToFirestore(String currencyCode, String currencyName) {
        Map<String, Object> updates = new HashMap<>();
        updates.put("currency", currencyCode);
        updates.put("currencyFullName", currencyName);
        updates.put("currencyLastUpdated", System.currentTimeMillis());

        db.collection("users")
                .document(currentUser.getUid())
                .update(updates)
                .addOnSuccessListener(aVoid -> Log.i(TAG, "Currency saved to Firestore: " + currencyCode))
                .addOnFailureListener(e -> Log.e(TAG, "Failed to update currency: " + e.getMessage()));
    }

    public String getCurrentCurrencyCode() {
        return BaseActivity.getSavedCurrencyCode(this);
    }

    public String getCurrentCurrencyName() {
        return BaseActivity.getSavedCurrencyName(this);
    }

    // -----------------------------------------------
    // LANGUAGE
    // -----------------------------------------------
    private void showLanguageDialog() {
        String title = "Select Language";
        String cancelText = "Cancel";

        if (currentLanguageCode.equals("ta")) {
            title = "மொழியைத் தேர்ந்தெடுக்கவும்";
            cancelText = "ரத்து செய்";
        }

        String[] languages = {
                "English (en)",
                "Tamil (ta)",
                "Hindi (hi)",
                "Spanish (es)",
                "French (fr)",
                "Chinese (zh)",
                "German (de)",
                "Arabic (ar)",
                "Japanese (ja)",
                "Korean (ko)",
                "Portuguese (pt)",
                "Russian (ru)",
                "Italian (it)",
                "Turkish (tr)"
        };

        String currentLanguage = getCurrentLanguageName();
        int selectedIndex = 0;
        for (int i = 0; i < languages.length; i++) {
            if (languages[i].contains(currentLanguage)) {
                selectedIndex = i;
                break;
            }
        }

        new MaterialAlertDialogBuilder(this)
                .setTitle(title)
                .setSingleChoiceItems(languages, selectedIndex, (dialog, which) -> {
                    String selectedLanguage = languages[which];
                    String[] parts = selectedLanguage.split("\\(");
                    if (parts.length > 1) {
                        String languageName = parts[0].trim();
                        String localeCode = parts[1].replace(")", "").trim();
                        onLanguageSelected(languageName, localeCode);
                    }
                    dialog.dismiss();
                })
                .setNegativeButton(cancelText, null)
                .show();
    }

    private void onLanguageSelected(String languageName, String localeCode) {
        // Save using BaseActivity method
        saveLanguage(localeCode, languageName);

        // Update UI immediately
        languageValue.setText(languageName);

        // Show confirmation
        String message = "Language changed to " + languageName;
        if (localeCode.equals("ta")) {
            message = languageName + " மொழி மாற்றப்பட்டது";
        }
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();

        // Save to Firestore if user is logged in
        if (currentUser != null) {
            saveLanguageToFirestore(languageName, localeCode);
        }

        // Restart app to apply language everywhere
        showRestartDialog(languageName, localeCode);
    }

    private void saveLanguageToFirestore(String languageName, String localeCode) {
        Map<String, Object> updates = new HashMap<>();
        updates.put("language", languageName);
        updates.put("localeCode", localeCode);
        updates.put("languageUpdated", System.currentTimeMillis());

        db.collection("users")
                .document(currentUser.getUid())
                .update(updates)
                .addOnSuccessListener(aVoid -> Log.i(TAG, "Language saved to Firestore: " + languageName + " (" + localeCode + ")"))
                .addOnFailureListener(e -> Log.e(TAG, "Failed to update language: " + e.getMessage()));
    }

    private void showRestartDialog(String languageName, String localeCode) {
        String restartMessage = "App will restart to apply " + languageName + " language";
        String okButton = "OK";

        if (localeCode.equals("ta")) {
            restartMessage = languageName + " மொழியைப் பயன்படுத்த பயன்பாடு மீண்டும் துவங்கும்";
            okButton = "சரி";
        }

        new MaterialAlertDialogBuilder(this)
                .setTitle("Restart Required")
                .setMessage(restartMessage)
                .setPositiveButton(okButton, (dialog, which) -> restartAppCompletely())
                .setCancelable(false)
                .show();
    }

    // -----------------------------------------------
    // THEME
    // -----------------------------------------------
    private void showThemeDialog() {
        String title = "Select Theme";
        String cancelText = "Cancel";

        if (currentLanguageCode.equals("ta")) {
            title = "தீம் தேர்ந்தெடுக்கவும்";
            cancelText = "ரத்து செய்";
        }

        String currentTheme = prefs.getString(KEY_THEME, AppThemeUtils.THEME_LIGHT);
        int selectedIndex = 0;
        for (int i = 0; i < themes.length; i++) {
            if (themes[i].equals(currentTheme)) {
                selectedIndex = i;
                break;
            }
        }

        new MaterialAlertDialogBuilder(this)
                .setTitle(title)
                .setSingleChoiceItems(themes, selectedIndex, (dialog, which) -> {
                    String selectedTheme = themes[which];
                    if (!selectedTheme.equals(currentTheme)) {
                        onThemeSelected(selectedTheme);
                    }
                    dialog.dismiss();
                })
                .setNegativeButton(cancelText, null)
                .show();
    }

    private void onThemeSelected(String theme) {
        // Save using BaseActivity method
        saveTheme(theme);

        themeValue.setText(theme);

        String message = "Theme changed to " + theme;
        if (currentLanguageCode.equals("ta")) {
            message = "தீம் மாற்றப்பட்டது: " + theme;
        }
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();

        if (currentUser != null) {
            saveThemeToFirestore(theme);
        }

        // Restart activity to apply theme
        new Handler(Looper.getMainLooper()).postDelayed(this::recreate, 300);
    }

    private void saveThemeToFirestore(String theme) {
        Map<String, Object> updates = new HashMap<>();
        updates.put("theme", theme);
        updates.put("themeUpdated", System.currentTimeMillis());

        db.collection("users")
                .document(currentUser.getUid())
                .update(updates)
                .addOnSuccessListener(aVoid -> Log.i(TAG, "Theme saved to Firestore: " + theme))
                .addOnFailureListener(e -> Log.e(TAG, "Failed to update theme: " + e.getMessage()));
    }

    // -----------------------------------------------
    // TRANSLATION
    // -----------------------------------------------
    private void toggleTranslationSwitch() {
        translationSwitch.setChecked(!translationSwitch.isChecked());
    }

    private void onTranslationSwitchChanged(boolean isChecked) {
        prefs.edit().putBoolean(KEY_TRANSLATION_ENABLED, isChecked).apply();
        updateTranslationStatusText(isChecked);

        if (currentUser != null) {
            saveTranslationSettingToFirestore(isChecked);
        }

        String message = isChecked ? "Real-time translation enabled" : "Real-time translation disabled";
        if (currentLanguageCode.equals("ta")) {
            message = isChecked ? "உடனடி மொழிபெயர்ப்பு இயக்கப்பட்டது" : "உடனடி மொழிபெயர்ப்பு முடக்கப்பட்டது";
        }
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }

    private void showTranslationOptions() {
        String title = "Translation Options";
        String clearCache = "Clear Translation Cache";
        String cancel = "Cancel";

        if (currentLanguageCode.equals("ta")) {
            title = "மொழிபெயர்ப்பு விருப்பங்கள்";
            clearCache = "மொழிபெயர்ப்பு கேச் அழி";
            cancel = "ரத்து செய்";
        }

        new MaterialAlertDialogBuilder(this)
                .setTitle(title)
                .setItems(new String[]{clearCache}, (dialog, which) -> {
                    if (which == 0) {
                        clearTranslationCache();
                        Toast.makeText(this, "Translation cache cleared", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton(cancel, null)
                .show();
    }

    private void saveTranslationSettingToFirestore(boolean enabled) {
        Map<String, Object> updates = new HashMap<>();
        updates.put("translationEnabled", enabled);
        updates.put("translationLastUpdated", System.currentTimeMillis());

        db.collection("users")
                .document(currentUser.getUid())
                .update(updates)
                .addOnSuccessListener(aVoid -> Log.i(TAG, "Translation setting saved to Firestore"))
                .addOnFailureListener(e -> Log.e(TAG, "Failed to update translation setting: " + e.getMessage()));
    }

    // -----------------------------------------------
    // PRIVACY & SECURITY
    // -----------------------------------------------
    private void loadPrivacySecuritySettings() {
        boolean twoFactorEnabled = prefs.getBoolean(KEY_TWO_FACTOR, false);
        boolean twoFactorSetupCompleted = prefs.getBoolean(KEY_TWO_FACTOR_SETUP, false);
        boolean loginHistoryEnabled = prefs.getBoolean(KEY_LOGIN_HISTORY_ENABLED, true);

        twoFactorSwitch.setChecked(twoFactorEnabled);
        updateTwoFactorStatusText(twoFactorEnabled, twoFactorSetupCompleted);

        if (currentUser != null) {
            loadPrivacySecurityFromFirestore();
        }
    }

    private void loadPrivacySecurityFromFirestore() {
        db.collection("users")
                .document(currentUser.getUid())
                .get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (documentSnapshot.exists()) {
                        Boolean firestoreTwoFactor = documentSnapshot.getBoolean("twoFactorEnabled");
                        if (firestoreTwoFactor != null) {
                            if (firestoreTwoFactor != twoFactorSwitch.isChecked()) {
                                twoFactorSwitch.setChecked(firestoreTwoFactor);
                                prefs.edit().putBoolean(KEY_TWO_FACTOR, firestoreTwoFactor).apply();

                                Boolean setupCompleted = documentSnapshot.getBoolean("twoFactorSetupCompleted");
                                if (setupCompleted != null) {
                                    prefs.edit().putBoolean(KEY_TWO_FACTOR_SETUP, setupCompleted).apply();
                                    updateTwoFactorStatusText(firestoreTwoFactor, setupCompleted);
                                }
                            }
                        }

                        Map<String, Object> privacySettings = (Map<String, Object>) documentSnapshot.get("privacySettings");
                        if (privacySettings != null) {
                            savePrivacySettingsToPrefs(privacySettings);
                        }
                    }
                })
                .addOnFailureListener(e -> Log.e(TAG, "Failed to load privacy & security from Firestore: " + e.getMessage()));
    }

    private void updateTwoFactorStatusText(boolean enabled, boolean setupCompleted) {
        if (!enabled) {
            twoFactorStatusText.setText("Disabled - No extra security layer");
            if (currentLanguageCode.equals("ta")) {
                twoFactorStatusText.setText("முடக்கப்பட்டது - கூடுதல் பாதுகாப்பு அடுக்கு இல்லை");
            }
        } else if (enabled && !setupCompleted) {
            twoFactorStatusText.setText("Enabled - Setup not completed");
            if (currentLanguageCode.equals("ta")) {
                twoFactorStatusText.setText("இயக்கப்பட்டது - அமைப்பு முடிக்கப்படவில்லை");
            }
        } else if (enabled && setupCompleted) {
            String email = prefs.getString(KEY_TWO_FACTOR_EMAIL, "");
            String phone = prefs.getString(KEY_TWO_FACTOR_PHONE, "");

            if (!email.isEmpty()) {
                twoFactorStatusText.setText("Active via Email: " + maskEmail(email));
                if (currentLanguageCode.equals("ta")) {
                    twoFactorStatusText.setText("இயங்குகிறது - மின்னஞ்சல்: " + maskEmail(email));
                }
            } else if (!phone.isEmpty()) {
                twoFactorStatusText.setText("Active via SMS: " + maskPhone(phone));
                if (currentLanguageCode.equals("ta")) {
                    twoFactorStatusText.setText("இயங்குகிறது - SMS: " + maskPhone(phone));
                }
            } else {
                twoFactorStatusText.setText("Active - No method configured");
                if (currentLanguageCode.equals("ta")) {
                    twoFactorStatusText.setText("இயங்குகிறது - முறை அமைக்கப்படவில்லை");
                }
            }
        }
    }

    private String maskEmail(String email) {
        if (email == null || email.isEmpty()) return "";
        String[] parts = email.split("@");
        if (parts.length != 2) return email;
        String username = parts[0];
        String domain = parts[1];
        if (username.length() <= 2) return username + "@" + domain;
        String maskedUsername = username.charAt(0) + "***" + username.charAt(username.length() - 1);
        return maskedUsername + "@" + domain;
    }

    private String maskPhone(String phone) {
        if (phone == null || phone.isEmpty()) return "";
        if (phone.length() <= 4) return phone;
        return "***-***-" + phone.substring(phone.length() - 4);
    }

    private void onTwoFactorSwitchChanged(boolean isChecked) {
        prefs.edit().putBoolean(KEY_TWO_FACTOR, isChecked).apply();

        if (isChecked) {
            showTwoFactorSetupDialog();
        } else {
            String message = "Two-factor authentication disabled";
            if (currentLanguageCode.equals("ta")) {
                message = "இரண்டு காரணி அங்கீகாரம் முடக்கப்பட்டது";
            }
            Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
            prefs.edit().putBoolean(KEY_TWO_FACTOR_SETUP, false).apply();
            updateTwoFactorStatusText(false, false);

            if (currentUser != null) {
                saveTwoFactorToFirestore(false, false);
            }
        }
    }

    // 🔁 FIXED METHOD – uses index instead of string comparison
    private void showTwoFactorOptions() {
        String title = "Two-Factor Authentication";
        String method1 = "Set up via Email";
        String method2 = "Set up via SMS";
        String viewStatus = "View Current Status";
        String disable = "Disable 2FA";
        String cancel = "Cancel";

        if (currentLanguageCode.equals("ta")) {
            title = "இரண்டு காரணி அங்கீகாரம்";
            method1 = "மின்னஞ்சல் மூலம் அமைக்கவும்";
            method2 = "SMS மூலம் அமைக்கவும்";
            viewStatus = "தற்போதைய நிலையைக் காண்க";
            disable = "2FA முடக்கு";
            cancel = "ரத்து செய்";
        }

        boolean isEnabled = twoFactorSwitch.isChecked();
        List<String> options = new ArrayList<>();
        if (!isEnabled) {
            options.add(method1);
            options.add(method2);
        } else {
            options.add(viewStatus);
            options.add(method1);
            options.add(method2);
            options.add(disable);
        }

        new MaterialAlertDialogBuilder(this)
                .setTitle(title)
                .setItems(options.toArray(new String[0]), (dialog, which) -> {
                    // Use index instead of comparing string values
                    if (!isEnabled) {
                        if (which == 0) {
                            setupTwoFactorViaEmail();
                        } else if (which == 1) {
                            setupTwoFactorViaSMS();
                        }
                    } else {
                        switch (which) {
                            case 0:
                                showTwoFactorStatusDialog();
                                break;
                            case 1:
                                setupTwoFactorViaEmail();
                                break;
                            case 2:
                                setupTwoFactorViaSMS();
                                break;
                            case 3:
                                disableTwoFactorAuthentication();
                                break;
                        }
                    }
                })
                .setNegativeButton(cancel, null)
                .show();
    }

    private void showTwoFactorSetupDialog() {
        String title = "Enable Two-Factor Authentication";
        String message = "Two-factor authentication adds an extra layer of security to your account. Choose a setup method:";
        String emailBtn = "Set up via Email";
        String smsBtn = "Set up via SMS";
        String laterBtn = "Setup Later";

        if (currentLanguageCode.equals("ta")) {
            title = "இரண்டு காரணி அங்கீகாரத்தை இயக்கு";
            message = "இரண்டு காரணி அங்கீகாரம் உங்கள் கணக்குக்கு கூடுதல் பாதுகாப்பு அடுக்கைச் சேர்க்கிறது. அமைப்பு முறையைத் தேர்ந்தெடுக்கவும்:";
            emailBtn = "மின்னஞ்சல் மூலம் அமைக்கவும்";
            smsBtn = "SMS மூலம் அமைக்கவும்";
            laterBtn = "பின்னர் அமைக்கவும்";
        }

        new MaterialAlertDialogBuilder(this)
                .setTitle(title)
                .setMessage(message)
                .setPositiveButton(emailBtn, (dialog, which) -> setupTwoFactorViaEmail())
                .setNeutralButton(smsBtn, (dialog, which) -> setupTwoFactorViaSMS())
                .setNegativeButton(laterBtn, (dialog, which) -> {
                    twoFactorSwitch.setChecked(true);
                    prefs.edit().putBoolean(KEY_TWO_FACTOR, true).apply();
                    prefs.edit().putBoolean(KEY_TWO_FACTOR_SETUP, false).apply();
                    updateTwoFactorStatusText(true, false);
                    String msg = "Two-factor enabled but setup pending";
                    if (currentLanguageCode.equals("ta")) {
                        msg = "இரண்டு காரணி இயக்கப்பட்டது, ஆனால் அமைப்பு நிலுவையில் உள்ளது";
                    }
                    Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
                })
                .show();
    }

    private void setupTwoFactorViaEmail() {
        String currentEmail = currentUser != null ? currentUser.getEmail() : "";
        String title = "Set up 2FA via Email";
        String message = "We will send verification codes to your email for login. Current email: " + currentEmail;
        String confirmBtn = "Confirm and Enable";
        String changeEmail = "Change Email First";
        String cancel = "Cancel";

        if (currentLanguageCode.equals("ta")) {
            title = "மின்னஞ்சல் மூலம் 2FA அமைக்கவும்";
            message = "உள்நுழைவிற்கான சரிபார்ப்பு குறியீடுகளை உங்கள் மின்னஞ்சலுக்கு அனுப்புவோம். தற்போதைய மின்னஞ்சல்: " + currentEmail;
            confirmBtn = "உறுதிப்படுத்தி இயக்கு";
            changeEmail = "முதலில் மின்னஞ்சலை மாற்றவும்";
            cancel = "ரத்து செய்";
        }

        new MaterialAlertDialogBuilder(this)
                .setTitle(title)
                .setMessage(message)
                .setPositiveButton(confirmBtn, (dialog, which) -> {
                    if (currentEmail != null && !currentEmail.isEmpty()) {
                        prefs.edit().putString(KEY_TWO_FACTOR_EMAIL, currentEmail).apply();
                        prefs.edit().putBoolean(KEY_TWO_FACTOR_SETUP, true).apply();
                        prefs.edit().putBoolean(KEY_TWO_FACTOR, true).apply();

                        twoFactorSwitch.setChecked(true);
                        updateTwoFactorStatusText(true, true);

                        if (currentUser != null) {
                            saveTwoFactorToFirestore(true, true);
                        }

                        String msg = "Two-factor authentication enabled via email";
                        if (currentLanguageCode.equals("ta")) {
                            msg = "மின்னஞ்சல் மூலம் இரண்டு காரணி அங்கீகாரம் இயக்கப்பட்டது";
                        }
                        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
                        sendTestVerificationCode(currentEmail);
                    } else {
                        Toast.makeText(this, "No email found. Please update your email first.", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNeutralButton(changeEmail, (dialog, which) -> showChangeEmailDialog())
                .setNegativeButton(cancel, null)
                .show();
    }

    private void setupTwoFactorViaSMS() {
        String title = "Set up 2FA via SMS";
        String message = "Enter your phone number to receive verification codes via SMS:";
        String hint = "Phone number (with country code)";
        String confirmBtn = "Send Verification Code";
        String cancel = "Cancel";

        if (currentLanguageCode.equals("ta")) {
            title = "SMS மூலம் 2FA அமைக்கவும்";
            message = "SMS மூலம் சரிபார்ப்பு குறியீடுகளைப் பெற உங்கள் தொலைபேசி எண்ணை உள்ளிடவும்:";
            hint = "தொலைபேசி எண் (நாட்டுக் குறியீடுடன்)";
            confirmBtn = "சரிபார்ப்பு குறியீட்டை அனுப்பவும்";
            cancel = "ரத்து செய்";
        }

        EditText input = new EditText(this);
        input.setInputType(android.text.InputType.TYPE_CLASS_PHONE);
        input.setHint(hint);
        String savedPhone = prefs.getString(KEY_TWO_FACTOR_PHONE, "");
        if (!savedPhone.isEmpty()) {
            input.setText(savedPhone);
        }

        new MaterialAlertDialogBuilder(this)
                .setTitle(title)
                .setMessage(message)
                .setView(input)
                .setPositiveButton(confirmBtn, (dialog, which) -> {
                    String phoneNumber = input.getText().toString().trim();
                    if (phoneNumber.isEmpty()) {
                        Toast.makeText(this, "Please enter a phone number", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    prefs.edit().putString(KEY_TWO_FACTOR_PHONE, phoneNumber).apply();
                    prefs.edit().putBoolean(KEY_TWO_FACTOR_SETUP, true).apply();
                    prefs.edit().putBoolean(KEY_TWO_FACTOR, true).apply();

                    twoFactorSwitch.setChecked(true);
                    updateTwoFactorStatusText(true, true);

                    if (currentUser != null) {
                        saveTwoFactorToFirestore(true, true);
                    }

                    String msg = "Two-factor authentication enabled via SMS";
                    if (currentLanguageCode.equals("ta")) {
                        msg = "SMS மூலம் இரண்டு காரணி அங்கீகாரம் இயக்கப்பட்டது";
                    }
                    Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
                    sendTestSMSCode(phoneNumber);
                })
                .setNegativeButton(cancel, null)
                .show();
    }

    private void showTwoFactorStatusDialog() {
        boolean isEnabled = prefs.getBoolean(KEY_TWO_FACTOR, false);
        boolean setupCompleted = prefs.getBoolean(KEY_TWO_FACTOR_SETUP, false);
        String email = prefs.getString(KEY_TWO_FACTOR_EMAIL, "");
        String phone = prefs.getString(KEY_TWO_FACTOR_PHONE, "");

        String title = "Two-Factor Authentication Status";
        StringBuilder message = new StringBuilder();

        if (currentLanguageCode.equals("ta")) {
            title = "இரண்டு காரணி அங்கீகார நிலை";
            message.append("நிலை: ");
        } else {
            message.append("Status: ");
        }

        if (!isEnabled) {
            message.append(currentLanguageCode.equals("ta") ? "முடக்கப்பட்டது" : "Disabled");
        } else if (isEnabled && !setupCompleted) {
            message.append(currentLanguageCode.equals("ta") ? "இயக்கப்பட்டது (அமைப்பு நிலுவையில்)" : "Enabled (Setup Pending)");
        } else {
            message.append(currentLanguageCode.equals("ta") ? "இயங்குகிறது" : "Active");
            message.append("\n\n");
            if (!email.isEmpty()) {
                message.append(currentLanguageCode.equals("ta") ? "மின்னஞ்சல் மூலம்: " : "Via Email: ");
                message.append(maskEmail(email));
            } else if (!phone.isEmpty()) {
                message.append(currentLanguageCode.equals("ta") ? "SMS மூலம்: " : "Via SMS: ");
                message.append(maskPhone(phone));
            } else {
                message.append(currentLanguageCode.equals("ta") ? "முறை அமைக்கப்படவில்லை" : "No method configured");
            }
        }

        String okBtn = "OK";
        String disableBtn = "Disable";
        String changeMethod = "Change Method";

        if (currentLanguageCode.equals("ta")) {
            okBtn = "சரி";
            disableBtn = "முடக்கு";
            changeMethod = "முறையை மாற்றவும்";
        }

        androidx.appcompat.app.AlertDialog.Builder builder = new androidx.appcompat.app.AlertDialog.Builder(this);
        builder.setTitle(title);
        builder.setMessage(message.toString());

        if (isEnabled && setupCompleted) {
            builder.setNeutralButton(changeMethod, (dialog, which) -> showChangeTwoFactorMethodDialog());
            builder.setNegativeButton(disableBtn, (dialog, which) -> disableTwoFactorAuthentication());
        }

        builder.setPositiveButton(okBtn, null);
        builder.show();
    }

    private void showChangeTwoFactorMethodDialog() {
        String title = "Change 2FA Method";
        String message = "Select new method for two-factor authentication:";
        String emailBtn = "Switch to Email";
        String smsBtn = "Switch to SMS";
        String cancel = "Cancel";

        if (currentLanguageCode.equals("ta")) {
            title = "2FA முறையை மாற்றவும்";
            message = "இரண்டு காரணி அங்கீகாரத்திற்கான புதிய முறையைத் தேர்ந்தெடுக்கவும்:";
            emailBtn = "மின்னஞ்சலுக்கு மாற்று";
            smsBtn = "SMS க்கு மாற்று";
            cancel = "ரத்து செய்";
        }

        new MaterialAlertDialogBuilder(this)
                .setTitle(title)
                .setMessage(message)
                .setPositiveButton(emailBtn, (dialog, which) -> setupTwoFactorViaEmail())
                .setNegativeButton(smsBtn, (dialog, which) -> setupTwoFactorViaSMS())
                .setNeutralButton(cancel, null)
                .show();
    }

    private void disableTwoFactorAuthentication() {
        String title = "Disable Two-Factor Authentication";
        String message = "Are you sure you want to disable two-factor authentication? This will make your account less secure.";
        String disableBtn = "Disable";
        String cancel = "Cancel";

        if (currentLanguageCode.equals("ta")) {
            title = "இரண்டு காரணி அங்கீகாரத்தை முடக்கு";
            message = "இரண்டு காரணி அங்கீகாரத்தை முடக்க விரும்புகிறீர்களா? இது உங்கள் கணக்கின் பாதுகாப்பைக் குறைக்கும்.";
            disableBtn = "முடக்கு";
            cancel = "ரத்து செய்";
        }

        new MaterialAlertDialogBuilder(this)
                .setTitle(title)
                .setMessage(message)
                .setPositiveButton(disableBtn, (dialog, which) -> {
                    prefs.edit().putBoolean(KEY_TWO_FACTOR, false).apply();
                    prefs.edit().putBoolean(KEY_TWO_FACTOR_SETUP, false).apply();
                    prefs.edit().remove(KEY_TWO_FACTOR_EMAIL).apply();
                    prefs.edit().remove(KEY_TWO_FACTOR_PHONE).apply();

                    twoFactorSwitch.setChecked(false);
                    updateTwoFactorStatusText(false, false);

                    if (currentUser != null) {
                        saveTwoFactorToFirestore(false, false);
                    }

                    String msg = "Two-factor authentication disabled";
                    if (currentLanguageCode.equals("ta")) {
                        msg = "இரண்டு காரணி அங்கீகாரம் முடக்கப்பட்டது";
                    }
                    Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton(cancel, null)
                .show();
    }

    private void saveTwoFactorToFirestore(boolean enabled, boolean setupCompleted) {
        Map<String, Object> updates = new HashMap<>();
        updates.put("twoFactorEnabled", enabled);
        updates.put("twoFactorSetupCompleted", setupCompleted);

        if (enabled && setupCompleted) {
            String email = prefs.getString(KEY_TWO_FACTOR_EMAIL, "");
            String phone = prefs.getString(KEY_TWO_FACTOR_PHONE, "");
            if (!email.isEmpty()) {
                updates.put("twoFactorMethod", "email");
                updates.put("twoFactorEmail", email);
            } else if (!phone.isEmpty()) {
                updates.put("twoFactorMethod", "sms");
                updates.put("twoFactorPhone", phone);
            }
        }
        updates.put("twoFactorLastUpdated", System.currentTimeMillis());

        db.collection("users")
                .document(currentUser.getUid())
                .update(updates)
                .addOnSuccessListener(aVoid -> Log.i(TAG, "Two-factor settings saved to Firestore"))
                .addOnFailureListener(e -> Log.e(TAG, "Failed to update two-factor settings: " + e.getMessage()));
    }

    private void showChangeEmailDialog() {
        String title = "Update Email for 2FA";
        String message = "Enter new email address for two-factor authentication:";
        String hint = "New email address";
        String updateBtn = "Update Email";
        String cancel = "Cancel";

        if (currentLanguageCode.equals("ta")) {
            title = "2FA க்கான மின்னஞ்சலைப் புதுப்பிக்கவும்";
            message = "இரண்டு காரணி அங்கீகாரத்திற்கான புதிய மின்னஞ்சல் முகவரியை உள்ளிடவும்:";
            hint = "புதிய மின்னஞ்சல் முகவரி";
            updateBtn = "மின்னஞ்சலைப் புதுப்பிக்கவும்";
            cancel = "ரத்து செய்";
        }

        EditText input = new EditText(this);
        input.setInputType(android.text.InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        input.setHint(hint);
        String currentEmail = prefs.getString(KEY_TWO_FACTOR_EMAIL, "");
        if (!currentEmail.isEmpty()) {
            input.setText(currentEmail);
        }

        new MaterialAlertDialogBuilder(this)
                .setTitle(title)
                .setMessage(message)
                .setView(input)
                .setPositiveButton(updateBtn, (dialog, which) -> {
                    String newEmail = input.getText().toString().trim();
                    if (newEmail.isEmpty() || !android.util.Patterns.EMAIL_ADDRESS.matcher(newEmail).matches()) {
                        Toast.makeText(this, "Please enter a valid email address", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    prefs.edit().putString(KEY_TWO_FACTOR_EMAIL, newEmail).apply();
                    String msg = "Email updated for two-factor authentication";
                    if (currentLanguageCode.equals("ta")) {
                        msg = "இரண்டு காரணி அங்கீகாரத்திற்கான மின்னஞ்சல் புதுப்பிக்கப்பட்டது";
                    }
                    Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
                    updateTwoFactorStatusText(true, true);
                    sendTestVerificationCode(newEmail);
                })
                .setNegativeButton(cancel, null)
                .show();
    }

    private void sendTestVerificationCode(String email) {
        Log.d(TAG, "Simulated: Verification code sent to " + email);
        String title = "Test Verification Code";
        String message = "A test verification code has been sent to:\n" + email + "\n\nTest Code: 123456";
        String okBtn = "OK";

        if (currentLanguageCode.equals("ta")) {
            title = "சோதனை சரிபார்ப்பு குறியீடு";
            message = "சோதனை சரிபார்ப்பு குறியீடு அனுப்பப்பட்டது:\n" + email + "\n\nசோதனை குறியீடு: 123456";
            okBtn = "சரி";
        }

        new MaterialAlertDialogBuilder(this)
                .setTitle(title)
                .setMessage(message)
                .setPositiveButton(okBtn, null)
                .show();
    }

    private void sendTestSMSCode(String phone) {
        Log.d(TAG, "Simulated: SMS code sent to " + phone);
        String title = "Test SMS Code";
        String message = "A test verification code has been sent to:\n" + phone + "\n\nTest Code: 654321";
        String okBtn = "OK";

        if (currentLanguageCode.equals("ta")) {
            title = "சோதனை SMS குறியீடு";
            message = "சோதனை சரிபார்ப்பு குறியீடு அனுப்பப்பட்டது:\n" + phone + "\n\nசோதனை குறியீடு: 654321";
            okBtn = "சரி";
        }

        new MaterialAlertDialogBuilder(this)
                .setTitle(title)
                .setMessage(message)
                .setPositiveButton(okBtn, null)
                .show();
    }

    private void navigateToPrivacySettings() {
        startActivity(new Intent(this, PrivacySettingsActivity.class));
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
    }

    private void savePrivacySettingsToPrefs(Map<String, Object> privacySettings) {
        SharedPreferences.Editor editor = prefs.edit();
        for (Map.Entry<String, Object> entry : privacySettings.entrySet()) {
            if (entry.getValue() instanceof Boolean) {
                editor.putBoolean("privacy_" + entry.getKey(), (Boolean) entry.getValue());
            } else if (entry.getValue() instanceof String) {
                editor.putString("privacy_" + entry.getKey(), (String) entry.getValue());
            } else if (entry.getValue() instanceof Long) {
                editor.putLong("privacy_" + entry.getKey(), (Long) entry.getValue());
            } else if (entry.getValue() instanceof Integer) {
                editor.putInt("privacy_" + entry.getKey(), (Integer) entry.getValue());
            }
        }
        editor.apply();
    }

    private void navigateToLoginActivity() {
        startActivity(new Intent(this, LoginHistoryActivity.class));
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
    }

    // -----------------------------------------------
    // DATA MANAGEMENT
    // -----------------------------------------------
    private void showExportOptionsDialog() {
        String title = "Export Data";
        String option1 = "Save to Downloads";
        String option2 = "Share Directly (No Permission)";
        String option3 = "Simple Test Export";
        String cancel = "Cancel";

        if (currentLanguageCode.equals("ta")) {
            title = "தரவு ஏற்றுமதி";
            option1 = "பதிவிறக்கங்களுக்கு சேமிக்கவும்";
            option2 = "நேரடியாக பகிரவும் (அனுமதி தேவையில்லை)";
            option3 = "எளிய சோதனை ஏற்றுமதி";
            cancel = "ரத்து செய்";
        }

        new MaterialAlertDialogBuilder(this)
                .setTitle(title)
                .setItems(new String[]{option1, option2, option3}, (dialog, which) -> {
                    switch (which) {
                        case 0: exportData(); break;
                        case 1: exportAndShareDirectly(); break;
                        case 2: exportSimpleData(); break;
                    }
                })
                .setNegativeButton(cancel, null)
                .show();
    }

    private void exportData() {
        String title = "Export Account Data";
        String message;
        String exportBtn = "Export";
        String cancelBtn = "Cancel";

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            message = "Export your data to Downloads/FamilyWallet folder.\n\n" +
                    "On Android 11+, no storage permission is needed!";
        } else {
            message = "Export your data to Downloads/FamilyWallet folder.\n\n" +
                    "This requires storage permission.";
        }

        if (currentLanguageCode.equals("ta")) {
            title = "கணக்கு தரவு ஏற்றுமதி";
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                message = "உங்கள் தரவை பதிவிறக்கங்கள்/FamilyWallet கோப்புறைக்கு ஏற்றுமதி செய்யவும்.\n\n" +
                        "Android 11+ இல், சேமிப்பக அனுமதி தேவையில்லை!";
            } else {
                message = "உங்கள் தரவை பதிவிறக்கங்கள்/FamilyWallet கோப்புறைக்கு ஏற்றுமதி செய்யவும்.\n\n" +
                        "இதற்கு சேமிப்பக அனுமதி தேவை.";
            }
            exportBtn = "ஏற்றுமதி";
            cancelBtn = "ரத்து செய்";
        }

        new MaterialAlertDialogBuilder(this)
                .setTitle(title)
                .setMessage(message)
                .setPositiveButton(exportBtn, (dialog, which) -> startExportProcess())
                .setNegativeButton(cancelBtn, null)
                .show();
    }

    private void startExportProcess() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.WRITE_EXTERNAL_STORAGE)
                    == PackageManager.PERMISSION_GRANTED) {
                performDataExport();
            } else {
                ActivityCompat.requestPermissions(this,
                        new String[]{Manifest.permission.WRITE_EXTERNAL_STORAGE},
                        PERMISSION_REQUEST_WRITE_EXTERNAL_STORAGE);
            }
        } else {
            performDataExport();
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == PERMISSION_REQUEST_WRITE_EXTERNAL_STORAGE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                performDataExport();
            } else {
                showPermissionDeniedDialog();
            }
        }
    }

    private void showPermissionDeniedDialog() {
        String title = "Permission Required";
        String message = "Storage permission is required to export data on your Android version.\n\n" +
                "You can still export by:\n" +
                "1. Granting permission in Settings\n" +
                "2. Using 'Share' option instead\n" +
                "3. Updating to Android 11+";
        String settingsBtn = "Open Settings";
        String shareBtn = "Share Instead";
        String cancelBtn = "Cancel";

        if (currentLanguageCode.equals("ta")) {
            title = "அனுமதி தேவை";
            message = "உங்கள் Android பதிப்பில் தரவை ஏற்றுமதி செய்ய சேமிப்பக அனுமதி தேவை.\n\n" +
                    "நீங்கள் இன்னும் ஏற்றுமதி செய்யலாம்:\n" +
                    "1. அமைப்புகளில் அனுமதி வழங்குவதன் மூலம்\n" +
                    "2. 'பகிர்' விருப்பத்தைப் பயன்படுத்தி\n" +
                    "3. Android 11+ க்கு மேம்படுத்துவதன் மூலம்";
            settingsBtn = "அமைப்புகளைத் திறக்கவும்";
            shareBtn = "பதிலாக பகிரவும்";
            cancelBtn = "ரத்து செய்";
        }

        new MaterialAlertDialogBuilder(this)
                .setTitle(title)
                .setMessage(message)
                .setPositiveButton(settingsBtn, (dialog, which) -> {
                    Intent intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
                    Uri uri = Uri.fromParts("package", getPackageName(), null);
                    intent.setData(uri);
                    startActivity(intent);
                })
                .setNeutralButton(shareBtn, (dialog, which) -> exportAndShareDirectly())
                .setNegativeButton(cancelBtn, null)
                .show();
    }

    private void exportAndShareDirectly() {
        showProgressDialog("Preparing data for sharing...");

        new Thread(() -> {
            try {
                JSONObject exportData = prepareExportDataForSharing();
                String jsonString = exportData.toString(2);

                File cacheDir = getCacheDir();
                File tempFile = new File(cacheDir, "family_wallet_export_" + System.currentTimeMillis() + ".json");

                FileWriter writer = new FileWriter(tempFile);
                writer.write(jsonString);
                writer.close();

                runOnUiThread(() -> shareTempFile(tempFile));

                new Handler(Looper.getMainLooper()).postDelayed(() -> {
                    if (tempFile.exists()) tempFile.delete();
                }, 300000);

            } catch (Exception e) {
                runOnUiThread(() -> Toast.makeText(this, "Export failed: " + e.getMessage(), Toast.LENGTH_SHORT).show());
                Log.e(TAG, "Direct export error: ", e);
            }
        }).start();
    }

    private JSONObject prepareExportDataForSharing() throws Exception {
        JSONObject exportData = new JSONObject();
        exportData.put("exportTime", new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(new Date()));
        exportData.put("appName", "Family Wallet");
        exportData.put("userEmail", currentUser != null ? currentUser.getEmail() : "Not logged in");

        JSONObject settings = new JSONObject();
        settings.put("language", getCurrentLanguageName());
        settings.put("currency", getCurrentCurrencyCode());
        settings.put("theme", prefs.getString(KEY_THEME, "Light"));
        exportData.put("settings", settings);

        if (currentUser != null) {
            JSONObject userInfo = new JSONObject();
            userInfo.put("userId", currentUser.getUid());
            userInfo.put("email", currentUser.getEmail());
            userInfo.put("displayName", currentUser.getDisplayName());
            exportData.put("userInfo", userInfo);
        }
        return exportData;
    }

    private void shareTempFile(File tempFile) {
        try {
            Uri contentUri = FileProvider.getUriForFile(this, getPackageName() + ".provider", tempFile);
            Intent shareIntent = new Intent(Intent.ACTION_SEND);
            shareIntent.setType("application/json");
            shareIntent.putExtra(Intent.EXTRA_STREAM, contentUri);
            shareIntent.putExtra(Intent.EXTRA_SUBJECT, "Family Wallet Export");
            shareIntent.putExtra(Intent.EXTRA_TEXT, "My Family Wallet data export");
            shareIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);

            List<ResolveInfo> resInfoList = getPackageManager().queryIntentActivities(shareIntent, PackageManager.MATCH_DEFAULT_ONLY);
            for (ResolveInfo resolveInfo : resInfoList) {
                grantUriPermission(resolveInfo.activityInfo.packageName, contentUri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
            }

            startActivity(Intent.createChooser(shareIntent, "Share Export Data"));
        } catch (Exception e) {
            Toast.makeText(this, "Failed to share: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            Log.e(TAG, "Share error: ", e);
        }
    }

    private void exportSimpleData() {
        try {
            JSONObject simpleData = new JSONObject();
            simpleData.put("exportTime", new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(new Date()));
            simpleData.put("appName", "Family Wallet");
            simpleData.put("userEmail", currentUser != null ? currentUser.getEmail() : "Not logged in");

            JSONObject settings = new JSONObject();
            settings.put("language", getCurrentLanguageName());
            settings.put("currency", getCurrentCurrencyCode());
            settings.put("theme", prefs.getString(KEY_THEME, "Light"));
            simpleData.put("settings", settings);

            saveExportToFile(simpleData);
        } catch (Exception e) {
            Log.e(TAG, "Simple export failed: " + e.getMessage());
            runOnUiThread(() -> Toast.makeText(this, "Export failed: " + e.getMessage(), Toast.LENGTH_SHORT).show());
        }
    }

    private void performDataExport() {
        showProgressDialog("Preparing data for export...");
        collectAndExportUserData();
    }

    private void showProgressDialog(String message) {
        String title = "Exporting Data";
        String progressMsg = message;
        if (currentLanguageCode.equals("ta")) {
            title = "தரவு ஏற்றுமதி செய்கிறது";
            progressMsg = "தரவை ஏற்றுமதிக்குத் தயார்ப்படுத்துகிறது...";
        }

        androidx.appcompat.app.AlertDialog progressDialog = new androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle(title)
                .setMessage(progressMsg)
                .setCancelable(false)
                .create();
        progressDialog.show();

        new Handler(Looper.getMainLooper()).postDelayed(progressDialog::dismiss, 2000);
    }

    private void collectAndExportUserData() {
        if (currentUser == null) {
            Toast.makeText(this, "User not logged in", Toast.LENGTH_SHORT).show();
            return;
        }

        try {
            JSONObject exportData = new JSONObject();

            // User info
            JSONObject userInfo = new JSONObject();
            userInfo.put("userId", currentUser.getUid());
            userInfo.put("email", currentUser.getEmail());
            userInfo.put("displayName", currentUser.getDisplayName());
            userInfo.put("phoneNumber", currentUser.getPhoneNumber());
            userInfo.put("isEmailVerified", currentUser.isEmailVerified());
            if (currentUser.getMetadata() != null) {
                userInfo.put("creationTimestamp", currentUser.getMetadata().getCreationTimestamp());
                userInfo.put("lastSignInTimestamp", currentUser.getMetadata().getLastSignInTimestamp());
            }

            // App settings
            JSONObject appSettings = new JSONObject();
            appSettings.put("language", prefs.getString(KEY_LANGUAGE, "English"));
            appSettings.put("theme", prefs.getString(KEY_THEME, AppThemeUtils.THEME_LIGHT));
            appSettings.put("currency", prefs.getString(KEY_CURRENCY, "LKR"));
            appSettings.put("translationEnabled", prefs.getBoolean(KEY_TRANSLATION_ENABLED, true));
            appSettings.put("twoFactorEnabled", prefs.getBoolean(KEY_TWO_FACTOR, false));
            appSettings.put("twoFactorSetupCompleted", prefs.getBoolean(KEY_TWO_FACTOR_SETUP, false));
            appSettings.put("loginHistoryEnabled", prefs.getBoolean(KEY_LOGIN_HISTORY_ENABLED, true));

            JSONObject privacySettings = new JSONObject();
            String email = prefs.getString(KEY_TWO_FACTOR_EMAIL, "");
            String phone = prefs.getString(KEY_TWO_FACTOR_PHONE, "");
            if (!email.isEmpty()) privacySettings.put("twoFactorEmail", maskEmail(email));
            if (!phone.isEmpty()) privacySettings.put("twoFactorPhone", maskPhone(phone));

            JSONObject translationCacheJson = new JSONObject();
            if (translationCache != null && !translationCache.isEmpty()) {
                for (Map.Entry<String, String> entry : translationCache.entrySet()) {
                    translationCacheJson.put(entry.getKey(), entry.getValue());
                }
            }

            exportData.put("exportTimestamp", System.currentTimeMillis());
            exportData.put("exportFormatVersion", "1.0");
            exportData.put("appName", "Family Wallet");
            exportData.put("appVersion", "1.0.0");
            exportData.put("userInfo", userInfo);
            exportData.put("appSettings", appSettings);
            exportData.put("privacySettings", privacySettings);
            exportData.put("translationCache", translationCacheJson);

            fetchFirestoreData(exportData);
        } catch (Exception e) {
            Log.e(TAG, "Error creating export data: " + e.getMessage());
            Toast.makeText(this, "Error preparing data: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private void fetchFirestoreData(JSONObject exportData) {
        if (currentUser == null) return;

        db.collection("users")
                .document(currentUser.getUid())
                .get()
                .addOnSuccessListener(documentSnapshot -> {
                    try {
                        if (documentSnapshot.exists()) {
                            JSONObject firestoreData = new JSONObject();
                            Map<String, Object> userData = documentSnapshot.getData();
                            if (userData != null) {
                                for (Map.Entry<String, Object> entry : userData.entrySet()) {
                                    if (!entry.getKey().contains("password") && !entry.getKey().contains("token") && !entry.getKey().contains("secret")) {
                                        if (entry.getValue() instanceof Map) {
                                            firestoreData.put(entry.getKey(), new JSONObject((Map) entry.getValue()));
                                        } else if (entry.getValue() instanceof List) {
                                            firestoreData.put(entry.getKey(), new JSONArray((List) entry.getValue()));
                                        } else {
                                            firestoreData.put(entry.getKey(), entry.getValue());
                                        }
                                    }
                                }
                            }
                            exportData.put("firestoreUserData", firestoreData);
                            fetchUserCollections(exportData);
                        } else {
                            saveExportToFile(exportData);
                        }
                    } catch (Exception e) {
                        Log.e(TAG, "Error processing Firestore data: " + e.getMessage());
                        saveExportToFile(exportData);
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error fetching Firestore data: " + e.getMessage());
                    saveExportToFile(exportData);
                });
    }

    private void fetchUserCollections(JSONObject exportData) {
        db.collection("users")
                .document(currentUser.getUid())
                .collection("transactions")
                .get()
                .addOnSuccessListener(querySnapshot -> {
                    try {
                        JSONArray transactionsArray = new JSONArray();
                        for (com.google.firebase.firestore.DocumentSnapshot doc : querySnapshot.getDocuments()) {
                            JSONObject transaction = new JSONObject();
                            Map<String, Object> data = doc.getData();
                            if (data != null) {
                                for (Map.Entry<String, Object> entry : data.entrySet()) {
                                    transaction.put(entry.getKey(), entry.getValue());
                                }
                                transaction.put("documentId", doc.getId());
                                transactionsArray.put(transaction);
                            }
                        }
                        exportData.put("transactions", transactionsArray);
                        fetchCategories(exportData);
                    } catch (Exception e) {
                        Log.e(TAG, "Error processing transactions: " + e.getMessage());
                        fetchCategories(exportData);
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error fetching transactions: " + e.getMessage());
                    fetchCategories(exportData);
                });
    }

    private void fetchCategories(JSONObject exportData) {
        db.collection("users")
                .document(currentUser.getUid())
                .collection("categories")
                .get()
                .addOnSuccessListener(querySnapshot -> {
                    try {
                        JSONArray categoriesArray = new JSONArray();
                        for (com.google.firebase.firestore.DocumentSnapshot doc : querySnapshot.getDocuments()) {
                            JSONObject category = new JSONObject();
                            Map<String, Object> data = doc.getData();
                            if (data != null) {
                                for (Map.Entry<String, Object> entry : data.entrySet()) {
                                    category.put(entry.getKey(), entry.getValue());
                                }
                                category.put("documentId", doc.getId());
                                categoriesArray.put(category);
                            }
                        }
                        exportData.put("categories", categoriesArray);
                        fetchLoginHistory(exportData);
                    } catch (Exception e) {
                        Log.e(TAG, "Error processing categories: " + e.getMessage());
                        fetchLoginHistory(exportData);
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error fetching categories: " + e.getMessage());
                    fetchLoginHistory(exportData);
                });
    }

    private void fetchLoginHistory(JSONObject exportData) {
        db.collection("users")
                .document(currentUser.getUid())
                .collection("login_history")
                .get()
                .addOnSuccessListener(querySnapshot -> {
                    try {
                        JSONArray loginHistoryArray = new JSONArray();
                        for (com.google.firebase.firestore.DocumentSnapshot doc : querySnapshot.getDocuments()) {
                            JSONObject login = new JSONObject();
                            Map<String, Object> data = doc.getData();
                            if (data != null) {
                                for (Map.Entry<String, Object> entry : data.entrySet()) {
                                    login.put(entry.getKey(), entry.getValue());
                                }
                                login.put("documentId", doc.getId());
                                loginHistoryArray.put(login);
                            }
                        }
                        exportData.put("loginHistory", loginHistoryArray);
                        saveExportToFile(exportData);
                    } catch (Exception e) {
                        Log.e(TAG, "Error processing login history: " + e.getMessage());
                        saveExportToFile(exportData);
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error fetching login history: " + e.getMessage());
                    saveExportToFile(exportData);
                });
    }

    private void saveExportToFile(JSONObject exportData) {
        try {
            String formattedJson = new GsonBuilder().setPrettyPrinting().create()
                    .toJson(new JsonParser().parse(exportData.toString()));

            SimpleDateFormat sdf = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault());
            String timestamp = sdf.format(new Date());
            String filename = "family_wallet_export_" + timestamp + ".json";

            Uri fileUri = null;
            boolean isSaved = false;

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                ContentValues values = new ContentValues();
                values.put(MediaStore.Downloads.DISPLAY_NAME, filename);
                values.put(MediaStore.Downloads.MIME_TYPE, "application/json");
                values.put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/FamilyWallet");

                ContentResolver resolver = getContentResolver();
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    fileUri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values);
                }

                if (fileUri != null) {
                    try (OutputStream os = resolver.openOutputStream(fileUri)) {
                        if (os != null) {
                            os.write(formattedJson.getBytes());
                            os.flush();
                            isSaved = true;
                        }
                    }
                }
            }

            if (!isSaved) {
                File downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS);
                File appDir = new File(downloadsDir, "FamilyWallet");
                if (!appDir.exists()) appDir.mkdirs();

                File exportFile = new File(appDir, filename);
                FileWriter writer = new FileWriter(exportFile);
                writer.write(formattedJson);
                writer.flush();
                writer.close();

                fileUri = FileProvider.getUriForFile(this, getPackageName() + ".provider", exportFile);
                isSaved = true;
            }

            if (isSaved && fileUri != null) {
                Uri finalFileUri = fileUri;
                runOnUiThread(() -> showExportSuccessDialog(finalFileUri, null));
            } else {
                throw new IOException("Failed to save export file");
            }
        } catch (Exception e) {
            Log.e(TAG, "Error saving export file: " + e.getMessage());
            runOnUiThread(() -> showExportErrorDialog("Error saving file: " + e.getMessage()));
        }
    }

    private void showExportSuccessDialog(Uri fileUri, String filePath) {
        String title = "Export Successful!";
        String message = "Your data has been exported successfully!\n\nLocation: " + (filePath != null ? filePath : "Downloads/FamilyWallet folder");
        String viewBtn = "Open File";
        String shareBtn = "Share File";
        String okBtn = "OK";

        if (currentLanguageCode.equals("ta")) {
            title = "ஏற்றுமதி வெற்றிகரமானது!";
            message = "உங்கள் தரவு வெற்றிகரமாக ஏற்றுமதி செய்யப்பட்டது!\n\nஇடம்: " + (filePath != null ? filePath : "பதிவிறக்கங்கள்/FamilyWallet கோப்புறை");
            viewBtn = "கோப்பைத் திறக்கவும்";
            shareBtn = "கோப்பைப் பகிரவும்";
            okBtn = "சரி";
        }

        new MaterialAlertDialogBuilder(this)
                .setTitle(title)
                .setMessage(message)
                .setPositiveButton(viewBtn, (dialog, which) -> openExportedFile(fileUri, filePath))
                .setNeutralButton(shareBtn, (dialog, which) -> shareExportedFile(fileUri))
                .setNegativeButton(okBtn, null)
                .show();
    }

    private void showExportErrorDialog(String errorMessage) {
        String title = "Export Failed";
        String message = "Unable to export data.\n\nError: " + errorMessage;
        String retryBtn = "Try Again";
        String cancelBtn = "Cancel";

        if (currentLanguageCode.equals("ta")) {
            title = "ஏற்றுமதி தோல்வியடைந்தது";
            message = "தரவை ஏற்றுமதி செய்ய முடியவில்லை.\n\nபிழை: " + errorMessage;
            retryBtn = "மீண்டும் முயற்சிக்கவும்";
            cancelBtn = "ரத்து செய்";
        }

        new MaterialAlertDialogBuilder(this)
                .setTitle(title)
                .setMessage(message)
                .setPositiveButton(retryBtn, (dialog, which) -> exportData())
                .setNegativeButton(cancelBtn, null)
                .show();
    }

    private void openExportedFile(Uri fileUri, String filePath) {
        try {
            Intent intent = new Intent(Intent.ACTION_VIEW);
            intent.setDataAndType(fileUri, "application/json");
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(Intent.createChooser(intent, "Open JSON File"));
        } catch (Exception e) {
            Toast.makeText(this, "Cannot open file", Toast.LENGTH_LONG).show();
        }
    }

    private void shareExportedFile(Uri fileUri) {
        try {
            Intent shareIntent = new Intent(Intent.ACTION_SEND);
            shareIntent.setType("application/json");
            shareIntent.putExtra(Intent.EXTRA_STREAM, fileUri);
            shareIntent.putExtra(Intent.EXTRA_SUBJECT, "Family Wallet Data Export");
            shareIntent.putExtra(Intent.EXTRA_TEXT, "My Family Wallet data export");
            shareIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(Intent.createChooser(shareIntent, "Share Export File"));
        } catch (Exception e) {
            Toast.makeText(this, "Cannot share file", Toast.LENGTH_SHORT).show();
        }
    }

    // -----------------------------------------------
    // CACHE & STORAGE
    // -----------------------------------------------
    private void clearCache() {
        String title = "Clear Cache";
        String message = "Are you sure you want to clear app cache?";
        String clearBtn = "Clear";
        String cancelBtn = "Cancel";

        if (currentLanguageCode.equals("ta")) {
            title = "கேச் அழி";
            message = "பயன்பாட்டு கேச் அழிக்க விரும்புகிறீர்களா?";
            clearBtn = "அழி";
            cancelBtn = "ரத்து செய்";
        }

        new MaterialAlertDialogBuilder(this)
                .setTitle(title)
                .setMessage(message)
                .setPositiveButton(clearBtn, (dialog, which) -> {
                    cacheSize.setText("0 MB");
                    clearTranslationCache();
                    String msg = "Cache cleared successfully";
                    if (currentLanguageCode.equals("ta")) {
                        msg = "கேச் வெற்றிகரமாக அழிக்கப்பட்டது";
                    }
                    Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton(cancelBtn, null)
                .show();
    }

    private void showStorageDetails() {
        String title = "Storage Usage";
        String message = "App Data: 25.4 MB\nCache: 12.5 MB\nUser Data: 7.3 MB\n\nTotal: 45.2 MB";
        String okBtn = "OK";

        if (currentLanguageCode.equals("ta")) {
            title = "சேமிப்பக பயன்பாடு";
            message = "பயன்பாடு தரவு: 25.4 MB\nகேச்: 12.5 MB\nபயனர் தரவு: 7.3 MB\n\nமொத்தம்: 45.2 MB";
            okBtn = "சரி";
        }

        new MaterialAlertDialogBuilder(this)
                .setTitle(title)
                .setMessage(message)
                .setPositiveButton(okBtn, null)
                .show();
    }

    private void calculateCacheSize() {
        cacheSize.setText("12.5 MB");
    }

    private void calculateStorageUsage() {
        storageUsage.setText("45.2 MB");
    }

    // -----------------------------------------------
    // DANGER ZONE
    // -----------------------------------------------
    private void showDeactivateDialog() {
        String title = "Deactivate Account";
        String message = "Your account will be temporarily deactivated.";
        String deactivateBtn = "Deactivate";
        String cancelBtn = "Cancel";

        if (currentLanguageCode.equals("ta")) {
            title = "கணக்கை முடக்கு";
            message = "உங்கள் கணக்கு தற்காலிகமாக முடக்கப்படும்.";
            deactivateBtn = "முடக்கு";
            cancelBtn = "ரத்து செய்";
        }

        new MaterialAlertDialogBuilder(this)
                .setTitle(title)
                .setMessage(message)
                .setPositiveButton(deactivateBtn, (dialog, which) -> {
                    String msg = "Account deactivation feature coming soon";
                    if (currentLanguageCode.equals("ta")) {
                        msg = "கணக்கு முடக்கும் அம்சம் விரைவில் வரும்";
                    }
                    Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton(cancelBtn, null)
                .show();
    }

    private void navigateToDeleteAccount() {
        startActivity(new Intent(this, EditProfileActivity.class));
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
    }

    // -----------------------------------------------
    // UTILITY METHODS
    // -----------------------------------------------
    private void updateCurrencyDisplay() {
        String currencyCode = getCurrentCurrencyCode();
        String currencyName = getCurrentCurrencyName();

        if (currentLanguageCode.equals("ta")) {
            String tamilName = currencyPreferences.getCurrencyNameTamil(currencyCode);
            currencyValue.setText(currencyCode + " (" + tamilName + ")");
        } else {
            currencyValue.setText(currencyCode + " (" + currencyName + ")");
        }
    }

    private void updateTranslationStatusText(boolean isEnabled) {
        if (isEnabled) {
            translationStatusText.setText("Enabled - Content will be translated automatically");
        } else {
            translationStatusText.setText("Disabled - Original language will be shown");
        }
    }

    private void loadTranslationCache() {
        String cacheJson = prefs.getString(KEY_TRANSLATIONS, "{}");
        Type type = new TypeToken<HashMap<String, String>>(){}.getType();
        translationCache = gson.fromJson(cacheJson, type);
        if (translationCache == null) translationCache = new HashMap<>();
    }

    private void clearTranslationCache() {
        translationCache.clear();
        prefs.edit().remove(KEY_TRANSLATIONS).apply();
        if (translationManager != null) translationManager.clearCache();
        if (currencyPreferences != null) currencyPreferences.clear();
    }

    private void loadFromFirestore() {
        // Already handled in loadPrivacySecurityFromFirestore
    }

    @Override
    protected void onActivityTranslated() {
        updateDynamicTexts();
    }

    private void updateDynamicTexts() {
        updateCurrencyDisplay();
        languageValue.setText(getCurrentLanguageName());
    }

    @Override
    public void onBackPressed() {
        super.onBackPressed();
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        unregisterCurrencyReceiver();
    }
}
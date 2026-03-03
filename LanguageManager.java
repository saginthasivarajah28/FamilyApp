package com.example.family_wallet.utils;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.content.res.Resources;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import com.example.family_wallet.MainActivity;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class LanguageManager {
    private static final String TAG = "LanguageManager";
    private static final String PREF_NAME = "AppSettings";
    private static final String KEY_LANGUAGE = "language";
    private static final String KEY_LANGUAGE_CODE = "language_code";

    private Context context;
    private SharedPreferences prefs;
    private TranslationManager translationManager;

    // ML Kit supported languages - Name to Code mapping
    private static final Map<String, String> LANGUAGE_NAME_TO_CODE = new HashMap<String, String>() {{
        put("English", "en");
        put("Tamil", "ta");
        put("Hindi", "hi");
        put("Spanish", "es");
        put("French", "fr");
        put("Chinese", "zh");
        put("German", "de");
        put("Arabic", "ar");
        put("Japanese", "ja");
        put("Korean", "ko");
        put("Portuguese", "pt");
        put("Russian", "ru");
        put("Italian", "it");
        put("Turkish", "tr");
        put("Sinhala", "si");
        put("Thai", "th");
        put("Vietnamese", "vi");
        put("Malay", "ms");
        put("Indonesian", "id");
    }};

    // ML Kit supported languages - Code to Name mapping (with native names)
    private static final Map<String, String> LANGUAGE_CODE_TO_NATIVE_NAME = new HashMap<String, String>() {{
        put("en", "English");
        put("ta", "தமிழ்");
        put("hi", "हिंदी");
        put("es", "Español");
        put("fr", "Français");
        put("zh", "中文");
        put("de", "Deutsch");
        put("ar", "العربية");
        put("ja", "日本語");
        put("ko", "한국어");
        put("pt", "Português");
        put("ru", "Русский");
        put("it", "Italiano");
        put("tr", "Türkçe");
        put("si", "සිංහල");
        put("th", "ไทย");
        put("vi", "Tiếng Việt");
        put("ms", "Bahasa Melayu");
        put("id", "Bahasa Indonesia");
    }};

    // Code to Display Name (English names for dropdown)
    private static final Map<String, String> LANGUAGE_CODE_TO_DISPLAY_NAME = new HashMap<String, String>() {{
        put("en", "English");
        put("ta", "Tamil");
        put("hi", "Hindi");
        put("es", "Spanish");
        put("fr", "French");
        put("zh", "Chinese");
        put("de", "German");
        put("ar", "Arabic");
        put("ja", "Japanese");
        put("ko", "Korean");
        put("pt", "Portuguese");
        put("ru", "Russian");
        put("it", "Italian");
        put("tr", "Turkish");
        put("si", "Sinhala");
        put("th", "Thai");
        put("vi", "Vietnamese");
        put("ms", "Malay");
        put("id", "Indonesian");
    }};

    public LanguageManager(Context context) {
        this.context = context.getApplicationContext();
        this.prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        this.translationManager = TranslationManager.getInstance(context);
    }

    /**
     * ✅ Get current language name
     */
    public String getCurrentLanguage() {
        return prefs.getString(KEY_LANGUAGE, "English");
    }

    /**
     * ✅ Get current language code
     */
    public String getCurrentLanguageCode() {
        return prefs.getString(KEY_LANGUAGE_CODE, "en");
    }

    /**
     * ✅ Save language preference (with auto-download)
     */
    public void saveLanguage(String languageName) {
        String code = LANGUAGE_NAME_TO_CODE.get(languageName);
        if (code == null) {
            code = "en"; // Default to English
            languageName = "English";
        }

        // Save to preferences
        prefs.edit()
                .putString(KEY_LANGUAGE, languageName)
                .putString(KEY_LANGUAGE_CODE, code)
                .apply();

        Log.i(TAG, "Language saved: " + languageName + " (" + code + ")");

        // Download ML Kit model in background for better performance
        if (!code.equals("en")) {
            downloadLanguageModelInBackground(code);
        }
    }

    /**
     * ✅ Save language by code directly
     */
    public void saveLanguageByCode(String languageCode, String languageName) {
        prefs.edit()
                .putString(KEY_LANGUAGE, languageName)
                .putString(KEY_LANGUAGE_CODE, languageCode)
                .apply();

        Log.i(TAG, "Language saved by code: " + languageName + " (" + languageCode + ")");

        if (!languageCode.equals("en")) {
            downloadLanguageModelInBackground(languageCode);
        }
    }

    /**
     * ✅ Download language model in background
     */
    private void downloadLanguageModelInBackground(String langCode) {
        if (translationManager.isLanguageSupported(langCode)) {
            new Thread(() -> {
                try {
                    translationManager.downloadLanguageModel(langCode,
                            new TranslationManager.DownloadCallback() {
                                @Override
                                public void onSuccess() {
                                    Log.i(TAG, "✅ Language model downloaded: " + langCode);
                                }

                                @Override
                                public void onFailure(String error) {
                                    Log.w(TAG, "⚠️ Failed to download model for " + langCode + ": " + error);
                                }
                            });
                } catch (Exception e) {
                    Log.e(TAG, "Error downloading language model: " + e.getMessage());
                }
            }).start();
        } else {
            Log.w(TAG, "Language not supported by ML Kit: " + langCode);
        }
    }

    /**
     * ✅ Translate single text
     */
    public void translateText(String text, TranslationManager.TranslationCallback callback) {
        String targetLang = getCurrentLanguageCode();

        if (targetLang.equals("en") || text == null || text.trim().isEmpty()) {
            if (callback != null) {
                callback.onSuccess(text != null ? text : "");
            }
            return;
        }

        translationManager.translate(text, targetLang, callback);
    }

    /**
     * ✅ Translate multiple texts with single callback
     */
    public void translateMultiple(Map<String, String> textMap, MultipleTranslationCallback callback) {
        if (textMap == null || textMap.isEmpty()) {
            if (callback != null) {
                callback.onComplete(new HashMap<>());
            }
            return;
        }

        String targetLang = getCurrentLanguageCode();
        if (targetLang.equals("en")) {
            if (callback != null) {
                callback.onComplete(textMap);
            }
            return;
        }

        Map<String, String> translations = new HashMap<>();
        final int[] pendingCount = {textMap.size()};

        for (Map.Entry<String, String> entry : textMap.entrySet()) {
            String key = entry.getKey();
            String text = entry.getValue();

            translateText(text, new TranslationManager.TranslationCallback() {
                @Override
                public void onSuccess(String translatedText) {
                    translations.put(key, translatedText);

                    synchronized (translations) {
                        pendingCount[0]--;
                        if (pendingCount[0] == 0 && callback != null) {
                            callback.onComplete(translations);
                        }
                    }
                }

                @Override
                public void onFailure(String error) {
                    translations.put(key, text); // Keep original on failure

                    synchronized (translations) {
                        pendingCount[0]--;
                        if (pendingCount[0] == 0 && callback != null) {
                            callback.onComplete(translations);
                        }
                    }
                }
            });
        }
    }

    /**
     * ✅ Get all supported languages with display names
     */
    public Map<String, String> getSupportedLanguages() {
        Map<String, String> languages = new HashMap<>();

        // Only include ML Kit supported languages
        for (Map.Entry<String, String> entry : LANGUAGE_CODE_TO_DISPLAY_NAME.entrySet()) {
            if (translationManager.isLanguageSupported(entry.getKey())) {
                languages.put(entry.getKey(), entry.getValue());
            }
        }

        return languages;
    }

    /**
     * ✅ Get languages for dialog display (Array format)
     */
    public String[] getLanguageNames() {
        List<String> names = new ArrayList<>();

        // Add English first (always supported)
        names.add("English");

        // Add other supported languages
        for (String languageName : LANGUAGE_NAME_TO_CODE.keySet()) {
            if (!languageName.equals("English") &&
                    isLanguageSupported(languageName)) {
                names.add(languageName);
            }
        }

        return names.toArray(new String[0]);
    }
    /**
     * ✅ APPLY LANGUAGE WITH RESTART
     */
    public void applyLanguageWithRestart(Activity activity, String languageCode, String languageName) {
        // Save language
        saveLanguageByCode(languageCode, languageName);

        // Create locale
        Locale locale = new Locale(languageCode);
        Locale.setDefault(locale);

        // Update configuration
        Resources resources = activity.getResources();
        Configuration configuration = resources.getConfiguration();
        configuration.setLocale(locale);
        configuration.setLayoutDirection(locale);

        // Show restart dialog
        String title = "Restart Required";
        String message = "App needs to restart to apply " + languageName + " language";
        String okBtn = "Restart Now";

        if (languageCode.equals("ta")) {
            title = "மீண்டும் துவக்கம் தேவை";
            message = languageName + " மொழியைப் பயன்படுத்த பயன்பாடு மீண்டும் துவங்க வேண்டும்";
            okBtn = "இப்போது மீண்டும் துவக்கு";
        }

        new MaterialAlertDialogBuilder(activity)
                .setTitle(title)
                .setMessage(message)
                .setPositiveButton(okBtn, (dialog, which) -> {
                    // Restart app
                    Intent intent = new Intent(activity, MainActivity.class);
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    activity.startActivity(intent);
                    activity.finishAffinity();

                    // Kill process after delay
                    new Handler(Looper.getMainLooper()).postDelayed(() -> {
                        android.os.Process.killProcess(android.os.Process.myPid());
                    }, 500);
                })
                .setNegativeButton("Later", null)
                .setCancelable(false)
                .show();
    }
    /**
     * ✅ Get corresponding language codes for dialog
     */
    public String[] getLanguageCodes() {
        List<String> codes = new ArrayList<>();

        // Add English first
        codes.add("en");

        // Add other supported languages
        for (Map.Entry<String, String> entry : LANGUAGE_NAME_TO_CODE.entrySet()) {
            if (!entry.getValue().equals("en") &&
                    isLanguageSupported(entry.getKey())) {
                codes.add(entry.getValue());
            }
        }

        return codes.toArray(new String[0]);
    }

    /**
     * ✅ Check if language is supported by ML Kit
     */
    public boolean isLanguageSupported(String languageName) {
        String code = LANGUAGE_NAME_TO_CODE.get(languageName);
        return code != null && translationManager.isLanguageSupported(code);
    }

    /**
     * ✅ Get native display name for language code
     */
    public String getNativeDisplayName(String langCode) {
        return LANGUAGE_CODE_TO_NATIVE_NAME.getOrDefault(langCode, "English");
    }

    /**
     * ✅ Get English display name for language code
     */
    public String getDisplayName(String langCode) {
        return LANGUAGE_CODE_TO_DISPLAY_NAME.getOrDefault(langCode, "English");
    }

    /**
     * ✅ Get language name from code
     */
    public String getLanguageNameFromCode(String langCode) {
        for (Map.Entry<String, String> entry : LANGUAGE_NAME_TO_CODE.entrySet()) {
            if (entry.getValue().equals(langCode)) {
                return entry.getKey();
            }
        }
        return "English";
    }

    /**
     * ✅ Get language code from name
     */
    public String getLanguageCodeFromName(String languageName) {
        return LANGUAGE_NAME_TO_CODE.getOrDefault(languageName, "en");
    }

    /**
     * ✅ Clear all translation caches
     */
    public void clearCache() {
        translationManager.clearCache();
        Log.i(TAG, "Translation cache cleared");
    }

    /**
     * ✅ Get installed language models
     */
    public void getInstalledModels(TranslationManager.ModelsCallback callback) {
        translationManager.getInstalledModels(callback);
    }

    /**
     * ✅ Delete language model
     */
    public void deleteLanguageModel(String langCode, TranslationManager.DeleteCallback callback) {
        translationManager.deleteModelSimple(langCode, callback);
    }

    /**
     * ✅ Reset to default language (English)
     */
    public void resetToDefault() {
        saveLanguage("English");
        clearCache();
        Log.i(TAG, "Reset to default language (English)");
    }

    /**
     * ✅ Check if current language is default (English)
     */
    public boolean isDefaultLanguage() {
        return getCurrentLanguageCode().equals("en");
    }

    /**
     * ✅ Get all available languages (including unsupported ones for reference)
     */
    public Map<String, String> getAllAvailableLanguages() {
        return new HashMap<>(LANGUAGE_NAME_TO_CODE);
    }

    /**
     * ✅ Check if language change is needed
     */
    public boolean shouldChangeLanguage(String newLanguageName) {
        String currentLang = getCurrentLanguage();
        return !currentLang.equals(newLanguageName);
    }

    /**
     * ✅ Get language info as formatted string
     */
    public String getLanguageInfo() {
        String name = getCurrentLanguage();
        String code = getCurrentLanguageCode();
        String nativeName = getNativeDisplayName(code);

        return String.format("%s (%s) - %s", name, code, nativeName);
    }

    /**
     * ✅ CALLBACK INTERFACE FOR MULTIPLE TRANSLATIONS
     */
    public interface MultipleTranslationCallback {
        void onComplete(Map<String, String> translations);
    }
}
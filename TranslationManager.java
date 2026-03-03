package com.example.family_wallet.utils;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;

import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.google.mlkit.nl.translate.TranslateLanguage;
import com.google.mlkit.nl.translate.Translation;
import com.google.mlkit.nl.translate.Translator;
import com.google.mlkit.nl.translate.TranslatorOptions;

import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class TranslationManager {
    private static final String TAG = "TranslationManager";
    private static final String PREFS_NAME = "TranslationPrefs";
    private static final String KEY_CACHE = "translation_cache";
    private static final String KEY_SUPPORTED_LANGS = "supported_languages";

    private static TranslationManager instance;
    private final Context context;
    private final SharedPreferences prefs;
    private Map<String, String> translationCache;
    private final Map<String, String> supportedLanguages;
    private final Gson gson = new Gson();

    // Supported languages
    private static final Map<String, String> DEFAULT_LANGUAGES = new HashMap<String, String>() {{
        put("ta", "Tamil");
        put("hi", "Hindi");
        put("es", "Spanish");
        put("fr", "French");
        put("de", "German");
        put("zh", "Chinese");
        put("ja", "Japanese");
        put("ko", "Korean");
        put("pt", "Portuguese");
        put("ru", "Russian");
        put("ar", "Arabic");
        put("it", "Italian");
        put("tr", "Turkish");
        put("nl", "Dutch");
        put("pl", "Polish");
        put("sv", "Swedish");
        put("da", "Danish");
        put("fi", "Finnish");
        put("no", "Norwegian");
        put("he", "Hebrew");
        put("id", "Indonesian");
        put("ms", "Malay");
        put("th", "Thai");
        put("vi", "Vietnamese");
    }};

    private TranslationManager(Context context) {
        this.context = context.getApplicationContext();
        this.prefs = this.context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        this.translationCache = new HashMap<>();
        this.supportedLanguages = new HashMap<>(DEFAULT_LANGUAGES);
        loadCache();
        loadSupportedLanguages();
    }

    public static synchronized TranslationManager getInstance(Context context) {
        if (instance == null) {
            instance = new TranslationManager(context);
        }
        return instance;
    }

    // Load cache from SharedPreferences
    private void loadCache() {
        String cacheJson = prefs.getString(KEY_CACHE, "{}");
        try {
            Type type = new TypeToken<Map<String, String>>(){}.getType();
            Map<String, String> cache = gson.fromJson(cacheJson, type);
            if (cache != null) {
                translationCache.clear();
                translationCache.putAll(cache);
                Log.d(TAG, "Loaded " + translationCache.size() + " cached translations");
            }
        } catch (Exception e) {
            Log.e(TAG, "Error loading cache: " + e.getMessage());
            translationCache.clear();
        }
    }

    // Save cache to SharedPreferences
    private void saveCache() {
        try {
            String cacheJson = gson.toJson(translationCache);
            prefs.edit().putString(KEY_CACHE, cacheJson).apply();
            Log.d(TAG, "Saved " + translationCache.size() + " translations to cache");
        } catch (Exception e) {
            Log.e(TAG, "Error saving cache: " + e.getMessage());
        }
    }

    // Load supported languages
    private void loadSupportedLanguages() {
        String langsJson = prefs.getString(KEY_SUPPORTED_LANGS, null);
        if (langsJson == null) {
            // First time - check ML Kit for available languages
            checkAvailableLanguages();
        } else {
            try {
                Type type = new TypeToken<Map<String, String>>(){}.getType();
                Map<String, String> savedLangs = gson.fromJson(langsJson, type);
                supportedLanguages.clear();
                if (savedLangs != null) {
                    supportedLanguages.putAll(savedLangs);
                }
                Log.d(TAG, "Loaded " + supportedLanguages.size() + " supported languages from cache");
            } catch (Exception e) {
                Log.e(TAG, "Error loading supported languages: " + e.getMessage());
                supportedLanguages.clear();
                supportedLanguages.putAll(DEFAULT_LANGUAGES);
            }
        }
    }

    // Check which languages are available in ML Kit
    private void checkAvailableLanguages() {
        try {
            Set<String> availableLanguages = new HashSet<>();

            // Add languages that are likely available
            // ML Kit supports many languages, but let's check common ones
            String[] commonLangs = {"ta", "hi", "es", "fr", "de", "zh", "ja", "ko",
                    "pt", "ru", "ar", "it", "tr", "nl", "pl", "sv"};

            for (String lang : commonLangs) {
                if (TranslateLanguage.getAllLanguages().contains(lang)) {
                    availableLanguages.add(lang);
                }
            }

            // Filter our default languages to only include available ones
            Map<String, String> filtered = new HashMap<>();
            for (Map.Entry<String, String> entry : DEFAULT_LANGUAGES.entrySet()) {
                if (availableLanguages.contains(entry.getKey())) {
                    filtered.put(entry.getKey(), entry.getValue());
                }
            }

            supportedLanguages.clear();
            supportedLanguages.putAll(filtered);

            // Save filtered list
            String langsJson = gson.toJson(supportedLanguages);
            prefs.edit().putString(KEY_SUPPORTED_LANGS, langsJson).apply();

            Log.d(TAG, "Loaded " + supportedLanguages.size() + " supported languages");
        } catch (Exception e) {
            Log.e(TAG, "Error checking available languages: " + e.getMessage());
            // Fallback to default languages
            supportedLanguages.clear();
            supportedLanguages.putAll(DEFAULT_LANGUAGES);
        }
    }

    // Get supported languages
    public Map<String, String> getSupportedLanguages() {
        return new HashMap<>(supportedLanguages);
    }

    // Check if language is supported
    public boolean isLanguageSupported(String languageCode) {
        return supportedLanguages.containsKey(languageCode) || "en".equals(languageCode);
    }

    /**
     * ✅ Ensure translation model is downloaded before use
     */
    public void ensureModelDownloaded(String languageCode, final ModelDownloadCallback callback) {
        try {
            Log.d(TAG, "Ensuring model download for: " + languageCode);

            // English doesn't need translation
            if ("en".equals(languageCode)) {
                if (callback != null) callback.onSuccess();
                return;
            }

            // Check if language is supported
            if (!isLanguageSupported(languageCode)) {
                Log.w(TAG, "Language not supported: " + languageCode);
                if (callback != null) callback.onFailure("Language not supported: " + languageCode);
                return;
            }

            // Create translator options
            TranslatorOptions options = new TranslatorOptions.Builder()
                    .setSourceLanguage(TranslateLanguage.ENGLISH)
                    .setTargetLanguage(languageCode)
                    .build();

            // Get translator instance
            final Translator translator = Translation.getClient(options);

            // Check and download model if needed
            translator.downloadModelIfNeeded()
                    .addOnSuccessListener(new OnSuccessListener<Void>() {
                        @Override
                        public void onSuccess(Void aVoid) {
                            Log.d(TAG, "Translation model downloaded/available for: " + languageCode);

                            // Close the translator
                            translator.close();

                            if (callback != null) {
                                callback.onSuccess();
                            }
                        }
                    })
                    .addOnFailureListener(new OnFailureListener() {
                        @Override
                        public void onFailure(@NonNull Exception e) {
                            Log.e(TAG, "Failed to download translation model: " + e.getMessage());

                            // Close the translator
                            translator.close();

                            if (callback != null) {
                                callback.onFailure(e.getMessage());
                            }
                        }
                    });

        } catch (Exception e) {
            Log.e(TAG, "Error in ensureModelDownloaded: " + e.getMessage());
            if (callback != null) {
                callback.onFailure(e.getMessage());
            }
        }
    }

    /**
     * ✅ Safe translation with model check
     */
    public void translate(String text, String targetLanguage, final TranslationCallback callback) {
        try {
            // Check cache first
            String cacheKey = text + "_" + targetLanguage;
            if (translationCache.containsKey(cacheKey)) {
                Log.d(TAG, "Using cached translation for: " + text);
                if (callback != null) {
                    callback.onSuccess(translationCache.get(cacheKey));
                }
                return;
            }

            // English doesn't need translation
            if ("en".equals(targetLanguage)) {
                if (callback != null) {
                    callback.onSuccess(text);
                }
                return;
            }

            // Check if language is supported
            if (!isLanguageSupported(targetLanguage)) {
                Log.w(TAG, "Cannot translate to unsupported language: " + targetLanguage);
                if (callback != null) {
                    callback.onSuccess(text); // Return original text
                }
                return;
            }

            // First ensure model is downloaded
            ensureModelDownloaded(targetLanguage, new ModelDownloadCallback() {
                @Override
                public void onSuccess() {
                    // Model downloaded, now translate
                    performTranslation(text, targetLanguage, callback);
                }

                @Override
                public void onFailure(String error) {
                    Log.e(TAG, "Model not available: " + error);
                    if (callback != null) {
                        callback.onSuccess(text); // Return original text
                    }
                }
            });

        } catch (Exception e) {
            Log.e(TAG, "Error in translate: " + e.getMessage());
            if (callback != null) {
                callback.onSuccess(text); // Fallback to original text
            }
        }
    }

    private void performTranslation(String text, String targetLanguage, final TranslationCallback callback) {
        try {
            // Create translator
            TranslatorOptions options = new TranslatorOptions.Builder()
                    .setSourceLanguage(TranslateLanguage.ENGLISH)
                    .setTargetLanguage(targetLanguage)
                    .build();

            final Translator translator = Translation.getClient(options);

            // Perform translation
            translator.translate(text)
                    .addOnSuccessListener(new OnSuccessListener<String>() {
                        @Override
                        public void onSuccess(String translatedText) {
                            // Cache the translation
                            String cacheKey = text + "_" + targetLanguage;
                            translationCache.put(cacheKey, translatedText);
                            saveCache();

                            Log.d(TAG, "Translated: \"" + text + "\" -> \"" + translatedText + "\"");

                            // Close translator
                            translator.close();

                            if (callback != null) {
                                callback.onSuccess(translatedText);
                            }
                        }
                    })
                    .addOnFailureListener(new OnFailureListener() {
                        @Override
                        public void onFailure(@NonNull Exception e) {
                            Log.e(TAG, "Translation failed: " + e.getMessage());

                            // Close translator
                            translator.close();

                            if (callback != null) {
                                callback.onFailure(e.getMessage());
                            }
                        }
                    });

        } catch (Exception e) {
            Log.e(TAG, "Error in performTranslation: " + e.getMessage());
            if (callback != null) {
                callback.onSuccess(text); // Fallback to original text
            }
        }
    }

    /**
     * ✅ Batch translation with error handling
     */
    public void translateBatch(List<String> texts, String targetLanguage, final BatchTranslationCallback callback) {
        try {
            // English doesn't need translation
            if ("en".equals(targetLanguage)) {
                if (callback != null) {
                    callback.onSuccess(texts);
                }
                return;
            }

            // Check if language is supported
            if (!isLanguageSupported(targetLanguage)) {
                Log.w(TAG, "Cannot batch translate to unsupported language: " + targetLanguage);
                if (callback != null) {
                    callback.onSuccess(texts);
                }
                return;
            }

            // Ensure model is downloaded first
            ensureModelDownloaded(targetLanguage, new ModelDownloadCallback() {
                @Override
                public void onSuccess() {
                    performBatchTranslation(texts, targetLanguage, callback);
                }

                @Override
                public void onFailure(String error) {
                    Log.e(TAG, "Model download failed for batch translation: " + error);
                    if (callback != null) {
                        callback.onSuccess(texts); // Return original texts
                    }
                }
            });

        } catch (Exception e) {
            Log.e(TAG, "Error in translateBatch: " + e.getMessage());
            if (callback != null) {
                callback.onSuccess(texts);
            }
        }
    }

    private void performBatchTranslation(List<String> texts, String targetLanguage, final BatchTranslationCallback callback) {
        try {
            List<String> results = new ArrayList<>(texts.size());
            List<String> toTranslate = new ArrayList<>();
            List<Integer> translateIndices = new ArrayList<>();

            // Check cache first
            for (int i = 0; i < texts.size(); i++) {
                String text = texts.get(i);
                String cacheKey = text + "_" + targetLanguage;
                if (translationCache.containsKey(cacheKey)) {
                    results.add(translationCache.get(cacheKey));
                } else {
                    results.add(null); // Placeholder
                    toTranslate.add(text);
                    translateIndices.add(i);
                }
            }

            // If everything is cached
            if (toTranslate.isEmpty()) {
                if (callback != null) {
                    callback.onSuccess(results);
                }
                return;
            }

            // Create translator
            TranslatorOptions options = new TranslatorOptions.Builder()
                    .setSourceLanguage(TranslateLanguage.ENGLISH)
                    .setTargetLanguage(targetLanguage)
                    .build();

            final Translator translator = Translation.getClient(options);

            // Translate remaining texts
            for (int i = 0; i < toTranslate.size(); i++) {
                final String text = toTranslate.get(i);
                final int index = translateIndices.get(i);

                translator.translate(text)
                        .addOnSuccessListener(new OnSuccessListener<String>() {
                            @Override
                            public void onSuccess(String translatedText) {
                                // Cache the translation
                                String cacheKey = text + "_" + targetLanguage;
                                translationCache.put(cacheKey, translatedText);

                                // Update results
                                results.set(index, translatedText);

                                // Check if all translations are done
                                if (!results.contains(null)) {
                                    // Save cache and return results
                                    saveCache();
                                    translator.close();

                                    if (callback != null) {
                                        callback.onSuccess(results);
                                    }
                                }
                            }
                        })
                        .addOnFailureListener(new OnFailureListener() {
                            @Override
                            public void onFailure(@NonNull Exception e) {
                                Log.e(TAG, "Batch translation item failed: " + e.getMessage());

                                // Use original text as fallback
                                results.set(index, text);

                                // Check if all translations are done (success or failure)
                                if (!results.contains(null)) {
                                    translator.close();

                                    if (callback != null) {
                                        callback.onSuccess(results);
                                    }
                                }
                            }
                        });
            }

        } catch (Exception e) {
            Log.e(TAG, "Error in performBatchTranslation: " + e.getMessage());
            if (callback != null) {
                callback.onSuccess(texts); // Fallback
            }
        }
    }

    /**
     * ✅ Translate activity views
     */
    public void translateActivity(View rootView, String targetLanguage, final ActivityTranslationCallback callback) {
        try {
            Log.d(TAG, "Starting translation for language: " + targetLanguage);

            // English doesn't need translation
            if ("en".equals(targetLanguage)) {
                Log.d(TAG, "Target language is English, skipping translation");
                if (callback != null) {
                    callback.onComplete();
                }
                return;
            }

            // Check if language is supported
            if (!isLanguageSupported(targetLanguage)) {
                Log.w(TAG, "Language not supported for translation: " + targetLanguage);
                if (callback != null) {
                    callback.onComplete();
                }
                return;
            }

            // Ensure model is downloaded first
            ensureModelDownloaded(targetLanguage, new ModelDownloadCallback() {
                @Override
                public void onSuccess() {
                    performActivityTranslation(rootView, targetLanguage, callback);
                }

                @Override
                public void onFailure(String error) {
                    Log.e(TAG, "Cannot translate activity: " + error);
                    if (callback != null) {
                        callback.onComplete();
                    }
                }
            });

        } catch (Exception e) {
            Log.e(TAG, "Error in translateActivity: " + e.getMessage());
            if (callback != null) {
                callback.onComplete();
            }
        }
    }

    private void performActivityTranslation(View rootView, String targetLanguage, final ActivityTranslationCallback callback) {
        try {
            // Collect all TextViews
            List<TextView> textViews = new ArrayList<>();
            collectTextViews(rootView, textViews);

            Log.d(TAG, "Found " + textViews.size() + " TextViews to translate");

            if (textViews.isEmpty()) {
                if (callback != null) {
                    callback.onComplete();
                }
                return;
            }

            // Extract texts to translate
            List<String> texts = new ArrayList<>();
            for (TextView textView : textViews) {
                CharSequence text = textView.getText();
                if (text != null && text.length() > 0) {
                    texts.add(text.toString());
                } else {
                    texts.add("");
                }
            }

            // Translate all texts
            translateBatch(texts, targetLanguage, new BatchTranslationCallback() {
                @Override
                public void onSuccess(List<String> translatedTexts) {
                    // Update TextViews with translated texts
                    for (int i = 0; i < textViews.size() && i < translatedTexts.size(); i++) {
                        String translated = translatedTexts.get(i);
                        if (translated != null && !translated.isEmpty()) {
                            textViews.get(i).setText(translated);
                        }
                    }

                    Log.d(TAG, "Activity translation completed: " + translatedTexts.size() + "/" + texts.size() + " texts");

                    if (callback != null) {
                        callback.onComplete();
                    }
                }

                @Override
                public void onFailure(String error) {
                    Log.e(TAG, "Activity translation failed: " + error);
                    if (callback != null) {
                        callback.onComplete();
                    }
                }
            });

        } catch (Exception e) {
            Log.e(TAG, "Error in performActivityTranslation: " + e.getMessage());
            if (callback != null) {
                callback.onComplete();
            }
        }
    }

    // Collect all TextViews from a view hierarchy
    private void collectTextViews(View view, List<TextView> textViews) {
        try {
            if (view instanceof TextView) {
                TextView textView = (TextView) view;
                CharSequence text = textView.getText();
                // Only translate non-empty texts
                if (text != null && text.length() > 0) {
                    textViews.add(textView);
                }
            } else if (view instanceof ViewGroup) {
                ViewGroup viewGroup = (ViewGroup) view;
                for (int i = 0; i < viewGroup.getChildCount(); i++) {
                    collectTextViews(viewGroup.getChildAt(i), textViews);
                }
            }
        } catch (Exception e) {
            Log.e(TAG, "Error collecting TextViews: " + e.getMessage());
        }
    }

    // Clear translation cache
    public void clearCache() {
        translationCache.clear();
        prefs.edit().remove(KEY_CACHE).apply();
        Log.d(TAG, "Translation cache cleared");
    }

    // New method: Download language model
    public void downloadLanguageModel(String languageCode, DownloadCallback callback) {
        ensureModelDownloaded(languageCode, new ModelDownloadCallback() {
            @Override
            public void onSuccess() {
                callback.onSuccess();
            }

            @Override
            public void onFailure(String error) {
                callback.onFailure(error);
            }
        });
    }

    // New method: Get installed models (simplified version)
    public void getInstalledModels(ModelsCallback callback) {
        // This is a simplified implementation
        // In a real app, you would query ML Kit for installed models
        callback.onSuccess(new ArrayList<>(supportedLanguages.keySet()));
    }

    // New method: Delete model (simplified version)
    public void deleteModelSimple(String languageCode, DeleteCallback callback) {
        // This is a simplified implementation
        // In a real app, you would delete the model through ML Kit
        Log.d(TAG, "Model deletion requested for: " + languageCode);
        callback.onSuccess();
    }

    // Callback interfaces
    public interface TranslationCallback {
        void onSuccess(String translatedText);
        void onFailure(String error);
    }

    public interface BatchTranslationCallback {
        void onSuccess(List<String> translatedTexts);
        void onFailure(String error);
    }

    public interface ActivityTranslationCallback {
        void onComplete();
    }

    public interface ModelDownloadCallback {
        void onSuccess();
        void onFailure(String error);
    }

    public interface DownloadCallback {
        void onSuccess();
        void onFailure(String error);
    }

    public interface ModelsCallback {
        void onSuccess(List<String> languageCodes);
    }

    public interface DeleteCallback {
        void onSuccess();
        void onFailure(String error);
    }
}
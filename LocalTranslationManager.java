package com.example.family_wallet.utils;

import android.content.Context;
import android.util.Log;

import com.google.mlkit.nl.translate.TranslateLanguage;
import com.google.mlkit.nl.translate.Translation;
import com.google.mlkit.nl.translate.Translator;
import com.google.mlkit.nl.translate.TranslatorOptions;

import java.util.HashMap;
import java.util.Map;


public class LocalTranslationManager {

    private static final String TAG = "LocalTranslationManager";
    private static LocalTranslationManager instance;
    private final Map<String, Translator> translatorCache = new HashMap<>();

    private LocalTranslationManager(Context context) {}

    public static synchronized LocalTranslationManager getInstance(Context context) {
        if (instance == null) {
            instance = new LocalTranslationManager(context);
        }
        return instance;
    }

    public void translate(String text, String targetLang, TranslationCallback callback) {

        if (text == null || text.trim().isEmpty() || "en".equals(targetLang)) {
            callback.onSuccess(text);
            return;
        }

        String mlKitLang = convertToMLKitLanguage(targetLang);
        if (mlKitLang == null) {
            callback.onSuccess(text);
            return;
        }

        Translator translator = getTranslator(mlKitLang);

        translator.downloadModelIfNeeded()
                .addOnSuccessListener(unused ->
                        translator.translate(text)
                                .addOnSuccessListener(callback::onSuccess)
                                .addOnFailureListener(e -> {
                                    Log.e(TAG, "Translation failed", e);
                                    callback.onSuccess(text);
                                })
                )
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Model download failed", e);
                    callback.onSuccess(text);
                });
    }

    private Translator getTranslator(String targetLang) {
        if (!translatorCache.containsKey(targetLang)) {
            TranslatorOptions options = new TranslatorOptions.Builder()
                    .setSourceLanguage(TranslateLanguage.ENGLISH)
                    .setTargetLanguage(targetLang)
                    .build();
            translatorCache.put(targetLang, Translation.getClient(options));
        }
        return translatorCache.get(targetLang);
    }

    private String convertToMLKitLanguage(String lang) {
        switch (lang) {
            case "ta": return TranslateLanguage.TAMIL;
            case "hi": return TranslateLanguage.HINDI;
            case "es": return TranslateLanguage.SPANISH;
            case "fr": return TranslateLanguage.FRENCH;
            case "de": return TranslateLanguage.GERMAN;
            default: return null;
        }
    }

    public interface TranslationCallback {
        void onSuccess(String translatedText);
        void onFailure(String error);
    }
}

// MyApplication.java
package com.example.family_wallet;

import android.app.Application;
import android.content.Context;
import android.content.res.Configuration;
import android.util.Log;

import androidx.appcompat.app.AppCompatDelegate;

import java.util.Locale;

public class MyApplication extends Application {

    private static final String TAG = "MyApplication";

    @Override
    public void onCreate() {
        super.onCreate();

        // Apply language at application level
        applyApplicationLanguage();

        // Disable Firebase auto-initialization if causing problems
        try {
            // FirebaseApp.initializeApp(this); // Don't auto-initialize
        } catch (Exception e) {
            Log.e(TAG, "Firebase initialization error: " + e.getMessage());
        }
    }

    @Override
    protected void attachBaseContext(Context base) {
        // Apply language before base context attaches
        applyLanguageToContext(base);
        super.attachBaseContext(base);
    }

    private void applyApplicationLanguage() {
        try {
            String languageCode = getSharedPreferences("AppLanguage", MODE_PRIVATE)
                    .getString("language_code", "en");

            Locale locale = new Locale(languageCode);
            Locale.setDefault(locale);

            Configuration config = new Configuration();
            config.setLocale(locale);

            getResources().updateConfiguration(config, getResources().getDisplayMetrics());

            Log.d(TAG, "Application language set to: " + languageCode);
        } catch (Exception e) {
            Log.e(TAG, "Error applying application language: " + e.getMessage());
        }
    }

    private void applyLanguageToContext(Context context) {
        try {
            String languageCode = context.getSharedPreferences("AppLanguage", Context.MODE_PRIVATE)
                    .getString("language_code", "en");

            Locale locale = new Locale(languageCode);
            Locale.setDefault(locale);

            Configuration config = context.getResources().getConfiguration();
            config.setLocale(locale);

            context.getResources().updateConfiguration(config,
                    context.getResources().getDisplayMetrics());
        } catch (Exception e) {
            Log.e(TAG, "Error in attachBaseContext: " + e.getMessage());
        }
    }

    @Override
    public void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);

        // Re-apply language when configuration changes
        applyApplicationLanguage();
    }
}
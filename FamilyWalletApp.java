package com.example.family_wallet;

import android.app.Application;
import android.content.Context;
import com.example.family_wallet.utils.LanguageUtils;

public class FamilyWalletApp extends Application {

    @Override
    protected void attachBaseContext(Context base) {
        // Apply language before anything else
        LanguageUtils.applyLanguage(base);
        super.attachBaseContext(base);
    }

    @Override
    public void onCreate() {
        super.onCreate();
        // Apply language again
        LanguageUtils.applyLanguage(this);
    }
}
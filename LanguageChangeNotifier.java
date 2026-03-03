package com.example.family_wallet.utils;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

public class LanguageChangeNotifier {

    private static final MutableLiveData<Boolean> languageChanged =
            new MutableLiveData<>();

    public static LiveData<Boolean> getLanguageChanged() {
        return languageChanged;
    }

    public static void notifyLanguageChanged() {
        languageChanged.setValue(true);
    }
}

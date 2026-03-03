package com.example.family_wallet.utils;

import android.view.Menu;
import android.view.MenuItem;
import java.util.HashMap;
import java.util.Map;

public class MenuTranslator {

    public static void translateMenu(Menu menu, LanguageManager languageManager) {
        if (menu == null || languageManager.getCurrentLanguageCode().equals("en")) {
            return;
        }

        Map<String, String> menuItems = new HashMap<>();
        Map<String, MenuItem> itemMap = new HashMap<>();

        // Collect all menu items
        for (int i = 0; i < menu.size(); i++) {
            MenuItem item = menu.getItem(i);
            if (item.getTitle() != null) {
                String original = item.getTitle().toString();
                String key = "menu_" + i;
                menuItems.put(key, original);
                itemMap.put(key, item);
            }
        }

        // Translate all items
        if (!menuItems.isEmpty()) {
            languageManager.translateMultiple(menuItems,
                    new LanguageManager.MultipleTranslationCallback() {
                        @Override
                        public void onComplete(Map<String, String> translations) {
                            for (Map.Entry<String, String> entry : translations.entrySet()) {
                                MenuItem item = itemMap.get(entry.getKey());
                                if (item != null) {
                                    item.setTitle(entry.getValue());
                                }
                            }
                        }
                    });
        }
    }
}
package com.example.family_wallet;

import android.content.Intent;
import android.os.Bundle;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;

import com.example.family_wallet.utils.LanguageManager;

public class LanguageSettingsActivity extends BaseActivity {

    private LanguageManager languageManager;
    private String selectedLanguage = "";

    // UI Components
    private ImageView backButton;
    private TextView titleText;
    private CardView englishCard, tamilCard, sinhalaCard, hindiCard, spanishCard, frenchCard;
    private TextView englishText, tamilText, sinhalaText, hindiText, spanishText, frenchText;
    private ImageView englishCheck, tamilCheck, sinhalaCheck, hindiCheck, spanishCheck, frenchCheck;

    // NEW: CardView for Save Button (instead of MaterialButton)
    private CardView saveButtonCard;
    private TextView saveButtonText;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_language_settings);



        initializeViews();
        setupClickListeners();
        updateSelectedLanguageUI(selectedLanguage);
    }

    private void initializeViews() {
        // Header
        backButton = findViewById(R.id.back_button);
        titleText = findViewById(R.id.title_text);

        // Language Cards
        englishCard = findViewById(R.id.english_card);
        tamilCard = findViewById(R.id.tamil_card);
        sinhalaCard = findViewById(R.id.sinhala_card);
        hindiCard = findViewById(R.id.hindi_card);
        spanishCard = findViewById(R.id.spanish_card);
        frenchCard = findViewById(R.id.french_card);

        // Language Texts
        englishText = findViewById(R.id.english_text);
        tamilText = findViewById(R.id.tamil_text);
        sinhalaText = findViewById(R.id.sinhala_text);
        hindiText = findViewById(R.id.hindi_text);
        spanishText = findViewById(R.id.spanish_text);
        frenchText = findViewById(R.id.french_text);

        // Check Icons
        englishCheck = findViewById(R.id.english_check);
        tamilCheck = findViewById(R.id.tamil_check);
        sinhalaCheck = findViewById(R.id.sinhala_check);
        hindiCheck = findViewById(R.id.hindi_check);
        spanishCheck = findViewById(R.id.spanish_check);
        frenchCheck = findViewById(R.id.french_check);

        // Save Button (CardView as button)
        saveButtonCard = findViewById(R.id.save_button_card);
        saveButtonText = findViewById(R.id.save_button_text);

        // REMOVED: MaterialButton saveButton - using CardView instead
    }

    private void setupClickListeners() {
        // Back button
        backButton.setOnClickListener(v -> {
            // Send back result even if not saved
            Intent resultIntent = new Intent();
            resultIntent.putExtra("language_changed", false);
            setResult(RESULT_CANCELED, resultIntent);
            finish();
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
        });

        // Language selection
        englishCard.setOnClickListener(v -> selectLanguage("English"));
        tamilCard.setOnClickListener(v -> selectLanguage("Tamil"));
        sinhalaCard.setOnClickListener(v -> selectLanguage("Sinhala"));
        hindiCard.setOnClickListener(v -> selectLanguage("Hindi"));
        spanishCard.setOnClickListener(v -> selectLanguage("Spanish"));
        frenchCard.setOnClickListener(v -> selectLanguage("French"));

        // Save button (CardView)
        saveButtonCard.setOnClickListener(v -> applyLanguageChange());
    }

    private void selectLanguage(String language) {
        // Update UI to show selection
        selectedLanguage = language;
        updateSelectedLanguageUI(selectedLanguage);
    }

    private void updateSelectedLanguageUI(String selectedLanguage) {
        // Hide all check marks first
        englishCheck.setVisibility(ImageView.INVISIBLE);
        tamilCheck.setVisibility(ImageView.INVISIBLE);
        sinhalaCheck.setVisibility(ImageView.INVISIBLE);
        hindiCheck.setVisibility(ImageView.INVISIBLE);
        spanishCheck.setVisibility(ImageView.INVISIBLE);
        frenchCheck.setVisibility(ImageView.INVISIBLE);

        // Show check mark for selected language
        switch (selectedLanguage) {
            case "English":
                englishCheck.setVisibility(ImageView.VISIBLE);
                break;
            case "Tamil":
                tamilCheck.setVisibility(ImageView.VISIBLE);
                break;
            case "Sinhala":
                sinhalaCheck.setVisibility(ImageView.VISIBLE);
                break;
            case "Hindi":
                hindiCheck.setVisibility(ImageView.VISIBLE);
                break;
            case "Spanish":
                spanishCheck.setVisibility(ImageView.VISIBLE);
                break;
            case "French":
                frenchCheck.setVisibility(ImageView.VISIBLE);
                break;
        }
    }

    private void applyLanguageChange() {
        if (selectedLanguage.isEmpty()) {
            Toast.makeText(this, "Please select a language", Toast.LENGTH_SHORT).show();
            return;
        }

        // Save the language
        languageManager.saveLanguage(selectedLanguage);

        // Show confirmation message in selected language
        String message = getLanguageMessage(selectedLanguage);
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();

        // IMPORTANT: Tell parent activity to recreate itself
        Intent resultIntent = new Intent();
        resultIntent.putExtra("language_changed", true);
        resultIntent.putExtra("new_language", selectedLanguage);
        resultIntent.putExtra("should_recreate", true); // Add this flag
        setResult(RESULT_OK, resultIntent);

        // Finish activity
        finish();
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
    }

    private String getLanguageMessage(String language) {
        switch (language) {
            case "Tamil": return "மொழி தமிழாக மாற்றப்பட்டது";
            case "Sinhala": return "භාෂාව සිංහල භාෂාවට වෙනස් කරන ලදී";
            case "Hindi": return "भाषा हिंदी में बदली गई";
            case "Spanish": return "Idioma cambiado a español";
            case "French": return "Langue changée en français";
            default: return "Language changed to English";
        }
    }

    @Override
    public void onBackPressed() {
        // Send back result even if not saved
        Intent resultIntent = new Intent();
        resultIntent.putExtra("language_changed", false);
        setResult(RESULT_CANCELED, resultIntent);
        super.onBackPressed();
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
    }
}
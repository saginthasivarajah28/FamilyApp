package com.example.family_wallet;

import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Bundle;
import android.widget.CompoundButton;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import android.widget.Switch;

import androidx.appcompat.app.AppCompatActivity;

public class NotificationSettingsActivity extends BaseActivity {

    // UI Components
    private TextView backButton;
    private TextView titleTextView;

    // Notification switches
    private Switch switchTransactionAlerts;
    private Switch switchBudgetAlerts;
    private Switch switchBillReminders;
    private Switch switchSavingsGoals;
    private Switch switchWeeklyReports;
    private Switch switchPromotional;
    private Switch switchSound;
    private Switch switchVibration;
    private Switch switchAppUpdates;

    // Frequency cards
    private LinearLayout cardDaily, cardWeekly, cardBiWeekly, cardMonthly;

    private SharedPreferences preferences;
    private static final String PREFS_NAME = "NotificationPrefs";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_notification_settings);

        initializeViews();
        setupClickListeners();
        loadSavedPreferences();
    }

    private void initializeViews() {
        backButton = findViewById(R.id.back_button);
        titleTextView = findViewById(R.id.title_text_view);

        // Initialize all switches
        switchTransactionAlerts = findViewById(R.id.switch_transaction_alerts);
        switchBudgetAlerts = findViewById(R.id.switch_budget_alerts);
        switchBillReminders = findViewById(R.id.switch_bill_reminders);
        switchSavingsGoals = findViewById(R.id.switch_savings_goals);
        switchWeeklyReports = findViewById(R.id.switch_weekly_reports);
        switchPromotional = findViewById(R.id.switch_promotional);
        switchSound = findViewById(R.id.switch_sound);
        switchVibration = findViewById(R.id.switch_vibration);
        switchAppUpdates = findViewById(R.id.switch_app_updates);

        // Frequency cards
        cardDaily = findViewById(R.id.card_daily);
        cardWeekly = findViewById(R.id.card_weekly);
        cardBiWeekly = findViewById(R.id.card_biweekly);
        cardMonthly = findViewById(R.id.card_monthly);

        preferences = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
    }

    private void setupClickListeners() {
        backButton.setOnClickListener(v -> onBackPressed());

        // Set up switch listeners
        setupSwitchListener(switchTransactionAlerts, "transaction_alerts");
        setupSwitchListener(switchBudgetAlerts, "budget_alerts");
        setupSwitchListener(switchBillReminders, "bill_reminders");
        setupSwitchListener(switchSavingsGoals, "savings_goals");
        setupSwitchListener(switchWeeklyReports, "weekly_reports");
        setupSwitchListener(switchPromotional, "promotional");
        setupSwitchListener(switchSound, "sound");
        setupSwitchListener(switchVibration, "vibration");
        setupSwitchListener(switchAppUpdates, "app_updates");

        // Frequency selection
        cardDaily.setOnClickListener(v -> selectFrequency("daily", cardDaily));
        cardWeekly.setOnClickListener(v -> selectFrequency("weekly", cardWeekly));
        cardBiWeekly.setOnClickListener(v -> selectFrequency("biweekly", cardBiWeekly));
        cardMonthly.setOnClickListener(v -> selectFrequency("monthly", cardMonthly));
    }

    private void setupSwitchListener(Switch switchView, String key) {
        switchView.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                preferences.edit().putBoolean(key, isChecked).apply();
                if (isChecked) {
                    Toast.makeText(NotificationSettingsActivity.this,
                            key.replace("_", " ") + " enabled", Toast.LENGTH_SHORT).show();
                }
            }
        });
    }

    private void selectFrequency(String frequency, LinearLayout selectedCard) {
        // Reset all cards
        cardDaily.setBackgroundResource(android.R.drawable.editbox_background_normal);
        cardWeekly.setBackgroundResource(android.R.drawable.editbox_background_normal);
        cardBiWeekly.setBackgroundResource(android.R.drawable.editbox_background_normal);
        cardMonthly.setBackgroundResource(android.R.drawable.editbox_background_normal);

        // Highlight selected card
        selectedCard.setBackgroundColor(Color.parseColor("#E3F2FD"));

        // Save preference
        preferences.edit().putString("report_frequency", frequency).apply();
        Toast.makeText(this, "Reports will be sent " + frequency, Toast.LENGTH_SHORT).show();
    }

    private void loadSavedPreferences() {
        // Load switch states
        switchTransactionAlerts.setChecked(preferences.getBoolean("transaction_alerts", true));
        switchBudgetAlerts.setChecked(preferences.getBoolean("budget_alerts", true));
        switchBillReminders.setChecked(preferences.getBoolean("bill_reminders", true));
        switchSavingsGoals.setChecked(preferences.getBoolean("savings_goals", true));
        switchWeeklyReports.setChecked(preferences.getBoolean("weekly_reports", false));
        switchPromotional.setChecked(preferences.getBoolean("promotional", false));
        switchSound.setChecked(preferences.getBoolean("sound", true));
        switchVibration.setChecked(preferences.getBoolean("vibration", true));
        switchAppUpdates.setChecked(preferences.getBoolean("app_updates", true));

        // Load frequency selection
        String frequency = preferences.getString("report_frequency", "weekly");
        switch (frequency) {
            case "daily":
                selectFrequency("daily", cardDaily);
                break;
            case "weekly":
                selectFrequency("weekly", cardWeekly);
                break;
            case "biweekly":
                selectFrequency("biweekly", cardBiWeekly);
                break;
            case "monthly":
                selectFrequency("monthly", cardMonthly);
                break;
        }
    }

    @Override
    public void onBackPressed() {
        super.onBackPressed();
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
    }
}
package com.example.family_wallet;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;
import android.widget.CompoundButton;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.biometric.BiometricManager;
import androidx.biometric.BiometricPrompt;
import androidx.core.content.ContextCompat;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.switchmaterial.SwitchMaterial;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executor;

public class SecurityActivity extends BaseActivity {

    // UI Components
    private ImageView backButton;

    // Security Status
    private TextView securityStatus, securityScore, currentDevice, autoLockValue;
    private TextView twoFactorStatusText; // 2FA status text

    // Cards
    private android.widget.LinearLayout changePasswordCard, twoFactorCard, securityQuestionsCard;
    private android.widget.LinearLayout appLockCard, biometricCard, autoLockCard;

    // Switches
    private SwitchMaterial twoFactorSwitch, appLockSwitch, biometricSwitch;
    private SwitchMaterial emailAlertsSwitch, suspiciousActivitySwitch, newDeviceSwitch;

    // Firebase
    private FirebaseAuth mAuth;
    private FirebaseFirestore db;
    private FirebaseUser currentUser;

    // SharedPreferences
    private SharedPreferences securityPrefs;

    // Constants
    private static final String SECURITY_PREFS = "SecurityPrefs";
    private static final String KEY_TWO_FACTOR = "two_factor_enabled";
    private static final String KEY_TWO_FACTOR_SETUP = "two_factor_setup_completed";
    private static final String KEY_TWO_FACTOR_EMAIL = "two_factor_email";
    private static final String KEY_TWO_FACTOR_PHONE = "two_factor_phone";
    private static final String KEY_APP_LOCK = "app_lock_enabled";
    private static final String KEY_BIOMETRIC = "biometric_enabled";
    private static final String KEY_EMAIL_ALERTS = "email_alerts";
    private static final String KEY_SUSPICIOUS_ALERTS = "suspicious_alerts";
    private static final String KEY_NEW_DEVICE_ALERTS = "new_device_alerts";
    private static final String KEY_AUTO_LOCK = "auto_lock_time";

    // Security Questions Constants
    private static final String KEY_SECURITY_QUESTIONS_SETUP = "security_questions_setup";
    private static final String KEY_SECURITY_QUESTION1 = "security_question1";
    private static final String KEY_SECURITY_ANSWER1 = "security_answer1";
    private static final String KEY_SECURITY_QUESTION2 = "security_question2";
    private static final String KEY_SECURITY_ANSWER2 = "security_answer2";
    private static final String KEY_SECURITY_QUESTION3 = "security_question3";
    private static final String KEY_SECURITY_ANSWER3 = "security_answer3";

    // Biometric
    private Executor executor;
    private BiometricPrompt biometricPrompt;
    private BiometricPrompt.PromptInfo promptInfo;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_security);

        // Initialize Firebase
        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();
        currentUser = mAuth.getCurrentUser();

        // Initialize SharedPreferences
        securityPrefs = getSharedPreferences(SECURITY_PREFS, MODE_PRIVATE);

        // Initialize UI
        initializeViews();
        setupClickListeners();
        loadSecuritySettings();
        checkBiometricAvailability();
        setupCurrentDeviceInfo();
    }

    private void initializeViews() {
        // Header
        backButton = findViewById(R.id.back_button);

        // Security Status
        securityStatus = findViewById(R.id.security_status);
        securityScore = findViewById(R.id.security_score);
        currentDevice = findViewById(R.id.current_device);
        autoLockValue = findViewById(R.id.auto_lock_value);

        // 2FA Status Text
        twoFactorStatusText = findViewById(R.id.two_factor_status_text);

        // Account Protection Cards
        changePasswordCard = findViewById(R.id.change_password_card);
        twoFactorCard = findViewById(R.id.two_factor_card);
        securityQuestionsCard = findViewById(R.id.security_questions_card);

        // App Security Cards
        appLockCard = findViewById(R.id.app_lock_card);
        biometricCard = findViewById(R.id.biometric_card);
        autoLockCard = findViewById(R.id.auto_lock_card);

        // Switches
        twoFactorSwitch = findViewById(R.id.two_factor_switch);
        appLockSwitch = findViewById(R.id.app_lock_switch);
        biometricSwitch = findViewById(R.id.biometric_switch);
        emailAlertsSwitch = findViewById(R.id.email_alerts_switch);
        suspiciousActivitySwitch = findViewById(R.id.suspicious_activity_switch);
        newDeviceSwitch = findViewById(R.id.new_device_switch);
    }

    private void setupClickListeners() {
        // Back button
        backButton.setOnClickListener(v -> onBackPressed());

        // Account Protection
        changePasswordCard.setOnClickListener(v -> navigateToChangePassword());
        twoFactorCard.setOnClickListener(v -> showTwoFactorOptions());
        twoFactorSwitch.setOnCheckedChangeListener(this::onTwoFactorChanged);
        securityQuestionsCard.setOnClickListener(v -> showSecurityQuestionsDialog());

        // App Security
        appLockSwitch.setOnCheckedChangeListener(this::onAppLockChanged);
        biometricSwitch.setOnCheckedChangeListener(this::onBiometricChanged);
        autoLockCard.setOnClickListener(v -> showAutoLockDialog());

        // Security Alerts
        emailAlertsSwitch.setOnCheckedChangeListener((buttonView, isChecked) ->
                saveSetting(KEY_EMAIL_ALERTS, isChecked));
        suspiciousActivitySwitch.setOnCheckedChangeListener((buttonView, isChecked) ->
                saveSetting(KEY_SUSPICIOUS_ALERTS, isChecked));
        newDeviceSwitch.setOnCheckedChangeListener((buttonView, isChecked) ->
                saveSetting(KEY_NEW_DEVICE_ALERTS, isChecked));
    }

    private void loadSecuritySettings() {
        // Load settings from SharedPreferences
        twoFactorSwitch.setChecked(securityPrefs.getBoolean(KEY_TWO_FACTOR, false));
        appLockSwitch.setChecked(securityPrefs.getBoolean(KEY_APP_LOCK, false));
        biometricSwitch.setChecked(securityPrefs.getBoolean(KEY_BIOMETRIC, false));
        emailAlertsSwitch.setChecked(securityPrefs.getBoolean(KEY_EMAIL_ALERTS, true));
        suspiciousActivitySwitch.setChecked(securityPrefs.getBoolean(KEY_SUSPICIOUS_ALERTS, true));
        newDeviceSwitch.setChecked(securityPrefs.getBoolean(KEY_NEW_DEVICE_ALERTS, true));

        String autoLockTime = securityPrefs.getString(KEY_AUTO_LOCK, "Immediately");
        autoLockValue.setText(autoLockTime);

        // Load 2FA status
        updateTwoFactorStatus();

        // Calculate security score
        calculateSecurityScore();
    }

    private void calculateSecurityScore() {
        int score = 0;
        int maxScore = 120; // Increased max score for new features

        // Check security factors
        if (twoFactorSwitch.isChecked()) score += 30;
        if (appLockSwitch.isChecked()) score += 20;
        if (biometricSwitch.isChecked()) score += 20;
        if (emailAlertsSwitch.isChecked()) score += 10;
        if (suspiciousActivitySwitch.isChecked()) score += 10;
        if (newDeviceSwitch.isChecked()) score += 10;

        // Add security questions score
        if (securityPrefs.getBoolean(KEY_SECURITY_QUESTIONS_SETUP, false)) {
            score += 20; // Security questions add 20 points
        }

        // Update security status and score (normalize to 100%)
        int normalizedScore = (score * 100) / maxScore;
        securityScore.setText(normalizedScore + "%");

        if (normalizedScore >= 80) {
            securityStatus.setText("Excellent");
            securityStatus.setTextColor(getResources().getColor(R.color.success));
        } else if (normalizedScore >= 60) {
            securityStatus.setText("Good");
            securityStatus.setTextColor(getResources().getColor(R.color.success));
        } else if (normalizedScore >= 40) {
            securityStatus.setText("Fair");
            securityStatus.setTextColor(getResources().getColor(R.color.warning));
        } else {
            securityStatus.setText("Weak");
            securityStatus.setTextColor(getResources().getColor(R.color.error));
        }
    }

    private void checkBiometricAvailability() {
        BiometricManager biometricManager = BiometricManager.from(this);
        switch (biometricManager.canAuthenticate()) {
            case BiometricManager.BIOMETRIC_SUCCESS:
                // Biometric is available
                biometricCard.setEnabled(true);
                break;
            case BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE:
                biometricCard.setEnabled(false);
                biometricSwitch.setEnabled(false);
                Toast.makeText(this, "No biometric hardware available", Toast.LENGTH_SHORT).show();
                break;
            case BiometricManager.BIOMETRIC_ERROR_HW_UNAVAILABLE:
                biometricCard.setEnabled(false);
                biometricSwitch.setEnabled(false);
                Toast.makeText(this, "Biometric hardware unavailable", Toast.LENGTH_SHORT).show();
                break;
            case BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED:
                biometricCard.setEnabled(true);
                biometricSwitch.setEnabled(false);
                Toast.makeText(this, "No biometric enrolled", Toast.LENGTH_SHORT).show();
                break;
        }
    }

    private void setupCurrentDeviceInfo() {
        String deviceName = Build.MANUFACTURER + " " + Build.MODEL;
        String androidVersion = "Android " + Build.VERSION.RELEASE;
        currentDevice.setText(deviceName + " • " + androidVersion);
    }

    private void navigateToChangePassword() {
        Intent intent = new Intent(SecurityActivity.this, ChangePasswordActivity.class);
        startActivity(intent);
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
    }

    // ==================== SECURITY QUESTIONS METHODS ====================

    private void showSecurityQuestionsDialog() {
        String currentLanguage = getCurrentLanguageCode();

        boolean isSetupCompleted = securityPrefs.getBoolean(KEY_SECURITY_QUESTIONS_SETUP, false);

        String title, setupBtn, viewBtn, resetBtn, cancel;

        if (currentLanguage.equals("ta")) {
            title = "பாதுகாப்பு கேள்விகள்";
            setupBtn = "கேள்விகளை அமைக்கவும்";
            viewBtn = "கேள்விகளைக் காண்க";
            resetBtn = "கேள்விகளை மீட்டமைக்கவும்";
            cancel = "ரத்து செய்";
        } else {
            title = "Security Questions";
            setupBtn = "Setup Questions";
            viewBtn = "View Questions";
            resetBtn = "Reset Questions";
            cancel = "Cancel";
        }

        List<String> options = new ArrayList<>();

        if (!isSetupCompleted) {
            options.add(setupBtn);
        } else {
            options.add(viewBtn);
            options.add(resetBtn);
        }

        new MaterialAlertDialogBuilder(this)
                .setTitle(title)
                .setItems(options.toArray(new String[0]), (dialog, which) -> {
                    String selected = options.get(which);
                    if (currentLanguage.equals("ta")) {
                        if (selected.equals("கேள்விகளை அமைக்கவும்")) {
                            setupSecurityQuestions();
                        } else if (selected.equals("கேள்விகளைக் காண்க")) {
                            viewSecurityQuestions();
                        } else if (selected.equals("கேள்விகளை மீட்டமைக்கவும்")) {
                            resetSecurityQuestions();
                        }
                    } else {
                        if (selected.equals("Setup Questions")) {
                            setupSecurityQuestions();
                        } else if (selected.equals("View Questions")) {
                            viewSecurityQuestions();
                        } else if (selected.equals("Reset Questions")) {
                            resetSecurityQuestions();
                        }
                    }
                })
                .setNegativeButton(cancel, null)
                .show();
    }

    private void setupSecurityQuestions() {
        String currentLanguage = getCurrentLanguageCode();

        String title, message, continueBtn, cancel;

        if (currentLanguage.equals("ta")) {
            title = "பாதுகாப்பு கேள்விகள் அமைப்பு";
            message = "கணக்கு மீட்டமைப்புக்கு உதவும் 3 பாதுகாப்பு கேள்விகளைத் தேர்ந்தெடுத்து பதிலளிக்கவும். இவை முக்கியமானவை!";
            continueBtn = "தொடரவும்";
            cancel = "ரத்து செய்";
        } else {
            title = "Setup Security Questions";
            message = "Choose and answer 3 security questions that will help with account recovery. These are important!";
            continueBtn = "Continue";
            cancel = "Cancel";
        }

        new MaterialAlertDialogBuilder(this)
                .setTitle(title)
                .setMessage(message)
                .setPositiveButton(continueBtn, (dialog, which) -> {
                    showQuestionSelectionDialog(1);
                })
                .setNegativeButton(cancel, null)
                .show();
    }

    private void showQuestionSelectionDialog(int questionNumber) {
        String currentLanguage = getCurrentLanguageCode();

        String title, hint, confirmBtn, cancel;

        if (currentLanguage.equals("ta")) {
            title = "கேள்வி " + questionNumber + " தேர்ந்தெடுக்கவும்";
            hint = "பதில்";
            confirmBtn = "சேமிக்கவும்";
            cancel = "ரத்து செய்";
        } else {
            title = "Select Question " + questionNumber;
            hint = "Your answer";
            confirmBtn = "Save";
            cancel = "Cancel";
        }

        // Common security questions
        String[] questionsTamil = {
                "உங்கள் முதல் பெட்டியின் பெயர் என்ன?",
                "உங்கள் தாயின் கன்னிப் பெயர் என்ன?",
                "உங்களுக்கு பிடித்தமான விலங்கு எது?",
                "உங்களுக்கு பிடித்தமான நிறம் எது?",
                "உங்கள் முதல் பள்ளியின் பெயர் என்ன?",
                "உங்கள் முதல் ஆசிரியரின் பெயர் என்ன?",
                "உங்கள் பிடித்தமான விளையாட்டு என்ன?",
                "உங்கள் பிடித்தமான உணவு என்ன?",
                "உங்கள் பிடித்தமான திரைப்படம் என்ன?",
                "உங்கள் பிடித்தமான இடம் எது?"
        };

        String[] questionsEnglish = {
                "What is your first pet's name?",
                "What is your mother's maiden name?",
                "What is your favorite animal?",
                "What is your favorite color?",
                "What was your first school name?",
                "What was your first teacher's name?",
                "What is your favorite sport?",
                "What is your favorite food?",
                "What is your favorite movie?",
                "What is your favorite place?"
        };

        String[] questions = currentLanguage.equals("ta") ? questionsTamil : questionsEnglish;

        // Get already selected questions to avoid duplicates
        String existingQuestion1 = securityPrefs.getString(KEY_SECURITY_QUESTION1, "");
        String existingQuestion2 = securityPrefs.getString(KEY_SECURITY_QUESTION2, "");

        // Filter out already selected questions
        List<String> availableQuestions = new ArrayList<>();
        for (String question : questions) {
            if (!question.equals(existingQuestion1) && !question.equals(existingQuestion2)) {
                availableQuestions.add(question);
            }
        }

        if (availableQuestions.isEmpty()) {
            availableQuestions.addAll(java.util.Arrays.asList(questions));
        }

        new MaterialAlertDialogBuilder(this)
                .setTitle(title)
                .setSingleChoiceItems(availableQuestions.toArray(new String[0]), 0, null)
                .setPositiveButton(confirmBtn, (dialog, which) -> {
                    int selectedPosition = ((androidx.appcompat.app.AlertDialog) dialog).getListView().getCheckedItemPosition();
                    if (selectedPosition >= 0) {
                        String selectedQuestion = availableQuestions.get(selectedPosition);
                        showAnswerInputDialog(questionNumber, selectedQuestion);
                    }
                })
                .setNegativeButton(cancel, null)
                .show();
    }

    private void showAnswerInputDialog(int questionNumber, String question) {
        String currentLanguage = getCurrentLanguageCode();

        String title, hint, saveBtn, cancel;

        if (currentLanguage.equals("ta")) {
            title = "கேள்விக்கு பதிலளிக்கவும்";
            hint = "உங்கள் பதில்";
            saveBtn = "சேமிக்கவும்";
            cancel = "ரத்து செய்";
        } else {
            title = "Answer the Question";
            hint = "Your answer";
            saveBtn = "Save";
            cancel = "Cancel";
        }

        androidx.appcompat.app.AlertDialog.Builder builder = new androidx.appcompat.app.AlertDialog.Builder(this);
        builder.setTitle(title);
        builder.setMessage(question);

        final android.widget.EditText input = new android.widget.EditText(this);
        input.setHint(hint);
        builder.setView(input);

        builder.setPositiveButton(saveBtn, (dialog, which) -> {
            String answer = input.getText().toString().trim();
            if (answer.isEmpty()) {
                if (currentLanguage.equals("ta")) {
                    Toast.makeText(this, "பதிலை உள்ளிடவும்", Toast.LENGTH_SHORT).show();
                } else {
                    Toast.makeText(this, "Please enter an answer", Toast.LENGTH_SHORT).show();
                }
                return;
            }

            saveSecurityQuestion(questionNumber, question, answer);

            if (questionNumber < 3) {
                showQuestionSelectionDialog(questionNumber + 1);
            } else {
                completeSecurityQuestionsSetup();
            }
        });

        builder.setNegativeButton(cancel, (dialog, which) -> dialog.cancel());
        builder.show();
    }

    private void saveSecurityQuestion(int questionNumber, String question, String answer) {
        String questionKey, answerKey;

        switch (questionNumber) {
            case 1:
                questionKey = KEY_SECURITY_QUESTION1;
                answerKey = KEY_SECURITY_ANSWER1;
                break;
            case 2:
                questionKey = KEY_SECURITY_QUESTION2;
                answerKey = KEY_SECURITY_ANSWER2;
                break;
            case 3:
                questionKey = KEY_SECURITY_QUESTION3;
                answerKey = KEY_SECURITY_ANSWER3;
                break;
            default:
                return;
        }

        securityPrefs.edit()
                .putString(questionKey, question)
                .putString(answerKey, answer)
                .apply();
    }

    private void completeSecurityQuestionsSetup() {
        securityPrefs.edit()
                .putBoolean(KEY_SECURITY_QUESTIONS_SETUP, true)
                .apply();

        String currentLanguage = getCurrentLanguageCode();
        if (currentLanguage.equals("ta")) {
            Toast.makeText(this, "பாதுகாப்பு கேள்விகள் வெற்றிகரமாக அமைக்கப்பட்டன", Toast.LENGTH_SHORT).show();
        } else {
            Toast.makeText(this, "Security questions setup completed successfully", Toast.LENGTH_SHORT).show();
        }

        calculateSecurityScore();

        // Save to Firestore
        if (currentUser != null) {
            saveSecurityQuestionsToFirestore();
        }
    }

    private void viewSecurityQuestions() {
        String currentLanguage = getCurrentLanguageCode();

        String question1 = securityPrefs.getString(KEY_SECURITY_QUESTION1, "");
        String question2 = securityPrefs.getString(KEY_SECURITY_QUESTION2, "");
        String question3 = securityPrefs.getString(KEY_SECURITY_QUESTION3, "");

        StringBuilder message = new StringBuilder();

        if (currentLanguage.equals("ta")) {
            message.append("உங்கள் பாதுகாப்பு கேள்விகள்:\n\n");
        } else {
            message.append("Your Security Questions:\n\n");
        }

        if (!question1.isEmpty()) {
            message.append("1. ").append(question1).append("\n");
        }
        if (!question2.isEmpty()) {
            message.append("2. ").append(question2).append("\n");
        }
        if (!question3.isEmpty()) {
            message.append("3. ").append(question3).append("\n");
        }

        String title, okBtn;

        if (currentLanguage.equals("ta")) {
            title = "பாதுகாப்பு கேள்விகள்";
            okBtn = "சரி";
        } else {
            title = "Security Questions";
            okBtn = "OK";
        }

        new MaterialAlertDialogBuilder(this)
                .setTitle(title)
                .setMessage(message.toString())
                .setPositiveButton(okBtn, null)
                .show();
    }

    private void resetSecurityQuestions() {
        String currentLanguage = getCurrentLanguageCode();

        String title, message, resetBtn, cancel;

        if (currentLanguage.equals("ta")) {
            title = "கேள்விகளை மீட்டமைக்கவும்";
            message = "அனைத்து பாதுகாப்பு கேள்விகளையும் மீட்டமைக்க விரும்புகிறீர்களா? இதற்கு பதில்களை நீங்கள் நினைவில் கொள்ள வேண்டும்.";
            resetBtn = "மீட்டமைக்கவும்";
            cancel = "ரத்து செய்";
        } else {
            title = "Reset Security Questions";
            message = "Are you sure you want to reset all security questions? You will need to remember new answers.";
            resetBtn = "Reset";
            cancel = "Cancel";
        }

        new MaterialAlertDialogBuilder(this)
                .setTitle(title)
                .setMessage(message)
                .setPositiveButton(resetBtn, (dialog, which) -> {
                    // Clear all security questions
                    securityPrefs.edit()
                            .remove(KEY_SECURITY_QUESTIONS_SETUP)
                            .remove(KEY_SECURITY_QUESTION1)
                            .remove(KEY_SECURITY_ANSWER1)
                            .remove(KEY_SECURITY_QUESTION2)
                            .remove(KEY_SECURITY_ANSWER2)
                            .remove(KEY_SECURITY_QUESTION3)
                            .remove(KEY_SECURITY_ANSWER3)
                            .apply();

                    if (currentLanguage.equals("ta")) {
                        Toast.makeText(this, "பாதுகாப்பு கேள்விகள் மீட்டமைக்கப்பட்டன", Toast.LENGTH_SHORT).show();
                    } else {
                        Toast.makeText(this, "Security questions reset successfully", Toast.LENGTH_SHORT).show();
                    }

                    calculateSecurityScore();

                    // Update Firestore
                    if (currentUser != null) {
                        saveSecurityQuestionsToFirestore();
                    }
                })
                .setNegativeButton(cancel, null)
                .show();
    }

    private void saveSecurityQuestionsToFirestore() {
        boolean isSetup = securityPrefs.getBoolean(KEY_SECURITY_QUESTIONS_SETUP, false);

        Map<String, Object> updates = new HashMap<>();
        updates.put("securityQuestionsSetup", isSetup);

        if (isSetup) {
            String question1 = securityPrefs.getString(KEY_SECURITY_QUESTION1, "");
            String answer1 = securityPrefs.getString(KEY_SECURITY_ANSWER1, "");
            String question2 = securityPrefs.getString(KEY_SECURITY_QUESTION2, "");
            String answer2 = securityPrefs.getString(KEY_SECURITY_ANSWER2, "");
            String question3 = securityPrefs.getString(KEY_SECURITY_QUESTION3, "");
            String answer3 = securityPrefs.getString(KEY_SECURITY_ANSWER3, "");

            // Save questions (but hash the answers for security)
            updates.put("securityQuestion1", question1);
            updates.put("securityQuestion2", question2);
            updates.put("securityQuestion3", question3);

            // In a real app, you should hash the answers before saving
            updates.put("securityAnswer1Hash", hashAnswer(answer1));
            updates.put("securityAnswer2Hash", hashAnswer(answer2));
            updates.put("securityAnswer3Hash", hashAnswer(answer3));
        }

        updates.put("securityQuestionsUpdated", System.currentTimeMillis());

        db.collection("users")
                .document(currentUser.getUid())
                .update(updates)
                .addOnSuccessListener(aVoid -> {
                    Log.i("SecurityActivity", "Security questions saved to Firestore");
                })
                .addOnFailureListener(e -> {
                    Log.e("SecurityActivity", "Failed to save security questions: " + e.getMessage());
                });
    }

    private String hashAnswer(String answer) {
        // In a real app, use proper hashing (SHA-256)
        try {
            java.security.MessageDigest digest = java.security.MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(answer.getBytes("UTF-8"));
            StringBuilder hexString = new StringBuilder();
            for (byte b : hash) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) hexString.append('0');
                hexString.append(hex);
            }
            return hexString.toString();
        } catch (Exception e) {
            return Integer.toString(answer.hashCode());
        }
    }

    // ==================== VERIFY SECURITY QUESTIONS METHOD ====================

    public boolean verifySecurityQuestions() {
        String currentLanguage = getCurrentLanguageCode();

        String question1 = securityPrefs.getString(KEY_SECURITY_QUESTION1, "");
        String answer1 = securityPrefs.getString(KEY_SECURITY_ANSWER1, "");

        if (question1.isEmpty() || answer1.isEmpty()) {
            return false;
        }

        androidx.appcompat.app.AlertDialog.Builder builder = new androidx.appcompat.app.AlertDialog.Builder(this);

        String title, hint, verifyBtn, cancel;

        if (currentLanguage.equals("ta")) {
            title = "பாதுகாப்பு சரிபார்ப்பு";
            hint = "பதில்";
            verifyBtn = "சரிபார்க்கவும்";
            cancel = "ரத்து செய்";
        } else {
            title = "Security Verification";
            hint = "Your answer";
            verifyBtn = "Verify";
            cancel = "Cancel";
        }

        builder.setTitle(title);
        builder.setMessage(question1);

        final android.widget.EditText input = new android.widget.EditText(this);
        input.setHint(hint);
        builder.setView(input);

        final boolean[] verificationResult = {false};

        builder.setPositiveButton(verifyBtn, (dialog, which) -> {
            String userAnswer = input.getText().toString().trim();
            if (userAnswer.equalsIgnoreCase(answer1)) {
                verificationResult[0] = true;
                if (currentLanguage.equals("ta")) {
                    Toast.makeText(this, "சரிபார்ப்பு வெற்றிகரமானது", Toast.LENGTH_SHORT).show();
                } else {
                    Toast.makeText(this, "Verification successful", Toast.LENGTH_SHORT).show();
                }
            } else {
                if (currentLanguage.equals("ta")) {
                    Toast.makeText(this, "தவறான பதில்", Toast.LENGTH_SHORT).show();
                } else {
                    Toast.makeText(this, "Incorrect answer", Toast.LENGTH_SHORT).show();
                }
            }
        });

        builder.setNegativeButton(cancel, (dialog, which) -> dialog.cancel());

        builder.show();

        return verificationResult[0];
    }

    // ==================== TWO-FACTOR AUTHENTICATION METHODS ====================

    private void onTwoFactorChanged(CompoundButton buttonView, boolean isChecked) {
        saveSetting(KEY_TWO_FACTOR, isChecked);
        calculateSecurityScore();

        if (isChecked) {
            showTwoFactorSetupDialog();
        } else {
            // Clear 2FA settings
            securityPrefs.edit()
                    .putBoolean(KEY_TWO_FACTOR_SETUP, false)
                    .remove(KEY_TWO_FACTOR_EMAIL)
                    .remove(KEY_TWO_FACTOR_PHONE)
                    .apply();

            updateTwoFactorStatus();

            String currentLanguage = getCurrentLanguageCode();
            if (currentLanguage.equals("ta")) {
                Toast.makeText(this, "இரண்டு காரணி அங்கீகாரம் முடக்கப்பட்டது", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, "Two-factor authentication disabled", Toast.LENGTH_SHORT).show();
            }

            // Save to Firestore if user is logged in
            if (currentUser != null) {
                saveTwoFactorToFirestore(false, false);
            }
        }
    }

    private void updateTwoFactorStatus() {
        boolean isEnabled = securityPrefs.getBoolean(KEY_TWO_FACTOR, false);
        boolean setupCompleted = securityPrefs.getBoolean(KEY_TWO_FACTOR_SETUP, false);
        String email = securityPrefs.getString(KEY_TWO_FACTOR_EMAIL, "");
        String phone = securityPrefs.getString(KEY_TWO_FACTOR_PHONE, "");

        String currentLanguage = getCurrentLanguageCode();

        if (!isEnabled) {
            if (currentLanguage.equals("ta")) {
                twoFactorStatusText.setText("முடக்கப்பட்டது - கூடுதல் பாதுகாப்பு அடுக்கு இல்லை");
            } else {
                twoFactorStatusText.setText("Disabled - No extra security layer");
            }
        } else if (isEnabled && !setupCompleted) {
            if (currentLanguage.equals("ta")) {
                twoFactorStatusText.setText("இயக்கப்பட்டது - அமைப்பு முடிக்கப்படவில்லை");
            } else {
                twoFactorStatusText.setText("Enabled - Setup not completed");
            }
        } else if (isEnabled && setupCompleted) {
            if (!email.isEmpty()) {
                if (currentLanguage.equals("ta")) {
                    twoFactorStatusText.setText("இயங்குகிறது - மின்னஞ்சல்: " + maskEmail(email));
                } else {
                    twoFactorStatusText.setText("Active via Email: " + maskEmail(email));
                }
            } else if (!phone.isEmpty()) {
                if (currentLanguage.equals("ta")) {
                    twoFactorStatusText.setText("இயங்குகிறது - SMS: " + maskPhone(phone));
                } else {
                    twoFactorStatusText.setText("Active via SMS: " + maskPhone(phone));
                }
            } else {
                if (currentLanguage.equals("ta")) {
                    twoFactorStatusText.setText("இயங்குகிறது - முறை அமைக்கப்படவில்லை");
                } else {
                    twoFactorStatusText.setText("Active - No method configured");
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

        if (username.length() <= 2) {
            return username + "@" + domain;
        }

        String maskedUsername = username.charAt(0) + "***" + username.charAt(username.length() - 1);
        return maskedUsername + "@" + domain;
    }

    private String maskPhone(String phone) {
        if (phone == null || phone.isEmpty()) return "";
        if (phone.length() <= 4) return phone;

        return "***-***-" + phone.substring(phone.length() - 4);
    }

    // Get current language code method
    public String getCurrentLanguageCode() {
        SharedPreferences prefs = getSharedPreferences("AppLanguage", MODE_PRIVATE);
        return prefs.getString("language_code", "en"); // Default to English
    }

    private void showTwoFactorOptions() {
        boolean isEnabled = twoFactorSwitch.isChecked();
        String currentLanguage = getCurrentLanguageCode();

        String title, method1, method2, viewStatus, disable, cancel;

        if (currentLanguage.equals("ta")) {
            title = "இரண்டு காரணி அங்கீகாரம்";
            method1 = "மின்னஞ்சல் மூலம் அமைக்கவும்";
            method2 = "SMS மூலம் அமைக்கவும்";
            viewStatus = "தற்போதைய நிலையைக் காண்க";
            disable = "2FA முடக்கு";
            cancel = "ரத்து செய்";
        } else {
            title = "Two-Factor Authentication";
            method1 = "Set up via Email";
            method2 = "Set up via SMS";
            viewStatus = "View Current Status";
            disable = "Disable 2FA";
            cancel = "Cancel";
        }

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
                    String selected = options.get(which);
                    if (currentLanguage.equals("ta")) {
                        if (selected.equals("மின்னஞ்சல் மூலம் அமைக்கவும்")) {
                            setupTwoFactorViaEmail();
                        } else if (selected.equals("SMS மூலம் அமைக்கவும்")) {
                            setupTwoFactorViaSMS();
                        } else if (selected.equals("தற்போதைய நிலையைக் காண்க")) {
                            showTwoFactorStatusDialog();
                        } else if (selected.equals("2FA முடக்கு")) {
                            disableTwoFactorAuthentication();
                        }
                    } else {
                        if (selected.equals("Set up via Email")) {
                            setupTwoFactorViaEmail();
                        } else if (selected.equals("Set up via SMS")) {
                            setupTwoFactorViaSMS();
                        } else if (selected.equals("View Current Status")) {
                            showTwoFactorStatusDialog();
                        } else if (selected.equals("Disable 2FA")) {
                            disableTwoFactorAuthentication();
                        }
                    }
                })
                .setNegativeButton(cancel, null)
                .show();
    }

    private void showTwoFactorSetupDialog() {
        String currentLanguage = getCurrentLanguageCode();

        String title, message, emailBtn, smsBtn, laterBtn;

        if (currentLanguage.equals("ta")) {
            title = "இரண்டு காரணி அங்கீகாரத்தை இயக்கு";
            message = "இரண்டு காரணி அங்கீகாரம் உங்கள் கணக்குக்கு கூடுதல் பாதுகாப்பு அடுக்கைச் சேர்க்கிறது. அமைப்பு முறையைத் தேர்ந்தெடுக்கவும்:";
            emailBtn = "மின்னஞ்சல் மூலம் அமைக்கவும்";
            smsBtn = "SMS மூலம் அமைக்கவும்";
            laterBtn = "பின்னர் அமைக்கவும்";
        } else {
            title = "Enable Two-Factor Authentication";
            message = "Two-factor authentication adds an extra layer of security to your account. Choose a setup method:";
            emailBtn = "Set up via Email";
            smsBtn = "Set up via SMS";
            laterBtn = "Setup Later";
        }

        new MaterialAlertDialogBuilder(this)
                .setTitle(title)
                .setMessage(message)
                .setPositiveButton(emailBtn, (dialog, which) -> {
                    setupTwoFactorViaEmail();
                })
                .setNeutralButton(smsBtn, (dialog, which) -> {
                    setupTwoFactorViaSMS();
                })
                .setNegativeButton(laterBtn, (dialog, which) -> {
                    // Keep switch on but mark as not completed
                    twoFactorSwitch.setChecked(true);
                    securityPrefs.edit()
                            .putBoolean(KEY_TWO_FACTOR, true)
                            .putBoolean(KEY_TWO_FACTOR_SETUP, false)
                            .apply();

                    updateTwoFactorStatus();
                    calculateSecurityScore();

                    if (currentLanguage.equals("ta")) {
                        Toast.makeText(this, "இரண்டு காரணி இயக்கப்பட்டது, ஆனால் அமைப்பு நிலுவையில் உள்ளது", Toast.LENGTH_SHORT).show();
                    } else {
                        Toast.makeText(this, "Two-factor enabled but setup pending", Toast.LENGTH_SHORT).show();
                    }
                })
                .show();
    }

    private void setupTwoFactorViaEmail() {
        String currentEmail = currentUser != null ? currentUser.getEmail() : "";
        String currentLanguage = getCurrentLanguageCode();

        String title, message, confirmBtn, changeEmail, cancel;

        if (currentLanguage.equals("ta")) {
            title = "மின்னஞ்சல் மூலம் 2FA அமைக்கவும்";
            message = "உள்நுழைவிற்கான சரிபார்ப்பு குறியீடுகளை உங்கள் மின்னஞ்சலுக்கு அனுப்புவோம். தற்போதைய மின்னஞ்சல்: " + currentEmail;
            confirmBtn = "உறுதிப்படுத்தி இயக்கு";
            changeEmail = "முதலில் மின்னஞ்சலை மாற்றவும்";
            cancel = "ரத்து செய்";
        } else {
            title = "Set up 2FA via Email";
            message = "We will send verification codes to your email for login. Current email: " + currentEmail;
            confirmBtn = "Confirm and Enable";
            changeEmail = "Change Email First";
            cancel = "Cancel";
        }

        new MaterialAlertDialogBuilder(this)
                .setTitle(title)
                .setMessage(message)
                .setPositiveButton(confirmBtn, (dialog, which) -> {
                    if (currentEmail != null && !currentEmail.isEmpty()) {
                        // Save email for 2FA
                        securityPrefs.edit()
                                .putString(KEY_TWO_FACTOR_EMAIL, currentEmail)
                                .putBoolean(KEY_TWO_FACTOR_SETUP, true)
                                .putBoolean(KEY_TWO_FACTOR, true)
                                .apply();

                        twoFactorSwitch.setChecked(true);
                        updateTwoFactorStatus();
                        calculateSecurityScore();

                        // Update Firestore
                        if (currentUser != null) {
                            saveTwoFactorToFirestore(true, true);
                        }

                        if (currentLanguage.equals("ta")) {
                            Toast.makeText(this, "மின்னஞ்சல் மூலம் இரண்டு காரணி அங்கீகாரம் இயக்கப்பட்டது", Toast.LENGTH_SHORT).show();
                        } else {
                            Toast.makeText(this, "Two-factor authentication enabled via email", Toast.LENGTH_SHORT).show();
                        }

                        // Send test verification code (simulated)
                        sendTestVerificationCode(currentEmail);
                    } else {
                        if (currentLanguage.equals("ta")) {
                            Toast.makeText(this, "மின்னஞ்சல் கிடைக்கவில்லை. முதலில் உங்கள் மின்னஞ்சலைப் புதுப்பிக்கவும்.", Toast.LENGTH_SHORT).show();
                        } else {
                            Toast.makeText(this, "No email found. Please update your email first.", Toast.LENGTH_SHORT).show();
                        }
                    }
                })
                .setNeutralButton(changeEmail, (dialog, which) -> {
                    // Navigate to email change screen
                    showChangeEmailDialog();
                })
                .setNegativeButton(cancel, null)
                .show();
    }

    private void setupTwoFactorViaSMS() {
        String currentLanguage = getCurrentLanguageCode();

        String title, message, hint, confirmBtn, cancel;

        if (currentLanguage.equals("ta")) {
            title = "SMS மூலம் 2FA அமைக்கவும்";
            message = "SMS மூலம் சரிபார்ப்பு குறியீடுகளைப் பெற உங்கள் தொலைபேசி எண்ணை உள்ளிடவும்:";
            hint = "தொலைபேசி எண் (நாட்டுக் குறியீடுடன்)";
            confirmBtn = "சரிபார்ப்பு குறியீட்டை அனுப்பவும்";
            cancel = "ரத்து செய்";
        } else {
            title = "Set up 2FA via SMS";
            message = "Enter your phone number to receive verification codes via SMS:";
            hint = "Phone number (with country code)";
            confirmBtn = "Send Verification Code";
            cancel = "Cancel";
        }

        // Create input dialog for phone number
        androidx.appcompat.app.AlertDialog.Builder builder = new androidx.appcompat.app.AlertDialog.Builder(this);
        builder.setTitle(title);
        builder.setMessage(message);

        // Set up the input
        final android.widget.EditText input = new android.widget.EditText(this);
        input.setInputType(android.text.InputType.TYPE_CLASS_PHONE);
        input.setHint(hint);

        // Get saved phone number if exists
        String savedPhone = securityPrefs.getString(KEY_TWO_FACTOR_PHONE, "");
        if (!savedPhone.isEmpty()) {
            input.setText(savedPhone);
        }

        builder.setView(input);

        builder.setPositiveButton(confirmBtn, (dialog, which) -> {
            String phoneNumber = input.getText().toString().trim();
            if (phoneNumber.isEmpty()) {
                if (currentLanguage.equals("ta")) {
                    Toast.makeText(this, "தொலைபேசி எண்ணை உள்ளிடவும்", Toast.LENGTH_SHORT).show();
                } else {
                    Toast.makeText(this, "Please enter a phone number", Toast.LENGTH_SHORT).show();
                }
                return;
            }

            // Save phone number
            securityPrefs.edit()
                    .putString(KEY_TWO_FACTOR_PHONE, phoneNumber)
                    .putBoolean(KEY_TWO_FACTOR_SETUP, true)
                    .putBoolean(KEY_TWO_FACTOR, true)
                    .apply();

            twoFactorSwitch.setChecked(true);
            updateTwoFactorStatus();
            calculateSecurityScore();

            // Update Firestore
            if (currentUser != null) {
                saveTwoFactorToFirestore(true, true);
            }

            if (currentLanguage.equals("ta")) {
                Toast.makeText(this, "SMS மூலம் இரண்டு காரணி அங்கீகாரம் இயக்கப்பட்டது", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, "Two-factor authentication enabled via SMS", Toast.LENGTH_SHORT).show();
            }

            // Send test verification code (simulated)
            sendTestSMSCode(phoneNumber);
        });

        builder.setNegativeButton(cancel, (dialog, which) -> dialog.cancel());

        builder.show();
    }

    private void showTwoFactorStatusDialog() {
        boolean isEnabled = securityPrefs.getBoolean(KEY_TWO_FACTOR, false);
        boolean setupCompleted = securityPrefs.getBoolean(KEY_TWO_FACTOR_SETUP, false);
        String email = securityPrefs.getString(KEY_TWO_FACTOR_EMAIL, "");
        String phone = securityPrefs.getString(KEY_TWO_FACTOR_PHONE, "");

        String currentLanguage = getCurrentLanguageCode();

        String title;
        StringBuilder message = new StringBuilder();

        if (currentLanguage.equals("ta")) {
            title = "இரண்டு காரணி அங்கீகார நிலை";
            message.append("நிலை: ");
        } else {
            title = "Two-Factor Authentication Status";
            message.append("Status: ");
        }

        if (!isEnabled) {
            if (currentLanguage.equals("ta")) {
                message.append("முடக்கப்பட்டது");
            } else {
                message.append("Disabled");
            }
        } else if (isEnabled && !setupCompleted) {
            if (currentLanguage.equals("ta")) {
                message.append("இயக்கப்பட்டது (அமைப்பு நிலுவையில்)");
            } else {
                message.append("Enabled (Setup Pending)");
            }
        } else {
            if (currentLanguage.equals("ta")) {
                message.append("இயங்குகிறது");
            } else {
                message.append("Active");
            }
            message.append("\n\n");

            if (!email.isEmpty()) {
                if (currentLanguage.equals("ta")) {
                    message.append("மின்னஞ்சல் மூலம்: ");
                } else {
                    message.append("Via Email: ");
                }
                message.append(maskEmail(email));
            } else if (!phone.isEmpty()) {
                if (currentLanguage.equals("ta")) {
                    message.append("SMS மூலம்: ");
                } else {
                    message.append("Via SMS: ");
                }
                message.append(maskPhone(phone));
            } else {
                if (currentLanguage.equals("ta")) {
                    message.append("முறை அமைக்கப்படவில்லை");
                } else {
                    message.append("No method configured");
                }
            }
        }

        String okBtn, disableBtn, changeMethod;

        if (currentLanguage.equals("ta")) {
            okBtn = "சரி";
            disableBtn = "முடக்கு";
            changeMethod = "முறையை மாற்றவும்";
        } else {
            okBtn = "OK";
            disableBtn = "Disable";
            changeMethod = "Change Method";
        }

        androidx.appcompat.app.AlertDialog.Builder builder = new androidx.appcompat.app.AlertDialog.Builder(this);
        builder.setTitle(title);
        builder.setMessage(message.toString());

        if (isEnabled && setupCompleted) {
            builder.setNeutralButton(changeMethod, (dialog, which) -> {
                showChangeTwoFactorMethodDialog();
            });

            builder.setNegativeButton(disableBtn, (dialog, which) -> {
                disableTwoFactorAuthentication();
            });
        }

        builder.setPositiveButton(okBtn, null);
        builder.show();
    }

    private void showChangeTwoFactorMethodDialog() {
        String currentLanguage = getCurrentLanguageCode();

        String title, message, emailBtn, smsBtn, cancel;

        if (currentLanguage.equals("ta")) {
            title = "2FA முறையை மாற்றவும்";
            message = "இரண்டு காரணி அங்கீகாரத்திற்கான புதிய முறையைத் தேர்ந்தெடுக்கவும்:";
            emailBtn = "மின்னஞ்சலுக்கு மாற்று";
            smsBtn = "SMS க்கு மாற்று";
            cancel = "ரத்து செய்";
        } else {
            title = "Change 2FA Method";
            message = "Select new method for two-factor authentication:";
            emailBtn = "Switch to Email";
            smsBtn = "Switch to SMS";
            cancel = "Cancel";
        }

        new MaterialAlertDialogBuilder(this)
                .setTitle(title)
                .setMessage(message)
                .setPositiveButton(emailBtn, (dialog, which) -> {
                    setupTwoFactorViaEmail();
                })
                .setNegativeButton(smsBtn, (dialog, which) -> {
                    setupTwoFactorViaSMS();
                })
                .setNeutralButton(cancel, null)
                .show();
    }

    private void disableTwoFactorAuthentication() {
        String currentLanguage = getCurrentLanguageCode();

        String title, message, disableBtn, cancel;

        if (currentLanguage.equals("ta")) {
            title = "இரண்டு காரணி அங்கீகாரத்தை முடக்கு";
            message = "இரண்டு காரணி அங்கீகாரத்தை முடக்க விரும்புகிறீர்களா? இது உங்கள் கணக்கின் பாதுகாப்பைக் குறைக்கும்.";
            disableBtn = "முடக்கு";
            cancel = "ரத்து செய்";
        } else {
            title = "Disable Two-Factor Authentication";
            message = "Are you sure you want to disable two-factor authentication? This will make your account less secure.";
            disableBtn = "Disable";
            cancel = "Cancel";
        }

        new MaterialAlertDialogBuilder(this)
                .setTitle(title)
                .setMessage(message)
                .setPositiveButton(disableBtn, (dialog, which) -> {
                    // Clear all 2FA settings
                    securityPrefs.edit()
                            .putBoolean(KEY_TWO_FACTOR, false)
                            .putBoolean(KEY_TWO_FACTOR_SETUP, false)
                            .remove(KEY_TWO_FACTOR_EMAIL)
                            .remove(KEY_TWO_FACTOR_PHONE)
                            .apply();

                    twoFactorSwitch.setChecked(false);
                    updateTwoFactorStatus();
                    calculateSecurityScore();

                    // Update Firestore
                    if (currentUser != null) {
                        saveTwoFactorToFirestore(false, false);
                    }

                    if (currentLanguage.equals("ta")) {
                        Toast.makeText(this, "இரண்டு காரணி அங்கீகாரம் முடக்கப்பட்டது", Toast.LENGTH_SHORT).show();
                    } else {
                        Toast.makeText(this, "Two-factor authentication disabled", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton(cancel, null)
                .show();
    }

    private void showChangeEmailDialog() {
        String currentLanguage = getCurrentLanguageCode();

        String title, message, hint, updateBtn, cancel;

        if (currentLanguage.equals("ta")) {
            title = "2FA க்கான மின்னஞ்சலைப் புதுப்பிக்கவும்";
            message = "இரண்டு காரணி அங்கீகாரத்திற்கான புதிய மின்னஞ்சல் முகவரியை உள்ளிடவும்:";
            hint = "புதிய மின்னஞ்சல் முகவரி";
            updateBtn = "மின்னஞ்சலைப் புதுப்பிக்கவும்";
            cancel = "ரத்து செய்";
        } else {
            title = "Update Email for 2FA";
            message = "Enter new email address for two-factor authentication:";
            hint = "New email address";
            updateBtn = "Update Email";
            cancel = "Cancel";
        }

        androidx.appcompat.app.AlertDialog.Builder builder = new androidx.appcompat.app.AlertDialog.Builder(this);
        builder.setTitle(title);
        builder.setMessage(message);

        // Set up the input
        final android.widget.EditText input = new android.widget.EditText(this);
        input.setInputType(android.text.InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        input.setHint(hint);

        // Get current email if exists
        String currentEmail = securityPrefs.getString(KEY_TWO_FACTOR_EMAIL, "");
        if (!currentEmail.isEmpty()) {
            input.setText(currentEmail);
        }

        builder.setView(input);

        builder.setPositiveButton(updateBtn, (dialog, which) -> {
            String newEmail = input.getText().toString().trim();
            if (newEmail.isEmpty() || !android.util.Patterns.EMAIL_ADDRESS.matcher(newEmail).matches()) {
                if (currentLanguage.equals("ta")) {
                    Toast.makeText(this, "சரியான மின்னஞ்சல் முகவரியை உள்ளிடவும்", Toast.LENGTH_SHORT).show();
                } else {
                    Toast.makeText(this, "Please enter a valid email address", Toast.LENGTH_SHORT).show();
                }
                return;
            }

            // Save new email
            securityPrefs.edit().putString(KEY_TWO_FACTOR_EMAIL, newEmail).apply();

            if (currentLanguage.equals("ta")) {
                Toast.makeText(this, "இரண்டு காரணி அங்கீகாரத்திற்கான மின்னஞ்சல் புதுப்பிக்கப்பட்டது", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, "Email updated for two-factor authentication", Toast.LENGTH_SHORT).show();
            }

            // Update UI
            updateTwoFactorStatus();

            // Send verification to new email (simulated)
            sendTestVerificationCode(newEmail);
        });

        builder.setNegativeButton(cancel, (dialog, which) -> dialog.cancel());

        builder.show();
    }

    private void sendTestVerificationCode(String email) {
        // In a real app, you would send an actual verification code
        Log.d("SecurityActivity", "Simulated: Verification code sent to " + email);

        String currentLanguage = getCurrentLanguageCode();

        String title, message, okBtn;

        if (currentLanguage.equals("ta")) {
            title = "சோதனை சரிபார்ப்பு குறியீடு";
            message = "சோதனை சரிபார்ப்பு குறியீடு அனுப்பப்பட்டது:\n" + email + "\n\nசோதனை குறியீடு: 123456";
            okBtn = "சரி";
        } else {
            title = "Test Verification Code";
            message = "A test verification code has been sent to:\n" + email + "\n\nTest Code: 123456";
            okBtn = "OK";
        }

        new MaterialAlertDialogBuilder(this)
                .setTitle(title)
                .setMessage(message)
                .setPositiveButton(okBtn, null)
                .show();
    }

    private void sendTestSMSCode(String phone) {
        // In a real app, you would send an actual SMS code
        Log.d("SecurityActivity", "Simulated: SMS code sent to " + phone);

        String currentLanguage = getCurrentLanguageCode();

        String title, message, okBtn;

        if (currentLanguage.equals("ta")) {
            title = "சோதனை SMS குறியீடு";
            message = "சோதனை சரிபார்ப்பு குறியீடு அனுப்பப்பட்டது:\n" + phone + "\n\nசோதனை குறியீடு: 654321";
            okBtn = "சரி";
        } else {
            title = "Test SMS Code";
            message = "A test verification code has been sent to:\n" + phone + "\n\nTest Code: 654321";
            okBtn = "OK";
        }

        new MaterialAlertDialogBuilder(this)
                .setTitle(title)
                .setMessage(message)
                .setPositiveButton(okBtn, null)
                .show();
    }

    private void saveTwoFactorToFirestore(boolean enabled, boolean setupCompleted) {
        Map<String, Object> updates = new HashMap<>();
        updates.put("twoFactorEnabled", enabled);
        updates.put("twoFactorSetupCompleted", setupCompleted);

        if (enabled && setupCompleted) {
            String email = securityPrefs.getString(KEY_TWO_FACTOR_EMAIL, "");
            String phone = securityPrefs.getString(KEY_TWO_FACTOR_PHONE, "");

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
                .addOnSuccessListener(aVoid -> {
                    Log.i("SecurityActivity", "Two-factor settings saved to Firestore");
                })
                .addOnFailureListener(e -> {
                    Log.e("SecurityActivity", "Failed to update two-factor settings: " + e.getMessage());
                    String currentLanguage = getCurrentLanguageCode();
                    if (currentLanguage.equals("ta")) {
                        Toast.makeText(this, "இரண்டு காரணி அமைப்புகளைச் சேமிக்க முடியவில்லை", Toast.LENGTH_SHORT).show();
                    } else {
                        Toast.makeText(this, "Failed to save two-factor settings", Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void onAppLockChanged(CompoundButton buttonView, boolean isChecked) {
        saveSetting(KEY_APP_LOCK, isChecked);
        calculateSecurityScore();

        String currentLanguage = getCurrentLanguageCode();
        if (isChecked) {
            if (currentLanguage.equals("ta")) {
                Toast.makeText(this, "பயன்பாட்டு பூட்டு இயக்கப்பட்டது", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, "App lock enabled", Toast.LENGTH_SHORT).show();
            }
        } else {
            if (currentLanguage.equals("ta")) {
                Toast.makeText(this, "பயன்பாட்டு பூட்டு முடக்கப்பட்டது", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, "App lock disabled", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void onBiometricChanged(CompoundButton buttonView, boolean isChecked) {
        saveSetting(KEY_BIOMETRIC, isChecked);
        calculateSecurityScore();

        if (isChecked) {
            setupBiometricAuthentication();
        } else {
            String currentLanguage = getCurrentLanguageCode();
            if (currentLanguage.equals("ta")) {
                Toast.makeText(this, "பயோமெட்ரிக் அங்கீகாரம் முடக்கப்பட்டது", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, "Biometric authentication disabled", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void setupBiometricAuthentication() {
        String currentLanguage = getCurrentLanguageCode();

        executor = ContextCompat.getMainExecutor(this);
        biometricPrompt = new BiometricPrompt(this, executor,
                new BiometricPrompt.AuthenticationCallback() {
                    @Override
                    public void onAuthenticationError(int errorCode, CharSequence errString) {
                        super.onAuthenticationError(errorCode, errString);
                        biometricSwitch.setChecked(false);
                        if (currentLanguage.equals("ta")) {
                            Toast.makeText(SecurityActivity.this,
                                    "பயோமெட்ரிக் அமைப்பு ரத்து செய்யப்பட்டது", Toast.LENGTH_SHORT).show();
                        } else {
                            Toast.makeText(SecurityActivity.this,
                                    "Biometric setup cancelled", Toast.LENGTH_SHORT).show();
                        }
                    }

                    @Override
                    public void onAuthenticationSucceeded(BiometricPrompt.AuthenticationResult result) {
                        super.onAuthenticationSucceeded(result);
                        if (currentLanguage.equals("ta")) {
                            Toast.makeText(SecurityActivity.this,
                                    "பயோமெட்ரிக் அங்கீகாரம் இயக்கப்பட்டது", Toast.LENGTH_SHORT).show();
                        } else {
                            Toast.makeText(SecurityActivity.this,
                                    "Biometric authentication enabled", Toast.LENGTH_SHORT).show();
                        }
                    }

                    @Override
                    public void onAuthenticationFailed() {
                        super.onAuthenticationFailed();
                        biometricSwitch.setChecked(false);
                        if (currentLanguage.equals("ta")) {
                            Toast.makeText(SecurityActivity.this,
                                    "பயோமெட்ரிக் அங்கீகாரம் தோல்வியடைந்தது", Toast.LENGTH_SHORT).show();
                        } else {
                            Toast.makeText(SecurityActivity.this,
                                    "Biometric authentication failed", Toast.LENGTH_SHORT).show();
                        }
                    }
                });

        String title, subtitle, negativeButton;

        if (currentLanguage.equals("ta")) {
            title = "பயோமெட்ரிக் அங்கீகாரத்தை இயக்கு";
            subtitle = "பயன்பாட்டைத் திறக்க உங்கள் விரல் அல்லது முகத்தைப் பயன்படுத்தவும்";
            negativeButton = "ரத்து செய்";
        } else {
            title = "Enable Biometric Authentication";
            subtitle = "Use your fingerprint or face to unlock the app";
            negativeButton = "Cancel";
        }

        promptInfo = new BiometricPrompt.PromptInfo.Builder()
                .setTitle(title)
                .setSubtitle(subtitle)
                .setNegativeButtonText(negativeButton)
                .build();

        biometricPrompt.authenticate(promptInfo);
    }

    private void showAutoLockDialog() {
        String currentLanguage = getCurrentLanguageCode();

        String[] lockTimes;
        String title, cancelBtn;

        if (currentLanguage.equals("ta")) {
            title = "தானியங்கி பூட்டு நேரம்";
            lockTimes = new String[]{"உடனடியாக", "30 வினாடிகளுக்குப் பிறகு", "1 நிமிடத்திற்குப் பிறகு",
                    "5 நிமிடங்களுக்குப் பிறகு", "10 நிமிடங்களுக்குப் பிறகு"};
            cancelBtn = "ரத்து செய்";
        } else {
            title = "Auto-Lock Time";
            lockTimes = new String[]{"Immediately", "After 30 seconds", "After 1 minute",
                    "After 5 minutes", "After 10 minutes"};
            cancelBtn = "Cancel";
        }

        new MaterialAlertDialogBuilder(this)
                .setTitle(title)
                .setItems(lockTimes, (dialog, which) -> {
                    String selectedTime = lockTimes[which];
                    autoLockValue.setText(selectedTime);
                    securityPrefs.edit().putString(KEY_AUTO_LOCK, selectedTime).apply();

                    if (currentLanguage.equals("ta")) {
                        Toast.makeText(this, "தானியங்கி பூட்டு அமைக்கப்பட்டது: " + selectedTime, Toast.LENGTH_SHORT).show();
                    } else {
                        Toast.makeText(this, "Auto-lock set to: " + selectedTime, Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton(cancelBtn, null)
                .show();
    }

    private void saveSetting(String key, boolean value) {
        securityPrefs.edit().putBoolean(key, value).apply();
        calculateSecurityScore();
    }

    @Override
    public void onBackPressed() {
        super.onBackPressed();
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
    }
}
package com.example.family_wallet;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.util.Log;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;

import com.example.family_wallet.utils.LanguageManager;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.switchmaterial.SwitchMaterial;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;

public class PrivacySettingsActivity extends BaseActivity {

    // UI Components
    private ImageView backButton;
    private TextView titleText;

    // Privacy Sections
    private CardView profilePrivacyCard, activityPrivacyCard, dataPrivacyCard,
            visibilityCard, blockingCard, locationCard, biometricCard;

    // Privacy Switches
    private SwitchMaterial profileSwitch, activitySwitch, dataSwitch,
            visibilitySwitch, locationSwitch, biometricSwitch;

    // Firebase
    private FirebaseAuth mAuth;
    private FirebaseFirestore db;
    private FirebaseUser currentUser;

    // SharedPreferences
    private SharedPreferences prefs;

    // Language
    private String currentLanguageCode = "en";

    // Constants
    private static final String TAG = "PrivacySettingsActivity";
    private static final String PREFS_NAME = "PrivacySettingsPrefs";

    // Privacy Keys
    private static final String KEY_PROFILE_VISIBILITY = "profile_visibility";
    private static final String KEY_ACTIVITY_PRIVACY = "activity_privacy";
    private static final String KEY_DATA_PRIVACY = "data_privacy";
    private static final String KEY_ACCOUNT_VISIBILITY = "account_visibility";
    private static final String KEY_LOCATION_SHARING = "location_sharing";
    private static final String KEY_BIOMETRIC_LOGIN = "biometric_login";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_privacy_settings);

        // Initialize Firebase
        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();
        currentUser = mAuth.getCurrentUser();

        // Initialize SharedPreferences
        prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);

        // Initialize UI
        initializeViews();
        setupClickListeners();
        loadPrivacySettings();
    }

    private void initializeViews() {
        // Header
        backButton = findViewById(R.id.back_button);
        titleText = findViewById(R.id.title_text);

        // Profile Privacy
        profilePrivacyCard = findViewById(R.id.profile_privacy_card);
        profileSwitch = findViewById(R.id.profile_privacy_switch);

        // Activity Privacy
        activityPrivacyCard = findViewById(R.id.activity_privacy_card);
        activitySwitch = findViewById(R.id.activity_privacy_switch);

        // Data Privacy
        dataPrivacyCard = findViewById(R.id.data_privacy_card);
        dataSwitch = findViewById(R.id.data_privacy_switch);

        // Account Visibility
        visibilityCard = findViewById(R.id.visibility_card);
        visibilitySwitch = findViewById(R.id.visibility_switch);

        // Blocking
        blockingCard = findViewById(R.id.blocking_card);

        // Location Sharing
        locationCard = findViewById(R.id.location_card);
        locationSwitch = findViewById(R.id.location_switch);

        // Biometric Login
        biometricCard = findViewById(R.id.biometric_card);
        biometricSwitch = findViewById(R.id.biometric_switch);
    }

    private void setupClickListeners() {
        // Back button
        backButton.setOnClickListener(v -> onBackPressed());

        // Profile Privacy
        profilePrivacyCard.setOnClickListener(v -> showProfilePrivacyOptions());
        profileSwitch.setOnCheckedChangeListener((buttonView, isChecked) -> {
            onProfilePrivacyChanged(isChecked);
        });

        // Activity Privacy
        activityPrivacyCard.setOnClickListener(v -> showActivityPrivacyOptions());
        activitySwitch.setOnCheckedChangeListener((buttonView, isChecked) -> {
            onActivityPrivacyChanged(isChecked);
        });

        // Data Privacy
        dataPrivacyCard.setOnClickListener(v -> showDataPrivacyOptions());
        dataSwitch.setOnCheckedChangeListener((buttonView, isChecked) -> {
            onDataPrivacyChanged(isChecked);
        });

        // Account Visibility
        visibilityCard.setOnClickListener(v -> showVisibilityOptions());
        visibilitySwitch.setOnCheckedChangeListener((buttonView, isChecked) -> {
            onVisibilityChanged(isChecked);
        });

        // Blocking
        blockingCard.setOnClickListener(v -> navigateToBlockedUsers());

        // Location Sharing
        locationCard.setOnClickListener(v -> showLocationPrivacyOptions());
        locationSwitch.setOnCheckedChangeListener((buttonView, isChecked) -> {
            onLocationSharingChanged(isChecked);
        });

        // Biometric Login
        biometricCard.setOnClickListener(v -> showBiometricOptions());
        biometricSwitch.setOnCheckedChangeListener((buttonView, isChecked) -> {
            onBiometricLoginChanged(isChecked);
        });
    }

    private void loadPrivacySettings() {
        // Load from SharedPreferences with default values
        boolean profileVisibility = prefs.getBoolean(KEY_PROFILE_VISIBILITY, true); // Default: Public
        boolean activityPrivacy = prefs.getBoolean(KEY_ACTIVITY_PRIVACY, false); // Default: Show activity
        boolean dataPrivacy = prefs.getBoolean(KEY_DATA_PRIVACY, true); // Default: Protect data
        boolean accountVisibility = prefs.getBoolean(KEY_ACCOUNT_VISIBILITY, true); // Default: Searchable
        boolean locationSharing = prefs.getBoolean(KEY_LOCATION_SHARING, false); // Default: Don't share
        boolean biometricLogin = prefs.getBoolean(KEY_BIOMETRIC_LOGIN, false); // Default: Disabled

        // Set switch states
        profileSwitch.setChecked(profileVisibility);
        activitySwitch.setChecked(activityPrivacy);
        dataSwitch.setChecked(dataPrivacy);
        visibilitySwitch.setChecked(accountVisibility);
        locationSwitch.setChecked(locationSharing);
        biometricSwitch.setChecked(biometricLogin);

        // Load from Firestore if user is logged in
        if (currentUser != null) {
            loadFromFirestore();
        }
    }

    private void loadFromFirestore() {
        db.collection("users")
                .document(currentUser.getUid())
                .get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (documentSnapshot.exists()) {
                        // Load privacy settings from Firestore
                        Map<String, Object> privacySettings = (Map<String, Object>) documentSnapshot.get("privacySettings");
                        if (privacySettings != null) {
                            // Profile Visibility
                            Boolean firestoreProfile = (Boolean) privacySettings.get("profileVisibility");
                            if (firestoreProfile != null) {
                                profileSwitch.setChecked(firestoreProfile);
                                prefs.edit().putBoolean(KEY_PROFILE_VISIBILITY, firestoreProfile).apply();
                            }

                            // Activity Privacy
                            Boolean firestoreActivity = (Boolean) privacySettings.get("activityPrivacy");
                            if (firestoreActivity != null) {
                                activitySwitch.setChecked(firestoreActivity);
                                prefs.edit().putBoolean(KEY_ACTIVITY_PRIVACY, firestoreActivity).apply();
                            }

                            // Data Privacy
                            Boolean firestoreData = (Boolean) privacySettings.get("dataPrivacy");
                            if (firestoreData != null) {
                                dataSwitch.setChecked(firestoreData);
                                prefs.edit().putBoolean(KEY_DATA_PRIVACY, firestoreData).apply();
                            }

                            // Account Visibility
                            Boolean firestoreVisibility = (Boolean) privacySettings.get("accountVisibility");
                            if (firestoreVisibility != null) {
                                visibilitySwitch.setChecked(firestoreVisibility);
                                prefs.edit().putBoolean(KEY_ACCOUNT_VISIBILITY, firestoreVisibility).apply();
                            }

                            // Location Sharing
                            Boolean firestoreLocation = (Boolean) privacySettings.get("locationSharing");
                            if (firestoreLocation != null) {
                                locationSwitch.setChecked(firestoreLocation);
                                prefs.edit().putBoolean(KEY_LOCATION_SHARING, firestoreLocation).apply();
                            }

                            // Biometric Login
                            Boolean firestoreBiometric = (Boolean) privacySettings.get("biometricLogin");
                            if (firestoreBiometric != null) {
                                biometricSwitch.setChecked(firestoreBiometric);
                                prefs.edit().putBoolean(KEY_BIOMETRIC_LOGIN, firestoreBiometric).apply();
                            }
                        }
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Failed to load privacy settings from Firestore: " + e.getMessage());
                });
    }

    /**
     * PROFILE PRIVACY
     */
    private void showProfilePrivacyOptions() {
        String title = "Profile Privacy";
        String publicDesc = "Public\nAnyone can view your profile";
        String privateDesc = "Private\nOnly approved followers can view";
        String currentSetting = profileSwitch.isChecked() ? "Public" : "Private";
        String cancel = "Cancel";

        if (currentLanguageCode.equals("ta")) {
            title = "சுயவிவர தனியுரிமை";
            publicDesc = "பொது\nயாரும் உங்கள் சுயவிவரத்தைக் காணலாம்";
            privateDesc = "தனிப்பட்ட\nஅங்கீகரிக்கப்பட்ட பின்தொடர்பவர்கள் மட்டுமே காணலாம்";
            cancel = "ரத்து செய்";
        }

        new MaterialAlertDialogBuilder(this)
                .setTitle(title)
                .setSingleChoiceItems(new String[]{publicDesc, privateDesc},
                        profileSwitch.isChecked() ? 0 : 1, (dialog, which) -> {
                            boolean isPublic = (which == 0);
                            if (isPublic != profileSwitch.isChecked()) {
                                profileSwitch.setChecked(isPublic);
                                onProfilePrivacyChanged(isPublic);
                            }
                            dialog.dismiss();
                        })
                .setNegativeButton(cancel, null)
                .show();
    }

    private void onProfilePrivacyChanged(boolean isPublic) {
        String message;
        if (isPublic) {
            message = "Profile set to Public";
            if (currentLanguageCode.equals("ta")) {
                message = "சுயவிவரம் பொதுவாக அமைக்கப்பட்டது";
            }
        } else {
            message = "Profile set to Private";
            if (currentLanguageCode.equals("ta")) {
                message = "சுயவிவரம் தனிப்பட்டதாக அமைக்கப்பட்டது";
            }
        }

        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();

        // Save locally
        prefs.edit().putBoolean(KEY_PROFILE_VISIBILITY, isPublic).apply();

        // Save to Firestore
        if (currentUser != null) {
            savePrivacySettingToFirestore("profileVisibility", isPublic);
        }
    }

    /**
     * ACTIVITY PRIVACY
     */
    private void showActivityPrivacyOptions() {
        String title = "Activity Privacy";
        String showDesc = "Show Activity\nYour actions will be visible to others";
        String hideDesc = "Hide Activity\nYour actions will be private";
        String cancel = "Cancel";

        if (currentLanguageCode.equals("ta")) {
            title = "செயல்பாடு தனியுரிமை";
            showDesc = "செயல்பாட்டைக் காட்டு\nஉங்கள் செயல்கள் மற்றவர்களுக்குத் தெரியும்";
            hideDesc = "செயல்பாட்டை மறை\nஉங்கள் செயல்கள் தனிப்பட்டவை";
            cancel = "ரத்து செய்";
        }

        new MaterialAlertDialogBuilder(this)
                .setTitle(title)
                .setSingleChoiceItems(new String[]{showDesc, hideDesc},
                        activitySwitch.isChecked() ? 1 : 0, (dialog, which) -> {
                            boolean hideActivity = (which == 1);
                            if (hideActivity != activitySwitch.isChecked()) {
                                activitySwitch.setChecked(hideActivity);
                                onActivityPrivacyChanged(hideActivity);
                            }
                            dialog.dismiss();
                        })
                .setNegativeButton(cancel, null)
                .show();
    }

    private void onActivityPrivacyChanged(boolean hideActivity) {
        String message;
        if (hideActivity) {
            message = "Activity hidden from others";
            if (currentLanguageCode.equals("ta")) {
                message = "செயல்பாடு மற்றவர்களிடமிருந்து மறைக்கப்பட்டது";
            }
        } else {
            message = "Activity visible to others";
            if (currentLanguageCode.equals("ta")) {
                message = "செயல்பாடு மற்றவர்களுக்குத் தெரியும்";
            }
        }

        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();

        // Save locally
        prefs.edit().putBoolean(KEY_ACTIVITY_PRIVACY, hideActivity).apply();

        // Save to Firestore
        if (currentUser != null) {
            savePrivacySettingToFirestore("activityPrivacy", hideActivity);
        }
    }

    /**
     * DATA PRIVACY
     */
    private void showDataPrivacyOptions() {
        String title = "Data Privacy";
        String protectDesc = "Protect Personal Data\nLimit data collection and sharing";
        String allowDesc = "Allow Data Collection\nFor personalized experience";
        String cancel = "Cancel";

        if (currentLanguageCode.equals("ta")) {
            title = "தரவு தனியுரிமை";
            protectDesc = "தனிப்பட்ட தரவைப் பாதுகாக்க\nதரவு சேகரிப்பு மற்றும் பகிர்வைக் கட்டுப்படுத்து";
            allowDesc = "தரவு சேகரிப்பை அனுமதி\nதனிப்பயனாக்கப்பட்ட அனுபவத்திற்கு";
            cancel = "ரத்து செய்";
        }

        new MaterialAlertDialogBuilder(this)
                .setTitle(title)
                .setSingleChoiceItems(new String[]{protectDesc, allowDesc},
                        dataSwitch.isChecked() ? 0 : 1, (dialog, which) -> {
                            boolean protectData = (which == 0);
                            if (protectData != dataSwitch.isChecked()) {
                                dataSwitch.setChecked(protectData);
                                onDataPrivacyChanged(protectData);
                            }
                            dialog.dismiss();
                        })
                .setNegativeButton(cancel, null)
                .show();
    }

    private void onDataPrivacyChanged(boolean protectData) {
        String message;
        if (protectData) {
            message = "Personal data protection enabled";
            if (currentLanguageCode.equals("ta")) {
                message = "தனிப்பட்ட தரவு பாதுகாப்பு இயக்கப்பட்டது";
            }
        } else {
            message = "Data collection allowed for personalization";
            if (currentLanguageCode.equals("ta")) {
                message = "தனிப்பயனாக்கத்திற்கான தரவு சேகரிப்பு அனுமதிக்கப்பட்டது";
            }
        }

        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();

        // Save locally
        prefs.edit().putBoolean(KEY_DATA_PRIVACY, protectData).apply();

        // Save to Firestore
        if (currentUser != null) {
            savePrivacySettingToFirestore("dataPrivacy", protectData);
        }
    }

    /**
     * ACCOUNT VISIBILITY
     */
    private void showVisibilityOptions() {
        String title = "Account Visibility";
        String searchableDesc = "Searchable\nOthers can find you by email/phone";
        String hiddenDesc = "Hidden\nYour account won't appear in searches";
        String cancel = "Cancel";

        if (currentLanguageCode.equals("ta")) {
            title = "கணக்கு காட்சியில்";
            searchableDesc = "தேடக்கூடிய\nமின்னஞ்சல்/தொலைபேசி மூலம் மற்றவர்கள் உங்களைக் கண்டுபிடிக்கலாம்";
            hiddenDesc = "மறைக்கப்பட்ட\nதேடல்களில் உங்கள் கணக்கு தோன்றாது";
            cancel = "ரத்து செய்";
        }

        new MaterialAlertDialogBuilder(this)
                .setTitle(title)
                .setSingleChoiceItems(new String[]{searchableDesc, hiddenDesc},
                        visibilitySwitch.isChecked() ? 0 : 1, (dialog, which) -> {
                            boolean isSearchable = (which == 0);
                            if (isSearchable != visibilitySwitch.isChecked()) {
                                visibilitySwitch.setChecked(isSearchable);
                                onVisibilityChanged(isSearchable);
                            }
                            dialog.dismiss();
                        })
                .setNegativeButton(cancel, null)
                .show();
    }

    private void onVisibilityChanged(boolean isSearchable) {
        String message;
        if (isSearchable) {
            message = "Account is now searchable";
            if (currentLanguageCode.equals("ta")) {
                message = "கணக்கு இப்போது தேடக்கூடியது";
            }
        } else {
            message = "Account is now hidden from searches";
            if (currentLanguageCode.equals("ta")) {
                message = "கணக்கு இப்போது தேடல்களில் இருந்து மறைக்கப்பட்டது";
            }
        }

        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();

        // Save locally
        prefs.edit().putBoolean(KEY_ACCOUNT_VISIBILITY, isSearchable).apply();

        // Save to Firestore
        if (currentUser != null) {
            savePrivacySettingToFirestore("accountVisibility", isSearchable);
        }
    }

    /**
     * BLOCKED USERS
     */
    private void navigateToBlockedUsers() {
        Intent intent = new Intent(this, BlockedUsersActivity.class);
        startActivity(intent);
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
    }

    /**
     * LOCATION SHARING
     */
    private void showLocationPrivacyOptions() {
        String title = "Location Sharing";
        String neverDesc = "Never Share\nLocation will never be shared";
        String appOnlyDesc = "App Only\nShare only while using the app";
        String alwaysDesc = "Always Share\nShare location even when app is closed";
        String cancel = "Cancel";

        if (currentLanguageCode.equals("ta")) {
            title = "இடம் பகிர்தல்";
            neverDesc = "ஒருபோதும் பகிர வேண்டாம்\nஇடம் ஒருபோதும் பகிரப்படாது";
            appOnlyDesc = "பயன்பாடு மட்டும்\nபயன்பாட்டைப் பயன்படுத்தும் போது மட்டும் பகிரவும்";
            alwaysDesc = "எப்போதும் பகிரவும்\nபயன்பாடு மூடப்பட்டிருக்கும் போது கூட இடத்தைப் பகிரவும்";
            cancel = "ரத்து செய்";
        }

        int currentSelection = 0;
        if (locationSwitch.isChecked()) {
            currentSelection = 1; // Default to App Only if enabled
        }

        new MaterialAlertDialogBuilder(this)
                .setTitle(title)
                .setSingleChoiceItems(new String[]{neverDesc, appOnlyDesc, alwaysDesc},
                        currentSelection, (dialog, which) -> {
                            boolean enableSharing = (which != 0);
                            if (enableSharing != locationSwitch.isChecked()) {
                                locationSwitch.setChecked(enableSharing);
                                onLocationSharingChanged(enableSharing);

                                // Show additional info for "Always Share"
                                if (which == 2) {
                                    showAlwaysShareWarning();
                                }
                            }
                            dialog.dismiss();
                        })
                .setNegativeButton(cancel, null)
                .show();
    }

    private void showAlwaysShareWarning() {
        String title = "Warning: Always Share Location";
        String message = "This will continuously share your location even when the app is not in use. This may significantly impact battery life.";
        String okBtn = "I Understand";

        if (currentLanguageCode.equals("ta")) {
            title = "எச்சரிக்கை: எப்போதும் இடத்தைப் பகிரவும்";
            message = "பயன்பாடு பயன்படுத்தப்படாத போது கூட இது தொடர்ந்து உங்கள் இடத்தைப் பகிரும். இது பேட்டரி ஆயுளைக் கணிசமாகப் பாதிக்கலாம்.";
            okBtn = "புரிந்துகொண்டேன்";
        }

        new MaterialAlertDialogBuilder(this)
                .setTitle(title)
                .setMessage(message)
                .setPositiveButton(okBtn, null)
                .show();
    }

    private void onLocationSharingChanged(boolean enableSharing) {
        String message;
        if (enableSharing) {
            message = "Location sharing enabled";
            if (currentLanguageCode.equals("ta")) {
                message = "இடம் பகிர்தல் இயக்கப்பட்டது";
            }
        } else {
            message = "Location sharing disabled";
            if (currentLanguageCode.equals("ta")) {
                message = "இடம் பகிர்தல் முடக்கப்பட்டது";
            }
        }

        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();

        // Save locally
        prefs.edit().putBoolean(KEY_LOCATION_SHARING, enableSharing).apply();

        // Save to Firestore
        if (currentUser != null) {
            savePrivacySettingToFirestore("locationSharing", enableSharing);
        }
    }

    /**
     * BIOMETRIC LOGIN
     */
    private void showBiometricOptions() {
        String title = "Biometric Login";
        String enableDesc = "Enable\nUse fingerprint or face recognition to login";
        String disableDesc = "Disable\nUse only password to login";
        String cancel = "Cancel";

        if (currentLanguageCode.equals("ta")) {
            title = "பயோமெட்ரிக் உள்நுழைவு";
            enableDesc = "இயக்கு\nஉள்நுழைய கைரேகை அல்லது முக அங்கீகாரத்தைப் பயன்படுத்தவும்";
            disableDesc = "முடக்கு\nஉள்நுழைய கடவுச்சொல்லை மட்டும் பயன்படுத்தவும்";
            cancel = "ரத்து செய்";
        }

        new MaterialAlertDialogBuilder(this)
                .setTitle(title)
                .setSingleChoiceItems(new String[]{enableDesc, disableDesc},
                        biometricSwitch.isChecked() ? 0 : 1, (dialog, which) -> {
                            boolean enableBiometric = (which == 0);
                            if (enableBiometric != biometricSwitch.isChecked()) {
                                biometricSwitch.setChecked(enableBiometric);
                                onBiometricLoginChanged(enableBiometric);
                            }
                            dialog.dismiss();
                        })
                .setNegativeButton(cancel, null)
                .show();
    }

    private void onBiometricLoginChanged(boolean enableBiometric) {
        String message;
        if (enableBiometric) {
            message = "Biometric login enabled";
            if (currentLanguageCode.equals("ta")) {
                message = "பயோமெட்ரிக் உள்நுழைவு இயக்கப்பட்டது";
            }

            // Request biometric setup
            showBiometricSetupDialog();
        } else {
            message = "Biometric login disabled";
            if (currentLanguageCode.equals("ta")) {
                message = "பயோமெட்ரிக் உள்நுழைவு முடக்கப்பட்டது";
            }
        }

        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();

        // Save locally
        prefs.edit().putBoolean(KEY_BIOMETRIC_LOGIN, enableBiometric).apply();

        // Save to Firestore
        if (currentUser != null) {
            savePrivacySettingToFirestore("biometricLogin", enableBiometric);
        }
    }

    private void showBiometricSetupDialog() {
        String title = "Setup Biometric Login";
        String message = "Please register your fingerprint or face ID for biometric login.";
        String setupBtn = "Setup Now";
        String laterBtn = "Later";

        if (currentLanguageCode.equals("ta")) {
            title = "பயோமெட்ரிக் உள்நுழைவை அமைக்கவும்";
            message = "பயோமெட்ரிக் உள்நுழைவிற்கு உங்கள் கைரேகை அல்லது முக அடையாளத்தைப் பதிவு செய்யவும்.";
            setupBtn = "இப்போது அமைக்கவும்";
            laterBtn = "பின்னர்";
        }

        new MaterialAlertDialogBuilder(this)
                .setTitle(title)
                .setMessage(message)
                .setPositiveButton(setupBtn, (dialog, which) -> {
                    // In a real app, you would launch biometric enrollment
                    // This is a simulation
                    String msg = "Biometric setup completed successfully";
                    if (currentLanguageCode.equals("ta")) {
                        msg = "பயோமெட்ரிக் அமைப்பு வெற்றிகரமாக முடிக்கப்பட்டது";
                    }
                    Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton(laterBtn, (dialog, which) -> {
                    biometricSwitch.setChecked(false);
                    prefs.edit().putBoolean(KEY_BIOMETRIC_LOGIN, false).apply();
                })
                .show();
    }

    /**
     * Save individual privacy setting to Firestore
     */
    private void savePrivacySettingToFirestore(String settingKey, boolean value) {
        Map<String, Object> updates = new HashMap<>();
        updates.put("privacySettings." + settingKey, value);
        updates.put("privacyLastUpdated", System.currentTimeMillis());

        db.collection("users")
                .document(currentUser.getUid())
                .update(updates)
                .addOnSuccessListener(aVoid -> {
                    Log.i(TAG, "Privacy setting saved to Firestore: " + settingKey + " = " + value);
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Failed to update privacy setting: " + e.getMessage());
                    Toast.makeText(this, "Failed to save privacy setting", Toast.LENGTH_SHORT).show();
                });
    }

    /**
     * Save all privacy settings to Firestore
     */
    private void saveAllPrivacySettingsToFirestore() {
        Map<String, Object> privacySettings = new HashMap<>();
        privacySettings.put("profileVisibility", profileSwitch.isChecked());
        privacySettings.put("activityPrivacy", activitySwitch.isChecked());
        privacySettings.put("dataPrivacy", dataSwitch.isChecked());
        privacySettings.put("accountVisibility", visibilitySwitch.isChecked());
        privacySettings.put("locationSharing", locationSwitch.isChecked());
        privacySettings.put("biometricLogin", biometricSwitch.isChecked());

        Map<String, Object> updates = new HashMap<>();
        updates.put("privacySettings", privacySettings);
        updates.put("privacyLastUpdated", System.currentTimeMillis());

        db.collection("users")
                .document(currentUser.getUid())
                .update(updates)
                .addOnSuccessListener(aVoid -> {
                    Log.i(TAG, "All privacy settings saved to Firestore");
                    Toast.makeText(this, "Privacy settings saved", Toast.LENGTH_SHORT).show();
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Failed to update privacy settings: " + e.getMessage());
                    Toast.makeText(this, "Failed to save privacy settings", Toast.LENGTH_SHORT).show();
                });
    }

    @Override
    public void onBackPressed() {
        super.onBackPressed();
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);

        // Save all settings when leaving
        if (currentUser != null) {
            saveAllPrivacySettingsToFirestore();
        }
    }
}
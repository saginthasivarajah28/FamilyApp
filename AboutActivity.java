package com.example.family_wallet;

import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ImageView;
import android.widget.RatingBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;

public class AboutActivity extends BaseActivity {

    private ImageView backButton;
    private TextView titleTextView;

    // Cards for different sections
    private CardView cardAppInfo, cardVersion, cardFeatures, cardPrivacy,
            cardTerms, cardContact, cardSocial;

    // Rating related
    private MaterialButton rateAppButton;
    private SharedPreferences sharedPreferences;
    private static final String PREFS_NAME = "AppRatings";
    private static final String KEY_USER_RATING = "user_rating";
    private static final String KEY_USER_REVIEW = "user_review";
    private static final String KEY_RATING_COUNT = "rating_count";
    private static final String KEY_AVERAGE_RATING = "average_rating";

    // Firebase
    private FirebaseAuth mAuth;
    private FirebaseFirestore db;
    private FirebaseUser currentUser;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_about);

        // Initialize Firebase
        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();
        currentUser = mAuth.getCurrentUser();

        // Initialize SharedPreferences
        sharedPreferences = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);

        initializeViews();
        setupClickListeners();
        updateRateButtonText();
    }

    private void initializeViews() {
        backButton = findViewById(R.id.back_button);
        titleTextView = findViewById(R.id.title_text_view);

        // Initialize all cards
        cardAppInfo = findViewById(R.id.card_app_info);
        cardVersion = findViewById(R.id.card_version);
        cardFeatures = findViewById(R.id.card_features);
        cardPrivacy = findViewById(R.id.card_privacy);
        cardTerms = findViewById(R.id.card_terms);
        cardContact = findViewById(R.id.card_contact);
        cardSocial = findViewById(R.id.card_social);

        // Initialize rate button
        rateAppButton = findViewById(R.id.rate_app_button);
    }

    private void setupClickListeners() {
        backButton.setOnClickListener(v -> onBackPressed());

        // Privacy Policy
        cardPrivacy.setOnClickListener(v -> openWebLink("https://www.familywallet.com/privacy-policy"));

        // Terms of Service
        cardTerms.setOnClickListener(v -> openWebLink("https://www.familywallet.com/terms-of-service"));

        // Contact Us
        cardContact.setOnClickListener(v -> {
            Intent emailIntent = new Intent(Intent.ACTION_SENDTO);
            emailIntent.setData(Uri.parse("mailto:contact@familywallet.com"));
            emailIntent.putExtra(Intent.EXTRA_SUBJECT, "Family Wallet Support");
            try {
                startActivity(Intent.createChooser(emailIntent, "Send email via..."));
            } catch (Exception e) {
                e.printStackTrace();
            }
        });

        // Social Media Links
        findViewById(R.id.card_facebook).setOnClickListener(v ->
                openWebLink("https://www.facebook.com/familywallet"));

        findViewById(R.id.card_twitter).setOnClickListener(v ->
                openWebLink("https://www.twitter.com/familywallet"));

        findViewById(R.id.card_instagram).setOnClickListener(v ->
                openWebLink("https://www.instagram.com/familywallet"));

        findViewById(R.id.card_linkedin).setOnClickListener(v ->
                openWebLink("https://www.linkedin.com/company/familywallet"));

        // Rate App - Custom Dialog
        rateAppButton.setOnClickListener(v -> showRatingDialog());

        // Share App
        findViewById(R.id.share_app_button).setOnClickListener(v -> {
            Intent shareIntent = new Intent(Intent.ACTION_SEND);
            shareIntent.setType("text/plain");
            shareIntent.putExtra(Intent.EXTRA_SUBJECT, "Family Wallet");
            shareIntent.putExtra(Intent.EXTRA_TEXT,
                    "Check out Family Wallet - The best app for managing family finances!\n" +
                            "Download now: https://play.google.com/store/apps/details?id=" + getPackageName());
            startActivity(Intent.createChooser(shareIntent, "Share via"));
        });
    }

    private void showRatingDialog() {
        String currentLanguage = getCurrentLanguageCode();

        String title, reviewHint, submitBtn, laterBtn, skipBtn;

        if (currentLanguage.equals("ta")) {
            title = "பயன்பாட்டை மதிப்பிடவும்";
            reviewHint = "உங்கள் கருத்தைப் பகிரவும் (விரும்பினால்)";
            submitBtn = "சமர்ப்பிக்கவும்";
            laterBtn = "பின்னர்";
            skipBtn = "மதிப்பீடு இல்லாமல் சமர்ப்பிக்கவும்";
        } else {
            title = "Rate Our App";
            reviewHint = "Share your feedback (optional)";
            submitBtn = "Submit";
            laterBtn = "Later";
            skipBtn = "Submit without rating";
        }

        // Inflate custom dialog layout
        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_rating, null);

        RatingBar ratingBar = dialogView.findViewById(R.id.rating_bar);
        TextView ratingText = dialogView.findViewById(R.id.rating_text);
        com.google.android.material.textfield.TextInputEditText reviewInput =
                dialogView.findViewById(R.id.review_input);

        // Check if user has already rated
        float existingRating = sharedPreferences.getFloat(KEY_USER_RATING, 0);
        if (existingRating > 0) {
            ratingBar.setRating(existingRating);
            ratingText.setText(getRatingText(currentLanguage, existingRating));

            String existingReview = sharedPreferences.getString(KEY_USER_REVIEW, "");
            if (!existingReview.isEmpty()) {
                reviewInput.setText(existingReview);
            }

            // Update button text to show "Update Rating"
            if (currentLanguage.equals("ta")) {
                submitBtn = "மதிப்பீட்டைப் புதுப்பிக்கவும்";
            } else {
                submitBtn = "Update Rating";
            }
        }

        // Update rating text when rating changes
        ratingBar.setOnRatingBarChangeListener((ratingBar1, rating, fromUser) -> {
            ratingText.setText(getRatingText(currentLanguage, rating));
        });

        AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setTitle(title)
                .setView(dialogView)
                .setPositiveButton(submitBtn, (dialog1, which) -> {
                    float rating = ratingBar.getRating();
                    String review = reviewInput.getText().toString().trim();

                    if (rating == 0) {
                        // Show Play Store
                        openPlayStore();
                    } else {
                        // Save rating locally
                        saveUserRating(rating, review);

                        // Save to Firestore
                        saveRatingToFirestore(rating, review);

                        // Show thank you message
                        showThankYouMessage(rating, currentLanguage);

                        // Update button text
                        updateRateButtonText();

                        // If rating is 4 or 5, ask to rate on Play Store
                        if (rating >= 4) {
                            showPlayStoreRedirectDialog(currentLanguage);
                        }
                    }
                })
                .setNeutralButton(laterBtn, (dialog1, which) -> {
                    // Do nothing
                })
                .setNegativeButton(skipBtn, (dialog1, which) -> {
                    // Skip to Play Store directly
                    openPlayStore();
                })
                .create();

        dialog.show();
    }

    private String getRatingText(String language, float rating) {
        if (language.equals("ta")) {
            if (rating == 0) {
                return "மதிப்பீடு இல்லை";
            } else if (rating == 1) {
                return "மிகவும் மோசமானது";
            } else if (rating == 2) {
                return "மோசமானது";
            } else if (rating == 3) {
                return "நன்று";
            } else if (rating == 4) {
                return "நல்லது";
            } else if (rating == 5) {
                return "சிறந்தது";
            }
        } else {
            if (rating == 0) {
                return "No rating";
            } else if (rating == 1) {
                return "Very Bad";
            } else if (rating == 2) {
                return "Bad";
            } else if (rating == 3) {
                return "Good";
            } else if (rating == 4) {
                return "Very Good";
            } else if (rating == 5) {
                return "Excellent";
            }
        }
        return String.valueOf(rating) + " stars";
    }

    private void saveUserRating(float rating, String review) {
        SharedPreferences.Editor editor = sharedPreferences.edit();
        editor.putFloat(KEY_USER_RATING, rating);

        if (review != null && !review.isEmpty()) {
            editor.putString(KEY_USER_REVIEW, review);
        }

        // Update average rating calculations
        int ratingCount = sharedPreferences.getInt(KEY_RATING_COUNT, 0);
        float averageRating = sharedPreferences.getFloat(KEY_AVERAGE_RATING, 0);

        // Simple average calculation (in real app, use Firestore for proper aggregation)
        ratingCount++;
        averageRating = ((averageRating * (ratingCount - 1)) + rating) / ratingCount;

        editor.putInt(KEY_RATING_COUNT, ratingCount);
        editor.putFloat(KEY_AVERAGE_RATING, averageRating);
        editor.apply();
    }

    private void saveRatingToFirestore(float rating, String review) {
        if (currentUser == null) {
            // User not logged in, can't save to Firestore
            return;
        }

        Map<String, Object> ratingData = new HashMap<>();
        ratingData.put("userId", currentUser.getUid());
        ratingData.put("userEmail", currentUser.getEmail());
        ratingData.put("rating", rating);
        ratingData.put("review", review);
        ratingData.put("timestamp", System.currentTimeMillis());
        ratingData.put("appVersion", "1.0.0"); // You can get this dynamically

        db.collection("app_ratings")
                .add(ratingData)
                .addOnSuccessListener(documentReference -> {
                    Log.d("AboutActivity", "Rating saved to Firestore: " + rating);
                })
                .addOnFailureListener(e -> {
                    Log.e("AboutActivity", "Error saving rating: " + e.getMessage());
                });
    }

    private void showThankYouMessage(float rating, String language) {
        String message;

        if (language.equals("ta")) {
            if (rating >= 4) {
                message = "நன்றி! உங்கள் உயர் மதிப்பீட்டிற்கு மிக்க நன்றி!";
            } else if (rating >= 3) {
                message = "நன்றி! உங்கள் மதிப்பீட்டிற்கு நன்றி!";
            } else {
                message = "நன்றி! உங்கள் கருத்துக்கு நன்றி. நாங்கள் மேம்படுத்த முயற்சிப்போம்.";
            }
        } else {
            if (rating >= 4) {
                message = "Thank you! We appreciate your high rating!";
            } else if (rating >= 3) {
                message = "Thank you for your rating!";
            } else {
                message = "Thank you for your feedback. We'll try to improve.";
            }
        }

        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }

    private void showPlayStoreRedirectDialog(String language) {
        String title, message, rateBtn, laterBtn;

        if (language.equals("ta")) {
            title = "ப்ளே ஸ்டோரில் மதிப்பிடவும்";
            message = "ப்ளே ஸ்டோரில் உங்கள் மதிப்பீட்டைப் பகிர முடியுமா? இது மற்றவர்களுக்கு உதவும்!";
            rateBtn = "இப்போது மதிப்பிடவும்";
            laterBtn = "பின்னர்";
        } else {
            title = "Rate on Play Store";
            message = "Would you like to share your rating on Play Store? It helps others!";
            rateBtn = "Rate Now";
            laterBtn = "Later";
        }

        new MaterialAlertDialogBuilder(this)
                .setTitle(title)
                .setMessage(message)
                .setPositiveButton(rateBtn, (dialog, which) -> {
                    openPlayStore();
                })
                .setNegativeButton(laterBtn, null)
                .show();
    }

    private void openPlayStore() {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW,
                    Uri.parse("market://details?id=" + getPackageName())));
        } catch (Exception e) {
            openWebLink("https://play.google.com/store/apps/details?id=" + getPackageName());
        }
    }

    private void updateRateButtonText() {
        float userRating = sharedPreferences.getFloat(KEY_USER_RATING, 0);
        String currentLanguage = getCurrentLanguageCode();

        if (userRating > 0) {
            if (currentLanguage.equals("ta")) {
                rateAppButton.setText("உங்கள் மதிப்பீடு: " + userRating + " ★");
            } else {
                rateAppButton.setText("Your Rating: " + userRating + " ★");
            }
        } else {
            if (currentLanguage.equals("ta")) {
                rateAppButton.setText("பயன்பாட்டை மதிப்பிடவும்");
            } else {
                rateAppButton.setText("Rate App");
            }
        }
    }

    private void openWebLink(String url) {
        try {
            Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            startActivity(intent);
        } catch (Exception e) {
            e.printStackTrace();
            Toast.makeText(this, "Cannot open link", Toast.LENGTH_SHORT).show();
        }
    }

    // Get current language code method
    public String getCurrentLanguageCode() {
        SharedPreferences prefs = getSharedPreferences("AppLanguage", MODE_PRIVATE);
        return prefs.getString("language_code", "en"); // Default to English
    }

    @Override
    public void onBackPressed() {
        super.onBackPressed();
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
    }
}
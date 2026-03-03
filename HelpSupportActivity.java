package com.example.family_wallet;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;

public class HelpSupportActivity extends BaseActivity {

    // UI Components
    private ImageView backButton;
    private TextView titleTextView;

    // Help Sections
    private CardView cardFAQ, cardContactSupport, cardLiveChat,
            cardSendFeedback, cardReportBug, cardUserGuide;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_help_support);

        initializeViews();
        setupClickListeners();
    }

    private void initializeViews() {
        backButton = findViewById(R.id.back_button);
        titleTextView = findViewById(R.id.title_text_view);

        // Initialize help sections
        cardFAQ = findViewById(R.id.card_faq);
        cardContactSupport = findViewById(R.id.card_contact_support);
        cardLiveChat = findViewById(R.id.card_live_chat);
        cardSendFeedback = findViewById(R.id.card_send_feedback);
        cardReportBug = findViewById(R.id.card_report_bug);
        cardUserGuide = findViewById(R.id.card_user_guide);
    }

    private void setupClickListeners() {
        backButton.setOnClickListener(v -> onBackPressed());

        // FAQ
        cardFAQ.setOnClickListener(v -> {
            Intent intent = new Intent(HelpSupportActivity.this, FAQActivity.class);
            startActivity(intent);
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
        });

        // Contact Support
        cardContactSupport.setOnClickListener(v -> showContactSupportOptions());

        // Live Chat
        cardLiveChat.setOnClickListener(v -> {
            Toast.makeText(this, "Live Chat feature coming soon!", Toast.LENGTH_SHORT).show();
        });

        // Send Feedback
        cardSendFeedback.setOnClickListener(v -> sendFeedbackEmail());

        // Report Bug
        cardReportBug.setOnClickListener(v -> reportBug());

        // User Guide
        cardUserGuide.setOnClickListener(v -> {
            Intent intent = new Intent(HelpSupportActivity.this, UserGuideActivity.class);
            startActivity(intent);
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
        });
    }

    private void showContactSupportOptions() {
        String[] options = {"Call Support", "Email Support", "WhatsApp Support"};

        androidx.appcompat.app.AlertDialog.Builder builder = new androidx.appcompat.app.AlertDialog.Builder(this);
        builder.setTitle("Contact Support")
                .setItems(options, (dialog, which) -> {
                    switch (which) {
                        case 0: // Call
                            Intent callIntent = new Intent(Intent.ACTION_DIAL);
                            callIntent.setData(Uri.parse("tel:+1234567890"));
                            startActivity(callIntent);
                            break;
                        case 1: // Email
                            sendSupportEmail();
                            break;
                        case 2: // WhatsApp
                            openWhatsApp();
                            break;
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void sendSupportEmail() {
        Intent emailIntent = new Intent(Intent.ACTION_SENDTO);
        emailIntent.setData(Uri.parse("mailto:support@familywallet.com"));
        emailIntent.putExtra(Intent.EXTRA_SUBJECT, "Family Wallet Support Request");

        try {
            startActivity(Intent.createChooser(emailIntent, "Send email via..."));
        } catch (android.content.ActivityNotFoundException ex) {
            Toast.makeText(this, "No email client installed.", Toast.LENGTH_SHORT).show();
        }
    }

    private void sendFeedbackEmail() {
        Intent emailIntent = new Intent(Intent.ACTION_SENDTO);
        emailIntent.setData(Uri.parse("mailto:feedback@familywallet.com"));
        emailIntent.putExtra(Intent.EXTRA_SUBJECT, "Family Wallet Feedback");
        emailIntent.putExtra(Intent.EXTRA_TEXT, "Dear Family Wallet Team,\n\n");

        try {
            startActivity(Intent.createChooser(emailIntent, "Send feedback via..."));
        } catch (android.content.ActivityNotFoundException ex) {
            Toast.makeText(this, "No email client installed.", Toast.LENGTH_SHORT).show();
        }
    }

    private void reportBug() {
        Intent emailIntent = new Intent(Intent.ACTION_SENDTO);
        emailIntent.setData(Uri.parse("mailto:bugs@familywallet.com"));
        emailIntent.putExtra(Intent.EXTRA_SUBJECT, "Bug Report - Family Wallet");
        emailIntent.putExtra(Intent.EXTRA_TEXT,
                "Bug Description:\n" +
                        "Steps to reproduce:\n" +
                        "1. \n2. \n3. \n\n" +
                        "Expected behavior:\n" +
                        "Actual behavior:\n" +
                        "Device Model: \nAndroid Version: \nApp Version: ");

        try {
            startActivity(Intent.createChooser(emailIntent, "Report bug via..."));
        } catch (android.content.ActivityNotFoundException ex) {
            Toast.makeText(this, "No email client installed.", Toast.LENGTH_SHORT).show();
        }
    }

    private void openWhatsApp() {
        try {
            String url = "https://api.whatsapp.com/send?phone=1234567890&text=Hello%20Family%20Wallet%20Support";
            Intent intent = new Intent(Intent.ACTION_VIEW);
            intent.setData(Uri.parse(url));
            startActivity(intent);
        } catch (Exception e) {
            Toast.makeText(this, "WhatsApp not installed", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    public void onBackPressed() {
        super.onBackPressed();
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
    }
}
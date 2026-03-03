package com.example.family_wallet;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;



import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

    public class EmailVerificationActivity extends BaseActivity {

        private TextView emailTextView;
        private Button resendButton, continueButton;
        private FirebaseAuth mAuth;

        @Override
        protected void onCreate(Bundle savedInstanceState) {
            super.onCreate(savedInstanceState);
            setContentView(R.layout.activity_email_verification);

            mAuth = FirebaseAuth.getInstance();

            initializeViews();
            setupClickListeners();
            setUserEmail();
        }

        private void initializeViews() {
            emailTextView = findViewById(R.id.email_text_view);
            resendButton = findViewById(R.id.resend_button);
            continueButton = findViewById(R.id.continue_button);
        }

        private void setupClickListeners() {
            resendButton.setOnClickListener(v -> resendVerificationEmail());
            continueButton.setOnClickListener(v -> checkEmailVerification());
        }

        private void setUserEmail() {
            FirebaseUser user = mAuth.getCurrentUser();
            if (user != null && user.getEmail() != null) {
                emailTextView.setText(user.getEmail());
            }
        }

        private void resendVerificationEmail() {
            FirebaseUser user = mAuth.getCurrentUser();
            if (user != null) {
                user.sendEmailVerification()
                        .addOnCompleteListener(task -> {
                            if (task.isSuccessful()) {
                                Toast.makeText(this,
                                        "Verification email sent!", Toast.LENGTH_SHORT).show();
                            } else {
                                Toast.makeText(this,
                                        "Failed to send verification email", Toast.LENGTH_SHORT).show();
                            }
                        });
            }
        }

        private void checkEmailVerification() {
            FirebaseUser user = mAuth.getCurrentUser();
            if (user != null) {
                user.reload().addOnCompleteListener(task -> {
                    if (user.isEmailVerified()) {
                        // Email verified, go to main activity
                        navigateToMainActivity();
                    } else {
                        Toast.makeText(this,
                                "Please verify your email first", Toast.LENGTH_SHORT).show();
                    }
                });
            }
        }

        private void navigateToMainActivity() {
            Intent intent = new Intent(EmailVerificationActivity.this, MainActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK | Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
            finish();
        }
    }

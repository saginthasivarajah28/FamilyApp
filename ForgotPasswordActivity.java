package com.example.family_wallet;


import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.auth.FirebaseAuth;

import java.util.regex.Pattern;

public class ForgotPasswordActivity extends BaseActivity {

        // UI Components
        private TextInputEditText emailInput;
        private TextInputLayout emailInputLayout;
        private MaterialButton resetPasswordButton;
        private View backButton;
        private View loginText;

        // Firebase
        private FirebaseAuth mAuth;

        // Email pattern for validation
        private static final Pattern EMAIL_PATTERN = Pattern.compile(
                "^[A-Za-z0-9+_.-]+@(.+)$"
        );

        @Override
        protected void onCreate(Bundle savedInstanceState) {
            super.onCreate(savedInstanceState);
            setContentView(R.layout.activity_forgot_password);

            // Initialize Firebase
            mAuth = FirebaseAuth.getInstance();

            // Initialize UI Components
            initializeViews();

            // Set up click listeners
            setupClickListeners();

            // Set up text change listeners
            setupTextChangeListeners();
        }

        private void initializeViews() {
            emailInput = findViewById(R.id.email_input);
            emailInputLayout = findViewById(R.id.email_input_layout);
            resetPasswordButton = findViewById(R.id.reset_password_button);
            backButton = findViewById(R.id.back_button);
            loginText = findViewById(R.id.login_text);
        }

        private void setupClickListeners() {
            // Back button
            backButton.setOnClickListener(v -> {
                onBackPressed();
            });

            // Reset Password Button
            resetPasswordButton.setOnClickListener(v -> {
                if (validateEmail()) {
                    sendPasswordResetEmail();
                }
            });

            // Login text
            loginText.setOnClickListener(v -> {
                navigateToLogin();
            });
        }

        private void setupTextChangeListeners() {
            // Clear error when user starts typing
            emailInput.setOnFocusChangeListener((v, hasFocus) -> {
                if (hasFocus) {
                    emailInputLayout.setError(null);
                }
            });

            // Clear error on text change
            emailInput.addTextChangedListener(new SimpleTextWatcher() {
                @Override
                public void onTextChanged(CharSequence s, int start, int before, int count) {
                    emailInputLayout.setError(null);
                }
            });
        }

        private boolean validateEmail() {
            String email = emailInput.getText().toString().trim();

            if (TextUtils.isEmpty(email)) {
                emailInputLayout.setError(getString(R.string.error_email_required));
                return false;
            }

            if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                emailInputLayout.setError(getString(R.string.msg_invalid_email));
                return false;
            }

            emailInputLayout.setError(null);
            return true;
        }

        private void sendPasswordResetEmail() {
            String email = emailInput.getText().toString().trim();

            // Show loading state
            resetPasswordButton.setEnabled(false);
            resetPasswordButton.setText(R.string.msg_sending_email);

            // Send password reset email
            mAuth.sendPasswordResetEmail(email)
                    .addOnCompleteListener(task -> {
                        if (task.isSuccessful()) {
                            // Email sent successfully
                            showSuccessDialog();
                        } else {
                            // Failed to send email
                            handleResetError(task.getException());
                            resetButtonState();
                        }
                    });
        }

        private void showSuccessDialog() {
            // Create a custom success dialog
            androidx.appcompat.app.AlertDialog.Builder builder = new androidx.appcompat.app.AlertDialog.Builder(this);
            builder.setView(R.layout.dialog_reset_success);

            androidx.appcompat.app.AlertDialog dialog = builder.create();
            dialog.setCancelable(false);
            dialog.show();

            // Set up dialog buttons
            MaterialButton okButton = dialog.findViewById(R.id.ok_button);
            if (okButton != null) {
                okButton.setOnClickListener(v -> {
                    dialog.dismiss();
                    navigateToLogin();
                });
            }

            // Reset button state
            resetButtonState();
        }

        private void handleResetError(Exception exception) {
            String errorMessage = exception != null ? exception.getMessage() : "Unknown error";

            if (errorMessage.contains("no user record")) {
                emailInputLayout.setError(getString(R.string.msg_email_not_found));
            } else if (errorMessage.contains("invalid email")) {
                emailInputLayout.setError(getString(R.string.msg_invalid_email));
            } else if (errorMessage.contains("network error")) {
                Toast.makeText(this, "Network error. Please check your connection", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, getString(R.string.msg_reset_email_failed), Toast.LENGTH_SHORT).show();
            }
        }

        private void resetButtonState() {
            resetPasswordButton.setEnabled(true);
            resetPasswordButton.setText(R.string.reset_password_button);
        }

        private void navigateToLogin() {
            Intent intent = new Intent(ForgotPasswordActivity.this, LoginActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            startActivity(intent);
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
            finish();
        }

        @Override
        public void onBackPressed() {
            super.onBackPressed();
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
        }

        // Simple TextWatcher implementation
        private abstract class SimpleTextWatcher implements android.text.TextWatcher {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {}

            @Override
            public void afterTextChanged(android.text.Editable s) {}
        }
    }
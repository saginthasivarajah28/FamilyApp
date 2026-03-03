package com.example.family_wallet;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.View;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;

import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.Task;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.auth.AuthCredential;
import com.google.firebase.auth.EmailAuthProvider;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

public class ChangePasswordActivity extends BaseActivity {

    // UI Components
    private ImageView backButton;
    private TextInputEditText currentPasswordInput, newPasswordInput, confirmPasswordInput;
    private TextInputLayout currentPasswordInputLayout, newPasswordInputLayout, confirmPasswordInputLayout;
    private MaterialButton changePasswordButton;
    private View forgotPasswordText;

    // Firebase
    private FirebaseAuth mAuth;
    private FirebaseUser currentUser;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_change_password);

        // Initialize Firebase
        mAuth = FirebaseAuth.getInstance();
        currentUser = mAuth.getCurrentUser();

        // Check if user is logged in
        if (currentUser == null) {
            Toast.makeText(this, "Please login first", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        // Initialize UI Components
        initializeViews();

        // Set up click listeners
        setupClickListeners();

        // Set up text change listeners
        setupTextChangeListeners();
    }

    private void initializeViews() {
        backButton = findViewById(R.id.back_button);
        currentPasswordInput = findViewById(R.id.current_password_input);
        newPasswordInput = findViewById(R.id.new_password_input);
        confirmPasswordInput = findViewById(R.id.confirm_password_input);
        currentPasswordInputLayout = findViewById(R.id.current_password_input_layout);
        newPasswordInputLayout = findViewById(R.id.new_password_input_layout);
        confirmPasswordInputLayout = findViewById(R.id.confirm_password_input_layout);
        changePasswordButton = findViewById(R.id.change_password_button);
        forgotPasswordText = findViewById(R.id.forgot_password_text); // Correct ID
    }

    private void setupClickListeners() {
        // Back button
        backButton.setOnClickListener(v -> onBackPressed());

        // Change Password Button
        changePasswordButton.setOnClickListener(v -> {
            if (validateForm()) {
                changePassword();
            }
        });

        // Forgot Password Text - only if view is found
        if (forgotPasswordText != null) {
            forgotPasswordText.setOnClickListener(v -> {
                showForgotPasswordDialog();
            });
        }
    }

    private void setupTextChangeListeners() {
        // Clear errors when user types
        TextWatcher clearErrorWatcher = new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                // Clear all errors when user starts typing
                currentPasswordInputLayout.setError(null);
                newPasswordInputLayout.setError(null);
                confirmPasswordInputLayout.setError(null);
            }

            @Override
            public void afterTextChanged(Editable s) {}
        };

        currentPasswordInput.addTextChangedListener(clearErrorWatcher);
        newPasswordInput.addTextChangedListener(clearErrorWatcher);
        confirmPasswordInput.addTextChangedListener(clearErrorWatcher);
    }

    private boolean validateForm() {
        boolean isValid = true;

        // Validate current password
        String currentPassword = currentPasswordInput.getText().toString().trim();
        if (TextUtils.isEmpty(currentPassword)) {
            currentPasswordInputLayout.setError(getString(R.string.current_password_required));
            isValid = false;
        }

        // Validate new password
        String newPassword = newPasswordInput.getText().toString().trim();
        if (TextUtils.isEmpty(newPassword)) {
            newPasswordInputLayout.setError(getString(R.string.new_password_required));
            isValid = false;
        } else if (newPassword.length() < 6) {
            newPasswordInputLayout.setError(getString(R.string.weak_password));
            isValid = false;
        }

        // Validate confirm password
        String confirmPassword = confirmPasswordInput.getText().toString().trim();
        if (TextUtils.isEmpty(confirmPassword)) {
            confirmPasswordInputLayout.setError(getString(R.string.confirm_password_required));
            isValid = false;
        } else if (!newPassword.equals(confirmPassword)) {
            confirmPasswordInputLayout.setError(getString(R.string.passwords_dont_match));
            isValid = false;
        }

        return isValid;
    }

    private void changePassword() {
        String currentPassword = currentPasswordInput.getText().toString().trim();
        String newPassword = newPasswordInput.getText().toString().trim();

        // Show loading state
        changePasswordButton.setEnabled(false);
        changePasswordButton.setText(getString(R.string.msg_loading));

        // Get user email
        String email = currentUser.getEmail();
        if (email == null) {
            Toast.makeText(this, "User email not found", Toast.LENGTH_SHORT).show();
            resetButtonState();
            return;
        }

        // Re-authenticate user before changing password
        AuthCredential credential = EmailAuthProvider.getCredential(email, currentPassword);

        currentUser.reauthenticate(credential)
                .addOnCompleteListener(reauthTask -> {
                    if (reauthTask.isSuccessful()) {
                        // Re-authentication successful, now update password
                        updatePassword(newPassword);
                    } else {
                        // Re-authentication failed
                        currentPasswordInputLayout.setError(getString(R.string.wrong_current_password));
                        resetButtonState();
                    }
                })
                .addOnFailureListener(e -> {
                    currentPasswordInputLayout.setError("Authentication failed: " + e.getMessage());
                    resetButtonState();
                });
    }

    private void updatePassword(String newPassword) {
        currentUser.updatePassword(newPassword)
                .addOnCompleteListener(updateTask -> {
                    if (updateTask.isSuccessful()) {
                        // Password updated successfully
                        showSuccessDialog();
                    } else {
                        // Password update failed
                        Toast.makeText(ChangePasswordActivity.this,
                                getString(R.string.password_change_failed) + ": " +
                                        updateTask.getException().getMessage(),
                                Toast.LENGTH_SHORT).show();
                        resetButtonState();
                    }
                });
    }

    private void showSuccessDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Success")
                .setMessage(getString(R.string.password_changed_successfully))
                .setCancelable(false)
                .setPositiveButton("OK", (dialog, which) -> {
                    dialog.dismiss();
                    // Go back to previous activity
                    finish();
                });

        AlertDialog dialog = builder.create();
        dialog.show();
        resetButtonState();
    }

    private void showForgotPasswordDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Forgot Password?")
                .setMessage("If you've forgotten your current password, you can reset it via email.")
                .setPositiveButton("Reset via Email", (dialog, which) -> {
                    dialog.dismiss();
                    navigateToForgotPassword();
                })
                .setNegativeButton("Cancel", null);

        AlertDialog dialog = builder.create();
        dialog.show();
    }

    private void navigateToForgotPassword() {
        Intent intent = new Intent(ChangePasswordActivity.this, ForgotPasswordActivity.class);
        startActivity(intent);
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
    }

    private void resetButtonState() {
        changePasswordButton.setEnabled(true);
        changePasswordButton.setText(getString(R.string.change_password_button));
    }

    @Override
    public void onBackPressed() {
        super.onBackPressed();
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
    }
}
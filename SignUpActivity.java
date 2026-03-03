package com.example.family_wallet;


import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.checkbox.MaterialCheckBox;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;
import java.util.regex.Pattern;

public class SignUpActivity extends BaseActivity {

    private TextInputEditText nameInput, emailInput, phoneInput, passwordInput, confirmPasswordInput;
    private TextInputLayout nameInputLayout, emailInputLayout, phoneInputLayout, passwordInputLayout, confirmPasswordInputLayout;
    private MaterialCheckBox termsCheckbox;
    private MaterialButton registerButton;
    private View backButton;
    private View loginText;
    private MaterialButton googleRegisterButton, facebookRegisterButton;

    // Firebase
    private FirebaseAuth mAuth;
    private FirebaseFirestore db;

    // Validation patterns
    private static final Pattern NAME_PATTERN = Pattern.compile("^[a-zA-Z\\s]{3,50}$");
    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[A-Za-z0-9+_.-]+@(.+)$");
    private static final Pattern PHONE_PATTERN = Pattern.compile("^[0-9]{10,15}$");

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_sign_up);




        // Initialize Firebase
        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        // Initialize UI Components
        initializeViews();

        // Set up click listeners
        setupClickListeners();

        // Set up text change listeners
        setupTextChangeListeners();
    }

    private void initializeViews() {
        // TextInputEditText
        nameInput = findViewById(R.id.name_input);
        emailInput = findViewById(R.id.email_input);
        phoneInput = findViewById(R.id.phone_input);
        passwordInput = findViewById(R.id.password_input);
        confirmPasswordInput = findViewById(R.id.confirm_password_input);

        // TextInputLayout
        nameInputLayout = findViewById(R.id.name_input_layout);
        emailInputLayout = findViewById(R.id.email_input_layout);
        phoneInputLayout = findViewById(R.id.phone_input_layout);
        passwordInputLayout = findViewById(R.id.password_input_layout);
        confirmPasswordInputLayout = findViewById(R.id.confirm_password_input_layout);

        // Other views
        termsCheckbox = findViewById(R.id.terms_checkbox);
        registerButton = findViewById(R.id.register_button);
        backButton = findViewById(R.id.back_button);
        loginText = findViewById(R.id.login_text);
        googleRegisterButton = findViewById(R.id.google_register_button);
        facebookRegisterButton = findViewById(R.id.facebook_register_button);
    }

    private void setupClickListeners() {
        // Back button
        backButton.setOnClickListener(v -> {
            onBackPressed();
        });

        // Register Button
        registerButton.setOnClickListener(v -> {
            if (validateForm()) {
                performRegistration();
            }
        });

        // Login text
        loginText.setOnClickListener(v -> {
            navigateToLogin();
        });

        // Google Register
        googleRegisterButton.setOnClickListener(v -> {
            Toast.makeText(SignUpActivity.this, "Google Registration Coming Soon", Toast.LENGTH_SHORT).show();
        });

        // Facebook Register
        facebookRegisterButton.setOnClickListener(v -> {
            Toast.makeText(SignUpActivity.this, "Facebook Registration Coming Soon", Toast.LENGTH_SHORT).show();
        });
    }

    private void setupTextChangeListeners() {
        // Clear errors when user starts typing
        nameInput.setOnFocusChangeListener((v, hasFocus) -> {
            if (hasFocus) {
                nameInputLayout.setError(null);
            }
        });

        emailInput.setOnFocusChangeListener((v, hasFocus) -> {
            if (hasFocus) {
                emailInputLayout.setError(null);
            }
        });

        phoneInput.setOnFocusChangeListener((v, hasFocus) -> {
            if (hasFocus) {
                phoneInputLayout.setError(null);
            }
        });

        passwordInput.setOnFocusChangeListener((v, hasFocus) -> {
            if (hasFocus) {
                passwordInputLayout.setError(null);
            }
        });

        confirmPasswordInput.setOnFocusChangeListener((v, hasFocus) -> {
            if (hasFocus) {
                confirmPasswordInputLayout.setError(null);
            }
        });
    }

    private boolean validateForm() {
        boolean isValid = true;

        if (!validateName()) {
            isValid = false;
        }

        if (!validateEmail()) {
            isValid = false;
        }

        if (!validatePhone()) {
            isValid = false;
        }

        if (!validatePassword()) {
            isValid = false;
        }

        if (!validateConfirmPassword()) {
            isValid = false;
        }

        if (!validateTerms()) {
            isValid = false;
        }

        return isValid;
    }

    private boolean validateName() {
        String name = nameInput.getText().toString().trim();

        if (TextUtils.isEmpty(name)) {
            nameInputLayout.setError(getString(R.string.error_name_required));
            return false;
        }

        if (!NAME_PATTERN.matcher(name).matches()) {
            nameInputLayout.setError(getString(R.string.error_name_invalid));
            return false;
        }

        nameInputLayout.setError(null);
        return true;
    }

    private boolean validateEmail() {
        String email = emailInput.getText().toString().trim();

        if (TextUtils.isEmpty(email)) {
            emailInputLayout.setError(getString(R.string.error_email_required));
            return false;
        }

        if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            emailInputLayout.setError(getString(R.string.error_invalid_email));
            return false;
        }

        emailInputLayout.setError(null);
        return true;
    }

    private boolean validatePhone() {
        String phone = phoneInput.getText().toString().trim();

        if (TextUtils.isEmpty(phone)) {
            phoneInputLayout.setError(getString(R.string.error_phone_required));
            return false;
        }

        if (!PHONE_PATTERN.matcher(phone).matches()) {
            phoneInputLayout.setError(getString(R.string.error_invalid_phone));
            return false;
        }

        phoneInputLayout.setError(null);
        return true;
    }

    private boolean validatePassword() {
        String password = passwordInput.getText().toString().trim();

        if (TextUtils.isEmpty(password)) {
            passwordInputLayout.setError(getString(R.string.error_password_required));
            return false;
        }

        if (password.length() < 6) {
            passwordInputLayout.setError(getString(R.string.error_password_length));
            return false;
        }

        passwordInputLayout.setError(null);
        return true;
    }

    private boolean validateConfirmPassword() {
        String password = passwordInput.getText().toString().trim();
        String confirmPassword = confirmPasswordInput.getText().toString().trim();

        if (TextUtils.isEmpty(confirmPassword)) {
            confirmPasswordInputLayout.setError(getString(R.string.error_password_required));
            return false;
        }

        if (!password.equals(confirmPassword)) {
            confirmPasswordInputLayout.setError(getString(R.string.error_password_mismatch));
            return false;
        }

        confirmPasswordInputLayout.setError(null);
        return true;
    }

    private boolean validateTerms() {
        if (!termsCheckbox.isChecked()) {
            Toast.makeText(this, R.string.error_terms_not_accepted, Toast.LENGTH_SHORT).show();
            return false;
        }
        return true;
    }

    private void performRegistration() {

        String name = nameInput.getText().toString().trim();
        String email = emailInput.getText().toString().trim();
        String phone = phoneInput.getText().toString().trim();
        String password = passwordInput.getText().toString().trim();

        // 🔹 Basic validation
        if (name.isEmpty() || email.isEmpty() || phone.isEmpty() || password.isEmpty()) {
            Toast.makeText(this, "Please fill all fields", Toast.LENGTH_SHORT).show();
            return;
        }

        if (password.length() < 6) {
            Toast.makeText(this, "Password must be at least 6 characters", Toast.LENGTH_SHORT).show();
            return;
        }

        // 🔹 Firebase Authentication
        mAuth.createUserWithEmailAndPassword(email, password)
                .addOnCompleteListener(this, task -> {

                    if (task.isSuccessful()) {

                        FirebaseUser firebaseUser = mAuth.getCurrentUser();

                        if (firebaseUser != null) {

                            // 🔹 Save user data to Firestore
                            saveUserToFirestore(firebaseUser.getUid(), name, email, phone);

                            // 🔹 Save name locally for dashboard
                            getSharedPreferences("FamilyWalletPrefs", MODE_PRIVATE)
                                    .edit()
                                    .putString("username", name)
                                    .apply();

                            Toast.makeText(
                                    this,
                                    getString(R.string.msg_registration_success),
                                    Toast.LENGTH_LONG
                            ).show();

                            navigateToMainActivity();
                        }

                    } else {
                        Toast.makeText(
                                this,
                                "Registration failed: " + task.getException().getMessage(),
                                Toast.LENGTH_LONG
                        ).show();
                    }

                }); // ✅ THIS LINE WAS MISSING



        // Show loading state
        registerButton.setEnabled(false);
        registerButton.setText(R.string.msg_loading);

        // Create user with Firebase Authentication
        mAuth.createUserWithEmailAndPassword(email, password)
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        // User created successfully
                        FirebaseUser firebaseUser = mAuth.getCurrentUser();
                        if (firebaseUser != null) {
                            // Save additional user data to Firestore
                            saveUserToFirestore(firebaseUser.getUid(), name, email, phone);

                            // Show success message
                            Toast.makeText(SignUpActivity.this,
                                    R.string.msg_registration_success, Toast.LENGTH_LONG).show();

                            // Navigate directly to MainActivity
                            navigateToMainActivity();
                        }
                    } else {
                        // Registration failed
                        handleRegistrationError(task.getException());
                        resetRegisterButton();
                    }
                });
    }

    private void saveUserToFirestore(String userId, String name, String email, String phone) {
        // Create user data map
        Map<String, Object> user = new HashMap<>();
        user.put("name", name);
        user.put("email", email);
        user.put("phone", phone);
        user.put("createdAt", System.currentTimeMillis());
        user.put("totalBalance", 0.0);
        user.put("currency", "INR");

        // Add initial categories
        Map<String, Object> categories = new HashMap<>();
        categories.put("Food", true);
        categories.put("Travel", true);
        categories.put("Utilities", true);
        categories.put("Shopping", true);
        categories.put("Education", true);
        categories.put("Healthcare", true);
        categories.put("Loans", true);
        categories.put("Entertainment", true);
        categories.put("Other", true);
        user.put("categories", categories);

        // Save to Firestore
        db.collection("users")
                .document(userId)
                .set(user)
                .addOnSuccessListener(aVoid -> {
                    // User data saved successfully
                })
                .addOnFailureListener(e -> {
                    // Handle error
                    Toast.makeText(SignUpActivity.this,
                            "Failed to save user data: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }

    private void handleRegistrationError(Exception exception) {
        String errorMessage = exception != null ? exception.getMessage() : "Unknown error";

        if (errorMessage.contains("email address is already in use")) {
            emailInputLayout.setError("Email already registered");
        } else if (errorMessage.contains("password is too weak")) {
            passwordInputLayout.setError("Password is too weak");
        } else if (errorMessage.contains("invalid email")) {
            emailInputLayout.setError("Invalid email format");
        } else {
            Toast.makeText(SignUpActivity.this,
                    R.string.msg_registration_failed, Toast.LENGTH_SHORT).show();
        }
    }

    private void resetRegisterButton() {
        registerButton.setEnabled(true);
        registerButton.setText(R.string.create_account_button);
    }

    private void navigateToMainActivity() {
        // Navigate directly to MainActivity
        Intent intent = new Intent(SignUpActivity.this, MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK | Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(intent);
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
        finish();
    }

    private void navigateToLogin() {
        Intent intent = new Intent(SignUpActivity.this, LoginActivity.class);
        startActivity(intent);
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
        finish();
    }


}
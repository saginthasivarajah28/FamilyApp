package com.example.family_wallet;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.family_wallet.models.LoginHistory;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;

public class LoginActivity extends BaseActivity {

    // UI Components
    private TextInputEditText emailInput, passwordInput;
    private TextInputLayout emailInputLayout, passwordInputLayout;
    private MaterialButton loginButton;
    private TextView forgotPasswordText, signupText;
    private MaterialButton googleLoginButton, facebookLoginButton;

    // Firebase Authentication
    private FirebaseAuth mAuth;
    private FirebaseFirestore db;

    private boolean isEmailValid = false;
    private boolean isPasswordValid = false;

    // Constants
    private static final String TAG = "LoginActivity";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        // Initialize Firebase Auth and Firestore
        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        // Initialize UI Components
        initializeViews();

        // Set up click listeners
        setupClickListeners();

        // Set up text change listeners for real-time validation
        setupTextChangeListeners();
    }

    @Override
    protected void onStart() {
        super.onStart();
        // Check if user is already signed in
        FirebaseUser currentUser = mAuth.getCurrentUser();
        if (currentUser != null) {
            // User is already logged in, redirect to main activity
            navigateToMainActivity();
        }
    }

    private void initializeViews() {
        emailInput = findViewById(R.id.email_input);
        passwordInput = findViewById(R.id.password_input);
        emailInputLayout = findViewById(R.id.email_input_layout);
        passwordInputLayout = findViewById(R.id.password_input_layout);
        loginButton = findViewById(R.id.login_button);
        forgotPasswordText = findViewById(R.id.forgot_password_text);
        signupText = findViewById(R.id.signup_text);
        googleLoginButton = findViewById(R.id.google_login_button);
        facebookLoginButton = findViewById(R.id.facebook_login_button);
    }

    private void setupClickListeners() {
        // Login Button Click
        loginButton.setOnClickListener(v -> {
            if (validateForm()) {
                performLogin();
            }
        });

        // Forgot Password Click
        forgotPasswordText.setOnClickListener(v -> {
            // Navigate to Forgot Password Activity
            startActivity(new Intent(LoginActivity.this, ForgotPasswordActivity.class));
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
        });

        // Sign Up Click
        signupText.setOnClickListener(v -> {
            // Navigate to Sign Up Activity
            startActivity(new Intent(LoginActivity.this, SignUpActivity.class));
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
        });

        // Google Login Click
        googleLoginButton.setOnClickListener(v -> {
            // Implement Google Sign In
            Toast.makeText(LoginActivity.this, "Google Login Coming Soon", Toast.LENGTH_SHORT).show();
        });

        // Facebook Login Click
        facebookLoginButton.setOnClickListener(v -> {
            // Implement Facebook Sign In
            Toast.makeText(LoginActivity.this, "Facebook Login Coming Soon", Toast.LENGTH_SHORT).show();
        });
    }

    private void setupTextChangeListeners() {
        // Email validation on text change
        emailInput.setOnFocusChangeListener((v, hasFocus) -> {
            if (!hasFocus) {
                validateEmail();
            }
        });

        // Password validation on text change
        passwordInput.setOnFocusChangeListener((v, hasFocus) -> {
            if (!hasFocus) {
                validatePassword();
            }
        });
    }

    private boolean validateForm() {
        boolean isValid = true;

        if (!validateEmail()) {
            isValid = false;
        }

        if (!validatePassword()) {
            isValid = false;
        }

        return isValid;
    }

    private boolean validateEmail() {
        String email = emailInput.getText().toString().trim();

        if (TextUtils.isEmpty(email)) {
            emailInputLayout.setError(getString(R.string.error_email_required));
            isEmailValid = false;
            return false;
        }

        if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            emailInputLayout.setError(getString(R.string.error_invalid_email));
            isEmailValid = false;
            return false;
        }

        emailInputLayout.setError(null);
        emailInputLayout.setErrorEnabled(false);
        isEmailValid = true;
        return true;
    }

    private boolean validatePassword() {
        String password = passwordInput.getText().toString().trim();

        if (TextUtils.isEmpty(password)) {
            passwordInputLayout.setError(getString(R.string.error_password_required));
            isPasswordValid = false;
            return false;
        }

        if (password.length() < 6) {
            passwordInputLayout.setError(getString(R.string.error_password_length));
            isPasswordValid = false;
            return false;
        }

        passwordInputLayout.setError(null);
        passwordInputLayout.setErrorEnabled(false);
        isPasswordValid = true;
        return true;
    }

    private void performLogin() {
        String email = emailInput.getText().toString().trim();
        String password = passwordInput.getText().toString().trim();

        // Show loading state
        loginButton.setEnabled(false);
        loginButton.setText(R.string.msg_loading);

        // Authenticate with Firebase
        mAuth.signInWithEmailAndPassword(email, password)
                .addOnCompleteListener(this, task -> {
                    if (task.isSuccessful()) {
                        // Login successful
                        FirebaseUser user = mAuth.getCurrentUser();
                        if (user != null) {
                            // Log successful login
                            logLoginToHistory(true, "Email & Password", email);

                            Toast.makeText(LoginActivity.this,
                                    R.string.msg_login_success, Toast.LENGTH_SHORT).show();
                            navigateToMainActivity();
                        }
                    } else {
                        // Login failed - log failed attempt
                        logFailedLogin(email);

                        Toast.makeText(LoginActivity.this,
                                R.string.msg_login_failed, Toast.LENGTH_SHORT).show();
                        resetLoginButton();
                    }
                })
                .addOnFailureListener(e -> {
                    // Handle specific errors
                    logFailedLogin(email);

                    String errorMessage = e.getMessage();
                    if (errorMessage != null) {
                        if (errorMessage.contains("no user record")) {
                            emailInputLayout.setError("No account found with this email");
                        } else if (errorMessage.contains("password is invalid")) {
                            passwordInputLayout.setError("Invalid password");
                        } else {
                            Toast.makeText(LoginActivity.this,
                                    errorMessage, Toast.LENGTH_SHORT).show();
                        }
                    }
                    resetLoginButton();
                });
    }

    /**
     * Log login attempt to history - SUCCESSFUL LOGIN
     */
    private void logLoginToHistory(boolean success, String loginMethod, String emailAttempt) {
        FirebaseUser currentUser = mAuth.getCurrentUser();
        if (currentUser == null) {
            Log.d(TAG, "User is null, cannot log login history");
            return;
        }

        try {
            // Get device info
            String deviceModel = android.os.Build.MODEL;
            String deviceBrand = android.os.Build.BRAND;
            String androidVersion = "Android " + android.os.Build.VERSION.RELEASE;

            // Get location (simulated - you can implement real location later)
            String location = getCurrentLocation();

            // Create login history object
            LoginHistory loginHistory = new LoginHistory(
                    deviceModel,
                    deviceBrand,
                    androidVersion,
                    location,
                    loginMethod,
                    success
            );

            // Save to Firestore
            Map<String, Object> loginMap = new HashMap<>();
            loginMap.put("deviceModel", loginHistory.getDeviceModel());
            loginMap.put("deviceBrand", loginHistory.getDeviceBrand());
            loginMap.put("androidVersion", loginHistory.getAndroidVersion());
            loginMap.put("location", loginHistory.getLocation());
            loginMap.put("loginMethod", loginHistory.getLoginMethod());
            loginMap.put("success", loginHistory.isSuccess());
            loginMap.put("timestamp", loginHistory.getTimestamp());
            loginMap.put("emailAttempt", emailAttempt); // Email used in login attempt

            db.collection("users")
                    .document(currentUser.getUid())
                    .collection("login_history")
                    .add(loginMap)
                    .addOnSuccessListener(documentReference -> {
                        Log.d(TAG, "Login logged to history: " + (success ? "SUCCESS" : "FAILED"));
                    })
                    .addOnFailureListener(e -> {
                        Log.e(TAG, "Error logging login: ", e);
                    });

        } catch (Exception e) {
            Log.e(TAG, "Error in logLoginToHistory: ", e);
        }
    }

    /**
     * Log failed login attempt - For NON-EXISTENT users
     */
    private void logFailedLogin(String emailAttempt) {
        try {
            // Get device info
            String deviceModel = android.os.Build.MODEL;
            String deviceBrand = android.os.Build.BRAND;
            String androidVersion = "Android " + android.os.Build.VERSION.RELEASE;

            // Get location (simulated)
            String location = getCurrentLocation();

            // Create login history object for failed attempt
            LoginHistory loginHistory = new LoginHistory(
                    deviceModel,
                    deviceBrand,
                    androidVersion,
                    location,
                    "Email & Password",
                    false // Failed
            );

            // Save to Firestore in a special collection for failed attempts
            Map<String, Object> loginMap = new HashMap<>();
            loginMap.put("deviceModel", loginHistory.getDeviceModel());
            loginMap.put("deviceBrand", loginHistory.getDeviceBrand());
            loginMap.put("androidVersion", loginHistory.getAndroidVersion());
            loginMap.put("location", loginHistory.getLocation());
            loginMap.put("loginMethod", loginHistory.getLoginMethod());
            loginMap.put("success", loginHistory.isSuccess());
            loginMap.put("timestamp", loginHistory.getTimestamp());
            loginMap.put("emailAttempt", emailAttempt);
            loginMap.put("userId", "unknown"); // No user ID for failed attempts

            // Save to a separate collection for failed login attempts
            db.collection("failed_login_attempts")
                    .add(loginMap)
                    .addOnSuccessListener(documentReference -> {
                        Log.d(TAG, "Failed login logged: " + emailAttempt);
                    })
                    .addOnFailureListener(e -> {
                        Log.e(TAG, "Error logging failed login: ", e);
                    });

        } catch (Exception e) {
            Log.e(TAG, "Error in logFailedLogin: ", e);
        }
    }

    /**
     * Get current location (simulated - replace with real implementation)
     */
    private String getCurrentLocation() {
        // Simulated location - In real app, use:
        // 1. FusedLocationProviderClient for GPS location
        // 2. Network location provider
        // 3. Or use IP-based location services

        // For now, return a simulated location
        return "Unknown Location";

        /*
        // Real implementation example:
        // Add these permissions to AndroidManifest.xml:
        // <uses-permission android:name="android.permission.ACCESS_FINE_LOCATION" />
        // <uses-permission android:name="android.permission.ACCESS_COARSE_LOCATION" />

        FusedLocationProviderClient fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);

        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED &&
            ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            return "Location permission required";
        }

        fusedLocationClient.getLastLocation()
            .addOnSuccessListener(this, location -> {
                if (location != null) {
                    double latitude = location.getLatitude();
                    double longitude = location.getLongitude();
                    return "Lat: " + latitude + ", Lon: " + longitude;
                }
            });
        */
    }

    private void resetLoginButton() {
        loginButton.setEnabled(true);
        loginButton.setText(R.string.login_button);
    }

    private void navigateToMainActivity() {
        Intent intent = new Intent(LoginActivity.this, MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK | Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(intent);
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
        finish();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        // Clean up if needed
    }
}
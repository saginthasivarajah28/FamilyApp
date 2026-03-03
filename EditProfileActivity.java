package com.example.family_wallet;

import android.app.DatePickerDialog;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.widget.ArrayAdapter;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.WindowCompat;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

import de.hdodenhof.circleimageview.CircleImageView;

public class EditProfileActivity extends BaseActivity {

    // UI Components
    private CircleImageView profileImage;
    private com.google.android.material.floatingactionbutton.FloatingActionButton changePictureButton;
    private TextInputEditText nameInput, emailInput, phoneInput, dobInput;
    private com.google.android.material.textfield.MaterialAutoCompleteTextView genderInput;
    private TextInputLayout nameInputLayout, emailInputLayout, phoneInputLayout, genderInputLayout, dobInputLayout;
    private com.google.android.material.card.MaterialCardView changePasswordCard, deleteAccountCard;
    private android.widget.ImageView backButton;
    private android.widget.TextView saveButton;

    // Firebase
    private FirebaseAuth mAuth;
    private FirebaseFirestore db;
    private FirebaseUser currentUser;

    // Image Picker
    private ActivityResultLauncher<String> imagePickerLauncher;
    private Uri profileImageUri = null;

    // Validation patterns
    private static final Pattern NAME_PATTERN = Pattern.compile("^[a-zA-Z\\s]{3,50}$");
    private static final Pattern PHONE_PATTERN = Pattern.compile("^[0-9]{10,15}$");

    // Gender options
    private final String[] genders = {"Male", "Female", "Other", "Prefer not to say"};

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        // FIXED: Use Theme.FamilyWallet instead of Theme_Material3_Light_NoActionBar
        setTheme(R.style.Theme_FamilyWallet);

        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_edit_profile);

        // Edge-to-edge
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        }

        // Initialize Firebase
        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();
        currentUser = mAuth.getCurrentUser();

        // Initialize UI
        initializeViews();
        setupImagePicker();
        setupClickListeners();
        setupTextChangeListeners();
        setupGenderDropdown();
        setupDatePicker();

        // Load user data
        loadUserData();
    }

    private void initializeViews() {
        // Header
        backButton = findViewById(R.id.back_button);
        saveButton = findViewById(R.id.save_button);

        // Profile Image
        profileImage = findViewById(R.id.profile_image);
        changePictureButton = findViewById(R.id.change_picture_button);

        // Input fields
        nameInput = findViewById(R.id.name_input);
        emailInput = findViewById(R.id.email_input);
        phoneInput = findViewById(R.id.phone_input);
        genderInput = findViewById(R.id.gender_input);
        dobInput = findViewById(R.id.dob_input);

        // Input layouts
        nameInputLayout = findViewById(R.id.name_input_layout);
        emailInputLayout = findViewById(R.id.email_input_layout);
        phoneInputLayout = findViewById(R.id.phone_input_layout);
        genderInputLayout = findViewById(R.id.gender_input_layout);
        dobInputLayout = findViewById(R.id.dob_input_layout);

        // Cards
        changePasswordCard = findViewById(R.id.change_password_card);
        deleteAccountCard = findViewById(R.id.delete_account_card);
    }

    private void setupImagePicker() {
        imagePickerLauncher = registerForActivityResult(
                new ActivityResultContracts.GetContent(),
                uri -> {
                    if (uri != null) {
                        profileImageUri = uri;
                        profileImage.setImageURI(uri);
                        Toast.makeText(this, "Profile picture selected", Toast.LENGTH_SHORT).show();
                    }
                }
        );
    }

    private void setupClickListeners() {
        // Back button
        backButton.setOnClickListener(v -> onBackPressed());

        // Save button
        saveButton.setOnClickListener(v -> saveProfile());

        // Change profile picture
        changePictureButton.setOnClickListener(v -> showImagePickerDialog());
        profileImage.setOnClickListener(v -> showImagePickerDialog());

        // Change password
        changePasswordCard.setOnClickListener(v -> navigateToChangePassword());

        // Delete account
        deleteAccountCard.setOnClickListener(v -> showDeleteAccountDialog());

        // Date of Birth picker
        dobInput.setOnClickListener(v -> showDatePickerDialog());
        if (dobInputLayout != null) {
            dobInputLayout.setEndIconOnClickListener(v -> showDatePickerDialog());
        }
    }

    private void setupTextChangeListeners() {
        // Clear errors when user types
        nameInput.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override
            public void afterTextChanged(Editable s) {
                if (nameInputLayout != null) {
                    nameInputLayout.setError(null);
                }
            }
        });

        emailInput.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override
            public void afterTextChanged(Editable s) {
                if (emailInputLayout != null) {
                    emailInputLayout.setError(null);
                }
            }
        });

        phoneInput.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override
            public void afterTextChanged(Editable s) {
                if (phoneInputLayout != null) {
                    phoneInputLayout.setError(null);
                }
            }
        });
    }

    private void setupGenderDropdown() {
        // Create adapter for gender dropdown
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this,
                android.R.layout.simple_dropdown_item_1line, genders);

        genderInput.setAdapter(adapter);

        genderInput.setOnItemClickListener((parent, view, position, id) -> {
            String selectedGender = (String) parent.getItemAtPosition(position);
            genderInput.setText(selectedGender);
        });

        // Show dropdown when clicked
        genderInput.setOnClickListener(v -> genderInput.showDropDown());
    }

    private void setupDatePicker() {
        // Setup date picker for DOB
        if (dobInput != null) {
            dobInput.setFocusable(false);
            dobInput.setClickable(true);
        }
    }

    private void showDatePickerDialog() {
        Calendar calendar = Calendar.getInstance();
        int year = calendar.get(Calendar.YEAR);
        int month = calendar.get(Calendar.MONTH);
        int day = calendar.get(Calendar.DAY_OF_MONTH);

        DatePickerDialog datePickerDialog = new DatePickerDialog(
                this,
                (view, selectedYear, selectedMonth, selectedDay) -> {
                    Calendar selectedDate = Calendar.getInstance();
                    selectedDate.set(selectedYear, selectedMonth, selectedDay);
                    SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault());
                    if (dobInput != null) {
                        dobInput.setText(sdf.format(selectedDate.getTime()));
                    }
                },
                year, month, day
        );

        // Set max date to today (can't select future date)
        datePickerDialog.getDatePicker().setMaxDate(System.currentTimeMillis());
        datePickerDialog.show();
    }

    private void showImagePickerDialog() {
        new MaterialAlertDialogBuilder(this)
                .setTitle("Change Profile Picture")
                .setItems(new String[]{"Take Photo", "Choose from Gallery", "Remove Picture"}, (dialog, which) -> {
                    switch (which) {
                        case 0:
                            // Take Photo
                            Toast.makeText(this, "Camera feature coming soon", Toast.LENGTH_SHORT).show();
                            break;
                        case 1:
                            // Choose from Gallery
                            imagePickerLauncher.launch("image/*");
                            break;
                        case 2:
                            // Remove Picture
                            profileImage.setImageResource(R.drawable.ic_profile_default);
                            profileImageUri = null;
                            Toast.makeText(this, "Profile picture removed", Toast.LENGTH_SHORT).show();
                            break;
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void loadUserData() {
        if (currentUser == null) {
            Toast.makeText(this, "User not logged in", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        // Load from Firestore
        db.collection("users")
                .document(currentUser.getUid())
                .get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (documentSnapshot.exists()) {
                        // Set name
                        String name = documentSnapshot.getString("name");
                        if (name != null && !name.isEmpty() && nameInput != null) {
                            nameInput.setText(name);
                        }

                        // Set email (from Firebase Auth)
                        if (emailInput != null) {
                            emailInput.setText(currentUser.getEmail());
                        }

                        // Set phone
                        String phone = documentSnapshot.getString("phone");
                        if (phone != null && !phone.isEmpty() && phoneInput != null) {
                            phoneInput.setText(phone);
                        }

                        // Set gender
                        String gender = documentSnapshot.getString("gender");
                        if (gender != null && !gender.isEmpty() && genderInput != null) {
                            genderInput.setText(gender);
                        }

                        // Set date of birth
                        String dob = documentSnapshot.getString("dob");
                        if (dob != null && !dob.isEmpty() && dobInput != null) {
                            dobInput.setText(dob);
                        }

                        // Load profile image URL if exists
                        String profileImageUrl = documentSnapshot.getString("profileImageUrl");
                        if (profileImageUrl != null && !profileImageUrl.isEmpty()) {
                            // TODO: Use Glide or Picasso to load image
                            // Glide.with(this).load(profileImageUrl).into(profileImage);
                        }
                    } else {
                        // If no Firestore document, use basic info
                        if (emailInput != null) {
                            emailInput.setText(currentUser.getEmail());
                        }
                        if (nameInput != null) {
                            nameInput.setText(getSharedPreferences("FamilyWalletPrefs", MODE_PRIVATE)
                                    .getString("username", ""));
                        }
                    }
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(this, "Failed to load user data", Toast.LENGTH_SHORT).show();
                    // Fallback to SharedPreferences
                    loadFromSharedPreferences();
                });
    }

    private void loadFromSharedPreferences() {
        android.content.SharedPreferences prefs = getSharedPreferences("FamilyWalletPrefs", MODE_PRIVATE);

        if (nameInput != null) {
            nameInput.setText(prefs.getString("username", ""));
        }
        if (emailInput != null) {
            emailInput.setText(prefs.getString("email", ""));
        }
        if (phoneInput != null) {
            phoneInput.setText(prefs.getString("phone", ""));
        }
        if (genderInput != null) {
            genderInput.setText(prefs.getString("gender", ""));
        }
        if (dobInput != null) {
            dobInput.setText(prefs.getString("dob", ""));
        }
    }

    private boolean validateForm() {
        boolean isValid = true;

        // Validate Name
        String name = nameInput != null ? nameInput.getText().toString().trim() : "";
        if (TextUtils.isEmpty(name)) {
            if (nameInputLayout != null) {
                nameInputLayout.setError("Full name is required");
            }
            isValid = false;
        } else if (!NAME_PATTERN.matcher(name).matches()) {
            if (nameInputLayout != null) {
                nameInputLayout.setError("Enter a valid name (3-50 characters)");
            }
            isValid = false;
        }

        // Validate Email
        String email = emailInput != null ? emailInput.getText().toString().trim() : "";
        if (TextUtils.isEmpty(email)) {
            if (emailInputLayout != null) {
                emailInputLayout.setError("Email is required");
            }
            isValid = false;
        } else if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            if (emailInputLayout != null) {
                emailInputLayout.setError("Enter a valid email address");
            }
            isValid = false;
        }

        // Validate Phone (optional)
        String phone = phoneInput != null ? phoneInput.getText().toString().trim() : "";
        if (!TextUtils.isEmpty(phone) && !PHONE_PATTERN.matcher(phone).matches()) {
            if (phoneInputLayout != null) {
                phoneInputLayout.setError("Enter a valid phone number (10-15 digits)");
            }
            isValid = false;
        }

        return isValid;
    }

    private void saveProfile() {
        if (!validateForm()) {
            return;
        }

        if (currentUser == null) {
            Toast.makeText(this, "User not logged in", Toast.LENGTH_SHORT).show();
            return;
        }

        // Show loading
        if (saveButton != null) {
            saveButton.setEnabled(false);
            saveButton.setText("Saving...");
        }

        // Get values
        String name = nameInput != null ? nameInput.getText().toString().trim() : "";
        String email = emailInput != null ? emailInput.getText().toString().trim() : "";
        String phone = phoneInput != null ? phoneInput.getText().toString().trim() : "";
        String gender = genderInput != null ? genderInput.getText().toString().trim() : "";
        String dob = dobInput != null ? dobInput.getText().toString().trim() : "";

        // Check if email changed
        String currentEmail = currentUser.getEmail();
        boolean emailChanged = !email.equals(currentEmail);

        if (emailChanged) {
            // Update email in Firebase Auth
            currentUser.updateEmail(email)
                    .addOnCompleteListener(task -> {
                        if (task.isSuccessful()) {
                            // Email updated successfully, now update Firestore
                            updateFirestoreData(name, phone, gender, dob, email);
                        } else {
                            if (saveButton != null) {
                                saveButton.setEnabled(true);
                                saveButton.setText("Save");
                            }
                            Toast.makeText(this, "Failed to update email: " +
                                    task.getException().getMessage(), Toast.LENGTH_SHORT).show();
                        }
                    });
        } else {
            // Email not changed, just update Firestore
            updateFirestoreData(name, phone, gender, dob, email);
        }
    }

    private void updateFirestoreData(String name, String phone, String gender, String dob, String email) {
        Map<String, Object> userUpdates = new HashMap<>();
        userUpdates.put("name", name);
        userUpdates.put("phone", phone);
        userUpdates.put("gender", gender);
        userUpdates.put("dob", dob);
        userUpdates.put("email", email);

        db.collection("users")
                .document(currentUser.getUid())
                .update(userUpdates)
                .addOnSuccessListener(aVoid -> {
                    // Save to SharedPreferences
                    android.content.SharedPreferences.Editor editor =
                            getSharedPreferences("FamilyWalletPrefs", MODE_PRIVATE).edit();
                    editor.putString("username", name);
                    editor.putString("email", email);
                    editor.putString("phone", phone);
                    editor.putString("gender", gender);
                    editor.putString("dob", dob);
                    editor.apply();

                    // Return result to ProfileActivity
                    Intent resultIntent = new Intent();
                    resultIntent.putExtra("updatedName", name);
                    resultIntent.putExtra("updatedEmail", email);
                    setResult(RESULT_OK, resultIntent);

                    Toast.makeText(this, "Profile updated successfully", Toast.LENGTH_SHORT).show();
                    finish();
                })
                .addOnFailureListener(e -> {
                    if (saveButton != null) {
                        saveButton.setEnabled(true);
                        saveButton.setText("Save");
                    }
                    Toast.makeText(this, "Failed to update profile: " + e.getMessage(),
                            Toast.LENGTH_SHORT).show();
                });
    }

    private void navigateToChangePassword() {
        Intent intent = new Intent(EditProfileActivity.this, ChangePasswordActivity.class);
        startActivity(intent);
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
    }

    private void showDeleteAccountDialog() {
        new MaterialAlertDialogBuilder(this)
                .setTitle("Delete Account")
                .setMessage("Are you sure you want to delete your account? This action cannot be undone. All your data will be permanently lost.")
                .setPositiveButton("Delete", (dialog, which) -> deleteAccount())
                .setNegativeButton("Cancel", null)
                .setIcon(R.drawable.ic_delete)
                .show();
    }

    private void deleteAccount() {
        if (currentUser == null) return;

        // Show progress dialog
        android.app.ProgressDialog progressDialog = new android.app.ProgressDialog(this);
        progressDialog.setMessage("Deleting account...");
        progressDialog.setCancelable(false);
        progressDialog.show();

        // First delete from Firestore
        db.collection("users")
                .document(currentUser.getUid())
                .delete()
                .addOnSuccessListener(aVoid -> {
                    // Then delete from Firebase Auth
                    currentUser.delete()
                            .addOnCompleteListener(task -> {
                                progressDialog.dismiss();
                                if (task.isSuccessful()) {
                                    // Clear SharedPreferences
                                    getSharedPreferences("FamilyWalletPrefs", MODE_PRIVATE).edit()
                                            .clear()
                                            .apply();

                                    Toast.makeText(this, "Account deleted successfully",
                                            Toast.LENGTH_SHORT).show();

                                    // Navigate to Login
                                    Intent intent = new Intent(this, LoginActivity.class);
                                    intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK |
                                            Intent.FLAG_ACTIVITY_NEW_TASK);
                                    startActivity(intent);
                                    overridePendingTransition(android.R.anim.fade_in,
                                            android.R.anim.fade_out);
                                    finish();
                                } else {
                                    Toast.makeText(this,
                                            "Failed to delete account: " +
                                                    task.getException().getMessage(),
                                            Toast.LENGTH_SHORT).show();
                                }
                            });
                })
                .addOnFailureListener(e -> {
                    progressDialog.dismiss();
                    Toast.makeText(this, "Failed to delete user data: " + e.getMessage(),
                            Toast.LENGTH_SHORT).show();
                });
    }

    @Override
    public void onBackPressed() {
        super.onBackPressed();
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
    }
}
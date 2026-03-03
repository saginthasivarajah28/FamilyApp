package com.example.family_wallet;

import static androidx.core.content.ContextCompat.startActivity;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import com.bumptech.glide.Glide;
import com.example.family_wallet.utils.LanguageManager;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;

import java.util.HashMap;
import java.util.Map;

public class ProfileActivity extends BaseActivity {
    // UI Components
    private ImageView profileImage, backButton;
    private TextView userName, userEmail, profileTitle;
    private MaterialButton editProfileButton, logoutButton;

    // Profile Sections
    private MaterialCardView personalInfoCard, accountSettingsCard,
            securityCard, notificationCard, helpCard, aboutCard;

    // Firebase
    private FirebaseAuth mAuth;
    private FirebaseFirestore db;
    private String currentUserId;

    // For image picking
    private ActivityResultLauncher<String> imagePickerLauncher;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        // BaseActivity handles theme and language
        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_profile);

        // Initialize Firebase
        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        FirebaseUser currentUser = mAuth.getCurrentUser();
        if (currentUser != null) {
            currentUserId = currentUser.getUid();
        } else {
            redirectToLogin();
            return;
        }

        initializeViews();
        setupImagePicker();
        setupClickListeners();
        loadProfileDataFromFirestore();
    }


    private void initializeViews() {
        backButton = findViewById(R.id.back_button);
        profileTitle = findViewById(R.id.profile_title);

        profileImage = findViewById(R.id.profile_image_large);
        userName = findViewById(R.id.user_name);
        userEmail = findViewById(R.id.user_email);
        editProfileButton = findViewById(R.id.edit_profile_button);
        logoutButton = findViewById(R.id.logout_button);

        // Profile sections
        personalInfoCard = findViewById(R.id.personal_info_card);
        accountSettingsCard = findViewById(R.id.account_settings_card);
        securityCard = findViewById(R.id.security_card);
        notificationCard = findViewById(R.id.notification_card);
        helpCard = findViewById(R.id.help_card);
        aboutCard = findViewById(R.id.about_card);
    }

    private void setupImagePicker() {
        imagePickerLauncher = registerForActivityResult(
                new ActivityResultContracts.GetContent(),
                uri -> {
                    if (uri != null) {
                        uploadProfileImageToFirebase(uri);
                    }
                }
        );
    }

    private void setupClickListeners() {
        backButton.setOnClickListener(v -> onBackPressed());

        // Profile image click to change
        profileImage.setOnClickListener(v -> showImagePickerDialog());

        // Edit profile button
        editProfileButton.setOnClickListener(v -> {
            Intent intent = new Intent(ProfileActivity.this, EditProfileActivity.class);
            intent.putExtra("userId", currentUserId);
            intent.putExtra("userName", userName.getText().toString());
            intent.putExtra("userEmail", userEmail.getText().toString());
            startActivityForResult(intent, 1);
        });

        // Logout button
        logoutButton.setOnClickListener(v -> showLogoutConfirmationDialog());

        personalInfoCard.setOnClickListener(v -> {
            Intent intent = new Intent(ProfileActivity.this, PersonalInfoActivity.class);
            startActivity(intent);
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
        });

        accountSettingsCard.setOnClickListener(v -> {
            Intent intent = new Intent(ProfileActivity.this, AccountSettingsActivity.class);
            startActivity(intent);
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
        });

        securityCard.setOnClickListener(v -> {
            Intent intent = new Intent(ProfileActivity.this, SecurityActivity.class);
            startActivity(intent);
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
        });

        notificationCard.setOnClickListener(v -> {
            Intent intent = new Intent(ProfileActivity.this, NotificationSettingsActivity.class);
            startActivity(intent);
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
        });

        helpCard.setOnClickListener(v -> {
            Intent intent = new Intent(ProfileActivity.this, HelpSupportActivity.class);
            startActivity(intent);
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
        });

        aboutCard.setOnClickListener(v -> {
            Intent intent = new Intent(ProfileActivity.this, AboutActivity.class);
            startActivity(intent);
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
        });
    }

    private void loadProfileDataFromFirestore() {
        FirebaseUser currentUser = mAuth.getCurrentUser();

        if (currentUser != null) {
            // Set email from Firebase Auth
            String email = currentUser.getEmail();
            userEmail.setText(email);

            // Load user data from Firestore
            DocumentReference userRef = db.collection("users").document(currentUserId);
            userRef.get().addOnCompleteListener(task -> {
                if (task.isSuccessful()) {
                    DocumentSnapshot document = task.getResult();
                    if (document.exists()) {
                        // Get user data
                        String name = document.getString("name");
                        String phone = document.getString("phone");
                        String profileImageUrl = document.getString("profileImageUrl");

                        // Set user name
                        if (name != null && !name.isEmpty()) {
                            userName.setText(name);
                        } else {
                            // If name not found, use email prefix
                            if (email != null) {
                                String defaultName = email.split("@")[0];
                                userName.setText(defaultName);
                            }
                        }

                        // Load profile image
                        if (profileImageUrl != null && !profileImageUrl.isEmpty()) {
                            Glide.with(ProfileActivity.this)
                                    .load(profileImageUrl)
                                    .placeholder(R.drawable.ic_profile_default)
                                    .circleCrop()
                                    .into(profileImage);
                        }
                    } else {
                        // Create user document if doesn't exist
                        createUserInFirestore(currentUser);
                    }
                } else {
                    Toast.makeText(ProfileActivity.this, "Failed to load profile", Toast.LENGTH_SHORT).show();
                }
            });
        } else {
            redirectToLogin();
        }
    }

    private void createUserInFirestore(FirebaseUser currentUser) {
        String email = currentUser.getEmail();
        String defaultName = email != null ? email.split("@")[0] : "User";

        Map<String, Object> user = new HashMap<>();
        user.put("name", defaultName);
        user.put("email", email);
        user.put("phone", "");
        user.put("profileImageUrl", "");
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

        db.collection("users").document(currentUserId)
                .set(user)
                .addOnSuccessListener(aVoid -> {
                    userName.setText(defaultName);
                    userEmail.setText(email);
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(ProfileActivity.this, "Failed to create profile", Toast.LENGTH_SHORT).show();
                });
    }

    private void uploadProfileImageToFirebase(Uri imageUri) {
        StorageReference profileImageRef = FirebaseStorage.getInstance()
                .getReference("profile_images/" + currentUserId + ".jpg");

        profileImageRef.putFile(imageUri)
                .addOnSuccessListener(taskSnapshot -> {
                    profileImageRef.getDownloadUrl().addOnSuccessListener(uri -> {
                        // Save URL to Firestore
                        db.collection("users").document(currentUserId)
                                .update("profileImageUrl", uri.toString())
                                .addOnSuccessListener(aVoid -> {
                                    // Update UI
                                    Glide.with(ProfileActivity.this)
                                            .load(uri)
                                            .circleCrop()
                                            .into(profileImage);
                                    Toast.makeText(ProfileActivity.this, "Profile picture updated", Toast.LENGTH_SHORT).show();
                                });
                    });
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(ProfileActivity.this, "Failed to upload image", Toast.LENGTH_SHORT).show();
                });
    }

    private void showImagePickerDialog() {
        new MaterialAlertDialogBuilder(this)
                .setTitle("Change Profile Picture")
                .setItems(new String[]{"Take Photo", "Choose from Gallery", "Remove Picture"}, (dialog, which) -> {
                    switch (which) {
                        case 0:
                            Toast.makeText(this, "Camera feature coming soon", Toast.LENGTH_SHORT).show();
                            break;
                        case 1:
                            imagePickerLauncher.launch("image/*");
                            break;
                        case 2:
                            removeProfilePicture();
                            break;
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void removeProfilePicture() {
        // Remove from Firestore
        db.collection("users").document(currentUserId)
                .update("profileImageUrl", "")
                .addOnSuccessListener(aVoid -> {
                    profileImage.setImageResource(R.drawable.ic_profile_default);
                    Toast.makeText(this, "Profile picture removed", Toast.LENGTH_SHORT).show();
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(this, "Failed to remove picture", Toast.LENGTH_SHORT).show();
                });
    }

    private void showLogoutConfirmationDialog() {
        new MaterialAlertDialogBuilder(this)
                .setTitle("Logout")
                .setMessage("Are you sure you want to logout?")
                .setPositiveButton("Yes, Logout", (dialog, which) -> performLogout())
                .setNegativeButton("Cancel", null)
                .setIcon(R.drawable.ic_logout)
                .show();
    }

    private void performLogout() {
        // Sign out from Firebase
        mAuth.signOut();

        Toast.makeText(this, "Logged out successfully", Toast.LENGTH_SHORT).show();

        // Navigate to LoginActivity
        Intent intent = new Intent(ProfileActivity.this, LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
        finish();
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == 1 && resultCode == RESULT_OK) {
            // Reload profile data after editing
            loadProfileDataFromFirestore();
            Toast.makeText(this, "Profile updated successfully", Toast.LENGTH_SHORT).show();
        }
    }

    private void redirectToLogin() {
        Toast.makeText(this, "Please login again", Toast.LENGTH_SHORT).show();
        Intent intent = new Intent(ProfileActivity.this, LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    @Override
    public void onBackPressed() {
        super.onBackPressed();
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
    }
}
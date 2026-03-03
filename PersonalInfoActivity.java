package com.example.family_wallet;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class PersonalInfoActivity extends BaseActivity {

    // ==================== FAMILY MEMBER MODEL CLASS ====================
    public static class FamilyMember {
        private String id;
        private String name;
        private String relationship;
        private String email;
        private String phone;
        private String dateOfBirth;
        private String gender;
        private String occupation;

        // Default constructor required for Firebase
        public FamilyMember() {
        }

        public FamilyMember(String id, String name, String relationship, String email,
                            String phone, String dateOfBirth, String gender, String occupation) {
            this.id = id;
            this.name = name;
            this.relationship = relationship;
            this.email = email;
            this.phone = phone;
            this.dateOfBirth = dateOfBirth;
            this.gender = gender;
            this.occupation = occupation;
        }

        // Getters and Setters
        public String getId() {
            return id;
        }

        public void setId(String id) {
            this.id = id;
        }

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }

        public String getRelationship() {
            return relationship;
        }

        public void setRelationship(String relationship) {
            this.relationship = relationship;
        }

        public String getEmail() {
            return email;
        }

        public void setEmail(String email) {
            this.email = email;
        }

        public String getPhone() {
            return phone;
        }

        public void setPhone(String phone) {
            this.phone = phone;
        }

        public String getDateOfBirth() {
            return dateOfBirth;
        }

        public void setDateOfBirth(String dateOfBirth) {
            this.dateOfBirth = dateOfBirth;
        }

        public String getGender() {
            return gender;
        }

        public void setGender(String gender) {
            this.gender = gender;
        }

        public String getOccupation() {
            return occupation;
        }

        public void setOccupation(String occupation) {
            this.occupation = occupation;
        }

        @Override
        public String toString() {
            return name + " (" + relationship + ")";
        }
    }
    // ==================== END FAMILY MEMBER MODEL ====================

    // UI Components - FIXED: Only one declaration for editButton
    private ImageView backButton;
    private com.google.android.material.button.MaterialButton editButton; // This is MaterialButton
    private com.google.android.material.button.MaterialButton addMemberButton; // This is MaterialButton
    private TextView userName, userEmail, fullNameValue, emailValue, phoneValue,
            genderValue, dobValue, accountCreatedValue, userIdValue, accountStatusValue;
    private LinearLayout familyMembersList;

    // Firebase
    private FirebaseAuth mAuth;
    private FirebaseFirestore db;
    private FirebaseUser currentUser;
    private String currentUserId;

    // Family Members List
    private List<FamilyMember> familyMembers = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_personal_info);

        // Initialize Firebase
        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();
        currentUser = mAuth.getCurrentUser();

        if (currentUser != null) {
            currentUserId = currentUser.getUid();
        } else {
            redirectToLogin();
            return;
        }

        // Initialize UI
        initializeViews();
        setupClickListeners();
        loadUserData();
    }

    private void initializeViews() {
        // Header - FIXED: Correct types based on XML
        backButton = findViewById(R.id.back_button); // This is ImageView
        editButton = findViewById(R.id.edit_button); // This is MaterialButton

        // Profile Section
        userName = findViewById(R.id.user_name);
        userEmail = findViewById(R.id.user_email);

        // Personal Details
        fullNameValue = findViewById(R.id.full_name_value);
        emailValue = findViewById(R.id.email_value);
        phoneValue = findViewById(R.id.phone_value);
        genderValue = findViewById(R.id.gender_value);
        dobValue = findViewById(R.id.dob_value);

        // Account Information
        accountCreatedValue = findViewById(R.id.account_created_value);
        userIdValue = findViewById(R.id.user_id_value);
        accountStatusValue = findViewById(R.id.account_status_value);

        // Family Members - FIXED: add_member_button is MaterialButton in XML
        addMemberButton = findViewById(R.id.add_member_button); // This is MaterialButton
        familyMembersList = findViewById(R.id.family_members_list);
    }

    private void setupClickListeners() {
        // Back button
        backButton.setOnClickListener(v -> onBackPressed());

        // Edit button
        editButton.setOnClickListener(v -> navigateToEditProfile());

        // Add family member button
        addMemberButton.setOnClickListener(v -> showAddFamilyMemberDialog());
    }

    private void loadUserData() {
        if (currentUser == null) {
            Toast.makeText(this, "User not logged in", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        // Load from Firestore
        db.collection("users")
                .document(currentUserId)
                .get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (documentSnapshot.exists()) {
                        // Set basic information
                        String name = documentSnapshot.getString("name");
                        String email = documentSnapshot.getString("email");
                        String phone = documentSnapshot.getString("phone");
                        String gender = documentSnapshot.getString("gender");
                        String dob = documentSnapshot.getString("dob");
                        Long createdAt = documentSnapshot.getLong("createdAt");

                        // Set values
                        if (name != null && !name.isEmpty()) {
                            userName.setText(name);
                            fullNameValue.setText(name);
                        } else {
                            userName.setText("User");
                            fullNameValue.setText("Not set");
                        }

                        if (email != null && !email.isEmpty()) {
                            userEmail.setText(email);
                            emailValue.setText(email);
                        } else {
                            userEmail.setText("No email");
                            emailValue.setText("Not set");
                        }

                        phoneValue.setText(phone != null && !phone.isEmpty() ? phone : "Not set");
                        genderValue.setText(gender != null && !gender.isEmpty() ? gender : "Not set");
                        dobValue.setText(dob != null && !dob.isEmpty() ? dob : "Not set");

                        // Set account information
                        if (createdAt != null) {
                            String formattedDate = new SimpleDateFormat("dd MMMM, yyyy", Locale.getDefault())
                                    .format(new Date(createdAt));
                            accountCreatedValue.setText(formattedDate);
                        } else {
                            accountCreatedValue.setText("Not available");
                        }

                        // Set user ID (short version of Firebase UID)
                        String userId = currentUser.getUid();
                        if (userId.length() > 8) {
                            userIdValue.setText("ID-" + userId.substring(0, 8).toUpperCase());
                        } else {
                            userIdValue.setText("ID-" + userId.toUpperCase());
                        }

                        // Check if account is verified
                        boolean isEmailVerified = currentUser.isEmailVerified();
                        accountStatusValue.setText(isEmailVerified ? "Verified" : "Unverified");
                        accountStatusValue.setTextColor(isEmailVerified ?
                                getResources().getColor(R.color.success) :
                                getResources().getColor(R.color.warning));

                        // Load family members
                        loadFamilyMembers(documentSnapshot);
                    } else {
                        // Fallback to SharedPreferences
                        loadFromSharedPreferences();
                    }
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(this, "Failed to load user data: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    loadFromSharedPreferences();
                });
    }

    private void loadFromSharedPreferences() {
        android.content.SharedPreferences prefs = getSharedPreferences("FamilyWalletPrefs", MODE_PRIVATE);

        String name = prefs.getString("username", "User");
        String email = prefs.getString("email", "No email");
        String phone = prefs.getString("phone", "Not set");
        String gender = prefs.getString("gender", "Not set");
        String dob = prefs.getString("dob", "Not set");

        userName.setText(name);
        userEmail.setText(email);
        fullNameValue.setText(name);
        emailValue.setText(email);
        phoneValue.setText(phone);
        genderValue.setText(gender);
        dobValue.setText(dob);

        // Set default account info
        accountCreatedValue.setText("Not available");
        if (currentUser != null && currentUser.getUid().length() > 8) {
            userIdValue.setText("ID-" + currentUser.getUid().substring(0, 8).toUpperCase());
        } else {
            userIdValue.setText("ID-UNKNOWN");
        }
        accountStatusValue.setText("Active");
        accountStatusValue.setTextColor(getResources().getColor(R.color.success));
    }

    private void loadFamilyMembers(DocumentSnapshot documentSnapshot) {
        // Clear existing views
        familyMembersList.removeAllViews();
        familyMembers.clear();

        // Check if family members exist in document
        if (documentSnapshot.contains("familyMembers")) {
            try {
                // Get family members list
                List<Map<String, Object>> membersList = (List<Map<String, Object>>) documentSnapshot.get("familyMembers");

                if (membersList != null && !membersList.isEmpty()) {
                    for (Map<String, Object> memberMap : membersList) {
                        FamilyMember member = new FamilyMember(
                                (String) memberMap.get("id"),
                                (String) memberMap.get("name"),
                                (String) memberMap.get("relationship"),
                                (String) memberMap.get("email"),
                                (String) memberMap.get("phone"),
                                (String) memberMap.get("dateOfBirth"),
                                (String) memberMap.get("gender"),
                                (String) memberMap.get("occupation")
                        );
                        familyMembers.add(member);
                        addFamilyMemberView(member);
                    }
                } else {
                    showNoFamilyMembersMessage();
                }
            } catch (Exception e) {
                showNoFamilyMembersMessage();
            }
        } else {
            showNoFamilyMembersMessage();
        }
    }

    private void showNoFamilyMembersMessage() {
        // Show no members message
        TextView noMembersText = new TextView(this);
        noMembersText.setText("No family members added yet");
        noMembersText.setTextSize(14);
        noMembersText.setTextColor(getResources().getColor(R.color.text_secondary));
        noMembersText.setGravity(android.view.Gravity.CENTER);
        noMembersText.setPadding(40, 40, 40, 40);
        familyMembersList.addView(noMembersText);
    }

    private void addFamilyMemberView(FamilyMember member) {
        try {
            // Inflate family member item layout
            View memberView = LayoutInflater.from(this)
                    .inflate(R.layout.item_family_member, familyMembersList, false);

            TextView memberName = memberView.findViewById(R.id.member_name);
            TextView memberRelationship = memberView.findViewById(R.id.member_relationship);
            TextView memberEmail = memberView.findViewById(R.id.member_email);
            TextView memberPhone = memberView.findViewById(R.id.member_phone);
            TextView memberAge = memberView.findViewById(R.id.member_age);
            ImageView editButton = memberView.findViewById(R.id.edit_member_button);
            ImageView deleteButton = memberView.findViewById(R.id.delete_member_button);

            if (memberName != null) memberName.setText(member.getName());
            if (memberRelationship != null) memberRelationship.setText(member.getRelationship());
            if (memberEmail != null) memberEmail.setText(member.getEmail() != null && !member.getEmail().isEmpty() ? member.getEmail() : "No email");
            if (memberPhone != null) memberPhone.setText(member.getPhone() != null && !member.getPhone().isEmpty() ? member.getPhone() : "No phone");

            // Calculate and display age from date of birth
            if (memberAge != null && member.getDateOfBirth() != null && !member.getDateOfBirth().isEmpty()) {
                try {
                    SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault());
                    Date dob = sdf.parse(member.getDateOfBirth());
                    Date today = new Date();
                    long diff = today.getTime() - dob.getTime();
                    long age = diff / (1000L * 60 * 60 * 24 * 365);
                    memberAge.setText(age + " years");
                } catch (Exception e) {
                    memberAge.setText(member.getDateOfBirth());
                }
            } else if (memberAge != null) {
                memberAge.setText("Age not set");
            }

            // Set edit button click listener
            if (editButton != null) {
                editButton.setOnClickListener(v -> showEditFamilyMemberDialog(member));
            }

            // Set delete button click listener
            if (deleteButton != null) {
                deleteButton.setOnClickListener(v -> showDeleteMemberDialog(member));
            }

            // Set member item click listener
            memberView.setOnClickListener(v -> {
                showFamilyMemberDetailsDialog(member);
            });

            familyMembersList.addView(memberView);
        } catch (Exception e) {
            Toast.makeText(this, "Error adding family member view", Toast.LENGTH_SHORT).show();
        }
    }

    private void showAddFamilyMemberDialog() {
        // Inflate custom dialog layout
        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_add_family_member, null);

        EditText nameInput = dialogView.findViewById(R.id.name_input);
        EditText relationshipInput = dialogView.findViewById(R.id.relationship_input);
        EditText emailInput = dialogView.findViewById(R.id.email_input);
        EditText phoneInput = dialogView.findViewById(R.id.phone_input);
        EditText dobInput = dialogView.findViewById(R.id.dob_input);
        EditText genderInput = dialogView.findViewById(R.id.gender_input);
        EditText occupationInput = dialogView.findViewById(R.id.occupation_input);

        new MaterialAlertDialogBuilder(this)
                .setTitle("Add Family Member")
                .setView(dialogView)
                .setPositiveButton("Add", (dialog, which) -> {
                    String name = nameInput.getText().toString().trim();
                    String relationship = relationshipInput.getText().toString().trim();
                    String email = emailInput.getText().toString().trim();
                    String phone = phoneInput.getText().toString().trim();
                    String dob = dobInput.getText().toString().trim();
                    String gender = genderInput.getText().toString().trim();
                    String occupation = occupationInput.getText().toString().trim();

                    if (TextUtils.isEmpty(name)) {
                        Toast.makeText(this, "Name is required", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    if (TextUtils.isEmpty(relationship)) {
                        Toast.makeText(this, "Relationship is required", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    // Generate unique ID for family member
                    String memberId = "member_" + System.currentTimeMillis();

                    // Create family member object
                    FamilyMember newMember = new FamilyMember(
                            memberId,
                            name,
                            relationship,
                            email,
                            phone,
                            dob,
                            gender,
                            occupation
                    );

                    // Add to Firebase
                    addFamilyMemberToFirebase(newMember);
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void addFamilyMemberToFirebase(FamilyMember member) {
        // Create member map
        Map<String, Object> memberMap = new HashMap<>();
        memberMap.put("id", member.getId());
        memberMap.put("name", member.getName());
        memberMap.put("relationship", member.getRelationship());
        memberMap.put("email", member.getEmail());
        memberMap.put("phone", member.getPhone());
        memberMap.put("dateOfBirth", member.getDateOfBirth());
        memberMap.put("gender", member.getGender());
        memberMap.put("occupation", member.getOccupation());

        // Add to Firestore using arrayUnion (to add to array without replacing)
        db.collection("users")
                .document(currentUserId)
                .update("familyMembers", FieldValue.arrayUnion(memberMap))
                .addOnSuccessListener(aVoid -> {
                    // Add to local list
                    familyMembers.add(member);

                    // Refresh UI
                    loadUserData();

                    Toast.makeText(this, "Family member added successfully", Toast.LENGTH_SHORT).show();
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(this, "Failed to add family member: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }

    private void showEditFamilyMemberDialog(FamilyMember member) {
        // Inflate custom dialog layout
        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_add_family_member, null);

        EditText nameInput = dialogView.findViewById(R.id.name_input);
        EditText relationshipInput = dialogView.findViewById(R.id.relationship_input);
        EditText emailInput = dialogView.findViewById(R.id.email_input);
        EditText phoneInput = dialogView.findViewById(R.id.phone_input);
        EditText dobInput = dialogView.findViewById(R.id.dob_input);
        EditText genderInput = dialogView.findViewById(R.id.gender_input);
        EditText occupationInput = dialogView.findViewById(R.id.occupation_input);

        // Pre-fill with existing data
        nameInput.setText(member.getName());
        relationshipInput.setText(member.getRelationship());
        emailInput.setText(member.getEmail());
        phoneInput.setText(member.getPhone());
        dobInput.setText(member.getDateOfBirth());
        genderInput.setText(member.getGender());
        occupationInput.setText(member.getOccupation());

        new MaterialAlertDialogBuilder(this)
                .setTitle("Edit Family Member")
                .setView(dialogView)
                .setPositiveButton("Update", (dialog, which) -> {
                    String name = nameInput.getText().toString().trim();
                    String relationship = relationshipInput.getText().toString().trim();
                    String email = emailInput.getText().toString().trim();
                    String phone = phoneInput.getText().toString().trim();
                    String dob = dobInput.getText().toString().trim();
                    String gender = genderInput.getText().toString().trim();
                    String occupation = occupationInput.getText().toString().trim();

                    if (TextUtils.isEmpty(name) || TextUtils.isEmpty(relationship)) {
                        Toast.makeText(this, "Name and relationship are required", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    // Update member
                    member.setName(name);
                    member.setRelationship(relationship);
                    member.setEmail(email);
                    member.setPhone(phone);
                    member.setDateOfBirth(dob);
                    member.setGender(gender);
                    member.setOccupation(occupation);

                    // Update in Firebase
                    updateFamilyMemberInFirebase(member);
                })
                .setNegativeButton("Cancel", null)
                .setNeutralButton("Delete", (dialog, which) -> {
                    showDeleteMemberDialog(member);
                })
                .show();
    }

    private void showFamilyMemberDetailsDialog(FamilyMember member) {
        // Inflate details dialog layout
        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_family_member_details, null);

        TextView nameText = dialogView.findViewById(R.id.name_text);
        TextView relationshipText = dialogView.findViewById(R.id.relationship_text);
        TextView emailText = dialogView.findViewById(R.id.email_text);
        TextView phoneText = dialogView.findViewById(R.id.phone_text);
        TextView dobText = dialogView.findViewById(R.id.dob_text);
        TextView genderText = dialogView.findViewById(R.id.gender_text);
        TextView occupationText = dialogView.findViewById(R.id.occupation_text);

        // Set member details
        nameText.setText(member.getName());
        relationshipText.setText(member.getRelationship());
        emailText.setText(member.getEmail() != null && !member.getEmail().isEmpty() ? member.getEmail() : "Not set");
        phoneText.setText(member.getPhone() != null && !member.getPhone().isEmpty() ? member.getPhone() : "Not set");
        dobText.setText(member.getDateOfBirth() != null && !member.getDateOfBirth().isEmpty() ? member.getDateOfBirth() : "Not set");
        genderText.setText(member.getGender() != null && !member.getGender().isEmpty() ? member.getGender() : "Not set");
        occupationText.setText(member.getOccupation() != null && !member.getOccupation().isEmpty() ? member.getOccupation() : "Not set");

        new MaterialAlertDialogBuilder(this)
                .setTitle("Family Member Details")
                .setView(dialogView)
                .setPositiveButton("Close", null)
                .setNeutralButton("Edit", (dialog, which) -> {
                    showEditFamilyMemberDialog(member);
                })
                .show();
    }

    private void updateFamilyMemberInFirebase(FamilyMember member) {
        // First remove the old member, then add the updated one
        removeFamilyMemberFromFirebase(member.getId(), () -> {
            // After removing, add the updated member
            addFamilyMemberToFirebase(member);
        });
    }

    private void showDeleteMemberDialog(FamilyMember member) {
        new MaterialAlertDialogBuilder(this)
                .setTitle("Remove Family Member")
                .setMessage("Are you sure you want to remove " + member.getName() + " from your family?")
                .setPositiveButton("Remove", (dialog, which) -> {
                    removeFamilyMemberFromFirebase(member.getId(), () -> {
                        Toast.makeText(this, member.getName() + " removed successfully", Toast.LENGTH_SHORT).show();
                        loadUserData(); // Refresh the list
                    });
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void removeFamilyMemberFromFirebase(String memberId, Runnable onSuccess) {
        // Get current family members
        db.collection("users")
                .document(currentUserId)
                .get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (documentSnapshot.exists()) {
                        List<Map<String, Object>> membersList =
                                (List<Map<String, Object>>) documentSnapshot.get("familyMembers");

                        if (membersList != null) {
                            // Find and remove the member
                            List<Map<String, Object>> updatedList = new ArrayList<>();
                            for (Map<String, Object> memberMap : membersList) {
                                String id = (String) memberMap.get("id");
                                if (!memberId.equals(id)) {
                                    updatedList.add(memberMap);
                                }
                            }

                            // Update Firestore
                            db.collection("users")
                                    .document(currentUserId)
                                    .update("familyMembers", updatedList)
                                    .addOnSuccessListener(aVoid -> {
                                        // Remove from local list
                                        for (int i = 0; i < familyMembers.size(); i++) {
                                            if (familyMembers.get(i).getId().equals(memberId)) {
                                                familyMembers.remove(i);
                                                break;
                                            }
                                        }

                                        if (onSuccess != null) {
                                            onSuccess.run();
                                        }
                                    })
                                    .addOnFailureListener(e -> {
                                        Toast.makeText(this, "Failed to remove member", Toast.LENGTH_SHORT).show();
                                    });
                        }
                    }
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(this, "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }

    private void navigateToEditProfile() {
        Intent intent = new Intent(PersonalInfoActivity.this, EditProfileActivity.class);
        startActivity(intent);
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
    }

    private void redirectToLogin() {
        Toast.makeText(this, "Please login again", Toast.LENGTH_SHORT).show();
        Intent intent = new Intent(PersonalInfoActivity.this, LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Reload data when returning from other activities
        loadUserData();
    }

    @Override
    public void onBackPressed() {
        super.onBackPressed();
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
    }

    // ==================== HELPER METHODS ====================
    public static String calculateAgeFromDOB(String dob) {
        if (TextUtils.isEmpty(dob)) return "Not set";

        try {
            SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault());
            Date birthDate = sdf.parse(dob);
            Date currentDate = new Date();

            if (birthDate.after(currentDate)) return "Invalid date";

            long diff = currentDate.getTime() - birthDate.getTime();
            long age = diff / (1000L * 60 * 60 * 24 * 365);

            return age + " years";
        } catch (Exception e) {
            return dob;
        }
    }

    public static boolean isValidEmail(String email) {
        if (TextUtils.isEmpty(email)) return true; // Empty is okay (optional)
        return android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches();
    }

    public static boolean isValidPhone(String phone) {
        if (TextUtils.isEmpty(phone)) return true; // Empty is okay (optional)
        return phone.matches("^[0-9]{10,15}$");
    }
}
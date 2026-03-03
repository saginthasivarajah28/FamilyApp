package com.example.family_wallet;

import android.app.Dialog;
import android.content.Context;
import android.os.Bundle;
import android.view.View;
import android.view.Window;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.annotation.NonNull;

import com.example.family_wallet.models.BlockedUser;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;

public class BlockUserDialog extends Dialog {

    private Context context;
    private String targetUserId;
    private String targetUserName;
    private String targetUserEmail;
    private String targetUserPhone;
    private String targetUserProfileImage;

    private FirebaseAuth mAuth;
    private FirebaseFirestore db;
    private FirebaseUser currentUser;

    // UI Components
    private Spinner reasonSpinner;
    private EditText customReasonInput;
    private TextInputLayout customReasonLayout;
    private Button blockButton, cancelButton;

    public BlockUserDialog(@NonNull Context context,
                           String targetUserId,
                           String targetUserName,
                           String targetUserEmail,
                           String targetUserPhone,
                           String targetUserProfileImage) {
        super(context);
        this.context = context;
        this.targetUserId = targetUserId;
        this.targetUserName = targetUserName;
        this.targetUserEmail = targetUserEmail;
        this.targetUserPhone = targetUserPhone;
        this.targetUserProfileImage = targetUserProfileImage;

        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();
        currentUser = mAuth.getCurrentUser();
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        setContentView(R.layout.dialog_block_user);

        initializeViews();
        setupReasons();
        setupClickListeners();
    }

    private void initializeViews() {
        reasonSpinner = findViewById(R.id.reason_spinner);
        customReasonInput = findViewById(R.id.custom_reason_input);
        customReasonLayout = findViewById(R.id.custom_reason_layout);
        blockButton = findViewById(R.id.block_button);
        cancelButton = findViewById(R.id.cancel_button);
    }

    private void setupReasons() {
        // Create reasons list
        String[] reasons = {
                "Harassment or bullying",
                "Inappropriate content",
                "Spam or fake account",
                "Impersonation",
                "Other reason"
        };

        ArrayAdapter<String> adapter = new ArrayAdapter<>(context,
                android.R.layout.simple_spinner_item, reasons);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        reasonSpinner.setAdapter(adapter);

        // Show/hide custom reason based on selection
        reasonSpinner.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(android.widget.AdapterView<?> parent, View view, int position, long id) {
                String selected = (String) parent.getItemAtPosition(position);
                if (selected.equals("Other reason")) {
                    customReasonLayout.setVisibility(View.VISIBLE);
                } else {
                    customReasonLayout.setVisibility(View.GONE);
                }
            }

            @Override
            public void onNothingSelected(android.widget.AdapterView<?> parent) {
                customReasonLayout.setVisibility(View.GONE);
            }
        });
    }

    private void setupClickListeners() {
        blockButton.setOnClickListener(v -> {
            blockUser();
        });

        cancelButton.setOnClickListener(v -> {
            dismiss();
        });
    }

    private void blockUser() {
        if (currentUser == null) {
            Toast.makeText(context, "Please login to block users", Toast.LENGTH_SHORT).show();
            dismiss();
            return;
        }

        // Get selected reason
        String selectedReason = (String) reasonSpinner.getSelectedItem();
        String finalReason = selectedReason;

        // If "Other reason" is selected, use custom input
        if (selectedReason.equals("Other reason")) {
            String customReason = customReasonInput.getText().toString().trim();
            if (customReason.isEmpty()) {
                customReasonInput.setError("Please enter a reason");
                return;
            }
            finalReason = customReason;
        }

        // Create blocked user data
        BlockedUser blockedUser = new BlockedUser(
                targetUserId,
                targetUserName,
                targetUserEmail,
                targetUserPhone != null ? targetUserPhone : "",
                targetUserProfileImage != null ? targetUserProfileImage : "",
                finalReason
        );

        // Save to Firestore
        Map<String, Object> blockedUserMap = new HashMap<>();
        blockedUserMap.put("userId", blockedUser.getUserId());
        blockedUserMap.put("name", blockedUser.getName());
        blockedUserMap.put("email", blockedUser.getEmail());
        blockedUserMap.put("phone", blockedUser.getPhone());
        blockedUserMap.put("profileImage", blockedUser.getProfileImage());
        blockedUserMap.put("reason", blockedUser.getReason());
        blockedUserMap.put("blockedAt", blockedUser.getBlockedAt());

        db.collection("users")
                .document(currentUser.getUid())
                .collection("blocked_users")
                .document(targetUserId)
                .set(blockedUserMap)
                .addOnSuccessListener(aVoid -> {
                    // Also update user's blocked list array
                    updateUserBlockedList(targetUserId);

                    Toast.makeText(context, targetUserName + " has been blocked", Toast.LENGTH_SHORT).show();
                    dismiss();
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(context, "Failed to block user: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    dismiss();
                });
    }

    private void updateUserBlockedList(String blockedUserId) {
        // Get current blocked list
        db.collection("users")
                .document(currentUser.getUid())
                .get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (documentSnapshot.exists()) {
                        java.util.List<String> blockedList;
                        if (documentSnapshot.contains("blockedUsers")) {
                            blockedList = (java.util.List<String>) documentSnapshot.get("blockedUsers");
                            if (blockedList == null) {
                                blockedList = new java.util.ArrayList<>();
                            }
                        } else {
                            blockedList = new java.util.ArrayList<>();
                        }

                        // Add new blocked user ID
                        if (!blockedList.contains(blockedUserId)) {
                            blockedList.add(blockedUserId);
                        }

                        // Update Firestore
                        Map<String, Object> updates = new HashMap<>();
                        updates.put("blockedUsers", blockedList);
                        updates.put("blockedUsersLastUpdated", System.currentTimeMillis());

                        db.collection("users")
                                .document(currentUser.getUid())
                                .update(updates);
                    }
                });
    }
}
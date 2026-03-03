package com.example.family_wallet;

import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.family_wallet.models.BlockedUser;
import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.android.gms.tasks.Task;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.google.firebase.firestore.QuerySnapshot;
import com.squareup.picasso.Picasso;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import de.hdodenhof.circleimageview.CircleImageView;

public class BlockedUsersActivity extends AppCompatActivity {

    // UI Components
    private ImageView backButton;
    private TextView titleText, emptyText, blockedCountText;
    private RecyclerView blockedUsersRecyclerView;

    // Firebase
    private FirebaseAuth mAuth;
    private FirebaseFirestore db;
    private FirebaseUser currentUser;

    // Adapter and Data
    private BlockedUsersAdapter adapter;
    private List<BlockedUser> blockedUsersList = new ArrayList<>();

    // Constants
    private static final String TAG = "BlockedUsersActivity";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_blocked_users);

        // Initialize Firebase
        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();
        currentUser = mAuth.getCurrentUser();

        // Initialize UI
        initializeViews();
        setupRecyclerView();
        loadBlockedUsers();
    }

    private void initializeViews() {
        // Header
        backButton = findViewById(R.id.back_button);
        titleText = findViewById(R.id.title_text);

        // Content
        emptyText = findViewById(R.id.empty_text);
        blockedCountText = findViewById(R.id.blocked_count_text);
        blockedUsersRecyclerView = findViewById(R.id.blocked_users_recycler);

        // Set click listeners
        backButton.setOnClickListener(v -> onBackPressed());
    }

    private void setupRecyclerView() {
        adapter = new BlockedUsersAdapter(blockedUsersList);
        blockedUsersRecyclerView.setLayoutManager(new LinearLayoutManager(this));
        blockedUsersRecyclerView.setAdapter(adapter);
    }

    private void loadBlockedUsers() {
        if (currentUser == null) {
            showEmptyState("Please login to view blocked users");
            return;
        }

        // Show loading
        emptyText.setText("Loading blocked users...");
        emptyText.setVisibility(View.VISIBLE);

        // Load blocked users from Firestore
        db.collection("users")
                .document(currentUser.getUid())
                .collection("blocked_users")
                .get()
                .addOnCompleteListener(new OnCompleteListener<QuerySnapshot>() {
                    @Override
                    public void onComplete(@NonNull Task<QuerySnapshot> task) {
                        if (task.isSuccessful()) {
                            blockedUsersList.clear();

                            if (task.getResult().isEmpty()) {
                                showEmptyState("No blocked users found");
                                return;
                            }

                            for (QueryDocumentSnapshot document : task.getResult()) {
                                BlockedUser blockedUser = document.toObject(BlockedUser.class);
                                blockedUser.setId(document.getId());
                                blockedUsersList.add(blockedUser);
                            }

                            updateUI();

                        } else {
                            Log.e(TAG, "Error getting blocked users: ", task.getException());
                            showEmptyState("Failed to load blocked users");
                        }
                    }
                });
    }

    private void showEmptyState(String message) {
        emptyText.setText(message);
        emptyText.setVisibility(View.VISIBLE);
        blockedCountText.setVisibility(View.GONE);
        blockedUsersRecyclerView.setVisibility(View.GONE);
    }

    private void updateUI() {
        if (blockedUsersList.isEmpty()) {
            showEmptyState("No blocked users found");
            return;
        }

        // Update count
        String countText = blockedUsersList.size() + " blocked user" + (blockedUsersList.size() != 1 ? "s" : "");
        blockedCountText.setText(countText);

        // Show content
        emptyText.setVisibility(View.GONE);
        blockedCountText.setVisibility(View.VISIBLE);
        blockedUsersRecyclerView.setVisibility(View.VISIBLE);

        // Notify adapter
        adapter.notifyDataSetChanged();
    }

    private void unblockUser(String userId, String userName, int position) {
        if (currentUser == null) return;

        String title = "Unblock User";
        String message = "Are you sure you want to unblock " + userName + "?";
        String confirmBtn = "Unblock";
        String cancelBtn = "Cancel";

        new MaterialAlertDialogBuilder(this)
                .setTitle(title)
                .setMessage(message)
                .setPositiveButton(confirmBtn, (dialog, which) -> {
                    performUnblock(userId, position);
                })
                .setNegativeButton(cancelBtn, null)
                .show();
    }

    private void performUnblock(String userId, int position) {
        // Remove from local list first for immediate UI update
        BlockedUser removedUser = blockedUsersList.remove(position);
        adapter.notifyItemRemoved(position);
        updateUI();

        // Remove from Firestore
        db.collection("users")
                .document(currentUser.getUid())
                .collection("blocked_users")
                .document(userId)
                .delete()
                .addOnSuccessListener(new OnSuccessListener<Void>() {
                    @Override
                    public void onSuccess(Void aVoid) {
                        Log.d(TAG, "User unblocked successfully");

                        // Also remove from user's blocked list field
                        updateUserBlockedList(userId);

                        String message = "User unblocked successfully";
                        Toast.makeText(BlockedUsersActivity.this, message, Toast.LENGTH_SHORT).show();
                    }
                })
                .addOnFailureListener(new OnFailureListener() {
                    @Override
                    public void onFailure(@NonNull Exception e) {
                        Log.e(TAG, "Error unblocking user: ", e);

                        // Add back to list if failed
                        blockedUsersList.add(position, removedUser);
                        adapter.notifyItemInserted(position);
                        updateUI();

                        String message = "Failed to unblock user";
                        Toast.makeText(BlockedUsersActivity.this, message, Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void updateUserBlockedList(String userId) {
        // Update the user's blocked list array in Firestore
        db.collection("users")
                .document(currentUser.getUid())
                .get()
                .addOnSuccessListener(new OnSuccessListener<DocumentSnapshot>() {
                    @Override
                    public void onSuccess(DocumentSnapshot documentSnapshot) {
                        if (documentSnapshot.exists()) {
                            List<String> blockedList = (List<String>) documentSnapshot.get("blockedUsers");
                            if (blockedList != null) {
                                blockedList.remove(userId);

                                // Update Firestore
                                Map<String, Object> updates = new HashMap<>();
                                updates.put("blockedUsers", blockedList);
                                updates.put("blockedUsersLastUpdated", System.currentTimeMillis());

                                db.collection("users")
                                        .document(currentUser.getUid())
                                        .update(updates)
                                        .addOnSuccessListener(new OnSuccessListener<Void>() {
                                            @Override
                                            public void onSuccess(Void aVoid) {
                                                Log.d(TAG, "Blocked list updated successfully");
                                            }
                                        })
                                        .addOnFailureListener(new OnFailureListener() {
                                            @Override
                                            public void onFailure(@NonNull Exception e) {
                                                Log.e(TAG, "Failed to update blocked list: ", e);
                                            }
                                        });
                            }
                        }
                    }
                });
    }

    private void showUserDetails(BlockedUser blockedUser) {
        String title = "Blocked User Details";
        String unblockBtn = "Unblock User";
        String closeBtn = "Close";

        // Build details message
        StringBuilder details = new StringBuilder();
        details.append("Name: ").append(blockedUser.getName()).append("\n\n");
        details.append("Email: ").append(blockedUser.getEmail()).append("\n\n");

        if (blockedUser.getPhone() != null && !blockedUser.getPhone().isEmpty()) {
            details.append("Phone: ").append(blockedUser.getPhone()).append("\n\n");
        }

        // Format date
        if (blockedUser.getBlockedAt() > 0) {
            SimpleDateFormat sdf = new SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault());
            String blockedDate = sdf.format(new Date(blockedUser.getBlockedAt()));
            details.append("Blocked on: ").append(blockedDate).append("\n\n");
        }

        if (blockedUser.getReason() != null && !blockedUser.getReason().isEmpty()) {
            details.append("Reason: ").append(blockedUser.getReason());
        }

        new MaterialAlertDialogBuilder(this)
                .setTitle(title)
                .setMessage(details.toString())
                .setPositiveButton(unblockBtn, (dialog, which) -> {
                    // Find position in list
                    int position = -1;
                    for (int i = 0; i < blockedUsersList.size(); i++) {
                        if (blockedUsersList.get(i).getId().equals(blockedUser.getId())) {
                            position = i;
                            break;
                        }
                    }

                    if (position != -1) {
                        unblockUser(blockedUser.getUserId(), blockedUser.getName(), position);
                    }
                })
                .setNegativeButton(closeBtn, null)
                .show();
    }

    @Override
    public void onBackPressed() {
        super.onBackPressed();
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
    }

    // RecyclerView Adapter
    private class BlockedUsersAdapter extends RecyclerView.Adapter<BlockedUsersAdapter.ViewHolder> {

        private List<BlockedUser> blockedUsers;

        public BlockedUsersAdapter(List<BlockedUser> blockedUsers) {
            this.blockedUsers = blockedUsers;
        }

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_blocked_user, parent, false);
            return new ViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            BlockedUser blockedUser = blockedUsers.get(position);

            // Set user data
            holder.userNameText.setText(blockedUser.getName());
            holder.userEmailText.setText(blockedUser.getEmail());

            // Format blocked date
            if (blockedUser.getBlockedAt() > 0) {
                SimpleDateFormat sdf = new SimpleDateFormat("dd MMM yyyy", Locale.getDefault());
                String blockedDate = sdf.format(new Date(blockedUser.getBlockedAt()));
                holder.blockedDateText.setText("Blocked on " + blockedDate);
            }

            // Set reason if available
            if (blockedUser.getReason() != null && !blockedUser.getReason().isEmpty()) {
                holder.reasonText.setText("Reason: " + blockedUser.getReason());
                holder.reasonText.setVisibility(View.VISIBLE);
            } else {
                holder.reasonText.setVisibility(View.GONE);
            }

            // Load profile image
            if (blockedUser.getProfileImage() != null && !blockedUser.getProfileImage().isEmpty()) {
                Picasso.get()
                        .load(blockedUser.getProfileImage())
                        .placeholder(R.drawable.ic_profile_placeholder)
                        .error(R.drawable.ic_profile_placeholder)
                        .into(holder.profileImage);
            } else {
                holder.profileImage.setImageResource(R.drawable.ic_profile_placeholder);
            }

            // Set click listeners
            holder.itemView.setOnClickListener(v -> {
                showUserDetails(blockedUser);
            });

            holder.unblockButton.setOnClickListener(v -> {
                unblockUser(blockedUser.getUserId(), blockedUser.getName(), position);
            });
        }

        @Override
        public int getItemCount() {
            return blockedUsers.size();
        }

        class ViewHolder extends RecyclerView.ViewHolder {
            CircleImageView profileImage;
            TextView userNameText, userEmailText, blockedDateText, reasonText;
            TextView unblockButton;

            public ViewHolder(@NonNull View itemView) {
                super(itemView);

                profileImage = itemView.findViewById(R.id.profile_image);
                userNameText = itemView.findViewById(R.id.user_name_text);
                userEmailText = itemView.findViewById(R.id.user_email_text);
                blockedDateText = itemView.findViewById(R.id.blocked_date_text);
                reasonText = itemView.findViewById(R.id.reason_text);
                unblockButton = itemView.findViewById(R.id.unblock_button);
            }
        }
    }
}
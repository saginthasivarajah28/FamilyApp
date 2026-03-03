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

import com.example.family_wallet.models.LoginHistory;
import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.android.gms.tasks.Task;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.google.firebase.firestore.QuerySnapshot;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class LoginHistoryActivity extends AppCompatActivity {

    // UI Components
    private ImageView backButton;
    private TextView titleText, emptyText, totalLoginsText;
    private RecyclerView loginHistoryRecyclerView;

    // Firebase
    private FirebaseAuth mAuth;
    private FirebaseFirestore db;
    private FirebaseUser currentUser;

    // Adapter and Data
    private LoginHistoryAdapter adapter;
    private List<LoginHistory> loginHistoryList = new ArrayList<>();

    // Filter
    private int currentFilter = FILTER_ALL; // 0: All, 1: Today, 2: This Week, 3: This Month
    private static final int FILTER_ALL = 0;
    private static final int FILTER_TODAY = 1;
    private static final int FILTER_THIS_WEEK = 2;
    private static final int FILTER_THIS_MONTH = 3;

    // Constants
    private static final String TAG = "LoginHistoryActivity";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login_history);

        // Initialize Firebase
        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();
        currentUser = mAuth.getCurrentUser();

        // Initialize UI
        initializeViews();
        setupRecyclerView();
        loadLoginHistory();

        // Log current login
        logCurrentLogin();
    }

    private void initializeViews() {
        // Header
        backButton = findViewById(R.id.back_button);
        titleText = findViewById(R.id.title_text);

        // Content
        emptyText = findViewById(R.id.empty_text);
        totalLoginsText = findViewById(R.id.total_logins_text);
        loginHistoryRecyclerView = findViewById(R.id.login_history_recycler);

        // Filter Button
        TextView filterButton = findViewById(R.id.filter_button);

        // Set click listeners
        backButton.setOnClickListener(v -> onBackPressed());
        filterButton.setOnClickListener(v -> showFilterOptions());
    }

    private void setupRecyclerView() {
        adapter = new LoginHistoryAdapter(loginHistoryList);
        loginHistoryRecyclerView.setLayoutManager(new LinearLayoutManager(this));
        loginHistoryRecyclerView.setAdapter(adapter);
    }

    private void loadLoginHistory() {
        if (currentUser == null) {
            showEmptyState("Please login to view login history");
            return;
        }

        // Show loading
        emptyText.setText("Loading login history...");
        emptyText.setVisibility(View.VISIBLE);

        // Build query based on filter
        Query query = db.collection("users")
                .document(currentUser.getUid())
                .collection("login_history")
                .orderBy("timestamp", Query.Direction.DESCENDING)
                .limit(50); // Limit to last 50 logins

        // Apply time filter if needed
        if (currentFilter != FILTER_ALL) {
            long timeFilter = getTimeFilter();
            query = query.whereGreaterThanOrEqualTo("timestamp", timeFilter);
        }

        // Execute query
        query.get()
                .addOnCompleteListener(new OnCompleteListener<QuerySnapshot>() {
                    @Override
                    public void onComplete(@NonNull Task<QuerySnapshot> task) {
                        if (task.isSuccessful()) {
                            loginHistoryList.clear();

                            if (task.getResult().isEmpty()) {
                                showEmptyState("No login history found");
                                return;
                            }

                            for (QueryDocumentSnapshot document : task.getResult()) {
                                LoginHistory loginHistory = document.toObject(LoginHistory.class);
                                loginHistory.setId(document.getId());
                                loginHistoryList.add(loginHistory);
                            }

                            updateUI();

                        } else {
                            Log.e(TAG, "Error getting login history: ", task.getException());
                            showEmptyState("Failed to load login history");
                        }
                    }
                });
    }

    private long getTimeFilter() {
        long currentTime = System.currentTimeMillis();

        switch (currentFilter) {
            case FILTER_TODAY:
                return currentTime - (24 * 60 * 60 * 1000); // 24 hours ago
            case FILTER_THIS_WEEK:
                return currentTime - (7 * 24 * 60 * 60 * 1000); // 7 days ago
            case FILTER_THIS_MONTH:
                return currentTime - (30 * 24 * 60 * 60 * 1000); // 30 days ago
            default:
                return 0;
        }
    }

    private void showFilterOptions() {
        String[] filterOptions = {
                "All Time",
                "Today",
                "This Week",
                "This Month"
        };

        String title = "Filter Login History";
        String cancel = "Cancel";

        new MaterialAlertDialogBuilder(this)
                .setTitle(title)
                .setSingleChoiceItems(filterOptions, currentFilter, (dialog, which) -> {
                    currentFilter = which;
                    loadLoginHistory();
                    dialog.dismiss();
                })
                .setNegativeButton(cancel, null)
                .show();
    }

    private void showEmptyState(String message) {
        emptyText.setText(message);
        emptyText.setVisibility(View.VISIBLE);
        totalLoginsText.setVisibility(View.GONE);
        loginHistoryRecyclerView.setVisibility(View.GONE);
    }

    private void updateUI() {
        if (loginHistoryList.isEmpty()) {
            showEmptyState("No login history found");
            return;
        }

        // Update count
        String countText = loginHistoryList.size() + " login" + (loginHistoryList.size() != 1 ? "s" : "");
        totalLoginsText.setText(countText);

        // Show content
        emptyText.setVisibility(View.GONE);
        totalLoginsText.setVisibility(View.VISIBLE);
        loginHistoryRecyclerView.setVisibility(View.VISIBLE);

        // Notify adapter
        adapter.notifyDataSetChanged();
    }

    private void logCurrentLogin() {
        if (currentUser == null) return;

        // Get device info
        String deviceModel = android.os.Build.MODEL;
        String deviceBrand = android.os.Build.BRAND;
        String androidVersion = "Android " + android.os.Build.VERSION.RELEASE;

        // Get location info (simulated - in real app use Location Services)
        String location = "Unknown Location";

        // Create login history entry
        LoginHistory loginHistory = new LoginHistory(
                deviceModel,
                deviceBrand,
                androidVersion,
                location,
                "App Login",
                true // Success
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

        db.collection("users")
                .document(currentUser.getUid())
                .collection("login_history")
                .add(loginMap)
                .addOnSuccessListener(documentReference -> {
                    Log.d(TAG, "Login logged successfully: " + documentReference.getId());
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error logging login: ", e);
                });
    }

    private void showLoginDetails(LoginHistory loginHistory) {
        String title = "Login Details";
        String closeBtn = "Close";

        // Build details message
        StringBuilder details = new StringBuilder();

        // Format date
        SimpleDateFormat sdf = new SimpleDateFormat("dd MMM yyyy, hh:mm:ss a", Locale.getDefault());
        String loginDate = sdf.format(new Date(loginHistory.getTimestamp()));
        details.append("Date & Time: ").append(loginDate).append("\n\n");

        // Device info
        details.append("Device: ").append(loginHistory.getDeviceBrand()).append(" ").append(loginHistory.getDeviceModel()).append("\n");
        details.append("Android: ").append(loginHistory.getAndroidVersion()).append("\n\n");

        // Location
        details.append("Location: ").append(loginHistory.getLocation()).append("\n\n");

        // Login method
        details.append("Method: ").append(loginHistory.getLoginMethod()).append("\n");

        // Status
        details.append("Status: ");
        if (loginHistory.isSuccess()) {
            details.append("✅ Successful");
        } else {
            details.append("❌ Failed");
        }

        new MaterialAlertDialogBuilder(this)
                .setTitle(title)
                .setMessage(details.toString())
                .setPositiveButton(closeBtn, null)
                .show();
    }

    private void clearLoginHistory() {
        String title = "Clear Login History";
        String message = "Are you sure you want to clear all login history? This action cannot be undone.";
        String clearBtn = "Clear All";
        String cancel = "Cancel";

        new MaterialAlertDialogBuilder(this)
                .setTitle(title)
                .setMessage(message)
                .setPositiveButton(clearBtn, (dialog, which) -> {
                    performClearHistory();
                })
                .setNegativeButton(cancel, null)
                .show();
    }

    private void performClearHistory() {
        if (currentUser == null) return;

        // Delete all login history documents
        db.collection("users")
                .document(currentUser.getUid())
                .collection("login_history")
                .get()
                .addOnCompleteListener(new OnCompleteListener<QuerySnapshot>() {
                    @Override
                    public void onComplete(@NonNull Task<QuerySnapshot> task) {
                        if (task.isSuccessful()) {
                            for (QueryDocumentSnapshot document : task.getResult()) {
                                document.getReference().delete();
                            }

                            // Clear local list
                            loginHistoryList.clear();
                            updateUI();

                            Toast.makeText(LoginHistoryActivity.this,
                                    "Login history cleared", Toast.LENGTH_SHORT).show();

                        } else {
                            Log.e(TAG, "Error clearing history: ", task.getException());
                            Toast.makeText(LoginHistoryActivity.this,
                                    "Failed to clear history", Toast.LENGTH_SHORT).show();
                        }
                    }
                });
    }

    @Override
    public void onBackPressed() {
        super.onBackPressed();
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
    }

    // RecyclerView Adapter
    private class LoginHistoryAdapter extends RecyclerView.Adapter<LoginHistoryAdapter.ViewHolder> {

        private List<LoginHistory> loginHistoryList;

        public LoginHistoryAdapter(List<LoginHistory> loginHistoryList) {
            this.loginHistoryList = loginHistoryList;
        }

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_login_history, parent, false);
            return new ViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            LoginHistory loginHistory = loginHistoryList.get(position);

            // Format date
            SimpleDateFormat sdf = new SimpleDateFormat("dd MMM yyyy", Locale.getDefault());
            String dateStr = sdf.format(new Date(loginHistory.getTimestamp()));

            SimpleDateFormat timeSdf = new SimpleDateFormat("hh:mm a", Locale.getDefault());
            String timeStr = timeSdf.format(new Date(loginHistory.getTimestamp()));

            holder.dateText.setText(dateStr);
            holder.timeText.setText(timeStr);

            // Device info
            holder.deviceText.setText(loginHistory.getDeviceBrand() + " " + loginHistory.getDeviceModel());

            // Location
            holder.locationText.setText(loginHistory.getLocation());

            // Status
            if (loginHistory.isSuccess()) {
                holder.statusText.setText("Successful");
                holder.statusText.setTextColor(getResources().getColor(R.color.success_color));
                holder.statusIcon.setText("✓");
                holder.statusIcon.setTextColor(getResources().getColor(R.color.success_color));
            } else {
                holder.statusText.setText("Failed");
                holder.statusText.setTextColor(getResources().getColor(R.color.error_color));
                holder.statusIcon.setText("✗");
                holder.statusIcon.setTextColor(getResources().getColor(R.color.error_color));
            }

            // Set click listener
            holder.itemView.setOnClickListener(v -> {
                showLoginDetails(loginHistory);
            });
        }

        @Override
        public int getItemCount() {
            return loginHistoryList.size();
        }

        class ViewHolder extends RecyclerView.ViewHolder {
            TextView dateText, timeText, deviceText, locationText, statusText, statusIcon;

            public ViewHolder(@NonNull View itemView) {
                super(itemView);

                dateText = itemView.findViewById(R.id.date_text);
                timeText = itemView.findViewById(R.id.time_text);
                deviceText = itemView.findViewById(R.id.device_text);
                locationText = itemView.findViewById(R.id.location_text);
                statusText = itemView.findViewById(R.id.status_text);
                statusIcon = itemView.findViewById(R.id.status_icon);
            }
        }
    }
}
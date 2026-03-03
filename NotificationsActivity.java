package com.example.family_wallet;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.SharedPreferences;
import android.os.Build;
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
import androidx.appcompat.widget.Toolbar;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.card.MaterialCardView;
import com.google.android.material.switchmaterial.SwitchMaterial;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class NotificationsActivity extends AppCompatActivity {

    // UI Components
    private ImageView btnBack;
    private TextView textTitle;

    // Notification Settings
    private SwitchMaterial switchPushNotifications, switchEmailNotifications, switchSmsNotifications;
    private SwitchMaterial switchBillReminders, switchPaymentReminders, switchBudgetAlerts;
    private SwitchMaterial switchSecurityAlerts, switchPromotional, switchNewsletter;

    // Notifications List
    private RecyclerView recyclerNotifications;
    private MaterialCardView cardNoNotifications;
    private TextView textNoNotifications;
    private NotificationsAdapter notificationsAdapter;
    private List<NotificationItem> notificationList;

    // Firebase
    private FirebaseAuth auth;
    private FirebaseFirestore db;
    private String userId;
    private ListenerRegistration notificationsListener;

    // SharedPreferences
    private SharedPreferences prefs;
    private SharedPreferences.Editor editor;

    // Date formatter
    private SimpleDateFormat dateFormat = new SimpleDateFormat("dd MMM yyyy", Locale.getDefault());
    private SimpleDateFormat timeFormat = new SimpleDateFormat("hh:mm a", Locale.getDefault());

    // Notification Channel ID
    private static final String CHANNEL_ID = "FamilyWalletNotifications";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_notifications);

        // Create notification channel (for Android 8.0+)
        createNotificationChannel();

        // Initialize SharedPreferences
        prefs = getSharedPreferences("NotificationPrefs", MODE_PRIVATE);
        editor = prefs.edit();

        // Initialize Firebase
        initializeFirebase();

        // Initialize UI
        initializeViews();
        setupToolbar();
        setupRecyclerView();
        setupClickListeners();

        // Load notification settings
        loadNotificationSettings();

        // Load notifications
        loadNotifications();
    }

    @Override
    protected void onStart() {
        super.onStart();
        // Start listening for real-time notifications
        if (userId != null) {
            listenForNotifications();
        }
    }

    @Override
    protected void onStop() {
        super.onStop();
        // Stop the listener when activity stops
        if (notificationsListener != null) {
            notificationsListener.remove();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (recyclerNotifications != null) {
            recyclerNotifications.setAdapter(null);
        }
        if (notificationsListener != null) {
            notificationsListener.remove();
            notificationsListener = null;
        }
    }

    private void initializeFirebase() {
        try {
            auth = FirebaseAuth.getInstance();
            db = FirebaseFirestore.getInstance();
            FirebaseUser currentUser = auth.getCurrentUser();

            if (currentUser != null) {
                userId = currentUser.getUid();
            } else {
                Toast.makeText(this, "Please login first", Toast.LENGTH_LONG).show();
                finish();
            }
        } catch (Exception e) {
            Log.e("Notifications", "Firebase initialization error: " + e.getMessage());
        }
    }

    private void initializeViews() {
        // Toolbar
        btnBack = findViewById(R.id.btn_back);
        textTitle = findViewById(R.id.text_title);

        // Notification Settings Switches
        switchPushNotifications = findViewById(R.id.switch_push_notifications);
        switchEmailNotifications = findViewById(R.id.switch_email_notifications);
        switchSmsNotifications = findViewById(R.id.switch_sms_notifications);
        switchBillReminders = findViewById(R.id.switch_bill_reminders);
        switchPaymentReminders = findViewById(R.id.switch_payment_reminders);
        switchBudgetAlerts = findViewById(R.id.switch_budget_alerts);
        switchSecurityAlerts = findViewById(R.id.switch_security_alerts);
        switchPromotional = findViewById(R.id.switch_promotional);
        switchNewsletter = findViewById(R.id.switch_newsletter);

        // Notifications List
        recyclerNotifications = findViewById(R.id.recycler_notifications);
        cardNoNotifications = findViewById(R.id.card_no_notifications);
        textNoNotifications = findViewById(R.id.text_no_notifications);
    }

    private void setupToolbar() {
        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);

        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayShowTitleEnabled(false);
        }

        btnBack.setOnClickListener(v -> onBackPressed());
    }

    private void setupRecyclerView() {
        notificationList = new ArrayList<>();
        notificationsAdapter = new NotificationsAdapter(notificationList);

        recyclerNotifications.setLayoutManager(new LinearLayoutManager(this));
        recyclerNotifications.setAdapter(notificationsAdapter);
    }

    private void setupClickListeners() {
        // Push Notifications
        switchPushNotifications.setOnCheckedChangeListener((buttonView, isChecked) -> {
            saveNotificationSetting("push_notifications", isChecked);
            if (isChecked) {
                Toast.makeText(this, "Push notifications enabled", Toast.LENGTH_SHORT).show();
            }
        });

        // Email Notifications
        switchEmailNotifications.setOnCheckedChangeListener((buttonView, isChecked) -> {
            saveNotificationSetting("email_notifications", isChecked);
        });

        // SMS Notifications
        switchSmsNotifications.setOnCheckedChangeListener((buttonView, isChecked) -> {
            saveNotificationSetting("sms_notifications", isChecked);
        });

        // Bill Reminders
        switchBillReminders.setOnCheckedChangeListener((buttonView, isChecked) -> {
            saveNotificationSetting("bill_reminders", isChecked);
        });

        // Payment Reminders
        switchPaymentReminders.setOnCheckedChangeListener((buttonView, isChecked) -> {
            saveNotificationSetting("payment_reminders", isChecked);
        });

        // Budget Alerts
        switchBudgetAlerts.setOnCheckedChangeListener((buttonView, isChecked) -> {
            saveNotificationSetting("budget_alerts", isChecked);
        });

        // Security Alerts
        switchSecurityAlerts.setOnCheckedChangeListener((buttonView, isChecked) -> {
            saveNotificationSetting("security_alerts", isChecked);
        });

        // Promotional
        switchPromotional.setOnCheckedChangeListener((buttonView, isChecked) -> {
            saveNotificationSetting("promotional", isChecked);
        });

        // Newsletter
        switchNewsletter.setOnCheckedChangeListener((buttonView, isChecked) -> {
            saveNotificationSetting("newsletter", isChecked);
        });
    }

    private void loadNotificationSettings() {
        // Load from SharedPreferences first
        boolean pushNotifications = prefs.getBoolean("push_notifications", true);
        boolean emailNotifications = prefs.getBoolean("email_notifications", true);
        boolean smsNotifications = prefs.getBoolean("sms_notifications", false);
        boolean billReminders = prefs.getBoolean("bill_reminders", true);
        boolean paymentReminders = prefs.getBoolean("payment_reminders", true);
        boolean budgetAlerts = prefs.getBoolean("budget_alerts", true);
        boolean securityAlerts = prefs.getBoolean("security_alerts", true);
        boolean promotional = prefs.getBoolean("promotional", false);
        boolean newsletter = prefs.getBoolean("newsletter", false);

        // Set switch states
        switchPushNotifications.setChecked(pushNotifications);
        switchEmailNotifications.setChecked(emailNotifications);
        switchSmsNotifications.setChecked(smsNotifications);
        switchBillReminders.setChecked(billReminders);
        switchPaymentReminders.setChecked(paymentReminders);
        switchBudgetAlerts.setChecked(budgetAlerts);
        switchSecurityAlerts.setChecked(securityAlerts);
        switchPromotional.setChecked(promotional);
        switchNewsletter.setChecked(newsletter);

        // Load from Firestore
        loadNotificationSettingsFromFirestore();
    }

    private void loadNotificationSettingsFromFirestore() {
        if (userId == null) return;

        db.collection("users")
                .document(userId)
                .collection("settings")
                .document("notifications")
                .get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (documentSnapshot.exists()) {
                        Boolean pushNotifications = documentSnapshot.getBoolean("pushNotifications");
                        Boolean emailNotifications = documentSnapshot.getBoolean("emailNotifications");
                        Boolean smsNotifications = documentSnapshot.getBoolean("smsNotifications");
                        Boolean billReminders = documentSnapshot.getBoolean("billReminders");
                        Boolean paymentReminders = documentSnapshot.getBoolean("paymentReminders");
                        Boolean budgetAlerts = documentSnapshot.getBoolean("budgetAlerts");
                        Boolean securityAlerts = documentSnapshot.getBoolean("securityAlerts");
                        Boolean promotional = documentSnapshot.getBoolean("promotional");
                        Boolean newsletter = documentSnapshot.getBoolean("newsletter");

                        if (pushNotifications != null) {
                            switchPushNotifications.setChecked(pushNotifications);
                            editor.putBoolean("push_notifications", pushNotifications).apply();
                        }

                        if (emailNotifications != null) {
                            switchEmailNotifications.setChecked(emailNotifications);
                            editor.putBoolean("email_notifications", emailNotifications).apply();
                        }

                        if (smsNotifications != null) {
                            switchSmsNotifications.setChecked(smsNotifications);
                            editor.putBoolean("sms_notifications", smsNotifications).apply();
                        }

                        if (billReminders != null) {
                            switchBillReminders.setChecked(billReminders);
                            editor.putBoolean("bill_reminders", billReminders).apply();
                        }

                        if (paymentReminders != null) {
                            switchPaymentReminders.setChecked(paymentReminders);
                            editor.putBoolean("payment_reminders", paymentReminders).apply();
                        }

                        if (budgetAlerts != null) {
                            switchBudgetAlerts.setChecked(budgetAlerts);
                            editor.putBoolean("budget_alerts", budgetAlerts).apply();
                        }

                        if (securityAlerts != null) {
                            switchSecurityAlerts.setChecked(securityAlerts);
                            editor.putBoolean("security_alerts", securityAlerts).apply();
                        }

                        if (promotional != null) {
                            switchPromotional.setChecked(promotional);
                            editor.putBoolean("promotional", promotional).apply();
                        }

                        if (newsletter != null) {
                            switchNewsletter.setChecked(newsletter);
                            editor.putBoolean("newsletter", newsletter).apply();
                        }
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e("Notifications", "Error loading notification settings: " + e.getMessage());
                });
    }

    private void saveNotificationSetting(String settingKey, boolean isEnabled) {
        // Save to SharedPreferences
        editor.putBoolean(settingKey, isEnabled);
        editor.apply();

        // Save to Firestore
        if (userId != null) {
            Map<String, Object> settings = new HashMap<>();
            settings.put(settingKey, isEnabled);
            settings.put("updatedAt", System.currentTimeMillis());

            db.collection("users")
                    .document(userId)
                    .collection("settings")
                    .document("notifications")
                    .set(settings)
                    .addOnSuccessListener(aVoid -> {
                        Log.d("Notifications", "Notification setting saved: " + settingKey);
                    })
                    .addOnFailureListener(e -> {
                        Log.e("Notifications", "Error saving notification setting: " + e.getMessage());
                    });
        }
    }

    private void loadNotifications() {
        if (userId == null) return;

        db.collection("users")
                .document(userId)
                .collection("notifications")
                .orderBy("timestamp", Query.Direction.DESCENDING)
                .limit(50)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    notificationList.clear();

                    if (queryDocumentSnapshots != null && !queryDocumentSnapshots.isEmpty()) {
                        for (QueryDocumentSnapshot document : queryDocumentSnapshots) {
                            try {
                                String id = document.getId();
                                String title = document.getString("title");
                                String message = document.getString("message");
                                String type = document.getString("type");
                                Long timestamp = document.getLong("timestamp");
                                Boolean isRead = document.getBoolean("read");

                                if (title != null && message != null && timestamp != null) {
                                    NotificationItem notification = new NotificationItem(
                                            id,
                                            title,
                                            message,
                                            type != null ? type : "general",
                                            timestamp,
                                            isRead != null ? isRead : false
                                    );
                                    notificationList.add(notification);
                                }
                            } catch (Exception e) {
                                Log.e("Notifications", "Error parsing notification: " + e.getMessage());
                            }
                        }
                    }

                    // Update UI
                    updateNotificationsUI();
                })
                .addOnFailureListener(e -> {
                    Log.e("Notifications", "Error loading notifications: " + e.getMessage());
                    Toast.makeText(this, "Failed to load notifications", Toast.LENGTH_SHORT).show();
                });
    }

    private void listenForNotifications() {
        if (userId == null) return;

        // Remove existing listener if any
        if (notificationsListener != null) {
            notificationsListener.remove();
        }

        // Set up real-time listener for notifications
        notificationsListener = db.collection("users")
                .document(userId)
                .collection("notifications")
                .orderBy("timestamp", Query.Direction.DESCENDING)
                .addSnapshotListener((queryDocumentSnapshots, e) -> {
                    if (e != null) {
                        Log.e("Notifications", "Listen failed: " + e.getMessage());
                        return;
                    }

                    List<NotificationItem> tempList = new ArrayList<>();

                    if (queryDocumentSnapshots != null && !queryDocumentSnapshots.isEmpty()) {
                        for (DocumentSnapshot document : queryDocumentSnapshots) {
                            try {
                                String id = document.getId();
                                String title = document.getString("title");
                                String message = document.getString("message");
                                String type = document.getString("type");
                                Long timestamp = document.getLong("timestamp");
                                Boolean isRead = document.getBoolean("read");

                                if (title != null && message != null && timestamp != null) {
                                    NotificationItem notification = new NotificationItem(
                                            id,
                                            title,
                                            message,
                                            type != null ? type : "general",
                                            timestamp,
                                            isRead != null ? isRead : false
                                    );
                                    tempList.add(notification);
                                }
                            } catch (Exception ex) {
                                Log.e("Notifications", "Error parsing notification: " + ex.getMessage());
                            }
                        }
                    }

                    // Update the main list
                    notificationList.clear();
                    notificationList.addAll(tempList);

                    // Update UI on main thread
                    runOnUiThread(() -> {
                        notificationsAdapter.notifyDataSetChanged();
                        updateNotificationsUI();
                    });
                });
    }

    private void updateNotificationsUI() {
        if (notificationList.isEmpty()) {
            recyclerNotifications.setVisibility(View.GONE);
            cardNoNotifications.setVisibility(View.VISIBLE);
            textNoNotifications.setText("No notifications yet");
        } else {
            recyclerNotifications.setVisibility(View.VISIBLE);
            cardNoNotifications.setVisibility(View.GONE);
        }
    }

    private void markNotificationAsRead(String notificationId) {
        if (userId == null) return;

        db.collection("users")
                .document(userId)
                .collection("notifications")
                .document(notificationId)
                .update("read", true)
                .addOnSuccessListener(aVoid -> {
                    Log.d("Notifications", "Notification marked as read: " + notificationId);
                })
                .addOnFailureListener(e -> {
                    Log.e("Notifications", "Error marking notification as read: " + e.getMessage());
                });
    }

    private void deleteNotification(String notificationId, int position) {
        if (userId == null) return;

        // Remove from list immediately (optimistic update)
        if (position >= 0 && position < notificationList.size()) {
            notificationList.remove(position);
            notificationsAdapter.notifyItemRemoved(position);
            updateNotificationsUI();
        }

        // Delete from Firestore
        db.collection("users")
                .document(userId)
                .collection("notifications")
                .document(notificationId)
                .delete()
                .addOnSuccessListener(aVoid -> {
                    Log.d("Notifications", "Notification deleted: " + notificationId);
                    Toast.makeText(this, "Notification deleted", Toast.LENGTH_SHORT).show();
                })
                .addOnFailureListener(e -> {
                    Log.e("Notifications", "Error deleting notification: " + e.getMessage());
                    // Reload notifications on failure
                    loadNotifications();
                });
    }

    private void clearAllNotifications() {
        if (userId == null) return;

        // Clear list immediately (optimistic update)
        notificationList.clear();
        notificationsAdapter.notifyDataSetChanged();
        updateNotificationsUI();

        // Delete all notifications from Firestore
        db.collection("users")
                .document(userId)
                .collection("notifications")
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    for (DocumentSnapshot document : queryDocumentSnapshots) {
                        document.getReference().delete();
                    }
                    Toast.makeText(this, "All notifications cleared", Toast.LENGTH_SHORT).show();
                })
                .addOnFailureListener(e -> {
                    Log.e("Notifications", "Error clearing notifications: " + e.getMessage());
                    Toast.makeText(this, "Failed to clear notifications", Toast.LENGTH_SHORT).show();
                });
    }

    private void createNotificationChannel() {
        // Create the NotificationChannel, but only on API 26+
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            CharSequence name = "Family Wallet Notifications";
            String description = "Notifications for bill reminders, payments, and security alerts";
            int importance = NotificationManager.IMPORTANCE_DEFAULT;

            NotificationChannel channel = new NotificationChannel(CHANNEL_ID, name, importance);
            channel.setDescription(description);

            // Register the channel with the system
            NotificationManager notificationManager = getSystemService(NotificationManager.class);
            notificationManager.createNotificationChannel(channel);
        }
    }

    private void sendTestNotification() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationCompat.Builder builder = new NotificationCompat.Builder(this, CHANNEL_ID)
                    .setSmallIcon(R.drawable.ic_notifications)
                    .setContentTitle("Test Notification")
                    .setContentText("This is a test notification from Family Wallet")
                    .setPriority(NotificationCompat.PRIORITY_DEFAULT);

            NotificationManagerCompat notificationManager = NotificationManagerCompat.from(this);
            notificationManager.notify(1, builder.build());

            Toast.makeText(this, "Test notification sent", Toast.LENGTH_SHORT).show();
        } else {
            Toast.makeText(this, "Notification channel not supported on this device", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    public void onBackPressed() {
        super.onBackPressed();
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
    }

    // Notification Item Model
    public static class NotificationItem {
        private String id;
        private String title;
        private String message;
        private String type;
        private long timestamp;
        private boolean isRead;

        public NotificationItem(String id, String title, String message, String type, long timestamp, boolean isRead) {
            this.id = id;
            this.title = title;
            this.message = message;
            this.type = type;
            this.timestamp = timestamp;
            this.isRead = isRead;
        }

        public String getId() { return id; }
        public String getTitle() { return title; }
        public String getMessage() { return message; }
        public String getType() { return type; }
        public long getTimestamp() { return timestamp; }
        public boolean isRead() { return isRead; }

        public void setRead(boolean read) { isRead = read; }
    }

    // Notifications Adapter
    private class NotificationsAdapter extends RecyclerView.Adapter<NotificationsAdapter.ViewHolder> {
        private List<NotificationItem> notificationList;

        public NotificationsAdapter(List<NotificationItem> notificationList) {
            this.notificationList = notificationList;
        }

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_notification, parent, false);
            return new ViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            NotificationItem notification = notificationList.get(position);

            // Set notification data
            holder.textTitle.setText(notification.getTitle());
            holder.textMessage.setText(notification.getMessage());

            // Format date and time
            Date date = new Date(notification.getTimestamp());
            String dateStr = dateFormat.format(date);
            String timeStr = timeFormat.format(date);
            holder.textDate.setText(dateStr);
            holder.textTime.setText(timeStr);

            // Set icon based on notification type
            int iconRes = R.drawable.ic_notifications;
            int iconColor = getColor(R.color.primary_color);

            switch (notification.getType()) {
                case "bill":
                    iconRes = R.drawable.ic_bills;
                    iconColor = getColor(R.color.expense_color);
                    break;
                case "payment":
                    iconRes = R.drawable.ic_payment;
                    iconColor = getColor(R.color.income_color);
                    break;
                case "budget":
                    iconRes = R.drawable.ic_budget;
                    iconColor = getColor(R.color.warning_color);
                    break;
                case "security":
                    iconRes = R.drawable.ic_shield;
                    iconColor = getColor(R.color.error_color);
                    break;
                case "reminder":
                    iconRes = R.drawable.ic_reminder;
                    iconColor = getColor(R.color.info_color);
                    break;
                case "promotional":
                    iconRes = R.drawable.ic_promotional;
                    iconColor = getColor(R.color.success_color);
                    break;
            }

            holder.imageIcon.setImageResource(iconRes);
            holder.imageIcon.setColorFilter(iconColor, android.graphics.PorterDuff.Mode.SRC_IN);

            // Set read/unread state
            if (notification.isRead()) {
                holder.cardNotification.setCardBackgroundColor(getColor(R.color.background_color));
                holder.textTitle.setAlpha(0.6f);
                holder.textMessage.setAlpha(0.6f);
            } else {
                holder.cardNotification.setCardBackgroundColor(getColor(R.color.unread_notification_bg));
                holder.textTitle.setAlpha(1f);
                holder.textMessage.setAlpha(1f);
            }

            // Set click listeners
            holder.cardNotification.setOnClickListener(v -> {
                // Mark as read on click
                if (!notification.isRead()) {
                    notification.setRead(true);
                    notifyItemChanged(position);
                    markNotificationAsRead(notification.getId());
                }

                // Show notification details
                showNotificationDetails(notification);
            });

            holder.btnDelete.setOnClickListener(v -> {
                deleteNotification(notification.getId(), position);
            });
        }

        @Override
        public int getItemCount() {
            return notificationList.size();
        }

        class ViewHolder extends RecyclerView.ViewHolder {
            MaterialCardView cardNotification;
            ImageView imageIcon;
            TextView textTitle, textMessage, textDate, textTime;
            com.google.android.material.button.MaterialButton btnDelete;

            ViewHolder(@NonNull View itemView) {
                super(itemView);
                cardNotification = itemView.findViewById(R.id.card_notification);
                imageIcon = itemView.findViewById(R.id.image_icon);
                textTitle = itemView.findViewById(R.id.text_title);
                textMessage = itemView.findViewById(R.id.text_message);
                textDate = itemView.findViewById(R.id.text_date);
                textTime = itemView.findViewById(R.id.text_time);
                btnDelete = itemView.findViewById(R.id.btn_delete);
            }
        }
    }

    private void showNotificationDetails(NotificationItem notification) {
        android.app.AlertDialog.Builder builder = new android.app.AlertDialog.Builder(this);
        builder.setTitle(notification.getTitle());

        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_notification_details, null);
        builder.setView(dialogView);

        TextView textMessage = dialogView.findViewById(R.id.text_message);
        TextView textType = dialogView.findViewById(R.id.text_type);
        TextView textDate = dialogView.findViewById(R.id.text_date);
        TextView textTime = dialogView.findViewById(R.id.text_time);

        textMessage.setText(notification.getMessage());
        textType.setText("Type: " + notification.getType().toUpperCase());

        Date date = new Date(notification.getTimestamp());
        textDate.setText("Date: " + dateFormat.format(date));
        textTime.setText("Time: " + timeFormat.format(date));

        builder.setPositiveButton("OK", null);
        builder.setNegativeButton("Delete", (dialog, which) -> {
            // Find position of this notification
            for (int i = 0; i < notificationList.size(); i++) {
                if (notificationList.get(i).getId().equals(notification.getId())) {
                    deleteNotification(notification.getId(), i);
                    break;
                }
            }
        });

        builder.show();
    }
}
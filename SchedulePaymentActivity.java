package com.example.family_wallet;

import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.DatePicker;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.snackbar.Snackbar;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.EventListener;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FirebaseFirestoreException;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.google.firebase.firestore.QuerySnapshot;

import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class SchedulePaymentActivity extends BaseActivity {

    // UI Components
    private EditText editAmount, editDescription, editCategory, editDate;
    private RadioGroup radioPaymentType;
    private RadioButton radioOneTime, radioRecurring;
    private View layoutRecurringOptions;
    private Spinner spinnerFrequency;
    private MaterialButton btnSchedule;
    private RecyclerView recyclerScheduledPayments;
    private View layoutEmpty;
    private TextView textEmptyTitle, textEmptyMessage;
    private TextView textPaymentsTitle;
    private ImageView btnBack;

    // Data
    private List<ScheduledPayment> paymentList;
    private ScheduledPaymentAdapter paymentAdapter;

    // Firebase
    private FirebaseFirestore db;
    private FirebaseAuth auth;
    private String userId;
    private ListenerRegistration paymentsListener;

    // Date picker
    private Calendar selectedDate;
    private SimpleDateFormat dateFormat = new SimpleDateFormat("dd MMM yyyy", Locale.getDefault());
    private SimpleDateFormat transactionDateFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());

    // Colors
    private int colorGreen, colorRed, colorOrange, colorGray;

    // Refresh flag
    private boolean needsRefresh = false;

    // Undo tracking
    private int lastDeletePosition = -1;
    private ScheduledPayment lastDeletedPayment = null;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_schedule_payment);

        // Initialize Firebase
        initializeFirebase();

        // Initialize colors
        initializeColors();

        // Initialize UI
        initializeViews();
        setupToolbar();
        setupSpinner();
        setupClickListeners();
        setupRecyclerView();
    }

    @Override
    protected void onStart() {
        super.onStart();
        // Start listening for real-time updates
        if (userId != null) {
            loadScheduledPayments();
        }
    }

    @Override
    protected void onStop() {
        super.onStop();
        // Don't remove listener in onStop
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        // Remove Firebase listener
        if (paymentsListener != null) {
            paymentsListener.remove();
            paymentsListener = null;
        }
    }

    private void initializeFirebase() {
        try {
            db = FirebaseFirestore.getInstance();
            auth = FirebaseAuth.getInstance();
            FirebaseUser currentUser = auth.getCurrentUser();

            if (currentUser != null) {
                userId = currentUser.getUid();
                Log.d("SchedulePayment", "User ID: " + userId);
            } else {
                Toast.makeText(this, "Please login first", Toast.LENGTH_LONG).show();
                finish();
            }
        } catch (Exception e) {
            Log.e("SchedulePayment", "Firebase initialization error: " + e.getMessage());
            Toast.makeText(this, "Firebase initialization failed", Toast.LENGTH_LONG).show();
        }
    }

    private void initializeColors() {
        try {
            colorGreen = getResources().getColor(R.color.income_color);
        } catch (Exception e) {
            colorGreen = 0xFF4CAF50;
        }

        try {
            colorRed = getResources().getColor(R.color.expense_color);
        } catch (Exception e) {
            colorRed = 0xFFF44336;
        }

        try {
            colorOrange = getResources().getColor(R.color.warning_color);
        } catch (Exception e) {
            colorOrange = 0xFFFF9800;
        }

        try {
            colorGray = getResources().getColor(R.color.gray);
        } catch (Exception e) {
            colorGray = 0xFF9E9E9E;
        }
    }

    private void initializeViews() {
        // Input fields
        editAmount = findViewById(R.id.edit_amount);
        editDescription = findViewById(R.id.edit_description);
        editCategory = findViewById(R.id.edit_category);
        editDate = findViewById(R.id.edit_date);

        // Radio buttons
        radioPaymentType = findViewById(R.id.radio_payment_type);
        radioOneTime = findViewById(R.id.radio_one_time);
        radioRecurring = findViewById(R.id.radio_recurring);

        // Recurring options
        layoutRecurringOptions = findViewById(R.id.layout_recurring_options);
        spinnerFrequency = findViewById(R.id.spinner_frequency);

        // Button
        btnSchedule = findViewById(R.id.btn_schedule);

        // RecyclerView
        recyclerScheduledPayments = findViewById(R.id.recycler_scheduled_payments);
        layoutEmpty = findViewById(R.id.layout_empty);
        textEmptyTitle = findViewById(R.id.text_empty_title);
        textEmptyMessage = findViewById(R.id.text_empty_message);
        textPaymentsTitle = findViewById(R.id.text_payments_title);

        // Back button
        btnBack = findViewById(R.id.btn_back);

        // Set empty state texts
        textEmptyTitle.setText("No Scheduled Payments");
        textEmptyMessage.setText("You haven't scheduled any payments yet. Schedule your first payment above!");

        // Set default date (tomorrow)
        selectedDate = Calendar.getInstance();
        selectedDate.add(Calendar.DAY_OF_MONTH, 1);
        editDate.setText(dateFormat.format(selectedDate.getTime()));

        // Set default category
        editCategory.setText("General");
    }

    private void setupToolbar() {
        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);

        // Remove default title
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayShowTitleEnabled(false);
        }

        // Setup back button
        btnBack.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                onBackPressed();
            }
        });
    }

    private void setupSpinner() {
        // Frequency options
        String[] frequencies = {"Daily", "Weekly", "Monthly", "Quarterly", "Yearly"};
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_item,
                frequencies
        );
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerFrequency.setAdapter(adapter);

        // Set default selection (Monthly)
        spinnerFrequency.setSelection(2);
    }

    private void setupClickListeners() {
        // Date picker
        findViewById(R.id.layout_date).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showDatePicker();
            }
        });

        // Payment type change
        radioPaymentType.setOnCheckedChangeListener(new RadioGroup.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(RadioGroup group, int checkedId) {
                if (checkedId == R.id.radio_recurring) {
                    layoutRecurringOptions.setVisibility(View.VISIBLE);
                } else {
                    layoutRecurringOptions.setVisibility(View.GONE);
                }
            }
        });

        // Schedule button
        btnSchedule.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                schedulePayment();
            }
        });
    }

    private void setupRecyclerView() {
        paymentList = new ArrayList<>();
        paymentAdapter = new ScheduledPaymentAdapter(paymentList);

        recyclerScheduledPayments.setLayoutManager(new LinearLayoutManager(this));
        recyclerScheduledPayments.setAdapter(paymentAdapter);

        // Add item decoration for spacing
        recyclerScheduledPayments.addItemDecoration(new androidx.recyclerview.widget.DividerItemDecoration(
                this, androidx.recyclerview.widget.DividerItemDecoration.VERTICAL));
    }

    private void showDatePicker() {
        Calendar currentDate = Calendar.getInstance();
        DatePickerDialog datePickerDialog = new DatePickerDialog(
                this,
                new DatePickerDialog.OnDateSetListener() {
                    @Override
                    public void onDateSet(DatePicker view, int year, int month, int dayOfMonth) {
                        selectedDate.set(year, month, dayOfMonth);
                        editDate.setText(dateFormat.format(selectedDate.getTime()));
                    }
                },
                selectedDate.get(Calendar.YEAR),
                selectedDate.get(Calendar.MONTH),
                selectedDate.get(Calendar.DAY_OF_MONTH)
        );

        // Set minimum date to tomorrow
        Calendar minDate = Calendar.getInstance();
        minDate.add(Calendar.DAY_OF_MONTH, 1);
        datePickerDialog.getDatePicker().setMinDate(minDate.getTimeInMillis());

        // Set maximum date to 5 years from now
        Calendar maxDate = Calendar.getInstance();
        maxDate.add(Calendar.YEAR, 5);
        datePickerDialog.getDatePicker().setMaxDate(maxDate.getTimeInMillis());

        datePickerDialog.show();
    }

    private void schedulePayment() {
        // Validation
        String amountStr = editAmount.getText().toString().trim();
        String description = editDescription.getText().toString().trim();
        String category = editCategory.getText().toString().trim();
        String date = editDate.getText().toString().trim();

        if (amountStr.isEmpty()) {
            showError(editAmount, "Please enter amount");
            return;
        }

        if (description.isEmpty()) {
            showError(editDescription, "Please enter description");
            return;
        }

        if (category.isEmpty()) {
            category = "General";
        }

        try {
            double amount = Double.parseDouble(amountStr);

            // Validate amount
            if (amount <= 0) {
                showError(editAmount, "Amount must be greater than 0");
                return;
            }

            if (amount > 1000000000) {
                showError(editAmount, "Amount is too large");
                return;
            }

            // Validate date is in future
            Calendar today = Calendar.getInstance();
            today.set(Calendar.HOUR_OF_DAY, 0);
            today.set(Calendar.MINUTE, 0);
            today.set(Calendar.SECOND, 0);
            today.set(Calendar.MILLISECOND, 0);

            Calendar selectedDateCopy = (Calendar) selectedDate.clone();
            selectedDateCopy.set(Calendar.HOUR_OF_DAY, 0);
            selectedDateCopy.set(Calendar.MINUTE, 0);
            selectedDateCopy.set(Calendar.SECOND, 0);
            selectedDateCopy.set(Calendar.MILLISECOND, 0);

            if (selectedDateCopy.getTimeInMillis() <= today.getTimeInMillis()) {
                Toast.makeText(this, "Please select a future date", Toast.LENGTH_SHORT).show();
                showDatePicker();
                return;
            }

            String paymentType = radioOneTime.isChecked() ? "One Time" : "Recurring";
            String frequency = radioRecurring.isChecked() ?
                    spinnerFrequency.getSelectedItem().toString() : "None";

            // Create payment data
            Map<String, Object> paymentData = new HashMap<>();
            paymentData.put("amount", amount);
            paymentData.put("description", description);
            paymentData.put("category", category);
            paymentData.put("paymentType", paymentType);
            paymentData.put("frequency", frequency);
            paymentData.put("scheduledDate", selectedDate.getTimeInMillis());
            paymentData.put("status", "Pending");
            paymentData.put("createdAt", System.currentTimeMillis());
            paymentData.put("userId", userId);
            paymentData.put("formattedDate", dateFormat.format(selectedDate.getTime()));
            paymentData.put("transactionDate", transactionDateFormat.format(selectedDate.getTime()));

            // Show loading
            btnSchedule.setEnabled(false);
            btnSchedule.setText("Scheduling...");

            // Save to Firestore
            db.collection("scheduledPayments")
                    .add(paymentData)
                    .addOnSuccessListener(documentReference -> {
                        String paymentId = documentReference.getId();

                        Log.d("SchedulePayment", "✅ Payment saved with ID: " + paymentId);

                        runOnUiThread(() -> {
                            // Clear form
                            clearForm();

                            // Reset button
                            btnSchedule.setEnabled(true);
                            btnSchedule.setText("Schedule Payment");

                            Toast.makeText(this, "Payment scheduled successfully!", Toast.LENGTH_SHORT).show();

                            // Set refresh flag
                            needsRefresh = true;
                        });
                    })
                    .addOnFailureListener(e -> {
                        runOnUiThread(() -> {
                            Log.e("SchedulePayment", "Error saving payment: " + e.getMessage());

                            // Reset button
                            btnSchedule.setEnabled(true);
                            btnSchedule.setText("Schedule Payment");

                            Toast.makeText(this, "Failed to schedule payment", Toast.LENGTH_LONG).show();
                        });
                    });

        } catch (NumberFormatException e) {
            showError(editAmount, "Please enter a valid amount");
        } catch (Exception e) {
            Log.e("SchedulePayment", "Error: " + e.getMessage());
            Toast.makeText(this, "An error occurred", Toast.LENGTH_SHORT).show();
        }
    }

    private void showError(EditText editText, String error) {
        editText.setError(error);
        editText.requestFocus();
    }

    private void clearForm() {
        editAmount.setText("");
        editDescription.setText("");
        editCategory.setText("General");

        // Reset to default date (tomorrow)
        selectedDate = Calendar.getInstance();
        selectedDate.add(Calendar.DAY_OF_MONTH, 1);
        editDate.setText(dateFormat.format(selectedDate.getTime()));

        // Reset to one-time payment
        radioOneTime.setChecked(true);
        layoutRecurringOptions.setVisibility(View.GONE);

        // Clear errors
        editAmount.setError(null);
        editDescription.setError(null);
    }

    private void loadScheduledPayments() {
        if (userId == null) {
            updateEmptyState();
            return;
        }

        // Show loading in empty state
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                textEmptyTitle.setText("Loading...");
                textEmptyMessage.setText("Please wait while we load your scheduled payments");
                layoutEmpty.setVisibility(View.VISIBLE);
                recyclerScheduledPayments.setVisibility(View.GONE);
                textPaymentsTitle.setVisibility(View.GONE);
            }
        });

        // Remove existing listener if any
        if (paymentsListener != null) {
            paymentsListener.remove();
        }

        // Set up real-time listener
        paymentsListener = db.collection("scheduledPayments")
                .whereEqualTo("userId", userId)
                .orderBy("scheduledDate", com.google.firebase.firestore.Query.Direction.ASCENDING)
                .addSnapshotListener(new EventListener<QuerySnapshot>() {
                    @Override
                    public void onEvent(@Nullable QuerySnapshot queryDocumentSnapshots,
                                        @Nullable FirebaseFirestoreException e) {
                        if (e != null) {
                            Log.e("SchedulePayment", "Listen failed: " + e.getMessage());
                            runOnUiThread(() -> {
                                textEmptyTitle.setText("Error Loading Payments");
                                textEmptyMessage.setText("Unable to load scheduled payments. Please check your internet connection.");
                                updateEmptyState();
                            });
                            return;
                        }

                        List<ScheduledPayment> tempList = new ArrayList<>();

                        if (queryDocumentSnapshots != null && !queryDocumentSnapshots.isEmpty()) {
                            Log.d("SchedulePayment", "Found " + queryDocumentSnapshots.size() + " scheduled payments");

                            for (QueryDocumentSnapshot document : queryDocumentSnapshots) {
                                try {
                                    String id = document.getId();
                                    String description = document.getString("description");
                                    String category = document.getString("category");
                                    Double amount = document.getDouble("amount");
                                    Long scheduledDate = document.getLong("scheduledDate");
                                    String status = document.getString("status");
                                    String paymentType = document.getString("paymentType");
                                    String frequency = document.getString("frequency");
                                    Long createdAt = document.getLong("createdAt");
                                    String formattedDate = document.getString("formattedDate");

                                    if (amount != null && scheduledDate != null) {
                                        String dateStr = formattedDate != null ? formattedDate :
                                                dateFormat.format(new Date(scheduledDate));

                                        ScheduledPayment payment = new ScheduledPayment(
                                                id,
                                                description != null ? description : "No Description",
                                                category != null ? category : "General",
                                                amount,
                                                dateStr,
                                                status != null ? status : "Pending",
                                                paymentType != null ? paymentType : "One Time",
                                                frequency != null ? frequency : "None",
                                                scheduledDate,
                                                createdAt != null ? createdAt : System.currentTimeMillis()
                                        );
                                        tempList.add(payment);
                                    }
                                } catch (Exception ex) {
                                    Log.e("SchedulePayment", "Error parsing document: " + ex.getMessage());
                                }
                            }

                            // Sort by scheduled date (ascending)
                            tempList.sort((p1, p2) -> Long.compare(p1.getScheduledDate(), p2.getScheduledDate()));
                        } else {
                            Log.d("SchedulePayment", "No scheduled payments found for user: " + userId);
                        }

                        // Update the main list and adapter
                        paymentList.clear();
                        paymentList.addAll(tempList);

                        // Update UI on main thread
                        runOnUiThread(new Runnable() {
                            @Override
                            public void run() {
                                paymentAdapter.notifyDataSetChanged();
                                updateEmptyState();
                            }
                        });
                    }
                });
    }

    private void updateEmptyState() {
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                if (paymentList.isEmpty()) {
                    if (textEmptyTitle.getText().toString().equals("Loading...")) {
                        textEmptyTitle.setText("No Scheduled Payments");
                        textEmptyMessage.setText("You haven't scheduled any payments yet. Schedule your first payment above!");
                    }
                    layoutEmpty.setVisibility(View.VISIBLE);
                    recyclerScheduledPayments.setVisibility(View.GONE);
                    textPaymentsTitle.setVisibility(View.GONE);
                } else {
                    layoutEmpty.setVisibility(View.GONE);
                    recyclerScheduledPayments.setVisibility(View.VISIBLE);
                    textPaymentsTitle.setVisibility(View.VISIBLE);
                }
            }
        });
    }

    private void deletePayment(final int position) {
        if (position < 0 || position >= paymentList.size()) return;

        final ScheduledPayment payment = paymentList.get(position);
        final String paymentId = payment.getId();

        new AlertDialog.Builder(this)
                .setTitle("Delete Payment")
                .setMessage("Are you sure you want to delete this scheduled payment?\n\n" +
                        "Description: " + payment.getDescription() + "\n" +
                        "Amount: ₹" + String.format(Locale.getDefault(), "%.2f", payment.getAmount()) + "\n" +
                        "Date: " + payment.getDate())
                .setPositiveButton("Delete", (dialog, which) -> {
                    // Store for undo
                    lastDeletePosition = position;
                    lastDeletedPayment = payment;

                    // Immediate UI update (optimistic update)
                    paymentList.remove(position);
                    paymentAdapter.notifyItemRemoved(position);
                    updateEmptyState();

                    // Show undo snackbar
                    Snackbar.make(findViewById(android.R.id.content),
                                    "Payment deleted", Snackbar.LENGTH_LONG)
                            .setAction("UNDO", v -> undoDelete())
                            .show();

                    // Delete from Firestore
                    db.collection("scheduledPayments")
                            .document(paymentId)
                            .delete()
                            .addOnSuccessListener(aVoid -> {
                                Log.d("SchedulePayment", "✅ Payment deleted from Firestore");
                            })
                            .addOnFailureListener(e -> {
                                Log.e("SchedulePayment", "❌ Failed to delete payment: " + e.getMessage());
                                // If Firebase delete fails, remove undo option
                                lastDeletePosition = -1;
                                lastDeletedPayment = null;
                            });
                })
                .setNegativeButton("Cancel", null)
                .setIcon(android.R.drawable.ic_dialog_alert)
                .show();
    }

    private void undoDelete() {
        if (lastDeletePosition != -1 && lastDeletedPayment != null) {
            // Add back to list
            paymentList.add(lastDeletePosition, lastDeletedPayment);
            paymentAdapter.notifyItemInserted(lastDeletePosition);
            updateEmptyState();

            // Add back to Firestore
            Map<String, Object> paymentData = new HashMap<>();
            paymentData.put("amount", lastDeletedPayment.getAmount());
            paymentData.put("description", lastDeletedPayment.getDescription());
            paymentData.put("category", lastDeletedPayment.getCategory());
            paymentData.put("paymentType", lastDeletedPayment.getPaymentType());
            paymentData.put("frequency", lastDeletedPayment.getFrequency());
            paymentData.put("scheduledDate", lastDeletedPayment.getScheduledDate());
            paymentData.put("status", lastDeletedPayment.getStatus());
            paymentData.put("createdAt", lastDeletedPayment.getCreatedAt());
            paymentData.put("userId", userId);
            paymentData.put("formattedDate", lastDeletedPayment.getDate());
            paymentData.put("transactionDate", transactionDateFormat.format(new Date(lastDeletedPayment.getScheduledDate())));

            db.collection("scheduledPayments")
                    .add(paymentData)
                    .addOnSuccessListener(documentReference -> {
                        Log.d("SchedulePayment", "✅ Payment restored: " + documentReference.getId());
                    })
                    .addOnFailureListener(e -> {
                        Log.e("SchedulePayment", "❌ Failed to restore payment: " + e.getMessage());
                    });

            // Reset undo tracking
            lastDeletePosition = -1;
            lastDeletedPayment = null;
        }
    }

    private void markAsPaid(final int position) {
        if (position < 0 || position >= paymentList.size()) return;

        final ScheduledPayment payment = paymentList.get(position);
        final String paymentId = payment.getId();

        new AlertDialog.Builder(this)
                .setTitle("Mark as Paid")
                .setMessage("Are you sure you want to mark this payment as paid?\n\n" +
                        "Description: " + payment.getDescription() + "\n" +
                        "Amount: ₹" + String.format(Locale.getDefault(), "%.2f", payment.getAmount()))
                .setPositiveButton("Mark as Paid", (dialog, which) -> {
                    // Immediate UI update (optimistic update)
                    payment.setStatus("Paid");
                    paymentAdapter.notifyItemChanged(position);

                    // Update Firestore
                    Map<String, Object> updates = new HashMap<>();
                    updates.put("status", "Paid");
                    updates.put("paidAt", System.currentTimeMillis());
                    updates.put("paidDate", transactionDateFormat.format(new Date()));

                    db.collection("scheduledPayments")
                            .document(paymentId)
                            .update(updates)
                            .addOnSuccessListener(aVoid -> {
                                Log.d("SchedulePayment", "✅ Payment marked as paid");

                                // Add to transactions collection
                                addToTransactions(payment);

                                Toast.makeText(SchedulePaymentActivity.this,
                                        "Payment marked as paid!", Toast.LENGTH_SHORT).show();
                            })
                            .addOnFailureListener(e -> {
                                Log.e("SchedulePayment", "❌ Failed to update payment: " + e.getMessage());
                                // Revert UI on failure
                                payment.setStatus("Pending");
                                paymentAdapter.notifyItemChanged(position);
                                Toast.makeText(SchedulePaymentActivity.this,
                                        "Failed to update payment", Toast.LENGTH_LONG).show();
                            });
                })
                .setNegativeButton("Cancel", null)
                .setIcon(android.R.drawable.ic_menu_save)
                .show();
    }

    private void editPayment(int position) {
        if (position < 0 || position >= paymentList.size()) return;

        ScheduledPayment payment = paymentList.get(position);

        // Don't allow editing paid payments
        if (payment.getStatus().equals("Paid")) {
            Toast.makeText(this, "Cannot edit paid payments", Toast.LENGTH_SHORT).show();
            return;
        }

        // Create edit dialog
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Edit Payment");

        // Inflate custom view
        View view = getLayoutInflater().inflate(R.layout.dialog_edit_payment, null);
        EditText editAmount = view.findViewById(R.id.edit_amount);
        EditText editDescription = view.findViewById(R.id.edit_description);
        EditText editCategory = view.findViewById(R.id.edit_category);
        RadioGroup radioGroup = view.findViewById(R.id.radio_payment_type);
        RadioButton radioOneTime = view.findViewById(R.id.radio_one_time);
        RadioButton radioRecurring = view.findViewById(R.id.radio_recurring);
        Spinner spinnerFrequency = view.findViewById(R.id.spinner_frequency);
        View layoutRecurringOptions = view.findViewById(R.id.layout_recurring_options);

        // Setup frequency spinner
        String[] frequencies = {"Daily", "Weekly", "Monthly", "Quarterly", "Yearly"};
        ArrayAdapter<String> frequencyAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, frequencies);
        spinnerFrequency.setAdapter(frequencyAdapter);

        // Populate with existing data
        editAmount.setText(String.valueOf(payment.getAmount()));
        editDescription.setText(payment.getDescription());
        editCategory.setText(payment.getCategory());

        if (payment.getPaymentType().equals("One Time")) {
            radioOneTime.setChecked(true);
            layoutRecurringOptions.setVisibility(View.GONE);
        } else {
            radioRecurring.setChecked(true);
            layoutRecurringOptions.setVisibility(View.VISIBLE);

            // Set frequency spinner
            for (int i = 0; i < frequencies.length; i++) {
                if (frequencies[i].equals(payment.getFrequency())) {
                    spinnerFrequency.setSelection(i);
                    break;
                }
            }
        }

        // Payment type change listener
        radioGroup.setOnCheckedChangeListener((group, checkedId) -> {
            if (checkedId == R.id.radio_recurring) {
                layoutRecurringOptions.setVisibility(View.VISIBLE);
            } else {
                layoutRecurringOptions.setVisibility(View.GONE);
            }
        });

        builder.setView(view);

        builder.setPositiveButton("Save", (dialog, which) -> {
            // Get updated values
            String amountStr = editAmount.getText().toString().trim();
            String description = editDescription.getText().toString().trim();
            String category = editCategory.getText().toString().trim();

            if (amountStr.isEmpty() || description.isEmpty()) {
                Toast.makeText(this, "Please fill all fields", Toast.LENGTH_SHORT).show();
                return;
            }

            try {
                double amount = Double.parseDouble(amountStr);
                String paymentType = radioOneTime.isChecked() ? "One Time" : "Recurring";
                String frequency = radioRecurring.isChecked() ?
                        spinnerFrequency.getSelectedItem().toString() : "None";

                // Update Firestore
                Map<String, Object> updates = new HashMap<>();
                updates.put("amount", amount);
                updates.put("description", description);
                updates.put("category", category);
                updates.put("paymentType", paymentType);
                updates.put("frequency", frequency);

                db.collection("scheduledPayments")
                        .document(payment.getId())
                        .update(updates)
                        .addOnSuccessListener(aVoid -> {
                            // Update local data
                            payment.setAmount(amount);
                            payment.setDescription(description);
                            payment.setCategory(category);
                            payment.setPaymentType(paymentType);
                            payment.setFrequency(frequency);

                            paymentAdapter.notifyItemChanged(position);
                            Toast.makeText(this, "Payment updated", Toast.LENGTH_SHORT).show();
                        })
                        .addOnFailureListener(e -> {
                            Toast.makeText(this, "Update failed: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                        });

            } catch (NumberFormatException e) {
                Toast.makeText(this, "Invalid amount", Toast.LENGTH_SHORT).show();
            }
        });

        builder.setNegativeButton("Cancel", null);
        builder.show();
    }

    private void addToTransactions(ScheduledPayment payment) {
        // Get current date for transaction
        Date currentDate = new Date();
        String transactionDate = transactionDateFormat.format(currentDate);

        // Create transaction data
        Map<String, Object> transactionData = new HashMap<>();
        transactionData.put("amount", payment.getAmount());
        transactionData.put("description", "[Scheduled] " + payment.getDescription());
        transactionData.put("category", payment.getCategory());
        transactionData.put("date", System.currentTimeMillis());
        transactionData.put("transactionDate", transactionDate);
        transactionData.put("formattedDate", dateFormat.format(currentDate));
        transactionData.put("timestamp", System.currentTimeMillis());
        transactionData.put("userId", userId);
        transactionData.put("type", "expense");
        transactionData.put("paymentType", payment.getPaymentType());
        transactionData.put("paymentId", payment.getId());
        transactionData.put("isScheduledPayment", true);
        transactionData.put("originalScheduledDate", payment.getScheduledDate());
        transactionData.put("status", "completed");

        // Add to transactions collection
        db.collection("transactions")
                .add(transactionData)
                .addOnSuccessListener(documentReference -> {
                    Log.d("SchedulePayment", "✅ Transaction added to All Transactions: " + documentReference.getId());

                    // Also add to expenses collection for backward compatibility
                    addToExpenses(payment, transactionDate);
                })
                .addOnFailureListener(e -> {
                    Log.e("SchedulePayment", "❌ Failed to add transaction: " + e.getMessage());
                });
    }

    private void addToExpenses(ScheduledPayment payment, String transactionDate) {
        Map<String, Object> expenseData = new HashMap<>();
        expenseData.put("amount", payment.getAmount());
        expenseData.put("description", "[Scheduled] " + payment.getDescription());
        expenseData.put("category", payment.getCategory());
        expenseData.put("date", System.currentTimeMillis());
        expenseData.put("transactionDate", transactionDate);
        expenseData.put("formattedDate", dateFormat.format(new Date()));
        expenseData.put("timestamp", System.currentTimeMillis());
        expenseData.put("userId", userId);
        expenseData.put("type", "expense");
        expenseData.put("paymentId", payment.getId());
        expenseData.put("isScheduledPayment", true);
        expenseData.put("originalScheduledDate", payment.getScheduledDate());

        // Add to expenses collection for backward compatibility
        db.collection("expenses")
                .add(expenseData)
                .addOnSuccessListener(documentReference -> {
                    Log.d("SchedulePayment", "✅ Expense added from scheduled payment: " + documentReference.getId());
                })
                .addOnFailureListener(e -> {
                    Log.e("SchedulePayment", "❌ Failed to add expense: " + e.getMessage());
                });
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            onBackPressed();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    @Override
    public void onBackPressed() {
        // Create intent to pass back to calling activity
        Intent returnIntent = new Intent();

        if (needsRefresh) {
            // Set result to indicate data was added/updated
            setResult(RESULT_OK, returnIntent);
        } else {
            setResult(RESULT_CANCELED, returnIntent);
        }

        super.onBackPressed();
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
    }

    @Override
    protected void onResume() {
        super.onResume();
        needsRefresh = false;
    }

    // Model class
    public static class ScheduledPayment {
        private String id;
        private String description;
        private String category;
        private double amount;
        private String date;
        private String status;
        private String paymentType;
        private String frequency;
        private long scheduledDate;
        private long createdAt;

        public ScheduledPayment(String id, String description, String category, double amount,
                                String date, String status, String paymentType, String frequency,
                                long scheduledDate, long createdAt) {
            this.id = id;
            this.description = description;
            this.category = category;
            this.amount = amount;
            this.date = date;
            this.status = status;
            this.paymentType = paymentType;
            this.frequency = frequency;
            this.scheduledDate = scheduledDate;
            this.createdAt = createdAt;
        }

        public String getId() { return id; }
        public String getDescription() { return description; }
        public String getCategory() { return category; }
        public double getAmount() { return amount; }
        public String getDate() { return date; }
        public String getStatus() { return status; }
        public String getPaymentType() { return paymentType; }
        public String getFrequency() { return frequency; }
        public long getScheduledDate() { return scheduledDate; }
        public long getCreatedAt() { return createdAt; }
        public void setStatus(String status) { this.status = status; }
        public void setAmount(double amount) { this.amount = amount; }
        public void setDescription(String description) { this.description = description; }
        public void setCategory(String category) { this.category = category; }
        public void setPaymentType(String paymentType) { this.paymentType = paymentType; }
        public void setFrequency(String frequency) { this.frequency = frequency; }
    }

    // Adapter class
    private class ScheduledPaymentAdapter extends RecyclerView.Adapter<ScheduledPaymentAdapter.ViewHolder> {
        private List<ScheduledPayment> paymentList;

        public ScheduledPaymentAdapter(List<ScheduledPayment> paymentList) {
            this.paymentList = paymentList;
        }

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_scheduled_payment, parent, false);
            return new ViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            ScheduledPayment payment = paymentList.get(position);

            // Set icon based on payment type
            int iconRes = payment.getPaymentType().equals("Recurring") ?
                    R.drawable.ic_recurring : R.drawable.ic_payment;

            try {
                holder.imagePaymentType.setImageResource(iconRes);
            } catch (Exception e) {
                holder.imagePaymentType.setImageResource(R.drawable.ic_payment);
            }

            // Set texts
            holder.textDescription.setText(payment.getDescription());
            holder.textCategory.setText(payment.getCategory());
            holder.textDate.setText(payment.getDate());
            holder.textStatus.setText(payment.getStatus());
            holder.textPaymentType.setText(payment.getPaymentType());

            // Format amount
            NumberFormat format = NumberFormat.getCurrencyInstance(new Locale("en", "IN"));
            format.setMaximumFractionDigits(0);
            holder.textAmount.setText(format.format(payment.getAmount()));

            // Set status color
            if (payment.getStatus().equals("Paid")) {
                holder.textStatus.setTextColor(colorGreen);
                holder.btnPayNow.setEnabled(false);
                holder.btnPayNow.setText("PAID");
                holder.btnPayNow.setBackgroundColor(colorGray);
                holder.btnPayNow.setOnClickListener(null);
            } else {
                holder.textStatus.setTextColor(colorOrange);
                holder.btnPayNow.setEnabled(true);
                holder.btnPayNow.setText("MARK AS PAID");
                holder.btnPayNow.setBackgroundColor(colorGreen);

                // Use ViewHolder position instead of parameter position
                holder.btnPayNow.setTag(position);
                holder.btnPayNow.setOnClickListener(v -> {
                    int pos = (int) v.getTag();
                    if (pos != RecyclerView.NO_POSITION) {
                        markAsPaid(pos);
                    }
                });
            }

            // Store position in tag
            holder.itemView.setTag(position);

            // Fix delete button
            holder.btnDelete.setTag(position);
            holder.btnDelete.setOnClickListener(v -> {
                int pos = (int) v.getTag();
                if (pos != RecyclerView.NO_POSITION) {
                    deletePayment(pos);
                }
            });

            // Fix edit button
            holder.btnEdit.setTag(position);
            holder.btnEdit.setOnClickListener(v -> {
                int pos = (int) v.getTag();
                if (pos != RecyclerView.NO_POSITION) {
                    editPayment(pos);
                }
            });

            // Show frequency if it's recurring
            if (payment.getPaymentType().equals("Recurring")) {
                holder.textFrequency.setText("Every: " + payment.getFrequency());
                holder.textFrequency.setVisibility(View.VISIBLE);
            } else {
                holder.textFrequency.setVisibility(View.GONE);
            }
        }

        @Override
        public int getItemCount() {
            return paymentList.size();
        }

        class ViewHolder extends RecyclerView.ViewHolder {
            ImageView imagePaymentType;
            TextView textDescription, textCategory, textAmount, textDate, textStatus,
                    textPaymentType, textFrequency;
            MaterialButton btnPayNow, btnEdit, btnDelete;

            ViewHolder(@NonNull View itemView) {
                super(itemView);
                try {
                    imagePaymentType = itemView.findViewById(R.id.image_payment_type);
                    textDescription = itemView.findViewById(R.id.text_description);
                    textCategory = itemView.findViewById(R.id.text_category);
                    textAmount = itemView.findViewById(R.id.text_amount);
                    textDate = itemView.findViewById(R.id.text_date);
                    textStatus = itemView.findViewById(R.id.text_status);
                    textPaymentType = itemView.findViewById(R.id.text_payment_type);
                    textFrequency = itemView.findViewById(R.id.text_frequency);
                    btnPayNow = itemView.findViewById(R.id.btn_pay_now);
                    btnEdit = itemView.findViewById(R.id.btn_edit);
                    btnDelete = itemView.findViewById(R.id.btn_delete);
                } catch (Exception e) {
                    Log.e("SchedulePaymentAdapter", "Error finding views: " + e.getMessage());
                }
            }
        }
    }
}
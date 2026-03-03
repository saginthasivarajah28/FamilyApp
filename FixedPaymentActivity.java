package com.example.family_wallet;

import android.app.AlertDialog;
import android.content.DialogInterface;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class FixedPaymentActivity extends AppCompatActivity {

    // UI Components
    private EditText editAmount, editDescription, editCategory;
    private Spinner spinnerFrequency;
    private MaterialButton btnAddFixedPayment;
    private RecyclerView recyclerFixedPayments;
    private View layoutEmpty;
    private TextView textEmptyTitle, textEmptyMessage;

    // Data
    private List<FixedPayment> paymentList;
    private FixedPaymentAdapter paymentAdapter;

    // Firebase
    private FirebaseFirestore db;
    private FirebaseAuth auth;
    private String userId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_fixed_payment);

        // Initialize Firebase
        initializeFirebase();

        // Initialize UI
        initializeViews();
        setupToolbar();
        setupSpinner();
        setupClickListeners();
        setupRecyclerView();
        loadFixedPayments();
    }

    private void initializeFirebase() {
        try {
            db = FirebaseFirestore.getInstance();
            auth = FirebaseAuth.getInstance();
            FirebaseUser currentUser = auth.getCurrentUser();

            if (currentUser != null) {
                userId = currentUser.getUid();
                Log.d("FixedPayment", "User ID: " + userId);
            } else {
                Toast.makeText(this, "Please login first", Toast.LENGTH_LONG).show();
                finish();
            }
        } catch (Exception e) {
            Log.e("FixedPayment", "Initialization error: " + e.getMessage());
            Toast.makeText(this, "Firebase initialization failed", Toast.LENGTH_LONG).show();
        }
    }

    private void initializeViews() {
        // Input fields
        editAmount = findViewById(R.id.edit_amount);
        editDescription = findViewById(R.id.edit_description);
        editCategory = findViewById(R.id.edit_category);

        // Spinner
        spinnerFrequency = findViewById(R.id.spinner_frequency);

        // Button
        btnAddFixedPayment = findViewById(R.id.btn_add_fixed_payment);

        // RecyclerView
        recyclerFixedPayments = findViewById(R.id.recycler_fixed_payments);
        layoutEmpty = findViewById(R.id.layout_empty);
        textEmptyTitle = findViewById(R.id.text_empty_title);
        textEmptyMessage = findViewById(R.id.text_empty_message);

        // Set empty state texts
        textEmptyTitle.setText("No Fixed Payments");
        textEmptyMessage.setText("You haven't added any fixed payments yet. Add your first fixed payment above!");
    }

    private void setupToolbar() {
        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);

        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle("Fixed Payments");
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setDisplayShowHomeEnabled(true);
        }
    }

    private void setupSpinner() {
        // Frequency options
        String[] frequencies = {"Monthly", "Weekly", "Quarterly", "Yearly", "Daily"};
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_item,
                frequencies
        );
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerFrequency.setAdapter(adapter);
    }

    private void setupClickListeners() {
        // Add fixed payment button
        btnAddFixedPayment.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                addFixedPayment();
            }
        });
    }

    private void setupRecyclerView() {
        paymentList = new ArrayList<>();
        paymentAdapter = new FixedPaymentAdapter(paymentList);

        recyclerFixedPayments.setLayoutManager(new LinearLayoutManager(this));
        recyclerFixedPayments.setAdapter(paymentAdapter);
    }

    private void addFixedPayment() {
        // Validation
        String amountStr = editAmount.getText().toString().trim();
        String description = editDescription.getText().toString().trim();
        String category = editCategory.getText().toString().trim();

        if (amountStr.isEmpty()) {
            editAmount.setError("Please enter amount");
            editAmount.requestFocus();
            return;
        }

        if (description.isEmpty()) {
            editDescription.setError("Please enter description");
            editDescription.requestFocus();
            return;
        }

        if (category.isEmpty()) {
            category = "General";
        }

        try {
            double amount = Double.parseDouble(amountStr);

            // Validate amount
            if (amount <= 0) {
                editAmount.setError("Amount must be greater than 0");
                editAmount.requestFocus();
                return;
            }

            String frequency = spinnerFrequency.getSelectedItem().toString();
            long createdAt = System.currentTimeMillis();

            // Calculate next due date (1 month from now for monthly, etc.)
            long nextDueDate = calculateNextDueDate(frequency);

            if (userId == null) {
                Toast.makeText(this, "Please login first", Toast.LENGTH_SHORT).show();
                return;
            }

            // Show loading
            btnAddFixedPayment.setEnabled(false);
            btnAddFixedPayment.setText("Adding...");

            // Create payment data
            Map<String, Object> paymentData = new HashMap<>();
            paymentData.put("amount", amount);
            paymentData.put("description", description);
            paymentData.put("category", category);
            paymentData.put("frequency", frequency);
            paymentData.put("nextDueDate", nextDueDate);
            paymentData.put("lastPaidDate", null);
            paymentData.put("status", "Active");
            paymentData.put("createdAt", createdAt);
            paymentData.put("userId", userId);
            paymentData.put("totalPaid", 0);
            paymentData.put("paymentCount", 0);

            // Save to Firestore
            String finalCategory = category;
            db.collection("fixedPayments")
                    .add(paymentData)
                    .addOnSuccessListener(documentReference -> {
                        String paymentId = documentReference.getId();

                        Log.d("FixedPayment", "Fixed payment saved with ID: " + paymentId);

                        // Add to local list
                        FixedPayment newPayment = new FixedPayment(
                                paymentId,
                                description,
                                finalCategory,
                                amount,
                                frequency,
                                nextDueDate,
                                "Active",
                                0,
                                0
                        );
                        paymentList.add(0, newPayment);

                        // Update UI
                        paymentAdapter.notifyItemInserted(0);
                        updateEmptyState();

                        // Clear form
                        clearForm();

                        // Reset button
                        btnAddFixedPayment.setEnabled(true);
                        btnAddFixedPayment.setText("Add Fixed Payment");

                        Toast.makeText(this, "Fixed payment added successfully!", Toast.LENGTH_SHORT).show();

                        // Scroll to top
                        recyclerFixedPayments.scrollToPosition(0);
                    })
                    .addOnFailureListener(e -> {
                        Log.e("FixedPayment", "Error saving fixed payment: " + e.getMessage());

                        // Reset button
                        btnAddFixedPayment.setEnabled(true);
                        btnAddFixedPayment.setText("Add Fixed Payment");

                        Toast.makeText(this, "Failed to add fixed payment: " + e.getMessage(), Toast.LENGTH_LONG).show();
                    });

        } catch (NumberFormatException e) {
            editAmount.setError("Please enter a valid amount");
            editAmount.requestFocus();
        }
    }

    private long calculateNextDueDate(String frequency) {
        Calendar calendar = Calendar.getInstance();

        switch (frequency) {
            case "Daily":
                calendar.add(Calendar.DAY_OF_MONTH, 1);
                break;
            case "Weekly":
                calendar.add(Calendar.DAY_OF_MONTH, 7);
                break;
            case "Monthly":
                calendar.add(Calendar.MONTH, 1);
                break;
            case "Quarterly":
                calendar.add(Calendar.MONTH, 3);
                break;
            case "Yearly":
                calendar.add(Calendar.YEAR, 1);
                break;
            default:
                calendar.add(Calendar.MONTH, 1);
                break;
        }

        return calendar.getTimeInMillis();
    }

    private void clearForm() {
        editAmount.setText("");
        editDescription.setText("");
        editCategory.setText("");

        // Clear errors
        editAmount.setError(null);
        editDescription.setError(null);
    }

    private void loadFixedPayments() {
        if (userId == null) {
            updateEmptyState();
            return;
        }

        // Show loading in empty state
        textEmptyTitle.setText("Loading...");
        textEmptyMessage.setText("Please wait while we load your fixed payments");
        layoutEmpty.setVisibility(View.VISIBLE);
        recyclerFixedPayments.setVisibility(View.GONE);

        db.collection("fixedPayments")
                .whereEqualTo("userId", userId)
                .orderBy("nextDueDate")
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    paymentList.clear();

                    if (queryDocumentSnapshots.isEmpty()) {
                        Log.d("FixedPayment", "No fixed payments found");
                    } else {
                        Log.d("FixedPayment", "Found " + queryDocumentSnapshots.size() + " fixed payments");
                    }

                    for (QueryDocumentSnapshot document : queryDocumentSnapshots) {
                        try {
                            String id = document.getId();
                            String description = document.getString("description");
                            String category = document.getString("category");
                            Double amount = document.getDouble("amount");
                            String frequency = document.getString("frequency");
                            Long nextDueDate = document.getLong("nextDueDate");
                            String status = document.getString("status");
                            Long lastPaidDate = document.getLong("lastPaidDate");
                            Long totalPaid = document.getLong("totalPaid");
                            Long paymentCount = document.getLong("paymentCount");

                            if (amount != null && nextDueDate != null) {
                                FixedPayment payment = new FixedPayment(
                                        id,
                                        description != null ? description : "No Description",
                                        category != null ? category : "General",
                                        amount,
                                        frequency != null ? frequency : "Monthly",
                                        nextDueDate,
                                        status != null ? status : "Active",
                                        totalPaid != null ? totalPaid : 0,
                                        paymentCount != null ? paymentCount : 0
                                );

                                if (lastPaidDate != null) {
                                    payment.setLastPaidDate(lastPaidDate);
                                }

                                paymentList.add(payment);
                            }
                        } catch (Exception e) {
                            Log.e("FixedPayment", "Error parsing document: " + e.getMessage());
                        }
                    }

                    paymentAdapter.notifyDataSetChanged();
                    updateEmptyState();
                })
                .addOnFailureListener(e -> {
                    Log.e("FixedPayment", "Error loading payments: " + e.getMessage());
                    textEmptyTitle.setText("Error Loading Payments");
                    textEmptyMessage.setText("Unable to load fixed payments. Please check your internet connection.");
                    updateEmptyState();
                });
    }

    private void updateEmptyState() {
        if (paymentList.isEmpty()) {
            if (textEmptyTitle.getText().toString().equals("Loading...")) {
                textEmptyTitle.setText("No Fixed Payments");
                textEmptyMessage.setText("You haven't added any fixed payments yet. Add your first fixed payment above!");
            }
            layoutEmpty.setVisibility(View.VISIBLE);
            recyclerFixedPayments.setVisibility(View.GONE);
        } else {
            layoutEmpty.setVisibility(View.GONE);
            recyclerFixedPayments.setVisibility(View.VISIBLE);
        }
    }

    private void markAsPaid(final int position) {
        if (position < 0 || position >= paymentList.size()) return;

        final FixedPayment payment = paymentList.get(position);
        final String paymentId = payment.getId();

        // Calculate next due date based on frequency
        long currentTime = System.currentTimeMillis();
        long nextDueDate = calculateNextDueDate(payment.getFrequency());

        // Show confirmation dialog
        new AlertDialog.Builder(this)
                .setTitle("Mark as Paid")
                .setMessage("Are you sure you want to mark this payment as paid?\n\n" +
                        "Description: " + payment.getDescription() + "\n" +
                        "Amount: ₹" + payment.getAmount() + "\n" +
                        "Frequency: " + payment.getFrequency())
                .setPositiveButton("Mark as Paid", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        Map<String, Object> updates = new HashMap<>();
                        updates.put("lastPaidDate", currentTime);
                        updates.put("nextDueDate", nextDueDate);
                        updates.put("totalPaid", payment.getTotalPaid() + payment.getAmount());
                        updates.put("paymentCount", payment.getPaymentCount() + 1);

                        db.collection("fixedPayments")
                                .document(paymentId)
                                .update(updates)
                                .addOnSuccessListener(aVoid -> {
                                    // Update local payment
                                    payment.setLastPaidDate(currentTime);
                                    payment.setNextDueDate(nextDueDate);
                                    payment.setTotalPaid((long) (payment.getTotalPaid() + payment.getAmount()));
                                    payment.setPaymentCount(payment.getPaymentCount() + 1);

                                    paymentAdapter.notifyItemChanged(position);
                                    Toast.makeText(FixedPaymentActivity.this, "Payment marked as paid!", Toast.LENGTH_SHORT).show();
                                })
                                .addOnFailureListener(e -> {
                                    Toast.makeText(FixedPaymentActivity.this, "Failed to update payment: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                                });
                    }
                })
                .setNegativeButton("Cancel", null)
                .setIcon(R.drawable.ic_payment)
                .show();
    }

    private void deletePayment(final int position) {
        if (position < 0 || position >= paymentList.size()) return;

        final FixedPayment payment = paymentList.get(position);
        final String paymentId = payment.getId();

        new AlertDialog.Builder(this)
                .setTitle("Delete Fixed Payment")
                .setMessage("Are you sure you want to delete this fixed payment?\n\n" +
                        "Description: " + payment.getDescription() + "\n" +
                        "Amount: ₹" + payment.getAmount() + "\n" +
                        "Frequency: " + payment.getFrequency())
                .setPositiveButton("Delete", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        db.collection("fixedPayments")
                                .document(paymentId)
                                .delete()
                                .addOnSuccessListener(aVoid -> {
                                    paymentList.remove(position);
                                    paymentAdapter.notifyItemRemoved(position);
                                    updateEmptyState();
                                    Toast.makeText(FixedPaymentActivity.this, "Fixed payment deleted", Toast.LENGTH_SHORT).show();
                                })
                                .addOnFailureListener(e -> {
                                    Toast.makeText(FixedPaymentActivity.this, "Failed to delete payment", Toast.LENGTH_SHORT).show();
                                });
                    }
                })
                .setNegativeButton("Cancel", null)
                .setIcon(android.R.drawable.ic_dialog_alert)
                .show();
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
        super.onBackPressed();
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Refresh data when activity resumes
        if (userId != null) {
            loadFixedPayments();
        }
    }

    // Model class for Fixed Payment
    public static class FixedPayment {
        private String id;
        private String description;
        private String category;
        private double amount;
        private String frequency;
        private long nextDueDate;
        private String status;
        private long lastPaidDate;
        private long totalPaid;
        private long paymentCount;

        public FixedPayment(String id, String description, String category, double amount,
                            String frequency, long nextDueDate, String status,
                            long totalPaid, long paymentCount) {
            this.id = id;
            this.description = description;
            this.category = category;
            this.amount = amount;
            this.frequency = frequency;
            this.nextDueDate = nextDueDate;
            this.status = status;
            this.totalPaid = totalPaid;
            this.paymentCount = paymentCount;
        }

        public String getId() { return id; }
        public String getDescription() { return description; }
        public String getCategory() { return category; }
        public double getAmount() { return amount; }
        public String getFrequency() { return frequency; }
        public long getNextDueDate() { return nextDueDate; }
        public String getStatus() { return status; }
        public long getLastPaidDate() { return lastPaidDate; }
        public long getTotalPaid() { return totalPaid; }
        public long getPaymentCount() { return paymentCount; }

        public void setLastPaidDate(long lastPaidDate) { this.lastPaidDate = lastPaidDate; }
        public void setNextDueDate(long nextDueDate) { this.nextDueDate = nextDueDate; }
        public void setTotalPaid(long totalPaid) { this.totalPaid = totalPaid; }
        public void setPaymentCount(long paymentCount) { this.paymentCount = paymentCount; }

        public String getFormattedNextDueDate() {
            Calendar calendar = Calendar.getInstance();
            calendar.setTimeInMillis(nextDueDate);
            int day = calendar.get(Calendar.DAY_OF_MONTH);
            int month = calendar.get(Calendar.MONTH) + 1;
            int year = calendar.get(Calendar.YEAR);
            return String.format(Locale.getDefault(), "%02d/%02d/%d", day, month, year);
        }

        public String getFormattedLastPaidDate() {
            if (lastPaidDate == 0) return "Never";
            Calendar calendar = Calendar.getInstance();
            calendar.setTimeInMillis(lastPaidDate);
            int day = calendar.get(Calendar.DAY_OF_MONTH);
            int month = calendar.get(Calendar.MONTH) + 1;
            int year = calendar.get(Calendar.YEAR);
            return String.format(Locale.getDefault(), "%02d/%02d/%d", day, month, year);
        }
    }

    // Adapter class for Fixed Payments
    private class FixedPaymentAdapter extends RecyclerView.Adapter<FixedPaymentAdapter.ViewHolder> {
        private List<FixedPayment> paymentList;

        public FixedPaymentAdapter(List<FixedPayment> paymentList) {
            this.paymentList = paymentList;
        }

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_fixed_payment, parent, false);
            return new ViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            FixedPayment payment = paymentList.get(position);

            // Set icon based on category
            int iconRes = getIconForCategory(payment.getCategory());
            holder.imageCategory.setImageResource(iconRes);

            // Set texts
            holder.textDescription.setText(payment.getDescription());
            holder.textCategory.setText(payment.getCategory());
            holder.textAmount.setText(formatCurrency(payment.getAmount()));
            holder.textFrequency.setText("Every " + payment.getFrequency());
            holder.textNextDue.setText("Next Due: " + payment.getFormattedNextDueDate());
            holder.textLastPaid.setText("Last Paid: " + payment.getFormattedLastPaidDate());
            holder.textTotalPaid.setText("Total Paid: " + formatCurrency(payment.getTotalPaid()));
            holder.textPaymentCount.setText("Times Paid: " + payment.getPaymentCount());

            // Store position in final variable for use in click listeners
            final int pos = position;

            // Button click listeners
            holder.btnMarkPaid.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    markAsPaid(pos);
                }
            });

            holder.btnEdit.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    // For now, show a toast. You can implement edit functionality later
                    Toast.makeText(FixedPaymentActivity.this,
                            "Edit feature coming soon!", Toast.LENGTH_SHORT).show();
                }
            });

            holder.btnDelete.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    deletePayment(pos);
                }
            });
        }

        @Override
        public int getItemCount() {
            return paymentList.size();
        }

        class ViewHolder extends RecyclerView.ViewHolder {
            ImageView imageCategory;
            TextView textDescription, textCategory, textAmount, textFrequency,
                    textNextDue, textLastPaid, textTotalPaid, textPaymentCount;
            MaterialButton btnMarkPaid, btnEdit, btnDelete;

            ViewHolder(@NonNull View itemView) {
                super(itemView);
                imageCategory = itemView.findViewById(R.id.image_category);
                textDescription = itemView.findViewById(R.id.text_description);
                textCategory = itemView.findViewById(R.id.text_category);
                textAmount = itemView.findViewById(R.id.text_amount);
                textFrequency = itemView.findViewById(R.id.text_frequency);
                textNextDue = itemView.findViewById(R.id.text_next_due);
                textLastPaid = itemView.findViewById(R.id.text_last_paid);
                textTotalPaid = itemView.findViewById(R.id.text_total_paid);
                textPaymentCount = itemView.findViewById(R.id.text_payment_count);
                btnMarkPaid = itemView.findViewById(R.id.btn_mark_paid);
                btnEdit = itemView.findViewById(R.id.btn_edit);
                btnDelete = itemView.findViewById(R.id.btn_delete);
            }
        }
    }

    private String formatCurrency(double amount) {
        NumberFormat format = NumberFormat.getCurrencyInstance(new Locale("en", "IN"));
        format.setMaximumFractionDigits(0);
        return format.format(amount);
    }

    private int getIconForCategory(String category) {
        switch (category.toLowerCase()) {
            case "rent":
                return R.drawable.ic_home;
            case "electricity":
                return R.drawable.ic_lightbulb;
            case "water":
                return R.drawable.ic_water;
            case "internet":
                return R.drawable.ic_wifi;
            case "mobile":
                return R.drawable.ic_phone;
            case "insurance":
                return R.drawable.ic_shield;

            default:
                return R.drawable.ic_payment;
        }
    }
}
package com.example.family_wallet;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.ImageView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

public class AddIncomeActivity extends BaseActivity {

    // UI Components
    private ImageView backButton;
    private TextView titleText;
    private TextInputEditText amountInput, descriptionInput, dateInput;
    private Spinner incomeSourceSpinner, paymentMethodSpinner;
    private MaterialButton saveButton;

    // Firebase
    private FirebaseFirestore db;
    private FirebaseAuth auth;
    private FirebaseUser currentUser;

    // Data
    private Calendar selectedDate;
    private final SimpleDateFormat dateFormat = new SimpleDateFormat("dd MMM yyyy", Locale.getDefault());
    private final SimpleDateFormat dbDateFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_income);

        // Initialize Firebase
        db = FirebaseFirestore.getInstance();
        auth = FirebaseAuth.getInstance();
        currentUser = auth.getCurrentUser();

        initializeViews();
        setupClickListeners();
        setupSpinners();
        setupCurrentDate();
    }

    private void initializeViews() {
        backButton = findViewById(R.id.back_button);
        titleText = findViewById(R.id.title_text);
        amountInput = findViewById(R.id.amount_input);
        descriptionInput = findViewById(R.id.description_input);
        dateInput = findViewById(R.id.date_input);
        incomeSourceSpinner = findViewById(R.id.income_source_spinner);
        paymentMethodSpinner = findViewById(R.id.payment_method_spinner);
        saveButton = findViewById(R.id.save_button);

        titleText.setText("Add Income");
    }

    private void setupClickListeners() {
        // Back button
        backButton.setOnClickListener(v -> finish());

        // Date picker
        dateInput.setOnClickListener(v -> showDatePickerDialog());
        dateInput.setOnFocusChangeListener((v, hasFocus) -> {
            if (hasFocus) showDatePickerDialog();
        });

        // Save button
        saveButton.setOnClickListener(v -> saveIncomeToFirebase());
    }

    private void setupSpinners() {
        // Income Sources
        List<String> incomeSources = new ArrayList<>();
        incomeSources.add("Salary");
        incomeSources.add("Freelance");
        incomeSources.add("Business");
        incomeSources.add("Investment");
        incomeSources.add("Rental Income");
        incomeSources.add("Bonus");
        incomeSources.add("Gift");
        incomeSources.add("Refund");
        incomeSources.add("Other Income");

        ArrayAdapter<String> incomeAdapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_item,
                incomeSources
        );
        incomeAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        incomeSourceSpinner.setAdapter(incomeAdapter);

        // Payment Methods
        List<String> paymentMethods = new ArrayList<>();
        paymentMethods.add("Cash");
        paymentMethods.add("Bank Transfer");
        paymentMethods.add("UPI");
        paymentMethods.add("Credit Card");
        paymentMethods.add("Debit Card");
        paymentMethods.add("Cheque");
        paymentMethods.add("Other");

        ArrayAdapter<String> paymentAdapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_item,
                paymentMethods
        );
        paymentAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        paymentMethodSpinner.setAdapter(paymentAdapter);

        // Set default selections
        incomeSourceSpinner.setSelection(0); // Salary
        paymentMethodSpinner.setSelection(1); // Bank Transfer
    }

    private void setupCurrentDate() {
        selectedDate = Calendar.getInstance();
        dateInput.setText(dateFormat.format(selectedDate.getTime()));
    }

    private void showDatePickerDialog() {
        DatePickerDialog datePickerDialog = new DatePickerDialog(
                this,
                (view, year, month, dayOfMonth) -> {
                    selectedDate.set(year, month, dayOfMonth);
                    dateInput.setText(dateFormat.format(selectedDate.getTime()));
                },
                selectedDate.get(Calendar.YEAR),
                selectedDate.get(Calendar.MONTH),
                selectedDate.get(Calendar.DAY_OF_MONTH)
        );

        // Set max date to today (can't add income for future dates)
        datePickerDialog.getDatePicker().setMaxDate(System.currentTimeMillis());
        datePickerDialog.show();
    }

    private void saveIncomeToFirebase() {
        // Check if user is logged in
        if (currentUser == null) {
            Toast.makeText(this, "User not logged in. Please login first.", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        // Get input values
        String amountStr = amountInput.getText().toString().trim();
        String description = descriptionInput.getText().toString().trim();
        String date = dateInput.getText().toString().trim();
        String incomeSource = incomeSourceSpinner.getSelectedItem().toString();
        String paymentMethod = paymentMethodSpinner.getSelectedItem().toString();

        // Validation
        if (amountStr.isEmpty()) {
            amountInput.setError("Please enter amount");
            amountInput.requestFocus();
            return;
        }

        try {
            double amount = Double.parseDouble(amountStr);
            if (amount <= 0) {
                amountInput.setError("Amount must be greater than 0");
                amountInput.requestFocus();
                return;
            }

            if (description.isEmpty()) {
                description = incomeSource + " Income";
            }

            // Generate unique ID for the income
            String incomeId = UUID.randomUUID().toString();

            // Get current user details
            String userId = currentUser.getUid();
            String userEmail = currentUser.getEmail();
            String userName = currentUser.getDisplayName();

            if (userName == null || userName.isEmpty()) {
                userName = "User";
            }

            // Create timestamp
            long timestamp = System.currentTimeMillis();

            // Format dates
            String formattedDate = dateFormat.format(selectedDate.getTime());
            String dbDate = dbDateFormat.format(selectedDate.getTime());

            // Get month and year for querying
            int month = selectedDate.get(Calendar.MONTH) + 1; // 1-12
            int year = selectedDate.get(Calendar.YEAR);
            String monthYear = String.format(Locale.getDefault(), "%04d-%02d", year, month);

            // Create income data map for Firestore
            Map<String, Object> incomeData = new HashMap<>();
            incomeData.put("incomeId", incomeId);
            incomeData.put("userId", userId);
            incomeData.put("userEmail", userEmail);
            incomeData.put("userName", userName);
            incomeData.put("amount", amount);
            incomeData.put("formattedAmount", String.format(Locale.getDefault(), "₹ %,.2f", amount));
            incomeData.put("description", description);
            incomeData.put("source", incomeSource);
            incomeData.put("paymentMethod", paymentMethod);
            incomeData.put("date", formattedDate);
            incomeData.put("dbDate", dbDate);
            incomeData.put("month", month);
            incomeData.put("year", year);
            incomeData.put("monthYear", monthYear);
            incomeData.put("timestamp", timestamp);
            incomeData.put("type", "income");
            incomeData.put("createdAt", new Date());

            // Show loading state
            saveButton.setText("Saving...");
            saveButton.setEnabled(false);

            // Save to Firestore in "incomes" collection
            db.collection("incomes")
                    .document(incomeId)
                    .set(incomeData)
                    .addOnSuccessListener(aVoid -> {
                        // Also save to user's personal incomes collection
                        saveToUserIncomes(userId, incomeId, incomeData);
                    })
                    .addOnFailureListener(e -> {
                        // Hide loading state
                        saveButton.setText("Save Income");
                        saveButton.setEnabled(true);

                        Toast.makeText(AddIncomeActivity.this,
                                "Failed to save income: " + e.getMessage(),
                                Toast.LENGTH_SHORT).show();
                    });

        } catch (NumberFormatException e) {
            amountInput.setError("Please enter a valid amount");
            amountInput.requestFocus();
        }
    }

    private void saveToUserIncomes(String userId, String incomeId, Map<String, Object> incomeData) {
        // Save to user's personal incomes collection for easier querying
        db.collection("users")
                .document(userId)
                .collection("incomes")
                .document(incomeId)
                .set(incomeData)
                .addOnSuccessListener(aVoid -> {
                    // Also update user's total income
                    updateUserTotalIncome(userId, (Double) incomeData.get("amount"));
                })
                .addOnFailureListener(e -> {
                    // Hide loading state
                    saveButton.setText("Save Income");
                    saveButton.setEnabled(true);

                    Toast.makeText(AddIncomeActivity.this,
                            "Income saved but user data not updated: " + e.getMessage(),
                            Toast.LENGTH_SHORT).show();
                });
    }

    private void updateUserTotalIncome(String userId, double incomeAmount) {
        // Get current user document
        db.collection("users")
                .document(userId)
                .get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (documentSnapshot.exists()) {
                        // Get current total income
                        double currentTotalIncome = 0.0;
                        if (documentSnapshot.contains("totalIncome")) {
                            currentTotalIncome = documentSnapshot.getDouble("totalIncome");
                        }

                        // Update total income
                        double newTotalIncome = currentTotalIncome + incomeAmount;

                        Map<String, Object> updates = new HashMap<>();
                        updates.put("totalIncome", newTotalIncome);
                        updates.put("lastIncomeAdded", new Date());

                        // Update user document
                        db.collection("users")
                                .document(userId)
                                .update(updates)
                                .addOnSuccessListener(aVoid -> {
                                    // Also update total balance
                                    updateTotalBalance(userId, incomeAmount, "income");
                                })
                                .addOnFailureListener(e -> {
                                    saveButton.setText("Save Income");
                                    saveButton.setEnabled(true);

                                    Toast.makeText(AddIncomeActivity.this,
                                            "Income saved but total not updated",
                                            Toast.LENGTH_SHORT).show();
                                    clearForm();
                                    finish();
                                });
                    } else {
                        // Create user document if it doesn't exist
                        Map<String, Object> userData = new HashMap<>();
                        userData.put("totalIncome", incomeAmount);
                        userData.put("totalBalance", incomeAmount);
                        userData.put("lastIncomeAdded", new Date());
                        userData.put("createdAt", new Date());

                        db.collection("users")
                                .document(userId)
                                .set(userData)
                                .addOnSuccessListener(aVoid -> {
                                    saveButton.setText("Save Income");
                                    saveButton.setEnabled(true);

                                    Toast.makeText(AddIncomeActivity.this,
                                            "Income added successfully!",
                                            Toast.LENGTH_SHORT).show();
                                    clearForm();
                                    finish();
                                })
                                .addOnFailureListener(e -> {
                                    saveButton.setText("Save Income");
                                    saveButton.setEnabled(true);

                                    Toast.makeText(AddIncomeActivity.this,
                                            "Income saved but user profile not created",
                                            Toast.LENGTH_SHORT).show();
                                    clearForm();
                                    finish();
                                });
                    }
                })
                .addOnFailureListener(e -> {
                    saveButton.setText("Save Income");
                    saveButton.setEnabled(true);

                    Toast.makeText(AddIncomeActivity.this,
                            "Income saved but could not update total",
                            Toast.LENGTH_SHORT).show();
                    clearForm();
                    finish();
                });
    }

    private void updateTotalBalance(String userId, double amount, String type) {
        db.collection("users")
                .document(userId)
                .get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (documentSnapshot.exists()) {
                        double currentBalance = 0.0;
                        if (documentSnapshot.contains("totalBalance")) {
                            currentBalance = documentSnapshot.getDouble("totalBalance");
                        }

                        double newBalance;
                        if (type.equals("income")) {
                            newBalance = currentBalance + amount;
                        } else {
                            newBalance = currentBalance - amount;
                        }

                        Map<String, Object> updates = new HashMap<>();
                        updates.put("totalBalance", newBalance);

                        db.collection("users")
                                .document(userId)
                                .update(updates)
                                .addOnSuccessListener(aVoid -> {
                                    // Success - everything saved
                                    saveButton.setText("Save Income");
                                    saveButton.setEnabled(true);

                                    Toast.makeText(AddIncomeActivity.this,
                                            "Income added successfully!",
                                            Toast.LENGTH_SHORT).show();

                                    // Clear form and return to main activity
                                    clearForm();
                                    finish();
                                })
                                .addOnFailureListener(e -> {
                                    saveButton.setText("Save Income");
                                    saveButton.setEnabled(true);

                                    Toast.makeText(AddIncomeActivity.this,
                                            "Income saved but balance not updated",
                                            Toast.LENGTH_SHORT).show();
                                    clearForm();
                                    finish();
                                });
                    } else {
                        // This shouldn't happen as we already created user document
                        saveButton.setText("Save Income");
                        saveButton.setEnabled(true);

                        Toast.makeText(AddIncomeActivity.this,
                                "Income added successfully!",
                                Toast.LENGTH_SHORT).show();
                        clearForm();
                        finish();
                    }
                })
                .addOnFailureListener(e -> {
                    saveButton.setText("Save Income");
                    saveButton.setEnabled(true);

                    Toast.makeText(AddIncomeActivity.this,
                            "Income saved but could not update balance",
                            Toast.LENGTH_SHORT).show();
                    clearForm();
                    finish();
                });
    }

    private void clearForm() {
        amountInput.setText("");
        descriptionInput.setText("");
        // Keep date as current date
        setupCurrentDate();
        incomeSourceSpinner.setSelection(0);
        paymentMethodSpinner.setSelection(1);
        amountInput.requestFocus();
    }

    // Income model class
    public static class Income {
        private String incomeId;
        private String userId;
        private String description;
        private double amount;
        private String formattedAmount;
        private String date;
        private String dbDate;
        private String source;
        private String paymentMethod;
        private long timestamp;
        private int month;
        private int year;

        public Income() {
            // Required empty constructor for Firestore
        }

        public Income(String incomeId, String userId, String description, double amount,
                      String formattedAmount, String date, String dbDate, String source,
                      String paymentMethod, long timestamp, int month, int year) {
            this.incomeId = incomeId;
            this.userId = userId;
            this.description = description;
            this.amount = amount;
            this.formattedAmount = formattedAmount;
            this.date = date;
            this.dbDate = dbDate;
            this.source = source;
            this.paymentMethod = paymentMethod;
            this.timestamp = timestamp;
            this.month = month;
            this.year = year;
        }

        // Getters and setters
        public String getIncomeId() { return incomeId; }
        public void setIncomeId(String incomeId) { this.incomeId = incomeId; }

        public String getUserId() { return userId; }
        public void setUserId(String userId) { this.userId = userId; }

        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }

        public double getAmount() { return amount; }
        public void setAmount(double amount) { this.amount = amount; }

        public String getFormattedAmount() { return formattedAmount; }
        public void setFormattedAmount(String formattedAmount) { this.formattedAmount = formattedAmount; }

        public String getDate() { return date; }
        public void setDate(String date) { this.date = date; }

        public String getDbDate() { return dbDate; }
        public void setDbDate(String dbDate) { this.dbDate = dbDate; }

        public String getSource() { return source; }
        public void setSource(String source) { this.source = source; }

        public String getPaymentMethod() { return paymentMethod; }
        public void setPaymentMethod(String paymentMethod) { this.paymentMethod = paymentMethod; }

        public long getTimestamp() { return timestamp; }
        public void setTimestamp(long timestamp) { this.timestamp = timestamp; }

        public int getMonth() { return month; }
        public void setMonth(int month) { this.month = month; }

        public int getYear() { return year; }
        public void setYear(int year) { this.year = year; }
    }
}
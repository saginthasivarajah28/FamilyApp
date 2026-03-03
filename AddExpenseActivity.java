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

public class AddExpenseActivity extends BaseActivity {

    // UI Components
    private ImageView backButton;
    private TextView titleText;
    private TextInputEditText amountInput, descriptionInput, dateInput;
    private Spinner categorySpinner, paymentMethodSpinner;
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
        setContentView(R.layout.activity_add_expense);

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
        categorySpinner = findViewById(R.id.category_spinner);
        paymentMethodSpinner = findViewById(R.id.payment_method_spinner);
        saveButton = findViewById(R.id.save_button);

        titleText.setText("Add Expense");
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
        saveButton.setOnClickListener(v -> saveExpenseToFirebase());
    }

    private void setupSpinners() {
        // Expense Categories
        List<String> expenseCategories = new ArrayList<>();
        expenseCategories.add("Food & Dining");
        expenseCategories.add("Shopping");
        expenseCategories.add("Transportation");
        expenseCategories.add("Entertainment");
        expenseCategories.add("Bills & Utilities");
        expenseCategories.add("Healthcare");
        expenseCategories.add("Education");
        expenseCategories.add("Rent");
        expenseCategories.add("Home Maintenance");
        expenseCategories.add("Personal Care");
        expenseCategories.add("Travel");
        expenseCategories.add("Groceries");
        expenseCategories.add("Insurance");
        expenseCategories.add("Taxes");
        expenseCategories.add("Other");

        ArrayAdapter<String> categoryAdapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_item,
                expenseCategories
        );
        categoryAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        categorySpinner.setAdapter(categoryAdapter);

        // Payment Methods
        List<String> paymentMethods = new ArrayList<>();
        paymentMethods.add("Cash");
        paymentMethods.add("Credit Card");
        paymentMethods.add("Debit Card");
        paymentMethods.add("UPI");
        paymentMethods.add("Bank Transfer");
        paymentMethods.add("Wallet");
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
        categorySpinner.setSelection(0); // Food & Dining
        paymentMethodSpinner.setSelection(0); // Cash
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

        // Set max date to today (can't add expense for future dates)
        datePickerDialog.getDatePicker().setMaxDate(System.currentTimeMillis());
        datePickerDialog.show();
    }

    private void saveExpenseToFirebase() {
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
        String category = categorySpinner.getSelectedItem().toString();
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
                description = category;
            }

            // Generate unique ID for the expense
            String expenseId = UUID.randomUUID().toString();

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

            // Create expense data map for Firestore
            Map<String, Object> expenseData = new HashMap<>();
            expenseData.put("expenseId", expenseId);
            expenseData.put("userId", userId);
            expenseData.put("userEmail", userEmail);
            expenseData.put("userName", userName);
            expenseData.put("amount", amount);
            expenseData.put("formattedAmount", String.format(Locale.getDefault(), "₹ %,.2f", amount));
            expenseData.put("description", description);
            expenseData.put("category", category);
            expenseData.put("paymentMethod", paymentMethod);
            expenseData.put("date", formattedDate);
            expenseData.put("dbDate", dbDate);
            expenseData.put("month", month);
            expenseData.put("year", year);
            expenseData.put("monthYear", monthYear);
            expenseData.put("timestamp", timestamp);
            expenseData.put("type", "expense");
            expenseData.put("createdAt", new Date());

            // Show loading state
            saveButton.setText("Saving...");
            saveButton.setEnabled(false);

            // Save to Firestore in "expenses" collection
            db.collection("expenses")
                    .document(expenseId)
                    .set(expenseData)
                    .addOnSuccessListener(aVoid -> {
                        // Also save to user's personal expenses collection
                        saveToUserExpenses(userId, expenseId, expenseData);
                    })
                    .addOnFailureListener(e -> {
                        // Hide loading state
                        saveButton.setText("Save Expense");
                        saveButton.setEnabled(true);

                        Toast.makeText(AddExpenseActivity.this,
                                "Failed to save expense: " + e.getMessage(),
                                Toast.LENGTH_SHORT).show();
                    });

        } catch (NumberFormatException e) {
            amountInput.setError("Please enter a valid amount");
            amountInput.requestFocus();
        }
    }

    private void saveToUserExpenses(String userId, String expenseId, Map<String, Object> expenseData) {
        // Save to user's personal expenses collection for easier querying
        db.collection("users")
                .document(userId)
                .collection("expenses")
                .document(expenseId)
                .set(expenseData)
                .addOnSuccessListener(aVoid -> {
                    // Also update user's total expense
                    updateUserTotalExpense(userId, (Double) expenseData.get("amount"));
                })
                .addOnFailureListener(e -> {
                    // Hide loading state
                    saveButton.setText("Save Expense");
                    saveButton.setEnabled(true);

                    Toast.makeText(AddExpenseActivity.this,
                            "Expense saved but user data not updated: " + e.getMessage(),
                            Toast.LENGTH_SHORT).show();
                });
    }

    private void updateUserTotalExpense(String userId, double expenseAmount) {
        // Get current user document
        db.collection("users")
                .document(userId)
                .get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (documentSnapshot.exists()) {
                        // Get current total expense
                        double currentTotalExpense = 0.0;
                        if (documentSnapshot.contains("totalExpense")) {
                            currentTotalExpense = documentSnapshot.getDouble("totalExpense");
                        }

                        // Update total expense
                        double newTotalExpense = currentTotalExpense + expenseAmount;

                        Map<String, Object> updates = new HashMap<>();
                        updates.put("totalExpense", newTotalExpense);
                        updates.put("lastExpenseAdded", new Date());

                        // Update user document
                        db.collection("users")
                                .document(userId)
                                .update(updates)
                                .addOnSuccessListener(aVoid -> {
                                    // Success - everything saved
                                    saveButton.setText("Save Expense");
                                    saveButton.setEnabled(true);

                                    Toast.makeText(AddExpenseActivity.this,
                                            "Expense added successfully!",
                                            Toast.LENGTH_SHORT).show();

                                    // Clear form and return to main activity
                                    clearForm();
                                    finish();
                                })
                                .addOnFailureListener(e -> {
                                    saveButton.setText("Save Expense");
                                    saveButton.setEnabled(true);

                                    Toast.makeText(AddExpenseActivity.this,
                                            "Expense saved but total not updated",
                                            Toast.LENGTH_SHORT).show();
                                    clearForm();
                                    finish();
                                });
                    } else {
                        // Create user document if it doesn't exist
                        Map<String, Object> userData = new HashMap<>();
                        userData.put("totalExpense", expenseAmount);
                        userData.put("lastExpenseAdded", new Date());
                        userData.put("createdAt", new Date());

                        db.collection("users")
                                .document(userId)
                                .set(userData)
                                .addOnSuccessListener(aVoid -> {
                                    saveButton.setText("Save Expense");
                                    saveButton.setEnabled(true);

                                    Toast.makeText(AddExpenseActivity.this,
                                            "Expense added successfully!",
                                            Toast.LENGTH_SHORT).show();
                                    clearForm();
                                    finish();
                                })
                                .addOnFailureListener(e -> {
                                    saveButton.setText("Save Expense");
                                    saveButton.setEnabled(true);

                                    Toast.makeText(AddExpenseActivity.this,
                                            "Expense saved but user profile not created",
                                            Toast.LENGTH_SHORT).show();
                                    clearForm();
                                    finish();
                                });
                    }
                })
                .addOnFailureListener(e -> {
                    saveButton.setText("Save Expense");
                    saveButton.setEnabled(true);

                    Toast.makeText(AddExpenseActivity.this,
                            "Expense saved but could not update total",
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
        categorySpinner.setSelection(0);
        paymentMethodSpinner.setSelection(0);
        amountInput.requestFocus();
    }

    // Expense model class
    public static class Expense {
        private String expenseId;
        private String userId;
        private String description;
        private double amount;
        private String formattedAmount;
        private String date;
        private String dbDate;
        private String category;
        private String paymentMethod;
        private long timestamp;
        private int month;
        private int year;

        public Expense() {
            // Required empty constructor for Firestore
        }

        public Expense(String expenseId, String userId, String description, double amount,
                       String formattedAmount, String date, String dbDate, String category,
                       String paymentMethod, long timestamp, int month, int year) {
            this.expenseId = expenseId;
            this.userId = userId;
            this.description = description;
            this.amount = amount;
            this.formattedAmount = formattedAmount;
            this.date = date;
            this.dbDate = dbDate;
            this.category = category;
            this.paymentMethod = paymentMethod;
            this.timestamp = timestamp;
            this.month = month;
            this.year = year;
        }

        // Getters and setters
        public String getExpenseId() { return expenseId; }
        public void setExpenseId(String expenseId) { this.expenseId = expenseId; }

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

        public String getCategory() { return category; }
        public void setCategory(String category) { this.category = category; }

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
package com.example.family_wallet;

import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.graphics.Color;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.DatePicker;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.radiobutton.MaterialRadioButton;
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

public class LoansActivity extends BaseActivity {

    // UI Components
    private ImageView btnBack;
    private TextView textTotalLoans, textTotalAmount, textActiveLoans;
    private RecyclerView recyclerLoans;
    private MaterialButton btnAddLoan;
    private View layoutEmpty;
    private TextView textEmptyTitle, textEmptyMessage;

    // Data
    private List<Loan> loanList;
    private LoanAdapter loanAdapter;

    // Firebase
    private FirebaseFirestore db;
    private FirebaseAuth auth;
    private String userId;
    private ListenerRegistration loansListener;

    // Date formatter
    private SimpleDateFormat dateFormat = new SimpleDateFormat("dd MMM yyyy", Locale.getDefault());
    private SimpleDateFormat dateTimeFormat = new SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault());

    // Colors
    private int colorPrimary;
    private int colorGreen;
    private int colorRed;
    private int colorOrange;
    private int colorGray;

    // Undo tracking
    private int lastDeletePosition = -1;
    private Loan lastDeletedLoan = null;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_loans);

        // Initialize Firebase
        initializeFirebase();

        // Initialize colors
        initializeColors();

        // Initialize UI
        initializeViews();
        setupToolbar();
        setupRecyclerView();
        setupClickListeners();
    }

    @Override
    protected void onStart() {
        super.onStart();
        // Start listening for real-time updates
        if (userId != null) {
            loadLoans();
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
        // Clean up to prevent memory leaks
        if (recyclerLoans != null) {
            recyclerLoans.setAdapter(null);
        }

        // Remove Firebase listener
        if (loansListener != null) {
            loansListener.remove();
            loansListener = null;
        }
    }

    private void initializeFirebase() {
        try {
            db = FirebaseFirestore.getInstance();
            auth = FirebaseAuth.getInstance();
            FirebaseUser currentUser = auth.getCurrentUser();

            if (currentUser != null) {
                userId = currentUser.getUid();
                Log.d("Loans", "User ID: " + userId);
            } else {
                Toast.makeText(this, "Please login first", Toast.LENGTH_LONG).show();
                finish();
            }
        } catch (Exception e) {
            Log.e("Loans", "Firebase initialization error: " + e.getMessage());
            Toast.makeText(this, "Firebase initialization failed", Toast.LENGTH_LONG).show();
        }
    }

    private void initializeColors() {
        try {
            colorPrimary = getResources().getColor(R.color.primary_color);
        } catch (Exception e) {
            colorPrimary = Color.parseColor("#2196F3");
        }

        try {
            colorGreen = getResources().getColor(R.color.income_color);
        } catch (Exception e) {
            colorGreen = Color.parseColor("#4CAF50");
        }

        try {
            colorRed = getResources().getColor(R.color.expense_color);
        } catch (Exception e) {
            colorRed = Color.parseColor("#F44336");
        }

        try {
            colorOrange = getResources().getColor(R.color.warning_color);
        } catch (Exception e) {
            colorOrange = Color.parseColor("#FF9800");
        }

        try {
            colorGray = getResources().getColor(R.color.gray);
        } catch (Exception e) {
            colorGray = Color.parseColor("#9E9E9E");
        }
    }

    private void initializeViews() {
        // Toolbar
        btnBack = findViewById(R.id.btn_back);

        // Stats
        textTotalLoans = findViewById(R.id.text_total_loans);
        textTotalAmount = findViewById(R.id.text_total_amount);
        textActiveLoans = findViewById(R.id.text_active_loans);

        // RecyclerView
        recyclerLoans = findViewById(R.id.recycler_loans);

        // Button
        btnAddLoan = findViewById(R.id.btn_add_loan);

        // Empty state
        layoutEmpty = findViewById(R.id.layout_empty);
        textEmptyTitle = findViewById(R.id.text_empty_title);
        textEmptyMessage = findViewById(R.id.text_empty_message);

        // Set empty state texts
        textEmptyTitle.setText("No Loans");
        textEmptyMessage.setText("You haven't added any loans yet. Add your first loan to track it.");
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

    private void setupRecyclerView() {
        loanList = new ArrayList<>();
        loanAdapter = new LoanAdapter(loanList);

        recyclerLoans.setLayoutManager(new LinearLayoutManager(this));
        recyclerLoans.setAdapter(loanAdapter);

        // Add item decoration for spacing
        recyclerLoans.addItemDecoration(new androidx.recyclerview.widget.DividerItemDecoration(
                this, androidx.recyclerview.widget.DividerItemDecoration.VERTICAL));
    }

    private void setupClickListeners() {
        // Add loan button
        btnAddLoan.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showAddLoanDialog();
            }
        });
    }

    private void loadLoans() {
        if (userId == null) {
            updateEmptyState();
            return;
        }

        // Show loading
        showLoadingState();

        // Remove existing listener if any
        if (loansListener != null) {
            loansListener.remove();
        }

        // Set up real-time listener
        loansListener = db.collection("loans")
                .whereEqualTo("userId", userId)
                .orderBy("createdAt", com.google.firebase.firestore.Query.Direction.DESCENDING)
                .addSnapshotListener(new EventListener<QuerySnapshot>() {
                    @Override
                    public void onEvent(@Nullable QuerySnapshot queryDocumentSnapshots,
                                        @Nullable FirebaseFirestoreException e) {
                        if (e != null) {
                            Log.e("Loans", "Listen failed: " + e.getMessage());
                            runOnUiThread(() -> {
                                showErrorState("Unable to load loans. Please check your internet connection.");
                            });
                            return;
                        }

                        List<Loan> tempList = new ArrayList<>();

                        if (queryDocumentSnapshots != null && !queryDocumentSnapshots.isEmpty()) {
                            Log.d("Loans", "Found " + queryDocumentSnapshots.size() + " loans");

                            for (QueryDocumentSnapshot document : queryDocumentSnapshots) {
                                try {
                                    String id = document.getId();
                                    String name = document.getString("name");
                                    String person = document.getString("person");
                                    Double amount = document.getDouble("amount");
                                    Double paidAmount = document.getDouble("paidAmount");
                                    String type = document.getString("type");
                                    String status = document.getString("status");
                                    Long date = document.getLong("date");
                                    Long dueDate = document.getLong("dueDate");
                                    Long createdAt = document.getLong("createdAt");
                                    String description = document.getString("description");

                                    if (name != null && amount != null && type != null) {
                                        Loan loan = new Loan(
                                                id,
                                                name,
                                                person != null ? person : "",
                                                amount,
                                                paidAmount != null ? paidAmount : 0.0,
                                                type,
                                                status != null ? status : "active",
                                                date != null ? date : System.currentTimeMillis(),
                                                dueDate != null ? dueDate : 0L,
                                                createdAt != null ? createdAt : System.currentTimeMillis(),
                                                description != null ? description : ""
                                        );
                                        tempList.add(loan);
                                    }
                                } catch (Exception ex) {
                                    Log.e("Loans", "Error parsing document: " + ex.getMessage(), ex);
                                }
                            }
                        } else {
                            Log.d("Loans", "No loans found for user: " + userId);
                        }

                        // Update the main list
                        loanList.clear();
                        loanList.addAll(tempList);

                        // Update UI on main thread
                        runOnUiThread(new Runnable() {
                            @Override
                            public void run() {
                                loanAdapter.notifyDataSetChanged();
                                updateStats();
                                updateEmptyState();
                            }
                        });
                    }
                });
    }

    private void showLoadingState() {
        textEmptyTitle.setText("Loading...");
        textEmptyMessage.setText("Please wait while we load your loans");
        layoutEmpty.setVisibility(View.VISIBLE);
        recyclerLoans.setVisibility(View.GONE);
    }

    private void showErrorState(String message) {
        textEmptyTitle.setText("Error Loading Loans");
        textEmptyMessage.setText(message);
        updateEmptyState();
    }

    private void updateStats() {
        int totalLoans = loanList.size();
        int activeLoans = 0;
        double totalAmount = 0;
        double totalBalance = 0;

        for (Loan loan : loanList) {
            if (loan.getStatus().equals("active")) {
                activeLoans++;
            }

            if (loan.getType().equals("borrowed")) {
                totalAmount += loan.getAmount();
                totalBalance += (loan.getAmount() - loan.getPaidAmount());
            } else {
                totalAmount += loan.getAmount();
                totalBalance -= (loan.getAmount() - loan.getPaidAmount());
            }
        }

        // Update UI
        textTotalLoans.setText(String.valueOf(totalLoans));
        textActiveLoans.setText(String.valueOf(activeLoans));

        // Format amount with currency
        NumberFormat format = NumberFormat.getCurrencyInstance(new Locale("en", "IN"));
        format.setMaximumFractionDigits(0);
        textTotalAmount.setText(format.format(totalAmount));

        // Set color based on balance
        if (totalBalance > 0) {
            textTotalAmount.setTextColor(colorRed);
        } else if (totalBalance < 0) {
            textTotalAmount.setTextColor(colorGreen);
        } else {
            textTotalAmount.setTextColor(colorPrimary);
        }
    }

    private void updateEmptyState() {
        if (loanList.isEmpty()) {
            if (textEmptyTitle.getText().toString().equals("Loading...")) {
                textEmptyTitle.setText("No Loans");
                textEmptyMessage.setText("You haven't added any loans yet. Add your first loan to track it.");
            }
            layoutEmpty.setVisibility(View.VISIBLE);
            recyclerLoans.setVisibility(View.GONE);
        } else {
            layoutEmpty.setVisibility(View.GONE);
            recyclerLoans.setVisibility(View.VISIBLE);
        }
    }

    private void showAddLoanDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Add New Loan");

        // Inflate custom layout
        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_add_loan, null);
        builder.setView(dialogView);

        // Get views from dialog
        EditText editLoanName = dialogView.findViewById(R.id.edit_loan_name);
        EditText editPerson = dialogView.findViewById(R.id.edit_person);
        EditText editAmount = dialogView.findViewById(R.id.edit_amount);
        EditText editDescription = dialogView.findViewById(R.id.edit_description);
        EditText editDate = dialogView.findViewById(R.id.edit_date);
        EditText editDueDate = dialogView.findViewById(R.id.edit_due_date);
        RadioGroup radioLoanType = dialogView.findViewById(R.id.radio_loan_type);
        MaterialRadioButton radioBorrowed = dialogView.findViewById(R.id.radio_borrowed);
        MaterialRadioButton radioLent = dialogView.findViewById(R.id.radio_lent);

        // Set default dates
        Calendar today = Calendar.getInstance();
        Calendar dueDate = Calendar.getInstance();
        dueDate.add(Calendar.MONTH, 1);

        editDate.setText(dateFormat.format(today.getTime()));
        editDueDate.setText(dateFormat.format(dueDate.getTime()));

        final Long[] selectedDate = {today.getTimeInMillis()};
        final Long[] selectedDueDate = {dueDate.getTimeInMillis()};

        // Date picker listeners
        editDate.setOnClickListener(v -> showDatePicker(selectedDate, editDate));
        editDueDate.setOnClickListener(v -> showDatePicker(selectedDueDate, editDueDate));

        // Set dialog buttons
        builder.setPositiveButton("Add Loan", null);
        builder.setNegativeButton("Cancel", null);

        AlertDialog dialog = builder.create();
        dialog.show();

        // Override positive button to prevent auto-dismiss
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String loanName = editLoanName.getText().toString().trim();
                String person = editPerson.getText().toString().trim();
                String amountStr = editAmount.getText().toString().trim();
                String description = editDescription.getText().toString().trim();

                // Get loan type
                String loanType = radioBorrowed.isChecked() ? "borrowed" : "lent";

                // Validate inputs
                if (TextUtils.isEmpty(loanName)) {
                    editLoanName.setError("Please enter loan name");
                    editLoanName.requestFocus();
                    return;
                }

                if (TextUtils.isEmpty(person)) {
                    editPerson.setError("Please enter person name");
                    editPerson.requestFocus();
                    return;
                }

                if (TextUtils.isEmpty(amountStr)) {
                    editAmount.setError("Please enter amount");
                    editAmount.requestFocus();
                    return;
                }

                try {
                    double amount = Double.parseDouble(amountStr);

                    if (amount <= 0) {
                        editAmount.setError("Amount must be greater than 0");
                        editAmount.requestFocus();
                        return;
                    }

                    if (amount > 1000000000) {
                        editAmount.setError("Amount is too large");
                        editAmount.requestFocus();
                        return;
                    }

                    // Validate due date is after date
                    if (selectedDueDate[0] <= selectedDate[0]) {
                        Toast.makeText(LoansActivity.this,
                                "Due date must be after loan date", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    // Add loan to Firestore
                    addLoan(loanName, person, amount, description, loanType,
                            selectedDate[0], selectedDueDate[0]);
                    dialog.dismiss();

                } catch (NumberFormatException e) {
                    editAmount.setError("Please enter a valid amount");
                    editAmount.requestFocus();
                }
            }
        });
    }

    private void showDatePicker(final Long[] dateHolder, final EditText dateEditText) {
        Calendar calendar = Calendar.getInstance();
        if (dateHolder[0] > 0) {
            calendar.setTimeInMillis(dateHolder[0]);
        }

        DatePickerDialog datePickerDialog = new DatePickerDialog(
                this,
                new DatePickerDialog.OnDateSetListener() {
                    @Override
                    public void onDateSet(DatePicker view, int year, int month, int dayOfMonth) {
                        Calendar selectedDate = Calendar.getInstance();
                        selectedDate.set(year, month, dayOfMonth);
                        dateHolder[0] = selectedDate.getTimeInMillis();
                        dateEditText.setText(dateFormat.format(selectedDate.getTime()));
                    }
                },
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH)
        );

        datePickerDialog.show();
    }

    private void addLoan(String name, String person, double amount, String description,
                         String type, long date, long dueDate) {
        // Create loan data
        Map<String, Object> loanData = new HashMap<>();
        loanData.put("name", name);
        loanData.put("person", person);
        loanData.put("amount", amount);
        loanData.put("paidAmount", 0.0);
        loanData.put("type", type);
        loanData.put("status", "active");
        loanData.put("date", date);
        loanData.put("dueDate", dueDate);
        loanData.put("description", description);
        loanData.put("createdAt", System.currentTimeMillis());
        loanData.put("userId", userId);

        // Show loading
        btnAddLoan.setEnabled(false);
        btnAddLoan.setText("Adding...");

        // Save to Firestore
        db.collection("loans")
                .add(loanData)
                .addOnSuccessListener(documentReference -> {
                    String loanId = documentReference.getId();

                    // LOG ACTIVITY: Loan Created
                    logLoanActivity(loanId, name, "LOAN_CREATED",
                            "Loan created: " + name +
                                    ", Amount: " + formatCurrency(amount) +
                                    ", Type: " + type +
                                    ", Person: " + person);

                    Log.d("Loans", "Loan saved with ID: " + loanId);

                    runOnUiThread(() -> {
                        // Reset button
                        btnAddLoan.setEnabled(true);
                        btnAddLoan.setText("Add Loan");

                        Toast.makeText(LoansActivity.this, "Loan added successfully!", Toast.LENGTH_SHORT).show();
                    });
                })
                .addOnFailureListener(e -> {
                    runOnUiThread(() -> {
                        Log.e("Loans", "Error saving loan: " + e.getMessage());

                        // Reset button
                        btnAddLoan.setEnabled(true);
                        btnAddLoan.setText("Add Loan");

                        Toast.makeText(this, "Failed to add loan: " + e.getMessage(), Toast.LENGTH_LONG).show();
                    });
                });
    }

    private void showLoanOptionsDialog(Loan loan, int position) {
        String[] options = {
                "Add Payment",
                "View Payment History",
                "View Activity History",
                "Mark as Paid",
                "Edit Loan",
                "Delete Loan",
                "Cancel"
        };

        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle(loan.getName());
        builder.setItems(options, (dialog, which) -> {
            switch (which) {
                case 0: // Add Payment
                    showAddPaymentDialog(loan, position);
                    break;

                case 1: // View Payment History
                    showPaymentHistoryDialog(loan);
                    break;

                case 2: // View Activity History
                    showActivityHistoryDialog(loan.getId(), loan.getName());
                    break;

                case 3: // Mark as Paid
                    markLoanAsPaid(loan, position);
                    break;

                case 4: // Edit Loan
                    showEditLoanDialog(loan, position);
                    break;

                case 5: // Delete Loan
                    deleteLoan(loan, position);
                    break;

                case 6: // Cancel
                    dialog.dismiss();
                    break;
            }
        });
        builder.show();
    }

    private void showPaymentHistoryDialog(Loan loan) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Payment History - " + loan.getName());

        // Create a custom view with RecyclerView
        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_payment_history, null);
        builder.setView(dialogView);

        // Setup RecyclerView for payment history
        RecyclerView recyclerPayments = dialogView.findViewById(R.id.recycler_payments);
        TextView textNoPayments = dialogView.findViewById(R.id.text_no_payments);
        TextView textTotalPaid = dialogView.findViewById(R.id.text_total_paid);
        TextView textRemainingAmount = dialogView.findViewById(R.id.text_remaining_amount);

        // Calculate totals
        double totalPaid = loan.getPaidAmount();
        double remainingAmount = loan.getAmount() - totalPaid;

        // Update total info
        NumberFormat format = NumberFormat.getCurrencyInstance(new Locale("en", "IN"));
        format.setMaximumFractionDigits(0);

        textTotalPaid.setText("Total Paid: " + format.format(totalPaid));
        textRemainingAmount.setText("Remaining: " + format.format(remainingAmount));

        if (remainingAmount > 0) {
            textRemainingAmount.setTextColor(colorRed);
        } else {
            textRemainingAmount.setTextColor(colorGreen);
        }

        // Setup RecyclerView
        recyclerPayments.setLayoutManager(new LinearLayoutManager(this));
        PaymentAdapter paymentAdapter = new PaymentAdapter(new ArrayList<>());
        recyclerPayments.setAdapter(paymentAdapter);

        // Load payment history
        loadPaymentHistory(loan.getId(), paymentAdapter, textNoPayments, recyclerPayments);

        // Set dialog buttons
        builder.setPositiveButton("Close", null);

        AlertDialog dialog = builder.create();
        dialog.show();
    }

    private void loadPaymentHistory(String loanId, PaymentAdapter paymentAdapter,
                                    TextView textNoPayments, RecyclerView recyclerView) {
        db.collection("loanPayments")
                .whereEqualTo("loanId", loanId)
                .orderBy("date", com.google.firebase.firestore.Query.Direction.DESCENDING)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    List<Payment> paymentList = new ArrayList<>();

                    for (QueryDocumentSnapshot document : queryDocumentSnapshots) {
                        try {
                            String id = document.getId();
                            Double amount = document.getDouble("amount");
                            Long date = document.getLong("date");
                            String note = document.getString("note");
                            Long createdAt = document.getLong("createdAt");

                            if (amount != null && date != null) {
                                Payment payment = new Payment(
                                        id,
                                        amount,
                                        date,
                                        note != null ? note : "",
                                        createdAt != null ? createdAt : System.currentTimeMillis()
                                );
                                paymentList.add(payment);
                            }
                        } catch (Exception e) {
                            Log.e("Loans", "Error parsing payment: " + e.getMessage());
                        }
                    }

                    // Update adapter data
                    paymentAdapter.setPaymentList(paymentList);

                    // Show/hide no payments message
                    if (paymentList.isEmpty()) {
                        textNoPayments.setVisibility(View.VISIBLE);
                        recyclerView.setVisibility(View.GONE);
                    } else {
                        textNoPayments.setVisibility(View.GONE);
                        recyclerView.setVisibility(View.VISIBLE);
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e("Loans", "Error loading payment history: " + e.getMessage());
                    textNoPayments.setText("Error loading payments");
                    textNoPayments.setVisibility(View.VISIBLE);
                    recyclerView.setVisibility(View.GONE);
                });
    }

    private void showActivityHistoryDialog(String loanId, String loanName) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Activity History - " + loanName);

        // Create a custom view with RecyclerView
        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_activity_history, null);
        builder.setView(dialogView);

        // Setup RecyclerView for activity history
        RecyclerView recyclerActivities = dialogView.findViewById(R.id.recycler_activities);
        TextView textNoActivities = dialogView.findViewById(R.id.text_no_activities);

        // Setup RecyclerView
        recyclerActivities.setLayoutManager(new LinearLayoutManager(this));
        ActivityAdapter activityAdapter = new ActivityAdapter(new ArrayList<>());
        recyclerActivities.setAdapter(activityAdapter);

        // Load activity history
        loadActivityHistory(loanId, activityAdapter, textNoActivities, recyclerActivities);

        // Set dialog buttons
        builder.setPositiveButton("Close", null);

        AlertDialog dialog = builder.create();
        dialog.show();
    }

    private void loadActivityHistory(String loanId, ActivityAdapter activityAdapter,
                                     TextView textNoActivities, RecyclerView recyclerView) {
        db.collection("loan_activities")
                .whereEqualTo("loanId", loanId)
                .whereEqualTo("userId", userId)
                .orderBy("performedAt", com.google.firebase.firestore.Query.Direction.DESCENDING)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    List<LoanActivity> activityList = new ArrayList<>();

                    for (QueryDocumentSnapshot document : queryDocumentSnapshots) {
                        try {
                            String id = document.getId();
                            String action = document.getString("action");
                            String description = document.getString("description");
                            String performedBy = document.getString("performedBy");
                            Long performedAt = document.getLong("performedAt");

                            if (action != null && performedAt != null) {
                                LoanActivity activity = new LoanActivity(
                                        id,
                                        action,
                                        description != null ? description : "",
                                        performedBy != null ? performedBy : "System",
                                        performedAt
                                );
                                activityList.add(activity);
                            }
                        } catch (Exception e) {
                            Log.e("Loans", "Error parsing activity: " + e.getMessage());
                        }
                    }

                    // Update adapter data
                    activityAdapter.setActivityList(activityList);

                    // Show/hide no activities message
                    if (activityList.isEmpty()) {
                        textNoActivities.setVisibility(View.VISIBLE);
                        recyclerView.setVisibility(View.GONE);
                    } else {
                        textNoActivities.setVisibility(View.GONE);
                        recyclerView.setVisibility(View.VISIBLE);
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e("Loans", "Error loading activity history: " + e.getMessage());
                    textNoActivities.setText("No activities found");
                    textNoActivities.setVisibility(View.VISIBLE);
                    recyclerView.setVisibility(View.GONE);
                });
    }

    private void showAddPaymentDialog(Loan loan, int position) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Add Payment");

        // Inflate custom layout
        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_add_payment, null);
        builder.setView(dialogView);

        // Get views from dialog
        EditText editPaymentAmount = dialogView.findViewById(R.id.edit_payment_amount);
        EditText editPaymentDate = dialogView.findViewById(R.id.edit_payment_date);
        EditText editPaymentNote = dialogView.findViewById(R.id.edit_payment_note);

        // Calculate remaining amount
        double remainingAmount = loan.getAmount() - loan.getPaidAmount();

        // Update UI with loan info
        TextView textRemainingAmount = dialogView.findViewById(R.id.text_remaining_amount);
        NumberFormat format = NumberFormat.getCurrencyInstance(new Locale("en", "IN"));
        format.setMaximumFractionDigits(0);
        textRemainingAmount.setText(format.format(remainingAmount));

        // Set default date
        Calendar today = Calendar.getInstance();
        editPaymentDate.setText(dateFormat.format(today.getTime()));

        final Long[] selectedDate = {today.getTimeInMillis()};

        // Date picker
        editPaymentDate.setOnClickListener(v -> showDatePicker(selectedDate, editPaymentDate));

        // Set dialog buttons
        builder.setPositiveButton("Add Payment", null);
        builder.setNegativeButton("Cancel", null);

        AlertDialog dialog = builder.create();
        dialog.show();

        // Override positive button
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String amountStr = editPaymentAmount.getText().toString().trim();
                String note = editPaymentNote.getText().toString().trim();

                if (TextUtils.isEmpty(amountStr)) {
                    editPaymentAmount.setError("Please enter payment amount");
                    editPaymentAmount.requestFocus();
                    return;
                }

                try {
                    double paymentAmount = Double.parseDouble(amountStr);

                    if (paymentAmount <= 0) {
                        editPaymentAmount.setError("Amount must be greater than 0");
                        editPaymentAmount.requestFocus();
                        return;
                    }

                    if (paymentAmount > remainingAmount) {
                        editPaymentAmount.setError("Payment cannot exceed remaining amount");
                        editPaymentAmount.requestFocus();
                        return;
                    }

                    // Update loan payment
                    addPaymentToLoan(loan, position, paymentAmount, note, selectedDate[0]);
                    dialog.dismiss();

                } catch (NumberFormatException e) {
                    editPaymentAmount.setError("Please enter a valid amount");
                    editPaymentAmount.requestFocus();
                }
            }
        });
    }

    private void addPaymentToLoan(Loan loan, int position, double paymentAmount, String note, long paymentDate) {
        // Calculate new paid amount
        double newPaidAmount = loan.getPaidAmount() + paymentAmount;
        String newStatus = newPaidAmount >= loan.getAmount() ? "paid" : "active";

        // Create payment record
        Map<String, Object> paymentData = new HashMap<>();
        paymentData.put("loanId", loan.getId());
        paymentData.put("amount", paymentAmount);
        paymentData.put("date", paymentDate);
        paymentData.put("note", note);
        paymentData.put("createdAt", System.currentTimeMillis());
        paymentData.put("userId", userId);

        // Update loan in Firestore
        Map<String, Object> updates = new HashMap<>();
        updates.put("paidAmount", newPaidAmount);
        updates.put("status", newStatus);
        updates.put("updatedAt", System.currentTimeMillis());

        // Save payment and update loan
        db.collection("loanPayments")
                .add(paymentData)
                .addOnSuccessListener(documentReference -> {
                    Log.d("Loans", "Payment saved with ID: " + documentReference.getId());

                    // LOG ACTIVITY: Payment Added
                    logLoanActivity(loan.getId(), loan.getName(), "PAYMENT_ADDED",
                            "Payment of " + formatCurrency(paymentAmount) +
                                    " added to loan: " + loan.getName() +
                                    (TextUtils.isEmpty(note) ? "" : ", Note: " + note));

                    db.collection("loans")
                            .document(loan.getId())
                            .update(updates)
                            .addOnSuccessListener(aVoid -> {
                                Log.d("Loans", "Loan updated successfully");

                                Toast.makeText(this, "Payment added successfully!", Toast.LENGTH_SHORT).show();
                            })
                            .addOnFailureListener(e -> {
                                Log.e("Loans", "Failed to update loan: " + e.getMessage());
                                Toast.makeText(this, "Failed to update loan", Toast.LENGTH_SHORT).show();
                            });
                })
                .addOnFailureListener(e -> {
                    Log.e("Loans", "Failed to save payment: " + e.getMessage());
                    Toast.makeText(this, "Failed to save payment", Toast.LENGTH_SHORT).show();
                });
    }

    private void markLoanAsPaid(Loan loan, int position) {
        if (loan.getStatus().equals("paid")) {
            Toast.makeText(this, "Loan is already paid", Toast.LENGTH_SHORT).show();
            return;
        }

        new AlertDialog.Builder(this)
                .setTitle("Mark as Paid")
                .setMessage("Mark this loan as fully paid?\n\n" +
                        "Loan: " + loan.getName() + "\n" +
                        "Amount: " + formatCurrency(loan.getAmount()) + "\n" +
                        "Paid: " + formatCurrency(loan.getPaidAmount()))
                .setPositiveButton("Mark as Paid", (dialog, which) -> {
                    // Immediate UI update (optimistic update)
                    loan.setStatus("paid");
                    loan.setPaidAmount(loan.getAmount());
                    loanAdapter.notifyItemChanged(position);
                    updateStats();

                    // Calculate remaining amount
                    double remainingAmount = loan.getAmount() - loan.getPaidAmount();

                    if (remainingAmount > 0) {
                        // Create a final payment for remaining amount
                        Map<String, Object> paymentData = new HashMap<>();
                        paymentData.put("loanId", loan.getId());
                        paymentData.put("amount", remainingAmount);
                        paymentData.put("date", System.currentTimeMillis());
                        paymentData.put("note", "Final payment (Marked as paid)");
                        paymentData.put("createdAt", System.currentTimeMillis());
                        paymentData.put("userId", userId);

                        // Save final payment FIRST
                        db.collection("loanPayments")
                                .add(paymentData)
                                .addOnSuccessListener(documentReference -> {
                                    Log.d("Loans", "Final payment saved with ID: " + documentReference.getId());

                                    // LOG ACTIVITY: Loan Marked as Paid
                                    logLoanActivity(loan.getId(), loan.getName(), "LOAN_MARKED_PAID",
                                            "Loan marked as paid with final payment of " +
                                                    formatCurrency(remainingAmount));

                                    // Now update loan in Firestore
                                    Map<String, Object> updates = new HashMap<>();
                                    updates.put("paidAmount", loan.getAmount());
                                    updates.put("status", "paid");
                                    updates.put("updatedAt", System.currentTimeMillis());

                                    db.collection("loans")
                                            .document(loan.getId())
                                            .update(updates)
                                            .addOnSuccessListener(aVoid -> {
                                                Log.d("Loans", "Loan marked as paid");

                                                Toast.makeText(this, "Loan marked as paid with final payment", Toast.LENGTH_SHORT).show();
                                            })
                                            .addOnFailureListener(e -> {
                                                Log.e("Loans", "Failed to update loan: " + e.getMessage());
                                                // Revert UI on failure
                                                loan.setStatus("active");
                                                loan.setPaidAmount(loan.getPaidAmount() - remainingAmount);
                                                loanAdapter.notifyItemChanged(position);
                                                updateStats();
                                                Toast.makeText(this, "Failed to update loan", Toast.LENGTH_SHORT).show();
                                            });
                                })
                                .addOnFailureListener(e -> {
                                    Log.e("Loans", "Failed to create final payment: " + e.getMessage());
                                    // Revert UI on failure
                                    loan.setStatus("active");
                                    loanAdapter.notifyItemChanged(position);
                                    updateStats();
                                    Toast.makeText(this, "Failed to create final payment", Toast.LENGTH_SHORT).show();
                                });
                    } else {
                        // Already fully paid, just update status
                        Map<String, Object> updates = new HashMap<>();
                        updates.put("status", "paid");
                        updates.put("updatedAt", System.currentTimeMillis());

                        // LOG ACTIVITY: Loan Status Changed
                        logLoanActivity(loan.getId(), loan.getName(), "STATUS_CHANGED",
                                "Loan status changed from " + loan.getStatus() + " to paid");

                        db.collection("loans")
                                .document(loan.getId())
                                .update(updates)
                                .addOnSuccessListener(aVoid -> {
                                    Toast.makeText(this, "Loan marked as paid", Toast.LENGTH_SHORT).show();
                                })
                                .addOnFailureListener(e -> {
                                    // Revert UI on failure
                                    loan.setStatus("active");
                                    loanAdapter.notifyItemChanged(position);
                                    updateStats();
                                    Toast.makeText(this, "Failed to update loan", Toast.LENGTH_SHORT).show();
                                });
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void showEditLoanDialog(Loan loan, int position) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Edit Loan");

        // Inflate custom layout
        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_add_loan, null);
        builder.setView(dialogView);

        // Get views from dialog
        EditText editLoanName = dialogView.findViewById(R.id.edit_loan_name);
        EditText editPerson = dialogView.findViewById(R.id.edit_person);
        EditText editAmount = dialogView.findViewById(R.id.edit_amount);
        EditText editDescription = dialogView.findViewById(R.id.edit_description);
        EditText editDate = dialogView.findViewById(R.id.edit_date);
        EditText editDueDate = dialogView.findViewById(R.id.edit_due_date);
        RadioGroup radioLoanType = dialogView.findViewById(R.id.radio_loan_type);
        MaterialRadioButton radioBorrowed = dialogView.findViewById(R.id.radio_borrowed);
        MaterialRadioButton radioLent = dialogView.findViewById(R.id.radio_lent);

        // Set existing values
        editLoanName.setText(loan.getName());
        editPerson.setText(loan.getPerson());
        editAmount.setText(String.valueOf(loan.getAmount()));
        editDescription.setText(loan.getDescription());
        editDate.setText(dateFormat.format(new Date(loan.getDate())));

        if (loan.getDueDate() > 0) {
            editDueDate.setText(dateFormat.format(new Date(loan.getDueDate())));
        }

        if (loan.getType().equals("borrowed")) {
            radioBorrowed.setChecked(true);
        } else {
            radioLent.setChecked(true);
        }

        final Long[] selectedDate = {loan.getDate()};
        final Long[] selectedDueDate = {loan.getDueDate()};

        // Date picker listeners
        editDate.setOnClickListener(v -> showDatePicker(selectedDate, editDate));
        editDueDate.setOnClickListener(v -> showDatePicker(selectedDueDate, editDueDate));

        // Set dialog buttons
        builder.setPositiveButton("Update Loan", null);
        builder.setNegativeButton("Cancel", null);

        AlertDialog dialog = builder.create();
        dialog.show();

        // Override positive button
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String loanName = editLoanName.getText().toString().trim();
                String person = editPerson.getText().toString().trim();
                String amountStr = editAmount.getText().toString().trim();
                String description = editDescription.getText().toString().trim();
                String loanType = radioBorrowed.isChecked() ? "borrowed" : "lent";

                // Validate inputs
                if (TextUtils.isEmpty(loanName)) {
                    editLoanName.setError("Please enter loan name");
                    editLoanName.requestFocus();
                    return;
                }

                if (TextUtils.isEmpty(person)) {
                    editPerson.setError("Please enter person name");
                    editPerson.requestFocus();
                    return;
                }

                if (TextUtils.isEmpty(amountStr)) {
                    editAmount.setError("Please enter amount");
                    editAmount.requestFocus();
                    return;
                }

                try {
                    double amount = Double.parseDouble(amountStr);

                    if (amount <= 0) {
                        editAmount.setError("Amount must be greater than 0");
                        editAmount.requestFocus();
                        return;
                    }

                    if (amount < loan.getPaidAmount()) {
                        editAmount.setError("Amount cannot be less than paid amount (" +
                                formatCurrency(loan.getPaidAmount()) + ")");
                        editAmount.requestFocus();
                        return;
                    }

                    // Validate due date
                    if (selectedDueDate[0] <= selectedDate[0]) {
                        Toast.makeText(LoansActivity.this,
                                "Due date must be after loan date", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    // Update loan in Firestore
                    updateLoan(loan, position, loanName, person, amount, description,
                            loanType, selectedDate[0], selectedDueDate[0]);
                    dialog.dismiss();

                } catch (NumberFormatException e) {
                    editAmount.setError("Please enter a valid amount");
                    editAmount.requestFocus();
                }
            }
        });
    }

    private void updateLoan(Loan loan, int position, String name, String person, double amount,
                            String description, String type, long date, long dueDate) {
        // Store old values for revert
        String oldName = loan.getName();
        String oldPerson = loan.getPerson();
        double oldAmount = loan.getAmount();
        String oldDescription = loan.getDescription();
        String oldType = loan.getType();
        long oldDate = loan.getDate();
        long oldDueDate = loan.getDueDate();
        String oldStatus = loan.getStatus();

        // Immediate UI update (optimistic update)
        loan.setName(name);
        loan.setPerson(person);
        loan.setAmount(amount);
        loan.setDescription(description);
        loan.setType(type);
        loan.setDate(date);
        loan.setDueDate(dueDate);

        // Update status if paid amount changed
        if (amount <= loan.getPaidAmount()) {
            loan.setStatus("paid");
        } else if (oldStatus.equals("paid")) {
            loan.setStatus("active");
        }

        loanAdapter.notifyItemChanged(position);
        updateStats();

        // Track changes for activity log
        StringBuilder changes = new StringBuilder();

        if (!oldName.equals(name)) {
            changes.append("Name: ").append(oldName).append(" → ").append(name).append(", ");
        }
        if (!oldPerson.equals(person)) {
            changes.append("Person: ").append(oldPerson).append(" → ").append(person).append(", ");
        }
        if (oldAmount != amount) {
            changes.append("Amount: ").append(formatCurrency(oldAmount))
                    .append(" → ").append(formatCurrency(amount)).append(", ");
        }
        if (!oldDescription.equals(description)) {
            changes.append("Description updated, ");
        }
        if (!oldType.equals(type)) {
            changes.append("Type: ").append(oldType).append(" → ").append(type).append(", ");
        }
        if (oldDate != date) {
            changes.append("Date updated, ");
        }
        if (oldDueDate != dueDate) {
            changes.append("Due date updated, ");
        }

        // Remove trailing comma and space
        if (changes.length() > 0) {
            changes.setLength(changes.length() - 2);
        }

        // Create update data
        Map<String, Object> updates = new HashMap<>();
        updates.put("name", name);
        updates.put("person", person);
        updates.put("amount", amount);
        updates.put("description", description);
        updates.put("type", type);
        updates.put("date", date);
        updates.put("dueDate", dueDate);
        updates.put("updatedAt", System.currentTimeMillis());

        // Update status if paid amount changed
        if (amount <= loan.getPaidAmount()) {
            updates.put("status", "paid");
        } else if (oldStatus.equals("paid")) {
            updates.put("status", "active");
        }

        db.collection("loans")
                .document(loan.getId())
                .update(updates)
                .addOnSuccessListener(aVoid -> {
                    // LOG ACTIVITY: Loan Updated
                    if (changes.length() > 0) {
                        logLoanActivity(loan.getId(), loan.getName(), "LOAN_UPDATED",
                                "Loan updated: " + changes.toString());
                    }

                    Toast.makeText(this, "Loan updated successfully!", Toast.LENGTH_SHORT).show();
                })
                .addOnFailureListener(e -> {
                    // Revert UI on failure
                    loan.setName(oldName);
                    loan.setPerson(oldPerson);
                    loan.setAmount(oldAmount);
                    loan.setDescription(oldDescription);
                    loan.setType(oldType);
                    loan.setDate(oldDate);
                    loan.setDueDate(oldDueDate);
                    loan.setStatus(oldStatus);
                    loanAdapter.notifyItemChanged(position);
                    updateStats();
                    Toast.makeText(this, "Failed to update loan: " + e.getMessage(), Toast.LENGTH_LONG).show();
                });
    }

    private void deleteLoan(Loan loan, int position) {
        new AlertDialog.Builder(this)
                .setTitle("Delete Loan")
                .setMessage("Are you sure you want to delete this loan?\n\n" +
                        "Loan: " + loan.getName() + "\n" +
                        "Person: " + loan.getPerson() + "\n" +
                        "Amount: " + formatCurrency(loan.getAmount()) + "\n\n" +
                        "This will also delete all payment history for this loan.")
                .setPositiveButton("Delete", (dialog, which) -> {
                    // Store for undo
                    lastDeletePosition = position;
                    lastDeletedLoan = loan;

                    // Immediate UI update (optimistic update)
                    loanList.remove(position);
                    loanAdapter.notifyItemRemoved(position);
                    updateStats();
                    updateEmptyState();

                    // Show undo snackbar
                    Snackbar snackbar = Snackbar.make(findViewById(android.R.id.content),
                            "Loan deleted", Snackbar.LENGTH_LONG);
                    snackbar.setAction("UNDO", v -> undoDelete());
                    snackbar.show();

                    // LOG ACTIVITY BEFORE DELETION
                    logLoanActivity(loan.getId(), loan.getName(), "LOAN_DELETED",
                            "Loan deleted: " + loan.getName() +
                                    ", Amount: " + formatCurrency(loan.getAmount()) +
                                    ", Person: " + loan.getPerson());

                    // Delete from Firestore
                    db.collection("loans")
                            .document(loan.getId())
                            .delete()
                            .addOnSuccessListener(aVoid -> {
                                // Also delete associated payments
                                deleteLoanPayments(loan.getId());
                            })
                            .addOnFailureListener(e -> {
                                Log.e("Loans", "Failed to delete loan: " + e.getMessage());
                                // If Firebase delete fails, remove undo option
                                lastDeletePosition = -1;
                                lastDeletedLoan = null;
                            });
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void undoDelete() {
        if (lastDeletePosition != -1 && lastDeletedLoan != null) {
            // Add back to list
            loanList.add(lastDeletePosition, lastDeletedLoan);
            loanAdapter.notifyItemInserted(lastDeletePosition);
            updateStats();
            updateEmptyState();

            // Add back to Firestore
            Map<String, Object> loanData = new HashMap<>();
            loanData.put("name", lastDeletedLoan.getName());
            loanData.put("person", lastDeletedLoan.getPerson());
            loanData.put("amount", lastDeletedLoan.getAmount());
            loanData.put("paidAmount", lastDeletedLoan.getPaidAmount());
            loanData.put("type", lastDeletedLoan.getType());
            loanData.put("status", lastDeletedLoan.getStatus());
            loanData.put("date", lastDeletedLoan.getDate());
            loanData.put("dueDate", lastDeletedLoan.getDueDate());
            loanData.put("description", lastDeletedLoan.getDescription());
            loanData.put("createdAt", lastDeletedLoan.getCreatedAt());
            loanData.put("userId", userId);
            loanData.put("updatedAt", System.currentTimeMillis());

            db.collection("loans")
                    .add(loanData)
                    .addOnSuccessListener(documentReference -> {
                        Log.d("Loans", "Loan restored: " + documentReference.getId());

                        // LOG ACTIVITY: Loan Restored
                        logLoanActivity(documentReference.getId(), lastDeletedLoan.getName(), "LOAN_RESTORED",
                                "Loan restored after undo: " + lastDeletedLoan.getName());
                    })
                    .addOnFailureListener(e -> {
                        Log.e("Loans", "Failed to restore loan: " + e.getMessage());
                    });

            // Reset undo tracking
            lastDeletePosition = -1;
            lastDeletedLoan = null;
        }
    }

    private void deleteLoanPayments(String loanId) {
        db.collection("loanPayments")
                .whereEqualTo("loanId", loanId)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    for (QueryDocumentSnapshot document : queryDocumentSnapshots) {
                        document.getReference().delete();
                    }
                });
    }

    private void logLoanActivity(String loanId, String loanName, String action, String description) {
        try {
            Map<String, Object> activityData = new HashMap<>();
            activityData.put("loanId", loanId);
            activityData.put("loanName", loanName);
            activityData.put("action", action);
            activityData.put("description", description);
            activityData.put("performedBy", userId);
            activityData.put("performedAt", System.currentTimeMillis());
            activityData.put("userId", userId);

            db.collection("loan_activities")
                    .add(activityData)
                    .addOnSuccessListener(documentReference -> {
                        Log.d("LoanActivity", "Activity logged: " + action + " for loan: " + loanName);
                    })
                    .addOnFailureListener(e -> {
                        Log.e("LoanActivity", "Failed to log activity: " + e.getMessage());
                    });
        } catch (Exception e) {
            Log.e("LoanActivity", "Error logging activity: " + e.getMessage());
        }
    }

    public String formatCurrency(double amount) {
        NumberFormat format = NumberFormat.getCurrencyInstance(new Locale("en", "IN"));
        format.setMaximumFractionDigits(0);
        return format.format(amount);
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
        // Not needed - real-time listener handles everything
    }

    // Model classes
    public static class Loan {
        private String id;
        private String name;
        private String person;
        private double amount;
        private double paidAmount;
        private String type;
        private String status;
        private long date;
        private long dueDate;
        private long createdAt;
        private String description;

        public Loan(String id, String name, String person, double amount, double paidAmount,
                    String type, String status, long date, long dueDate, long createdAt, String description) {
            this.id = id;
            this.name = name;
            this.person = person;
            this.amount = amount;
            this.paidAmount = paidAmount;
            this.type = type;
            this.status = status;
            this.date = date;
            this.dueDate = dueDate;
            this.createdAt = createdAt;
            this.description = description;
        }

        public String getId() { return id; }
        public String getName() { return name; }
        public String getPerson() { return person; }
        public double getAmount() { return amount; }
        public double getPaidAmount() { return paidAmount; }
        public String getType() { return type; }
        public String getStatus() { return status; }
        public long getDate() { return date; }
        public long getDueDate() { return dueDate; }
        public long getCreatedAt() { return createdAt; }
        public String getDescription() { return description; }

        public void setName(String name) { this.name = name; }
        public void setPerson(String person) { this.person = person; }
        public void setAmount(double amount) { this.amount = amount; }
        public void setPaidAmount(double paidAmount) { this.paidAmount = paidAmount; }
        public void setType(String type) { this.type = type; }
        public void setStatus(String status) { this.status = status; }
        public void setDate(long date) { this.date = date; }
        public void setDueDate(long dueDate) { this.dueDate = dueDate; }
        public void setDescription(String description) { this.description = description; }
    }

    public static class Payment {
        private String id;
        private double amount;
        private long date;
        private String note;
        private long createdAt;

        public Payment(String id, double amount, long date, String note, long createdAt) {
            this.id = id;
            this.amount = amount;
            this.date = date;
            this.note = note;
            this.createdAt = createdAt;
        }

        public String getId() { return id; }
        public double getAmount() { return amount; }
        public long getDate() { return date; }
        public String getNote() { return note; }
        public long getCreatedAt() { return createdAt; }
    }

    public static class LoanActivity {
        private String id;
        private String action;
        private String description;
        private String performedBy;
        private long performedAt;

        public LoanActivity(String id, String action, String description, String performedBy, long performedAt) {
            this.id = id;
            this.action = action;
            this.description = description;
            this.performedBy = performedBy;
            this.performedAt = performedAt;
        }

        public String getId() { return id; }
        public String getAction() { return action; }
        public String getDescription() { return description; }
        public String getPerformedBy() { return performedBy; }
        public long getPerformedAt() { return performedAt; }
    }

    // Loan Adapter class
    private class LoanAdapter extends RecyclerView.Adapter<LoanAdapter.ViewHolder> {
        private List<Loan> loanList;

        public LoanAdapter(List<Loan> loanList) {
            this.loanList = loanList;
        }

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_loan, parent, false);
            return new ViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            try {
                Loan loan = loanList.get(position);

                // Store position in tag
                holder.itemView.setTag(position);

                // Set icon based on loan type
                int iconRes = loan.getType().equals("borrowed") ?
                        R.drawable.ic_borrow : R.drawable.ic_lend;
                holder.imageLoanType.setImageResource(iconRes);

                // Set texts
                holder.textLoanName.setText(loan.getName());
                holder.textPerson.setText(loan.getPerson());

                // Set description
                if (!TextUtils.isEmpty(loan.getDescription())) {
                    holder.textDescription.setText(loan.getDescription());
                    holder.textDescription.setVisibility(View.VISIBLE);
                } else {
                    holder.textDescription.setVisibility(View.GONE);
                }

                // Format dates
                holder.textDate.setText(dateFormat.format(new Date(loan.getDate())));

                if (loan.getDueDate() > 0) {
                    holder.textDueDate.setText("Due: " + dateFormat.format(new Date(loan.getDueDate())));
                    holder.textDueDate.setVisibility(View.VISIBLE);
                } else {
                    holder.textDueDate.setVisibility(View.GONE);
                }

                // Format amounts
                NumberFormat format = NumberFormat.getCurrencyInstance(new Locale("en", "IN"));
                format.setMaximumFractionDigits(0);

                holder.textAmount.setText(format.format(loan.getAmount()));
                holder.textPaidAmount.setText("Paid: " + format.format(loan.getPaidAmount()));

                double remainingAmount = loan.getAmount() - loan.getPaidAmount();
                holder.textRemainingAmount.setText("Remaining: " + format.format(remainingAmount));

                // Set status
                holder.textStatus.setText(loan.getStatus().toUpperCase());

                // Set status color
                if (loan.getStatus().equals("paid")) {
                    holder.textStatus.setTextColor(colorGreen);
                } else if (loan.getStatus().equals("overdue")) {
                    holder.textStatus.setTextColor(colorRed);
                } else {
                    holder.textStatus.setTextColor(colorOrange);
                }

                // Set loan type color
                if (loan.getType().equals("borrowed")) {
                    holder.textAmount.setTextColor(colorRed);
                    holder.textLoanType.setText("Borrowed");
                } else {
                    holder.textAmount.setTextColor(colorGreen);
                    holder.textLoanType.setText("Lent");
                }

                // Calculate progress
                double progress = loan.getAmount() > 0 ? (loan.getPaidAmount() / loan.getAmount()) * 100 : 0;
                holder.textProgress.setText(String.format("%.0f%%", progress));

                // Set click listener
                holder.itemView.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        int pos = (int) v.getTag();
                        if (pos != RecyclerView.NO_POSITION && pos < loanList.size()) {
                            showLoanOptionsDialog(loanList.get(pos), pos);
                        }
                    }
                });
            } catch (Exception e) {
                Log.e("LoanAdapter", "Error in onBindViewHolder: " + e.getMessage(), e);
            }
        }

        @Override
        public int getItemCount() {
            return loanList.size();
        }

        class ViewHolder extends RecyclerView.ViewHolder {
            ImageView imageLoanType;
            TextView textLoanName, textPerson, textDescription, textDate, textDueDate;
            TextView textAmount, textPaidAmount, textRemainingAmount, textStatus, textLoanType, textProgress;

            ViewHolder(@NonNull View itemView) {
                super(itemView);
                try {
                    imageLoanType = itemView.findViewById(R.id.image_loan_type);
                    textLoanName = itemView.findViewById(R.id.text_loan_name);
                    textPerson = itemView.findViewById(R.id.text_person);
                    textDescription = itemView.findViewById(R.id.text_description);
                    textDate = itemView.findViewById(R.id.text_date);
                    textDueDate = itemView.findViewById(R.id.text_due_date);
                    textAmount = itemView.findViewById(R.id.text_amount);
                    textPaidAmount = itemView.findViewById(R.id.text_paid_amount);
                    textRemainingAmount = itemView.findViewById(R.id.text_remaining_amount);
                    textStatus = itemView.findViewById(R.id.text_status);
                    textLoanType = itemView.findViewById(R.id.text_loan_type);
                    textProgress = itemView.findViewById(R.id.text_progress);
                } catch (Exception e) {
                    Log.e("LoanAdapter", "Error finding views: " + e.getMessage(), e);
                }
            }
        }
    }

    // Payment Adapter class for payment history
    private class PaymentAdapter extends RecyclerView.Adapter<PaymentAdapter.PaymentViewHolder> {
        private List<Payment> paymentList;

        public PaymentAdapter(List<Payment> paymentList) {
            this.paymentList = paymentList;
        }

        public void setPaymentList(List<Payment> paymentList) {
            this.paymentList = paymentList;
            notifyDataSetChanged();
        }

        @NonNull
        @Override
        public PaymentViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_payment, parent, false);
            return new PaymentViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull PaymentViewHolder holder, int position) {
            Payment payment = paymentList.get(position);

            // Format amount
            NumberFormat format = NumberFormat.getCurrencyInstance(new Locale("en", "IN"));
            format.setMaximumFractionDigits(0);
            holder.textAmount.setText(format.format(payment.getAmount()));

            // Format date
            holder.textDate.setText(dateFormat.format(new Date(payment.getDate())));

            // Set note
            if (!TextUtils.isEmpty(payment.getNote())) {
                holder.textNote.setText(payment.getNote());
                holder.textNote.setVisibility(View.VISIBLE);
            } else {
                holder.textNote.setVisibility(View.GONE);
            }
        }

        @Override
        public int getItemCount() {
            return paymentList == null ? 0 : paymentList.size();
        }

        class PaymentViewHolder extends RecyclerView.ViewHolder {
            TextView textAmount, textDate, textNote;

            PaymentViewHolder(@NonNull View itemView) {
                super(itemView);
                textAmount = itemView.findViewById(R.id.text_amount);
                textDate = itemView.findViewById(R.id.text_date);
                textNote = itemView.findViewById(R.id.text_note);
            }
        }
    }

    // Activity Adapter class for activity history
    private class ActivityAdapter extends RecyclerView.Adapter<ActivityAdapter.ActivityViewHolder> {
        private List<LoanActivity> activityList;

        public ActivityAdapter(List<LoanActivity> activityList) {
            this.activityList = activityList;
        }

        public void setActivityList(List<LoanActivity> activityList) {
            this.activityList = activityList;
            notifyDataSetChanged();
        }

        @NonNull
        @Override
        public ActivityViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_activity, parent, false);
            return new ActivityViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull ActivityViewHolder holder, int position) {
            LoanActivity activity = activityList.get(position);

            // Format date
            holder.textDate.setText(dateTimeFormat.format(new Date(activity.getPerformedAt())));

            // Set action
            holder.textAction.setText(activity.getAction());

            // Set description
            if (!TextUtils.isEmpty(activity.getDescription())) {
                holder.textDescription.setText(activity.getDescription());
                holder.textDescription.setVisibility(View.VISIBLE);
            } else {
                holder.textDescription.setVisibility(View.GONE);
            }

            // Set performed by
            holder.textPerformedBy.setText("By: " + activity.getPerformedBy());

            // Set icon based on action
            int iconRes = R.drawable.ic_info;
            int color = colorPrimary;

            switch (activity.getAction()) {
                case "LOAN_CREATED":
                    iconRes = R.drawable.ic_add;
                    color = colorGreen;
                    break;
                case "PAYMENT_ADDED":
                    iconRes = R.drawable.ic_payment;
                    color = colorGreen;
                    break;
                case "LOAN_UPDATED":
                    iconRes = R.drawable.ic_edit;
                    color = colorOrange;
                    break;
                case "LOAN_MARKED_PAID":
                case "STATUS_CHANGED":
                    iconRes = R.drawable.ic_check;
                    color = colorGreen;
                    break;
                case "LOAN_DELETED":
                    iconRes = R.drawable.ic_delete;
                    color = colorRed;
                    break;
                case "LOAN_RESTORED":
                    iconRes = R.drawable.ic_undo;
                    color = colorGreen;
                    break;
            }

            holder.imageAction.setImageResource(iconRes);
            holder.imageAction.setColorFilter(color, android.graphics.PorterDuff.Mode.SRC_IN);
        }

        @Override
        public int getItemCount() {
            return activityList == null ? 0 : activityList.size();
        }

        class ActivityViewHolder extends RecyclerView.ViewHolder {
            ImageView imageAction;
            TextView textAction, textDescription, textDate, textPerformedBy;

            ActivityViewHolder(@NonNull View itemView) {
                super(itemView);
                imageAction = itemView.findViewById(R.id.image_action);
                textAction = itemView.findViewById(R.id.text_action);
                textDescription = itemView.findViewById(R.id.text_description);
                textDate = itemView.findViewById(R.id.text_date);
                textPerformedBy = itemView.findViewById(R.id.text_performed_by);
            }
        }
    }
}
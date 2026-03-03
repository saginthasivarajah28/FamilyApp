package com.example.family_wallet;

import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.cardview.widget.CardView;

import com.github.mikephil.charting.charts.PieChart;
import com.github.mikephil.charting.data.PieData;
import com.github.mikephil.charting.data.PieDataSet;
import com.github.mikephil.charting.data.PieEntry;
import com.github.mikephil.charting.utils.ColorTemplate;
import com.google.android.material.button.MaterialButton;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class SuggestionsActivity extends BaseActivity {

    // UI Components
    private TextView textCurrentBalance, textNextMonthEstimate, textSavingsSuggestion;
    private TextView textExpenseAnalysis, textFixedPaymentsWarning, textBudgetRecommendation;
    private PieChart pieChartExpenses;
    private LinearLayout layoutSuggestions, layoutLoading, layoutNoData;
    private ProgressBar progressBar;
    private CardView cardSavings, cardExpenses, cardFixedPayments, cardBudget;
    private TextView textTotalIncome, textTotalExpenses, textFixedPaymentsTotal;
    private MaterialButton btnRefresh, btnGoToDashboard;
    private ImageView btnBack;

    // Data
    private double currentMonthIncome = 0;
    private double currentMonthExpenses = 0;
    private double nextMonthFixedPayments = 0;
    private Map<String, Double> expenseCategories = new HashMap<>();

    // Firebase
    private FirebaseFirestore db;
    private FirebaseAuth auth;
    private String userId;

    // Date
    private Calendar calendar = Calendar.getInstance();
    private SimpleDateFormat monthFormat = new SimpleDateFormat("MMM yyyy", Locale.getDefault());
    private SimpleDateFormat dateFormat = new SimpleDateFormat("dd MMM yyyy", Locale.getDefault());

    // Constants
    private static final double SAVINGS_PERCENTAGE = 0.20; // 20% savings

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_suggestions);

        // Initialize Firebase
        initializeFirebase();

        // Initialize UI
        initializeViews();
        setupClickListeners();

        // Load data
        loadFinancialData();
    }

    private void initializeFirebase() {
        try {
            db = FirebaseFirestore.getInstance();
            auth = FirebaseAuth.getInstance();
            FirebaseUser currentUser = auth.getCurrentUser();

            if (currentUser != null) {
                userId = currentUser.getUid();
                Log.d("Suggestions", "User ID: " + userId);
            } else {
                Toast.makeText(this, "Please login first", Toast.LENGTH_LONG).show();
                finish();
            }
        } catch (Exception e) {
            Log.e("Suggestions", "Initialization error: " + e.getMessage());
        }
    }

    private void initializeViews() {
        // Toolbar
        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);

        // Back button
        btnBack = findViewById(R.id.btn_back);

        // Remove default action bar
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayShowTitleEnabled(false);
        }

        // Summary Cards
        textCurrentBalance = findViewById(R.id.text_current_balance);
        textNextMonthEstimate = findViewById(R.id.text_next_month_estimate);
        textSavingsSuggestion = findViewById(R.id.text_savings_suggestion);
        textTotalIncome = findViewById(R.id.text_total_income);
        textTotalExpenses = findViewById(R.id.text_total_expenses);
        textFixedPaymentsTotal = findViewById(R.id.text_fixed_payments_total);

        // Pie Chart
        pieChartExpenses = findViewById(R.id.pie_chart_expenses);

        // Suggestion Sections
        textExpenseAnalysis = findViewById(R.id.text_expense_analysis);
        textFixedPaymentsWarning = findViewById(R.id.text_fixed_payments_warning);
        textBudgetRecommendation = findViewById(R.id.text_budget_recommendation);

        // Layouts
        layoutSuggestions = findViewById(R.id.layout_suggestions);
        layoutLoading = findViewById(R.id.layout_loading);
        layoutNoData = findViewById(R.id.layout_no_data);
        progressBar = findViewById(R.id.progress_bar);

        // Cards
        cardSavings = findViewById(R.id.card_savings);
        cardExpenses = findViewById(R.id.card_expenses);
        cardFixedPayments = findViewById(R.id.card_fixed_payments);
        cardBudget = findViewById(R.id.card_budget);

        // Buttons
        btnRefresh = findViewById(R.id.btn_refresh);
        btnGoToDashboard = findViewById(R.id.btn_go_to_dashboard);
    }

    private void setupClickListeners() {
        // Back button
        btnBack.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                onBackPressed();
            }
        });

        // Refresh button
        btnRefresh.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                loadFinancialData();
            }
        });

        // Go to Dashboard button
        btnGoToDashboard.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
                overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
            }
        });
    }

    private void loadFinancialData() {
        if (userId == null) {
            showNoData();
            return;
        }

        showLoading();

        // Clear previous data
        currentMonthIncome = 0;
        currentMonthExpenses = 0;
        nextMonthFixedPayments = 0;
        expenseCategories.clear();

        Log.d("Suggestions", "Loading financial data for user: " + userId);

        // Get current month's date range
        Calendar startOfMonth = Calendar.getInstance();
        startOfMonth.set(Calendar.DAY_OF_MONTH, 1);
        startOfMonth.set(Calendar.HOUR_OF_DAY, 0);
        startOfMonth.set(Calendar.MINUTE, 0);
        startOfMonth.set(Calendar.SECOND, 0);

        Calendar endOfMonth = Calendar.getInstance();
        endOfMonth.set(Calendar.DAY_OF_MONTH, endOfMonth.getActualMaximum(Calendar.DAY_OF_MONTH));
        endOfMonth.set(Calendar.HOUR_OF_DAY, 23);
        endOfMonth.set(Calendar.MINUTE, 59);
        endOfMonth.set(Calendar.SECOND, 59);

        Log.d("Suggestions", "Loading data from: " + dateFormat.format(startOfMonth.getTime()) +
                " to " + dateFormat.format(endOfMonth.getTime()));

        // Load ALL data in sequence
        loadAllIncomes(userId, startOfMonth, endOfMonth);
    }

    private void loadAllIncomes(String userId, Calendar startOfMonth, Calendar endOfMonth) {
        Log.d("Suggestions", "Step 1: Loading incomes...");

        // First try users/{userId}/incomes collection (your MainActivity uses this)
        db.collection("users")
                .document(userId)
                .collection("incomes")
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    double userIncomes = 0;
                    Log.d("Suggestions", "Found " + queryDocumentSnapshots.size() + " incomes in user collection");

                    for (QueryDocumentSnapshot document : queryDocumentSnapshots) {
                        try {
                            Double amount = document.getDouble("amount");
                            Long timestamp = document.getLong("timestamp");

                            if (amount != null) {
                                // Check if it's in current month
                                if (timestamp != null) {
                                    Calendar incomeDate = Calendar.getInstance();
                                    incomeDate.setTimeInMillis(timestamp);

                                    if (isDateInRange(incomeDate, startOfMonth, endOfMonth)) {
                                        userIncomes += amount;
                                        Log.d("Suggestions", "Added user income: " + amount + " at " +
                                                dateFormat.format(new Date(timestamp)));
                                    }
                                } else {
                                    // If no timestamp, assume it's current month
                                    userIncomes += amount;
                                    Log.d("Suggestions", "Added user income (no date): " + amount);
                                }
                            }
                        } catch (Exception e) {
                            Log.e("Suggestions", "Error reading user income: " + e.getMessage());
                        }
                    }

                    currentMonthIncome = userIncomes;
                    Log.d("Suggestions", "User collection incomes: " + userIncomes);

                    // Now try main incomes collection
                    loadMainIncomes(userId, startOfMonth, endOfMonth);
                })
                .addOnFailureListener(e -> {
                    Log.e("Suggestions", "Error loading user incomes: " + e.getMessage());
                    loadMainIncomes(userId, startOfMonth, endOfMonth);
                });
    }

    private void loadMainIncomes(String userId, Calendar startOfMonth, Calendar endOfMonth) {
        // Try main incomes collection
        db.collection("incomes")
                .whereEqualTo("userId", userId)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    double mainIncomes = 0;
                    Log.d("Suggestions", "Found " + queryDocumentSnapshots.size() + " incomes in main collection");

                    for (QueryDocumentSnapshot document : queryDocumentSnapshots) {
                        try {
                            Double amount = document.getDouble("amount");
                            Long date = document.getLong("date");
                            Long timestamp = document.getLong("timestamp");

                            if (amount != null) {
                                // Check date (try multiple field names)
                                Long incomeDate = date != null ? date : timestamp;

                                if (incomeDate != null) {
                                    Calendar cal = Calendar.getInstance();
                                    cal.setTimeInMillis(incomeDate);

                                    if (isDateInRange(cal, startOfMonth, endOfMonth)) {
                                        mainIncomes += amount;
                                        Log.d("Suggestions", "Added main income: " + amount + " at " +
                                                dateFormat.format(new Date(incomeDate)));
                                    }
                                } else {
                                    // If no date, assume it's current month
                                    mainIncomes += amount;
                                    Log.d("Suggestions", "Added main income (no date): " + amount);
                                }
                            }
                        } catch (Exception e) {
                            Log.e("Suggestions", "Error reading main income: " + e.getMessage());
                        }
                    }

                    currentMonthIncome += mainIncomes;
                    Log.d("Suggestions", "Main collection incomes: " + mainIncomes);
                    Log.d("Suggestions", "TOTAL INCOME: " + currentMonthIncome);

                    // Now load expenses
                    loadAllExpenses(userId, startOfMonth, endOfMonth);
                })
                .addOnFailureListener(e -> {
                    Log.e("Suggestions", "Error loading main incomes: " + e.getMessage());
                    loadAllExpenses(userId, startOfMonth, endOfMonth);
                });
    }

    private void loadAllExpenses(String userId, Calendar startOfMonth, Calendar endOfMonth) {
        Log.d("Suggestions", "Step 2: Loading expenses...");

        // First try users/{userId}/expenses collection
        db.collection("users")
                .document(userId)
                .collection("expenses")
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    double userExpenses = 0;
                    Log.d("Suggestions", "Found " + queryDocumentSnapshots.size() + " expenses in user collection");

                    for (QueryDocumentSnapshot document : queryDocumentSnapshots) {
                        try {
                            Double amount = document.getDouble("amount");
                            String category = document.getString("category");
                            Long timestamp = document.getLong("timestamp");

                            if (amount != null) {
                                // Check if it's in current month
                                if (timestamp != null) {
                                    Calendar expenseDate = Calendar.getInstance();
                                    expenseDate.setTimeInMillis(timestamp);

                                    if (isDateInRange(expenseDate, startOfMonth, endOfMonth)) {
                                        userExpenses += amount;
                                        Log.d("Suggestions", "Added user expense: " + amount +
                                                ", category: " + category + " at " +
                                                dateFormat.format(new Date(timestamp)));

                                        // Track category
                                        if (category != null && !category.isEmpty()) {
                                            double current = expenseCategories.getOrDefault(category, 0.0);
                                            expenseCategories.put(category, current + amount);
                                        }
                                    }
                                } else {
                                    // If no timestamp, assume it's current month
                                    userExpenses += amount;
                                    Log.d("Suggestions", "Added user expense (no date): " + amount +
                                            ", category: " + category);

                                    if (category != null && !category.isEmpty()) {
                                        double current = expenseCategories.getOrDefault(category, 0.0);
                                        expenseCategories.put(category, current + amount);
                                    }
                                }
                            }
                        } catch (Exception e) {
                            Log.e("Suggestions", "Error reading user expense: " + e.getMessage());
                        }
                    }

                    currentMonthExpenses = userExpenses;
                    Log.d("Suggestions", "User collection expenses: " + userExpenses);

                    // Now try main expenses collection
                    loadMainExpenses(userId, startOfMonth, endOfMonth);
                })
                .addOnFailureListener(e -> {
                    Log.e("Suggestions", "Error loading user expenses: " + e.getMessage());
                    loadMainExpenses(userId, startOfMonth, endOfMonth);
                });
    }

    private void loadMainExpenses(String userId, Calendar startOfMonth, Calendar endOfMonth) {
        // Try main expenses collection
        db.collection("expenses")
                .whereEqualTo("userId", userId)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    double mainExpenses = 0;
                    Log.d("Suggestions", "Found " + queryDocumentSnapshots.size() + " expenses in main collection");

                    for (QueryDocumentSnapshot document : queryDocumentSnapshots) {
                        try {
                            Double amount = document.getDouble("amount");
                            String category = document.getString("category");
                            Long date = document.getLong("date");
                            Long timestamp = document.getLong("timestamp");

                            if (amount != null) {
                                // Check date (try multiple field names)
                                Long expenseDate = date != null ? date : timestamp;

                                if (expenseDate != null) {
                                    Calendar cal = Calendar.getInstance();
                                    cal.setTimeInMillis(expenseDate);

                                    if (isDateInRange(cal, startOfMonth, endOfMonth)) {
                                        mainExpenses += amount;
                                        Log.d("Suggestions", "Added main expense: " + amount +
                                                ", category: " + category + " at " +
                                                dateFormat.format(new Date(expenseDate)));

                                        // Track category
                                        if (category != null && !category.isEmpty()) {
                                            double current = expenseCategories.getOrDefault(category, 0.0);
                                            expenseCategories.put(category, current + amount);
                                        }
                                    }
                                } else {
                                    // If no date, assume it's current month
                                    mainExpenses += amount;
                                    Log.d("Suggestions", "Added main expense (no date): " + amount +
                                            ", category: " + category);

                                    if (category != null && !category.isEmpty()) {
                                        double current = expenseCategories.getOrDefault(category, 0.0);
                                        expenseCategories.put(category, current + amount);
                                    }
                                }
                            }
                        } catch (Exception e) {
                            Log.e("Suggestions", "Error reading main expense: " + e.getMessage());
                        }
                    }

                    currentMonthExpenses += mainExpenses;
                    Log.d("Suggestions", "Main collection expenses: " + mainExpenses);
                    Log.d("Suggestions", "TOTAL EXPENSES: " + currentMonthExpenses);

                    // Now load scheduled payments
                    loadScheduledPayments(userId);
                })
                .addOnFailureListener(e -> {
                    Log.e("Suggestions", "Error loading main expenses: " + e.getMessage());
                    loadScheduledPayments(userId);
                });
    }

    private void loadScheduledPayments(String userId) {
        Log.d("Suggestions", "Step 3: Loading scheduled payments...");

        // Get next month's date range
        Calendar nextMonthStart = Calendar.getInstance();
        nextMonthStart.add(Calendar.MONTH, 1);
        nextMonthStart.set(Calendar.DAY_OF_MONTH, 1);
        nextMonthStart.set(Calendar.HOUR_OF_DAY, 0);
        nextMonthStart.set(Calendar.MINUTE, 0);
        nextMonthStart.set(Calendar.SECOND, 0);

        Calendar nextMonthEnd = Calendar.getInstance();
        nextMonthEnd.add(Calendar.MONTH, 1);
        nextMonthEnd.set(Calendar.DAY_OF_MONTH, nextMonthEnd.getActualMaximum(Calendar.DAY_OF_MONTH));
        nextMonthEnd.set(Calendar.HOUR_OF_DAY, 23);
        nextMonthEnd.set(Calendar.MINUTE, 59);
        nextMonthEnd.set(Calendar.SECOND, 59);

        Log.d("Suggestions", "Next month: " + dateFormat.format(nextMonthStart.getTime()) +
                " to " + dateFormat.format(nextMonthEnd.getTime()));

        // Load scheduled payments
        db.collection("scheduledPayments")
                .whereEqualTo("userId", userId)
                .whereEqualTo("status", "Pending")
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    double scheduledPayments = 0;
                    Log.d("Suggestions", "Found " + queryDocumentSnapshots.size() + " scheduled payments");

                    for (QueryDocumentSnapshot document : queryDocumentSnapshots) {
                        try {
                            Double amount = document.getDouble("amount");
                            Long scheduledDate = document.getLong("scheduledDate");
                            String description = document.getString("description");

                            if (amount != null && scheduledDate != null) {
                                // Check if it's in next month
                                Calendar cal = Calendar.getInstance();
                                cal.setTimeInMillis(scheduledDate);

                                if (isDateInRange(cal, nextMonthStart, nextMonthEnd)) {
                                    scheduledPayments += amount;
                                    Log.d("Suggestions", "Added scheduled payment: " + amount +
                                            " - " + description + " on " +
                                            dateFormat.format(new Date(scheduledDate)));
                                }
                            }
                        } catch (Exception e) {
                            Log.e("Suggestions", "Error reading scheduled payment: " + e.getMessage());
                        }
                    }

                    nextMonthFixedPayments = scheduledPayments;
                    Log.d("Suggestions", "TOTAL SCHEDULED PAYMENTS: " + nextMonthFixedPayments);

                    // Generate final suggestions
                    generateSuggestions();
                })
                .addOnFailureListener(e -> {
                    Log.e("Suggestions", "Error loading scheduled payments: " + e.getMessage());
                    generateSuggestions();
                });
    }

    private boolean isDateInRange(Calendar date, Calendar start, Calendar end) {
        return date.getTimeInMillis() >= start.getTimeInMillis() &&
                date.getTimeInMillis() <= end.getTimeInMillis();
    }

    private void generateSuggestions() {
        Log.d("Suggestions", "=== FINAL CALCULATIONS ===");
        Log.d("Suggestions", "Total Income: ₹" + currentMonthIncome);
        Log.d("Suggestions", "Total Expenses: ₹" + currentMonthExpenses);
        Log.d("Suggestions", "Next Month Scheduled: ₹" + nextMonthFixedPayments);

        double currentBalance = currentMonthIncome - currentMonthExpenses;
        Log.d("Suggestions", "Current Balance: ₹" + currentBalance);

        // If no data at all
        if (currentMonthIncome == 0 && currentMonthExpenses == 0) {
            Log.d("Suggestions", "No financial data found");
            showNoData();
            return;
        }

        // Calculate recommended savings
        double recommendedSavings = currentMonthIncome * SAVINGS_PERCENTAGE;
        Log.d("Suggestions", "Recommended Savings (20%): ₹" + recommendedSavings);

        // Update UI
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                updateUI(currentBalance, recommendedSavings);
                generateExpenseAnalysis();
                generateFixedPaymentsWarning();
                generateBudgetRecommendations();
                createPieChart();
                showSuggestions();
            }
        });
    }

    private void updateUI(double currentBalance, double recommendedSavings) {
        try {
            NumberFormat format = NumberFormat.getCurrencyInstance(new Locale("en", "IN"));
            format.setMaximumFractionDigits(0);

            // Current balance
            if (currentBalance >= 0) {
                textCurrentBalance.setText("₹ " + format.format(currentBalance));
                textCurrentBalance.setTextColor(getResources().getColor(R.color.income_color));
            } else {
                textCurrentBalance.setText("₹ " + format.format(Math.abs(currentBalance)) + " (Over Budget)");
                textCurrentBalance.setTextColor(getResources().getColor(R.color.expense_color));
            }

            // Next month estimate
            double nextMonthEstimate = currentMonthIncome - nextMonthFixedPayments;
            if (nextMonthEstimate >= 0) {
                textNextMonthEstimate.setText("₹ " + format.format(nextMonthEstimate));
                textNextMonthEstimate.setTextColor(getResources().getColor(R.color.income_color));
            } else {
                textNextMonthEstimate.setText("₹ " + format.format(Math.abs(nextMonthEstimate)) + " (Deficit)");
                textNextMonthEstimate.setTextColor(getResources().getColor(R.color.expense_color));
            }

            // Savings suggestion
            textSavingsSuggestion.setText("₹ " + format.format(recommendedSavings) + " (" + (int)(SAVINGS_PERCENTAGE * 100) + "%)");

            // Summary totals
            textTotalIncome.setText("₹ " + format.format(currentMonthIncome));
            textTotalExpenses.setText("₹ " + format.format(currentMonthExpenses));
            textFixedPaymentsTotal.setText("₹ " + format.format(nextMonthFixedPayments));

            // Show debug info
            Log.d("SuggestionsUI", "Displaying - Income: " + currentMonthIncome +
                    ", Expenses: " + currentMonthExpenses + ", Balance: " + currentBalance);

        } catch (Exception e) {
            Log.e("Suggestions", "Error updating UI: " + e.getMessage());
            Toast.makeText(this, "Error updating UI", Toast.LENGTH_SHORT).show();
        }
    }

    private void generateExpenseAnalysis() {
        StringBuilder analysis = new StringBuilder();

        if (expenseCategories.isEmpty()) {
            analysis.append("📊 No expense data found for this month.\n\n");
            analysis.append("💡 Start adding expenses to get personalized suggestions.");
        } else {
            analysis.append("📊 **Expense Analysis**\n\n");

            // Show total expenses vs income
            double expensePercentage = (currentMonthExpenses / currentMonthIncome) * 100;
            analysis.append("Total Expenses: ₹").append(String.format("%.0f", currentMonthExpenses))
                    .append(" (").append(String.format("%.0f", expensePercentage)).append("% of income)\n\n");

            // Find top categories
            analysis.append("🔝 **Top Spending Categories:**\n");

            List<Map.Entry<String, Double>> sortedCategories = new ArrayList<>(expenseCategories.entrySet());
            sortedCategories.sort((a, b) -> b.getValue().compareTo(a.getValue()));

            int count = 0;
            for (Map.Entry<String, Double> entry : sortedCategories) {
                if (count >= 5) break;

                double percentage = (entry.getValue() / currentMonthExpenses) * 100;
                analysis.append((count + 1)).append(". ").append(entry.getKey())
                        .append(": ₹").append(String.format("%.0f", entry.getValue()))
                        .append(" (").append(String.format("%.0f", percentage)).append("%)\n");
                count++;
            }

            // Highest spending category warning
            if (!sortedCategories.isEmpty()) {
                Map.Entry<String, Double> topCategory = sortedCategories.get(0);
                double topPercentage = (topCategory.getValue() / currentMonthExpenses) * 100;

                analysis.append("\n");
                if (topPercentage > 50) {
                    analysis.append("⚠️ **Warning:** ").append(topCategory.getKey())
                            .append(" is ").append(String.format("%.0f", topPercentage))
                            .append("% of your expenses!\n");
                    analysis.append("Consider reducing this expense.\n");
                } else if (topPercentage > 30) {
                    analysis.append("📈 ").append(topCategory.getKey())
                            .append(" is your highest expense at ")
                            .append(String.format("%.0f", topPercentage)).append("%\n");
                }
            }
        }

        textExpenseAnalysis.setText(analysis.toString());
    }

    private void generateFixedPaymentsWarning() {
        StringBuilder warning = new StringBuilder();
        warning.append("💰 **Upcoming Payments**\n\n");

        if (nextMonthFixedPayments > 0) {
            double percentageOfIncome = (nextMonthFixedPayments / currentMonthIncome) * 100;

            warning.append("Total scheduled for next month: ₹")
                    .append(String.format("%.0f", nextMonthFixedPayments)).append("\n");
            warning.append("This is ").append(String.format("%.0f", percentageOfIncome))
                    .append("% of your current income\n\n");

            if (percentageOfIncome > 40) {
                warning.append("🚨 **High commitment level!**\n");
                warning.append("Consider reviewing your scheduled payments.\n");
            } else if (percentageOfIncome > 20) {
                warning.append("📊 **Manageable level**\n");
                warning.append("Your scheduled payments are reasonable.\n");
            } else {
                warning.append("✅ **Good level**\n");
                warning.append("Low scheduled payments - good for savings!\n");
            }
        } else {
            warning.append("✅ **No scheduled payments** for next month.\n");
            warning.append("Great! You can allocate more to savings.\n");
        }

        textFixedPaymentsWarning.setText(warning.toString());
    }

    private void generateBudgetRecommendations() {
        StringBuilder recommendations = new StringBuilder();
        recommendations.append("📈 **Budget Recommendations**\n\n");

        // Calculate available for expenses after savings and scheduled payments
        double availableAfterSavings = currentMonthIncome * (1 - SAVINGS_PERCENTAGE);
        double availableForDailyExpenses = availableAfterSavings - nextMonthFixedPayments;

        if (availableForDailyExpenses > 0) {
            recommendations.append("Based on ₹").append(String.format("%.0f", currentMonthIncome))
                    .append(" income:\n\n");

            recommendations.append("💰 **Recommended Allocation:**\n");
            recommendations.append("• Savings (20%): ₹").append(String.format("%.0f", currentMonthIncome * SAVINGS_PERCENTAGE)).append("\n");
            recommendations.append("• Scheduled Payments: ₹").append(String.format("%.0f", nextMonthFixedPayments)).append("\n");
            recommendations.append("• Available for Expenses: ₹").append(String.format("%.0f", availableForDailyExpenses)).append("\n\n");

            recommendations.append("💡 **Tips:**\n");
            recommendations.append("1. Track every expense\n");
            recommendations.append("2. Set weekly spending limits\n");
            recommendations.append("3. Review budget every Sunday\n");
            recommendations.append("4. Save first, spend later\n");
        } else {
            recommendations.append("⚠️ **Budget Alert!**\n\n");
            recommendations.append("Your scheduled payments (₹").append(String.format("%.0f", nextMonthFixedPayments))
                    .append(") are high compared to your income.\n\n");
            recommendations.append("🔴 **Actions to take:**\n");
            recommendations.append("1. Reduce unnecessary expenses\n");
            recommendations.append("2. Review scheduled payments\n");
            recommendations.append("3. Look for additional income\n");
            recommendations.append("4. Build emergency fund\n");
        }

        textBudgetRecommendation.setText(recommendations.toString());
    }

    private void createPieChart() {
        if (expenseCategories.isEmpty()) {
            pieChartExpenses.setVisibility(View.GONE);
            return;
        }

        try {
            List<PieEntry> entries = new ArrayList<>();

            for (Map.Entry<String, Double> entry : expenseCategories.entrySet()) {
                entries.add(new PieEntry(entry.getValue().floatValue(), entry.getKey()));
            }

            PieDataSet dataSet = new PieDataSet(entries, "");
            dataSet.setColors(ColorTemplate.MATERIAL_COLORS);
            dataSet.setValueTextSize(12f);

            PieData data = new PieData(dataSet);
            data.setValueFormatter(new com.github.mikephil.charting.formatter.PercentFormatter());

            pieChartExpenses.setData(data);
            pieChartExpenses.getDescription().setEnabled(false);
            pieChartExpenses.setCenterText("Expenses\n₹" + String.format("%.0f", currentMonthExpenses));
            pieChartExpenses.setCenterTextSize(14f);
            pieChartExpenses.animateY(1000);
            pieChartExpenses.invalidate();
            pieChartExpenses.setVisibility(View.VISIBLE);

        } catch (Exception e) {
            Log.e("Suggestions", "Error creating pie chart: " + e.getMessage());
            pieChartExpenses.setVisibility(View.GONE);
        }
    }

    private void showLoading() {
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                layoutLoading.setVisibility(View.VISIBLE);
                layoutSuggestions.setVisibility(View.GONE);
                layoutNoData.setVisibility(View.GONE);
            }
        });
    }

    private void showSuggestions() {
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                layoutLoading.setVisibility(View.GONE);
                layoutSuggestions.setVisibility(View.VISIBLE);
                layoutNoData.setVisibility(View.GONE);

                // Show toast with summary
                if (currentMonthIncome > 0 || currentMonthExpenses > 0) {
                    double balance = currentMonthIncome - currentMonthExpenses;
                    String message = "Income: ₹" + String.format("%.0f", currentMonthIncome) +
                            " | Expenses: ₹" + String.format("%.0f", currentMonthExpenses) +
                            " | Balance: ₹" + String.format("%.0f", balance);
                    Toast.makeText(SuggestionsActivity.this, message, Toast.LENGTH_LONG).show();
                }
            }
        });
    }

    private void showNoData() {
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                layoutLoading.setVisibility(View.GONE);
                layoutSuggestions.setVisibility(View.GONE);
                layoutNoData.setVisibility(View.VISIBLE);
                Toast.makeText(SuggestionsActivity.this, "No financial data found. Add income/expenses first.", Toast.LENGTH_LONG).show();
            }
        });
    }

    @Override
    public boolean onSupportNavigateUp() {
        onBackPressed();
        return true;
    }

    @Override
    public void onBackPressed() {
        super.onBackPressed();
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadFinancialData();
    }
}
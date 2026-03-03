package com.example.family_wallet;

import android.graphics.Color;
import android.os.Bundle;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.github.mikephil.charting.charts.BarChart;
import com.github.mikephil.charting.charts.PieChart;
import com.github.mikephil.charting.components.Legend;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.components.YAxis;
import com.github.mikephil.charting.data.BarData;
import com.github.mikephil.charting.data.BarDataSet;
import com.github.mikephil.charting.data.BarEntry;
import com.github.mikephil.charting.data.PieData;
import com.github.mikephil.charting.data.PieDataSet;
import com.github.mikephil.charting.data.PieEntry;
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter;
import com.github.mikephil.charting.formatter.ValueFormatter;
import com.google.android.material.tabs.TabLayout;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class StatisticsActivity extends BaseActivity {

    // UI Components
    private ImageView backButton;
    private TextView titleText;
    private TextView totalIncomeText, totalExpenseText, netBalanceText;
    private TextView averageDailySpend, highestSpendingCategory, mostExpensiveDay;
    private PieChart pieChart;
    private BarChart barChart;
    private TabLayout timePeriodTabs;

    // Firebase
    private FirebaseFirestore db;
    private FirebaseAuth auth;
    private FirebaseUser currentUser;

    // Date formatter
    private SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
    private SimpleDateFormat dayFormat = new SimpleDateFormat("EEE", Locale.getDefault());
    private SimpleDateFormat monthNameFormat = new SimpleDateFormat("MMM", Locale.getDefault());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_statistics);

        // Initialize Firebase
        db = FirebaseFirestore.getInstance();
        auth = FirebaseAuth.getInstance();
        currentUser = auth.getCurrentUser();

        initializeViews();
        setupClickListeners();
        setupTabs();

        // Load data based on current user
        if (currentUser != null) {
            loadMonthlyData(); // Load monthly data by default
        } else {
            Toast.makeText(this, "Please login first", Toast.LENGTH_SHORT).show();
            finish();
        }
    }

    private void initializeViews() {
        backButton = findViewById(R.id.back_button);
        titleText = findViewById(R.id.title_text);
        totalIncomeText = findViewById(R.id.total_income_text);
        totalExpenseText = findViewById(R.id.total_expense_text);
        netBalanceText = findViewById(R.id.net_balance_text);
        averageDailySpend = findViewById(R.id.average_daily_spend);
        highestSpendingCategory = findViewById(R.id.highest_spending_category);
        mostExpensiveDay = findViewById(R.id.most_expensive_day);
        pieChart = findViewById(R.id.pie_chart);
        barChart = findViewById(R.id.bar_chart);
        timePeriodTabs = findViewById(R.id.time_period_tabs);

        titleText.setText("Statistics");
    }

    private void setupClickListeners() {
        backButton.setOnClickListener(v -> finish());
    }

    private void setupTabs() {
        timePeriodTabs.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                if (currentUser == null) {
                    Toast.makeText(StatisticsActivity.this, "Please login first", Toast.LENGTH_SHORT).show();
                    return;
                }

                switch (tab.getPosition()) {
                    case 0: // Weekly
                        loadWeeklyData();
                        break;
                    case 1: // Monthly
                        loadMonthlyData();
                        break;
                    case 2: // Yearly
                        loadYearlyData();
                        break;
                }
            }

            @Override
            public void onTabUnselected(TabLayout.Tab tab) {}

            @Override
            public void onTabReselected(TabLayout.Tab tab) {
                onTabSelected(tab);
            }
        });
    }

    private void loadWeeklyData() {
        if (currentUser == null) return;

        Calendar calendar = Calendar.getInstance();
        String endDate = dateFormat.format(calendar.getTime());

        // Get start date (7 days ago)
        calendar.add(Calendar.DAY_OF_YEAR, -6); // Last 7 days including today
        String startDate = dateFormat.format(calendar.getTime());

        // Load data from Firebase
        loadFirebaseData(startDate, endDate, "Weekly");
    }

    private void loadMonthlyData() {
        if (currentUser == null) return;

        Calendar calendar = Calendar.getInstance();
        int year = calendar.get(Calendar.YEAR);
        int month = calendar.get(Calendar.MONTH) + 1;

        // Get start and end dates for the month
        String startDate = String.format(Locale.getDefault(), "%04d-%02d-01", year, month);
        calendar.set(year, month - 1, 1);
        int lastDay = calendar.getActualMaximum(Calendar.DAY_OF_MONTH);
        String endDate = String.format(Locale.getDefault(), "%04d-%02d-%02d", year, month, lastDay);

        loadFirebaseData(startDate, endDate, "Monthly");
    }

    private void loadYearlyData() {
        if (currentUser == null) return;

        Calendar calendar = Calendar.getInstance();
        int year = calendar.get(Calendar.YEAR);

        // Get start and end dates for the year
        String startDate = String.format(Locale.getDefault(), "%04d-01-01", year);
        String endDate = String.format(Locale.getDefault(), "%04d-12-31", year);

        loadFirebaseData(startDate, endDate, "Yearly");
    }

    private void loadFirebaseData(String startDate, String endDate, String period) {
        String userId = currentUser.getUid();

        // Clear charts and stats first
        resetStatistics();

        // Load incomes
        db.collection("users")
                .document(userId)
                .collection("incomes")
                .whereGreaterThanOrEqualTo("dbDate", startDate)
                .whereLessThanOrEqualTo("dbDate", endDate)
                .get()
                .addOnSuccessListener(incomeSnapshots -> {

                    // Load expenses
                    db.collection("users")
                            .document(userId)
                            .collection("expenses")
                            .whereGreaterThanOrEqualTo("dbDate", startDate)
                            .whereLessThanOrEqualTo("dbDate", endDate)
                            .get()
                            .addOnSuccessListener(expenseSnapshots -> {
                                processFirebaseData(incomeSnapshots, expenseSnapshots, period);
                            })
                            .addOnFailureListener(e -> {
                                Toast.makeText(StatisticsActivity.this,
                                        "Error loading expenses: " + e.getMessage(),
                                        Toast.LENGTH_SHORT).show();
                            });

                })
                .addOnFailureListener(e -> {
                    Toast.makeText(StatisticsActivity.this,
                            "Error loading incomes: " + e.getMessage(),
                            Toast.LENGTH_SHORT).show();
                });
    }

    private void processFirebaseData(com.google.firebase.firestore.QuerySnapshot incomeSnapshots,
                                     com.google.firebase.firestore.QuerySnapshot expenseSnapshots,
                                     String period) {

        // Check if we have any data
        if (incomeSnapshots.isEmpty() && expenseSnapshots.isEmpty()) {
            showNoDataMessage();
            return;
        }

        // Debug: Print data info
        System.out.println("DEBUG: Processing " + period + " data");
        System.out.println("DEBUG: Found " + incomeSnapshots.size() + " incomes");
        System.out.println("DEBUG: Found " + expenseSnapshots.size() + " expenses");

        // Calculate totals and categorize
        double totalIncome = 0;
        double totalExpense = 0;
        Map<String, Double> expenseByCategory = new HashMap<>();
        Map<String, Double> dailyExpense = new HashMap<>();

        // Process incomes
        for (QueryDocumentSnapshot document : incomeSnapshots) {
            if (document.contains("amount")) {
                Double amount = document.getDouble("amount");
                if (amount != null) {
                    totalIncome += amount;
                }
            }
        }

        // Process expenses
        for (QueryDocumentSnapshot document : expenseSnapshots) {
            if (document.contains("amount")) {
                Double amount = document.getDouble("amount");
                if (amount != null) {
                    totalExpense += amount;

                    // Track expenses by category
                    String category = document.getString("category");
                    if (category != null) {
                        double current = expenseByCategory.getOrDefault(category, 0.0);
                        expenseByCategory.put(category, current + amount);
                    }

                    // Track daily expenses for weekly view
                    String date = document.getString("dbDate");
                    if (date != null && "Weekly".equals(period)) {
                        String day = getDayOfWeek(date);
                        double dayTotal = dailyExpense.getOrDefault(day, 0.0);
                        dailyExpense.put(day, dayTotal + amount);
                    }
                }
            }
        }

        double netBalance = totalIncome - totalExpense;

        // Update statistics
        updateStatistics(totalIncome, totalExpense, netBalance, expenseByCategory, dailyExpense, period);

        // Setup charts
        setupPieChart(expenseByCategory, period, totalExpense);
        setupBarChart(expenseSnapshots, period);
    }

    private void updateStatistics(double totalIncome, double totalExpense, double netBalance,
                                  Map<String, Double> expenseByCategory,
                                  Map<String, Double> dailyExpense, String period) {
        // Update basic stats
        totalIncomeText.setText(String.format("Rs %,.0f", totalIncome));
        totalExpenseText.setText(String.format("Rs %,.0f", totalExpense));
        netBalanceText.setText(String.format("Rs %,.0f", netBalance));

        // Set net balance color
        netBalanceText.setTextColor(netBalance >= 0 ?
                Color.parseColor("#4CAF50") : Color.parseColor("#F44336"));

        // Calculate average daily spend
        int days = period.equals("Weekly") ? 7 : period.equals("Monthly") ? 30 : 365;
        double averageDaily = totalExpense / days;
        averageDailySpend.setText(String.format("Rs %,.1f", averageDaily));

        // Find highest spending category
        String highestCategory = "";
        double highestAmount = 0;
        for (Map.Entry<String, Double> entry : expenseByCategory.entrySet()) {
            if (entry.getValue() > highestAmount) {
                highestAmount = entry.getValue();
                highestCategory = entry.getKey();
            }
        }
        highestSpendingCategory.setText(highestCategory.isEmpty() ? "N/A" : highestCategory);

        // Find most expensive day (for weekly view only)
        if ("Weekly".equals(period)) {
            String expensiveDay = "";
            double expensiveAmount = 0;
            for (Map.Entry<String, Double> entry : dailyExpense.entrySet()) {
                if (entry.getValue() > expensiveAmount) {
                    expensiveAmount = entry.getValue();
                    expensiveDay = entry.getKey();
                }
            }
            mostExpensiveDay.setText(expensiveDay.isEmpty() ? "N/A" : expensiveDay);
        } else {
            mostExpensiveDay.setText("N/A");
        }
    }

    private void setupPieChart(Map<String, Double> expenseByCategory, String period, double totalExpense) {
        if (expenseByCategory.isEmpty()) {
            pieChart.clear();
            pieChart.setNoDataText("No expense data");
            pieChart.invalidate();
            return;
        }

        // Create pie entries
        ArrayList<PieEntry> entries = new ArrayList<>();
        for (Map.Entry<String, Double> entry : expenseByCategory.entrySet()) {
            entries.add(new PieEntry(entry.getValue().floatValue(), entry.getKey()));
        }

        // Get correct chart title based on period
        String chartTitle;
        switch (period) {
            case "Weekly":
                chartTitle = "Weekly Expenses";
                break;
            case "Monthly":
                chartTitle = "Monthly Expenses";
                break;
            case "Yearly":
                chartTitle = "Yearly Expenses";
                break;
            default:
                chartTitle = "Expenses";
        }

        // Create data set
        PieDataSet dataSet = new PieDataSet(entries, chartTitle);

        // Set colors
        ArrayList<Integer> colors = new ArrayList<>();
        int[] chartColors = {
                Color.parseColor("#FF6B6B"), // Red
                Color.parseColor("#4ECDC4"), // Teal
                Color.parseColor("#FFD166"), // Yellow
                Color.parseColor("#06D6A0"), // Green
                Color.parseColor("#118AB2"), // Blue
                Color.parseColor("#EF476F"), // Pink
                Color.parseColor("#073B4C"), // Dark Blue
                Color.parseColor("#7209B7"), // Purple
                Color.parseColor("#F3722C"), // Orange
                Color.parseColor("#43AA8B")  // Mint
        };

        for (int i = 0; i < entries.size(); i++) {
            colors.add(chartColors[i % chartColors.length]);
        }

        dataSet.setColors(colors);
        dataSet.setValueTextColor(Color.WHITE);
        dataSet.setValueTextSize(12f);
        dataSet.setSliceSpace(3f);

        // Create pie data
        PieData pieData = new PieData(dataSet);
        pieData.setValueFormatter(new ValueFormatter() {
            @Override
            public String getFormattedValue(float value) {
                return "Rs" + String.format("%,.0f", value);
            }
        });

        // Configure pie chart
        pieChart.setData(pieData);
        pieChart.getDescription().setEnabled(false);
        pieChart.setDrawHoleEnabled(true);
        pieChart.setHoleColor(Color.WHITE);
        pieChart.setTransparentCircleRadius(55f);
        pieChart.setHoleRadius(45f);
        pieChart.setRotationEnabled(true);
        pieChart.setHighlightPerTapEnabled(true);

        // Legend
        Legend legend = pieChart.getLegend();
        legend.setEnabled(true);
        legend.setTextSize(12f);
        legend.setVerticalAlignment(Legend.LegendVerticalAlignment.BOTTOM);
        legend.setHorizontalAlignment(Legend.LegendHorizontalAlignment.CENTER);
        legend.setOrientation(Legend.LegendOrientation.HORIZONTAL);
        legend.setDrawInside(false);
        legend.setYOffset(10f);

        // Center text
        pieChart.setCenterText(period + "\nExpenses\nRs" + String.format("%,.0f", totalExpense));
        pieChart.setCenterTextSize(14f);
        pieChart.setCenterTextColor(Color.BLACK);

        pieChart.animateY(1000);
        pieChart.invalidate();
    }

    private void setupBarChart(com.google.firebase.firestore.QuerySnapshot expenseSnapshots, String period) {
        if (expenseSnapshots.isEmpty()) {
            barChart.clear();
            barChart.setNoDataText("No expense data");
            barChart.invalidate();
            return;
        }

        // Debug: Print expense data
        System.out.println("DEBUG: Setting up " + period + " bar chart with " + expenseSnapshots.size() + " expenses");
        for (QueryDocumentSnapshot document : expenseSnapshots) {
            String date = document.getString("dbDate");
            Double amount = document.getDouble("amount");
            String category = document.getString("category");
            System.out.println("DEBUG: " + date + " - Rs" + amount + " - " + category);
        }

        // Prepare data based on period
        Map<String, Double> dataMap = new HashMap<>();
        List<String> labels = new ArrayList<>();

        if ("Weekly".equals(period)) {
            // Weekly - Use day names from data and sort them
            Map<String, Double> tempMap = new HashMap<>();

            for (QueryDocumentSnapshot document : expenseSnapshots) {
                Double amount = document.getDouble("amount");
                String date = document.getString("dbDate");

                if (amount != null && date != null) {
                    // Get day name from date
                    String dayName = getDayOfWeek(date);

                    // Add to data map
                    double current = tempMap.getOrDefault(dayName, 0.0);
                    tempMap.put(dayName, current + amount);
                }
            }

            // Sort days in correct order
            String[] dayOrder = {"Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat"};
            for (String day : dayOrder) {
                if (tempMap.containsKey(day)) {
                    labels.add(day);
                    dataMap.put(day, tempMap.get(day));
                }
            }

        } else if ("Monthly".equals(period)) {
            // MONTHLY: Group by week ranges (1-7, 8-14, 15-21, 22-31)
            // This is simpler and more reliable than week numbers

            // Initialize 4 week ranges
            String[] weekRanges = {"Week 1 (1-7)", "Week 2 (8-14)", "Week 3 (15-21)", "Week 4 (22-31)"};
            for (String weekRange : weekRanges) {
                dataMap.put(weekRange, 0.0);
                labels.add(weekRange.replace("Week ", "W").replace(" (1-7)", "").replace(" (8-14)", "").replace(" (15-21)", "").replace(" (22-31)", ""));
            }

            // Fill actual data
            for (QueryDocumentSnapshot document : expenseSnapshots) {
                Double amount = document.getDouble("amount");
                String date = document.getString("dbDate");

                if (amount != null && date != null) {
                    try {
                        Calendar cal = Calendar.getInstance();
                        cal.setTime(dateFormat.parse(date));
                        int dayOfMonth = cal.get(Calendar.DAY_OF_MONTH);

                        // Determine which week range
                        String weekRange;
                        if (dayOfMonth <= 7) {
                            weekRange = "Week 1 (1-7)";
                        } else if (dayOfMonth <= 14) {
                            weekRange = "Week 2 (8-14)";
                        } else if (dayOfMonth <= 21) {
                            weekRange = "Week 3 (15-21)";
                        } else {
                            weekRange = "Week 4 (22-31)";
                        }

                        double current = dataMap.getOrDefault(weekRange, 0.0);
                        dataMap.put(weekRange, current + amount);

                        System.out.println("DEBUG: Day " + dayOfMonth + " -> " + weekRange + " +Rs" + amount);
                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                }
            }

        } else { // Yearly
            // Yearly - Group by month name
            for (QueryDocumentSnapshot document : expenseSnapshots) {
                Double amount = document.getDouble("amount");
                String date = document.getString("dbDate");

                if (amount != null && date != null) {
                    String month = getMonthName(date);
                    double current = dataMap.getOrDefault(month, 0.0);
                    dataMap.put(month, current + amount);
                }
            }

            // Create labels for months we have data for
            String[] allMonths = {"Jan", "Feb", "Mar", "Apr", "May", "Jun",
                    "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"};

            for (String month : allMonths) {
                if (dataMap.containsKey(month)) {
                    labels.add(month);
                }
            }
        }

        // Create bar entries
        ArrayList<BarEntry> entries = new ArrayList<>();
        for (int i = 0; i < labels.size(); i++) {
            String label = labels.get(i);
            double value = dataMap.getOrDefault(label, 0.0);

            // For monthly, we need to get the full week range key
            if ("Monthly".equals(period)) {
                String[] weekRanges = {"Week 1 (1-7)", "Week 2 (8-14)", "Week 3 (15-21)", "Week 4 (22-31)"};
                String weekKey = weekRanges[i];
                value = dataMap.getOrDefault(weekKey, 0.0);
            }

            entries.add(new BarEntry(i, (float) value));
        }

        // Debug: Print chart data
        System.out.println("DEBUG: " + period + " Chart Data:");
        for (int i = 0; i < labels.size(); i++) {
            System.out.println("DEBUG:   " + labels.get(i) + ": Rs" + entries.get(i).getY());
        }

        // If no data, show message
        if (entries.isEmpty()) {
            barChart.clear();
            barChart.setNoDataText("No expense data");
            barChart.invalidate();
            return;
        }

        // Get correct chart title based on period
        String chartTitle;
        switch (period) {
            case "Weekly":
                chartTitle = "Weekly Spending Trend";
                break;
            case "Monthly":
                chartTitle = "Monthly Spending Trend";
                break;
            case "Yearly":
                chartTitle = "Yearly Spending Trend";
                break;
            default:
                chartTitle = "Spending Trend";
        }

        // Create data set
        BarDataSet dataSet = new BarDataSet(entries, chartTitle);
        dataSet.setColor(Color.parseColor("#2196F3"));
        dataSet.setValueTextColor(Color.BLACK);
        dataSet.setValueTextSize(10f);
        dataSet.setValueFormatter(new ValueFormatter() {
            @Override
            public String getFormattedValue(float value) {
                return value > 0 ? "Rs" + String.format("%,.0f", value) : "";
            }
        });

        // Create bar data
        BarData barData = new BarData(dataSet);
        barData.setBarWidth(0.6f);

        // Configure bar chart
        barChart.setData(barData);

        // Set chart description
        barChart.getDescription().setEnabled(true);
        barChart.getDescription().setText(chartTitle);
        barChart.getDescription().setTextSize(12f);
        barChart.getDescription().setTextAlign(android.graphics.Paint.Align.CENTER);

        barChart.setDrawGridBackground(false);
        barChart.setDrawBorders(false);
        barChart.setFitBars(true);

        // X-axis
        XAxis xAxis = barChart.getXAxis();
        xAxis.setPosition(XAxis.XAxisPosition.BOTTOM);
        xAxis.setDrawGridLines(false);
        xAxis.setGranularity(1f);
        xAxis.setLabelCount(labels.size());
        xAxis.setTextSize(10f);
        xAxis.setValueFormatter(new IndexAxisValueFormatter(labels));

        // Y-axis
        YAxis leftAxis = barChart.getAxisLeft();
        leftAxis.setDrawGridLines(true);
        leftAxis.setAxisMinimum(0f);
        leftAxis.setGranularityEnabled(true);
        leftAxis.setTextSize(10f);
        leftAxis.setValueFormatter(new ValueFormatter() {
            @Override
            public String getFormattedValue(float value) {
                return "Rs" + String.format("%,.0f", value);
            }
        });

        barChart.getAxisRight().setEnabled(false);

        // Legend
        Legend legend = barChart.getLegend();
        legend.setEnabled(true);
        legend.setTextSize(12f);
        legend.setForm(Legend.LegendForm.SQUARE);

        barChart.animateY(1000);
        barChart.invalidate();
    }

    // Helper methods
    private String getDayOfWeek(String date) {
        try {
            Calendar cal = Calendar.getInstance();
            cal.setTime(dateFormat.parse(date));

            // Return short day name
            String[] days = {"Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat"};
            int dayOfWeek = cal.get(Calendar.DAY_OF_WEEK);
            return days[dayOfWeek - 1]; // Calendar.SUNDAY = 1
        } catch (Exception e) {
            return "Day";
        }
    }

    private String getMonthName(String date) {
        try {
            Calendar cal = Calendar.getInstance();
            cal.setTime(dateFormat.parse(date));

            // Return short month name
            String[] months = {"Jan", "Feb", "Mar", "Apr", "May", "Jun",
                    "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"};
            int month = cal.get(Calendar.MONTH);
            return months[month]; // Calendar.JANUARY = 0
        } catch (Exception e) {
            return "Month";
        }
    }

    private int getDayOfMonth(String date) {
        try {
            Calendar cal = Calendar.getInstance();
            cal.setTime(dateFormat.parse(date));
            return cal.get(Calendar.DAY_OF_MONTH);
        } catch (Exception e) {
            return 1;
        }
    }

    private void resetStatistics() {
        // Clear charts
        pieChart.clear();
        barChart.clear();

        // Reset text
        totalIncomeText.setText("Rs 0");
        totalExpenseText.setText("Rs 0");
        netBalanceText.setText("Rs 0");
        netBalanceText.setTextColor(Color.BLACK);
        averageDailySpend.setText("Rs 0");
        highestSpendingCategory.setText("Loading...");
        mostExpensiveDay.setText("Loading...");

        pieChart.invalidate();
        barChart.invalidate();
    }

    private void showNoDataMessage() {
        Toast.makeText(this, "No transaction data available for this period", Toast.LENGTH_SHORT).show();

        // Clear charts
        pieChart.clear();
        barChart.clear();

        // Reset stats
        totalIncomeText.setText("Rs 0");
        totalExpenseText.setText("Rs 0");
        netBalanceText.setText("Rs 0");
        netBalanceText.setTextColor(Color.BLACK);
        averageDailySpend.setText("Rs 0");
        highestSpendingCategory.setText("N/A");
        mostExpensiveDay.setText("N/A");

        pieChart.setNoDataText("No expense data");
        barChart.setNoDataText("No expense data");

        pieChart.invalidate();
        barChart.invalidate();
    }
}
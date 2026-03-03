package com.example.family_wallet;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.PopupMenu;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class MainActivity extends BaseActivity {

    // UI Components
    private TextView greetingText, userName, totalBalance, monthlyIncome, monthlyExpense;
    private TextView viewAllText;
    private ImageView profileImage, menuMore;
    private RecyclerView recentTransactionsList;
    private LinearLayout emptyState;
    private MaterialButton addFirstButton;

    // Quick Action Views
    private LinearLayout actionCalendar, actionAddIncome, actionAddExpense;
    private LinearLayout actionCategories, actionStatistics, actionReports;

    // Data
    private List<Transaction> transactionList;
    private TransactionAdapter transactionAdapter;

    // Firebase
    private FirebaseFirestore db;
    private FirebaseAuth auth;

    // For date formatting
    private SimpleDateFormat dateFormat = new SimpleDateFormat("dd MMM yyyy", Locale.getDefault());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // Initialize Firebase
        db = FirebaseFirestore.getInstance();
        auth = FirebaseAuth.getInstance();

        initializeViews();
        setupGreeting();
        setupClickListeners();
        setupRecyclerView();
        loadData();
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Refresh data when coming back from other activities
        loadData();
    }

    private void initializeViews() {
        greetingText = findViewById(R.id.greeting_text);
        userName = findViewById(R.id.user_name);
        profileImage = findViewById(R.id.profile_image);
        menuMore = findViewById(R.id.menu_more); // Changed from action_more to menu_more

        totalBalance = findViewById(R.id.total_balance);
        monthlyIncome = findViewById(R.id.monthly_income);
        monthlyExpense = findViewById(R.id.monthly_expense);

        actionCalendar = findViewById(R.id.action_calendar);
        actionAddIncome = findViewById(R.id.action_add_income);
        actionAddExpense = findViewById(R.id.action_add_expense);
        actionCategories = findViewById(R.id.action_categories);
        actionStatistics = findViewById(R.id.action_statistics);
        actionReports = findViewById(R.id.action_reports);

        recentTransactionsList = findViewById(R.id.recent_transactions_list);
        viewAllText = findViewById(R.id.view_all_text);
        emptyState = findViewById(R.id.empty_state);
        addFirstButton = findViewById(R.id.add_first_button);
    }

    private void setupGreeting() {
        Calendar calendar = Calendar.getInstance();
        int hour = calendar.get(Calendar.HOUR_OF_DAY);

        String greeting;
        if (hour >= 5 && hour < 12) greeting = "Good Morning!";
        else if (hour >= 12 && hour < 17) greeting = "Good Afternoon!";
        else if (hour >= 17 && hour < 21) greeting = "Good Evening!";
        else greeting = "Good Night!";

        greetingText.setText(greeting);

        FirebaseUser user = auth.getCurrentUser();
        if (user != null && user.getDisplayName() != null) {
            userName.setText(user.getDisplayName());
        } else if (user != null && user.getEmail() != null) {
            String email = user.getEmail();
            userName.setText(email.split("@")[0]);
        } else {
            String savedName = getSharedPreferences("FamilyWalletPrefs", MODE_PRIVATE)
                    .getString("username", "User");
            userName.setText(savedName);
        }
    }

    private void setupClickListeners() {
        // Profile image click
        profileImage.setOnClickListener(v -> {
            startActivity(new Intent(MainActivity.this, ProfileActivity.class));
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
        });

        // Menu more click
        menuMore.setOnClickListener(v -> showMoreOptionsMenu(v));

        // Quick actions
        actionCalendar.setOnClickListener(v -> {
            startActivity(new Intent(MainActivity.this, CalendarActivity.class));
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
        });

        actionAddIncome.setOnClickListener(v -> {
            startActivity(new Intent(MainActivity.this, AddIncomeActivity.class));
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
        });

        actionAddExpense.setOnClickListener(v -> {
            startActivity(new Intent(MainActivity.this, AddExpenseActivity.class));
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
        });

        actionCategories.setOnClickListener(v -> {
            startActivity(new Intent(MainActivity.this, CategoriesActivity.class));
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
        });

        actionStatistics.setOnClickListener(v -> {
            startActivity(new Intent(MainActivity.this, StatisticsActivity.class));
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
        });

        actionReports.setOnClickListener(v -> {
            startActivity(new Intent(MainActivity.this, ReportsActivity.class));
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
        });

        viewAllText.setOnClickListener(v ->
                Toast.makeText(this, "View All Transactions", Toast.LENGTH_SHORT).show());

        addFirstButton.setOnClickListener(v -> {
            startActivity(new Intent(MainActivity.this, AddExpenseActivity.class));
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
        });
    }

    private void showMoreOptionsMenu(View view) {
        PopupMenu popupMenu = new PopupMenu(this, view);
        popupMenu.getMenuInflater().inflate(R.menu.main_menu, popupMenu.getMenu());

        popupMenu.setOnMenuItemClickListener(item -> {
            int id = item.getItemId();

            if (id == R.id.menu_profile) {
                startActivity(new Intent(MainActivity.this, ProfileActivity.class));
                return true;
            } else if (id == R.id.menu_schedule_payment) {
                startActivity(new Intent(MainActivity.this, SchedulePaymentActivity.class));
                return true;

            } else if (id == R.id.menu_settings) {
                startActivity(new Intent(MainActivity.this, AccountSettingsActivity.class));
                return true;
            } else if (id == R.id.menu_suggestions) {
                startActivity(new Intent(MainActivity.this, SuggestionsActivity.class));
                return true;
            } else if (id == R.id.menu_loans) {
                startActivity(new Intent(MainActivity.this, LoansActivity.class));
                return true;
            } else if (id == R.id.menu_terms_privacy) {
                startActivity(new Intent(MainActivity.this, TermsPrivacyActivity.class));
                return true;
            }
            return false;
        });

        popupMenu.show();
    }

    private void setupRecyclerView() {
        recentTransactionsList.setLayoutManager(new LinearLayoutManager(this));
        transactionList = new ArrayList<>();
        transactionAdapter = new TransactionAdapter(this, transactionList);
        recentTransactionsList.setAdapter(transactionAdapter);

        transactionAdapter.setOnItemClickListener(position ->
                Toast.makeText(this,
                        transactionList.get(position).getTitle(),
                        Toast.LENGTH_SHORT).show());
    }

    private void loadData() {
        FirebaseUser currentUser = auth.getCurrentUser();

        if (currentUser == null) {
            showDefaultData();
            return;
        }

        String userId = currentUser.getUid();

        // Load all data
        loadAllData(userId);
    }

    private void loadAllData(String userId) {
        // Load total balance, monthly income and monthly expense separately
        loadTotalBalance(userId);
        loadMonthlyIncome(userId);
        loadMonthlyExpense(userId);
        loadRecentTransactions(userId);
    }

    private void loadTotalBalance(String userId) {
        // Calculate total balance by fetching all incomes and expenses and calculating difference
        double[] totalIncome = {0.0};
        double[] totalExpense = {0.0};

        // Get total income
        db.collection("users")
                .document(userId)
                .collection("incomes")
                .get()
                .addOnSuccessListener(incomeSnapshots -> {
                    totalIncome[0] = 0.0;
                    for (QueryDocumentSnapshot document : incomeSnapshots) {
                        Double amount = document.getDouble("amount");
                        if (amount != null) {
                            totalIncome[0] += amount;
                        }
                    }

                    // Now get total expense
                    db.collection("users")
                            .document(userId)
                            .collection("expenses")
                            .get()
                            .addOnSuccessListener(expenseSnapshots -> {
                                totalExpense[0] = 0.0;
                                for (QueryDocumentSnapshot document : expenseSnapshots) {
                                    Double amount = document.getDouble("amount");
                                    if (amount != null) {
                                        totalExpense[0] += amount;
                                    }
                                }

                                // Calculate total balance
                                double balance = totalIncome[0] - totalExpense[0];

                                // Format total balance
                                String balanceText;
                                if (balance >= 0) {
                                    balanceText = "₹ " + String.format(Locale.getDefault(), "%,.2f", balance);
                                    totalBalance.setTextColor(ContextCompat.getColor(MainActivity.this, R.color.green));
                                } else {
                                    balanceText = "-₹ " + String.format(Locale.getDefault(), "%,.2f", Math.abs(balance));
                                    totalBalance.setTextColor(ContextCompat.getColor(MainActivity.this, R.color.red));
                                }
                                totalBalance.setText(balanceText);

                            })
                            .addOnFailureListener(e -> {
                                // Fallback: try to get from user document
                                loadBalanceFromUserDocument(userId);
                            });
                })
                .addOnFailureListener(e -> {
                    // Fallback: try to get from user document
                    loadBalanceFromUserDocument(userId);
                });
    }

    private void loadBalanceFromUserDocument(String userId) {
        // Try to get totalBalance from user document (in case it's stored there)
        db.collection("users")
                .document(userId)
                .get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (documentSnapshot.exists()) {
                        double balance = 0.0;

                        // Try to get totalBalance field first
                        if (documentSnapshot.contains("totalBalance")) {
                            balance = documentSnapshot.getDouble("totalBalance");
                        }
                        // If totalBalance doesn't exist, calculate it from totalIncome and totalExpense
                        else if (documentSnapshot.contains("totalIncome") && documentSnapshot.contains("totalExpense")) {
                            double totalIncome = documentSnapshot.getDouble("totalIncome");
                            double totalExpense = documentSnapshot.getDouble("totalExpense");
                            balance = totalIncome - totalExpense;
                        }

                        // Format total balance
                        String balanceText;
                        if (balance >= 0) {
                            balanceText = "₹ " + String.format(Locale.getDefault(), "%,.2f", balance);
                            totalBalance.setTextColor(ContextCompat.getColor(this, R.color.green));
                        } else {
                            balanceText = "-₹ " + String.format(Locale.getDefault(), "%,.2f", Math.abs(balance));
                            totalBalance.setTextColor(ContextCompat.getColor(this, R.color.red));
                        }
                        totalBalance.setText(balanceText);

                    } else {
                        totalBalance.setText("₹ 0.00");
                        totalBalance.setTextColor(ContextCompat.getColor(this, R.color.green));
                    }
                })
                .addOnFailureListener(e -> {
                    totalBalance.setText("₹ 0.00");
                    totalBalance.setTextColor(ContextCompat.getColor(this, R.color.green));
                });
    }

    private void loadMonthlyIncome(String userId) {
        // Calculate monthly income for current month only
        Calendar calendar = Calendar.getInstance();
        int currentMonth = calendar.get(Calendar.MONTH) + 1;
        int currentYear = calendar.get(Calendar.YEAR);

        db.collection("users")
                .document(userId)
                .collection("incomes")
                .whereEqualTo("month", currentMonth)
                .whereEqualTo("year", currentYear)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    double monthlyIncomeTotal = 0.0;

                    for (QueryDocumentSnapshot document : queryDocumentSnapshots) {
                        if (document.contains("amount")) {
                            Double amount = document.getDouble("amount");
                            if (amount != null) {
                                monthlyIncomeTotal += amount;
                            }
                        }
                    }

                    // Format monthly income with comma
                    String monthlyIncomeText = "₹ " + String.format(Locale.getDefault(), "%,.2f", monthlyIncomeTotal);
                    monthlyIncome.setText(monthlyIncomeText);

                })
                .addOnFailureListener(e -> {
                    monthlyIncome.setText("₹ 0.00");
                });
    }

    private void loadMonthlyExpense(String userId) {
        // Calculate monthly expense for current month only
        Calendar calendar = Calendar.getInstance();
        int currentMonth = calendar.get(Calendar.MONTH) + 1;
        int currentYear = calendar.get(Calendar.YEAR);

        db.collection("users")
                .document(userId)
                .collection("expenses")
                .whereEqualTo("month", currentMonth)
                .whereEqualTo("year", currentYear)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    double monthlyExpenseTotal = 0.0;

                    for (QueryDocumentSnapshot document : queryDocumentSnapshots) {
                        if (document.contains("amount")) {
                            Double amount = document.getDouble("amount");
                            if (amount != null) {
                                monthlyExpenseTotal += amount;
                            }
                        }
                    }

                    // Format monthly expense with comma
                    String monthlyExpenseText = "₹ " + String.format(Locale.getDefault(), "%,.2f", monthlyExpenseTotal);
                    monthlyExpense.setText(monthlyExpenseText);

                })
                .addOnFailureListener(e -> {
                    monthlyExpense.setText("₹ 0.00");
                });
    }

    private void loadRecentTransactions(String userId) {
        List<TransactionItem> allTransactions = new ArrayList<>();

        // Load incomes from BOTH collections (main and user's)
        loadIncomesFromAllSources(userId, allTransactions);
    }

    private void loadIncomesFromAllSources(String userId, List<TransactionItem> allTransactions) {
        // Try user's incomes collection first
        db.collection("users")
                .document(userId)
                .collection("incomes")
                .orderBy("timestamp", Query.Direction.DESCENDING)
                .limit(10)
                .get()
                .addOnSuccessListener(userIncomes -> {
                    if (!userIncomes.isEmpty()) {
                        // Found incomes in user's collection
                        processIncomes(userIncomes, allTransactions);
                    } else {
                        // Try main incomes collection as fallback
                        db.collection("incomes")
                                .whereEqualTo("userId", userId)
                                .orderBy("timestamp", Query.Direction.DESCENDING)
                                .limit(10)
                                .get()
                                .addOnSuccessListener(mainIncomes -> {
                                    processIncomes(mainIncomes, allTransactions);
                                })
                                .addOnFailureListener(e -> {
                                    // Continue with expenses even if incomes fail
                                    loadExpensesFromAllSources(userId, allTransactions);
                                });
                    }

                    // Load expenses in parallel
                    loadExpensesFromAllSources(userId, allTransactions);
                })
                .addOnFailureListener(e -> {
                    // Try main incomes collection on error
                    db.collection("incomes")
                            .whereEqualTo("userId", userId)
                            .orderBy("timestamp", Query.Direction.DESCENDING)
                            .limit(10)
                            .get()
                            .addOnSuccessListener(mainIncomes -> {
                                processIncomes(mainIncomes, allTransactions);
                                loadExpensesFromAllSources(userId, allTransactions);
                            })
                            .addOnFailureListener(e2 -> {
                                loadExpensesFromAllSources(userId, allTransactions);
                            });
                });
    }

    private void loadExpensesFromAllSources(String userId, List<TransactionItem> allTransactions) {
        // Try user's expenses collection first
        db.collection("users")
                .document(userId)
                .collection("expenses")
                .orderBy("timestamp", Query.Direction.DESCENDING)
                .limit(10)
                .get()
                .addOnSuccessListener(userExpenses -> {
                    if (!userExpenses.isEmpty()) {
                        // Found expenses in user's collection
                        processExpenses(userExpenses, allTransactions);
                    } else {
                        // Try main expenses collection as fallback
                        db.collection("expenses")
                                .whereEqualTo("userId", userId)
                                .orderBy("timestamp", Query.Direction.DESCENDING)
                                .limit(10)
                                .get()
                                .addOnSuccessListener(mainExpenses -> {
                                    processExpenses(mainExpenses, allTransactions);
                                    updateTransactionList(allTransactions);
                                })
                                .addOnFailureListener(e -> {
                                    updateTransactionList(allTransactions);
                                });
                    }
                    updateTransactionList(allTransactions);
                })
                .addOnFailureListener(e -> {
                    // Try main expenses collection on error
                    db.collection("expenses")
                            .whereEqualTo("userId", userId)
                            .orderBy("timestamp", Query.Direction.DESCENDING)
                            .limit(10)
                            .get()
                            .addOnSuccessListener(mainExpenses -> {
                                processExpenses(mainExpenses, allTransactions);
                                updateTransactionList(allTransactions);
                            })
                            .addOnFailureListener(e2 -> {
                                updateTransactionList(allTransactions);
                            });
                });
    }

    private void processIncomes(com.google.firebase.firestore.QuerySnapshot incomeSnapshots, List<TransactionItem> allTransactions) {
        for (QueryDocumentSnapshot document : incomeSnapshots) {
            try {
                String id = document.getId();
                String title = document.getString("description");
                String amount = document.getString("formattedAmount");
                Long timestamp = document.getLong("timestamp");
                String source = document.getString("source");
                String dateString = document.getString("date");

                if (title == null || title.isEmpty()) {
                    title = source != null ? source : "Income";
                }

                if (amount == null || amount.isEmpty()) {
                    Double amt = document.getDouble("amount");
                    amount = amt != null ? "₹ " + String.format(Locale.getDefault(), "%,.2f", amt) : "₹ 0";
                }

                String date = getRelativeDate(timestamp);
                if (date == null && dateString != null) {
                    date = dateString;
                }

                allTransactions.add(new TransactionItem(
                        id,
                        title,
                        source != null ? source : "Income",
                        amount,
                        "Income",
                        date != null ? date : "Today",
                        R.drawable.ic_salary,
                        timestamp != null ? timestamp : System.currentTimeMillis()
                ));

            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }

    private void processExpenses(com.google.firebase.firestore.QuerySnapshot expenseSnapshots, List<TransactionItem> allTransactions) {
        for (QueryDocumentSnapshot document : expenseSnapshots) {
            try {
                String id = document.getId();
                String title = document.getString("description");
                String amount = document.getString("formattedAmount");
                Long timestamp = document.getLong("timestamp");
                String category = document.getString("category");
                String dateString = document.getString("date");

                if (title == null || title.isEmpty()) {
                    title = category != null ? category : "Expense";
                }

                if (amount == null || amount.isEmpty()) {
                    Double amt = document.getDouble("amount");
                    amount = amt != null ? "₹ " + String.format(Locale.getDefault(), "%,.2f", amt) : "₹ 0";
                }

                String date = getRelativeDate(timestamp);
                if (date == null && dateString != null) {
                    date = dateString;
                }

                allTransactions.add(new TransactionItem(
                        id,
                        title,
                        category != null ? category : "Expense",
                        amount,
                        "Expense",
                        date != null ? date : "Today",
                        getExpenseIcon(category),
                        timestamp != null ? timestamp : System.currentTimeMillis()
                ));

            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }

    private void updateTransactionList(List<TransactionItem> allTransactions) {
        // Sort by timestamp (newest first)
        Collections.sort(allTransactions, (t1, t2) ->
                Long.compare(t2.timestamp, t1.timestamp));

        // Convert to Transaction objects and keep only 5 most recent
        transactionList.clear();
        int count = Math.min(allTransactions.size(), 5);
        for (int i = 0; i < count; i++) {
            TransactionItem item = allTransactions.get(i);
            transactionList.add(new Transaction(
                    item.title,
                    item.description,
                    item.amount,
                    item.type,
                    item.date,
                    item.iconResId
            ));
        }

        if (transactionList.isEmpty()) {
            loadDemoTransactions();
        }

        runOnUiThread(() -> {
            transactionAdapter.notifyDataSetChanged();
            updateEmptyState();
        });
    }

    private String getRelativeDate(Long timestamp) {
        if (timestamp == null) return "Today";

        try {
            long now = System.currentTimeMillis();
            long diff = now - timestamp;

            // Convert to seconds
            long seconds = diff / 1000;
            long minutes = seconds / 60;
            long hours = minutes / 60;
            long days = hours / 24;

            if (days == 0) {
                if (hours == 0) {
                    if (minutes == 0) return "Just now";
                    return minutes + " min ago";
                }
                return hours + " hours ago";
            } else if (days == 1) {
                return "Yesterday";
            } else if (days < 7) {
                return days + " days ago";
            } else if (days < 30) {
                long weeks = days / 7;
                return weeks + " weeks ago";
            } else {
                // Format full date
                Date date = new Date(timestamp);
                return dateFormat.format(date);
            }
        } catch (Exception e) {
            return "Today";
        }
    }

    private int getExpenseIcon(String category) {
        if (category == null) return R.drawable.ic_food;

        // Map categories to icons - COMPLETE LIST
        switch (category) {
            case "Food & Dining":
            case "Groceries":
                return R.drawable.ic_food;
            case "Shopping":
                return R.drawable.ic_shopping;
            case "Transportation":
                return R.drawable.ic_transport;
            case "Entertainment":
                return R.drawable.ic_entertainment;
            case "Healthcare":
                return R.drawable.ic_healthcare;
            case "Education":
                return R.drawable.ic_education;
            case "Home Maintenance":
                return R.drawable.ic_home;
            case "Personal Care":
                return R.drawable.ic_personal_care;
            case "Travel":
                return R.drawable.ic_travel;
            default:
                return R.drawable.ic_food; // ALWAYS return valid drawable
        }
    }

    private void loadDemoTransactions() {
        transactionList.clear();
        transactionList.add(new Transaction("No transactions yet", "Add your first income or expense", "₹ 0", "Income", "Today", R.drawable.ic_salary));
    }

    private void showDefaultData() {
        totalBalance.setText("₹ 0.00");
        totalBalance.setTextColor(ContextCompat.getColor(this, R.color.green));
        monthlyIncome.setText("₹ 0.00");
        monthlyExpense.setText("₹ 0.00");

        if (transactionList.isEmpty()) {
            loadDemoTransactions();
        }

        updateEmptyState();
    }

    private void updateEmptyState() {
        if (transactionList.isEmpty() ||
                (transactionList.size() == 1 && transactionList.get(0).getTitle().equals("No transactions yet"))) {
            emptyState.setVisibility(View.VISIBLE);
            recentTransactionsList.setVisibility(View.GONE);
        } else {
            emptyState.setVisibility(View.GONE);
            recentTransactionsList.setVisibility(View.VISIBLE);
        }
    }

    // Helper class for sorting transactions
    private static class TransactionItem {
        String id;
        String title;
        String description;
        String amount;
        String type;
        String date;
        int iconResId;
        long timestamp;

        TransactionItem(String id, String title, String description, String amount,
                        String type, String date, int iconResId, long timestamp) {
            this.id = id;
            this.title = title;
            this.description = description;
            this.amount = amount;
            this.type = type;
            this.date = date;
            this.iconResId = iconResId;
            this.timestamp = timestamp;
        }
    }

    // ================= MODEL =================
    public static class Transaction {
        private String title, description, amount, type, date;
        private int iconResId;

        public Transaction(String title, String description, String amount, String type, String date, int iconResId) {
            this.title = title;
            this.description = description;
            this.amount = amount;
            this.type = type;
            this.date = date;
            this.iconResId = iconResId;
        }

        public String getTitle() { return title; }
        public String getDescription() { return description; }
        public String getAmount() { return amount; }
        public String getType() { return type; }
        public String getDate() { return date; }
        public int getIconResId() { return iconResId; }
    }

    // ================= ADAPTER =================
    public static class TransactionAdapter extends RecyclerView.Adapter<TransactionAdapter.ViewHolder> {

        public interface OnItemClickListener {
            void onItemClick(int position);
        }

        private final List<Transaction> list;
        private final android.content.Context context;
        private OnItemClickListener listener;

        public TransactionAdapter(android.content.Context context, List<Transaction> list) {
            this.context = context;
            this.list = list;
        }

        public void setOnItemClickListener(OnItemClickListener listener) {
            this.listener = listener;
        }

        @Override
        public ViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_transaction, parent, false);
            return new ViewHolder(v);
        }

        @Override
        public void onBindViewHolder(ViewHolder h, int pos) {
            Transaction t = list.get(pos);

            h.title.setText(t.getTitle());
            h.desc.setText(t.getDescription());
            h.amount.setText(t.getAmount());
            h.date.setText(t.getDate());

            // Set icon with error handling
            try {
                int iconResId = t.getIconResId();
                if (iconResId != 0) {
                    h.icon.setImageResource(iconResId);
                } else {
                    // Set default icon based on type
                    h.icon.setImageResource(
                            "Income".equals(t.getType()) ? R.drawable.ic_salary : R.drawable.ic_food
                    );
                }
            } catch (Exception e) {
                // Fallback to default icon
                h.icon.setImageResource(
                        "Income".equals(t.getType()) ? R.drawable.ic_salary : R.drawable.ic_food
                );
            }

            // Set text color based on transaction type
            int colorResId;
            try {
                if ("Income".equals(t.getType())) {
                    colorResId = R.color.green;
                    if (colorResId == 0) colorResId = android.R.color.holo_green_dark;
                } else {
                    colorResId = R.color.red;
                    if (colorResId == 0) colorResId = android.R.color.holo_red_dark;
                }
            } catch (Exception e) {
                colorResId = "Income".equals(t.getType()) ?
                        android.R.color.holo_green_dark :
                        android.R.color.holo_red_dark;
            }

            h.amount.setTextColor(ContextCompat.getColor(context, colorResId));

            h.itemView.setOnClickListener(v -> {
                if (listener != null) listener.onItemClick(pos);
            });
        }

        @Override
        public int getItemCount() {
            return list.size();
        }

        static class ViewHolder extends RecyclerView.ViewHolder {
            ImageView icon;
            TextView title, desc, amount, date;

            ViewHolder(View v) {
                super(v);
                icon = v.findViewById(R.id.transaction_icon);
                title = v.findViewById(R.id.transaction_title);
                desc = v.findViewById(R.id.transaction_description);
                amount = v.findViewById(R.id.transaction_amount);
                date = v.findViewById(R.id.transaction_date);
            }
        }
    }
}
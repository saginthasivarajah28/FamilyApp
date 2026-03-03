package com.example.family_wallet;

import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class CalendarActivity extends BaseActivity {

    // Views from XML
    private ImageView backBtn, prevMonthBtn, nextMonthBtn;
    private TextView todayText, monthYearText, selectedDateText;
    private TextView totalIncomeText, totalExpenseText;
    private MaterialButton addTransactionBtn, todayBtn, addTransactionEmptyBtn;
    private RecyclerView calendarGrid, transactionList;
    private LinearLayout emptyState;

    // Variables
    private Calendar currentCalendar;
    private Calendar selectedCalendar;
    private CalendarAdapter calendarAdapter;
    private TransactionAdapter transactionAdapter;
    private List<CalendarDay> calendarDayList = new ArrayList<>();
    private List<Transaction> transactionDataList = new ArrayList<>();

    // Firebase
    private FirebaseFirestore db;
    private FirebaseAuth auth;
    private FirebaseUser currentUser;

    // Data storage
    private final Map<String, List<Transaction>> transactionsByDate = new HashMap<>();

    // Date formatters
    private final SimpleDateFormat monthYearFormat =
            new SimpleDateFormat("MMMM yyyy", Locale.getDefault());
    private final SimpleDateFormat fullDateFormat =
            new SimpleDateFormat("EEEE, MMMM d, yyyy", Locale.getDefault());
    private final SimpleDateFormat todayFormat =
            new SimpleDateFormat("EEEE, MMMM d", Locale.getDefault());
    private final SimpleDateFormat storageDateFormat =
            new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
    private final SimpleDateFormat monthFormat =
            new SimpleDateFormat("MMMM yyyy", Locale.getDefault());
    private final SimpleDateFormat dialogDateFormat =
            new SimpleDateFormat("dd MMMM yyyy", Locale.getDefault());
    private final SimpleDateFormat dateFormat = new SimpleDateFormat("dd MMM yyyy", Locale.getDefault());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_calendar);

        // Initialize Firebase
        auth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();
        currentUser = auth.getCurrentUser();

        initializeViews();
        setupCurrentDate();
        setupCalendarGrid();
        setupTransactionList();
        setupClickListeners();
        updateCalendar();
        loadTransactionsForMonth();
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadTransactionsForMonth();
    }

    private void initializeViews() {
        // Header views
        backBtn = findViewById(R.id.back_btn);
        addTransactionBtn = findViewById(R.id.add_transaction_btn);

        // Date views
        todayText = findViewById(R.id.today_text);
        monthYearText = findViewById(R.id.month_year_text);
        selectedDateText = findViewById(R.id.selected_date_text);

        // Calendar navigation
        prevMonthBtn = findViewById(R.id.prev_month_btn);
        nextMonthBtn = findViewById(R.id.next_month_btn);
        todayBtn = findViewById(R.id.today_btn);

        // Summary views
        totalIncomeText = findViewById(R.id.total_income_text);
        totalExpenseText = findViewById(R.id.total_expense_text);

        // RecyclerViews
        calendarGrid = findViewById(R.id.calendar_grid);
        transactionList = findViewById(R.id.transaction_list);

        // Empty state
        emptyState = findViewById(R.id.empty_state);
        addTransactionEmptyBtn = findViewById(R.id.add_transaction_empty_btn);
    }

    private void setupCurrentDate() {
        currentCalendar = Calendar.getInstance();
        selectedCalendar = Calendar.getInstance();

        // Update today text
        todayText.setText("Today is " + todayFormat.format(new Date()));

        // Update selected date text
        updateSelectedDateText();
    }

    private void setupCalendarGrid() {
        calendarAdapter = new CalendarAdapter(calendarDayList);
        GridLayoutManager layoutManager = new GridLayoutManager(this, 7);
        calendarGrid.setLayoutManager(layoutManager);
        calendarGrid.setAdapter(calendarAdapter);

        calendarAdapter.setOnItemClickListener(position -> {
            CalendarDay day = calendarDayList.get(position);
            if (day.getDayValue() > 0) {
                // Update selected calendar to this day
                selectedCalendar.set(
                        currentCalendar.get(Calendar.YEAR),
                        currentCalendar.get(Calendar.MONTH),
                        day.getDayValue()
                );

                // Update UI
                updateSelectedDateText();
                updateCalendar(); // Refresh calendar to update selection
                loadTransactionsForSelectedDate(); // Load transactions for selected date
            }
        });
    }

    private void setupTransactionList() {
        transactionAdapter = new TransactionAdapter(this, transactionDataList);
        LinearLayoutManager layoutManager = new LinearLayoutManager(this);
        transactionList.setLayoutManager(layoutManager);
        transactionList.setAdapter(transactionAdapter);
    }

    private void setupClickListeners() {
        // Back button
        backBtn.setOnClickListener(v -> finish());

        // Add transaction buttons - redirect to AddIncome or AddExpense activity
        addTransactionBtn.setOnClickListener(v -> showTransactionTypeDialog());
        addTransactionEmptyBtn.setOnClickListener(v -> showTransactionTypeDialog());

        // Month navigation
        prevMonthBtn.setOnClickListener(v -> {
            currentCalendar.add(Calendar.MONTH, -1);
            updateCalendar();
            loadTransactionsForMonth();
        });

        nextMonthBtn.setOnClickListener(v -> {
            currentCalendar.add(Calendar.MONTH, 1);
            updateCalendar();
            loadTransactionsForMonth();
        });

        // Today button
        todayBtn.setOnClickListener(v -> {
            currentCalendar.setTime(new Date());
            selectedCalendar.setTime(new Date());
            updateCalendar();
            updateSelectedDateText();
            loadTransactionsForMonth();
        });
    }

    private void showTransactionTypeDialog() {
        BottomSheetDialog dialog = new BottomSheetDialog(this);
        View view = LayoutInflater.from(this)
                .inflate(R.layout.dialog_transaction_type, null);

        MaterialButton incomeBtn = view.findViewById(R.id.income_button);
        MaterialButton expenseBtn = view.findViewById(R.id.expense_button);
        MaterialButton loanBtn = view.findViewById(R.id.loan_button);
        TextView closeBtn = view.findViewById(R.id.close_button);

        incomeBtn.setOnClickListener(v -> {
            dialog.dismiss();
            Intent incomeIntent = new Intent(CalendarActivity.this, AddIncomeActivity.class);
            startActivity(incomeIntent);
        });

        expenseBtn.setOnClickListener(v -> {
            dialog.dismiss();
            Intent expenseIntent = new Intent(CalendarActivity.this, AddExpenseActivity.class);
            startActivity(expenseIntent);
        });

        loanBtn.setOnClickListener(v -> {
            dialog.dismiss();
            Intent loanIntent = new Intent(CalendarActivity.this, LoansActivity.class);
            startActivity(loanIntent);
        });

        closeBtn.setOnClickListener(v -> dialog.dismiss());

        dialog.setContentView(view);
        dialog.show();
    }

    private void updateCalendar() {
        calendarDayList.clear();

        // Get current month/year
        int year = currentCalendar.get(Calendar.YEAR);
        int month = currentCalendar.get(Calendar.MONTH);

        // Update month/year text
        currentCalendar.set(Calendar.DAY_OF_MONTH, 1);
        monthYearText.setText(monthYearFormat.format(currentCalendar.getTime()));

        // Get first day of month
        Calendar firstDay = (Calendar) currentCalendar.clone();
        firstDay.set(Calendar.DAY_OF_MONTH, 1);
        int firstDayOfWeek = firstDay.get(Calendar.DAY_OF_WEEK);

        // Calculate empty days
        int emptyDays = firstDayOfWeek - Calendar.SUNDAY;

        // Get days in month
        int daysInMonth = currentCalendar.getActualMaximum(Calendar.DAY_OF_MONTH);

        // Get today's date for comparison
        Calendar today = Calendar.getInstance();
        int todayYear = today.get(Calendar.YEAR);
        int todayMonth = today.get(Calendar.MONTH);
        int todayDay = today.get(Calendar.DAY_OF_MONTH);

        // Add empty days for alignment before first day of month
        for (int i = 0; i < emptyDays; i++) {
            calendarDayList.add(new CalendarDay(0, false, false, false));
        }

        // Add actual days of the month
        for (int day = 1; day <= daysInMonth; day++) {
            boolean isToday = (year == todayYear && month == todayMonth && day == todayDay);
            boolean isSelected = (year == selectedCalendar.get(Calendar.YEAR) &&
                    month == selectedCalendar.get(Calendar.MONTH) &&
                    day == selectedCalendar.get(Calendar.DAY_OF_MONTH));

            // Check if this date has transactions (including loans)
            Calendar dayCalendar = Calendar.getInstance();
            dayCalendar.set(year, month, day);
            String dateKey = storageDateFormat.format(dayCalendar.getTime());
            boolean hasTransactions = transactionsByDate.containsKey(dateKey) &&
                    !transactionsByDate.get(dateKey).isEmpty();

            calendarDayList.add(new CalendarDay(day, isToday, isSelected, hasTransactions));
        }

        // Always show 42 cells (6 weeks * 7 days)
        int totalCells = 42;
        int remainingCells = totalCells - calendarDayList.size();
        for (int i = 0; i < remainingCells; i++) {
            calendarDayList.add(new CalendarDay(0, false, false, false));
        }

        calendarAdapter.notifyDataSetChanged();
    }

    private void updateSelectedDateText() {
        selectedDateText.setText(fullDateFormat.format(selectedCalendar.getTime()));
    }

    private void loadTransactionsForMonth() {
        if (currentUser == null) {
            Toast.makeText(this, "User not logged in", Toast.LENGTH_SHORT).show();
            return;
        }

        String userId = currentUser.getUid();

        // Clear existing transactions
        transactionsByDate.clear();

        // Get the first and last day of the current month
        Calendar startCal = Calendar.getInstance();
        startCal.setTime(currentCalendar.getTime());
        startCal.set(Calendar.DAY_OF_MONTH, 1);
        String startDate = storageDateFormat.format(startCal.getTime());

        Calendar endCal = Calendar.getInstance();
        endCal.setTime(currentCalendar.getTime());
        endCal.set(Calendar.DAY_OF_MONTH, endCal.getActualMaximum(Calendar.DAY_OF_MONTH));
        String endDate = storageDateFormat.format(endCal.getTime());

        Log.d("CalendarActivity", "Loading transactions from " + startDate + " to " + endDate);

        // Load incomes for this month
        db.collection("users")
                .document(userId)
                .collection("incomes")
                .whereGreaterThanOrEqualTo("dbDate", startDate)
                .whereLessThanOrEqualTo("dbDate", endDate)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    for (QueryDocumentSnapshot document : queryDocumentSnapshots) {
                        try {
                            String date = document.getString("dbDate");
                            if (date != null) {
                                // Get transaction details
                                String description = document.getString("description");
                                String source = document.getString("source");
                                Double amount = document.getDouble("amount");
                                String formattedAmount = document.getString("formattedAmount");
                                String formattedDate = document.getString("date");

                                if (description == null || description.isEmpty()) {
                                    description = source != null ? source : "Income";
                                }

                                if (formattedAmount == null && amount != null) {
                                    formattedAmount = "₹ " + String.format(Locale.getDefault(), "%,.2f", amount);
                                }

                                Transaction transaction = new Transaction(
                                        description,
                                        source != null ? source : "Income",
                                        formattedAmount != null ? formattedAmount : "₹ 0",
                                        "Income",
                                        formattedDate != null ? formattedDate : date,
                                        source != null ? source : "Income",
                                        R.drawable.ic_salary,
                                        amount != null ? amount : 0.0,
                                        System.currentTimeMillis()
                                );

                                if (!transactionsByDate.containsKey(date)) {
                                    transactionsByDate.put(date, new ArrayList<>());
                                }
                                transactionsByDate.get(date).add(transaction);
                            }
                        } catch (Exception e) {
                            e.printStackTrace();
                        }
                    }

                    // Now load expenses for this month
                    loadExpensesForMonth(userId, startDate, endDate);
                })
                .addOnFailureListener(e -> {
                    Log.e("CalendarActivity", "Error loading incomes: " + e.getMessage());
                    // Still try to load expenses
                    loadExpensesForMonth(userId, startDate, endDate);
                });
    }

    private void loadExpensesForMonth(String userId, String startDate, String endDate) {
        db.collection("users")
                .document(userId)
                .collection("expenses")
                .whereGreaterThanOrEqualTo("dbDate", startDate)
                .whereLessThanOrEqualTo("dbDate", endDate)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    for (QueryDocumentSnapshot document : queryDocumentSnapshots) {
                        try {
                            String date = document.getString("dbDate");
                            if (date != null) {
                                // Get transaction details
                                String description = document.getString("description");
                                String category = document.getString("category");
                                Double amount = document.getDouble("amount");
                                String formattedAmount = document.getString("formattedAmount");
                                String formattedDate = document.getString("date");

                                if (description == null || description.isEmpty()) {
                                    description = category != null ? category : "Expense";
                                }

                                if (formattedAmount == null && amount != null) {
                                    formattedAmount = "₹ " + String.format(Locale.getDefault(), "%,.2f", amount);
                                }

                                Transaction transaction = new Transaction(
                                        description,
                                        category != null ? category : "Expense",
                                        formattedAmount != null ? formattedAmount : "₹ 0",
                                        "Expense",
                                        formattedDate != null ? formattedDate : date,
                                        category != null ? category : "Expense",
                                        getIconForCategory(category),
                                        amount != null ? amount : 0.0,
                                        System.currentTimeMillis()
                                );

                                if (!transactionsByDate.containsKey(date)) {
                                    transactionsByDate.put(date, new ArrayList<>());
                                }
                                transactionsByDate.get(date).add(transaction);
                            }
                        } catch (Exception e) {
                            e.printStackTrace();
                        }
                    }

                    // Now load loans for this month
                    loadLoansForMonth(userId, startDate, endDate);
                })
                .addOnFailureListener(e -> {
                    Log.e("CalendarActivity", "Error loading expenses: " + e.getMessage());
                    // Still try to load loans
                    loadLoansForMonth(userId, startDate, endDate);
                });
    }

    private void loadLoansForMonth(String userId, String startDate, String endDate) {
        // Convert date strings to timestamps for loan query
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());

        try {
            Date start = sdf.parse(startDate);
            Date end = sdf.parse(endDate);

            if (start != null && end != null) {
                long startTimestamp = start.getTime();
                long endTimestamp = end.getTime();

                // Load loans within this date range
                db.collection("loans")
                        .whereEqualTo("userId", userId)
                        .whereGreaterThanOrEqualTo("date", startTimestamp)
                        .whereLessThanOrEqualTo("date", endTimestamp)
                        .get()
                        .addOnSuccessListener(queryDocumentSnapshots -> {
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
                                    String description = document.getString("description");

                                    if (date != null) {
                                        // Format date key
                                        Calendar loanDate = Calendar.getInstance();
                                        loanDate.setTimeInMillis(date);
                                        String dateKey = storageDateFormat.format(loanDate.getTime());

                                        // Create transaction for loan
                                        Transaction transaction = new Transaction(
                                                name,
                                                person != null ? person : "",
                                                "₹ " + String.format(Locale.getDefault(), "%,.0f", amount),
                                                "Loan",
                                                dateFormat.format(new Date(date)),
                                                type.equals("borrowed") ? "Borrowed" : "Lent",
                                                type.equals("borrowed") ? R.drawable.ic_borrow : R.drawable.ic_lend,
                                                amount != null ? amount : 0.0,
                                                date
                                        );

                                        if (!transactionsByDate.containsKey(dateKey)) {
                                            transactionsByDate.put(dateKey, new ArrayList<>());
                                        }
                                        transactionsByDate.get(dateKey).add(transaction);
                                    }
                                } catch (Exception e) {
                                    Log.e("CalendarActivity", "Error loading loan: " + e.getMessage());
                                }
                            }

                            // Update calendar with indicators
                            updateCalendar();
                            loadTransactionsForSelectedDate();
                        })
                        .addOnFailureListener(e -> {
                            Log.e("CalendarActivity", "Error loading loans: " + e.getMessage());
                            updateCalendar();
                            loadTransactionsForSelectedDate();
                        });
            }
        } catch (Exception e) {
            Log.e("CalendarActivity", "Error parsing dates: " + e.getMessage());
            updateCalendar();
            loadTransactionsForSelectedDate();
        }
    }

    private void loadTransactionsForSelectedDate() {
        transactionDataList.clear();

        String dateKey = storageDateFormat.format(selectedCalendar.getTime());
        Log.d("CalendarActivity", "Loading transactions for date: " + dateKey);

        if (transactionsByDate.containsKey(dateKey)) {
            transactionDataList.addAll(transactionsByDate.get(dateKey));
            Log.d("CalendarActivity", "Found " + transactionDataList.size() + " transactions");

            // Sort by timestamp (newest first)
            transactionDataList.sort((t1, t2) -> Long.compare(t2.getTimestamp(), t1.getTimestamp()));
        } else {
            Log.d("CalendarActivity", "No transactions found for this date");
        }

        transactionAdapter.notifyDataSetChanged();
        updateSummary();
        updateEmptyState();
    }

    private void updateSummary() {
        double totalIncome = 0;
        double totalExpense = 0;
        double totalLoan = 0;

        for (Transaction transaction : transactionDataList) {
            if ("Income".equals(transaction.getType())) {
                totalIncome += transaction.getAmountValue();
            } else if ("Expense".equals(transaction.getType())) {
                totalExpense += transaction.getAmountValue();
            } else if ("Loan".equals(transaction.getType())) {
                totalLoan += transaction.getAmountValue();
            }
        }

        // Format with Indian numbering system
        totalIncomeText.setText(String.format("₹ %,.0f", totalIncome));
        totalExpenseText.setText(String.format("₹ %,.0f", totalExpense));
    }

    private void updateEmptyState() {
        if (transactionDataList.isEmpty()) {
            emptyState.setVisibility(View.VISIBLE);
            transactionList.setVisibility(View.GONE);
        } else {
            emptyState.setVisibility(View.GONE);
            transactionList.setVisibility(View.VISIBLE);
        }
    }

    private int getIconForCategory(String category) {
        if (category == null) return R.drawable.ic_other;

        switch (category.toLowerCase()) {
            case "food & dining":
            case "food":
            case "groceries":
                return R.drawable.ic_food;
            case "shopping":
                return R.drawable.ic_shopping;
            case "transportation":
            case "transport":
                return R.drawable.ic_transport;
            case "entertainment":
                return R.drawable.ic_entertainment;
            case "bills & utilities":
            case "utilities":
                return R.drawable.ic_utilities;
            case "healthcare":
            case "health":
                return R.drawable.ic_healthcare;
            case "education":
                return R.drawable.ic_education;
            case "rent":
            case "home":
                return R.drawable.ic_home;
            case "salary":
                return R.drawable.ic_salary;
            case "freelance":
            case "investment":
                return R.drawable.ic_investment;
            default:
                return R.drawable.ic_other;
        }
    }

    // ================= CALENDAR DAY MODEL =================
    public static class CalendarDay {
        private int dayValue;
        private boolean isToday;
        private boolean isSelected;
        private boolean hasTransactions;

        public CalendarDay(int dayValue, boolean isToday, boolean isSelected, boolean hasTransactions) {
            this.dayValue = dayValue;
            this.isToday = isToday;
            this.isSelected = isSelected;
            this.hasTransactions = hasTransactions;
        }

        public int getDayValue() { return dayValue; }
        public boolean isToday() { return isToday; }
        public boolean isSelected() { return isSelected; }
        public boolean hasTransactions() { return hasTransactions; }
    }

    // ================= CALENDAR ADAPTER =================
    public class CalendarAdapter extends RecyclerView.Adapter<CalendarAdapter.ViewHolder> {

        public interface OnItemClickListener {
            void onItemClick(int position);
        }

        private final List<CalendarDay> dayList;
        private OnItemClickListener listener;

        public CalendarAdapter(List<CalendarDay> dayList) {
            this.dayList = dayList;
        }

        public void setOnItemClickListener(OnItemClickListener listener) {
            this.listener = listener;
        }

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_calendar_day, parent, false);
            return new ViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            CalendarDay day = dayList.get(position);

            if (day.getDayValue() > 0) {
                holder.dayText.setText(String.valueOf(day.getDayValue()));
                holder.dayText.setVisibility(View.VISIBLE);

                // Show transaction dot indicator
                holder.dotIndicator.setVisibility(day.hasTransactions() ? View.VISIBLE : View.GONE);

                // Set appearance based on state
                if (day.isSelected()) {
                    // Selected day
                    holder.dayLayout.setBackgroundResource(R.drawable.bg_selected_day);
                    holder.dayText.setTextColor(ContextCompat.getColor(CalendarActivity.this, android.R.color.white));
                } else if (day.isToday()) {
                    // Today but not selected
                    holder.dayLayout.setBackgroundResource(R.drawable.bg_today_day);
                    holder.dayText.setTextColor(ContextCompat.getColor(CalendarActivity.this, R.color.primary_color));
                } else {
                    // Normal day
                    holder.dayLayout.setBackgroundResource(0);
                    holder.dayText.setTextColor(ContextCompat.getColor(CalendarActivity.this, R.color.text_primary));
                }
            } else {
                // Empty cell
                holder.dayText.setText("");
                holder.dayText.setVisibility(View.VISIBLE);
                holder.dotIndicator.setVisibility(View.GONE);
                holder.dayLayout.setBackgroundResource(0);
            }

            holder.itemView.setOnClickListener(v -> {
                if (listener != null && day.getDayValue() > 0) {
                    listener.onItemClick(position);
                }
            });
        }

        @Override
        public int getItemCount() {
            return dayList.size();
        }

        static class ViewHolder extends RecyclerView.ViewHolder {
            TextView dayText;
            View dotIndicator;
            LinearLayout dayLayout;

            ViewHolder(View itemView) {
                super(itemView);
                dayText = itemView.findViewById(R.id.day_text);
                dotIndicator = itemView.findViewById(R.id.dot_indicator);
                dayLayout = itemView.findViewById(R.id.day_layout);
            }
        }
    }

    // ================= TRANSACTION MODEL =================
    public static class Transaction {
        private String id;
        private String title, description, amount, type, date, category;
        private int iconResId;
        private double amountValue;
        private long timestamp;

        public Transaction() {
            // Default constructor for Firebase
        }

        public Transaction(String title, String description, String amount, String type,
                           String date, String category, int iconResId, double amountValue, long timestamp) {
            this.title = title;
            this.description = description;
            this.amount = amount;
            this.type = type;
            this.date = date;
            this.category = category;
            this.iconResId = iconResId;
            this.amountValue = amountValue;
            this.timestamp = timestamp;
        }

        // Getters and Setters
        public String getId() { return id; }
        public void setId(String id) { this.id = id; }

        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }

        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }

        public String getAmount() { return amount; }
        public void setAmount(String amount) { this.amount = amount; }

        public String getType() { return type; }
        public void setType(String type) { this.type = type; }

        public String getDate() { return date; }
        public void setDate(String date) { this.date = date; }

        public String getCategory() { return category; }
        public void setCategory(String category) { this.category = category; }

        public int getIconResId() { return iconResId; }
        public void setIconResId(int iconResId) { this.iconResId = iconResId; }

        public double getAmountValue() { return amountValue; }
        public void setAmountValue(double amountValue) { this.amountValue = amountValue; }

        public long getTimestamp() { return timestamp; }
        public void setTimestamp(long timestamp) { this.timestamp = timestamp; }
    }

    // ================= TRANSACTION ADAPTER =================
    public static class TransactionAdapter extends RecyclerView.Adapter<TransactionAdapter.ViewHolder> {

        private final Context context;
        private final List<Transaction> transactionList;

        public TransactionAdapter(Context context, List<Transaction> transactionList) {
            this.context = context;
            this.transactionList = transactionList;
        }

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_transaction, parent, false);
            return new ViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            Transaction transaction = transactionList.get(position);

            holder.title.setText(transaction.getTitle());
            holder.desc.setText(transaction.getDescription());
            holder.amount.setText(transaction.getAmount());
            holder.date.setText(transaction.getDate());

            // Set icon
            if (transaction.getIconResId() != 0) {
                holder.icon.setImageResource(transaction.getIconResId());
            } else {
                holder.icon.setImageResource(R.drawable.ic_other);
            }

            // Set amount color based on type
            if ("Income".equals(transaction.getType())) {
                holder.amount.setTextColor(ContextCompat.getColor(context, R.color.green));
            } else if ("Loan".equals(transaction.getType())) {
                holder.amount.setTextColor(ContextCompat.getColor(context, R.color.orange));
            } else {
                holder.amount.setTextColor(ContextCompat.getColor(context, R.color.red));
            }

            // Add click listener
            holder.itemView.setOnClickListener(v -> {
                Toast.makeText(context, transaction.getTitle(), Toast.LENGTH_SHORT).show();
            });
        }

        @Override
        public int getItemCount() {
            return transactionList.size();
        }

        static class ViewHolder extends RecyclerView.ViewHolder {
            ImageView icon;
            TextView title, desc, amount, date;

            ViewHolder(View itemView) {
                super(itemView);
                icon = itemView.findViewById(R.id.transaction_icon);
                title = itemView.findViewById(R.id.transaction_title);
                desc = itemView.findViewById(R.id.transaction_description);
                amount = itemView.findViewById(R.id.transaction_amount);
                date = itemView.findViewById(R.id.transaction_date);
            }
        }
    }
}
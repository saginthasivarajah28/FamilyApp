package com.example.family_wallet;

import android.app.DatePickerDialog;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.FileProvider;

import com.google.android.material.button.MaterialButton;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.itextpdf.text.BaseColor;
import com.itextpdf.text.Document;
import com.itextpdf.text.DocumentException;
import com.itextpdf.text.Element;
import com.itextpdf.text.Font;
import com.itextpdf.text.FontFactory;
import com.itextpdf.text.Paragraph;
import com.itextpdf.text.Phrase;
import com.itextpdf.text.pdf.PdfPCell;
import com.itextpdf.text.pdf.PdfPTable;
import com.itextpdf.text.pdf.PdfWriter;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class ReportsActivity extends BaseActivity {

    // UI Components
    private ImageView backButton;
    private TextView titleText;
    private TextView fromDateText, toDateText;
    private LinearLayout dateRangeLayout;
    private MaterialButton generateReportButton, exportPdfButton, exportCsvButton;

    // Report items
    private LinearLayout reportItemsContainer;
    private TextView totalIncomeReport, totalExpenseReport, netBalanceReport;
    private TextView reportPeriodText;

    // Firebase
    private FirebaseFirestore db;
    private FirebaseAuth auth;
    private FirebaseUser currentUser;

    // Data
    private Calendar fromDate, toDate;
    private SimpleDateFormat displayDateFormat = new SimpleDateFormat("dd MMM yyyy", Locale.getDefault());
    private SimpleDateFormat dbDateFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
    private SimpleDateFormat firestoreDateFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());

    // Report data
    private List<ReportItem> reportItems = new ArrayList<>();
    private double totalIncome = 0;
    private double totalExpense = 0;
    private double netBalance = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_reports);

        // Initialize Firebase
        db = FirebaseFirestore.getInstance();
        auth = FirebaseAuth.getInstance();
        currentUser = auth.getCurrentUser();

        initializeViews();
        setupClickListeners();
        setupDefaultDates();

        // Load report for default period
        loadReportData();
    }

    private void initializeViews() {
        backButton = findViewById(R.id.back_button);
        titleText = findViewById(R.id.title_text);
        fromDateText = findViewById(R.id.from_date_text);
        toDateText = findViewById(R.id.to_date_text);
        dateRangeLayout = findViewById(R.id.date_range_layout);
        generateReportButton = findViewById(R.id.generate_report_button);
        exportPdfButton = findViewById(R.id.export_pdf_button);
        exportCsvButton = findViewById(R.id.export_csv_button);
        reportItemsContainer = findViewById(R.id.report_items_container);
        totalIncomeReport = findViewById(R.id.total_income_report);
        totalExpenseReport = findViewById(R.id.total_expense_report);
        netBalanceReport = findViewById(R.id.net_balance_report);
        reportPeriodText = findViewById(R.id.report_period_text);

        titleText.setText("Reports");
    }

    private void setupClickListeners() {
        // Back button
        backButton.setOnClickListener(v -> finish());

        // Date range selection
        dateRangeLayout.setOnClickListener(v -> showDateRangeDialog());

        // Generate report button
        generateReportButton.setOnClickListener(v -> {
            Toast.makeText(this, "Generating report for selected period", Toast.LENGTH_SHORT).show();
            loadReportData();
        });

        // Export PDF button
        exportPdfButton.setOnClickListener(v -> {
            if (!reportItems.isEmpty()) {
                generatePdfReport();
            } else {
                Toast.makeText(this, "Please generate report first", Toast.LENGTH_SHORT).show();
            }
        });

        // Export CSV button
        exportCsvButton.setOnClickListener(v -> {
            if (!reportItems.isEmpty()) {
                generateCsvReport();
            } else {
                Toast.makeText(this, "Please generate report first", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void setupDefaultDates() {
        fromDate = Calendar.getInstance();
        toDate = Calendar.getInstance();

        // Set from date to first day of current month
        fromDate.set(Calendar.DAY_OF_MONTH, 1);

        updateDateDisplay();
    }

    private void updateDateDisplay() {
        fromDateText.setText(displayDateFormat.format(fromDate.getTime()));
        toDateText.setText(displayDateFormat.format(toDate.getTime()));

        // Update report period text
        String period = displayDateFormat.format(fromDate.getTime()) + " - " + displayDateFormat.format(toDate.getTime());
        reportPeriodText.setText("Report Period: " + period);
    }

    private void showDateRangeDialog() {
        // Create a custom dialog for date range selection
        DatePickerDialog fromDatePicker = new DatePickerDialog(
                this,
                (view, year, month, dayOfMonth) -> {
                    fromDate.set(year, month, dayOfMonth);
                    // Show to date picker after from date is selected
                    showToDatePicker();
                },
                fromDate.get(Calendar.YEAR),
                fromDate.get(Calendar.MONTH),
                fromDate.get(Calendar.DAY_OF_MONTH)
        );
        fromDatePicker.setTitle("Select From Date");
        fromDatePicker.show();
    }

    private void showToDatePicker() {
        DatePickerDialog toDatePicker = new DatePickerDialog(
                this,
                (view, year, month, dayOfMonth) -> {
                    toDate.set(year, month, dayOfMonth);
                    updateDateDisplay();

                    // Validate dates
                    if (toDate.before(fromDate)) {
                        Toast.makeText(this, "End date cannot be before start date", Toast.LENGTH_SHORT).show();
                        toDate = (Calendar) fromDate.clone();
                        updateDateDisplay();
                    }
                },
                toDate.get(Calendar.YEAR),
                toDate.get(Calendar.MONTH),
                toDate.get(Calendar.DAY_OF_MONTH)
        );
        toDatePicker.setTitle("Select To Date");
        toDatePicker.show();
    }

    private void loadReportData() {
        if (currentUser == null) {
            Toast.makeText(this, "Please login first", Toast.LENGTH_SHORT).show();
            return;
        }

        // Clear previous data
        reportItems.clear();
        totalIncome = 0;
        totalExpense = 0;
        netBalance = 0;

        String userId = currentUser.getUid();
        String startDateStr = dbDateFormat.format(fromDate.getTime());
        String endDateStr = dbDateFormat.format(toDate.getTime());

        Toast.makeText(this, "Loading report data...", Toast.LENGTH_SHORT).show();

        // Load income transactions from user's incomes subcollection
        db.collection("users")
                .document(userId)
                .collection("incomes")
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    for (QueryDocumentSnapshot document : queryDocumentSnapshots) {
                        try {
                            String dateStr = document.getString("dbDate");
                            if (dateStr != null && isDateInRange(dateStr, startDateStr, endDateStr)) {
                                Double amount = document.getDouble("amount");
                                if (amount != null) {
                                    totalIncome += amount;
                                }
                            }
                        } catch (Exception e) {
                            e.printStackTrace();
                        }
                    }

                    // Now load expense transactions
                    db.collection("users")
                            .document(userId)
                            .collection("expenses")
                            .get()
                            .addOnSuccessListener(expenseSnapshots -> {
                                Map<String, Double> categoryTotals = new HashMap<>();

                                for (QueryDocumentSnapshot document : expenseSnapshots) {
                                    try {
                                        String dateStr = document.getString("dbDate");
                                        if (dateStr != null && isDateInRange(dateStr, startDateStr, endDateStr)) {
                                            Double amount = document.getDouble("amount");
                                            String category = document.getString("category");

                                            if (amount != null && category != null) {
                                                totalExpense += amount;

                                                // Sum by category
                                                double currentCategoryTotal = categoryTotals.getOrDefault(category, 0.0);
                                                categoryTotals.put(category, currentCategoryTotal + amount);
                                            }
                                        }
                                    } catch (Exception e) {
                                        e.printStackTrace();
                                    }
                                }

                                // Calculate net balance
                                netBalance = totalIncome - totalExpense;

                                // Prepare report items
                                for (Map.Entry<String, Double> entry : categoryTotals.entrySet()) {
                                    double amount = entry.getValue();
                                    double percentage = totalExpense > 0 ? (amount / totalExpense) * 100 : 0;
                                    reportItems.add(new ReportItem(
                                            entry.getKey(),
                                            String.format(Locale.getDefault(), "Rs %,.2f", amount),
                                            String.format(Locale.getDefault(), "%.1f%%", percentage)
                                    ));
                                }

                                // Sort report items by amount (descending)
                                reportItems.sort((item1, item2) -> {
                                    try {
                                        double amt1 = Double.parseDouble(item1.getAmount().replace("Rs", "").replace(",", "").trim());
                                        double amt2 = Double.parseDouble(item2.getAmount().replace("Rs", "").replace(",", "").trim());
                                        return Double.compare(amt2, amt1); // Descending order
                                    } catch (NumberFormatException e) {
                                        return 0;
                                    }
                                });

                                // Update UI
                                runOnUiThread(() -> {
                                    updateReportUI();
                                    Toast.makeText(ReportsActivity.this, "Report generated successfully", Toast.LENGTH_SHORT).show();
                                });
                            })
                            .addOnFailureListener(e -> {
                                runOnUiThread(() ->
                                        Toast.makeText(ReportsActivity.this, "Failed to load expenses: " + e.getMessage(), Toast.LENGTH_SHORT).show()
                                );
                            });
                })
                .addOnFailureListener(e -> {
                    runOnUiThread(() ->
                            Toast.makeText(ReportsActivity.this, "Failed to load income: " + e.getMessage(), Toast.LENGTH_SHORT).show()
                    );
                });
    }

    private boolean isDateInRange(String transactionDate, String startDate, String endDate) {
        try {
            Date transDate = dbDateFormat.parse(transactionDate);
            Date sDate = dbDateFormat.parse(startDate);
            Date eDate = dbDateFormat.parse(endDate);

            // Include both start and end dates
            return (transDate.equals(sDate) || transDate.after(sDate)) &&
                    (transDate.equals(eDate) || transDate.before(eDate));
        } catch (ParseException e) {
            e.printStackTrace();
            return false;
        }
    }

    private void updateReportUI() {
        // Clear previous items
        reportItemsContainer.removeAllViews();

        // Add report items to container
        for (ReportItem item : reportItems) {
            View itemView = getLayoutInflater().inflate(R.layout.item_report, reportItemsContainer, false);

            TextView categoryName = itemView.findViewById(R.id.category_name);
            TextView categoryAmount = itemView.findViewById(R.id.category_amount);
            TextView categoryPercentage = itemView.findViewById(R.id.category_percentage);
            View percentageBar = itemView.findViewById(R.id.percentage_bar);

            categoryName.setText(item.getCategory());
            categoryAmount.setText(item.getAmount());
            categoryPercentage.setText(item.getPercentage());

            // Set percentage bar width based on percentage
            try {
                float percentage = Float.parseFloat(item.getPercentage().replace("%", ""));
                LinearLayout.LayoutParams params = (LinearLayout.LayoutParams) percentageBar.getLayoutParams();
                params.width = (int) (percentage * 3); // Scale factor
                percentageBar.setLayoutParams(params);

                // Set color based on category
                int color = getCategoryColor(item.getCategory());
                percentageBar.setBackgroundColor(color);

            } catch (NumberFormatException e) {
                e.printStackTrace();
            }

            reportItemsContainer.addView(itemView);
        }

        // Update summary
        totalIncomeReport.setText(String.format(Locale.getDefault(), "Rs %,.2f", totalIncome));
        totalExpenseReport.setText(String.format(Locale.getDefault(), "Rs %,.2f", totalExpense));
        netBalanceReport.setText(String.format(Locale.getDefault(), "Rs %,.2f", netBalance));

        // Set net balance color
        if (netBalance >= 0) {
            netBalanceReport.setTextColor(getResources().getColor(android.R.color.holo_green_dark));
        } else {
            netBalanceReport.setTextColor(getResources().getColor(android.R.color.holo_red_dark));
        }
    }

    private int getCategoryColor(String category) {
        // Map categories to colors
        switch (category.toLowerCase()) {
            case "food & dining":
            case "food":
            case "groceries":
                return getResources().getColor(R.color.food_color);
            case "shopping":
            case "clothing":
                return getResources().getColor(R.color.shopping_color);
            case "transportation":
            case "transport":
            case "fuel":
                return getResources().getColor(R.color.transport_color);
            case "entertainment":
            case "movies":
            case "games":
                return getResources().getColor(R.color.entertainment_color);
            case "bills & utilities":
            case "bills":
            case "utilities":
            case "electricity":
            case "water":
                return getResources().getColor(R.color.utilities_color);
            case "healthcare":
            case "health":
            case "medical":
                return getResources().getColor(R.color.healthcare_color);
            case "education":
            case "tuition":
            case "books":
                return getResources().getColor(R.color.education_color);
            case "rent":
            case "mortgage":
            case "home":
                return getResources().getColor(R.color.home_color);
            case "salary":
            case "income":
                return getResources().getColor(R.color.income_color);
            case "home maintenance":
                return getResources().getColor(R.color.home_maintenance_color);
            case "personal care":
                return getResources().getColor(R.color.personal_care_color);
            case "travel":
                return getResources().getColor(R.color.travel_color);
            case "insurance":
                return getResources().getColor(R.color.insurance_color);
            case "taxes":
                return getResources().getColor(R.color.taxes_color);
            default:
                return getResources().getColor(R.color.primary_color);
        }
    }

    private void generatePdfReport() {
        try {
            // Create PDF document
            Document document = new Document();

            // Create file path
            String timeStamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(new Date());
            String fileName = "Financial_Report_" + timeStamp + ".pdf";
            File pdfFile = new File(getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS), fileName);

            PdfWriter.getInstance(document, new FileOutputStream(pdfFile));
            document.open();

            // Add title
            Font titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 20, BaseColor.BLACK);
            Paragraph title = new Paragraph("Financial Report", titleFont);
            title.setAlignment(Element.ALIGN_CENTER);
            title.setSpacingAfter(20);
            document.add(title);

            // Add period
            Font periodFont = FontFactory.getFont(FontFactory.HELVETICA, 12, BaseColor.DARK_GRAY);
            String periodText = reportPeriodText.getText().toString().replace("Report Period: ", "");
            Paragraph period = new Paragraph("Period: " + periodText, periodFont);
            period.setAlignment(Element.ALIGN_CENTER);
            period.setSpacingAfter(30);
            document.add(period);

            // Add summary table
            PdfPTable summaryTable = new PdfPTable(3);
            summaryTable.setWidthPercentage(100);
            summaryTable.setSpacingBefore(20);
            summaryTable.setSpacingAfter(30);

            // Table headers
            addTableHeader(summaryTable, "Total Income");
            addTableHeader(summaryTable, "Total Expense");
            addTableHeader(summaryTable, "Net Balance");

            // Table data
            addTableCell(summaryTable, totalIncomeReport.getText().toString());
            addTableCell(summaryTable, totalExpenseReport.getText().toString());
            addTableCell(summaryTable, netBalanceReport.getText().toString());

            document.add(summaryTable);

            // Add category breakdown section
            if (!reportItems.isEmpty()) {
                Font sectionFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 16, BaseColor.BLACK);
                Paragraph breakdown = new Paragraph("Expense Category Breakdown", sectionFont);
                breakdown.setSpacingBefore(20);
                breakdown.setSpacingAfter(15);
                document.add(breakdown);

                // Add category table
                PdfPTable categoryTable = new PdfPTable(3);
                categoryTable.setWidthPercentage(100);
                categoryTable.setSpacingBefore(10);

                // Category table headers
                addTableHeader(categoryTable, "Category");
                addTableHeader(categoryTable, "Amount");
                addTableHeader(categoryTable, "Percentage");

                // Add category data
                for (ReportItem item : reportItems) {
                    addTableCell(categoryTable, item.getCategory());
                    addTableCell(categoryTable, item.getAmount());
                    addTableCell(categoryTable, item.getPercentage());
                }

                document.add(categoryTable);
            }

            // Add user info
            Font infoFont = FontFactory.getFont(FontFactory.HELVETICA, 10, BaseColor.GRAY);
            Paragraph userInfo = new Paragraph("\n\nGenerated for: " +
                    (currentUser.getDisplayName() != null ? currentUser.getDisplayName() : currentUser.getEmail()),
                    infoFont);
            document.add(userInfo);

            // Add footer
            Font footerFont = FontFactory.getFont(FontFactory.HELVETICA_OBLIQUE, 10, BaseColor.GRAY);
            Paragraph footer = new Paragraph("Generated by Family Wallet App", footerFont);
            footer.setAlignment(Element.ALIGN_CENTER);
            footer.setSpacingBefore(20);
            document.add(footer);

            document.close();

            // Share the PDF file
            sharePdfFile(pdfFile);

            Toast.makeText(this, "PDF report generated successfully", Toast.LENGTH_SHORT).show();

        } catch (DocumentException | IOException e) {
            e.printStackTrace();
            Toast.makeText(this, "Failed to generate PDF: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private void addTableHeader(PdfPTable table, String header) {
        PdfPCell cell = new PdfPCell(new Phrase(header));
        cell.setBackgroundColor(BaseColor.LIGHT_GRAY);
        cell.setPadding(8);
        cell.setHorizontalAlignment(Element.ALIGN_CENTER);
        cell.setVerticalAlignment(Element.ALIGN_MIDDLE);
        table.addCell(cell);
    }

    private void addTableCell(PdfPTable table, String content) {
        PdfPCell cell = new PdfPCell(new Phrase(content));
        cell.setPadding(8);
        cell.setHorizontalAlignment(Element.ALIGN_CENTER);
        cell.setVerticalAlignment(Element.ALIGN_MIDDLE);
        table.addCell(cell);
    }

    private void sharePdfFile(File pdfFile) {
        Uri pdfUri = FileProvider.getUriForFile(this,
                getApplicationContext().getPackageName() + ".provider",
                pdfFile);

        Intent shareIntent = new Intent(Intent.ACTION_SEND);
        shareIntent.setType("application/pdf");
        shareIntent.putExtra(Intent.EXTRA_STREAM, pdfUri);
        shareIntent.putExtra(Intent.EXTRA_SUBJECT, "Financial Report");
        shareIntent.putExtra(Intent.EXTRA_TEXT, "Here's your financial report from Family Wallet");
        shareIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);

        startActivity(Intent.createChooser(shareIntent, "Share Report"));
    }

    private void generateCsvReport() {
        try {
            // Create CSV content
            StringBuilder csvContent = new StringBuilder();
            csvContent.append("Financial Report\n");
            csvContent.append("Period:,").append(reportPeriodText.getText().toString().replace("Report Period: ", "")).append("\n\n");

            // Add summary
            csvContent.append("SUMMARY\n");
            csvContent.append("Total Income,").append(totalIncome).append("\n");
            csvContent.append("Total Expense,").append(totalExpense).append("\n");
            csvContent.append("Net Balance,").append(netBalance).append("\n\n");

            // Add category breakdown
            if (!reportItems.isEmpty()) {
                csvContent.append("EXPENSE CATEGORY BREAKDOWN\n");
                csvContent.append("Category,Amount,Percentage\n");

                for (ReportItem item : reportItems) {
                    csvContent.append(item.getCategory())
                            .append(",")
                            .append(item.getAmount().replace("₹", "").trim())
                            .append(",")
                            .append(item.getPercentage())
                            .append("\n");
                }
            }

            // Add user info
            csvContent.append("\nGenerated for:,");
            csvContent.append(currentUser.getDisplayName() != null ? currentUser.getDisplayName() : currentUser.getEmail());
            csvContent.append("\nGenerated on:,").append(new SimpleDateFormat("dd MMM yyyy HH:mm", Locale.getDefault()).format(new Date()));
            csvContent.append("\n\nGenerated by Family Wallet App");

            // Create file
            String timeStamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(new Date());
            String fileName = "Financial_Report_" + timeStamp + ".csv";
            File csvFile = new File(getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS), fileName);

            // Write to file
            FileOutputStream fos = new FileOutputStream(csvFile);
            fos.write(csvContent.toString().getBytes());
            fos.close();

            // Share the CSV file
            shareCsvFile(csvFile);

            Toast.makeText(this, "CSV report generated successfully", Toast.LENGTH_SHORT).show();

        } catch (IOException e) {
            e.printStackTrace();
            Toast.makeText(this, "Failed to generate CSV: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private void shareCsvFile(File csvFile) {
        Uri csvUri = FileProvider.getUriForFile(this,
                getApplicationContext().getPackageName() + ".provider",
                csvFile);

        Intent shareIntent = new Intent(Intent.ACTION_SEND);
        shareIntent.setType("text/csv");
        shareIntent.putExtra(Intent.EXTRA_STREAM, csvUri);
        shareIntent.putExtra(Intent.EXTRA_SUBJECT, "Financial Report");
        shareIntent.putExtra(Intent.EXTRA_TEXT, "Here's your financial report from Family Wallet");
        shareIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);

        startActivity(Intent.createChooser(shareIntent, "Share Report"));
    }

    // Report Item Model
    private static class ReportItem {
        private String category;
        private String amount;
        private String percentage;

        public ReportItem(String category, String amount, String percentage) {
            this.category = category;
            this.amount = amount;
            this.percentage = percentage;
        }

        public String getCategory() { return category; }
        public String getAmount() { return amount; }
        public String getPercentage() { return percentage; }
    }
}
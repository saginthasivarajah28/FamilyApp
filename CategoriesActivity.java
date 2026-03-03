package com.example.family_wallet;

import android.app.Dialog;
import android.content.DialogInterface;
import android.graphics.Color;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.GridView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class CategoriesActivity extends BaseActivity {

    // UI Components
    private ImageView backButton;
    private TextView titleText, totalCategoriesText, totalTransactionsText, totalSpentText;
    private RecyclerView categoriesRecyclerView;
    private MaterialButton addCategoryButton;

    // Firebase
    private FirebaseFirestore db;
    private FirebaseAuth auth;
    private FirebaseUser currentUser;

    // Data
    private List<Category> categoryList;
    private CategoryAdapter categoryAdapter;

    // Colors for categories
    private final String[] categoryColors = {
            "#FF5252", "#FF4081", "#E040FB", "#7C4DFF", "#536DFE",
            "#448AFF", "#40C4FF", "#18FFFF", "#64FFDA", "#69F0AE",
            "#B2FF59", "#EEFF41", "#FFFF00", "#FFD740", "#FFAB40",
            "#FF6E40", "#FF3D00", "#795548", "#9E9E9E", "#607D8B"
    };

    // Default category icons
    private final Map<String, Integer> categoryIcons = new HashMap<String, Integer>() {{
        put("Food & Dining", R.drawable.ic_food);
        put("Shopping", R.drawable.ic_shopping);
        put("Transportation", R.drawable.ic_transport);
        put("Entertainment", R.drawable.ic_entertainment);
        put("Bills & Utilities", R.drawable.ic_bills);
        put("Healthcare", R.drawable.ic_healthcare);
        put("Education", R.drawable.ic_education);
        put("Rent", R.drawable.ic_home);
        put("Home Maintenance", R.drawable.ic_home);
        put("Personal Care", R.drawable.ic_personal_care);
        put("Travel", R.drawable.ic_travel);
        put("Groceries", R.drawable.ic_food);

        put("Other", R.drawable.ic_other);
        put("Salary", R.drawable.ic_salary);

        put("Investment", R.drawable.ic_investment);

        put("Other Income", R.drawable.ic_other);
    }};

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_categories);

        // Initialize Firebase
        db = FirebaseFirestore.getInstance();
        auth = FirebaseAuth.getInstance();
        currentUser = auth.getCurrentUser();

        initializeViews();
        setupClickListeners();
        setupRecyclerView();
        loadCategoriesFromFirebase();
    }

    private void initializeViews() {
        backButton = findViewById(R.id.back_button);
        titleText = findViewById(R.id.title_text);
        totalCategoriesText = findViewById(R.id.total_categories);
        totalTransactionsText = findViewById(R.id.total_transactions);
        totalSpentText = findViewById(R.id.total_spent);
        categoriesRecyclerView = findViewById(R.id.categories_recycler_view);
        addCategoryButton = findViewById(R.id.add_category_button);

        titleText.setText("Categories");
    }

    private void setupClickListeners() {
        // Back button
        backButton.setOnClickListener(v -> finish());

        // Add category button
        addCategoryButton.setOnClickListener(v -> {
            if (currentUser != null) {
                showAddCategoryDialog();
            } else {
                Toast.makeText(this, "Please login first", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void showAddCategoryDialog() {
        Dialog dialog = new Dialog(this);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setContentView(R.layout.dialog_add_category);

        // Initialize dialog components
        ImageView closeButton = dialog.findViewById(R.id.close_button);
        TextInputEditText categoryNameInput = dialog.findViewById(R.id.category_name_input);
        TextInputLayout nameInputLayout = dialog.findViewById(R.id.category_name_layout);
        GridView colorGridView = dialog.findViewById(R.id.color_grid_view);
        MaterialButton saveButton = dialog.findViewById(R.id.save_button);

        // Setup color grid
        ColorGridAdapter colorAdapter = new ColorGridAdapter(this, categoryColors);
        colorGridView.setAdapter(colorAdapter);

        // Default selected color
        final String[] selectedColor = {categoryColors[0]};

        colorGridView.setOnItemClickListener((parent, view, position, id) -> {
            // Reset all colors
            for (int i = 0; i < parent.getChildCount(); i++) {
                View child = parent.getChildAt(i);
                ImageView checkIcon = child.findViewById(R.id.check_icon);
                if (checkIcon != null) {
                    checkIcon.setVisibility(View.GONE);
                }
            }

            // Show check on selected color
            ImageView checkIcon = view.findViewById(R.id.check_icon);
            checkIcon.setVisibility(View.VISIBLE);

            selectedColor[0] = categoryColors[position];
        });

        // Close button
        closeButton.setOnClickListener(v -> dialog.dismiss());

        // Save button
        saveButton.setOnClickListener(v -> {
            String categoryName = categoryNameInput.getText().toString().trim();
            String categoryType = "expense"; // Default type (can add type selection if needed)

            if (TextUtils.isEmpty(categoryName)) {
                nameInputLayout.setError("Please enter category name");
                return;
            }

            // Check if category already exists locally
            for (Category category : categoryList) {
                if (category.getName().equalsIgnoreCase(categoryName)) {
                    nameInputLayout.setError("Category already exists");
                    return;
                }
            }

            // Generate category ID
            String categoryId = db.collection("categories").document().getId();

            // Get icon for category
            int iconResId = categoryIcons.getOrDefault(categoryName, R.drawable.ic_default);

            // Create category map for Firestore
            Map<String, Object> categoryData = new HashMap<>();
            categoryData.put("categoryId", categoryId);
            categoryData.put("userId", currentUser.getUid());
            categoryData.put("name", categoryName);
            categoryData.put("type", categoryType);
            categoryData.put("color", selectedColor[0]);
            categoryData.put("icon", getIconName(iconResId));
            categoryData.put("totalAmount", 0.0);
            categoryData.put("transactionCount", 0);
            categoryData.put("createdAt", System.currentTimeMillis());

            // Show loading
            saveButton.setText("Saving...");
            saveButton.setEnabled(false);

            // Save to Firestore
            db.collection("categories")
                    .document(categoryId)
                    .set(categoryData)
                    .addOnSuccessListener(aVoid -> {
                        // Also save to user's personal categories collection
                        saveToUserCategories(categoryId, categoryData);
                    })
                    .addOnFailureListener(e -> {
                        saveButton.setText("Save Category");
                        saveButton.setEnabled(true);
                        Toast.makeText(this, "Failed to save: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    });

            dialog.dismiss();
        });

        dialog.show();
        dialog.getWindow().setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    }

    private void saveToUserCategories(String categoryId, Map<String, Object> categoryData) {
        db.collection("users")
                .document(currentUser.getUid())
                .collection("categories")
                .document(categoryId)
                .set(categoryData)
                .addOnSuccessListener(aVoid -> {
                    // Create local category object and add to list
                    Category newCategory = new Category(
                            (String) categoryData.get("name"),
                            getIconResId((String) categoryData.get("icon")),
                            (String) categoryData.get("color"),
                            0.0,
                            0,
                            (String) categoryData.get("categoryId"),
                            (String) categoryData.get("type")
                    );

                    categoryList.add(0, newCategory);
                    categoryAdapter.notifyItemInserted(0);
                    categoriesRecyclerView.smoothScrollToPosition(0);
                    updateStats();

                    Toast.makeText(this, "Category added successfully", Toast.LENGTH_SHORT).show();
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(this, "Saved but user data not updated", Toast.LENGTH_SHORT).show();
                });
    }

    private void setupRecyclerView() {
        categoriesRecyclerView.setLayoutManager(new GridLayoutManager(this, 2));
        categoryList = new ArrayList<>();
        categoryAdapter = new CategoryAdapter(this, categoryList);
        categoriesRecyclerView.setAdapter(categoryAdapter);

        // Set item click listener
        categoryAdapter.setOnItemClickListener(position -> {
            Category category = categoryList.get(position);
            showCategoryOptionsDialog(category, position);
        });
    }

    private void showCategoryOptionsDialog(Category category, int position) {
        String[] options = {"View Transactions", "Edit Category", "Delete Category", "Cancel"};

        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle(category.getName());
        builder.setItems(options, (dialog, which) -> {
            switch (which) {
                case 0: // View Transactions
                    viewCategoryTransactions(category);
                    break;

                case 1: // Edit Category
                    showEditCategoryDialog(category, position);
                    break;

                case 2: // Delete Category
                    showDeleteConfirmationDialog(category, position);
                    break;

                case 3: // Cancel
                    dialog.dismiss();
                    break;
            }
        });
        builder.show();
    }

    private void viewCategoryTransactions(Category category) {
        // Start TransactionsActivity with category filter
        // Intent intent = new Intent(this, TransactionsActivity.class);
        // intent.putExtra("category", category.getName());
        // startActivity(intent);
        Toast.makeText(this, "Viewing transactions for " + category.getName(), Toast.LENGTH_SHORT).show();
    }

    private void showEditCategoryDialog(Category category, int position) {
        Dialog dialog = new Dialog(this);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setContentView(R.layout.dialog_add_category);

        // Initialize dialog components
        ImageView closeButton = dialog.findViewById(R.id.close_button);
        TextInputEditText categoryNameInput = dialog.findViewById(R.id.category_name_input);
        TextInputLayout nameInputLayout = dialog.findViewById(R.id.category_name_layout);
        GridView colorGridView = dialog.findViewById(R.id.color_grid_view);
        MaterialButton saveButton = dialog.findViewById(R.id.save_button);

        // Set current values
        categoryNameInput.setText(category.getName());
        saveButton.setText("Update Category");

        // Setup color grid
        ColorGridAdapter colorAdapter = new ColorGridAdapter(this, categoryColors);
        colorGridView.setAdapter(colorAdapter);

        // Select current color
        final String[] selectedColor = {category.getColor()};

        // Find and select current color
        for (int i = 0; i < categoryColors.length; i++) {
            if (categoryColors[i].equals(category.getColor())) {
                colorGridView.setSelection(i);
                // Need to manually select after adapter is set
                int finalI = i;
                colorGridView.post(() -> {
                    View view = colorGridView.getChildAt(finalI);
                    if (view != null) {
                        ImageView checkIcon = view.findViewById(R.id.check_icon);
                        if (checkIcon != null) {
                            checkIcon.setVisibility(View.VISIBLE);
                        }
                    }
                });
                break;
            }
        }

        colorGridView.setOnItemClickListener((parent, view, position1, id) -> {
            // Reset all colors
            for (int i = 0; i < parent.getChildCount(); i++) {
                View child = parent.getChildAt(i);
                ImageView checkIcon = child.findViewById(R.id.check_icon);
                if (checkIcon != null) {
                    checkIcon.setVisibility(View.GONE);
                }
            }

            // Show check on selected color
            ImageView checkIcon = view.findViewById(R.id.check_icon);
            checkIcon.setVisibility(View.VISIBLE);

            selectedColor[0] = categoryColors[position1];
        });

        // Close button
        closeButton.setOnClickListener(v -> dialog.dismiss());

        // Save button
        saveButton.setOnClickListener(v -> {
            String categoryName = categoryNameInput.getText().toString().trim();

            if (TextUtils.isEmpty(categoryName)) {
                nameInputLayout.setError("Please enter category name");
                return;
            }

            // Check if category already exists (excluding current one)
            for (int i = 0; i < categoryList.size(); i++) {
                if (i != position && categoryList.get(i).getName().equalsIgnoreCase(categoryName)) {
                    nameInputLayout.setError("Category already exists");
                    return;
                }
            }

            // Update in Firebase
            Map<String, Object> updates = new HashMap<>();
            updates.put("name", categoryName);
            updates.put("color", selectedColor[0]);
            updates.put("icon", getIconName(category.getIconResId()));

            // Show loading
            saveButton.setText("Updating...");
            saveButton.setEnabled(false);

            db.collection("categories")
                    .document(category.getCategoryId())
                    .update(updates)
                    .addOnSuccessListener(aVoid -> {
                        // Also update in user's collection
                        db.collection("users")
                                .document(currentUser.getUid())
                                .collection("categories")
                                .document(category.getCategoryId())
                                .update(updates)
                                .addOnSuccessListener(aVoid1 -> {
                                    // Update local list
                                    categoryList.set(position, new Category(
                                            categoryName,
                                            category.getIconResId(),
                                            selectedColor[0],
                                            category.getTotalAmount(),
                                            category.getTransactionCount(),
                                            category.getCategoryId(),
                                            category.getType()
                                    ));

                                    categoryAdapter.notifyItemChanged(position);
                                    Toast.makeText(this, "Category updated successfully", Toast.LENGTH_SHORT).show();
                                    dialog.dismiss();
                                })
                                .addOnFailureListener(e -> {
                                    saveButton.setText("Update Category");
                                    saveButton.setEnabled(true);
                                    Toast.makeText(this, "Failed to update user data", Toast.LENGTH_SHORT).show();
                                });
                    })
                    .addOnFailureListener(e -> {
                        saveButton.setText("Update Category");
                        saveButton.setEnabled(true);
                        Toast.makeText(this, "Failed to update: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    });
        });

        dialog.show();
        dialog.getWindow().setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    }

    private void showDeleteConfirmationDialog(Category category, int position) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Delete Category");
        builder.setMessage("Are you sure you want to delete '" + category.getName() + "' category?\n\nThis will not delete associated transactions.");
        builder.setPositiveButton("Delete", (dialog, which) -> {
            // Delete from Firebase
            db.collection("categories")
                    .document(category.getCategoryId())
                    .delete()
                    .addOnSuccessListener(aVoid -> {
                        // Also delete from user's collection
                        db.collection("users")
                                .document(currentUser.getUid())
                                .collection("categories")
                                .document(category.getCategoryId())
                                .delete()
                                .addOnSuccessListener(aVoid1 -> {
                                    // Remove from local list
                                    categoryList.remove(position);
                                    categoryAdapter.notifyItemRemoved(position);
                                    updateStats();
                                    Toast.makeText(this, "Category deleted", Toast.LENGTH_SHORT).show();
                                })
                                .addOnFailureListener(e -> {
                                    Toast.makeText(this, "Failed to delete from user data", Toast.LENGTH_SHORT).show();
                                });
                    })
                    .addOnFailureListener(e -> {
                        Toast.makeText(this, "Failed to delete: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    });
        });
        builder.setNegativeButton("Cancel", null);
        builder.show();
    }

    private void loadCategoriesFromFirebase() {
        if (currentUser == null) {
            Toast.makeText(this, "Please login to view categories", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        // Load from user's personal categories collection
        db.collection("users")
                .document(currentUser.getUid())
                .collection("categories")
                .orderBy("createdAt", com.google.firebase.firestore.Query.Direction.DESCENDING)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    categoryList.clear();

                    if (queryDocumentSnapshots.isEmpty()) {
                        // Load default categories if no custom categories exist
                        loadDefaultCategories();
                    } else {
                        for (QueryDocumentSnapshot document : queryDocumentSnapshots) {
                            try {
                                Category category = new Category(
                                        document.getString("name"),
                                        getIconResId(document.getString("icon")),
                                        document.getString("color"),
                                        document.getDouble("totalAmount"),
                                        document.getLong("transactionCount").intValue(),
                                        document.getString("categoryId"),
                                        document.getString("type")
                                );
                                categoryList.add(category);
                            } catch (Exception e) {
                                Log.e("CategoriesActivity", "Error parsing category: " + e.getMessage());
                            }
                        }
                        categoryAdapter.notifyDataSetChanged();
                        updateStats();
                    }
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(this, "Failed to load categories", Toast.LENGTH_SHORT).show();
                    // Load default categories as fallback
                    loadDefaultCategories();
                });
    }

    private void loadDefaultCategories() {
        // Add default categories if no custom categories exist
        categoryList.add(new Category("Food & Dining", R.drawable.ic_food, "#FF9800", 0, 0, "food_dining", "expense"));
        categoryList.add(new Category("Shopping", R.drawable.ic_shopping, "#E91E63", 0, 0, "shopping", "expense"));
        categoryList.add(new Category("Transportation", R.drawable.ic_transport, "#2196F3", 0, 0, "transportation", "expense"));
        categoryList.add(new Category("Entertainment", R.drawable.ic_entertainment, "#9C27B0", 0, 0, "entertainment", "expense"));
        categoryList.add(new Category("Bills & Utilities", R.drawable.ic_bills, "#009688", 0, 0, "bills", "expense"));
        categoryList.add(new Category("Healthcare", R.drawable.ic_healthcare, "#F44336", 0, 0, "healthcare", "expense"));
        categoryList.add(new Category("Education", R.drawable.ic_education, "#3F51B5", 0, 0, "education", "expense"));
        categoryList.add(new Category("Rent", R.drawable.ic_home, "#FF5722", 0, 0, "rent", "expense"));
        categoryList.add(new Category("Salary", R.drawable.ic_salary, "#4CAF50", 0, 0, "salary", "income"));
        categoryList.add(new Category("Investment", R.drawable.ic_investment, "#FF9800", 0, 0, "investment", "income"));
        categoryList.add(new Category("Personal Care", R.drawable.ic_personal_care, "#E91E63", 0, 0, "personal_care", "expense"));
        categoryList.add(new Category("Travel", R.drawable.ic_travel, "#2196F3", 0, 0, "travel", "expense"));

        categoryAdapter.notifyDataSetChanged();
        updateStats();
    }

    private void updateStats() {
        int totalCategories = categoryList.size();
        int totalTransactions = 0;
        double totalSpent = 0;

        for (Category category : categoryList) {
            totalTransactions += category.getTransactionCount();
            totalSpent += category.getTotalAmount();
        }

        totalCategoriesText.setText(String.valueOf(totalCategories));
        totalTransactionsText.setText(String.valueOf(totalTransactions));
        totalSpentText.setText(String.format("₹ %,.0f", totalSpent));
    }

    // Helper methods
    private String getIconName(int iconResId) {
        // Convert icon resource ID to string name
        if (iconResId == R.drawable.ic_food) return "food";
        if (iconResId == R.drawable.ic_shopping) return "shopping";
        if (iconResId == R.drawable.ic_transport) return "transport";
        if (iconResId == R.drawable.ic_entertainment) return "entertainment";
        if (iconResId == R.drawable.ic_bills) return "bill";
        if (iconResId == R.drawable.ic_healthcare) return "health";
        if (iconResId == R.drawable.ic_education) return "education";
        if (iconResId == R.drawable.ic_home) return "home";
        if (iconResId == R.drawable.ic_salary) return "salary";
        if (iconResId == R.drawable.ic_investment) return "investment";
        if (iconResId == R.drawable.ic_personal_care) return "personal_care";
        if (iconResId == R.drawable.ic_travel) return "travel";
        return "default";
    }

    private int getIconResId(String iconName) {
        // Convert icon name back to resource ID
        if (iconName == null) return R.drawable.ic_default;

        switch (iconName) {
            case "food": return R.drawable.ic_food;
            case "shopping": return R.drawable.ic_shopping;
            case "transport": return R.drawable.ic_transport;
            case "entertainment": return R.drawable.ic_entertainment;
            case "bill": return R.drawable.ic_bills;
            case "health": return R.drawable.ic_healthcare;
            case "education": return R.drawable.ic_education;
            case "home": return R.drawable.ic_home;
            case "salary": return R.drawable.ic_salary;
            case "investment": return R.drawable.ic_investment;
            case "personal_care": return R.drawable.ic_personal_care;
            case "travel": return R.drawable.ic_travel;
            default: return R.drawable.ic_default;
        }
    }

    // Category Model Class
    public static class Category {
        private String name;
        private int iconResId;
        private String color;
        private double totalAmount;
        private int transactionCount;
        private String categoryId;
        private String type;

        public Category(String name, int iconResId, String color, double totalAmount,
                        int transactionCount, String categoryId, String type) {
            this.name = name;
            this.iconResId = iconResId;
            this.color = color;
            this.totalAmount = totalAmount;
            this.transactionCount = transactionCount;
            this.categoryId = categoryId;
            this.type = type;
        }

        public String getName() { return name; }
        public int getIconResId() { return iconResId; }
        public String getColor() { return color; }
        public double getTotalAmount() { return totalAmount; }
        public int getTransactionCount() { return transactionCount; }
        public String getCategoryId() { return categoryId; }
        public String getType() { return type; }
    }

    // Category Adapter
    public static class CategoryAdapter extends RecyclerView.Adapter<CategoryAdapter.ViewHolder> {

        public interface OnItemClickListener {
            void onItemClick(int position);
        }

        private final List<Category> list;
        private final android.content.Context context;
        private OnItemClickListener listener;

        public CategoryAdapter(android.content.Context context, List<Category> list) {
            this.context = context;
            this.list = list;
        }

        public void setOnItemClickListener(OnItemClickListener listener) {
            this.listener = listener;
        }

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_category, parent, false);
            return new ViewHolder(v);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder h, int pos) {
            Category category = list.get(pos);

            h.name.setText(category.getName());
            h.amount.setText(String.format("₹ %,.0f", category.getTotalAmount()));
            h.transactionCount.setText(category.getTransactionCount() + " transactions");
            h.icon.setImageResource(category.getIconResId());

            // Set icon tint based on category color
            h.icon.setColorFilter(Color.parseColor(category.getColor()));

            // Set card background color (lighter version)
            int backgroundColor = Color.parseColor(category.getColor());
            int lighterColor = makeColorLighter(backgroundColor, 0.9f);
            h.cardBackground.setBackgroundColor(lighterColor);

            // Set item click listener
            h.itemView.setOnClickListener(v -> {
                if (listener != null) listener.onItemClick(pos);
            });
        }

        @Override
        public int getItemCount() {
            return list.size();
        }

        private int makeColorLighter(int color, float factor) {
            float[] hsv = new float[3];
            Color.colorToHSV(color, hsv);
            hsv[2] *= factor; // value component
            return Color.HSVToColor(hsv);
        }

        static class ViewHolder extends RecyclerView.ViewHolder {
            TextView name, amount, transactionCount;
            ImageView icon;
            View cardBackground;

            ViewHolder(View v) {
                super(v);
                cardBackground = v.findViewById(R.id.card_background);
                name = v.findViewById(R.id.category_name);
                amount = v.findViewById(R.id.category_amount);
                transactionCount = v.findViewById(R.id.category_transaction_count);
                icon = v.findViewById(R.id.category_icon);
            }
        }
    }

    // Color Grid Adapter
    public static class ColorGridAdapter extends ArrayAdapter<String> {
        private final String[] colors;

        public ColorGridAdapter(android.content.Context context, String[] colors) {
            super(context, 0, colors);
            this.colors = colors;
        }

        @NonNull
        @Override
        public View getView(int position, View convertView, @NonNull ViewGroup parent) {
            if (convertView == null) {
                convertView = LayoutInflater.from(getContext())
                        .inflate(R.layout.item_color, parent, false);
            }

            LinearLayout colorCircle = convertView.findViewById(R.id.color_circle);
            ImageView checkIcon = convertView.findViewById(R.id.check_icon);

            colorCircle.setBackgroundColor(Color.parseColor(colors[position]));

            // Hide check by default
            checkIcon.setVisibility(View.GONE);

            return convertView;
        }
    }
}
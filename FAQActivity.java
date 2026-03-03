package com.example.family_wallet;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

public class FAQActivity extends BaseActivity {

    private ImageView backButton;
    private TextView titleTextView;
    private RecyclerView faqRecyclerView;
    private FAQAdapter faqAdapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_faq);

        backButton = findViewById(R.id.back_button);
        titleTextView = findViewById(R.id.title_text_view);

        backButton.setOnClickListener(v -> onBackPressed());

        setupFAQRecyclerView();
    }

    private void setupFAQRecyclerView() {
        faqRecyclerView = findViewById(R.id.faq_recycler_view);
        faqRecyclerView.setLayoutManager(new LinearLayoutManager(this));

        List<FAQItem> faqList = new ArrayList<>();

        // Add all FAQs
        faqList.add(new FAQItem("How do I add a family member?",
                "Go to the Family tab → Click 'Add Member' → Enter their email address → Send invitation. They will receive an email to join your family wallet."));

        faqList.add(new FAQItem("How to create a budget?",
                "Navigate to Budgets → Tap 'Add Budget' → Select category → Set amount and period (weekly/monthly) → Save. You'll get alerts when approaching limits."));

        faqList.add(new FAQItem("Can I export my transactions?",
                "Yes! Go to Reports → Tap 'Export' → Choose format (PDF or CSV) → Select date range → Download or share."));

        faqList.add(new FAQItem("How do I categorize expenses?",
                "When adding a transaction, you can select from predefined categories or create custom ones. Go to Settings → Categories to manage your categories."));

        faqList.add(new FAQItem("Is my financial data secure?",
                "Absolutely! We use bank-level encryption (256-bit SSL) and your data is stored securely on Google Firebase servers. We never share your data with third parties."));

        faqList.add(new FAQItem("How to set up bill reminders?",
                "Go to Bills → Add Bill → Enter bill details (name, amount, due date) → Enable reminders. You'll get notifications 3 days before due date."));

        faqList.add(new FAQItem("Can I sync between multiple devices?",
                "Yes, all your data syncs automatically across devices when you log in with the same account. Changes made on one device appear on all others."));

        faqList.add(new FAQItem("How to reset my password?",
                "Go to Profile → Security → Change Password. Or on login screen, tap 'Forgot Password' to receive reset link via email."));

        faqList.add(new FAQItem("What payment methods are supported?",
                "Family Wallet doesn't process payments directly. It tracks transactions from any source: cash, credit cards, bank transfers, digital wallets, etc."));

        faqList.add(new FAQItem("How to generate monthly reports?",
                "Go to Reports → Monthly Summary → Select month → View detailed breakdown. You can also share or export these reports."));

        faqList.add(new FAQItem("Are there any subscription fees?",
                "Family Wallet is completely free with all basic features. Premium features (advanced analytics, multiple family groups) may be available as in-app purchases in the future."));

        faqList.add(new FAQItem("How to delete my account?",
                "Go to Profile → Account Settings → Delete Account. Note: This permanently removes all your data and cannot be undone."));

        faqAdapter = new FAQAdapter(faqList);
        faqRecyclerView.setAdapter(faqAdapter);
    }

    @Override
    public void onBackPressed() {
        super.onBackPressed();
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
    }

    // FAQItem class (inner class)
    public static class FAQItem {
        private String question;
        private String answer;
        private boolean isExpanded;

        public FAQItem(String question, String answer) {
            this.question = question;
            this.answer = answer;
            this.isExpanded = false;
        }

        public String getQuestion() {
            return question;
        }

        public void setQuestion(String question) {
            this.question = question;
        }

        public String getAnswer() {
            return answer;
        }

        public void setAnswer(String answer) {
            this.answer = answer;
        }

        public boolean isExpanded() {
            return isExpanded;
        }

        public void setExpanded(boolean expanded) {
            isExpanded = expanded;
        }

        public void toggleExpanded() {
            isExpanded = !isExpanded;
        }
    }

    // FAQAdapter class (inner class)
    public class FAQAdapter extends RecyclerView.Adapter<FAQAdapter.FAQViewHolder> {

        private List<FAQItem> faqList;

        public FAQAdapter(List<FAQItem> faqList) {
            this.faqList = faqList;
        }

        @NonNull
        @Override
        public FAQViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_faq, parent, false);
            return new FAQViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull FAQViewHolder holder, int position) {
            FAQItem faqItem = faqList.get(position);

            holder.questionTextView.setText(faqItem.getQuestion());
            holder.answerTextView.setText(faqItem.getAnswer());

            // Set visibility based on expanded state
            if (faqItem.isExpanded()) {
                holder.answerTextView.setVisibility(View.VISIBLE);
                holder.expandIcon.setImageResource(R.drawable.ic_expand_less);
            } else {
                holder.answerTextView.setVisibility(View.GONE);
                holder.expandIcon.setImageResource(R.drawable.ic_expand_more);
            }

            // Set click listener to toggle expansion
            holder.itemView.setOnClickListener(v -> {
                faqItem.toggleExpanded();
                notifyItemChanged(position);
            });
        }

        @Override
        public int getItemCount() {
            return faqList.size();
        }

        class FAQViewHolder extends RecyclerView.ViewHolder {
            TextView questionTextView;
            TextView answerTextView;
            ImageView expandIcon;

            public FAQViewHolder(@NonNull View itemView) {
                super(itemView);
                questionTextView = itemView.findViewById(R.id.question_text_view);
                answerTextView = itemView.findViewById(R.id.answer_text_view);
                expandIcon = itemView.findViewById(R.id.expand_icon);
            }
        }
    }
}
package com.example.family_wallet;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.Html;
import android.text.method.LinkMovementMethod;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentActivity;
import androidx.viewpager2.adapter.FragmentStateAdapter;
import androidx.viewpager2.widget.ViewPager2;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.tabs.TabLayout;
import com.google.android.material.tabs.TabLayoutMediator;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class TermsPrivacyActivity extends BaseActivity {

    // UI Components
    private TabLayout tabLayout;
    private ViewPager2 viewPager;
    private LinearLayout layoutActionButtons;
    private MaterialButton btnAccept, btnDecline;
    private ImageView btnBack;

    // Variables
    private boolean isTermsRequired = false;
    private TermsFragment termsFragment;
    private PrivacyFragment privacyFragment;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_terms_privacy);

        // Get intent extras
        if (getIntent() != null) {
            isTermsRequired = getIntent().getBooleanExtra("required", false);
        }

        initializeViews();
        setupViewPager();
        setupClickListeners();

        // Show/hide action buttons based on requirement
        layoutActionButtons.setVisibility(isTermsRequired ? View.VISIBLE : View.GONE);
    }

    private void initializeViews() {
        // Toolbar
        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);

        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayShowTitleEnabled(false);
        }

        // Back button
        btnBack = findViewById(R.id.btn_back);

        // Tab Layout & ViewPager
        tabLayout = findViewById(R.id.tab_layout);
        viewPager = findViewById(R.id.view_pager);

        // Action buttons
        layoutActionButtons = findViewById(R.id.layout_action_buttons);
        btnAccept = findViewById(R.id.btn_accept);
        btnDecline = findViewById(R.id.btn_decline);
    }

    private void setupViewPager() {
        // Create adapter
        TermsPrivacyPagerAdapter adapter = new TermsPrivacyPagerAdapter(this);
        viewPager.setAdapter(adapter);

        // Connect TabLayout with ViewPager
        new TabLayoutMediator(tabLayout, viewPager,
                (tab, position) -> {
                    switch (position) {
                        case 0:
                            tab.setText("Terms");
                            break;
                        case 1:
                            tab.setText("Privacy");
                            break;
                    }
                }).attach();

        // Disable swipe if terms are required (user must read terms)
        viewPager.setUserInputEnabled(!isTermsRequired);

        // Listen for page changes
        viewPager.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
            @Override
            public void onPageSelected(int position) {
                super.onPageSelected(position);
                // Hide action buttons when on privacy tab
                if (isTermsRequired) {
                    layoutActionButtons.setVisibility(position == 0 ? View.VISIBLE : View.GONE);
                }
            }
        });
    }

    private void setupClickListeners() {
        // Back button
        btnBack.setOnClickListener(v -> {
            if (isTermsRequired) {
                // Don't allow back if terms are required
                Toast.makeText(TermsPrivacyActivity.this,
                        "You must accept the terms to continue",
                        Toast.LENGTH_SHORT).show();
                return;
            }
            onBackPressed();
        });

        // Accept button
        btnAccept.setOnClickListener(v -> {
            if (termsFragment != null && termsFragment.isCheckboxChecked()) {
                acceptTerms();
            } else {
                // Scroll to checkbox if not checked
                if (termsFragment != null) {
                    termsFragment.scrollToCheckbox();
                } else {
                    Toast.makeText(TermsPrivacyActivity.this,
                            "Please accept the terms to continue",
                            Toast.LENGTH_SHORT).show();
                }
            }
        });

        // Decline button
        btnDecline.setOnClickListener(v -> {
            if (isTermsRequired) {
                setResult(RESULT_CANCELED);
                finish();
                overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
            } else {
                onBackPressed();
            }
        });
    }

    private void acceptTerms() {
        // Save acceptance in SharedPreferences
        SharedPreferences prefs = getSharedPreferences("FamilyWalletPrefs", MODE_PRIVATE);
        prefs.edit()
                .putBoolean("terms_accepted", true)
                .putString("terms_version", "2.0")
                .putLong("terms_accepted_date", System.currentTimeMillis())
                .apply();

        // Set result and finish
        setResult(RESULT_OK);
        finish();
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
    }

    @Override
    public void onBackPressed() {
        if (isTermsRequired) {
            // Show warning that terms must be accepted
            Toast.makeText(this,
                    "You must accept the terms to use the app",
                    Toast.LENGTH_SHORT).show();
            return;
        }
        super.onBackPressed();
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
    }

    // ViewPager Adapter
    private class TermsPrivacyPagerAdapter extends FragmentStateAdapter {

        public TermsPrivacyPagerAdapter(@NonNull FragmentActivity fragmentActivity) {
            super(fragmentActivity);
        }

        @NonNull
        @Override
        public Fragment createFragment(int position) {
            switch (position) {
                case 0:
                    termsFragment = new TermsFragment(isTermsRequired);
                    return termsFragment;
                case 1:
                    privacyFragment = new PrivacyFragment();
                    return privacyFragment;
                default:
                    return new TermsFragment(isTermsRequired);
            }
        }

        @Override
        public int getItemCount() {
            return 2; // Terms and Privacy
        }
    }

    // Helper method to check if terms are accepted
    public static boolean areTermsAccepted(Context context) {
        SharedPreferences prefs = context.getSharedPreferences("FamilyWalletPrefs", Context.MODE_PRIVATE);
        String acceptedVersion = prefs.getString("terms_version", "");
        boolean accepted = prefs.getBoolean("terms_accepted", false);

        // Check if accepted version matches current version (2.0)
        return accepted && "2.0".equals(acceptedVersion);
    }

    // Helper method to launch activity
    public static void launchActivity(Context context, boolean required) {
        Intent intent = new Intent(context, TermsPrivacyActivity.class);
        intent.putExtra("required", required);

        if (context instanceof AppCompatActivity) {
            ((AppCompatActivity) context).startActivityForResult(intent, 1001);
        } else {
            context.startActivity(intent);
        }
    }

    // Terms Fragment
    public static class TermsFragment extends Fragment {

        private CheckBox checkboxAccept;
        private LinearLayout layoutCheckbox;
        private boolean isRequired;

        public TermsFragment() {
            // Required empty constructor
        }

        public TermsFragment(boolean isRequired) {
            this.isRequired = isRequired;
        }

        @Override
        public View onCreateView(LayoutInflater inflater, ViewGroup container,
                                 Bundle savedInstanceState) {
            View view = inflater.inflate(R.layout.fragment_terms, container, false);

            initViews(view);
            setupViews();

            return view;
        }

        private void initViews(View view) {
            checkboxAccept = view.findViewById(R.id.checkbox_accept);
            layoutCheckbox = view.findViewById(R.id.layout_checkbox);

            // Update last updated date
            TextView textLastUpdated = view.findViewById(R.id.text_last_updated);
            SimpleDateFormat sdf = new SimpleDateFormat("dd MMMM yyyy", Locale.getDefault());
            String currentDate = sdf.format(new Date());
            textLastUpdated.setText("Last Updated: " + currentDate);

            // Set terms content
            setTermsContent(view);
        }

        private void setTermsContent(View view) {
            TextView termsContent = view.findViewById(R.id.terms_content);
            String termsHtml = """
                    <h2>1. Acceptance of Terms</h2>
                    <p>By accessing or using Family Wallet, you agree to be bound by these Terms and Conditions. If you disagree with any part of the terms, you may not access the service.</p>
                    
                    <h2>2. Account Registration</h2>
                    <p>You must provide accurate, complete, and current information when creating an account. You are responsible for maintaining the confidentiality of your account and password.</p>
                    
                    <h2>3. Use of Service</h2>
                    <p>Family Wallet provides personal finance management tools. You agree to use the service only for lawful purposes and in accordance with these Terms.</p>
                    
                    <h2>4. Financial Information</h2>
                    <p>You are solely responsible for all financial data you enter into the app. We do not provide financial advice and are not responsible for any financial decisions you make.</p>
                    
                    <h2>5. Data Security</h2>
                    <p>We implement reasonable security measures to protect your data. However, you acknowledge that no system is completely secure and you should maintain your own backups.</p>
                    
                    <h2>6. User Responsibilities</h2>
                    <p>You agree not to:</p>
                    <ul>
                        <li>Use the service for illegal purposes</li>
                        <li>Attempt to hack or disrupt the service</li>
                        <li>Share your account credentials</li>
                        <li>Upload malicious content</li>
                    </ul>
                    
                    <h2>7. Intellectual Property</h2>
                    <p>The service and its original content, features, and functionality are owned by Family Wallet and are protected by international copyright, trademark, and other intellectual property laws.</p>
                    
                    <h2>8. Limitation of Liability</h2>
                    <p>Family Wallet shall not be liable for any indirect, incidental, special, consequential or punitive damages resulting from your use of the service.</p>
                    
                    <h2>9. Changes to Terms</h2>
                    <p>We reserve the right to modify or replace these Terms at any time. We will provide notice of significant changes.</p>
                    
                    <h2>10. Contact Information</h2>
                    <p>For questions about these Terms, contact us at: support@familywallet.com</p>
                    """;

            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.N) {
                termsContent.setText(Html.fromHtml(termsHtml, Html.FROM_HTML_MODE_COMPACT));
            } else {
                termsContent.setText(Html.fromHtml(termsHtml));
            }
            termsContent.setMovementMethod(LinkMovementMethod.getInstance());
        }

        private void setupViews() {
            // Show checkbox only if terms are required
            layoutCheckbox.setVisibility(isRequired ? View.VISIBLE : View.GONE);

            // Listen for checkbox changes
            checkboxAccept.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
                @Override
                public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                    if (getActivity() instanceof TermsPrivacyActivity) {
                        TermsPrivacyActivity activity = (TermsPrivacyActivity) getActivity();
                        // Update accept button state if needed
                    }
                }
            });
        }

        public boolean isCheckboxChecked() {
            return checkboxAccept != null && checkboxAccept.isChecked();
        }

        public void scrollToCheckbox() {
            if (getView() != null) {
                getView().findViewById(R.id.scroll_view).scrollTo(0, layoutCheckbox.getTop());

                // Highlight checkbox
                checkboxAccept.setError("Please accept the terms to continue");

                // Remove error after 3 seconds
                checkboxAccept.postDelayed(new Runnable() {
                    @Override
                    public void run() {
                        if (checkboxAccept != null) {
                            checkboxAccept.setError(null);
                        }
                    }
                }, 3000);
            }
        }
    }

    // Privacy Fragment
    public static class PrivacyFragment extends Fragment {

        private TextView privacyContent;

        @Override
        public View onCreateView(LayoutInflater inflater, ViewGroup container,
                                 Bundle savedInstanceState) {
            View view = inflater.inflate(R.layout.fragment_privacy, container, false);

            initViews(view);
            setPrivacyContent();

            return view;
        }

        private void initViews(View view) {
            privacyContent = view.findViewById(R.id.privacy_content);

            // Update last updated date
            TextView textLastUpdated = view.findViewById(R.id.text_last_updated);
            SimpleDateFormat sdf = new SimpleDateFormat("dd MMMM yyyy", Locale.getDefault());
            String currentDate = sdf.format(new Date());
            textLastUpdated.setText("Last Updated: " + currentDate);
        }

        private void setPrivacyContent() {
            String privacyHtml = """
                    <h2>1. Information We Collect</h2>
                    <p><strong>Personal Information:</strong> When you register, we collect your name and email address.</p>
                    <p><strong>Financial Information:</strong> To provide our services, we collect income, expense, and budget data you enter.</p>
                    <p><strong>Device Information:</strong> We collect device type, operating system, and app usage statistics.</p>
                    
                    <h2>2. How We Use Your Information</h2>
                    <p>We use your information to:</p>
                    <ul>
                        <li>Provide and maintain our services</li>
                        <li>Personalize your experience</li>
                        <li>Improve app functionality</li>
                        <li>Send important notifications</li>
                        <li>Comply with legal obligations</li>
                    </ul>
                    
                    <h2>3. Data Security</h2>
                    <p>We implement industry-standard security measures including:</p>
                    <ul>
                        <li>Data encryption in transit</li>
                        <li>Secure authentication</li>
                        <li>Regular security updates</li>
                        <li>Access controls</li>
                    </ul>
                    
                    <h2>4. Data Retention</h2>
                    <p>We retain your data:</p>
                    <ul>
                        <li><strong>Account data:</strong> Until you delete your account</li>
                        <li><strong>Financial data:</strong> According to your settings</li>
                        <li><strong>Log data:</strong> 30-90 days for analytics</li>
                    </ul>
                    
                    <h2>5. Your Rights</h2>
                    <p>You have the right to:</p>
                    <ul>
                        <li>Access your personal information</li>
                        <li>Correct inaccurate data</li>
                        <li>Delete your data</li>
                        <li>Export your data</li>
                        <li>Opt-out of communications</li>
                    </ul>
                    
                    <h2>6. Data Sharing</h2>
                    <p>We do not sell your personal data to third parties. We may share data with:</p>
                    <ul>
                        <li>Service providers (hosting, analytics)</li>
                        <li>Legal authorities when required by law</li>
                    </ul>
                    
                    <h2>7. Children's Privacy</h2>
                    <p>Family Wallet is not intended for children under 13. We do not knowingly collect information from children under 13.</p>
                    
                    <h2>8. Changes to Privacy Policy</h2>
                    <p>We may update this policy periodically. We will notify you of significant changes.</p>
                    
                    <h2>9. Contact Us</h2>
                    <p>For privacy-related questions, contact us at: privacy@familywallet.com</p>
                    
                    <p><strong>For EU Residents:</strong> You have the right to lodge a complaint with your local data protection authority.</p>
                    """;

            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.N) {
                privacyContent.setText(Html.fromHtml(privacyHtml, Html.FROM_HTML_MODE_COMPACT));
            } else {
                privacyContent.setText(Html.fromHtml(privacyHtml));
            }
            privacyContent.setMovementMethod(LinkMovementMethod.getInstance());
        }
    }
}
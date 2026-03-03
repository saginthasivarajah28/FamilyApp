package com.example.family_wallet;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.WindowManager;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

public class SplashActivity extends AppCompatActivity {

    private static final int SPLASH_TIME_OUT = 2500; // Slightly shorter for better UX

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // 1. Theme and Fullscreen (Move this to Manifest for better performance)
        getWindow().setFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN,
                WindowManager.LayoutParams.FLAG_FULLSCREEN);

        setContentView(R.layout.activity_splash);

        // 2. Initialize Views
        ImageView logoImage = findViewById(R.id.logo_image);
        TextView appNameText = findViewById(R.id.app_name_text);
        TextView taglineText = findViewById(R.id.tagline_text);

        // 3. Start Animations
        if (logoImage != null) {
            Animation fadeIn = AnimationUtils.loadAnimation(this, R.anim.fade_in);
            logoImage.startAnimation(fadeIn);
        }
        if (appNameText != null) {
            Animation slideUp = AnimationUtils.loadAnimation(this, R.anim.slide_up);
            appNameText.startAnimation(slideUp);
        }

        // 4. Check Firebase & Transition (Using only ONE handler)
        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
            Intent intent;
            if (user != null) {
                intent = new Intent(SplashActivity.this, MainActivity.class);
            } else {
                intent = new Intent(SplashActivity.this, LoginActivity.class);
            }
            startActivity(intent);
            finish(); // Critical to stop frame errors
        }, SPLASH_TIME_OUT);
    }
}
package com.example.family_wallet.utils;

import android.content.Context;
import android.util.Log;
import com.example.family_wallet.RetrofitClient;
import com.example.family_wallet.models.CurrencyApiResponse;
import com.example.family_wallet.services.CurrencyService;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import java.util.Map;

public class CurrencyManager {
    private static final String TAG = "CurrencyManager";
    private static CurrencyManager instance;
    private final Context context;
    private final CurrencyPreferences preferences;

    // Flag to prevent multiple broadcasts
    private boolean isBroadcasting = false;
    private long lastBroadcastTime = 0;
    private static final long BROADCAST_COOLDOWN = 1000; // 1 second

    private CurrencyManager(Context context) {
        this.context = context.getApplicationContext();
        this.preferences = CurrencyPreferences.getInstance(context);
    }

    public static synchronized CurrencyManager getInstance(Context context) {
        if (instance == null) {
            instance = new CurrencyManager(context);
        }
        return instance;
    }

    // Fetch latest rates and update preferences
    public void fetchLatestRates(CurrencyRatesCallback callback) {
        // Check if we have fresh rates
        if (preferences.areRatesFresh() && !preferences.getCurrencyRates().isEmpty()) {
            Log.d(TAG, "Using cached rates");
            if (callback != null) {
                callback.onSuccess(preferences.getCurrencyRates());
            }
            return;
        }

        Log.d(TAG, "Fetching latest currency rates from API");

        // Fetch from API
        CurrencyService service = RetrofitClient.getCurrencyInstance();
        if (service == null) {
            Log.e(TAG, "CurrencyService is null");
            if (callback != null) {
                callback.onFailure("Service initialization failed");
            }
            return;
        }

        // Replace "YOUR_API_KEY" with your actual Open Exchange Rates API key
        String apiKey = "f199a391a2de43e2bef4c26bd9f3cb2f"; // Your API key
        service.getLatestRates(apiKey, "USD")
                .enqueue(new Callback<CurrencyApiResponse>() {
                    @Override
                    public void onResponse(Call<CurrencyApiResponse> call,
                                           Response<CurrencyApiResponse> response) {
                        if (response.isSuccessful() && response.body() != null) {
                            Map<String, Double> rates = response.body().getRates();
                            preferences.saveCurrencyRates(rates, "USD");

                            Log.d(TAG, "Successfully fetched " + rates.size() + " currency rates");

                            // Broadcast currency update to entire app
                            broadcastCurrencyUpdate();

                            if (callback != null) {
                                callback.onSuccess(rates);
                            }
                        } else {
                            String errorMsg = "API error: " + response.code();
                            Log.e(TAG, errorMsg);
                            if (callback != null) {
                                callback.onFailure(errorMsg);
                            }
                        }
                    }

                    @Override
                    public void onFailure(Call<CurrencyApiResponse> call, Throwable t) {
                        String errorMsg = "Network error: " + t.getMessage();
                        Log.e(TAG, errorMsg);
                        if (callback != null) {
                            callback.onFailure(errorMsg);
                        }
                    }
                });
    }

    // Set selected currency for entire app
    public void setAppCurrency(String currencyCode, String currencyName) {
        // Save to preferences
        preferences.saveSelectedCurrency(currencyCode, currencyName);

        // Broadcast to all activities (with cooldown)
        broadcastCurrencyUpdate();

        Log.d(TAG, "App currency set to: " + currencyCode + " (" + currencyName + ")");
    }

    // Get current app currency
    public String getAppCurrencyCode() {
        return preferences.getSelectedCurrencyCode();
    }

    // Get current app currency name
    public String getAppCurrencyName() {
        return preferences.getSelectedCurrencyName();
    }

    // Format amount with current app currency
    public String formatForDisplay(double amount) {
        return preferences.formatAmount(amount);
    }

    // Format amount with specific currency
    public String formatAmount(double amount, String currencyCode) {
        return preferences.formatAmount(amount, currencyCode);
    }

    // Convert between currencies
    public double convert(double amount, String fromCurrency, String toCurrency) {
        return preferences.convertCurrency(amount, fromCurrency, toCurrency);
    }

    // Convert to app currency
    public double convertToAppCurrency(double amount, String fromCurrency) {
        String appCurrency = getAppCurrencyCode();
        return convert(amount, fromCurrency, appCurrency);
    }

    // Check if we have rates for conversion
    public boolean canConvert(String fromCurrency, String toCurrency) {
        Map<String, Double> rates = preferences.getCurrencyRates();
        return rates.containsKey(fromCurrency) && rates.containsKey(toCurrency);
    }

    /**
     * ✅ FIXED: BROADCAST CURRENCY UPDATE (with cooldown)
     */
    private void broadcastCurrencyUpdate() {
        // Check cooldown
        long currentTime = System.currentTimeMillis();
        if (currentTime - lastBroadcastTime < BROADCAST_COOLDOWN) {
            Log.w(TAG, "Broadcast cooldown active, skipping");
            return;
        }

        // Check if already broadcasting
        if (isBroadcasting) {
            Log.w(TAG, "Already broadcasting, skipping");
            return;
        }

        // Start broadcasting
        isBroadcasting = true;
        lastBroadcastTime = currentTime;

        try {
            android.content.Intent intent = new android.content.Intent("CURRENCY_UPDATED");
            intent.putExtra("currency_code", getAppCurrencyCode());
            intent.putExtra("currency_name", getAppCurrencyName());
            context.sendBroadcast(intent);
            Log.d(TAG, "Broadcasted currency update");
        } catch (Exception e) {
            Log.e(TAG, "Error broadcasting currency update: " + e.getMessage());
        } finally {
            // Reset broadcasting flag after cooldown
            new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(() -> {
                isBroadcasting = false;
            }, BROADCAST_COOLDOWN);
        }
    }

    public interface CurrencyRatesCallback {
        void onSuccess(Map<String, Double> rates);
        void onFailure(String error);
    }
}
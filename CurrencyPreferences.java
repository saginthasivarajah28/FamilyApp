package com.example.family_wallet.utils;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;
import com.google.gson.Gson;
import java.util.HashMap;
import java.util.Map;

public class CurrencyPreferences {
    private static final String TAG = "CurrencyPreferences";
    private static final String PREFS_NAME = "CurrencyPrefs";
    private static final String KEY_SELECTED_CURRENCY = "selected_currency";
    private static final String KEY_SELECTED_CURRENCY_NAME = "selected_currency_name";
    private static final String KEY_CURRENCY_RATES = "currency_rates";
    private static final String KEY_BASE_CURRENCY = "base_currency";

    private static CurrencyPreferences instance;
    private final SharedPreferences prefs;
    private final Gson gson = new Gson();

    // Currency symbols and names
    private static final Map<String, String> CURRENCY_SYMBOLS = new HashMap<String, String>() {{
        put("LKR", "රු");  // Sri Lankan Rupee
        put("USD", "$");
        put("EUR", "€");
        put("GBP", "£");
        put("INR", "₹");
        put("AUD", "A$");
        put("CAD", "C$");
        put("JPY", "¥");
        put("CNY", "¥");
        put("SGD", "S$");
        put("AED", "د.إ");
        put("MYR", "RM");
        put("THB", "฿");
        put("IDR", "Rp");
        put("KRW", "₩");
    }};

    private static final Map<String, String> CURRENCY_NAMES = new HashMap<String, String>() {{
        put("LKR", "Sri Lankan Rupee");
        put("USD", "US Dollar");
        put("EUR", "Euro");
        put("GBP", "British Pound");
        put("INR", "Indian Rupee");
        put("AUD", "Australian Dollar");
        put("CAD", "Canadian Dollar");
        put("JPY", "Japanese Yen");
        put("CNY", "Chinese Yuan");
        put("SGD", "Singapore Dollar");
        put("AED", "UAE Dirham");
        put("MYR", "Malaysian Ringgit");
        put("THB", "Thai Baht");
        put("IDR", "Indonesian Rupiah");
        put("KRW", "South Korean Won");
    }};

    private static final Map<String, String> CURRENCY_NAMES_TA = new HashMap<String, String>() {{
        put("LKR", "இலங்கை ரூபாய்");
        put("USD", "அமெரிக்க டாலர்");
        put("EUR", "யூரோ");
        put("GBP", "பிரிட்டிஷ் பவுண்ட்");
        put("INR", "இந்திய ரூபாய்");
        put("AUD", "ஆஸ்திரேலிய டாலர்");
        put("CAD", "கனேடிய டாலர்");
        put("JPY", "ஜப்பானிய யென்");
        put("CNY", "சீன யுவான்");
        put("SGD", "சிங்கப்பூர் டாலர்");
        put("AED", "ஐக்கிய அரபு எமிரேட்ஸ் திர்ஹாம்");
        put("MYR", "மலேசிய ரிங்கிட்");
        put("THB", "தாய்லாந்து பாட்");
        put("IDR", "இந்தோனேசிய ருபியா");
        put("KRW", "தென் கொரிய வான்");
    }};

    private CurrencyPreferences(Context context) {
        prefs = context.getApplicationContext()
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public static synchronized CurrencyPreferences getInstance(Context context) {
        if (instance == null) {
            instance = new CurrencyPreferences(context);
        }
        return instance;
    }

    // Save selected currency
    public void saveSelectedCurrency(String currencyCode, String currencyName) {
        prefs.edit()
                .putString(KEY_SELECTED_CURRENCY, currencyCode)
                .putString(KEY_SELECTED_CURRENCY_NAME, currencyName)
                .apply();

        Log.d(TAG, "Saved currency: " + currencyCode + " - " + currencyName);
    }

    // Get selected currency code
    public String getSelectedCurrencyCode() {
        return prefs.getString(KEY_SELECTED_CURRENCY, "LKR");
    }

    // Get selected currency name
    public String getSelectedCurrencyName() {
        return prefs.getString(KEY_SELECTED_CURRENCY_NAME, "Sri Lankan Rupee");
    }

    // Get currency symbol
    public String getCurrencySymbol() {
        String code = getSelectedCurrencyCode();
        return CURRENCY_SYMBOLS.getOrDefault(code, code + " ");
    }

    // Get currency symbol for specific code
    public String getCurrencySymbol(String currencyCode) {
        return CURRENCY_SYMBOLS.getOrDefault(currencyCode, currencyCode + " ");
    }

    // Get currency name
    public String getCurrencyName(String currencyCode) {
        return CURRENCY_NAMES.getOrDefault(currencyCode, currencyCode);
    }

    // Get currency name in Tamil
    public String getCurrencyNameTamil(String currencyCode) {
        return CURRENCY_NAMES_TA.getOrDefault(currencyCode, getCurrencyName(currencyCode));
    }

    // Save currency rates
    public void saveCurrencyRates(Map<String, Double> rates, String baseCurrency) {
        String ratesJson = gson.toJson(rates);
        prefs.edit()
                .putString(KEY_CURRENCY_RATES, ratesJson)
                .putString(KEY_BASE_CURRENCY, baseCurrency)
                .putLong("rates_timestamp", System.currentTimeMillis())
                .apply();

        Log.d(TAG, "Saved " + rates.size() + " currency rates with base: " + baseCurrency);
    }

    // Get currency rates
    @SuppressWarnings("unchecked")
    public Map<String, Double> getCurrencyRates() {
        String ratesJson = prefs.getString(KEY_CURRENCY_RATES, "{}");
        try {
            return gson.fromJson(ratesJson, Map.class);
        } catch (Exception e) {
            Log.e(TAG, "Error parsing rates JSON: " + e.getMessage());
            return new HashMap<>();
        }
    }

    // Check if rates are fresh (less than 1 hour old)
    public boolean areRatesFresh() {
        long lastUpdate = prefs.getLong("rates_timestamp", 0);
        long currentTime = System.currentTimeMillis();
        return (currentTime - lastUpdate) < 3600000; // 1 hour
    }

    // Convert amount from one currency to another
    public double convertCurrency(double amount, String fromCurrency, String toCurrency) {
        if (fromCurrency.equals(toCurrency)) {
            return amount;
        }

        Map<String, Double> rates = getCurrencyRates();
        String baseCurrency = prefs.getString(KEY_BASE_CURRENCY, "USD");

        // If we have USD as base, convert via USD
        if (baseCurrency.equals("USD")) {
            Double fromRate = rates.get(fromCurrency);
            Double toRate = rates.get(toCurrency);

            if (fromRate != null && toRate != null) {
                // Convert amount to USD first, then to target currency
                double amountInUSD = amount / fromRate;
                return amountInUSD * toRate;
            }
        }

        Log.w(TAG, "Could not convert " + fromCurrency + " to " + toCurrency);
        return amount; // Fallback
    }

    // Format amount with currency symbol
    // Format amount with currency symbol
    public String formatAmount(double amount) {
        String symbol = getCurrencySymbol();
        String code = getSelectedCurrencyCode();

        // Different formatting based on currency
        switch (code) {
            case "LKR":
            case "INR":
            case "IDR":
                // Sri Lankan/Indian format: ₹ 1,250.00 (not 1.250,00)
                return symbol + " " + String.format("%,.2f", amount);
            case "JPY":
            case "KRW":
                // No decimal places
                return symbol + " " + String.format("%,.0f", amount);
            case "EUR":
            case "GBP":
                // European format: € 1.250,00
                return symbol + " " + String.format("%,.2f", amount).replace(',', 'X').replace('.', ',').replace('X', '.');
            default:
                return symbol + " " + String.format("%,.2f", amount);
        }
    }

    // Format amount with specific currency code
    public String formatAmount(double amount, String currencyCode) {
        String symbol = getCurrencySymbol(currencyCode);

        switch (currencyCode) {
            case "LKR":
            case "INR":
            case "IDR":
                return symbol + " " + String.format("%,.2f", amount);
            case "JPY":
            case "KRW":
                return symbol + " " + String.format("%,.0f", amount);
            default:
                return symbol + " " + String.format("%,.2f", amount);
        }
    }

    // Clear all currency data
    public void clear() {
        prefs.edit().clear().apply();
        Log.d(TAG, "Cleared all currency data");
    }
}
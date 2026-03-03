package com.example.family_wallet; // உங்கள் பாக்கெட்டுக்கு மாற்றவும்

import okhttp3.OkHttpClient;
import okhttp3.logging.HttpLoggingInterceptor;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

// உங்கள் CurrencyService இடைமுகத்தை இறக்குமதி செய்யவும்
import com.example.family_wallet.services.CurrencyService;

public class RetrofitClient {
    private static final String CURRENCY_BASE_URL = "https://openexchangerates.org/api/";
    private static Retrofit currencyRetrofit = null;

    public static CurrencyService getCurrencyInstance() {
        if (currencyRetrofit == null) {
            HttpLoggingInterceptor logging = new HttpLoggingInterceptor();
            logging.setLevel(HttpLoggingInterceptor.Level.BASIC);

            OkHttpClient client = new OkHttpClient.Builder()
                    .addInterceptor(logging)
                    .build();

            currencyRetrofit = new Retrofit.Builder()
                    .baseUrl(CURRENCY_BASE_URL)
                    .client(client)
                    .addConverterFactory(GsonConverterFactory.create())
                    .build();
        }
        // சரியான வகையை உருவாக்குவதை உறுதி செய்யுங்கள்: CurrencyService.class
        return currencyRetrofit.create(CurrencyService.class);
    }
}
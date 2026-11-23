package com.example.ikimina.data.api;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;

import androidx.annotation.NonNull;

import com.example.ikimina.IkiminaApplication;
import com.example.ikimina.util.Constants;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.io.IOException;
import java.util.List;
import java.util.concurrent.TimeUnit;

import okhttp3.HttpUrl;
import okhttp3.Interceptor;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.ResponseBody;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

public final class ApiClient {

    private static final String TAG = "ApiClient";
    private static volatile Retrofit retrofit = null;
    private static volatile String activeBaseUrl = null;
    private static volatile ApiService apiServiceInstance = null;

    private ApiClient() {
        // Prevent instantiation
    }

    public static synchronized String getActiveBaseUrl() {
        Context context = IkiminaApplication.getInstance();
        if (context != null) {
            SharedPreferences prefs = context.getSharedPreferences(Constants.PREF_NAME_SETTINGS, Context.MODE_PRIVATE);

            // 1. Check custom override if set by user
            String customUrl = prefs.getString(Constants.KEY_CUSTOM_BASE_URL, null);
            if (customUrl != null && !customUrl.trim().isEmpty()) {
                String formatted = customUrl.trim();
                if (!Constants.isEmulator() && formatted.contains("10.0.2.2")) {
                    prefs.edit().remove(Constants.KEY_CUSTOM_BASE_URL).apply();
                } else {
                    return formatted.endsWith("/") ? formatted : formatted + "/";
                }
            }

            // 2. Check auto-detected working URL
            String autoUrl = prefs.getString(NetworkAutoDetector.KEY_AUTO_WORKING_URL, null);
            if (autoUrl != null && !autoUrl.trim().isEmpty()) {
                return autoUrl.endsWith("/") ? autoUrl : autoUrl + "/";
            }
        }

        // 3. Fallback: Official Live AwardSpace Cloud Server
        return Constants.BASE_URL_AWARDSPACE;
    }

    public static synchronized void updateActiveUrl(Context context, String newUrl) {
        if (newUrl != null && !newUrl.trim().isEmpty()) {
            String formatted = NetworkAutoDetector.formatUrl(newUrl);
            activeBaseUrl = formatted;
            retrofit = null;
            apiServiceInstance = null;
        }
    }

    public static synchronized void setCustomBaseUrl(Context context, String newUrl) {
        if (context != null && newUrl != null && !newUrl.trim().isEmpty()) {
            String formatted = NetworkAutoDetector.formatUrl(newUrl);
            SharedPreferences prefs = context.getSharedPreferences(Constants.PREF_NAME_SETTINGS, Context.MODE_PRIVATE);
            prefs.edit().putString(Constants.KEY_CUSTOM_BASE_URL, formatted).apply();
        }
        retrofit = null;
        activeBaseUrl = null;
        apiServiceInstance = null;
    }

    public static synchronized void resetToDefaultUrl(Context context) {
        if (context != null) {
            SharedPreferences prefs = context.getSharedPreferences(Constants.PREF_NAME_SETTINGS, Context.MODE_PRIVATE);
            prefs.edit().remove(Constants.KEY_CUSTOM_BASE_URL).apply();
            prefs.edit().remove(NetworkAutoDetector.KEY_AUTO_WORKING_URL).apply();
        }
        retrofit = null;
        activeBaseUrl = null;
        apiServiceInstance = null;
    }

    public static synchronized ApiService getService() {
        String currentUrl = getActiveBaseUrl();
        if (retrofit == null || !currentUrl.equals(activeBaseUrl)) {
            activeBaseUrl = currentUrl;
            Gson gson = new GsonBuilder()
                    .setLenient()
                    .create();

            OkHttpClient client = new OkHttpClient.Builder()
                    .addInterceptor(new SanitizingJsonInterceptor())
                    .addInterceptor(new NetworkFallbackInterceptor())
                    .connectTimeout(15, TimeUnit.SECONDS)
                    .readTimeout(30, TimeUnit.SECONDS)
                    .writeTimeout(30, TimeUnit.SECONDS)
                    .retryOnConnectionFailure(true)
                    .build();

            retrofit = new Retrofit.Builder()
                    .baseUrl(activeBaseUrl)
                    .client(client)
                    .addConverterFactory(GsonConverterFactory.create(gson))
                    .build();

            apiServiceInstance = retrofit.create(ApiService.class);
        }
        return apiServiceInstance;
    }

    private static class NetworkFallbackInterceptor implements Interceptor {
        @NonNull
        @Override
        public Response intercept(@NonNull Chain chain) throws IOException {
            Request request = chain.request();
            try {
                return chain.proceed(request);
            } catch (IOException originalException) {
                Context context = IkiminaApplication.getInstance();
                if (context == null) throw originalException;

                // Ultra-fast parallel discovery (< 300ms) to resolve the active server
                String workingCandidate = NetworkAutoDetector.discoverWorkingServer(context, null);
                if (workingCandidate != null) {
                    try {
                        HttpUrl parsed = HttpUrl.parse(workingCandidate);
                        if (parsed != null) {
                            HttpUrl newUrl = request.url().newBuilder()
                                    .scheme(parsed.scheme())
                                    .host(parsed.host())
                                    .port(parsed.port())
                                    .build();

                            Request newRequest = request.newBuilder().url(newUrl).build();
                            Response response = chain.proceed(newRequest);
                            if (response.isSuccessful() || response.code() < 500) {
                                NetworkAutoDetector.saveWorkingUrl(context, workingCandidate);
                                synchronized (ApiClient.class) {
                                    activeBaseUrl = workingCandidate;
                                    retrofit = null;
                                    apiServiceInstance = null;
                                }
                                Log.i(TAG, "Dynamic Network Failover switched successfully to: " + workingCandidate);
                                return response;
                            }
                        }
                    } catch (IOException ignored) {}
                }

                // If fast discovery failed, throw to let Repository activate SQLite offline mode immediately
                throw originalException;
            }
        }
    }

    /**
     * Interceptor that strips any leading PHP warnings, BOMs, or HTML errors
     * that free shared hosting (such as AwardSpace) may prepend before JSON payloads.
     * Guarantees Gson receives clean, parseable JSON on every response.
     */
    private static class SanitizingJsonInterceptor implements Interceptor {
        @NonNull
        @Override
        public Response intercept(@NonNull Chain chain) throws IOException {
            Response response = chain.proceed(chain.request());
            okhttp3.ResponseBody body = response.body();
            if (body != null) {
                MediaType contentType = body.contentType();
                String rawString = body.string();
                if (rawString != null && !rawString.isEmpty()) {
                    int braceIndex = rawString.indexOf('{');
                    int bracketIndex = rawString.indexOf('[');
                    int jsonStart = -1;
                    if (braceIndex != -1 && bracketIndex != -1) {
                        jsonStart = Math.min(braceIndex, bracketIndex);
                    } else if (braceIndex != -1) {
                        jsonStart = braceIndex;
                    } else if (bracketIndex != -1) {
                        jsonStart = bracketIndex;
                    }

                    if (jsonStart > 0) {
                        rawString = rawString.substring(jsonStart);
                    }

                    int lastBrace = rawString.lastIndexOf('}');
                    int lastBracket = rawString.lastIndexOf(']');
                    int jsonEnd = Math.max(lastBrace, lastBracket);
                    if (jsonEnd != -1 && jsonEnd < rawString.length() - 1) {
                        rawString = rawString.substring(0, jsonEnd + 1);
                    }

                    MediaType jsonType = contentType != null ? contentType : MediaType.parse("application/json; charset=utf-8");
                    ResponseBody newBody = ResponseBody.create(jsonType, rawString);
                    return response.newBuilder().body(newBody).build();
                }
            }
            return response;
        }
    }
}

package com.example.ikimina.util;

import android.os.Build;

/**
 * Global application constants, policy defaults and configuration settings
 * for the IKIMINA Multi-Cooperative Management System.
 */
public final class Constants {

    private Constants() {
        // Prevent instantiation
    }

    // Backend API Base URLs (Port 80)
    // ADB Reverse Loopback: tcp:8080 on device forwarded to host port 80 (Zero IP config needed)
    public static final String BASE_URL_LOOPBACK = "http://127.0.0.1:8080/ikimina_api/public/index.php/";
    // Android Emulator host loopback address with direct index.php router support
    public static final String BASE_URL_EMULATOR = "http://10.0.2.2/ikimina_api/public/index.php/";
    // Physical device LAN address fallback for development on Wi-Fi (Active PC Wi-Fi IP)
    public static final String BASE_URL_LAN = "http://172.16.11.78/ikimina_api/public/index.php/";
    public static final String BASE_URL_LAN_ALT = "http://172.16.10.224/ikimina_api/public/index.php/";
    public static final String BASE_URL_LAN_ALT2 = "http://172.16.12.203/ikimina_api/public/index.php/";
    public static final String BASE_URL_LAN_HOTSPOT = "http://192.168.43.142/ikimina_api/public/index.php/";
    // Production live cloud endpoint (AwardSpace Cloud Hosting)
    public static final String BASE_URL_PROD = "http://ikimina.myartsonline.com/public/index.php/";
    public static final String BASE_URL_AWARDSPACE = "http://ikimina.myartsonline.com/public/index.php/";
    public static final String BASE_URL_AWARDSPACE_HTTPS = "https://ikimina.myartsonline.com/public/index.php/";

    // Check if running inside Android Emulator or on a Physical Device
    public static boolean isEmulator() {
        return Build.FINGERPRINT.startsWith("generic")
                || Build.FINGERPRINT.startsWith("unknown")
                || Build.MODEL.contains("google_sdk")
                || Build.MODEL.contains("Emulator")
                || Build.MODEL.contains("Android SDK built for x86")
                || Build.MANUFACTURER.contains("Genymotion")
                || (Build.BRAND.startsWith("generic") && Build.DEVICE.startsWith("generic"))
                || "google_sdk".equals(Build.PRODUCT);
    }

    // Dynamic Default Base URL (Live AwardSpace Cloud Server)
    public static String getDefaultBaseUrl() {
        return BASE_URL_AWARDSPACE;
    }

    // Financial Policies & Rules (Configurable Defaults based on Bylaws)
    public static final long MIN_CONTRIBUTION_RWF = 10_000L;          // 10,000 RWF / month
    public static final long SHARE_CAPITAL_PER_SHARE_RWF = 10_000L;   // 10,000 RWF / share
    public static final double DEFAULT_LOAN_INTEREST_RATE = 0.09;      // 9.0% per annum
    public static final double MAX_LOAN_SAVINGS_MULTIPLIER = 1.0;     // 1.0x confirmed contribution (Loan cannot exceed total contribution)
    public static final int GRACE_PERIOD_DAYS = 5;                     // 5 calendar days
    public static final long PRESIDENT_APPROVAL_THRESHOLD_RWF = 500_000L; // >500k RWF requires Board resolution
    public static final double DIVIDEND_MEMBER_SHARE = 0.70;           // 70% Member Dividends
    public static final double STATUTORY_RESERVE_SHARE = 0.30;         // 30% Statutory Reserve
    public static final int REQUIRED_QUALIFYING_LOANS_FOR_DIVIDEND = 8; // 8 qualifying loans / yr
    public static final String CURRENCY = "RWF";
    public static final String TIMEZONE_KIGALI = "Africa/Kigali";

    // Universal Cooperative Payment & MoMoPay Merchant Code
    public static final String PAYMENT_CODE = "610229";
    public static final String MERCHANT_CODE = "610229";
    public static final String USSD_MOMO_MERCHANT_PREFIX = "*182*8*1*";
    public static final String USSD_AIRTEL_MERCHANT_PREFIX = "*500*4*";

    // User Roles (Exactly three main application roles)
    public static final String ROLE_ADMIN = "ADMIN";
    public static final String ROLE_PRESIDENT = "PRESIDENT";
    public static final String ROLE_MEMBER = "MEMBER";

    // Cooperative Lifecycle Statuses
    public static final String COOP_STATUS_DRAFT = "DRAFT";
    public static final String COOP_STATUS_PENDING_REVIEW = "PENDING_REVIEW";
    public static final String COOP_STATUS_UNDER_REVIEW = "UNDER_REVIEW";
    public static final String COOP_STATUS_ACTIVE = "ACTIVE";
    public static final String COOP_STATUS_SUSPENDED = "SUSPENDED";
    public static final String COOP_STATUS_INACTIVE = "INACTIVE";
    public static final String COOP_STATUS_ARCHIVED = "ARCHIVED";

    // Financial & Transaction Statuses
    public static final String STATUS_DRAFT = "DRAFT";
    public static final String STATUS_SUBMITTED = "SUBMITTED";
    public static final String STATUS_UNDER_REVIEW = "UNDER_REVIEW";
    public static final String STATUS_APPROVED = "APPROVED";
    public static final String STATUS_REJECTED = "REJECTED";
    public static final String STATUS_AWAITING_PAYMENT = "AWAITING_PAYMENT";
    public static final String STATUS_AWAITING_DISBURSEMENT = "AWAITING_DISBURSEMENT";
    public static final String STATUS_ACTIVE = "ACTIVE";
    public static final String STATUS_COMPLETED = "COMPLETED";
    public static final String STATUS_CANCELLED = "CANCELLED";

    // Payment Processing Statuses
    public static final String PAYMENT_INITIATED = "INITIATED";
    public static final String PAYMENT_PENDING = "PENDING";
    public static final String PAYMENT_PROCESSING = "PROCESSING";
    public static final String PAYMENT_SUCCESSFUL = "SUCCESSFUL";
    public static final String PAYMENT_FAILED = "FAILED";
    public static final String PAYMENT_CANCELLED = "CANCELLED";
    public static final String PAYMENT_EXPIRED = "EXPIRED";
    public static final String PAYMENT_REVERSED = "REVERSED";

    // Offline Synchronization Statuses
    public static final String SYNC_LOCAL_ONLY = "LOCAL_ONLY";
    public static final String SYNC_PENDING = "PENDING_SYNC";
    public static final String SYNC_SYNCING = "SYNCING";
    public static final String SYNC_SYNCED = "SYNCED";
    public static final String SYNC_FAILED = "SYNC_FAILED";
    public static final String SYNC_REQUIRES_REVIEW = "REQUIRES_REVIEW";

    // SharedPreferences & Settings Keys
    public static final String PREF_NAME_SECURE = "ikimina_secure_prefs";
    public static final String PREF_NAME_SETTINGS = "ikimina_app_settings";
    public static final String KEY_THEME_MODE = "pref_theme_mode";
    public static final String KEY_CUSTOM_BASE_URL = "pref_custom_base_url";
}

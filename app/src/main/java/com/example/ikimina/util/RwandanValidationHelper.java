package com.example.ikimina.util;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Utility helper enforcing national Rwandan KYC, National ID, and Telco standards,
 * as well as financial amount-in-words conversion in English and Kinyarwanda.
 */
public final class RwandanValidationHelper {

    // 16-digit Rwandan National ID: Starts with 1, followed by 4-digit birth year (e.g. 2000), then 11 digits
    private static final Pattern RWANDAN_NID_PATTERN = Pattern.compile("^1(19\\d{2}|20[0-2]\\d)\\d{11}$");

    // Rwandan phone numbers: MTN (078, 079) or Airtel (072, 073)
    private static final Pattern RWANDAN_PHONE_PATTERN = Pattern.compile("^(?:\\+250|250|0)?(7[2389]\\d{7})$");

    private RwandanValidationHelper() {
        // Utility class
    }

    /**
     * Validates whether the given string is a valid Rwandan National ID (NID/Indangamuntu).
     * Rule: Exactly 16 digits, starts with 1, followed by 4-digit birth year (e.g. 2000), then 11 digits.
     */
    public static boolean isValidRwandanNID(String nid) {
        if (nid == null) return false;
        String clean = nid.trim().replaceAll("\\s+", "");
        return clean.length() == 16 && RWANDAN_NID_PATTERN.matcher(clean).matches();
    }

    /**
     * Returns an informative validation message if the NID is invalid.
     */
    public static String getNIDValidationMessage(String nid) {
        if (nid == null || nid.trim().isEmpty()) {
            return "Indangamuntu irakenewe / National ID is required";
        }
        String clean = nid.trim().replaceAll("\\s+", "");
        if (clean.length() != 16) {
            return "Indangamuntu igomba kuba igizwe n'imibare 16 / NID must be 16 digits (found " + clean.length() + ")";
        }
        if (!clean.startsWith("1")) {
            return "Indangamuntu y'u Rwanda igomba gutangizwa na 1 / Rwandan NID must start with 1 (e.g. 1 2000...)";
        }
        try {
            int year = Integer.parseInt(clean.substring(1, 5));
            int currentYear = java.util.Calendar.getInstance().get(java.util.Calendar.YEAR);
            if (year < 1920 || year > currentYear) {
                return "Umwaka w'amavuko ugomba kuba umwaka nyakuri (urugero: 2000) / Birth year must be valid (e.g. 2000)";
            }
        } catch (Exception e) {
            return "Umwaka w'amavuko ugomba kuba imibare 4 (urugero: 2000) / Birth year must be 4 digits (e.g. 2000)";
        }
        if (!clean.matches("^\\d{16}$")) {
            return "Indangamuntu igomba kuba igizwe n'imibare gusa / National ID must contain only digits";
        }
        return "Indangamuntu ntabwo yujuje ibisabwa / Invalid Rwandan National ID format (1 + Year + 11 digits)";
    }

    /**
     * Validates whether the given string is a valid Rwandan telephone number.
     */
    public static boolean isValidRwandanPhone(String phone) {
        if (phone == null) return false;
        String clean = phone.trim().replaceAll("[\\s\\-\\(\\)]", "");
        return RWANDAN_PHONE_PATTERN.matcher(clean).matches();
    }

    /**
     * Formats any valid Rwandan phone number to standard international format: +250 7XX XXX XXX.
     */
    public static String formatRwandanPhone(String phone) {
        if (phone == null) return "";
        String clean = phone.trim().replaceAll("[\\s\\-\\(\\)]", "");
        Matcher matcher = RWANDAN_PHONE_PATTERN.matcher(clean);
        if (matcher.find()) {
            String national = matcher.group(1); // 7XXXXXXXX
            return "+250 " + national.substring(0, 3) + " " + national.substring(3, 6) + " " + national.substring(6);
        }
        return phone;
    }

    /**
     * Converts a financial amount into words for formal receipts and statements.
     */
    public static String convertAmountToWords(double amount, boolean isKinyarwanda) {
        long wholePart = (long) Math.floor(amount);
        if (wholePart <= 0) {
            return isKinyarwanda ? "Amafaranga zeru y'u Rwanda gusa" : "Zero Rwandan Francs only";
        }

        if (isKinyarwanda) {
            return "Amafaranga " + convertNumberToKinyarwanda(wholePart) + " y'u Rwanda gusa";
        } else {
            return convertNumberToEnglish(wholePart) + " Rwandan Francs only";
        }
    }

    private static final String[] EN_ONES = {
            "", "One", "Two", "Three", "Four", "Five", "Six", "Seven", "Eight", "Nine",
            "Ten", "Eleven", "Twelve", "Thirteen", "Fourteen", "Fifteen", "Sixteen",
            "Seventeen", "Eighteen", "Nineteen"
    };

    private static final String[] EN_TENS = {
            "", "", "Twenty", "Thirty", "Forty", "Fifty", "Sixty", "Seventy", "Eighty", "Ninety"
    };

    private static String convertNumberToEnglish(long n) {
        if (n == 0) return "";
        if (n < 20) return EN_ONES[(int) n];
        if (n < 100) return EN_TENS[(int) (n / 10)] + ((n % 10 != 0) ? " " + EN_ONES[(int) (n % 10)] : "");
        if (n < 1000) return EN_ONES[(int) (n / 100)] + " Hundred" + ((n % 100 != 0) ? " " + convertNumberToEnglish(n % 100) : "");
        if (n < 1000000) return convertNumberToEnglish(n / 1000) + " Thousand" + ((n % 1000 != 0) ? " " + convertNumberToEnglish(n % 1000) : "");
        if (n < 1000000000) return convertNumberToEnglish(n / 1000000) + " Million" + ((n % 1000000 != 0) ? " " + convertNumberToEnglish(n % 1000000) : "");
        return convertNumberToEnglish(n / 1000000000) + " Billion" + ((n % 1000000000 != 0) ? " " + convertNumberToEnglish(n % 1000000000) : "");
    }

    private static String convertNumberToKinyarwanda(long n) {
        if (n == 0) return "zeru";
        if (n >= 1000000) {
            long millions = n / 1000000;
            long rem = n % 1000000;
            String mStr = (millions == 1) ? "miliyoni imwe" : "miliyoni " + millions;
            return rem == 0 ? mStr : mStr + " na " + convertNumberToKinyarwanda(rem);
        }
        if (n >= 1000) {
            long thousands = n / 1000;
            long rem = n % 1000;
            String tStr = (thousands == 1) ? "igihumbi kimwe" : "ibihumbi " + thousands;
            return rem == 0 ? tStr : tStr + " na " + convertNumberToKinyarwanda(rem);
        }
        if (n >= 100) {
            long hundreds = n / 100;
            long rem = n % 100;
            String hStr = (hundreds == 1) ? "ijana" : "magana " + hundreds;
            return rem == 0 ? hStr : hStr + " na " + rem;
        }
        return String.valueOf(n);
    }
}

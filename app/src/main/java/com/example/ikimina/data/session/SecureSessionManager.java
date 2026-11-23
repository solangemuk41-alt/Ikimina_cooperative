package com.example.ikimina.data.session;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;

import androidx.security.crypto.EncryptedSharedPreferences;
import androidx.security.crypto.MasterKey;

import com.example.ikimina.util.Constants;

import java.io.IOException;
import java.security.GeneralSecurityException;

/**
 * Manages authentication tokens and active session parameters.
 * Sensitive tokens are secured using Android Keystore-backed EncryptedSharedPreferences.
 */
public class SecureSessionManager {

    private static final String TAG = "SecureSessionManager";

    private static final String KEY_AUTH_TOKEN = "jwt_access_token";
    private static final String KEY_REFRESH_TOKEN = "jwt_refresh_token";
    private static final String KEY_USER_ID = "session_user_id";
    private static final String KEY_USER_ROLE = "session_user_role";
    private static final String KEY_USER_NAME = "session_user_name";
    private static final String KEY_USER_EMAIL = "session_user_email";
    private static final String KEY_USER_PHONE = "session_user_phone";
    private static final String KEY_COOPERATIVE_ID = "session_coop_id";
    private static final String KEY_COOPERATIVE_NAME = "session_coop_name";
    private static final String KEY_MEMBER_NUMBER = "session_member_number";
    private static final String KEY_MUST_CHANGE_PASSWORD = "session_must_change_password";
    private static final String KEY_PROFILE_PHOTO = "session_profile_photo";
    private static final String KEY_NATIONAL_ID = "session_national_id";
    private static final String KEY_PROVINCE = "session_province";
    private static final String KEY_DISTRICT = "session_district";
    private static final String KEY_SECTOR = "session_sector";
    private static final String KEY_CELL = "session_cell";
    private static final String KEY_VILLAGE = "session_village";

    // Biometric Owner Storage
    private static final String KEY_BIOMETRIC_ENABLED = "pref_biometric_enabled";
    private static final String KEY_BIOMETRIC_OWNER_ID = "pref_biometric_owner_id";
    private static final String KEY_BIOMETRIC_OWNER_EMAIL = "pref_biometric_owner_email";
    private static final String KEY_BIOMETRIC_OWNER_NAME = "pref_biometric_owner_name";
    private static final String KEY_BIOMETRIC_OWNER_ROLE = "pref_biometric_owner_role";
    private static final String KEY_BIOMETRIC_OWNER_COOP_ID = "pref_biometric_owner_coop_id";
    private static final String KEY_BIOMETRIC_OWNER_COOP_NAME = "pref_biometric_owner_coop_name";
    private static final String KEY_BIOMETRIC_OWNER_MEMBER_NO = "pref_biometric_owner_member_no";
    private static final String KEY_BIOMETRIC_OWNER_TOKEN = "pref_biometric_owner_token";

    // Cryptographic Session Signature & Anti-Tamper Security Keys
    private static final String KEY_SESSION_SIGNATURE = "pref_session_signature";
    private static final String KEY_LAST_ACTIVITY_TIME = "pref_last_activity_time";
    private static final String SESSION_SALT = "IKIMINA_COOP_HMAC_SALT_2026_BNR_RCA";

    private static SecureSessionManager instance;
    private SharedPreferences securePrefs;

    private SecureSessionManager(Context context) {
        try {
            MasterKey masterKey = new MasterKey.Builder(context)
                    .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                    .build();

            securePrefs = EncryptedSharedPreferences.create(
                    context,
                    Constants.PREF_NAME_SECURE,
                    masterKey,
                    EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                    EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            );
        } catch (GeneralSecurityException | IOException e) {
            Log.e(TAG, "EncryptedSharedPreferences initialization failed, falling back to standard prefs", e);
            securePrefs = context.getSharedPreferences(Constants.PREF_NAME_SECURE, Context.MODE_PRIVATE);
        }
    }

    public static synchronized SecureSessionManager getInstance(Context context) {
        if (instance == null) {
            instance = new SecureSessionManager(context.getApplicationContext());
        }
        return instance;
    }

    private String computeSessionSignature(long userId, String role, String email, Long coopId) {
        String data = userId + ":" + (role != null ? role : "") + ":" + (email != null ? email : "") + ":"
                + (coopId != null ? coopId : -1L) + ":" + SESSION_SALT;
        return com.example.ikimina.util.CryptoLedgerHelper.sha256(data);
    }

    public boolean isSessionTampered() {
        String token = getAuthToken();
        if (token == null || token.trim().isEmpty()) return false;
        String storedSig = securePrefs.getString(KEY_SESSION_SIGNATURE, null);
        if (storedSig == null) return false;
        long uid = getUserId();
        String role = getUserRole();
        String email = getUserEmail();
        Long coopId = getCooperativeId();
        String expected = computeSessionSignature(uid, role, email, coopId);
        return !storedSig.equals(expected);
    }

    public void saveSession(String token, String refreshToken, long userId, String role,
                            String name, String email, Long cooperativeId, String cooperativeName, String memberNumber,
                            boolean mustChangePassword) {
        saveSession(token, refreshToken, userId, role, name, email, cooperativeId, cooperativeName, memberNumber, mustChangePassword, null, null, null, null, null, null, null);
    }

    public void saveSession(String token, String refreshToken, long userId, String role,
                            String name, String email, Long cooperativeId, String cooperativeName, String memberNumber,
                            boolean mustChangePassword, String profilePhoto, String nationalId,
                            String province, String district, String sector, String cell, String village) {
        String sig = computeSessionSignature(userId, role, email, cooperativeId);
        android.content.SharedPreferences.Editor editor = securePrefs.edit()
                .putString(KEY_AUTH_TOKEN, token)
                .putString(KEY_REFRESH_TOKEN, refreshToken)
                .putLong(KEY_USER_ID, userId)
                .putString(KEY_USER_ROLE, role)
                .putString(KEY_USER_NAME, name)
                .putString(KEY_USER_EMAIL, email)
                .putLong(KEY_COOPERATIVE_ID, cooperativeId != null ? cooperativeId : -1L)
                .putString(KEY_COOPERATIVE_NAME, cooperativeName)
                .putString(KEY_MEMBER_NUMBER, memberNumber)
                .putBoolean(KEY_MUST_CHANGE_PASSWORD, mustChangePassword)
                .putString(KEY_SESSION_SIGNATURE, sig)
                .putLong(KEY_LAST_ACTIVITY_TIME, System.currentTimeMillis());

        if (profilePhoto != null && !profilePhoto.trim().isEmpty() && !"null".equalsIgnoreCase(profilePhoto.trim())) { editor.putString(KEY_PROFILE_PHOTO, profilePhoto.trim()); } else { editor.remove(KEY_PROFILE_PHOTO); }
        if (nationalId != null && !nationalId.trim().isEmpty() && !"null".equalsIgnoreCase(nationalId.trim())) { editor.putString(KEY_NATIONAL_ID, nationalId.trim()); } else { editor.remove(KEY_NATIONAL_ID); }
        if (province != null && !province.trim().isEmpty()) { editor.putString(KEY_PROVINCE, province.trim()); } else { editor.remove(KEY_PROVINCE); }
        if (district != null && !district.trim().isEmpty()) { editor.putString(KEY_DISTRICT, district.trim()); } else { editor.remove(KEY_DISTRICT); }
        if (sector != null && !sector.trim().isEmpty()) { editor.putString(KEY_SECTOR, sector.trim()); } else { editor.remove(KEY_SECTOR); }
        if (cell != null && !cell.trim().isEmpty()) { editor.putString(KEY_CELL, cell.trim()); } else { editor.remove(KEY_CELL); }
        if (village != null && !village.trim().isEmpty()) { editor.putString(KEY_VILLAGE, village.trim()); } else { editor.remove(KEY_VILLAGE); }

        editor.apply();
    }

    public void saveSession(String token, String refreshToken, long userId, String role,
                            String name, String email, Long cooperativeId, String cooperativeName, String memberNumber) {
        saveSession(token, refreshToken, userId, role, name, email, cooperativeId, cooperativeName, memberNumber, false);
    }

    public void saveSession(String token, long userId, String role,
                            String name, String email, Long cooperativeId, String cooperativeName, String memberNumber) {
        saveSession(token, null, userId, role, name, email, cooperativeId, cooperativeName, memberNumber, false);
    }

    public void saveSession(String token, long userId, String role,
                            String name, String email, Long cooperativeId, String cooperativeName, String memberNumber,
                            boolean mustChangePassword) {
        saveSession(token, null, userId, role, name, email, cooperativeId, cooperativeName, memberNumber, mustChangePassword);
    }

    public boolean isMustChangePassword() {
        return securePrefs.getBoolean(KEY_MUST_CHANGE_PASSWORD, false);
    }

    public void setMustChangePassword(boolean mustChange) {
        securePrefs.edit().putBoolean(KEY_MUST_CHANGE_PASSWORD, mustChange).apply();
    }

    public boolean isLoggedIn() {
        String token = getAuthToken();
        if (token == null || token.trim().isEmpty()) return false;
        if (isSessionTampered()) {
            clearSession();
            return false;
        }
        return true;
    }

    public void recordUserInteraction() {
        securePrefs.edit().putLong(KEY_LAST_ACTIVITY_TIME, System.currentTimeMillis()).apply();
    }

    public long getLastActivityTime() {
        return securePrefs.getLong(KEY_LAST_ACTIVITY_TIME, System.currentTimeMillis());
    }

    public String getAuthToken() {
        return securePrefs.getString(KEY_AUTH_TOKEN, null);
    }

    public String getRefreshToken() {
        return securePrefs.getString(KEY_REFRESH_TOKEN, null);
    }

    public long getUserId() {
        return securePrefs.getLong(KEY_USER_ID, -1L);
    }

    public String getUserRole() {
        return securePrefs.getString(KEY_USER_ROLE, null);
    }

    public String getUserName() {
        return securePrefs.getString(KEY_USER_NAME, "");
    }

    public String getUserEmail() {
        return securePrefs.getString(KEY_USER_EMAIL, "");
    }

    public String getPhone() {
        return securePrefs.getString(KEY_USER_PHONE, "");
    }

    public String getPhoneNumber() {
        return getPhone();
    }

    public void setPhone(String phone) {
        securePrefs.edit().putString(KEY_USER_PHONE, phone != null ? phone.trim() : "").apply();
    }

    public Long getCooperativeId() {
        long id = securePrefs.getLong(KEY_COOPERATIVE_ID, -1L);
        return id != -1L ? id : null;
    }

    public String getCooperativeName() {
        return securePrefs.getString(KEY_COOPERATIVE_NAME, "");
    }

    public String getMemberNumber() {
        return securePrefs.getString(KEY_MEMBER_NUMBER, "");
    }

    public String getProfilePhoto() {
        String photo = securePrefs.getString(KEY_PROFILE_PHOTO, null);
        if (photo == null || photo.trim().isEmpty() || "null".equalsIgnoreCase(photo.trim())) {
            return null;
        }
        return photo.trim();
    }

    public void setProfilePhoto(String photoUrl) {
        if (photoUrl == null || photoUrl.trim().isEmpty() || "null".equalsIgnoreCase(photoUrl.trim())) {
            securePrefs.edit().remove(KEY_PROFILE_PHOTO).apply();
        } else {
            securePrefs.edit().putString(KEY_PROFILE_PHOTO, photoUrl.trim()).apply();
        }
    }

    public String getNationalId() {
        return securePrefs.getString(KEY_NATIONAL_ID, "");
    }

    public void setNationalId(String nid) {
        securePrefs.edit().putString(KEY_NATIONAL_ID, nid != null ? nid : "").apply();
    }

    public String getProvince() {
        return securePrefs.getString(KEY_PROVINCE, "");
    }

    public String getDistrict() {
        return securePrefs.getString(KEY_DISTRICT, "");
    }

    public String getSector() {
        return securePrefs.getString(KEY_SECTOR, "");
    }

    public String getCell() {
        return securePrefs.getString(KEY_CELL, "");
    }

    public String getVillage() {
        return securePrefs.getString(KEY_VILLAGE, "");
    }

    public void setLocation(String province, String district, String sector, String cell, String village) {
        securePrefs.edit()
                .putString(KEY_PROVINCE, province != null ? province : "")
                .putString(KEY_DISTRICT, district != null ? district : "")
                .putString(KEY_SECTOR, sector != null ? sector : "")
                .putString(KEY_CELL, cell != null ? cell : "")
                .putString(KEY_VILLAGE, village != null ? village : "")
                .apply();
    }

    // Biometric Owner Operations
    public void registerBiometricOwner(long userId, String email, String name, String role,
                                       Long coopId, String coopName, String memberNo, String token) {
        securePrefs.edit()
                .putBoolean(KEY_BIOMETRIC_ENABLED, true)
                .putLong(KEY_BIOMETRIC_OWNER_ID, userId)
                .putString(KEY_BIOMETRIC_OWNER_EMAIL, email != null ? email : "")
                .putString(KEY_BIOMETRIC_OWNER_NAME, name != null ? name : "")
                .putString(KEY_BIOMETRIC_OWNER_ROLE, role != null ? role : "")
                .putLong(KEY_BIOMETRIC_OWNER_COOP_ID, coopId != null ? coopId : -1L)
                .putString(KEY_BIOMETRIC_OWNER_COOP_NAME, coopName != null ? coopName : "")
                .putString(KEY_BIOMETRIC_OWNER_MEMBER_NO, memberNo != null ? memberNo : "")
                .putString(KEY_BIOMETRIC_OWNER_TOKEN, token != null ? token : "")
                .apply();
    }

    public void disableBiometrics() {
        securePrefs.edit()
                .putBoolean(KEY_BIOMETRIC_ENABLED, false)
                .apply();
    }

    public boolean isBiometricEnabled() {
        return securePrefs.getBoolean(KEY_BIOMETRIC_ENABLED, false);
    }

    public long getBiometricOwnerId() {
        return securePrefs.getLong(KEY_BIOMETRIC_OWNER_ID, -1L);
    }

    public String getBiometricOwnerEmail() {
        return securePrefs.getString(KEY_BIOMETRIC_OWNER_EMAIL, "");
    }

    public String getBiometricOwnerName() {
        return securePrefs.getString(KEY_BIOMETRIC_OWNER_NAME, "");
    }

    public String getBiometricOwnerRole() {
        return securePrefs.getString(KEY_BIOMETRIC_OWNER_ROLE, "");
    }

    public Long getBiometricOwnerCoopId() {
        long id = securePrefs.getLong(KEY_BIOMETRIC_OWNER_COOP_ID, -1L);
        return id != -1L ? id : null;
    }

    public String getBiometricOwnerCoopName() {
        return securePrefs.getString(KEY_BIOMETRIC_OWNER_COOP_NAME, "");
    }

    public String getBiometricOwnerMemberNo() {
        return securePrefs.getString(KEY_BIOMETRIC_OWNER_MEMBER_NO, "");
    }

    public String getBiometricOwnerToken() {
        return securePrefs.getString(KEY_BIOMETRIC_OWNER_TOKEN, "");
    }

    public void clearSession() {
        boolean bioEnabled = isBiometricEnabled();
        long bioId = getBiometricOwnerId();
        String bioEmail = getBiometricOwnerEmail();
        String bioName = getBiometricOwnerName();
        String bioRole = getBiometricOwnerRole();
        Long bioCoopId = getBiometricOwnerCoopId();
        String bioCoopName = getBiometricOwnerCoopName();
        String bioMemberNo = getBiometricOwnerMemberNo();
        String bioToken = getBiometricOwnerToken();

        securePrefs.edit()
                .remove(KEY_AUTH_TOKEN)
                .remove(KEY_REFRESH_TOKEN)
                .remove(KEY_USER_ID)
                .remove(KEY_USER_ROLE)
                .remove(KEY_USER_NAME)
                .remove(KEY_USER_EMAIL)
                .remove(KEY_USER_PHONE)
                .remove(KEY_COOPERATIVE_ID)
                .remove(KEY_COOPERATIVE_NAME)
                .remove(KEY_MEMBER_NUMBER)
                .remove(KEY_MUST_CHANGE_PASSWORD)
                .remove(KEY_PROFILE_PHOTO)
                .remove(KEY_NATIONAL_ID)
                .remove(KEY_PROVINCE)
                .remove(KEY_DISTRICT)
                .remove(KEY_SECTOR)
                .remove(KEY_CELL)
                .remove(KEY_VILLAGE)
                .remove(KEY_SESSION_SIGNATURE)
                .apply();
        com.example.ikimina.util.ImageLoaderHelper.clearCache();

        if (bioEnabled) {
            registerBiometricOwner(bioId, bioEmail, bioName, bioRole, bioCoopId, bioCoopName, bioMemberNo, bioToken);
        }
    }
}

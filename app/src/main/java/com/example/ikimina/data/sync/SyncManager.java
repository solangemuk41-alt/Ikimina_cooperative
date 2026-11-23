package com.example.ikimina.data.sync;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.NetworkRequest;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;

import com.example.ikimina.data.api.ApiClient;
import com.example.ikimina.data.api.ApiService;
import com.example.ikimina.data.api.NetworkAutoDetector;
import com.example.ikimina.data.local.IkiminaDatabase;
import com.example.ikimina.data.local.entity.LocalCooperative;
import com.example.ikimina.data.local.entity.LocalPendingSync;
import com.example.ikimina.data.local.entity.LocalSavings;
import com.example.ikimina.data.local.entity.LocalUser;
import com.example.ikimina.data.local.entity.SyncMetadata;
import com.example.ikimina.data.model.ApiResponse;
import com.example.ikimina.data.session.SecureSessionManager;
import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.reflect.TypeToken;

import java.lang.reflect.Type;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * Enterprise-grade Offline Synchronization Engine for IKIMINA.
 * Features:
 * - High-detection live server reachability verification before processing queue.
 * - Auto-discovers server IP changes (LAN, Wi-Fi, Hotspot, ADB Reverse loopback, Emulator).
 * - Zero Data Loss Protection: Never deletes pending actions unless MySQL confirms receipt (200/201/409).
 * - Automatic resolution of temporary offline user IDs into permanent MySQL primary keys.
 * - Reactive network listener with high-frequency auto-sync on reconnect.
 */
public class SyncManager {

    private static final String TAG = "SyncManager";

    public interface SyncCallback {
        void onSyncProgress(int syncedCount, int totalCount, String currentMessage);
        void onSyncComplete(int totalSynced);
        void onSyncError(String error);
    }

    public interface CountCallback {
        void onCountReady(int count);
    }

    private static volatile SyncManager instance;
    private final Context context;
    private final IkiminaDatabase database;
    private final Gson gson = new Gson();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final ScheduledExecutorService pollExecutor = Executors.newSingleThreadScheduledExecutor();

    private volatile boolean isSyncing = false;

    private SyncManager(Context context) {
        this.context = context.getApplicationContext();
        this.database = IkiminaDatabase.getInstance(this.context);
        registerNetworkCallback();
        startHighDetectionMonitoring();
    }

    public static synchronized SyncManager getInstance(Context context) {
        if (instance == null) {
            instance = new SyncManager(context);
        }
        return instance;
    }

    private ApiService getApiService() {
        return ApiClient.getService();
    }

    /**
     * Checks if device network interface is active.
     */
    public boolean isOnline() {
        ConnectivityManager cm = (ConnectivityManager) context.getSystemService(Context.CONNECTIVITY_SERVICE);
        if (cm == null) return false;
        Network network = cm.getActiveNetwork();
        if (network == null) return false;
        NetworkCapabilities actNw = cm.getNetworkCapabilities(network);
        return actNw != null && (actNw.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
                actNw.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) ||
                actNw.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET));
    }

    /**
     * High Detection: Actively verifies that the IKIMINA MySQL backend is reachable.
     * If the current active URL fails, performs zero-config discovery to resolve the new IP.
     */
    public boolean verifyServerReachability() {
        if (!isOnline()) return false;

        String currentUrl = ApiClient.getActiveBaseUrl();
        if (NetworkAutoDetector.verifyHttpServer(currentUrl, 1200)) {
            return true;
        }

        // Fast discovery across ADB loopback, emulator host, Wi-Fi subnet
        String workingUrl = NetworkAutoDetector.discoverWorkingServer(context, null);
        if (workingUrl != null) {
            ApiClient.updateActiveUrl(context, workingUrl);
            return true;
        }

        return false;
    }

    private void registerNetworkCallback() {
        try {
            ConnectivityManager cm = (ConnectivityManager) context.getSystemService(Context.CONNECTIVITY_SERVICE);
            if (cm != null) {
                NetworkRequest request = new NetworkRequest.Builder()
                        .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                        .build();
                cm.registerNetworkCallback(request, new ConnectivityManager.NetworkCallback() {
                    @Override
                    public void onAvailable(@NonNull Network network) {
                        Log.i(TAG, "Network interface connected -> Activating high detection server probe");
                        IkiminaDatabase.databaseWriteExecutor.execute(() -> {
                            if (verifyServerReachability()) {
                                Log.i(TAG, "Backend server verified reachable -> Kicking off immediate sync");
                                SyncWorker.enqueueImmediateSync(context);
                                syncAllPending(null);
                            }
                        });
                    }
                });
            }
        } catch (Exception ignored) {}
    }

    /**
     * High Detection Poller: Periodically checks if server is reachable whenever
     * there are pending operations queued in SQLite.
     */
    private void startHighDetectionMonitoring() {
        pollExecutor.scheduleWithFixedDelay(() -> {
            try {
                int pending = database.pendingSyncDao().getPendingCount();
                if (pending > 0 && isOnline() && !isSyncing) {
                    if (verifyServerReachability()) {
                        Log.i(TAG, "High-Detection poller detected server is back -> syncing " + pending + " queued items");
                        syncAllPending(null);
                    }
                }
            } catch (Exception ignored) {}
        }, 10, 15, TimeUnit.SECONDS);
    }

    public LiveData<Integer> getPendingCountLiveData() {
        return database.pendingSyncDao().getPendingCountLiveData();
    }

    public void getPendingCount(CountCallback callback) {
        IkiminaDatabase.databaseWriteExecutor.execute(() -> {
            int count = database.pendingSyncDao().getPendingCount();
            mainHandler.post(() -> {
                if (callback != null) callback.onCountReady(count);
            });
        });
    }

    public void enqueueOfflineAction(String actionType, String description, Map<String, Object> payload, Runnable onEnqueued) {
        enqueueOfflineAction(actionType, description, payload, 0, 0, 0, onEnqueued);
    }

    public void enqueueOfflineAction(String actionType, String description, Map<String, Object> payload,
                                     long userId, long coopId, long relatedId, Runnable onEnqueued) {
        String idemKey = "IDEM-" + UUID.randomUUID().toString();
        payload.put("idempotency_key", idemKey);
        String json = gson.toJson(payload);

        LocalPendingSync item = new LocalPendingSync(
                0,
                idemKey,
                userId,
                coopId,
                relatedId,
                actionType,
                description,
                json,
                "PENDING",
                System.currentTimeMillis(),
                0,
                0,
                null
        );

        IkiminaDatabase.databaseWriteExecutor.execute(() -> {
            database.pendingSyncDao().insert(item);
            updateMetadataStatus();
            if (onEnqueued != null) {
                mainHandler.post(onEnqueued);
            }
        });
    }

    /**
     * Synchronous execution for WorkManager or background tasks.
     */
    public int syncAllPendingSynchronously() {
        if (!verifyServerReachability()) return 0;

        List<LocalPendingSync> pendingList = database.pendingSyncDao().getAllPending();
        if (pendingList == null || pendingList.isEmpty()) {
            updateMetadataStatus();
            return 0;
        }

        int synced = 0;
        ApiService apiService = getApiService();

        for (LocalPendingSync item : pendingList) {
            try {
                Type type = new TypeToken<Map<String, Object>>(){}.getType();
                Map<String, Object> body = gson.fromJson(item.getPayloadJson(), type);

                resolveTemporaryIds(body);

                retrofit2.Response<ApiResponse<JsonObject>> response = executeSyncAction(apiService, item.getActionType(), body);

                if (response != null && response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    // Confirmed inserted into MySQL -> Safe to delete from pending queue
                    database.pendingSyncDao().deleteById(item.getId());
                    synced++;

                    if ("REGISTER_MEMBER".equalsIgnoreCase(item.getActionType())) {
                        JsonObject data = response.body().getData();
                        if (data != null && data.has("id")) {
                            long realServerId = data.get("id").getAsLong();
                            remapTemporaryUserIds(item.getUserId(), realServerId);
                        }
                    }
                } else if (response != null && response.code() == 409) {
                    // Idempotent duplicate: MySQL already confirmed this transaction
                    database.pendingSyncDao().deleteById(item.getId());
                    synced++;
                } else {
                    // KEEP DATA IN QUEUE! Never delete on failure!
                    item.setRetryCount(item.getRetryCount() + 1);
                    item.setLastAttemptTimestamp(System.currentTimeMillis());
                    item.setStatus("FAILED");
                    String err = (response != null)
                            ? "HTTP " + response.code() + ": " + (response.body() != null ? response.body().getMessage() : "Server error")
                            : "No response";
                    item.setErrorDetails(err);
                    database.pendingSyncDao().update(item);
                }
            } catch (Exception e) {
                Log.w(TAG, "Item sync skipped due to server error: " + e.getMessage());
                item.setRetryCount(item.getRetryCount() + 1);
                item.setLastAttemptTimestamp(System.currentTimeMillis());
                item.setErrorDetails(e.getMessage());
                database.pendingSyncDao().update(item);
            }
        }

        updateMetadataStatus();
        return synced;
    }

    public synchronized void syncAllPending(SyncCallback callback) {
        if (isSyncing) {
            Log.d(TAG, "Sync already in progress, skipping duplicate call");
            return;
        }

        isSyncing = true;

        IkiminaDatabase.databaseWriteExecutor.execute(() -> {
            try {
                // High Detection: verify active server connection
                if (!verifyServerReachability()) {
                    isSyncing = false;
                    updateMetadataStatus();
                    if (callback != null) {
                        mainHandler.post(() -> callback.onSyncError("MySQL server is not currently reachable. Queued operations are preserved safely in SQLite."));
                    }
                    return;
                }

                List<LocalPendingSync> pendingList = database.pendingSyncDao().getAllPending();
                if (pendingList == null || pendingList.isEmpty()) {
                    isSyncing = false;
                    updateMetadataStatus();
                    if (callback != null) {
                        mainHandler.post(() -> callback.onSyncComplete(0));
                    }
                    return;
                }

                int total = pendingList.size();
                int synced = 0;
                ApiService apiService = getApiService();

                for (LocalPendingSync item : pendingList) {
                    try {
                        Type type = new TypeToken<Map<String, Object>>(){}.getType();
                        Map<String, Object> body = gson.fromJson(item.getPayloadJson(), type);

                        resolveTemporaryIds(body);

                        retrofit2.Response<ApiResponse<JsonObject>> response = executeSyncAction(apiService, item.getActionType(), body);

                        if (response != null && response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                            // Successfully synced to MySQL!
                            database.pendingSyncDao().deleteById(item.getId());
                            synced++;

                            if ("REGISTER_MEMBER".equalsIgnoreCase(item.getActionType())) {
                                JsonObject data = response.body().getData();
                                if (data != null && data.has("id")) {
                                    long realServerId = data.get("id").getAsLong();
                                    remapTemporaryUserIds(item.getUserId(), realServerId);
                                }
                            }

                            if (callback != null) {
                                final int s = synced;
                                mainHandler.post(() -> callback.onSyncProgress(s, total, item.getDescription()));
                            }
                        } else if (response != null && response.code() == 409) {
                            // Idempotent duplicate: already confirmed in MySQL
                            database.pendingSyncDao().deleteById(item.getId());
                            synced++;
                            if (callback != null) {
                                final int s = synced;
                                mainHandler.post(() -> callback.onSyncProgress(s, total, item.getDescription()));
                            }
                        } else {
                            // ZERO DATA LOSS: keep in SQLite queue with status details
                            item.setRetryCount(item.getRetryCount() + 1);
                            item.setLastAttemptTimestamp(System.currentTimeMillis());
                            item.setStatus("FAILED");
                            String err = (response != null)
                                    ? "HTTP " + response.code() + ": " + (response.body() != null ? response.body().getMessage() : "Server rejected action")
                                    : "Network failed";
                            item.setErrorDetails(err);
                            database.pendingSyncDao().update(item);
                        }
                    } catch (Exception e) {
                        Log.e(TAG, "Item sync error: " + e.getMessage(), e);
                        item.setRetryCount(item.getRetryCount() + 1);
                        item.setLastAttemptTimestamp(System.currentTimeMillis());
                        item.setErrorDetails(e.getMessage());
                        database.pendingSyncDao().update(item);
                    }
                }

                isSyncing = false;
                updateMetadataStatus();
                final int finalSynced = synced;
                if (callback != null) {
                    mainHandler.post(() -> callback.onSyncComplete(finalSynced));
                }
            } finally {
                isSyncing = false;
            }
        });
    }

    /**
     * Resolves temporary or missing user IDs to valid IDs before dispatching to MySQL.
     */
    private void resolveTemporaryIds(Map<String, Object> body) {
        if (body == null) return;

        long currentUserId = SecureSessionManager.getInstance(context).getUserId();
        if (body.containsKey("user_id")) {
            long uid = ((Number) body.get("user_id")).longValue();
            if (uid <= 0 && currentUserId > 0) {
                body.put("user_id", currentUserId);
            }
        } else if (currentUserId > 0) {
            body.put("user_id", currentUserId);
        }

        long coopId = SecureSessionManager.getInstance(context).getCooperativeId() != null
                ? SecureSessionManager.getInstance(context).getCooperativeId() : 1L;
        if (!body.containsKey("cooperative_id") || ((Number) body.get("cooperative_id")).longValue() <= 0) {
            body.put("cooperative_id", coopId);
        }

        // Attach real member full name and member number if missing or default
        SecureSessionManager session = SecureSessionManager.getInstance(context);
        if (!body.containsKey("member_name") || body.get("member_name") == null || "Member".equals(body.get("member_name"))) {
            if (session.getUserName() != null && !session.getUserName().trim().isEmpty()) {
                body.put("member_name", session.getUserName());
            }
        }
        if (!body.containsKey("member_number") || body.get("member_number") == null || "MEM".equals(body.get("member_number"))) {
            if (session.getMemberNumber() != null && !session.getMemberNumber().trim().isEmpty()) {
                body.put("member_number", session.getMemberNumber());
            }
        }
    }

    /**
     * Remaps temporary negative user IDs (created while offline) to the real MySQL primary key
     * across any remaining pending actions in the queue.
     */
    private void remapTemporaryUserIds(long oldTempId, long realServerId) {
        if (oldTempId == 0 || realServerId <= 0) return;

        List<LocalPendingSync> remaining = database.pendingSyncDao().getAllPending();
        for (LocalPendingSync syncItem : remaining) {
            try {
                Type type = new TypeToken<Map<String, Object>>(){}.getType();
                Map<String, Object> body = gson.fromJson(syncItem.getPayloadJson(), type);
                boolean modified = false;

                if (body.containsKey("user_id") && ((Number) body.get("user_id")).longValue() == oldTempId) {
                    body.put("user_id", realServerId);
                    modified = true;
                }
                if (syncItem.getUserId() == oldTempId) {
                    syncItem.setUserId(realServerId);
                    modified = true;
                }

                if (modified) {
                    syncItem.setPayloadJson(gson.toJson(body));
                    database.pendingSyncDao().update(syncItem);
                }
            } catch (Exception ignored) {}
        }
    }

    private retrofit2.Response<ApiResponse<JsonObject>> executeSyncAction(ApiService apiService, String action, Map<String, Object> body) throws Exception {
        retrofit2.Response<ApiResponse<JsonObject>> response = null;

        if ("CONTRIBUTION".equalsIgnoreCase(action)) {
            response = apiService.submitContribution(body).execute();
            if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                JsonObject respData = response.body().getData();
                if (respData != null && respData.has("new_balance") && body.containsKey("user_id")) {
                    long uId = ((Number) body.get("user_id")).longValue();
                    double newBal = respData.get("new_balance").getAsDouble();
                    LocalSavings sav = database.financialDao().getSavingsByUserId(uId);
                    if (sav != null) {
                        sav.setConfirmedBalance(newBal);
                        database.financialDao().insertSavings(sav);
                    }
                }
            }
        } else if ("WITHDRAWAL".equalsIgnoreCase(action)) {
            response = apiService.submitWithdrawal(body).execute();
        } else if ("LOAN_APPLICATION".equalsIgnoreCase(action)) {
            response = apiService.submitLoanApplication(body).execute();
        } else if ("LOAN_REPAYMENT".equalsIgnoreCase(action)) {
            response = apiService.submitLoanRepayment(body).execute();
        } else if ("REGISTER_MEMBER".equalsIgnoreCase(action)) {
            response = apiService.registerMember(body).execute();
            if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                JsonObject respData = response.body().getData();
                if (respData != null && respData.has("id")) {
                    long serverId = respData.get("id").getAsLong();
                    String memNo = respData.get("member_number").getAsString();
                    String email = String.valueOf(body.get("email"));
                    LocalUser localUser = database.userDao().getUserByEmail(email);
                    if (localUser != null) {
                        localUser.setId(serverId);
                        localUser.setMemberNumber(memNo);
                        database.userDao().insertUser(localUser);
                    }
                }
            }
        } else if ("REGISTER_COOP".equalsIgnoreCase(action)) {
            Map<String, String> strBody = new HashMap<>();
            for (Map.Entry<String, Object> e : body.entrySet()) {
                strBody.put(e.getKey(), String.valueOf(e.getValue()));
            }
            response = apiService.addCooperative(strBody).execute();
            if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                JsonObject respData = response.body().getData();
                if (respData != null && respData.has("id")) {
                    long serverId = respData.get("id").getAsLong();
                    String code = respData.get("code").getAsString();
                    String regNum = String.valueOf(body.get("registration_number"));
                    List<LocalCooperative> coops = database.cooperativeDao().getAllCooperatives();
                    for (LocalCooperative c : coops) {
                        if (regNum.equalsIgnoreCase(c.getRegistrationNumber())) {
                            c.setId(serverId);
                            c.setCode(code);
                            database.cooperativeDao().insertCooperative(c);
                            break;
                        }
                    }
                }
            }
        } else if ("APPROVE_LOAN".equalsIgnoreCase(action)) {
            response = apiService.approveLoan(body).execute();
            if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                long loanId = ((Number) body.get("loan_id")).longValue();
                database.financialDao().updateLoanStatus(loanId, "ACTIVE");
            }
        } else if ("REJECT_LOAN".equalsIgnoreCase(action)) {
            response = apiService.rejectLoan(body).execute();
            if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                long loanId = ((Number) body.get("loan_id")).longValue();
                database.financialDao().updateLoanStatus(loanId, "REJECTED");
            }
        } else if ("APPROVE_WITHDRAWAL".equalsIgnoreCase(action)) {
            response = apiService.approveWithdrawal(body).execute();
            if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                long wthId = ((Number) body.get("withdrawal_id")).longValue();
                database.financialDao().updateWithdrawalStatus(wthId, "APPROVED", "Approved via Sync");
            }
        } else if ("REJECT_WITHDRAWAL".equalsIgnoreCase(action)) {
            response = apiService.rejectWithdrawal(body).execute();
            if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                long wthId = ((Number) body.get("withdrawal_id")).longValue();
                database.financialDao().updateWithdrawalStatus(wthId, "REJECTED", "Rejected via Sync");
            }
        } else if ("CREATE_PRESIDENT".equalsIgnoreCase(action)) {
            response = apiService.addPresident(body).execute();
        } else if ("ASSIGN_PRESIDENT".equalsIgnoreCase(action)) {
            response = apiService.assignPresident(body).execute();
        }

        return response;
    }

    private void updateMetadataStatus() {
        int pending = database.pendingSyncDao().getPendingCount();
        SyncMetadata meta = new SyncMetadata(
                1,
                System.currentTimeMillis(),
                "2.0",
                isOnline() ? "ONLINE" : "OFFLINE",
                pending == 0 ? "All records synchronized" : pending + " pending operations",
                pending
        );
        database.syncDao().insertMetadata(meta);
    }
}

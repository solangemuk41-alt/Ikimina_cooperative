package com.example.ikimina.data.sync;

import android.content.Context;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.work.Constraints;
import androidx.work.ExistingPeriodicWorkPolicy;
import androidx.work.ExistingWorkPolicy;
import androidx.work.NetworkType;
import androidx.work.OneTimeWorkRequest;
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkManager;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import java.util.concurrent.TimeUnit;

/**
 * Background WorkManager Worker responsible for reliable offline-to-online
 * synchronization of IKIMINA cooperative transactions, loans, and memberships.
 */
public class SyncWorker extends Worker {

    private static final String TAG = "SyncWorker";
    public static final String WORK_NAME_PERIODIC = "ikimina_periodic_sync";
    public static final String WORK_NAME_ONE_TIME = "ikimina_immediate_sync";

    public SyncWorker(@NonNull Context context, @NonNull WorkerParameters workerParams) {
        super(context, workerParams);
    }

    @NonNull
    @Override
    public Result doWork() {
        Log.i(TAG, "SyncWorker triggered -> starting automatic background synchronization");

        SyncManager syncManager = SyncManager.getInstance(getApplicationContext());
        if (!syncManager.isOnline()) {
            Log.w(TAG, "Device offline; rescheduling sync for when network returns");
            return Result.retry();
        }

        try {
            int synced = syncManager.syncAllPendingSynchronously();
            Log.i(TAG, "SyncWorker completed successfully: " + synced + " items synchronized");
            return Result.success();
        } catch (Exception e) {
            Log.e(TAG, "SyncWorker failed: " + e.getMessage(), e);
            return Result.retry();
        }
    }

    /**
     * Schedules recurring 15-minute background synchronization with network constraint.
     */
    public static void schedulePeriodicSync(Context context) {
        Constraints constraints = new Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build();

        PeriodicWorkRequest periodicRequest = new PeriodicWorkRequest.Builder(
                SyncWorker.class,
                15, TimeUnit.MINUTES,
                5, TimeUnit.MINUTES // Flex interval
        )
                .setConstraints(constraints)
                .build();

        WorkManager.getInstance(context.getApplicationContext()).enqueueUniquePeriodicWork(
                WORK_NAME_PERIODIC,
                ExistingPeriodicWorkPolicy.KEEP,
                periodicRequest
        );
        Log.i(TAG, "Scheduled 15-minute periodic background synchronization via WorkManager");
    }

    /**
     * Enqueues an immediate background synchronization job when network connectivity is restored.
     */
    public static void enqueueImmediateSync(Context context) {
        Constraints constraints = new Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build();

        OneTimeWorkRequest oneTimeRequest = new OneTimeWorkRequest.Builder(SyncWorker.class)
                .setConstraints(constraints)
                .build();

        WorkManager.getInstance(context.getApplicationContext()).enqueueUniqueWork(
                WORK_NAME_ONE_TIME,
                ExistingWorkPolicy.REPLACE,
                oneTimeRequest
        );
        Log.i(TAG, "Enqueued immediate one-time synchronization via WorkManager");
    }
}

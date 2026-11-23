package com.example.ikimina.data.local;

import android.content.Context;

import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;

import com.example.ikimina.data.local.dao.ContributionPeriodDao;
import com.example.ikimina.data.local.dao.CooperativeDao;
import com.example.ikimina.data.local.dao.FinancialDao;
import com.example.ikimina.data.local.dao.LocationDao;
import com.example.ikimina.data.local.dao.PendingSyncDao;
import com.example.ikimina.data.local.dao.SyncDao;
import com.example.ikimina.data.local.dao.UserDao;
import com.example.ikimina.data.local.entity.LocalCell;
import com.example.ikimina.data.local.entity.LocalContributionPeriod;
import com.example.ikimina.data.local.entity.LocalCooperative;
import com.example.ikimina.data.local.entity.LocalDistrict;
import com.example.ikimina.data.local.entity.LocalLoan;
import com.example.ikimina.data.local.entity.LocalNotification;
import com.example.ikimina.data.local.entity.LocalPenalty;
import com.example.ikimina.data.local.entity.LocalPendingSync;
import com.example.ikimina.data.local.entity.LocalProvince;
import com.example.ikimina.data.local.entity.LocalReceipt;
import com.example.ikimina.data.local.entity.LocalRepaymentSchedule;
import com.example.ikimina.data.local.entity.LocalSavings;
import com.example.ikimina.data.local.entity.LocalSector;
import com.example.ikimina.data.local.entity.LocalTransaction;
import com.example.ikimina.data.local.entity.LocalUser;
import com.example.ikimina.data.local.entity.LocalVillage;
import com.example.ikimina.data.local.entity.LocalWithdrawal;
import com.example.ikimina.data.local.entity.SyncConflict;
import com.example.ikimina.data.local.entity.SyncMetadata;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@Database(entities = {
        LocalUser.class,
        LocalCooperative.class,
        LocalSavings.class,
        LocalTransaction.class,
        LocalLoan.class,
        LocalWithdrawal.class,
        LocalReceipt.class,
        LocalNotification.class,
        LocalRepaymentSchedule.class,
        LocalProvince.class,
        LocalDistrict.class,
        LocalSector.class,
        LocalCell.class,
        LocalVillage.class,
        LocalPendingSync.class,
        SyncMetadata.class,
        SyncConflict.class,
        LocalContributionPeriod.class,
        LocalPenalty.class
}, version = 6, exportSchema = false)
public abstract class IkiminaDatabase extends RoomDatabase {

    private static volatile IkiminaDatabase instance;
    private static final int NUMBER_OF_THREADS = 4;
    public static final ExecutorService databaseWriteExecutor = Executors.newFixedThreadPool(NUMBER_OF_THREADS);

    public abstract UserDao userDao();
    public abstract CooperativeDao cooperativeDao();
    public abstract FinancialDao financialDao();
    public abstract LocationDao locationDao();
    public abstract PendingSyncDao pendingSyncDao();
    public abstract SyncDao syncDao();
    public abstract ContributionPeriodDao contributionPeriodDao();

    public static IkiminaDatabase getInstance(final Context context) {
        if (instance == null) {
            synchronized (IkiminaDatabase.class) {
                if (instance == null) {
                    instance = Room.databaseBuilder(
                            context.getApplicationContext(),
                            IkiminaDatabase.class,
                            "ikimina_local.db"
                    ).fallbackToDestructiveMigration()
                     .build();
                }
            }
        }
        return instance;
    }
}

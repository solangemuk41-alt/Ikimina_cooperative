package com.example.ikimina.data.local.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

import com.example.ikimina.data.local.entity.SyncConflict;
import com.example.ikimina.data.local.entity.SyncMetadata;

import java.util.List;

@Dao
public interface SyncDao {

    // --- Sync Metadata ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertMetadata(SyncMetadata metadata);

    @Query("SELECT * FROM sync_metadata WHERE id = 1 LIMIT 1")
    SyncMetadata getMetadata();

    @Query("SELECT * FROM sync_metadata WHERE id = 1 LIMIT 1")
    LiveData<SyncMetadata> getMetadataLive();

    @Query("UPDATE sync_metadata SET lastSyncTimestamp = :timestamp, syncStatus = :status, lastSyncResult = :result, pendingCount = :pending WHERE id = 1")
    void updateSyncStatus(long timestamp, String status, String result, int pending);

    // --- Sync Conflicts ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long insertConflict(SyncConflict conflict);

    @Query("SELECT * FROM sync_conflicts ORDER BY conflictTimestamp DESC")
    List<SyncConflict> getAllConflicts();

    @Query("SELECT * FROM sync_conflicts WHERE resolutionStatus = 'PENDING' ORDER BY conflictTimestamp DESC")
    List<SyncConflict> getPendingConflicts();

    @Query("SELECT COUNT(*) FROM sync_conflicts WHERE resolutionStatus = 'PENDING'")
    int getPendingConflictCount();

    @Query("SELECT COUNT(*) FROM sync_conflicts WHERE resolutionStatus = 'PENDING'")
    LiveData<Integer> getPendingConflictCountLive();

    @Update
    void updateConflict(SyncConflict conflict);

    @Query("DELETE FROM sync_conflicts WHERE id = :conflictId")
    void deleteConflict(long conflictId);
}

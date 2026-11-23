package com.example.ikimina.data.local.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

import com.example.ikimina.data.local.entity.LocalPendingSync;

import java.util.List;

@Dao
public interface PendingSyncDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long insert(LocalPendingSync item);

    @Query("SELECT * FROM pending_sync_queue ORDER BY timestamp ASC")
    List<LocalPendingSync> getAllPending();

    @Query("SELECT * FROM pending_sync_queue ORDER BY timestamp ASC")
    LiveData<List<LocalPendingSync>> getAllPendingLiveData();

    @Query("SELECT COUNT(*) FROM pending_sync_queue")
    int getPendingCount();

    @Query("SELECT COUNT(*) FROM pending_sync_queue")
    LiveData<Integer> getPendingCountLiveData();

    @Query("DELETE FROM pending_sync_queue WHERE id = :id")
    void deleteById(long id);

    @Query("DELETE FROM pending_sync_queue")
    void clearAll();

    @Update
    void update(LocalPendingSync item);
}

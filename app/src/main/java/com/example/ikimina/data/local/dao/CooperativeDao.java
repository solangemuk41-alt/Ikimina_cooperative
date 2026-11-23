package com.example.ikimina.data.local.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import com.example.ikimina.data.local.entity.LocalCooperative;

import java.util.List;

@Dao
public interface CooperativeDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertCooperative(LocalCooperative cooperative);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertCooperatives(List<LocalCooperative> cooperatives);

    @Query("SELECT * FROM local_cooperatives WHERE id = :id LIMIT 1")
    LocalCooperative getCooperativeById(long id);

    @Query("SELECT * FROM local_cooperatives WHERE id = :id LIMIT 1")
    LiveData<LocalCooperative> getCooperativeByIdLive(long id);

    @Query("SELECT * FROM local_cooperatives ORDER BY id DESC")
    LiveData<List<LocalCooperative>> getAllCooperativesLive();

    @Query("SELECT * FROM local_cooperatives ORDER BY id DESC")
    List<LocalCooperative> getAllCooperatives();

    @Query("SELECT COUNT(*) FROM local_cooperatives")
    int getCooperativeCount();

    @Query("DELETE FROM local_cooperatives")
    void clearAllCooperatives();
}

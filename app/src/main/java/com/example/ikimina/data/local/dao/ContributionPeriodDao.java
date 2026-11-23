package com.example.ikimina.data.local.dao;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import com.example.ikimina.data.local.entity.LocalContributionPeriod;
import com.example.ikimina.data.local.entity.LocalPenalty;

import java.util.List;

@Dao
public interface ContributionPeriodDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertPeriods(List<LocalContributionPeriod> periods);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertPeriod(LocalContributionPeriod period);

    @Query("SELECT * FROM local_contribution_periods WHERE cooperativeId = :coopId ORDER BY id DESC")
    List<LocalContributionPeriod> getPeriodsByCooperative(long coopId);

    @Query("SELECT * FROM local_contribution_periods WHERE cooperativeId = :coopId AND status = 'OPEN' LIMIT 1")
    LocalContributionPeriod getActivePeriod(long coopId);

    @Query("DELETE FROM local_contribution_periods WHERE cooperativeId = :coopId")
    void clearPeriodsByCooperative(long coopId);

    // Penalties
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertPenalties(List<LocalPenalty> penalties);

    @Query("SELECT * FROM local_penalties WHERE userId = :userId ORDER BY id DESC")
    List<LocalPenalty> getPenaltiesByUser(long userId);

    @Query("SELECT COUNT(*) FROM local_penalties WHERE userId = :userId AND status = 'UNPAID'")
    int getUnpaidPenaltiesCount(long userId);
}

package com.example.ikimina.data.local.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import com.example.ikimina.data.local.entity.LocalCell;
import com.example.ikimina.data.local.entity.LocalDistrict;
import com.example.ikimina.data.local.entity.LocalProvince;
import com.example.ikimina.data.local.entity.LocalSector;
import com.example.ikimina.data.local.entity.LocalVillage;

import java.util.List;

@Dao
public interface LocationDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertProvinces(List<LocalProvince> provinces);

    @Query("SELECT * FROM local_provinces ORDER BY name ASC")
    List<LocalProvince> getAllProvinces();

    @Query("SELECT * FROM local_provinces ORDER BY name ASC")
    LiveData<List<LocalProvince>> getAllProvincesLive();

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertDistricts(List<LocalDistrict> districts);

    @Query("SELECT * FROM local_districts WHERE provinceId = :provinceId ORDER BY name ASC")
    List<LocalDistrict> getDistrictsByProvince(int provinceId);

    @Query("SELECT * FROM local_districts WHERE provinceId = :provinceId ORDER BY name ASC")
    LiveData<List<LocalDistrict>> getDistrictsByProvinceLive(int provinceId);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertSectors(List<LocalSector> sectors);

    @Query("SELECT * FROM local_sectors WHERE districtId = :districtId ORDER BY name ASC")
    List<LocalSector> getSectorsByDistrict(int districtId);

    @Query("SELECT * FROM local_sectors WHERE districtId = :districtId ORDER BY name ASC")
    LiveData<List<LocalSector>> getSectorsByDistrictLive(int districtId);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertCells(List<LocalCell> cells);

    @Query("SELECT * FROM local_cells WHERE sectorId = :sectorId ORDER BY name ASC")
    List<LocalCell> getCellsBySector(int sectorId);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertVillages(List<LocalVillage> villages);

    @Query("SELECT * FROM local_villages WHERE cellId = :cellId ORDER BY name ASC")
    List<LocalVillage> getVillagesByCell(int cellId);
}

package com.example.ikimina.data.local.entity;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "local_cells")
public class LocalCell {
    @PrimaryKey
    private int id;
    private String code;
    private int sectorId;
    private String name;

    public LocalCell(int id, String code, int sectorId, String name) {
        this.id = id;
        this.code = code;
        this.sectorId = sectorId;
        this.name = name;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }

    public int getSectorId() { return sectorId; }
    public void setSectorId(int sectorId) { this.sectorId = sectorId; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    @Override
    public String toString() {
        return name;
    }
}

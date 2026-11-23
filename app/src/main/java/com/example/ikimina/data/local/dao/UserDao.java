package com.example.ikimina.data.local.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import com.example.ikimina.data.local.entity.LocalUser;

import java.util.List;

@Dao
public interface UserDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertUser(LocalUser user);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertUsers(List<LocalUser> users);

    @Query("SELECT * FROM local_users WHERE id = :userId LIMIT 1")
    LocalUser getUserById(long userId);

    @Query("SELECT * FROM local_users WHERE id = :userId LIMIT 1")
    LiveData<LocalUser> getUserByIdLive(long userId);

    @Query("SELECT * FROM local_users WHERE cooperativeId = :coopId AND role = 'MEMBER' ORDER BY fullName ASC")
    LiveData<List<LocalUser>> getMembersByCoopLive(long coopId);

    @Query("SELECT * FROM local_users WHERE cooperativeId = :coopId AND role = 'MEMBER' ORDER BY fullName ASC")
    List<LocalUser> getMembersByCoop(long coopId);

    @Query("SELECT * FROM local_users ORDER BY id DESC")
    List<LocalUser> getAllUsers();

    @Query("SELECT * FROM local_users WHERE email = :email LIMIT 1")
    LocalUser getUserByEmail(String email);

    @Query("SELECT * FROM local_users WHERE role = :role ORDER BY fullName ASC")
    List<LocalUser> getUsersByRole(String role);

    @Query("SELECT COUNT(*) FROM local_users")
    int getUserCount();

    @Query("DELETE FROM local_users WHERE cooperativeId = :coopId AND role = 'MEMBER'")
    void deleteMembersByCoop(long coopId);

    @Query("DELETE FROM local_users WHERE role = 'MEMBER'")
    void deleteAllMembers();

    @Query("DELETE FROM local_users")
    void clearAllUsers();
}

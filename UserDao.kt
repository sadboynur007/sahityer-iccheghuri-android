package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.model.User
import kotlinx.coroutines.flow.Flow

@Dao
interface UserDao {
    @Query(
        "SELECT * FROM users WHERE id IN (" +
            "SELECT u2.id FROM users AS u2 " +
            "WHERE LOWER(TRIM(u2.email)) = LOWER(TRIM(users.email)) " +
            "ORDER BY CASE WHEN u2.id LIKE 'admin_%' THEN 1 ELSE 0 END ASC, u2.createdAt DESC LIMIT 1" +
        ") ORDER BY createdAt DESC"
    )
    fun getAllUsers(): Flow<List<User>>

    @Query(
        "SELECT * FROM users WHERE role = 'admin' AND id IN (" +
            "SELECT u2.id FROM users AS u2 " +
            "WHERE u2.role = 'admin' AND LOWER(TRIM(u2.email)) = LOWER(TRIM(users.email)) " +
            "ORDER BY CASE WHEN u2.id LIKE 'admin_%' THEN 1 ELSE 0 END ASC, u2.createdAt DESC LIMIT 1" +
        ") ORDER BY createdAt ASC"
    )
    fun getAdmins(): Flow<List<User>>

    @Query(
        "SELECT * FROM users WHERE role = 'admin' AND id IN (" +
            "SELECT u2.id FROM users AS u2 " +
            "WHERE u2.role = 'admin' AND LOWER(TRIM(u2.email)) = LOWER(TRIM(users.email)) " +
            "ORDER BY CASE WHEN u2.id LIKE 'admin_%' THEN 1 ELSE 0 END ASC, u2.createdAt DESC LIMIT 1" +
        ") ORDER BY createdAt ASC"
    )
    suspend fun getAdminsDirect(): List<User>

    @Query("SELECT COUNT(DISTINCT LOWER(email)) FROM users WHERE role = 'admin'")
    fun getAdminCount(): Flow<Int>

    @Query("SELECT COUNT(DISTINCT LOWER(email)) FROM users WHERE role = 'admin'")
    suspend fun getAdminCountDirect(): Int

    @Query("SELECT COUNT(DISTINCT LOWER(email)) FROM users")
    fun getTotalUsersCount(): Flow<Int>

    @Query(
        "SELECT * FROM users WHERE id IN (" +
            "SELECT u2.id FROM users AS u2 " +
            "WHERE LOWER(TRIM(u2.email)) = LOWER(TRIM(users.email)) " +
            "ORDER BY CASE WHEN u2.id LIKE 'admin_%' THEN 1 ELSE 0 END ASC, u2.createdAt DESC LIMIT 1" +
        ") ORDER BY createdAt DESC"
    )
    suspend fun getAllUsersDirect(): List<User>

    @Query("SELECT COUNT(DISTINCT LOWER(email)) FROM users WHERE role = 'writer'")
    fun getTotalWritersCount(): Flow<Int>

    @Query("SELECT * FROM users WHERE id = :id")
    fun getUserById(id: String): Flow<User?>

    @Query("SELECT * FROM users WHERE id = :id")
    suspend fun getUserByIdDirect(id: String): User?

    @Query(
        "SELECT * FROM users WHERE LOWER(TRIM(email)) = LOWER(TRIM(:email)) " +
        "ORDER BY CASE WHEN id LIKE 'admin_%' THEN 1 ELSE 0 END ASC, createdAt DESC LIMIT 1"
    )
    suspend fun getUserByEmailDirect(email: String): User?

    @Query(
        "SELECT * FROM users WHERE LOWER(TRIM(email)) = LOWER(TRIM(:email)) " +
        "ORDER BY CASE WHEN id LIKE 'admin_%' THEN 1 ELSE 0 END ASC, createdAt DESC"
    )
    suspend fun getUsersByEmailDirect(email: String): List<User>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUser(user: User)

    @Update
    suspend fun updateUser(user: User)

    @Query("DELETE FROM users WHERE id = :id")
    suspend fun deleteUserById(id: String)

    @Query("DELETE FROM users")
    suspend fun clearAllUsers()
}

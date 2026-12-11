package com.parlee.app.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface ResidentDao {
    @Query("SELECT * FROM residents ORDER BY weeklyPoints DESC, name")
    fun observeAll(): Flow<List<ResidentEntity>>

    @Query("SELECT * FROM residents")
    suspend fun getAll(): List<ResidentEntity>

    @Query("SELECT * FROM residents WHERE id = :id")
    suspend fun getById(id: Int): ResidentEntity?

    @Query("SELECT COUNT(*) FROM residents")
    suspend fun count(): Int

    @Upsert
    suspend fun upsert(resident: ResidentEntity): Long

    @Insert
    suspend fun insertAll(residents: List<ResidentEntity>): List<Long>

    @Delete
    suspend fun delete(resident: ResidentEntity)

    @Query("UPDATE residents SET weeklyPoints = MAX(0, weeklyPoints + :delta) WHERE id = :id")
    suspend fun addPoints(id: Int, delta: Int)

    @Query("UPDATE residents SET weeklyPoints = 0")
    suspend fun resetPoints()
}

@Dao
interface ChoreDao {
    @Query("SELECT * FROM chores ORDER BY isCompleted, effortPoints DESC, title")
    fun observeAll(): Flow<List<ChoreEntity>>

    @Query("SELECT * FROM chores")
    suspend fun getAll(): List<ChoreEntity>

    @Query("SELECT * FROM chores WHERE id = :id")
    suspend fun getById(id: Int): ChoreEntity?

    @Upsert
    suspend fun upsert(chore: ChoreEntity): Long

    @Insert
    suspend fun insertAll(chores: List<ChoreEntity>)

    @Update
    suspend fun update(chore: ChoreEntity)

    @Update
    suspend fun updateAll(chores: List<ChoreEntity>)

    @Delete
    suspend fun delete(chore: ChoreEntity)

    @Query("UPDATE chores SET assignedResidentId = NULL WHERE assignedResidentId = :residentId")
    suspend fun unassignResident(residentId: Int)

    @Query("UPDATE chores SET isCompleted = 0")
    suspend fun resetCompletion()
}

@Dao
interface WeekDao {
    @Query("SELECT * FROM weeks WHERE closedAt IS NULL ORDER BY startedAt DESC LIMIT 1")
    fun observeCurrent(): Flow<WeekEntity?>

    @Query("SELECT * FROM weeks WHERE closedAt IS NULL ORDER BY startedAt DESC LIMIT 1")
    suspend fun getCurrent(): WeekEntity?

    @Query("SELECT * FROM weeks WHERE closedAt IS NOT NULL ORDER BY closedAt DESC")
    fun observeClosed(): Flow<List<WeekEntity>>

    @Query("SELECT * FROM weeks WHERE id = :id")
    suspend fun getById(id: Int): WeekEntity?

    @Upsert
    suspend fun upsert(week: WeekEntity): Long

    @Query("UPDATE weeks SET isPaid = :paid WHERE id = :id")
    suspend fun setPaid(id: Int, paid: Boolean)
}

@Dao
interface HistoryDao {
    @Query("SELECT * FROM history ORDER BY completedAt DESC")
    fun observeAll(): Flow<List<HistoryEntity>>

    @Query("SELECT * FROM history WHERE completedAt >= :since ORDER BY completedAt DESC")
    suspend fun getSince(since: Long): List<HistoryEntity>

    @Insert
    suspend fun insert(entry: HistoryEntity)

    @Insert
    suspend fun insertAll(entries: List<HistoryEntity>)

    /** Desfaz a conclusão mais recente daquela tarefa por aquele morador. */
    @Query(
        "DELETE FROM history WHERE id = (SELECT id FROM history " +
            "WHERE choreTitle = :choreTitle AND residentName = :residentName ORDER BY completedAt DESC LIMIT 1)"
    )
    suspend fun deleteLatest(choreTitle: String, residentName: String)

    @Query("DELETE FROM history")
    suspend fun clear()
}

package com.example.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface MeasurementDao {
  @Query("SELECT * FROM measurement_sessions ORDER BY timestampMs DESC")
  fun observeAll(): Flow<List<MeasurementSession>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insert(session: MeasurementSession): Long

  @Delete
  suspend fun delete(session: MeasurementSession)

  @Query("DELETE FROM measurement_sessions WHERE id = :id")
  suspend fun deleteById(id: Long)

  @Query("DELETE FROM measurement_sessions")
  suspend fun deleteAll()
}

package com.example.timetable.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface SettingsDao {

    @Query("SELECT * FROM periods ORDER BY number ASC")
    fun observePeriods(): Flow<List<Period>>

    @Query("SELECT * FROM periods ORDER BY number ASC")
    suspend fun getPeriodsOnce(): List<Period>

    @Query("SELECT * FROM semester_settings WHERE id = 1")
    fun observeSemester(): Flow<SemesterSettings?>

    @Query("SELECT * FROM semester_settings WHERE id = 1")
    suspend fun getSemesterOnce(): SemesterSettings?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPeriods(periods: List<Period>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSemester(settings: SemesterSettings)
}

package com.example.timetable.data

import kotlinx.coroutines.flow.Flow

class SettingsRepository(private val dao: SettingsDao) {

    val periods: Flow<List<Period>> = dao.observePeriods()
    val semester: Flow<SemesterSettings?> = dao.observeSemester()

    suspend fun getPeriodsOnce(): List<Period> = dao.getPeriodsOnce()

    suspend fun getSemesterOnce(): SemesterSettings? = dao.getSemesterOnce()

    suspend fun saveSchedule(semester: SemesterSettings, periods: List<Period>) {
        dao.upsertSemester(semester)
        dao.upsertPeriods(periods)
    }
}

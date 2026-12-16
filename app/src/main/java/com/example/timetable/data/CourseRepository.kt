package com.example.timetable.data

import kotlinx.coroutines.flow.Flow

class CourseRepository(private val dao: CourseDao) {

    val courses: Flow<List<Course>> = dao.observeAll()

    suspend fun getAllOnce(): List<Course> = dao.getAllOnce()

    suspend fun getById(id: Long): Course? = dao.getById(id)

    suspend fun insert(course: Course): Long = dao.insert(course)

    suspend fun update(course: Course) = dao.update(course)

    suspend fun delete(course: Course) = dao.delete(course)
}

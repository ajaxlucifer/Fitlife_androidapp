package com.ayush.fitlife

import androidx.lifecycle.LiveData
import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface RoutineDao {

    @Insert
    suspend fun insert(routine: Routine): Long

    @Update
    suspend fun update(routine: Routine)

    @Delete
    suspend fun delete(routine: Routine)

    @Query("SELECT * FROM routines WHERE id = :id")
    suspend fun getRoutineById(id: Int): Routine?

    // Returns all routines (used in the main Routines tab)
    @Query("SELECT * FROM routines ORDER BY isPinned DESC, orderIndex ASC, name ASC")
    fun getAllRoutines(): Flow<List<Routine>>

    // NEW: Returns routines filtered by a specific day (used in ChecklistFragment)
    // We use LiveData here to make observation in the Fragment simpler
    // In RoutineDao.kt
    @Query("SELECT * FROM routines WHERE dayOfWeek = :day")
    fun getRoutinesByDay(day: String): LiveData<List<Routine>>
}
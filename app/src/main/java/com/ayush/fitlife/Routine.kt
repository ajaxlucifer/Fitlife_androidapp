package com.ayush.fitlife

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "routines")
data class Routine(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val name: String,
    val dayOfWeek: String,
    val location: String? = null,
    val isCompleted: Boolean = false,
    val orderIndex: Int = 0,
    val isPinned: Boolean = false
)

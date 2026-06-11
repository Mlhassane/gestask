package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "tasks")
data class Task(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val description: String,
    val locationName: String,
    val latitude: Double,
    val longitude: Double,
    val radiusMeters: Double = 200.0,
    val isCompleted: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

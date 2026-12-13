package com.signready.app.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "user_streaks")
data class UserStreak(
    @PrimaryKey
    val date: String,
    val sessionsCompleted: Int
)

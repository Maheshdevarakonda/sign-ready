package com.signready.app.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "practice_sessions")
data class PracticeSession(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val signId: String,
    val accuracy: Float,
    val timestamp: Long,
    val durationMs: Long
)

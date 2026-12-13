package com.signready.app.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "sign_progress")
data class SignProgress(
    @PrimaryKey
    val signId: String,
    val bestAccuracy: Float,
    val attemptCount: Int,
    val lastPracticedAt: Long
)

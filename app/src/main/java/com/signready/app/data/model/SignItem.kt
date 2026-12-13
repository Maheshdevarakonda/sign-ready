package com.signready.app.data.model

data class SignItem(
    val id: String,
    val displayName: String,
    val description: String,
    val correctiveTip: String,
    val isDynamic: Boolean,
    val requiresTwoHands: Boolean = false
)

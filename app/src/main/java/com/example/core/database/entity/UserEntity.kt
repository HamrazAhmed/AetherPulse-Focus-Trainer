package com.example.core.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "users")
data class UserEntity(
    @PrimaryKey val id: String,
    val googleAccountId: String? = null,
    val displayName: String,
    val email: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "user_preferences")
data class UserPreferencesEntity(
    @PrimaryKey val userId: String,
    val goal: String = "IMPROVE_FOCUS", // IMPROVE_FOCUS, RELAX, BUILD_HABIT, REDUCE_DISTRACTIONS, GENERAL_WELLNESS
    val preferredSessionLengthMinutes: Int = 5,
    val preferredPractice: String = "BOTH", // FOCUS, BREATHING, BOTH
    val audioEnabled: Boolean = true,
    val hapticEnabled: Boolean = true,
    val reminderEnabled: Boolean = false,
    val reminderHour: Int = 20,
    val reminderMinute: Int = 0,
    val themeMode: String = "SYSTEM", // LIGHT, DARK, SYSTEM
    val appLockEnabled: Boolean = false,
    val pinHash: String? = null,
    val biometricEnabled: Boolean = false,
    val onboardingCompleted: Boolean = false
)

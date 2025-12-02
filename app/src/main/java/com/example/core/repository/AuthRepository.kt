package com.example.core.repository

import android.content.Context
import com.example.core.database.dao.UserDao
import com.example.core.database.entity.UserEntity
import com.example.core.database.entity.UserPreferencesEntity
import kotlinx.coroutines.flow.Flow
import java.util.UUID

class AuthRepository(
    @Suppress("UNUSED_PARAMETER") private val context: Context,
    private val userDao: UserDao
) {
    val activeUserFlow: Flow<UserEntity?> = userDao.getActiveUserFlow()

    suspend fun getActiveUser(): UserEntity? = userDao.getActiveUser()

    suspend fun getUserPreferences(userId: String): UserPreferencesEntity {
        return userDao.getPreferences(userId) ?: UserPreferencesEntity(userId = userId).also {
            userDao.insertPreferences(it)
        }
    }

    fun getUserPreferencesFlow(userId: String): Flow<UserPreferencesEntity?> =
        userDao.getPreferencesFlow(userId)

    suspend fun updatePreferences(preferences: UserPreferencesEntity) {
        userDao.insertPreferences(preferences)
    }

    /**
     * Creates or retrieves the local SQLite practitioner profile.
     * Cloud Google Sign-In requires enabling Firebase setup.
     */
    suspend fun continueAsGuest(displayName: String = "Practitioner"): UserEntity {
        val existing = userDao.getActiveUser()
        if (existing != null) return existing

        val user = UserEntity(
            id = UUID.randomUUID().toString(),
            displayName = displayName,
            email = null
        )
        userDao.insertUser(user)
        userDao.insertPreferences(UserPreferencesEntity(userId = user.id))
        return user
    }

    suspend fun signInWithGoogle(): Result<UserEntity> {
        // Firebase setup was declined; persist cleanly to local Room SQLite profile.
        val localUser = continueAsGuest(displayName = "Focus Player")
        return Result.success(localUser)
    }

    suspend fun signOut() {
        val user = userDao.getActiveUser()
        if (user != null) {
            userDao.deleteAllUsers()
            userDao.deleteAllPreferences()
        }
    }
}

package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.remote.StudentUserDto
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.studentAuthDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "nust_student_account_prefs"
)

data class StoredStudentSession(
    val token: String,
    val userId: String,
    val handle: String,
    val emailMasked: String,
    val department: String,
    val batch: String,
    val bio: String,
    val trustTier: String
)

class StudentAuthPreferences(private val context: Context) {

    private object Keys {
        val TOKEN = stringPreferencesKey("student_token")
        val USER_ID = stringPreferencesKey("student_user_id")
        val HANDLE = stringPreferencesKey("student_handle")
        val EMAIL_MASKED = stringPreferencesKey("student_email_masked")
        val DEPARTMENT = stringPreferencesKey("student_department")
        val BATCH = stringPreferencesKey("student_batch")
        val BIO = stringPreferencesKey("student_bio")
        val TRUST_TIER = stringPreferencesKey("student_trust_tier")
    }

    val sessionFlow: Flow<StoredStudentSession?> = context.studentAuthDataStore.data.map { prefs ->
        val token = prefs[Keys.TOKEN].orEmpty()
        val handle = prefs[Keys.HANDLE].orEmpty()
        if (token.isBlank() || handle.isBlank()) {
            null
        } else {
            StoredStudentSession(
                token = token,
                userId = prefs[Keys.USER_ID].orEmpty(),
                handle = handle,
                emailMasked = prefs[Keys.EMAIL_MASKED].orEmpty(),
                department = prefs[Keys.DEPARTMENT].orEmpty().ifBlank { "NUST" },
                batch = prefs[Keys.BATCH].orEmpty(),
                bio = prefs[Keys.BIO].orEmpty(),
                trustTier = prefs[Keys.TRUST_TIER].orEmpty().ifBlank { "NEW" }
            )
        }
    }

    suspend fun saveSession(token: String, user: StudentUserDto) {
        context.studentAuthDataStore.edit { prefs ->
            prefs[Keys.TOKEN] = token
            prefs[Keys.USER_ID] = user.id
            prefs[Keys.HANDLE] = user.handle
            prefs[Keys.EMAIL_MASKED] = user.emailMasked
            prefs[Keys.DEPARTMENT] = user.department
            prefs[Keys.BATCH] = user.batch
            prefs[Keys.BIO] = user.bio
            prefs[Keys.TRUST_TIER] = user.trustTier
        }
    }

    suspend fun updateCachedUser(user: StudentUserDto) {
        context.studentAuthDataStore.edit { prefs ->
            prefs[Keys.USER_ID] = user.id
            prefs[Keys.HANDLE] = user.handle
            prefs[Keys.EMAIL_MASKED] = user.emailMasked
            prefs[Keys.DEPARTMENT] = user.department
            prefs[Keys.BATCH] = user.batch
            prefs[Keys.BIO] = user.bio
            prefs[Keys.TRUST_TIER] = user.trustTier
        }
    }

    suspend fun clear() {
        context.studentAuthDataStore.edit { it.clear() }
    }
}

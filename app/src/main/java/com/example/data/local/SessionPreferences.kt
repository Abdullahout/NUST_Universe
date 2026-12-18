package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.ContributorRole
import com.example.data.model.ContributorSession
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.contributorDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "nust_contributor_session"
)

class SessionPreferences(private val context: Context) {

    private object Keys {
        val TOKEN = stringPreferencesKey("auth_token")
        val DISPLAY_NAME = stringPreferencesKey("display_name")
        val EMAIL = stringPreferencesKey("email")
        val ROLE = stringPreferencesKey("role")
        val ASSIGNED_CLUB_ID = stringPreferencesKey("assigned_club_id")
        val SERVER_BASE_URL = stringPreferencesKey("server_base_url")
        val ADMIN_FEEDBACK_KEY = stringPreferencesKey("admin_feedback_key")
        val SELECTED_DEPARTMENT_ID = stringPreferencesKey("selected_department_id")
    }

    val serverBaseUrlFlow: Flow<String> = context.contributorDataStore.data.map { prefs ->
        prefs[Keys.SERVER_BASE_URL].orEmpty()
    }

    val adminFeedbackKeyFlow: Flow<String> = context.contributorDataStore.data.map { prefs ->
        prefs[Keys.ADMIN_FEEDBACK_KEY].orEmpty()
    }

    val selectedDepartmentIdFlow: Flow<String> = context.contributorDataStore.data.map { prefs ->
        prefs[Keys.SELECTED_DEPARTMENT_ID].orEmpty()
    }

    val sessionFlow: Flow<ContributorSession?> = context.contributorDataStore.data.map { prefs ->
        val token = prefs[Keys.TOKEN]
        val email = prefs[Keys.EMAIL]
        val roleRaw = prefs[Keys.ROLE]
        val displayName = prefs[Keys.DISPLAY_NAME]
        if (token.isNullOrBlank() || email.isNullOrBlank() || roleRaw.isNullOrBlank()) {
            null
        } else {
            val role = runCatching { ContributorRole.valueOf(roleRaw) }.getOrNull() ?: return@map null
            ContributorSession(
                token = token,
                displayName = displayName ?: email,
                email = email,
                role = role,
                assignedClubId = prefs[Keys.ASSIGNED_CLUB_ID]
            )
        }
    }

    suspend fun saveServerBaseUrl(url: String) {
        context.contributorDataStore.edit { prefs ->
            val trimmed = url.trim()
            if (trimmed.isEmpty()) {
                prefs.remove(Keys.SERVER_BASE_URL)
            } else {
                prefs[Keys.SERVER_BASE_URL] = trimmed
            }
        }
    }

    suspend fun saveAdminFeedbackKey(key: String) {
        context.contributorDataStore.edit { prefs ->
            val trimmed = key.trim()
            if (trimmed.isEmpty()) {
                prefs.remove(Keys.ADMIN_FEEDBACK_KEY)
            } else {
                prefs[Keys.ADMIN_FEEDBACK_KEY] = trimmed
            }
        }
    }

    suspend fun saveSelectedDepartmentId(departmentId: String) {
        context.contributorDataStore.edit { prefs ->
            val trimmed = departmentId.trim()
            if (trimmed.isEmpty()) {
                prefs.remove(Keys.SELECTED_DEPARTMENT_ID)
            } else {
                prefs[Keys.SELECTED_DEPARTMENT_ID] = trimmed
            }
        }
    }

    suspend fun saveSession(session: ContributorSession) {
        context.contributorDataStore.edit { prefs ->
            prefs[Keys.TOKEN] = session.token
            prefs[Keys.DISPLAY_NAME] = session.displayName
            prefs[Keys.EMAIL] = session.email
            prefs[Keys.ROLE] = session.role.name
            if (session.assignedClubId != null) {
                prefs[Keys.ASSIGNED_CLUB_ID] = session.assignedClubId
            } else {
                prefs.remove(Keys.ASSIGNED_CLUB_ID)
            }
        }
    }

    suspend fun clearSession() {
        context.contributorDataStore.edit { prefs ->
            prefs.remove(Keys.TOKEN)
            prefs.remove(Keys.DISPLAY_NAME)
            prefs.remove(Keys.EMAIL)
            prefs.remove(Keys.ROLE)
            prefs.remove(Keys.ASSIGNED_CLUB_ID)
        }
    }
}

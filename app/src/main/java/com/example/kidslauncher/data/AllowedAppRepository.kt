package com.example.kidslauncher.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.allowedAppDataStore by preferencesDataStore(name = "allowed_apps")

class AllowedAppRepository(context: Context) {
    private val appContext = context.applicationContext

    val allowedPackages: Flow<Set<String>> = appContext.allowedAppDataStore.data
        .map { preferences -> preferences[ALLOWED_PACKAGES].orEmpty() }

    val temporaryAllowanceMinutes: Flow<Int> = appContext.allowedAppDataStore.data
        .map { preferences -> preferences[TEMPORARY_ALLOWANCE_MINUTES]?.coerceIn(1, 60) ?: 5 }

    suspend fun setAllowedPackages(packageNames: Set<String>) {
        appContext.allowedAppDataStore.edit { preferences ->
            preferences[ALLOWED_PACKAGES] = packageNames
        }
    }

    suspend fun setTemporaryAllowanceMinutes(minutes: Int) {
        appContext.allowedAppDataStore.edit { preferences ->
            preferences[TEMPORARY_ALLOWANCE_MINUTES] = minutes.coerceIn(1, 60)
        }
    }

    suspend fun grantTemporaryAccess() {
        val minutes = temporaryAllowanceMinutes.first()
        val expiresAt = System.currentTimeMillis() + minutes * 60_000L
        appContext.allowedAppDataStore.edit { preferences ->
            preferences[TEMPORARY_ALLOWED_UNTIL] = expiresAt
        }
    }

    suspend fun isPackageAllowedOrTemporarilyAllowed(packageName: String): Boolean {
        val preferences = appContext.allowedAppDataStore.data.first()
        val allowed = preferences[ALLOWED_PACKAGES].orEmpty()
        val temporaryAllowedUntil = preferences[TEMPORARY_ALLOWED_UNTIL] ?: 0L
        return packageName in allowed || temporaryAllowedUntil > System.currentTimeMillis()
    }

    companion object {
        private val ALLOWED_PACKAGES = stringSetPreferencesKey("allowed_packages")
        private val TEMPORARY_ALLOWED_UNTIL = longPreferencesKey("temporary_allowed_until")
        private val TEMPORARY_ALLOWANCE_MINUTES = intPreferencesKey("temporary_allowance_minutes")
    }
}

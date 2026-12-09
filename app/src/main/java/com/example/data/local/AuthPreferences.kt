package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.authPrefsDataStore by preferencesDataStore(name = "campusloop_auth_prefs")

data class RememberedCredentials(
  val rememberMe: Boolean = true,
  val email: String = "",
)

object AuthPreferences {
  private val KEY_REMEMBER_ME = booleanPreferencesKey("remember_me")
  private val KEY_EMAIL = stringPreferencesKey("remembered_email")

  fun observe(context: Context): Flow<RememberedCredentials> =
    context.authPrefsDataStore.data.map { prefs ->
      RememberedCredentials(
        rememberMe = prefs[KEY_REMEMBER_ME] ?: true,
        email = prefs[KEY_EMAIL] ?: "",
      )
    }

  suspend fun save(context: Context, rememberMe: Boolean, email: String) {
    context.authPrefsDataStore.edit { prefs ->
      prefs[KEY_REMEMBER_ME] = rememberMe
      prefs[KEY_EMAIL] = if (rememberMe) email.trim() else ""
    }
  }
}

package com.example.concertx.utils

import android.content.Context
import androidx.core.content.edit

class SessionManager(context: Context) {
    private val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

    companion object {
        private const val PREF_NAME = "concertx_session"
        private const val KEY_USER_ID = "user_id"
        private const val NO_USER = -1
    }

    fun saveUserSession(userId: Int) {
        prefs.edit { putInt(KEY_USER_ID, userId) }
    }

    fun getLoggedInUserId(): Int = prefs.getInt(KEY_USER_ID, NO_USER)

    fun isLoggedIn(): Boolean = getLoggedInUserId() != NO_USER

    fun clearSession() {
        prefs.edit { clear() }
    }
}
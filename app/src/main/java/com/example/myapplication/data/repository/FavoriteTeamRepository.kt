package com.example.myapplication.data.repository

import android.content.Context
import android.content.SharedPreferences
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class FavoriteTeamRepository(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("favorite_teams", Context.MODE_PRIVATE)
    private val key = "FAVORITE_TEAM_IDS"
    
    private val _favoriteTeams = MutableStateFlow<Set<String>>(emptySet())
    val favoriteTeams: StateFlow<Set<String>> = _favoriteTeams.asStateFlow()

    init {
        val saved = prefs.getStringSet(key, emptySet()) ?: emptySet()
        _favoriteTeams.value = saved.toSet()
        
        // Ensure subscriptions are synced on startup
        saved.forEach { teamId ->
            FirebaseMessaging.getInstance().subscribeToTopic("team_$teamId")
        }
    }

    fun toggleFavorite(teamId: String) {
        val current = _favoriteTeams.value.toMutableSet()
        if (current.contains(teamId)) {
            current.remove(teamId)
            FirebaseMessaging.getInstance().unsubscribeFromTopic("team_$teamId")
        } else {
            current.add(teamId)
            FirebaseMessaging.getInstance().subscribeToTopic("team_$teamId")
        }
        
        _favoriteTeams.value = current
        prefs.edit().putStringSet(key, current).apply()
    }
}

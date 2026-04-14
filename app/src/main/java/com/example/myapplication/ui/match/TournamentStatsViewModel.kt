package com.example.myapplication.ui.match

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.myapplication.data.model.Team
import com.example.myapplication.data.model.TeamStats
import com.example.myapplication.data.model.TopScorer
import com.example.myapplication.data.model.Tournament
import com.example.myapplication.data.repository.TeamRepository
import com.example.myapplication.data.repository.TournamentStatsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class TournamentStatsViewModel(
    private val repository: TournamentStatsRepository,
    private val tournament: Tournament,
    private val teamRepository: TeamRepository? = null
) : ViewModel() {

    private val _standings = MutableStateFlow<List<TeamStats>>(emptyList())
    val standings: StateFlow<List<TeamStats>> = _standings

    private val _topScorers = MutableStateFlow<List<TopScorer>>(emptyList())
    val topScorers: StateFlow<List<TopScorer>> = _topScorers

    private val _teams = MutableStateFlow<List<Team>>(emptyList())
    val teams: StateFlow<List<Team>> = _teams

    init {
        loadTeams()
        loadStandings()
        loadTopScorers()
    }

    private fun loadTeams() {
        val repo = teamRepository ?: return
        viewModelScope.launch {
            repo.getTeams().collect { _teams.value = it }
        }
    }

    private fun loadStandings() {
        viewModelScope.launch {
            repository.getTournamentStandings(tournament).collect { rawList ->
                // Resolve team IDs to names using loaded teams
                val teamsMap = _teams.value.associate { it.id to it.nomEquipe }
                _standings.value = rawList.map { stat ->
                    stat.copy(teamName = teamsMap[stat.teamId]?.ifBlank { stat.teamId } ?: stat.teamId)
                }
            }
        }
    }

    private fun loadTopScorers() {
        viewModelScope.launch {
            repository.getTopScorers(tournament.id).collect { rawList ->
                val teamsMap = _teams.value.associate { it.id to it.nomEquipe }
                _topScorers.value = rawList.map { scorer ->
                    scorer.copy(teamName = teamsMap[scorer.teamId]?.ifBlank { scorer.teamId } ?: scorer.teamId)
                }
            }
        }
    }
}

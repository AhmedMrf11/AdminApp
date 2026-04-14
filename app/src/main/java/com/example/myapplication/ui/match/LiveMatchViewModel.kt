package com.example.myapplication.ui.match

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.myapplication.data.model.*
import com.example.myapplication.data.repository.MatchRepository
import com.example.myapplication.data.repository.TeamRepository
import com.example.myapplication.data.repository.TournamentRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class LiveMatchViewModel(
    private val repository: MatchRepository,
    private val matchId: String,
    private val teamRepository: TeamRepository? = null,
    private val tournamentRepository: TournamentRepository? = null
) : ViewModel() {

    private val _matchState = MutableStateFlow<Match?>(null)
    val matchState: StateFlow<Match?> = _matchState.asStateFlow()

    private val _matchEventsState = MutableStateFlow<List<MatchEvent>>(emptyList())
    val matchEventsState: StateFlow<List<MatchEvent>> = _matchEventsState.asStateFlow()

    private val _teamsState = MutableStateFlow<List<Team>>(emptyList())
    val teamsState: StateFlow<List<Team>> = _teamsState.asStateFlow()

    private val _tournamentsState = MutableStateFlow<List<Tournament>>(emptyList())

    private val _errorState = MutableStateFlow<String?>(null)
    val errorState: StateFlow<String?> = _errorState.asStateFlow()

    init {
        observeMatchData()
        loadTeams()
        loadTournaments()
        startLocalTimer()
    }

    private fun loadTeams() {
        val repo = teamRepository ?: return
        viewModelScope.launch {
            repo.getTeams().catch { }.collect { _teamsState.value = it }
        }
    }

    private fun loadTournaments() {
        val repo = tournamentRepository ?: return
        viewModelScope.launch {
            repo.getTournaments().catch { }.collect { _tournamentsState.value = it }
        }
    }

    private fun getSportType(match: Match): SportType {
        val tournament = _tournamentsState.value.find { it.id == match.tournament_id }
        return SportType.fromString(tournament?.categorie ?: "Football")
    }

    private fun startLocalTimer() {
        viewModelScope.launch {
            while (true) {
                delay(1000)
                val match = _matchState.value ?: continue

                if (match.statut == StatutMatch.PLANIFIE ||
                    match.statut == StatutMatch.TERMINE ||
                    match.statut == StatutMatch.ANNULE) continue

                val sport = getSportType(match)

                // Volleyball: no time-based chrono
                if (sport == SportType.VOLLEYBALL) continue

                if (match.statut == StatutMatch.MI_TEMPS) {
                    val halfStr = "MI-TEMPS"
                    if (match.chronoActuel != halfStr) {
                        _matchState.value = match.copy(chronoActuel = halfStr)
                    }
                    continue
                }

                if (match.statut == StatutMatch.EN_COURS) {
                    val startMs = match.timerStartTimeMs
                        ?: match.dateHeurePrevue?.time
                        ?: continue
                    val now = System.currentTimeMillis()
                    val diffMs = (now - startMs) + match.elapsedPausedTimeMs
                    if (diffMs < 0) continue

                    val diffMins = (diffMs / 60_000).toInt()
                    val remSecs = ((diffMs / 1000) % 60).toInt()

                    val targetChrono = when (sport) {
                        SportType.BASKETBALL -> {
                            val quarter = (diffMins / sport.periodDurationMin).coerceAtMost(sport.periodCount - 1) + 1
                            val minInPeriod = diffMins % sport.periodDurationMin
                            "Q$quarter ${minInPeriod.toString().padStart(2, '0')}:${remSecs.toString().padStart(2, '0')}"
                        }
                        else -> {
                            "${diffMins.toString().padStart(2, '0')}:${remSecs.toString().padStart(2, '0')}"
                        }
                    }

                    if (match.chronoActuel != targetChrono) {
                        _matchState.value = match.copy(chronoActuel = targetChrono)
                    }
                }
            }
        }
    }

    private fun observeMatchData() {
        viewModelScope.launch {
            repository.getLiveMatchDetails(matchId)
                .catch { e -> _errorState.value = "Failed to load match: ${e.message}" }
                .collect { match -> _matchState.value = match }
        }

        viewModelScope.launch {
            repository.getMatchEvents(matchId)
                .catch { e -> _errorState.value = "Failed to load events: ${e.message}" }
                .collect { events -> _matchEventsState.value = events }
        }
    }
}

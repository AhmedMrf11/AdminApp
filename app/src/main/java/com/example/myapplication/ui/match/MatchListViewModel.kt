package com.example.myapplication.ui.match

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.myapplication.data.model.Match
import com.example.myapplication.data.model.SportType
import com.example.myapplication.data.model.StatutMatch
import com.example.myapplication.data.model.Team
import com.example.myapplication.data.model.Tournament
import com.example.myapplication.data.repository.MatchRepository
import com.example.myapplication.data.repository.TeamRepository
import com.example.myapplication.data.repository.TournamentRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class MatchListViewModel(
    private val context: android.content.Context,
    private val repository: MatchRepository,
    private val tournamentRepository: TournamentRepository? = null,
    private val teamRepository: TeamRepository? = null,
    private val favoriteTeamRepository: com.example.myapplication.data.repository.FavoriteTeamRepository? = null
) : ViewModel() {

    private val _matchesState = MutableStateFlow<List<Match>>(emptyList())
    val matchesState: StateFlow<List<Match>> = _matchesState.asStateFlow()

    private val _tournamentsState = MutableStateFlow<List<Tournament>>(emptyList())
    val tournamentsState: StateFlow<List<Tournament>> = _tournamentsState.asStateFlow()

    private val _teamsState = MutableStateFlow<List<Team>>(emptyList())
    val teamsState: StateFlow<List<Team>> = _teamsState.asStateFlow()

    private val _errorState = MutableStateFlow<String?>(null)
    val errorState: StateFlow<String?> = _errorState.asStateFlow()

    private val _selectedDateState = MutableStateFlow<Long>(getStartOfDay(System.currentTimeMillis()))
    val selectedDateState: StateFlow<Long> = _selectedDateState.asStateFlow()

    private val _favoriteTeamsState = MutableStateFlow<Set<String>>(emptySet())
    val favoriteTeamsState: StateFlow<Set<String>> = _favoriteTeamsState.asStateFlow()

    fun toggleFavorite(teamId: String) {
        favoriteTeamRepository?.toggleFavorite(teamId)
    }

    fun setSelectedDate(dateMs: Long) {
        _selectedDateState.value = getStartOfDay(dateMs)
    }

    private fun getStartOfDay(timeMs: Long): Long {
        val cal = java.util.Calendar.getInstance()
        cal.timeInMillis = timeMs
        cal.set(java.util.Calendar.HOUR_OF_DAY, 0)
        cal.set(java.util.Calendar.MINUTE, 0)
        cal.set(java.util.Calendar.SECOND, 0)
        cal.set(java.util.Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }

    /** Matches for the selected date grouped by sport type */
    val recentMatchesBySport: StateFlow<Map<SportType, List<Match>>> =
        combine(_matchesState, _tournamentsState, _selectedDateState, _favoriteTeamsState) { matches, tournaments, selectedDate, favoriteTeams ->
            val selectedEndOfDay = selectedDate + 24 * 60 * 60 * 1000 - 1

            val filteredMatches = matches.filter { match ->
                val matchTime = match.dateHeurePrevue?.time
                if (matchTime != null) {
                    matchTime in selectedDate..selectedEndOfDay
                } else {
                    val now = System.currentTimeMillis()
                    val isToday = now in selectedDate..selectedEndOfDay
                    isToday && (match.statut == StatutMatch.EN_COURS || match.statut == StatutMatch.MI_TEMPS)
                }
            }

            SportType.values().associateWith { sport ->
                filteredMatches.filter { match ->
                    val tournament = tournaments.find { it.id == match.tournament_id }
                    val category = tournament?.categorie ?: ""
                    SportType.fromString(category) == sport
                }.sortedWith(
                    compareByDescending<Match> { match ->
                        favoriteTeams.contains(match.equipeDomicile_id) || favoriteTeams.contains(match.equipeExterieur_id)
                    }.thenBy { match ->
                        when (match.statut) {
                            StatutMatch.EN_COURS, StatutMatch.MI_TEMPS -> 0
                            StatutMatch.PLANIFIE -> 1
                            StatutMatch.TERMINE -> 2
                            else -> 3
                        }
                    }.thenBy { it.dateHeurePrevue }
                )
            }.filter { (_, list) -> list.isNotEmpty() }
        }.stateIn(viewModelScope, SharingStarted.Lazily, emptyMap())

    init {
        loadMatches()
        loadTournaments()
        loadTeams()
        loadFavorites()
        startGlobalTimer()
    }

    private fun loadFavorites() {
        val repo = favoriteTeamRepository ?: return
        viewModelScope.launch {
            repo.favoriteTeams.collect { _favoriteTeamsState.value = it }
        }
    }

    private fun loadTournaments() {
        val repo = tournamentRepository ?: return
        viewModelScope.launch {
            repo.getTournaments().catch { }.collect { _tournamentsState.value = it }
        }
    }

    private fun loadTeams() {
        val repo = teamRepository ?: return
        viewModelScope.launch {
            repo.getTeams().catch { }.collect { _teamsState.value = it }
        }
    }

    /**
     * Local timer: advances chrono display-only for all sports.
     * Uses sport-specific period durations from SportType.
     */
    private fun startGlobalTimer() {
        viewModelScope.launch {
            while (true) {
                delay(1000)
                val now = System.currentTimeMillis()
                val currentMatches = _matchesState.value
                val tournaments = _tournamentsState.value
                var hasChanges = false

                val newMatches = currentMatches.map { match ->
                    if (match.statut != StatutMatch.EN_COURS && match.statut != StatutMatch.MI_TEMPS) return@map match

                    // Get sport type for this match
                    val tournament = tournaments.find { it.id == match.tournament_id }
                    val sport = SportType.fromString(tournament?.categorie ?: "Football")

                    if (sport == SportType.VOLLEYBALL) return@map match

                    if (match.statut == StatutMatch.MI_TEMPS) {
                        if (match.chronoActuel != "MI-TEMPS") {
                            hasChanges = true
                            return@map match.copy(chronoActuel = "MI-TEMPS")
                        }
                        return@map match
                    }

                    val t0 = match.timerStartTimeMs ?: match.dateHeurePrevue?.time ?: return@map match
                    val diffMs = (now - t0) + match.elapsedPausedTimeMs
                    if (diffMs < 0) return@map match

                    val diffMins = (diffMs / 60_000).toInt()
                    val remSecs = ((diffMs / 1000) % 60).toInt()

                    val targetChrono = when (sport) {
                        SportType.BASKETBALL -> {
                            val quarter = (diffMins / sport.periodDurationMin).coerceAtMost(sport.periodCount - 1) + 1
                            val minInPeriod = diffMins % sport.periodDurationMin
                            "Q$quarter ${minInPeriod.toString().padStart(2,'0')}:${remSecs.toString().padStart(2,'0')}"
                        }
                        else -> {
                            "${diffMins.toString().padStart(2,'0')}:${remSecs.toString().padStart(2,'0')}"
                        }
                    }

                    if (match.chronoActuel != targetChrono) {
                        hasChanges = true
                        match.copy(chronoActuel = targetChrono)
                    } else match
                }

                if (hasChanges) _matchesState.value = newMatches
            }
        }
    }

    private fun getTeamName(teamId: String): String {
        return _teamsState.value.find { it.id == teamId }?.nomEquipe?.ifBlank { teamId } ?: teamId
    }

    private var isFirstLoad = true

    private fun loadMatches() {
        viewModelScope.launch {
            repository.getMatches()
                .catch { e -> _errorState.value = "Erreur: ${e.message}" }
                .collect { newMatches ->
                    if (!isFirstLoad) {
                        val oldMatches = _matchesState.value
                        val favorites = _favoriteTeamsState.value
                        
                        newMatches.forEach { newMatch ->
                            val oldMatch = oldMatches.find { it.id == newMatch.id }
                            if (oldMatch != null) {
                                val isFavorite = favorites.contains(newMatch.equipeDomicile_id) || favorites.contains(newMatch.equipeExterieur_id)
                                if (isFavorite) {
                                    val nameA = getTeamName(newMatch.equipeDomicile_id)
                                    val nameB = getTeamName(newMatch.equipeExterieur_id)
                                    
                                    // Status change notifications
                                    if (oldMatch.statut != newMatch.statut) {
                                        if (newMatch.statut == StatutMatch.EN_COURS && oldMatch.statut != StatutMatch.MI_TEMPS) {
                                            com.example.myapplication.util.NotificationHelper.showNotification(
                                                context, "Le match commence ! ⚽", "$nameA vs $nameB est en direct."
                                            )
                                        } else if (newMatch.statut == StatutMatch.TERMINE) {
                                            com.example.myapplication.util.NotificationHelper.showNotification(
                                                context, "Match Terminé 🏁", "$nameA ${newMatch.scoreEquipeA} - ${newMatch.scoreEquipeB} $nameB"
                                            )
                                        }
                                    }
                                    
                                    // Goal notifications
                                    if (newMatch.scoreEquipeA > oldMatch.scoreEquipeA || newMatch.scoreEquipeB > oldMatch.scoreEquipeB) {
                                        val scoringTeamName = if (newMatch.scoreEquipeA > oldMatch.scoreEquipeA) nameA else nameB
                                        com.example.myapplication.util.NotificationHelper.showNotification(
                                            context, "⚽ BUUUUT pour $scoringTeamName !", "Nouveau score: $nameA ${newMatch.scoreEquipeA} - ${newMatch.scoreEquipeB} $nameB"
                                        )
                                    }
                                }
                            }
                        }
                    }
                    _matchesState.value = newMatches
                    isFirstLoad = false
                }
        }
    }
}

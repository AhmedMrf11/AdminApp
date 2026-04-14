package com.example.myapplication.ui.match

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapplication.data.model.Match
import com.example.myapplication.data.model.SportType
import com.example.myapplication.data.model.StatutMatch
import com.example.myapplication.data.model.Tournament

import com.example.myapplication.ui.theme.AppColors.BgCard
import com.example.myapplication.ui.theme.AppColors.BgCardLight
import com.example.myapplication.ui.theme.AppColors.BgDark
import com.example.myapplication.ui.theme.AppColors.Divider
import com.example.myapplication.ui.theme.AppColors.Orange
import com.example.myapplication.ui.theme.AppColors.Teal
import com.example.myapplication.ui.theme.AppColors.TealGlow
import com.example.myapplication.ui.theme.AppColors.TextPrimary
import com.example.myapplication.ui.theme.AppColors.TextSecond
import com.example.myapplication.ui.theme.AppColors.AccentPink

import java.text.SimpleDateFormat
import java.util.Locale

// Sport accent colors
private val SportColors = mapOf(
    SportType.FOOTBALL   to Color(0xFF00E5A0),  // teal
    SportType.HANDBALL   to Color(0xFFFF6B35),  // orange-red
    SportType.BASKETBALL to Color(0xFFFFAA40),  // orange
    SportType.VOLLEYBALL to Color(0xFF9C6ADE)   // purple
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MatchListScreen(
    viewModel: MatchListViewModel,
    onMatchClick: (String) -> Unit
) {
    val matches         by viewModel.matchesState.collectAsState()
    val tournaments     by viewModel.tournamentsState.collectAsState()
    val teams           by viewModel.teamsState.collectAsState()
    val matchesBySport  by viewModel.recentMatchesBySport.collectAsState()
    val selectedDate    by viewModel.selectedDateState.collectAsState()

    val favoriteTeams   by viewModel.favoriteTeamsState.collectAsState()

    var showDatePicker by remember { mutableStateOf(false) }
    var showFavoriteDialog by remember { mutableStateOf(false) }

    if (showFavoriteDialog) {
        FavoriteClubsDialog(
            teams = teams,
            tournaments = tournaments,
            favoriteTeams = favoriteTeams,
            onToggleFavorite = { teamId -> viewModel.toggleFavorite(teamId) },
            onDismiss = { showFavoriteDialog = false }
        )
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = selectedDate)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = { 
                    datePickerState.selectedDateMillis?.let { viewModel.setSelectedDate(it) }
                    showDatePicker = false 
                }) {
                    Text("OK", color = Teal)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Annuler", color = TextSecond)
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    val teamName: (String) -> String = { id ->
        teams.find { it.id == id }?.nomEquipe?.ifBlank { id } ?: id
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF0A0D18), Color(0xFF07090F))
                )
            ),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxHeight()
                .widthIn(max = 840.dp),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            // ── App Header
            item {
                AppHeader(
                    selectedDate = selectedDate,
                    onCalendarClick = { showDatePicker = true },
                    onFavoriteClick = { showFavoriteDialog = true }
                )
            }

            // ── Sport sections
            if (matchesBySport.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillParentMaxWidth()
                            .padding(top = 120.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("📡", fontSize = 48.sp)
                            Spacer(Modifier.height(12.dp))
                            Text("Aucun match récent", color = TextSecond, fontSize = 15.sp)
                            Text("Les matchs apparaissent ici automatiquement", color = TextSecond, fontSize = 13.sp, modifier = Modifier.padding(top = 4.dp))
                        }
                    }
                }
            } else {
                // Display each sport that has matches
                SportType.values().forEach { sport ->
                    val sportMatches = matchesBySport[sport] ?: return@forEach
                    if (sportMatches.isEmpty()) return@forEach

                    item(key = sport.name) {
                        Spacer(Modifier.height(16.dp))
                        SportSection(
                            sport = sport,
                            matches = sportMatches,
                            tournaments = tournaments,
                            teamName = teamName,
                            favoriteTeams = favoriteTeams,
                            onMatchClick = onMatchClick,
                            onStatsClick = { tournamentId, tournamentName ->
                                onMatchClick("SHOW_STATS:$tournamentId:$tournamentName")
                            }
                        )
                    }
                }
            }
        }
    }
}

// ─── App Header ───────────────────────────────────────────────────────────────
@Composable
private fun AppHeader(selectedDate: Long, onCalendarClick: () -> Unit, onFavoriteClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF0D1220), Color(0x000D1220))
                )
            )
            .padding(horizontal = 20.dp, vertical = 20.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Teal),
                    contentAlignment = Alignment.Center
                ) {
                    Text("🏟️", fontSize = 20.sp)
                }
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(
                        "ScoreLive",
                        color = TextPrimary,
                        fontWeight = FontWeight.Black,
                        fontSize = 20.sp,
                        letterSpacing = (-0.5).sp
                    )
                    
                    val dateLabel = remember(selectedDate) {
                        val cal = java.util.Calendar.getInstance()
                        cal.set(java.util.Calendar.HOUR_OF_DAY, 0)
                        cal.set(java.util.Calendar.MINUTE, 0)
                        cal.set(java.util.Calendar.SECOND, 0)
                        cal.set(java.util.Calendar.MILLISECOND, 0)
                        val startOfToday = cal.timeInMillis

                        if (selectedDate == startOfToday) "Matchs d'aujourd'hui"
                        else if (selectedDate == startOfToday + 86400000) "Matchs de demain"
                        else if (selectedDate == startOfToday - 86400000) "Matchs d'hier"
                        else java.text.SimpleDateFormat("dd MMM yyyy", java.util.Locale.FRANCE).format(selectedDate)
                    }

                    Text(
                        dateLabel,
                        color = TextSecond,
                        fontSize = 12.sp
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onFavoriteClick,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(BgCardLight)
                ) {
                    Text("⭐", fontSize = 18.sp)
                }
                Spacer(Modifier.width(8.dp))
                IconButton(
                    onClick = onCalendarClick,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(BgCardLight)
                ) {
                    Text("📅", fontSize = 18.sp)
                }
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}

// ─── Sport Section ────────────────────────────────────────────────────────────
@Composable
private fun SportSection(
    sport: SportType,
    matches: List<Match>,
    tournaments: List<Tournament>,
    teamName: (String) -> String,
    favoriteTeams: Set<String>,
    onMatchClick: (String) -> Unit,
    onStatsClick: (String, String) -> Unit
) {
    val accentColor = SportColors[sport] ?: Teal
    val liveCount = matches.count { it.statut == StatutMatch.EN_COURS || it.statut == StatutMatch.MI_TEMPS }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
    ) {
        // Sport header row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accentColor.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Text(sport.emoji, fontSize = 20.sp)
            }
            Spacer(Modifier.width(10.dp))
            Text(
                sport.displayName.uppercase(),
                color = accentColor,
                fontWeight = FontWeight.Black,
                fontSize = 13.sp,
                letterSpacing = 1.5.sp
            )
            Spacer(Modifier.width(10.dp))
            Box(modifier = Modifier.weight(1f).height(1.dp).background(accentColor.copy(alpha = 0.2f)))
            if (liveCount > 0) {
                Spacer(Modifier.width(8.dp))
                LiveBadge(count = liveCount, color = accentColor)
            }
        }

        // Group matches by tournament
        val matchesByTournament = matches.groupBy { it.tournament_id }
        matchesByTournament.forEach { (tournamentId, tournamentMatches) ->
            val tournament = tournaments.find { it.id == tournamentId }
            SportTournamentCard(
                tournamentName = tournament?.nom ?: "Matches",
                matches = tournamentMatches,
                teamName = teamName,
                favoriteTeams = favoriteTeams,
                accentColor = accentColor,
                sport = sport,
                onMatchClick = onMatchClick,
                onHeaderClick = {
                    if (tournament != null) onStatsClick(tournament.id, tournament.nom)
                }
            )
            Spacer(Modifier.height(10.dp))
        }
    }
}

// ─── Tournament card within a sport section ────────────────────────────────
@Composable
private fun SportTournamentCard(
    tournamentName: String,
    matches: List<Match>,
    teamName: (String) -> String,
    favoriteTeams: Set<String>,
    accentColor: Color,
    sport: SportType,
    onMatchClick: (String) -> Unit,
    onHeaderClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(BgCard)
    ) {
        Column {
            // Tournament header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp))
                    .background(accentColor.copy(alpha = 0.08f))
                    .clickable(onClick = onHeaderClick)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    tournamentName,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    "Stats →",
                    color = accentColor,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(Divider))

            // Match rows
            matches.forEachIndexed { index, match ->
                SportMatchRow(
                    match = match,
                    teamName = teamName,
                    favoriteTeams = favoriteTeams,
                    accentColor = accentColor,
                    sport = sport,
                    onClick = { onMatchClick(match.id) }
                )
                if (index < matches.lastIndex) {
                    Box(modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp)
                        .height(1.dp)
                        .background(Divider))
                }
            }
        }
    }
}

// ─── Match row for sport card ─────────────────────────────────────────────────
@Composable
private fun SportMatchRow(
    match: Match,
    teamName: (String) -> String,
    favoriteTeams: Set<String>,
    accentColor: Color,
    sport: SportType,
    onClick: () -> Unit
) {
    val isLive = match.statut == StatutMatch.EN_COURS
    val isHalf = match.statut == StatutMatch.MI_TEMPS
    val isDone = match.statut == StatutMatch.TERMINE

    val timeStr = remember(match.dateHeurePrevue, match.statut) {
        when {
            isLive || isHalf -> null
            else -> match.dateHeurePrevue?.let {
                SimpleDateFormat("dd/MM HH:mm", Locale.FRANCE).format(it)
            } ?: "À venir"
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Home team
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TeamBadge(name = teamName(match.equipeDomicile_id), accentColor = accentColor, isFavorite = favoriteTeams.contains(match.equipeDomicile_id))
            Spacer(Modifier.width(8.dp))
            Text(
                teamName(match.equipeDomicile_id),
                color = TextPrimary,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        }

        // Center: time / score / status
        Spacer(Modifier.width(8.dp))
        Column(
            modifier = Modifier.widthIn(min = 80.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            when {
                isLive -> {
                    Text(
                        "${match.scoreEquipeA}  –  ${match.scoreEquipeB}",
                        color = accentColor,
                        fontWeight = FontWeight.Black,
                        fontSize = 18.sp
                    )
                    Spacer(Modifier.height(4.dp))
                    LiveChronoPill(chrono = match.chronoActuel, color = accentColor)
                }
                isHalf -> {
                    Text(
                        "${match.scoreEquipeA}  –  ${match.scoreEquipeB}",
                        color = TextPrimary,
                        fontWeight = FontWeight.Black,
                        fontSize = 18.sp
                    )
                    Spacer(Modifier.height(4.dp))
                    HalfTimePill(sport = sport)
                }
                isDone -> {
                    ScorePill(
                        scoreA = match.scoreEquipeA,
                        scoreB = match.scoreEquipeB,
                        sport = sport
                    )
                }
                else -> {
                    TimePill(time = timeStr ?: "—:—")
                }
            }
        }
        Spacer(Modifier.width(8.dp))

        // Away team
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.End
        ) {
            Text(
                teamName(match.equipeExterieur_id),
                color = TextPrimary,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.End,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(8.dp))
            TeamBadge(name = teamName(match.equipeExterieur_id), accentColor = accentColor, isFavorite = favoriteTeams.contains(match.equipeExterieur_id))
        }
    }
}

// ─── Pill Components ──────────────────────────────────────────────────────────

@Composable
private fun TimePill(time: String) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(BgCardLight)
            .padding(horizontal = 12.dp, vertical = 5.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(time, color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
    }
}

@Composable
private fun ScorePill(scoreA: Int, scoreB: Int, sport: SportType) {
    val label = when (sport) {
        SportType.VOLLEYBALL -> "$scoreA - $scoreB sets"
        else -> "$scoreA - $scoreB"
    }
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(BgCardLight)
            .padding(horizontal = 12.dp, vertical = 5.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = TextSecond, fontWeight = FontWeight.Black, fontSize = 13.sp)
    }
}

@Composable
private fun LiveChronoPill(chrono: String, color: Color) {
    val infiniteTransition = rememberInfiniteTransition(label = "live")
    val alpha by infiniteTransition.animateFloat(
        initialValue = 0.4f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(700, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(color.copy(alpha = 0.15f))
            .padding(horizontal = 10.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(color.copy(alpha = alpha))
            )
            Spacer(Modifier.width(5.dp))
            Text(chrono, color = color, fontWeight = FontWeight.Black, fontSize = 12.sp)
        }
    }
}

@Composable
private fun HalfTimePill(sport: SportType) {
    val label = when (sport) {
        SportType.FOOTBALL, SportType.HANDBALL -> "MI-TEMPS"
        SportType.BASKETBALL -> "PAUSE"
        SportType.VOLLEYBALL -> "SET TERMINÉ"
    }
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(Orange.copy(alpha = 0.15f))
            .padding(horizontal = 10.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = Orange, fontWeight = FontWeight.Bold, fontSize = 10.sp)
    }
}

@Composable
private fun LiveBadge(count: Int, color: Color) {
    val infiniteTransition = rememberInfiniteTransition(label = "badge")
    val alpha by infiniteTransition.animateFloat(
        initialValue = 0.5f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            tween(600, easing = LinearEasing),
            RepeatMode.Reverse
        ),
        label = "badgePulse"
    )
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(color.copy(alpha = alpha * 0.2f))
            .padding(horizontal = 8.dp, vertical = 3.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(color.copy(alpha = alpha))
            )
            Spacer(Modifier.width(4.dp))
            Text(
                "$count LIVE",
                color = color,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp
            )
        }
    }
}

// ─── Team Badge ───────────────────────────────────────────────────────────────
@Composable
private fun TeamBadge(name: String, accentColor: Color, isFavorite: Boolean = false) {
    val initials = name.trim().split(" ")
        .take(2)
        .mapNotNull { it.firstOrNull()?.uppercaseChar() }
        .joinToString("")
        .ifEmpty { "?" }

    val hue = (name.hashCode().and(0xFFFFFF).toFloat() / 0xFFFFFF) * 360f
    val badgeColor = Color.hsl(hue, 0.55f, 0.35f)

    Box(
        modifier = Modifier
            .size(30.dp)
            .clip(CircleShape)
            .background(badgeColor.copy(alpha = 0.3f)),
        contentAlignment = Alignment.Center
    ) {
        Text(
            initials,
            color = Color.White.copy(alpha = 0.9f),
            fontWeight = FontWeight.Black,
            fontSize = 10.sp
        )
        if (isFavorite) {
            Box(modifier = Modifier.align(Alignment.TopEnd).offset(x = 6.dp, y = (-6).dp)) {
                Text("⭐", fontSize = 10.sp)
            }
        }
    }
}

@Composable
fun FavoriteClubsDialog(
    teams: List<com.example.myapplication.data.model.Team>,
    tournaments: List<Tournament>,
    favoriteTeams: Set<String>,
    onToggleFavorite: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val teamsBySport = remember(teams, tournaments) {
        val mapping = mutableMapOf<SportType, MutableList<com.example.myapplication.data.model.Team>>()
        SportType.values().forEach { mapping[it] = mutableListOf() }
        
        teams.forEach { team ->
            val tournament = tournaments.find { it.equipesIds.contains(team.id) }
            if (tournament != null) {
                val sport = SportType.fromString(tournament.categorie)
                mapping[sport]?.add(team)
            } else {
                mapping[SportType.FOOTBALL]?.add(team) // Default fallback
            }
        }
        mapping.mapValues { it.value.sortedBy { t -> t.nomEquipe } }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = BgCard,
        title = { Text("Clubs Favoris ⭐", color = TextPrimary, fontWeight = FontWeight.Bold) },
        text = {
            LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(max = 500.dp)) {
                SportType.values().forEach { sport ->
                    val sportTeams = teamsBySport[sport] ?: emptyList()
                    if (sportTeams.isNotEmpty()) {
                        item {
                            Text(
                                text = "${sport.emoji} ${sport.displayName.uppercase()}",
                                color = Teal,
                                fontWeight = FontWeight.Black,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(top = 16.dp, bottom = 6.dp, start = 8.dp)
                            )
                            Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(Divider).padding(horizontal = 8.dp))
                        }
                        items(sportTeams) { team ->
                            val isFav = favoriteTeams.contains(team.id)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onToggleFavorite(team.id) }
                                    .padding(vertical = 12.dp, horizontal = 16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(team.nomEquipe.ifBlank { "Equipe ${team.id}" }, color = TextPrimary, fontSize = 14.sp)
                                Text(if (isFav) "⭐" else "☆", fontSize = 18.sp, color = if (isFav) Color.Yellow else TextSecond)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Fermer", color = Teal) }
        }
    )
}

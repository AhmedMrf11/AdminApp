package com.example.myapplication.ui.match

import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.annotation.OptIn
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.example.myapplication.data.model.Match
import com.example.myapplication.data.model.MatchEvent
import com.example.myapplication.ui.theme.AppColors.AccentPink
import com.example.myapplication.ui.theme.AppColors.BgCard
import com.example.myapplication.ui.theme.AppColors.BgCardLight
import com.example.myapplication.ui.theme.AppColors.BgDark
import com.example.myapplication.ui.theme.AppColors.Divider
import com.example.myapplication.ui.theme.AppColors.Teal
import com.example.myapplication.ui.theme.AppColors.TealGlow
import com.example.myapplication.ui.theme.AppColors.TextPrimary
import com.example.myapplication.ui.theme.AppColors.TextSecond

@Composable
fun LiveMatchScreen(
    viewModel: LiveMatchViewModel,
    modifier: Modifier = Modifier
) {
    val matchState by viewModel.matchState.collectAsState()
    val eventsState by viewModel.matchEventsState.collectAsState()
    val teams by viewModel.teamsState.collectAsState()

    // Helper: resolve team ID -> name
    val teamName: (String) -> String = { id ->
        teams.find { it.id == id }?.nomEquipe ?: id
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF0A0D18), BgDark))),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(modifier = Modifier
            .fillMaxHeight()
            .widthIn(max = 840.dp)
        ) {
            // Top Half: Video Player
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.35f)
                    .background(Color.Black)
            ) {
                matchState?.liveStream?.let { stream ->
                    VideoPlayer(videoUrl = stream.url_StreamDirect)
                } ?: run {
                    Column(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("📺", fontSize = 48.sp, modifier = Modifier.padding(bottom = 8.dp))
                        Text("Flux vidéo non disponible", color = TextSecond, fontWeight = FontWeight.Medium)
                    }
                }
            }

            // Bottom Half: Match Details & Timeline
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.65f)
            ) {
                matchState?.let { match ->
                    // Floating Scoreboard
                    Box(modifier = Modifier.offset(y = (-32).dp).padding(horizontal = 16.dp)) {
                        MatchScoreboard(match, teamName)
                    }
                    
                    // Timeline
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .offset(y = (-16).dp)
                            .padding(horizontal = 16.dp)
                    ) {
                        Text(
                            "TIMELINE DU MATCH",
                            color = Teal,
                            fontWeight = FontWeight.Black,
                            fontSize = 12.sp,
                            letterSpacing = 1.sp,
                            modifier = Modifier.padding(bottom = 12.dp, start = 4.dp)
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .clip(RoundedCornerShape(20.dp))
                                .background(BgCard)
                        ) {
                            if (eventsState.isEmpty()) {
                                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    Text("Aucun événement pour le moment", color = TextSecond, fontSize = 14.sp)
                                }
                            } else {
                                Column {
                                    // Team header row
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(BgCard)
                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(teamName(match.equipeDomicile_id), color = Teal, fontWeight = FontWeight.Black, fontSize = 12.sp, modifier = Modifier.weight(1f), textAlign = TextAlign.End)
                                        Box(modifier = Modifier.width(48.dp))
                                        Text(teamName(match.equipeExterieur_id), color = AccentPink, fontWeight = FontWeight.Black, fontSize = 12.sp, modifier = Modifier.weight(1f), textAlign = TextAlign.Start)
                                    }
                                    MatchEventsTimeline(
                                        events = eventsState,
                                        teamNameResolver = teamName,
                                        homeTeamId = match.equipeDomicile_id,
                                        awayTeamId = match.equipeExterieur_id
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(androidx.media3.common.util.UnstableApi::class)
@Composable
fun VideoPlayer(videoUrl: String) {
    val context = LocalContext.current
    var exoPlayer by remember { mutableStateOf<ExoPlayer?>(null) }

    DisposableEffect(videoUrl) {
        val player = ExoPlayer.Builder(context).build().apply {
            val mediaItem = MediaItem.Builder()
                .setUri(videoUrl)
                .setMimeType(MimeTypes.APPLICATION_M3U8)
                .build()
            setMediaItem(mediaItem)
            prepare()
            playWhenReady = true
        }
        exoPlayer = player
        onDispose {
            player.release()
        }
    }

    AndroidView(
        factory = {
            PlayerView(context).apply {
                player = exoPlayer
                useController = true
                layoutParams = FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
            }
        },
        modifier = Modifier.fillMaxSize()
    )
}

@Composable
fun MatchScoreboard(match: Match, teamNameResolver: (String) -> String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(BgCardLight)
            .padding(16.dp)
    ) {
        val equipeA = teamNameResolver(match.equipeDomicile_id)
        val equipeB = teamNameResolver(match.equipeExterieur_id)

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                TeamBadgeScoreboard(equipeA)
                Spacer(Modifier.height(8.dp))
                Text(equipeA, color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp, textAlign = TextAlign.Center, maxLines = 1)
            }
            
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.wrapContentWidth().padding(horizontal = 16.dp)) {
                Text(
                    text = "${match.scoreEquipeA} - ${match.scoreEquipeB}",
                    color = TextPrimary,
                    fontSize = 36.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 2.sp,
                    maxLines = 1,
                    softWrap = false
                )
                if (match.statut == com.example.myapplication.data.model.StatutMatch.EN_COURS || match.statut == com.example.myapplication.data.model.StatutMatch.MI_TEMPS) {
                    Spacer(Modifier.height(4.dp))
                    LiveChronoPill(match.chronoActuel)
                } else if (match.statut == com.example.myapplication.data.model.StatutMatch.TERMINE) {
                    Spacer(Modifier.height(4.dp))
                    Text("TERMINE", color = TextSecond, fontWeight = FontWeight.Bold, fontSize = 12.sp, letterSpacing = 1.sp)
                }
            }
            
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                TeamBadgeScoreboard(equipeB)
                Spacer(Modifier.height(8.dp))
                Text(equipeB, color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp, textAlign = TextAlign.Center, maxLines = 1)
            }
        }
    }
}

@Composable
fun MatchEventsTimeline(
    events: List<MatchEvent>,
    teamNameResolver: (String) -> String,
    homeTeamId: String,
    awayTeamId: String
) {
    val sorted = events.sortedByDescending { it.minuteHeureJeux.toIntOrNull() ?: 0 }
    LazyColumn(
        contentPadding = PaddingValues(vertical = 8.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        items(sorted) { event ->
            val isHome = event.team_id == homeTeamId
            val icon = when (event.typeEvenement.name) {
                "BUT"          -> "⚽"
                "OWN_GOAL"    -> "⚽🔁"
                "CARTON_JAUNE" -> "🟨"
                "CARTON_ROUGE" -> "🟥"
                else           -> "📌"
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp, horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // LEFT side – home team events
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
                    if (isHome) {
                        EventChip(event, icon, alignRight = true)
                    }
                }
                // Center minute pip
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(Teal.copy(alpha = 0.15f))
                            .padding(horizontal = 6.dp, vertical = 3.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("${event.minuteHeureJeux}'", color = Teal, fontWeight = FontWeight.Black, fontSize = 11.sp)
                    }
                }
                // RIGHT side – away team events
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    if (!isHome) {
                        EventChip(event, icon, alignRight = false)
                    }
                }
            }
        }
    }
}

@Composable
private fun EventChip(event: MatchEvent, icon: String, alignRight: Boolean) {
    Column(
        horizontalAlignment = if (alignRight) Alignment.End else Alignment.Start,
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(BgCard)
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (alignRight) {
                Column(horizontalAlignment = Alignment.End) {
                    Text(event.description.ifBlank { event.typeEvenement.name.replace("_", " ") }, color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, textAlign = TextAlign.End)
                }
                Spacer(Modifier.width(6.dp))
                Text(icon, fontSize = 16.sp)
            } else {
                Text(icon, fontSize = 16.sp)
                Spacer(Modifier.width(6.dp))
                Column {
                    Text(event.description.ifBlank { event.typeEvenement.name.replace("_", " ") }, color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                }
            }
        }
    }
}

@Composable
private fun LiveChronoPill(chrono: String) {
    val infiniteTransition = rememberInfiniteTransition()
    val alpha by infiniteTransition.animateFloat(
        initialValue = 0.4f, targetValue = 1f,
        animationSpec = infiniteRepeatable(animation = tween(800, easing = FastOutSlowInEasing), repeatMode = RepeatMode.Reverse)
    )
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(TealGlow)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(Teal.copy(alpha = alpha)))
            Spacer(Modifier.width(6.dp))
            Text(chrono, color = Teal, fontWeight = FontWeight.Black, fontSize = 14.sp)
        }
    }
}

@Composable
private fun TeamBadgeScoreboard(name: String) {
    val initials = name.trim().split(" ").take(2).mapNotNull { it.firstOrNull()?.uppercaseChar() }.joinToString("").ifEmpty { "?" }
    val hue = (name.hashCode().and(0xFFFFFF).toFloat() / 0xFFFFFF) * 360f
    val badgeColor = Color.hsl(hue, 0.6f, 0.4f)
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(badgeColor.copy(alpha = 0.3f))
            .border(2.dp, badgeColor.copy(alpha = 0.8f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Text(initials, color = Color.White, fontWeight = FontWeight.Black, fontSize = 16.sp)
    }
}

package com.example.myapplication.ui.tv

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapplication.ui.match.LiveMatchViewModel
import com.example.myapplication.ui.match.MatchEventsTimeline
import com.example.myapplication.ui.match.MatchScoreboard
import com.example.myapplication.ui.match.VideoPlayer
import com.example.myapplication.ui.theme.AppColors.AccentPink
import com.example.myapplication.ui.theme.AppColors.BgCard
import com.example.myapplication.ui.theme.AppColors.BgDark
import com.example.myapplication.ui.theme.AppColors.Teal

@Composable
fun TvScoreboardScreen(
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

    // TV layout should be forced Landscape in Manifest.
    Row(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF0A0D18), BgDark)))
            .padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Left Side: Live Video (65%)
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .weight(0.65f)
                .clip(RoundedCornerShape(32.dp))
                .background(Color.Black)
        ) {
            matchState?.liveStream?.let { stream ->
                VideoPlayer(videoUrl = stream.url_StreamDirect)
            } ?: run {
                Column(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("📺", fontSize = 64.sp, modifier = Modifier.padding(bottom = 16.dp))
                    Text(
                        text = "FLUX VIDÉO ABSENT",
                        color = Color.DarkGray,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 2.sp
                    )
                }
            }
            
            // Subtle "LIVE" indicator in top right of video
            if (matchState?.liveStream != null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(24.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFFFF5252).copy(alpha = 0.9f))
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text("EN DIRECT", color = Color.White, fontWeight = FontWeight.Black, fontSize = 14.sp)
                }
            }
        }

        // Right Side: Data Panel (35%)
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .weight(0.35f)
                .clip(RoundedCornerShape(32.dp))
                .background(BgCard)
                .padding(24.dp)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Text(
                    text = "SCHOOLSPORT",
                    color = Teal,
                    fontWeight = FontWeight.Black,
                    fontSize = 32.sp,
                    letterSpacing = 2.sp,
                    modifier = Modifier.padding(bottom = 24.dp)
                )

                matchState?.let { match ->
                    MatchScoreboard(match, teamName)
                    
                    Spacer(modifier = Modifier.height(32.dp))
                    
                    // Boxed Timeline wrapper to contain list background
                    Box(modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(20.dp)).background(Color.Transparent)) {
                        Column {
                            // Team header row
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(BgCard.copy(alpha=0.7f))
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

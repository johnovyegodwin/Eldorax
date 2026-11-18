package com.example.ui.screens.notifications

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.ui.components.FrostedGlassCard
import com.example.ui.components.MidnightAmbientBackground
import com.example.ui.components.StaggeredReveal
import com.example.ui.screens.home.HomeViewModel
import com.example.ui.theme.*

data class EldoraxNotificationItem(
    val id: String,
    val title: String,
    val body: String,
    val timestamp: String,
    val icon: ImageVector,
    val badgeGradient: List<Color>,
    val targetRoute: String? = null
)

@Composable
fun NotificationsScreen(
    homeViewModel: HomeViewModel,
    onBack: () -> Unit,
    onNavigateRoute: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val state by homeViewModel.uiState.collectAsStateWithLifecycle()
    val colors = LocalEldoraxColors.current

    val items = remember(state.sessionsCount, state.turnsCount, state.practicedCount, state.achievements) {
        buildList {
            val xp = state.achievements?.xp ?: 0
            add(
                EldoraxNotificationItem(
                    id = "notif_badge",
                    title = if (state.practicedCount > 0) "Achievement Unlocked!" else "Start Your Streak!",
                    body = if (state.practicedCount > 0) {
                        "You earned $xp XP across your sign sessions and practice."
                    } else {
                        "Complete your first practice sign to earn the Learning Star badge."
                    },
                    timestamp = "2m ago",
                    icon = Icons.Default.Star,
                    badgeGradient = listOf(IndigoAccent, NeonViolet),
                    targetRoute = "achievements"
                )
            )
            add(
                EldoraxNotificationItem(
                    id = "notif_progress",
                    title = "Great Progress!",
                    body = "You have logged ${state.sessionsCount} sessions and ${state.turnsCount} translation turns.",
                    timestamp = "1h ago",
                    icon = Icons.Default.CheckCircle,
                    badgeGradient = listOf(NeonEmerald, Color(0xFF059669)),
                    targetRoute = "history"
                )
            )
            add(
                EldoraxNotificationItem(
                    id = "notif_game",
                    title = "New Game Challenge Ready!",
                    body = "Test your ${state.dialect} speed in the 5-Round Sign Quiz.",
                    timestamp = "3h ago",
                    icon = Icons.Default.SportsEsports,
                    badgeGradient = listOf(SkyCyan, ElectricBlue),
                    targetRoute = "game"
                )
            )
            add(
                EldoraxNotificationItem(
                    id = "notif_welcome",
                    title = "Welcome to Eldorax Plus!",
                    body = "Thanks for being part of our inclusive communication community.",
                    timestamp = "1d ago",
                    icon = Icons.Default.Campaign,
                    badgeGradient = listOf(NeonViolet, Color(0xFFA855F7)),
                    targetRoute = "learn"
                )
            )
        }
    }

    MidnightAmbientBackground(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
        ) {
            Spacer(modifier = Modifier.height(6.dp))
            Box(modifier = Modifier.fillMaxWidth()) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back),
                        tint = colors.textPrimary
                    )
                }
                Text(
                    text = "Notifications",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = OutfitFontFamily,
                        color = colors.textPrimary
                    ),
                    modifier = Modifier.align(Alignment.Center)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(
                    onClick = homeViewModel::markAllNotificationsRead,
                    modifier = Modifier.testTag("notifications_mark_read")
                ) {
                    Text(
                        text = if (state.notificationsMarkedRead) "All caught up" else "Mark all as read",
                        style = MaterialTheme.typography.labelLarge.copy(
                            color = if (state.notificationsMarkedRead) colors.textMuted else SkyCyan
                        )
                    )
                }
            }

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 24.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                itemsIndexed(items, key = { _, item -> item.id }) { idx, notif ->
                    val unread = !state.notificationsMarkedRead && idx < 3
                    StaggeredReveal(index = idx) {
                        FrostedGlassCard(
                            onClick = {
                                homeViewModel.markAllNotificationsRead()
                                notif.targetRoute?.let(onNavigateRoute)
                            },
                            cornerRadius = 18.dp,
                            borderColor = if (unread) SkyCyan.copy(alpha = 0.45f) else colors.cardBorder,
                            modifier = Modifier.testTag("notification_card_${notif.id}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(46.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(Brush.linearGradient(notif.badgeGradient)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = notif.icon,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = notif.title,
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                color = colors.textPrimary,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            text = notif.timestamp,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                color = colors.textMuted,
                                                fontSize = 11.sp
                                            )
                                        )
                                    }
                                    Text(
                                        text = notif.body,
                                        style = MaterialTheme.typography.bodySmall.copy(color = colors.textSecondary)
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

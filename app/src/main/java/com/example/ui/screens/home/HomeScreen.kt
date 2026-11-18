package com.example.ui.screens.home

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.model.EldoraxConstants
import com.example.ui.components.*
import com.example.ui.screens.emergency.EmergencySosDialog
import com.example.ui.theme.*

@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onOpenDrawer: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenAchievements: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenLiveSession: (scenarioId: String?, initialPhrase: String?) -> Unit,
    onOpenGame: () -> Unit,
    onOpenLearn: () -> Unit,
    onOpenSessionDetail: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = LocalEldoraxColors.current
    val context = LocalContext.current

    MidnightAmbientBackground(modifier = modifier) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = 18.dp),
            contentPadding = PaddingValues(top = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Screen 1 Top Bar: Eldorax Logo + "Eldorax Plus" | Notification Bell with badge
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(onClick = onOpenDrawer)
                            .padding(vertical = 4.dp, horizontal = 2.dp)
                            .testTag("home_brand_drawer_trigger")
                    ) {
                        EldoraxLogoMark(size = 34.dp)
                        Text(
                            text = "Eldorax Plus",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = OutfitFontFamily,
                                fontWeight = FontWeight.Bold,
                                color = colors.textPrimary
                            )
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        // Subtle SOS pill
                        Surface(
                            onClick = { viewModel.setEmergencySosOpen(true) },
                            shape = RoundedCornerShape(999.dp),
                            color = ErrorCoral.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, ErrorCoral.copy(alpha = 0.55f)),
                            modifier = Modifier
                                .heightIn(min = 40.dp)
                                .testTag("home_sos_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Default.Warning, contentDescription = "Emergency SOS", tint = ErrorCoral, modifier = Modifier.size(15.dp))
                                Text("SOS", style = MonoCounterStyle.copy(fontSize = 11.sp, color = ErrorCoral))
                            }
                        }

                        BadgedBox(
                            badge = {
                                if (!state.notificationsMarkedRead) {
                                    Badge(
                                        containerColor = ErrorCoral,
                                        contentColor = Color.White
                                    ) {
                                        Text("3", fontSize = 10.sp)
                                    }
                                }
                            }
                        ) {
                            IconButton(
                                onClick = onOpenNotifications,
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(CircleShape)
                                    .background(colors.cardSurface.copy(alpha = 0.75f))
                                    .border(1.dp, colors.cardBorder, CircleShape)
                                    .testTag("home_notifications_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Notifications,
                                    contentDescription = "Notifications",
                                    tint = colors.textPrimary
                                )
                            }
                        }
                    }
                }
            }

            // Screen 1 Hero Banner + Overlapping "Start Live Session" CTA
            item {
                StaggeredReveal(index = 0) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        // Hero atmospheric card
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 26.dp)
                                .clip(RoundedCornerShape(26.dp))
                                .background(
                                    Brush.linearGradient(
                                        listOf(
                                            Color(0xFF0A122E),
                                            Color(0xFF131D48),
                                            Color(0xFF281859)
                                        )
                                    )
                                )
                                .border(1.dp, colors.cardBorderStrong, RoundedCornerShape(26.dp))
                                .height(250.dp)
                        ) {
                            // Flowing neon aura waves inside hero
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        listOf(ElectricBlue.copy(alpha = 0.45f), Color.Transparent)
                                    ),
                                    radius = size.width * 0.55f,
                                    center = Offset(size.width * 0.78f, size.height * 0.35f)
                                )
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        listOf(NeonViolet.copy(alpha = 0.38f), Color.Transparent)
                                    ),
                                    radius = size.width * 0.48f,
                                    center = Offset(size.width * 0.25f, size.height * 0.85f)
                                )
                            }

                            // Right-side demonstrator portrait (dynamic from API or illustrated fallback)
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .fillMaxHeight()
                                    .fillMaxWidth(0.50f),
                                contentAlignment = Alignment.Center
                            ) {
                                val heroImg = state.dailySign?.word?.image
                                if (!heroImg.isNullOrBlank()) {
                                    AsyncImage(
                                        model = ImageRequest.Builder(context).data(heroImg).crossfade(true).build(),
                                        contentDescription = "Sign demonstrator",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        EldoraxLogoMark(size = 86.dp)
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = SkyCyan.copy(alpha = 0.18f),
                                            border = BorderStroke(1.dp, SkyCyan.copy(alpha = 0.5f))
                                        ) {
                                            Text(
                                                text = EldoraxConstants.dialectShortCode(state.dialect),
                                                style = MonoCounterStyle.copy(fontSize = 11.sp, color = SkyCyan),
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                }
                                // Soft left edge scrim blending into hero copy
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.horizontalGradient(
                                                listOf(Color(0xFF0A122E).copy(alpha = 0.85f), Color.Transparent)
                                            )
                                        )
                                )
                            }

                            // Left Hero Headline matching Screen 1
                            Column(
                                modifier = Modifier
                                    .align(Alignment.CenterStart)
                                    .fillMaxWidth(0.65f)
                                    .padding(start = 20.dp, bottom = 22.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = buildAnnotatedString {
                                        withStyle(SpanStyle(color = Color.White, fontWeight = FontWeight.Bold)) {
                                            append("Bridging\n")
                                        }
                                        withStyle(
                                            SpanStyle(
                                                brush = Brush.horizontalGradient(listOf(SkyCyan, IndigoAccent, NeonViolet)),
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                        ) {
                                            append("Communication\n")
                                        }
                                        withStyle(SpanStyle(color = Color.White, fontWeight = FontWeight.Bold)) {
                                            append("for Everyone")
                                        }
                                    },
                                    style = MaterialTheme.typography.headlineLarge.copy(
                                        fontFamily = OutfitFontFamily,
                                        fontSize = 25.sp,
                                        lineHeight = 30.sp
                                    )
                                )
                                Text(
                                    text = "Translate. Learn. Connect.",
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        color = Color.White.copy(alpha = 0.80f)
                                    )
                                )
                            }
                        }

                        // Overlapping Glowing Pill CTA matching Screen 1
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp)
                                .heightIn(min = 58.dp)
                                .shadow(
                                    elevation = 20.dp,
                                    shape = RoundedCornerShape(999.dp),
                                    ambientColor = SkyCyan,
                                    spotColor = NeonViolet
                                )
                                .clip(RoundedCornerShape(999.dp))
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(SkyCyan, ElectricBlue, IndigoAccent, NeonViolet)
                                    )
                                )
                                .border(1.5.dp, Color.White.copy(alpha = 0.45f), RoundedCornerShape(999.dp))
                                .clickable { onOpenLiveSession(null, null) }
                                .padding(horizontal = 20.dp)
                                .testTag("card_start_live_session"),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(Color.White.copy(alpha = 0.22f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Default.Mic, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                                    }
                                    Text(
                                        text = "Start Live Session",
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontFamily = OutfitFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
                                        )
                                    )
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Screen 1: 4-Column Quick Action Grid (Learn Signs | Play Games | Track Progress | More)
            item {
                StaggeredReveal(index = 1) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        HomeQuickTile(
                            title = "Learn\nSigns",
                            icon = Icons.Default.School,
                            gradient = listOf(SkyCyan, ElectricBlue),
                            onClick = onOpenLearn,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("quick_tile_learn")
                        )
                        HomeQuickTile(
                            title = "Play\nGames",
                            icon = Icons.Default.SportsEsports,
                            gradient = listOf(IndigoAccent, NeonViolet),
                            onClick = onOpenGame,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("quick_tile_game")
                        )
                        HomeQuickTile(
                            title = "Track\nProgress",
                            icon = Icons.Default.Verified,
                            gradient = listOf(NeonEmerald, SkyCyan),
                            onClick = onOpenHistory,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("quick_tile_progress")
                        )
                        HomeQuickTile(
                            title = "More",
                            icon = Icons.Default.GridView,
                            gradient = listOf(NeonViolet, ElectricBlue),
                            onClick = onOpenDrawer,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("quick_tile_more")
                        )
                    }
                }
            }

            // Daily Goal & Streak XP Card (opens Achievements screen)
            state.achievements?.let { ach ->
                item {
                    StaggeredReveal(index = 2) {
                        val goalFraction by animateFloatAsState(
                            targetValue = (ach.dailyCompleted.toFloat() / ach.dailyGoalTarget.coerceAtLeast(1)).coerceIn(0f, 1f),
                            animationSpec = spring(stiffness = Spring.StiffnessLow),
                            label = "daily_goal"
                        )
                        FrostedGlassCard(
                            onClick = onOpenAchievements,
                            cornerRadius = 18.dp,
                            borderColor = RewardAmber.copy(alpha = 0.4f),
                            modifier = Modifier.testTag("home_achievements_card")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(42.dp)
                                            .clip(CircleShape)
                                            .background(RewardAmber.copy(alpha = 0.16f))
                                            .border(1.dp, RewardAmber.copy(alpha = 0.5f), CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Default.LocalFireDepartment, contentDescription = null, tint = RewardAmber)
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(
                                                text = "Level ${ach.level} · ${ach.streakDays}d Streak",
                                                style = MaterialTheme.typography.titleSmall.copy(
                                                    color = colors.textPrimary,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            )
                                            Text(
                                                text = "${ach.xp} XP",
                                                style = MonoCounterStyle.copy(fontSize = 11.sp, color = SkyCyan)
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(6.dp))
                                        LinearProgressIndicator(
                                            progress = { goalFraction },
                                            color = NeonEmerald,
                                            trackColor = colors.cardElevated,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(6.dp)
                                                .clip(CircleShape)
                                        )
                                        Spacer(modifier = Modifier.height(3.dp))
                                        Text(
                                            text = "Daily Goal: ${ach.dailyCompleted}/${ach.dailyGoalTarget} · View Badges",
                                            style = MaterialTheme.typography.bodySmall.copy(color = colors.textSecondary)
                                        )
                                    }
                                }
                                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = colors.textSecondary)
                            }
                        }
                    }
                }
            }

            // Bridge by Setting quick launchers
            item {
                StaggeredReveal(index = 3) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Bridge by Setting",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = OutfitFontFamily,
                                color = colors.textPrimary
                            )
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            state.scenarios.forEach { scenario ->
                                val icon = when (scenario.id.lowercase()) {
                                    "hospital" -> Icons.Default.LocalHospital
                                    "bank" -> Icons.Default.AccountBalance
                                    "classroom" -> Icons.Default.School
                                    "emergency" -> Icons.Default.Warning
                                    else -> Icons.Default.SupportAgent
                                }
                                val accent = if (scenario.id.equals("emergency", true)) ErrorCoral else SkyCyan
                                Surface(
                                    onClick = { onOpenLiveSession(scenario.id, null) },
                                    shape = RoundedCornerShape(16.dp),
                                    color = colors.cardSurface,
                                    border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
                                    modifier = Modifier.heightIn(min = 46.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                                        Text(
                                            text = scenario.name,
                                            style = MaterialTheme.typography.labelLarge.copy(color = colors.textPrimary)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Sign of the Day Spotlight Card
            state.dailySign?.word?.let { dailyWord ->
                item {
                    StaggeredReveal(index = 4) {
                        FrostedGlassCard(
                            onClick = { onOpenLiveSession(null, dailyWord.token) },
                            cornerRadius = 20.dp,
                            borderColor = SkyCyan.copy(alpha = 0.4f)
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
                                        .size(60.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(colors.stageBackdrop),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (!dailyWord.image.isNullOrBlank()) {
                                        AsyncImage(
                                            model = ImageRequest.Builder(context).data(dailyWord.image).crossfade(true).build(),
                                            contentDescription = "Sign of the day ${dailyWord.token}",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else {
                                        Icon(Icons.Default.BackHand, contentDescription = null, tint = ElectricBlue, modifier = Modifier.size(28.dp))
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "SIGN OF THE DAY",
                                        style = MonoGlossStyle.copy(fontSize = 10.sp, color = SkyCyan)
                                    )
                                    Text(
                                        text = dailyWord.token,
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontFamily = OutfitFontFamily,
                                            color = colors.textPrimary
                                        )
                                    )
                                    Text(
                                        text = state.dailySign?.tip ?: dailyWord.hint ?: "Tap to see demonstration",
                                        style = MaterialTheme.typography.bodySmall.copy(color = colors.textSecondary),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Icon(Icons.Default.PlayCircle, contentDescription = "Play sign", tint = SkyCyan, modifier = Modifier.size(32.dp))
                            }
                        }
                    }
                }
            }

            // Recent Bridge Sessions
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Recent Bridge Sessions",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = OutfitFontFamily,
                            color = colors.textPrimary
                        )
                    )
                    TextButton(onClick = onOpenHistory) {
                        Text("View All", style = MaterialTheme.typography.labelLarge.copy(color = SkyCyan))
                    }
                }
            }

            if (state.isLoading) {
                items(2) {
                    ShimmerPlaceholder(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(68.dp),
                        cornerRadius = 18.dp
                    )
                }
            } else if (state.recentSessions.isEmpty()) {
                item {
                    FrostedGlassCard(cornerRadius = 18.dp) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text("No bridge sessions yet", style = MaterialTheme.typography.titleSmall.copy(color = colors.textPrimary))
                            Text(
                                text = "Tap Start Live Session above to start translating.",
                                style = MaterialTheme.typography.bodySmall.copy(color = colors.textSecondary)
                            )
                        }
                    }
                }
            } else {
                items(state.recentSessions, key = { it.id }) { session ->
                    FrostedGlassCard(
                        onClick = { onOpenSessionDetail(session.id) },
                        cornerRadius = 18.dp
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = session.title ?: "Live Bridge Session",
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        color = colors.textPrimary,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = session.createdAt?.take(10) ?: "Recent",
                                    style = MaterialTheme.typography.bodySmall.copy(color = colors.textMuted)
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = ElectricBlue.copy(alpha = 0.16f),
                                    border = BorderStroke(1.dp, ElectricBlue.copy(alpha = 0.4f))
                                ) {
                                    Text(
                                        text = EldoraxConstants.dialectShortCode(session.dialect ?: state.dialect),
                                        style = MonoCounterStyle.copy(fontSize = 11.sp, color = SkyCyan),
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = colors.textSecondary)
                            }
                        }
                    }
                }
            }
        }
    }

    if (state.isEmergencySosOpen) {
        EmergencySosDialog(
            dialectShortCode = EldoraxConstants.dialectShortCode(state.dialect),
            onDismiss = { viewModel.setEmergencySosOpen(false) },
            onSpeakPhrase = viewModel::speakEmergencyPhrase,
            onSignPhrase = { phrase -> onOpenLiveSession("emergency", phrase) }
        )
    }
}

@Composable
private fun HomeQuickTile(
    title: String,
    icon: ImageVector,
    gradient: List<Color>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalEldoraxColors.current
    FrostedGlassCard(
        onClick = onClick,
        cornerRadius = 18.dp,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .height(104.dp)
                .padding(horizontal = 6.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Brush.linearGradient(gradient).let { it }),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall.copy(
                    color = colors.textPrimary,
                    fontWeight = FontWeight.Medium,
                    lineHeight = 14.sp
                ),
                textAlign = TextAlign.Center,
                maxLines = 2
            )
        }
    }
}

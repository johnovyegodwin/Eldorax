package com.example.ui.screens.profile

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Logout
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.EldoraxConstants
import com.example.ui.components.AnimatedNumericRollup
import com.example.ui.components.FrostedGlassCard
import com.example.ui.components.MidnightAmbientBackground
import com.example.ui.components.PersonaAvatarBadge
import com.example.ui.components.StaggeredReveal
import com.example.ui.components.WeeklyProgressChart
import com.example.ui.screens.home.HomeViewModel
import com.example.ui.theme.*

@Composable
fun ProfileScreen(
    viewModel: ProfileViewModel,
    homeViewModel: HomeViewModel,
    onOpenDrawer: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAchievements: () -> Unit,
    onOpenHistory: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val homeState by homeViewModel.uiState.collectAsStateWithLifecycle()
    val colors = LocalEldoraxColors.current

    MidnightAmbientBackground(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(top = 10.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Screen 5 Header: Menu | "My Profile" | Settings Gear
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = onOpenDrawer,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(Icons.Default.Menu, contentDescription = "Open menu", tint = colors.textPrimary)
                }
                Text(
                    text = "My Profile",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = OutfitFontFamily,
                        color = colors.textPrimary
                    )
                )
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("profile_settings_gear")
                ) {
                    Icon(Icons.Default.Settings, contentDescription = "Settings", tint = colors.textPrimary)
                }
            }

            // Screen 5 Identity Row with Glowing Ring Avatar + Crown Badge
            StaggeredReveal(index = 0) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .border(2.5.dp, Brush.linearGradient(listOf(SkyCyan, IndigoAccent, NeonViolet)), CircleShape)
                            .padding(3.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        PersonaAvatarBadge(
                            name = state.displayName,
                            accentColor = ElectricBlue,
                            size = 64.dp
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = state.displayName,
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontFamily = OutfitFontFamily,
                                fontWeight = FontWeight.Bold,
                                color = colors.textPrimary
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Default.WorkspacePremium, contentDescription = null, tint = IndigoAccent, modifier = Modifier.size(16.dp))
                            Text(
                                text = "Premium Member · ${EldoraxConstants.dialectShortCode(state.dialect)}",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = IndigoAccent,
                                    fontWeight = FontWeight.SemiBold
                                )
                            )
                        }
                        if (state.email.isNotBlank()) {
                            Text(
                                text = state.email,
                                style = MaterialTheme.typography.bodySmall.copy(color = colors.textMuted),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Screen 5: 3-Column Profile Stat Cards (Sessions | Turns | Words Learned)
            StaggeredReveal(index = 1) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ProfileStatCard(
                        value = homeState.sessionsCount,
                        label = "Sessions",
                        icon = Icons.Default.GraphicEq,
                        accent = SkyCyan,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("profile_stat_sessions")
                    )
                    ProfileStatCard(
                        value = homeState.turnsCount,
                        label = "Turns",
                        icon = Icons.Default.TrackChanges,
                        accent = NeonViolet,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("profile_stat_turns")
                    )
                    ProfileStatCard(
                        value = homeState.practicedCount,
                        label = "Words\nLearned",
                        icon = Icons.Default.School,
                        accent = NeonEmerald,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("profile_stat_practiced")
                    )
                }
            }

            // Screen 5: "My Progress" + "View All ->" + Chart
            StaggeredReveal(index = 2) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "My Progress",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = OutfitFontFamily,
                                color = colors.textPrimary
                            )
                        )
                        TextButton(
                            onClick = onOpenHistory,
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Text("View All", style = MaterialTheme.typography.labelLarge.copy(color = SkyCyan))
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = SkyCyan, modifier = Modifier.size(16.dp))
                        }
                    }

                    FrostedGlassCard(cornerRadius = 20.dp) {
                        Box(modifier = Modifier.padding(16.dp)) {
                            WeeklyProgressChart(dayValues = homeState.weeklyChart)
                        }
                    }
                }
            }

            // Screen 5: "Keep Going! You're doing great!" Trophy Banner -> opens AchievementsScreen
            StaggeredReveal(index = 3) {
                FrostedGlassCard(
                    onClick = onOpenAchievements,
                    cornerRadius = 20.dp,
                    borderColor = NeonViolet.copy(alpha = 0.55f),
                    backgroundColor = colors.cardElevated.copy(alpha = 0.9f),
                    modifier = Modifier.testTag("profile_keep_going_card")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(RewardAmber.copy(alpha = 0.18f))
                                    .border(1.dp, RewardAmber.copy(alpha = 0.5f), RoundedCornerShape(14.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = RewardAmber, modifier = Modifier.size(26.dp))
                            }
                            Column {
                                Text(
                                    text = "Keep Going!",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontFamily = OutfitFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.textPrimary
                                    )
                                )
                                Text(
                                    text = "You're doing great! Tap for achievements",
                                    style = MaterialTheme.typography.bodySmall.copy(color = colors.textSecondary)
                                )
                            }
                        }
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = colors.textSecondary)
                    }
                }
            }

            // Quick Demonstrator Persona Picker
            FrostedGlassCard(cornerRadius = 20.dp) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Demonstrator Persona",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = OutfitFontFamily,
                            color = colors.textPrimary
                        )
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        EldoraxConstants.PERSONAS.forEach { persona ->
                            val selected = state.personaUiId == persona.uiId
                            Surface(
                                onClick = { viewModel.selectPersona(persona.uiId) },
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) colors.cardElevated else colors.cardSurface,
                                border = BorderStroke(1.dp, if (selected) SkyCyan else colors.cardBorder),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("persona_${persona.uiId}")
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    PersonaAvatarBadge(
                                        name = persona.displayName,
                                        accentColor = Color(persona.accentHex),
                                        size = 38.dp
                                    )
                                    Text(
                                        text = persona.displayName,
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            color = if (selected) SkyCyan else colors.textPrimary
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            }

            OutlinedButton(
                onClick = viewModel::signOut,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, colors.cardBorderStrong),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp)
                    .testTag("profile_sign_out")
            ) {
                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, tint = colors.textPrimary)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Log Out", color = colors.textPrimary)
            }
        }
    }
}

@Composable
private fun ProfileStatCard(
    value: Int,
    label: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val colors = LocalEldoraxColors.current
    FrostedGlassCard(cornerRadius = 18.dp, modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
            AnimatedNumericRollup(
                targetValue = value,
                style = MonoCounterStyle.copy(fontSize = 22.sp, color = colors.textPrimary)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall.copy(
                    color = colors.textSecondary,
                    lineHeight = 14.sp
                ),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                maxLines = 2
            )
        }
    }
}

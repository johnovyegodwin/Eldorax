package com.example.ui.screens.achievements

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.ui.components.FrostedGlassCard
import com.example.ui.components.MidnightAmbientBackground
import com.example.ui.components.StaggeredReveal
import com.example.ui.screens.home.HomeViewModel
import com.example.ui.theme.*
import kotlin.math.cos
import kotlin.math.sin

private data class ShowcaseBadgeSpec(
    val id: String,
    val title: String,
    val icon: ImageVector,
    val primaryColor: Color,
    val secondaryColor: Color,
    val unlocked: Boolean,
    val progressText: String
)

@Composable
fun AchievementsScreen(
    homeViewModel: HomeViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by homeViewModel.uiState.collectAsStateWithLifecycle()
    val colors = LocalEldoraxColors.current
    val ach = state.achievements

    val badgeMap = ach?.badges.orEmpty().associateBy { it.id }

    val showcaseBadges = listOf(
        ShowcaseBadgeSpec(
            id = "first_bridge",
            title = "First Session",
            icon = Icons.Default.Star,
            primaryColor = IndigoAccent,
            secondaryColor = RewardAmber,
            unlocked = badgeMap["first_bridge"]?.unlocked ?: (state.sessionsCount >= 1),
            progressText = "${state.sessionsCount.coerceAtMost(1)}/1"
        ),
        ShowcaseBadgeSpec(
            id = "streak_5",
            title = "5 Day Streak",
            icon = Icons.Default.LocalFireDepartment,
            primaryColor = ErrorCoral,
            secondaryColor = RewardAmber,
            unlocked = (ach?.streakDays ?: 0) >= 5,
            progressText = "${(ach?.streakDays ?: 0).coerceAtMost(5)}/5d"
        ),
        ShowcaseBadgeSpec(
            id = "sharp_hands",
            title = "Learning Star",
            icon = Icons.Default.School,
            primaryColor = ElectricBlue,
            secondaryColor = SkyCyan,
            unlocked = badgeMap["sharp_hands"]?.unlocked ?: (state.practicedCount >= 5),
            progressText = "${state.practicedCount.coerceAtMost(5)}/5"
        ),
        ShowcaseBadgeSpec(
            id = "game_champ",
            title = "Game Champion",
            icon = Icons.Default.EmojiEvents,
            primaryColor = RewardAmber,
            secondaryColor = Color(0xFFFFD166),
            unlocked = (ach?.xp ?: 0) >= 150,
            progressText = "${(ach?.xp ?: 0).coerceAtMost(150)}/150 XP"
        ),
        ShowcaseBadgeSpec(
            id = "conversationalist",
            title = "Translation Pro",
            icon = Icons.Default.Translate,
            primaryColor = NeonEmerald,
            secondaryColor = SkyCyan,
            unlocked = badgeMap["conversationalist"]?.unlocked ?: (state.turnsCount >= 10),
            progressText = "${state.turnsCount.coerceAtMost(10)}/10"
        ),
        ShowcaseBadgeSpec(
            id = "bridge_master",
            title = "Community Hero",
            icon = Icons.Default.Groups,
            primaryColor = NeonViolet,
            secondaryColor = IndigoAccent,
            unlocked = badgeMap["bridge_master"]?.unlocked ?: ((ach?.xp ?: 0) >= 500),
            progressText = "${(ach?.xp ?: 0).coerceAtMost(500)}/500 XP"
        )
    )

    MidnightAmbientBackground(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Centered Top Bar matching showcase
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
                    text = "Achievements",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = OutfitFontFamily,
                        color = colors.textPrimary
                    ),
                    modifier = Modifier.align(Alignment.Center)
                )
            }

            // Hero Trophy + Laurel Wreath + Confetti Illustration
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(168.dp),
                contentAlignment = Alignment.Center
            ) {
                TrophyLaurelHeroCanvas(modifier = Modifier.size(210.dp, 160.dp))
                Icon(
                    imageVector = Icons.Default.EmojiEvents,
                    contentDescription = null,
                    tint = Color(0xFFFFC947),
                    modifier = Modifier
                        .size(72.dp)
                        .offset(y = (-4).dp)
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "You're Amazing!",
                    style = MaterialTheme.typography.headlineLarge.copy(
                        fontFamily = OutfitFontFamily,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary
                    )
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Keep learning and unlock more badges · ${ach?.xp ?: 0} XP",
                    style = MaterialTheme.typography.bodyMedium.copy(color = colors.textSecondary),
                    textAlign = TextAlign.Center
                )
            }

            // 3x2 Shield Badges Grid
            val rows = showcaseBadges.chunked(3)
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                rows.forEachIndexed { rowIdx, rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowItems.forEachIndexed { colIdx, badge ->
                            StaggeredReveal(
                                index = rowIdx * 3 + colIdx,
                                modifier = Modifier.weight(1f)
                            ) {
                                FrostedGlassCard(
                                    cornerRadius = 18.dp,
                                    borderColor = if (badge.unlocked) badge.primaryColor.copy(alpha = 0.7f) else colors.cardBorder,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .alpha(if (badge.unlocked) 1f else 0.72f)
                                        .testTag("achievement_badge_${badge.id}")
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 8.dp, vertical = 14.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier.size(60.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            ShieldBadgeCanvas(
                                                primary = badge.primaryColor,
                                                secondary = badge.secondaryColor,
                                                unlocked = badge.unlocked,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                            Icon(
                                                imageVector = badge.icon,
                                                contentDescription = badge.title,
                                                tint = Color.White,
                                                modifier = Modifier.size(26.dp)
                                            )
                                        }
                                        Text(
                                            text = badge.title,
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                color = colors.textPrimary,
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 12.sp
                                            ),
                                            textAlign = TextAlign.Center,
                                            maxLines = 1
                                        )
                                        Text(
                                            text = if (badge.unlocked) "Unlocked" else badge.progressText,
                                            style = MonoCounterStyle.copy(
                                                fontSize = 10.sp,
                                                color = if (badge.unlocked) NeonEmerald else colors.textMuted
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun TrophyLaurelHeroCanvas(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f

        // Warm golden radial aura
        drawCircle(
            brush = Brush.radialGradient(
                listOf(RewardAmber.copy(alpha = 0.36f), ElectricBlue.copy(alpha = 0.14f), Color.Transparent)
            ),
            radius = size.width * 0.48f,
            center = Offset(cx, cy)
        )

        // Left & right stylized laurel arcs
        val laurelBrush = Brush.verticalGradient(listOf(Color(0xFFFFD166), RewardAmber))
        val leftArc = Path().apply {
            moveTo(cx - 32.dp.toPx(), cy + 36.dp.toPx())
            cubicTo(
                cx - 68.dp.toPx(), cy + 16.dp.toPx(),
                cx - 68.dp.toPx(), cy - 26.dp.toPx(),
                cx - 40.dp.toPx(), cy - 40.dp.toPx()
            )
        }
        drawPath(leftArc, brush = laurelBrush, style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round))

        val rightArc = Path().apply {
            moveTo(cx + 32.dp.toPx(), cy + 36.dp.toPx())
            cubicTo(
                cx + 68.dp.toPx(), cy + 16.dp.toPx(),
                cx + 68.dp.toPx(), cy - 26.dp.toPx(),
                cx + 40.dp.toPx(), cy - 40.dp.toPx()
            )
        }
        drawPath(rightArc, brush = laurelBrush, style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round))

        // Festive confetti dots around trophy
        val dots = listOf(
            Triple(-72f, -34f, SkyCyan),
            Triple(74f, -28f, ErrorCoral),
            Triple(-82f, 8f, NeonEmerald),
            Triple(82f, 12f, NeonViolet),
            Triple(-52f, -52f, RewardAmber),
            Triple(54f, -50f, SkyCyan)
        )
        dots.forEach { (dx, dy, c) ->
            drawCircle(color = c, radius = 3.5.dp.toPx(), center = Offset(cx + dx.dp.toPx(), cy + dy.dp.toPx()))
        }
    }
}

@Composable
private fun ShieldBadgeCanvas(
    primary: Color,
    secondary: Color,
    unlocked: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val path = Path().apply {
            moveTo(w * 0.50f, h * 0.04f)
            lineTo(w * 0.90f, h * 0.22f)
            lineTo(w * 0.84f, h * 0.68f)
            lineTo(w * 0.50f, h * 0.96f)
            lineTo(w * 0.16f, h * 0.68f)
            lineTo(w * 0.10f, h * 0.22f)
            close()
        }
        drawPath(
            path = path,
            brush = Brush.linearGradient(
                if (unlocked) listOf(primary, secondary) else listOf(Color(0xFF1A223A), Color(0xFF10172C))
            )
        )
        drawPath(
            path = path,
            brush = Brush.linearGradient(
                if (unlocked) listOf(Color.White.copy(alpha = 0.7f), secondary)
                else listOf(Color.White.copy(alpha = 0.2f), Color.White.copy(alpha = 0.08f))
            ),
            style = Stroke(width = 2.dp.toPx())
        )
    }
}

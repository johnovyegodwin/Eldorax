package com.example.ui.components

import android.net.Uri
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.VideoCall
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.IndigoAccent
import com.example.ui.theme.LocalEldoraxColors
import com.example.ui.theme.LocalReduceMotion
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.SkyCyan

data class BottomNavItem(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

object EldoraxRoutes {
    const val ROUTE_ONBOARDING = "onboarding"
    const val ROUTE_AUTH = "auth"
    const val ROUTE_HOME = "home"
    const val ROUTE_LEARN = "learn"
    const val ROUTE_GAME = "game"
    const val ROUTE_PROFILE = "profile"
    const val ROUTE_LIVE_SESSION = "live_session"
    const val ROUTE_LIVE_SESSION_PATTERN = "live_session?scenario={scenario}&phrase={phrase}"
    const val ROUTE_HISTORY = "history"
    const val ROUTE_HISTORY_DETAIL = "history_detail/{sessionId}"
    const val ROUTE_SETTINGS = "settings"
    const val ROUTE_ACHIEVEMENTS = "achievements"
    const val ROUTE_NOTIFICATIONS = "notifications"

    fun historyDetail(sessionId: String): String = "history_detail/$sessionId"

    fun liveSession(scenarioId: String? = null, phrase: String? = null): String {
        val params = buildList {
            if (!scenarioId.isNullOrBlank()) add("scenario=${Uri.encode(scenarioId)}")
            if (!phrase.isNullOrBlank()) add("phrase=${Uri.encode(phrase)}")
        }
        return if (params.isEmpty()) ROUTE_LIVE_SESSION else "$ROUTE_LIVE_SESSION?${params.joinToString("&")}"
    }

    val bottomTabs = listOf(
        BottomNavItem(ROUTE_HOME, "Home", Icons.Filled.Home, Icons.Outlined.Home, "nav_home"),
        BottomNavItem(ROUTE_LEARN, "Learn", Icons.AutoMirrored.Filled.MenuBook, Icons.AutoMirrored.Outlined.MenuBook, "nav_learn"),
        BottomNavItem(ROUTE_GAME, "Game", Icons.Filled.SportsEsports, Icons.Outlined.SportsEsports, "nav_game"),
        BottomNavItem(ROUTE_PROFILE, "Profile", Icons.Filled.Person, Icons.Outlined.Person, "nav_profile")
    )
}

@Composable
fun EldoraxBottomBarWithBridgeFab(
    currentRoute: String?,
    onNavigateTab: (String) -> Unit,
    onLaunchLiveBridge: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalEldoraxColors.current
    val reduceMotion = LocalReduceMotion.current

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = if (colors.isDark) Color(0xFF070C1D).copy(alpha = 0.96f) else colors.cardSurface.copy(alpha = 0.98f),
        border = androidx.compose.foundation.BorderStroke(1.dp, colors.cardBorder),
        shadowElevation = 14.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .height(66.dp)
                .padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            EldoraxRoutes.bottomTabs.forEach { item ->
                val selected = currentRoute == item.route
                val tint by animateColorAsState(
                    targetValue = if (selected) colors.skyCyan else colors.textSecondary,
                    label = "nav_tint"
                )
                val scale by animateFloatAsState(
                    targetValue = if (selected && !reduceMotion) 1.06f else 1f,
                    animationSpec = spring(stiffness = Spring.StiffnessMedium),
                    label = "nav_scale"
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 52.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = ripple(color = colors.skyCyan),
                            onClick = { onNavigateTab(item.route) }
                        )
                        .scale(scale)
                        .padding(vertical = 6.dp)
                        .testTag(item.testTag),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (selected) {
                            Box(
                                modifier = Modifier
                                    .width(42.dp)
                                    .height(26.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(colors.skyCyan.copy(alpha = 0.16f))
                            )
                        }
                        Icon(
                            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                            contentDescription = item.label,
                            tint = tint,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = item.label,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = 11.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = tint
                        ),
                        maxLines = 1
                    )
                }
            }
        }
    }
}

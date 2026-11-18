package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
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
import com.example.ui.theme.*

data class DrawerMenuEntry(
    val id: String,
    val label: String,
    val icon: ImageVector,
    val iconTint: Color,
    val routeMatch: String? = null
)

@Composable
fun EldoraxDrawerOverlay(
    visible: Boolean,
    displayName: String,
    email: String,
    currentRoute: String?,
    onDismiss: () -> Unit,
    onOpenProfile: () -> Unit,
    onNavigateRoute: (String) -> Unit,
    onOpenHelpSos: () -> Unit,
    onSignOut: () -> Unit
) {
    val colors = LocalEldoraxColors.current
    val reduceMotion = LocalReduceMotion.current
    var showAboutDialog by remember { mutableStateOf(false) }

    BackHandler(enabled = visible) {
        onDismiss()
    }

    val menuItems = remember {
        listOf(
            DrawerMenuEntry("home", "Home", Icons.Default.Home, SkyCyan, EldoraxRoutes.ROUTE_HOME),
            DrawerMenuEntry("learn", "Learning Hub", Icons.Default.School, SkyCyan, EldoraxRoutes.ROUTE_LEARN),
            DrawerMenuEntry("game", "Sign Games", Icons.Default.SportsEsports, IndigoAccent, EldoraxRoutes.ROUTE_GAME),
            DrawerMenuEntry("history", "My Progress", Icons.Default.TrendingUp, NeonViolet, EldoraxRoutes.ROUTE_HISTORY),
            DrawerMenuEntry("achievements", "Achievements", Icons.Default.EmojiEvents, RewardAmber, EldoraxRoutes.ROUTE_ACHIEVEMENTS),
            DrawerMenuEntry("settings", "Settings", Icons.Default.Settings, NeonViolet, EldoraxRoutes.ROUTE_SETTINGS),
            DrawerMenuEntry("help", "Help & Support", Icons.AutoMirrored.Filled.HelpOutline, SkyCyan, null),
            DrawerMenuEntry("about", "About Eldorax Plus", Icons.Default.Info, NeonViolet, null)
        )
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(tween(if (reduceMotion) 0 else 220)),
            exit = fadeOut(tween(if (reduceMotion) 0 else 180))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.62f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismiss
                    )
            )
        }

        AnimatedVisibility(
            visible = visible,
            enter = slideInHorizontally(tween(if (reduceMotion) 0 else 260)) { -it } + fadeIn(),
            exit = slideOutHorizontally(tween(if (reduceMotion) 0 else 220)) { -it } + fadeOut()
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxHeight()
                    .widthIn(min = 270.dp, max = 315.dp),
                color = if (colors.isDark) Color(0xFF070C1D) else colors.cardSurface,
                border = BorderStroke(1.dp, colors.cardBorder),
                shadowElevation = 24.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            IconButton(
                                onClick = onDismiss,
                                modifier = Modifier
                                    .size(44.dp)
                                    .testTag("drawer_close_button")
                            ) {
                                Icon(Icons.Default.Close, contentDescription = "Close menu", tint = colors.textPrimary)
                            }
                        }

                        // Profile Row
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable {
                                    onDismiss()
                                    onOpenProfile()
                                }
                                .padding(vertical = 8.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                PersonaAvatarBadge(
                                    name = displayName,
                                    accentColor = ElectricBlue,
                                    size = 52.dp
                                )
                                Column {
                                    Text(
                                        text = displayName,
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontFamily = OutfitFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            color = colors.textPrimary
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = email.ifBlank { "Eldorax Plus Member" },
                                        style = MaterialTheme.typography.bodySmall.copy(color = colors.textSecondary),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = "Open Profile",
                                tint = colors.textSecondary
                            )
                        }

                        HorizontalDivider(color = colors.cardBorder, modifier = Modifier.padding(vertical = 6.dp))

                        menuItems.forEach { item ->
                            val isActive = item.routeMatch != null && currentRoute == item.routeMatch
                            val bgModifier = if (isActive) {
                                Modifier.background(
                                    Brush.horizontalGradient(
                                        listOf(
                                            ElectricBlue.copy(alpha = 0.90f),
                                            IndigoAccent.copy(alpha = 0.25f)
                                        )
                                    )
                                )
                            } else {
                                Modifier
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 50.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .then(bgModifier)
                                    .clickable {
                                        when (item.id) {
                                            "help" -> {
                                                onDismiss()
                                                onOpenHelpSos()
                                            }
                                            "about" -> showAboutDialog = true
                                            else -> {
                                                onDismiss()
                                                item.routeMatch?.let(onNavigateRoute)
                                            }
                                        }
                                    }
                                    .padding(horizontal = 14.dp, vertical = 10.dp)
                                    .testTag("drawer_item_${item.id}"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (isActive) Color.White.copy(alpha = 0.2f)
                                            else item.iconTint.copy(alpha = 0.14f)
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = item.icon,
                                        contentDescription = null,
                                        tint = if (isActive) Color.White else item.iconTint,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Text(
                                    text = item.label,
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        color = if (isActive) Color.White else colors.textPrimary,
                                        fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium
                                    )
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedButton(
                        onClick = {
                            onDismiss()
                            onSignOut()
                        },
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, colors.cardBorderStrong),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp)
                            .testTag("drawer_logout_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, tint = colors.textPrimary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Log Out",
                            style = MaterialTheme.typography.titleSmall.copy(color = colors.textPrimary)
                        )
                    }
                }
            }
        }
    }

    if (showAboutDialog) {
        AlertDialog(
            onDismissRequest = { showAboutDialog = false },
            containerColor = colors.cardSurface,
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    EldoraxLogoMark(size = 32.dp)
                    Text("Eldorax Plus", color = colors.textPrimary, fontFamily = OutfitFontFamily)
                }
            },
            text = {
                Text(
                    "Bridging communication between Deaf individuals and hearing service providers with real-time two-way sign translation, interactive learning, and gamified sign mastery.",
                    color = colors.textSecondary
                )
            },
            confirmButton = {
                TextButton(onClick = { showAboutDialog = false }) {
                    Text("Close", color = SkyCyan)
                }
            }
        )
    }
}

package com.example.ui.screens.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.EldoraxConstants
import com.example.ui.components.EldoraxTextField
import com.example.ui.components.FrostedGlassCard
import com.example.ui.components.MidnightAmbientBackground
import com.example.ui.components.PasswordTextField
import com.example.ui.components.PersonaAvatarBadge
import com.example.ui.screens.profile.ProfileViewModel
import com.example.ui.theme.*
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: ProfileViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = LocalEldoraxColors.current

    var showLanguageSheet by remember { mutableStateOf(false) }
    var showAccessibilitySheet by remember { mutableStateOf(false) }
    var showEditProfileDialog by remember { mutableStateOf(false) }
    var showPrivacySheet by remember { mutableStateOf(false) }

    MidnightAmbientBackground(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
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
                    text = "Settings",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = OutfitFontFamily,
                        color = colors.textPrimary
                    ),
                    modifier = Modifier.align(Alignment.Center)
                )
            }

            AnimatedVisibility(visible = !state.statusMessage.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = NeonEmerald.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, NeonEmerald.copy(alpha = 0.5f))
                ) {
                    Text(
                        text = state.statusMessage.orEmpty(),
                        color = NeonEmerald,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp)
                    )
                }
            }

            // General Section
            Text(
                text = "General",
                style = MaterialTheme.typography.titleSmall.copy(
                    color = colors.textSecondary,
                    fontWeight = FontWeight.SemiBold
                )
            )
            FrostedGlassCard(cornerRadius = 20.dp) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    SettingsNavRow(
                        icon = Icons.Default.Language,
                        title = "Language",
                        subtitle = state.dialect,
                        onClick = { showLanguageSheet = true },
                        testTag = "settings_language_row"
                    )
                    HorizontalDivider(color = colors.cardBorder, modifier = Modifier.padding(horizontal = 16.dp))
                    SettingsSwitchRow(
                        icon = Icons.Default.Notifications,
                        title = "Notifications",
                        checked = state.notificationsEnabled,
                        onCheckedChange = viewModel::setNotificationsEnabled,
                        testTag = "settings_notifications_switch"
                    )
                    HorizontalDivider(color = colors.cardBorder, modifier = Modifier.padding(horizontal = 16.dp))
                    SettingsSwitchRow(
                        icon = Icons.Default.DarkMode,
                        title = "Dark Mode",
                        checked = state.themeMode != ThemeMode.LIGHT,
                        onCheckedChange = { isDark ->
                            viewModel.setThemeMode(if (isDark) ThemeMode.DARK else ThemeMode.LIGHT)
                        },
                        testTag = "settings_dark_mode_switch"
                    )
                    HorizontalDivider(color = colors.cardBorder, modifier = Modifier.padding(horizontal = 16.dp))
                    SettingsNavRow(
                        icon = Icons.Default.AccessibilityNew,
                        title = "Accessibility",
                        subtitle = if (state.reduceMotion) "Reduce motion on" else "Motion & sound options",
                        onClick = { showAccessibilitySheet = true },
                        testTag = "settings_accessibility_row"
                    )
                }
            }

            // Account Section
            Text(
                text = "Account",
                style = MaterialTheme.typography.titleSmall.copy(
                    color = colors.textSecondary,
                    fontWeight = FontWeight.SemiBold
                )
            )
            FrostedGlassCard(cornerRadius = 20.dp) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    SettingsNavRow(
                        icon = Icons.Default.PersonOutline,
                        title = "Edit Profile",
                        subtitle = "${state.displayName} · ${EldoraxConstants.PERSONAS.find { it.uiId == state.personaUiId }?.displayName ?: "Amara"}",
                        onClick = { showEditProfileDialog = true },
                        testTag = "settings_edit_profile_row"
                    )
                    HorizontalDivider(color = colors.cardBorder, modifier = Modifier.padding(horizontal = 16.dp))
                    SettingsNavRow(
                        icon = Icons.Default.Lock,
                        title = "Privacy & Security",
                        subtitle = "Password, offline cache & account",
                        onClick = {
                            viewModel.refreshCacheSize()
                            showPrivacySheet = true
                        },
                        testTag = "settings_privacy_row"
                    )
                }
            }
        }
    }

    if (showLanguageSheet) {
        ModalBottomSheet(
            onDismissRequest = { showLanguageSheet = false },
            containerColor = colors.cardSurface,
            contentColor = colors.textPrimary
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp)
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Sign Dialect", style = MaterialTheme.typography.titleLarge.copy(color = colors.textPrimary))
                EldoraxConstants.SUPPORTED_DIALECTS.forEach { dialect ->
                    val selected = state.dialect == dialect
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (selected) colors.cardElevated else Color.Transparent)
                            .clickable {
                                viewModel.selectDialect(dialect)
                                showLanguageSheet = false
                            }
                            .padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(dialect, color = if (selected) SkyCyan else colors.textPrimary)
                        RadioButton(
                            selected = selected,
                            onClick = {
                                viewModel.selectDialect(dialect)
                                showLanguageSheet = false
                            },
                            colors = RadioButtonDefaults.colors(selectedColor = SkyCyan)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }

    if (showAccessibilitySheet) {
        ModalBottomSheet(
            onDismissRequest = { showAccessibilitySheet = false },
            containerColor = colors.cardSurface,
            contentColor = colors.textPrimary
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text("Accessibility & Audio", style = MaterialTheme.typography.titleLarge.copy(color = colors.textPrimary))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Reduce Motion", style = MaterialTheme.typography.titleSmall.copy(color = colors.textPrimary))
                        Text("Minimizes ambient glows, confetti & spring motion", style = MaterialTheme.typography.bodySmall.copy(color = colors.textSecondary))
                    }
                    Switch(
                        checked = state.reduceMotion,
                        onCheckedChange = viewModel::setReduceMotion,
                        colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = SkyCyan)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Quiz Sound Effects", style = MaterialTheme.typography.titleSmall.copy(color = colors.textPrimary))
                        Text("Audio chimes on quiz answers", style = MaterialTheme.typography.bodySmall.copy(color = colors.textSecondary))
                    }
                    Switch(
                        checked = state.quizSoundEnabled,
                        onCheckedChange = viewModel::setQuizSoundEnabled,
                        colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = SkyCyan)
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }

    if (showEditProfileDialog) {
        AlertDialog(
            onDismissRequest = { showEditProfileDialog = false },
            containerColor = colors.cardSurface,
            title = { Text("Edit Profile", color = colors.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    EldoraxTextField(
                        value = state.displayName,
                        onValueChange = viewModel::onDisplayNameChanged,
                        label = "Display Name",
                        leadingIcon = Icons.Default.Person
                    )
                    Text("Demonstrator Persona", style = MaterialTheme.typography.labelLarge.copy(color = colors.textSecondary))
                    EldoraxConstants.PERSONAS.forEach { p ->
                        val selected = state.personaUiId == p.uiId
                        Surface(
                            onClick = { viewModel.selectPersona(p.uiId) },
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) colors.cardElevated else colors.cardSurface,
                            border = BorderStroke(1.dp, if (selected) SkyCyan else colors.cardBorder)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                PersonaAvatarBadge(name = p.displayName, accentColor = Color(p.accentHex), size = 34.dp)
                                Text(p.displayName, color = colors.textPrimary, modifier = Modifier.weight(1f))
                                if (selected) Icon(Icons.Default.CheckCircle, contentDescription = null, tint = SkyCyan)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.saveDisplayName()
                    showEditProfileDialog = false
                }) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditProfileDialog = false }) {
                    Text("Cancel", color = colors.textSecondary)
                }
            }
        )
    }

    if (showPrivacySheet) {
        ModalBottomSheet(
            onDismissRequest = { showPrivacySheet = false },
            containerColor = colors.cardSurface,
            contentColor = colors.textPrimary
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Privacy & Security", style = MaterialTheme.typography.titleLarge.copy(color = colors.textPrimary))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("Offline Sign Cache", style = MaterialTheme.typography.titleSmall.copy(color = colors.textPrimary))
                        Text(formatSettingsBytes(state.cacheSizeBytes), style = MonoCounterStyle.copy(fontSize = 12.sp, color = SkyCyan))
                    }
                    OutlinedButton(onClick = viewModel::clearOfflineCache) {
                        Text("Clear Cache", color = colors.textPrimary)
                    }
                }
                OutlinedButton(
                    onClick = {
                        showPrivacySheet = false
                        viewModel.setChangePasswordOpen(true)
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.LockReset, contentDescription = null, tint = SkyCyan)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Change Password", color = colors.textPrimary)
                }
                TextButton(
                    onClick = {
                        showPrivacySheet = false
                        viewModel.setDeleteConfirmOpen(true)
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.DeleteForever, contentDescription = null, tint = colors.errorCoral)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Delete Account Permanently", color = colors.errorCoral)
                }
                Spacer(modifier = Modifier.height(10.dp))
            }
        }
    }

    if (state.isChangePasswordOpen) {
        var currentPwd by remember { mutableStateOf("") }
        var newPwd by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { viewModel.setChangePasswordOpen(false) },
            containerColor = colors.cardSurface,
            title = { Text("Change Password", color = colors.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    PasswordTextField(
                        value = currentPwd,
                        onValueChange = { currentPwd = it },
                        label = "Current Password",
                        errorMessage = state.passwordFieldErrors["currentPassword"]
                    )
                    PasswordTextField(
                        value = newPwd,
                        onValueChange = { newPwd = it },
                        label = "New Password",
                        errorMessage = state.passwordFieldErrors["newPassword"]
                    )
                    if (!state.passwordError.isNullOrBlank()) {
                        Text(state.passwordError.orEmpty(), color = colors.errorCoral, style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { viewModel.submitChangePassword(currentPwd, newPwd) },
                    enabled = !state.isChangingPassword
                ) { Text("Update") }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.setChangePasswordOpen(false) }) {
                    Text("Cancel", color = colors.textSecondary)
                }
            }
        )
    }

    if (state.isDeleteConfirmOpen) {
        AlertDialog(
            onDismissRequest = { viewModel.setDeleteConfirmOpen(false) },
            containerColor = colors.cardSurface,
            title = { Text("Delete Account?", color = colors.errorCoral) },
            text = {
                Text("This permanently deletes your Eldorax Plus account and local cached data.", color = colors.textSecondary)
            },
            confirmButton = {
                Button(
                    onClick = viewModel::confirmDeleteAccount,
                    colors = ButtonDefaults.buttonColors(containerColor = colors.errorCoral)
                ) { Text("Delete Forever", color = Color.White) }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.setDeleteConfirmOpen(false) }) {
                    Text("Cancel", color = colors.textSecondary)
                }
            }
        )
    }
}

@Composable
private fun SettingsNavRow(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    onClick: () -> Unit,
    testTag: String
) {
    val colors = LocalEldoraxColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 60.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.weight(1f)
        ) {
            Icon(icon, contentDescription = null, tint = colors.textSecondary, modifier = Modifier.size(22.dp))
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        color = colors.textPrimary,
                        fontWeight = FontWeight.Medium
                    )
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall.copy(color = colors.textSecondary)
                    )
                }
            }
        }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = colors.textSecondary)
    }
}

@Composable
private fun SettingsSwitchRow(
    icon: ImageVector,
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    val colors = LocalEldoraxColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 60.dp)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.weight(1f)
        ) {
            Icon(icon, contentDescription = null, tint = colors.textSecondary, modifier = Modifier.size(22.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(
                    color = colors.textPrimary,
                    fontWeight = FontWeight.Medium
                )
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = SkyCyan,
                uncheckedThumbColor = Color.White,
                uncheckedTrackColor = colors.cardElevated
            ),
            modifier = Modifier.testTag(testTag)
        )
    }
}

private fun formatSettingsBytes(bytes: Long): String {
    if (bytes < 1024L) return "$bytes B"
    val kb = bytes / 1024.0
    if (kb < 1024.0) return String.format(Locale.US, "%.1f KB", kb)
    return String.format(Locale.US, "%.2f MB", kb / 1024.0)
}

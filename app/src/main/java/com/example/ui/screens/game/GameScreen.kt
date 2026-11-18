package com.example.ui.screens.game

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.data.model.EldoraxConstants
import com.example.ui.components.ConfettiOverlay
import com.example.ui.components.FrostedGlassCard
import com.example.ui.components.GradientPillButton
import com.example.ui.components.MidnightAmbientBackground
import com.example.ui.theme.*
import java.io.File

@Composable
fun GameScreen(
    viewModel: GameViewModel,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    if (state.stage != QuizStage.LOBBY) {
        BackHandler { viewModel.exitToLobby() }
    }

    Box(modifier = modifier.fillMaxSize()) {
        AnimatedContent(targetState = state.stage, label = "quiz_stage") { stage ->
            when (stage) {
                QuizStage.LOBBY -> QuizLobbyView(
                    state = state,
                    onSelectDifficulty = viewModel::selectDifficulty,
                    onToggleSound = viewModel::toggleSound,
                    onOpenLeaderboard = { viewModel.setLeaderboardOpen(true) },
                    onDismissLeaderboard = { viewModel.setLeaderboardOpen(false) },
                    onStartQuiz = viewModel::startQuiz
                )
                QuizStage.ACTIVE -> ActiveQuizView(
                    state = state,
                    onExit = viewModel::exitToLobby,
                    onImageLoaded = viewModel::onRoundImageLoaded,
                    onImageFailed = viewModel::onRoundImageFailed,
                    onSelectOption = viewModel::selectOption
                )
                QuizStage.SUMMARY -> QuizSummaryView(
                    state = state,
                    onPlayAgain = viewModel::startQuiz,
                    onBackToLobby = viewModel::exitToLobby
                )
            }
        }

        ConfettiOverlay(triggerKey = state.confettiTrigger)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun QuizLobbyView(
    state: GameUiState,
    onSelectDifficulty: (QuizDifficulty) -> Unit,
    onToggleSound: () -> Unit,
    onOpenLeaderboard: () -> Unit,
    onDismissLeaderboard: () -> Unit,
    onStartQuiz: () -> Unit
) {
    val colors = LocalEldoraxColors.current

    MidnightAmbientBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(top = 16.dp, bottom = 128.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Sign Quiz Game",
                        style = MaterialTheme.typography.headlineLarge.copy(color = colors.textPrimary)
                    )
                    Text(
                        text = "Watch the demonstrator. Guess the word.",
                        style = MaterialTheme.typography.bodySmall.copy(color = colors.textSecondary)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    IconButton(
                        onClick = onOpenLeaderboard,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(colors.cardSurface)
                            .border(1.dp, RewardAmber.copy(alpha = 0.5f), CircleShape)
                            .testTag("game_leaderboard_button")
                    ) {
                        Icon(Icons.Default.Leaderboard, contentDescription = "Weekly Leaderboard", tint = RewardAmber)
                    }
                    IconButton(
                        onClick = onToggleSound,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(colors.cardSurface)
                            .border(1.dp, colors.cardBorder, CircleShape)
                            .testTag("game_sound_toggle")
                    ) {
                        Icon(
                            imageVector = if (state.soundEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                            contentDescription = stringResource(R.string.cd_sound_toggle),
                            tint = if (state.soundEnabled) colors.skyCyan else colors.textMuted
                        )
                    }
                }
            }

            FrostedGlassCard(
                cornerRadius = 24.dp,
                borderColor = IndigoAccent.copy(alpha = 0.45f)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(Brush.linearGradient(listOf(SkyCyan, ElectricBlue, NeonViolet))),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.SportsEsports,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(38.dp)
                        )
                    }
                    Text(
                        text = "5-Round Timed Challenge",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = OutfitFontFamily,
                            color = colors.textPrimary
                        )
                    )
                    Text(
                        text = "Dialect: ${state.dialect} (${EldoraxConstants.dialectShortCode(state.dialect)})",
                        style = MaterialTheme.typography.labelMedium.copy(color = colors.skyCyan)
                    )
                }
            }

            // Weekly Leaderboard Preview Card
            if (state.leaderboard.isNotEmpty()) {
                FrostedGlassCard(
                    onClick = onOpenLeaderboard,
                    cornerRadius = 18.dp,
                    borderColor = RewardAmber.copy(alpha = 0.35f)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = RewardAmber)
                            Column {
                                Text(
                                    text = "Weekly Leaderboard",
                                    style = MaterialTheme.typography.titleSmall.copy(color = colors.textPrimary, fontWeight = FontWeight.Bold)
                                )
                                val top = state.leaderboard.first()
                                Text(
                                    text = "#1 ${top.displayName} · ${top.xp} XP",
                                    style = MaterialTheme.typography.bodySmall.copy(color = colors.textSecondary)
                                )
                            }
                        }
                        Text("View", style = MaterialTheme.typography.labelLarge.copy(color = colors.skyCyan))
                    }
                }
            }

            Text(
                text = "Select Difficulty",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = OutfitFontFamily,
                    color = colors.textPrimary
                )
            )

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                QuizDifficulty.entries.forEach { diff ->
                    val selected = state.difficulty == diff
                    FrostedGlassCard(
                        onClick = { onSelectDifficulty(diff) },
                        cornerRadius = 18.dp,
                        borderColor = if (selected) SkyCyan else colors.cardBorder,
                        backgroundColor = if (selected) colors.cardElevated else colors.cardSurface,
                        modifier = Modifier.testTag("diff_${diff.name.lowercase()}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(
                                    text = diff.label,
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        color = if (selected) colors.skyCyan else colors.textPrimary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                )
                                Text(
                                    text = diff.description,
                                    style = MaterialTheme.typography.bodySmall.copy(color = colors.textSecondary)
                                )
                            }
                            RadioButton(
                                selected = selected,
                                onClick = { onSelectDifficulty(diff) },
                                colors = RadioButtonDefaults.colors(selectedColor = SkyCyan)
                            )
                        }
                    }
                }
            }

            if (!state.errorMessage.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = colors.errorCoral.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, colors.errorCoral.copy(alpha = 0.5f))
                ) {
                    Text(
                        text = state.errorMessage,
                        style = MaterialTheme.typography.bodySmall.copy(color = colors.errorCoral),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp)
                    )
                }
            }

            GradientPillButton(
                text = "Start Quiz",
                icon = Icons.Default.PlayArrow,
                isLoading = state.isLoadingRounds,
                onClick = onStartQuiz,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("game_start_button")
            )
        }
    }

    if (state.isLeaderboardOpen) {
        ModalBottomSheet(
            onDismissRequest = onDismissLeaderboard,
            containerColor = colors.cardSurface,
            contentColor = colors.textPrimary
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp)
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Weekly Sign Masters",
                    style = MaterialTheme.typography.titleLarge.copy(color = colors.textPrimary)
                )
                state.leaderboard.forEach { entry ->
                    FrostedGlassCard(
                        cornerRadius = 16.dp,
                        borderColor = if (entry.isCurrentUser) SkyCyan else colors.cardBorder,
                        backgroundColor = if (entry.isCurrentUser) colors.cardElevated else colors.cardSurface
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = "#${entry.rank}",
                                    style = MonoCounterStyle.copy(
                                        fontSize = 15.sp,
                                        color = if (entry.rank == 1) RewardAmber else colors.skyCyan
                                    )
                                )
                                Column {
                                    Text(
                                        text = if (entry.isCurrentUser) "${entry.displayName} (You)" else entry.displayName,
                                        style = MaterialTheme.typography.titleSmall.copy(color = colors.textPrimary)
                                    )
                                    Text(
                                        text = "${entry.streak}d streak",
                                        style = MaterialTheme.typography.bodySmall.copy(color = colors.textSecondary)
                                    )
                                }
                            }
                            Text(
                                text = "${entry.xp} XP",
                                style = MonoCounterStyle.copy(fontSize = 14.sp, color = NeonEmerald)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun ActiveQuizView(
    state: GameUiState,
    onExit: () -> Unit,
    onImageLoaded: (Int) -> Unit,
    onImageFailed: (Int) -> Unit,
    onSelectOption: (String) -> Unit
) {
    val colors = LocalEldoraxColors.current
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val round = state.rounds.getOrNull(state.currentRoundIndex) ?: return
    val totalSecs = state.difficulty.secondsPerRound.coerceAtLeast(1)
    val timerFraction = if (state.isWaitingForImageRender) 1f else {
        state.secondsRemaining.toFloat() / totalSecs.toFloat()
    }

    MidnightAmbientBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Screen 4 Top Bar: Back | "Sign Game" | Trophy Leaderboard
            Box(modifier = Modifier.fillMaxWidth()) {
                IconButton(
                    onClick = onExit,
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .size(48.dp)
                        .testTag("quiz_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back),
                        tint = colors.textPrimary
                    )
                }
                Text(
                    text = "Sign Game",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = OutfitFontFamily,
                        color = colors.textPrimary
                    ),
                    modifier = Modifier.align(Alignment.Center)
                )
                Icon(
                    imageVector = Icons.Default.EmojiEvents,
                    contentDescription = null,
                    tint = RewardAmber,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 10.dp)
                        .size(26.dp)
                )
            }

            // Second Row: Flame 5 Streak on left | 30s Gradient Ring on right
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.LocalFireDepartment,
                        contentDescription = null,
                        tint = RewardAmber,
                        modifier = Modifier.size(24.dp)
                    )
                    Text(
                        text = "${state.currentStreak} Streak",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = OutfitFontFamily,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary
                        )
                    )
                    Text(
                        text = "· ${state.currentRoundIndex + 1}/${state.rounds.size}",
                        style = MonoCounterStyle.copy(fontSize = 13.sp, color = colors.textSecondary)
                    )
                }

                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .testTag("quiz_timer_ring"),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val strokeW = 4.5.dp.toPx()
                        drawArc(
                            color = colors.cardElevated,
                            startAngle = 0f,
                            sweepAngle = 360f,
                            useCenter = false,
                            style = Stroke(width = strokeW)
                        )
                        drawArc(
                            brush = Brush.sweepGradient(listOf(SkyCyan, ElectricBlue, NeonViolet, SkyCyan)),
                            startAngle = -90f,
                            sweepAngle = 360f * timerFraction,
                            useCenter = false,
                            style = Stroke(width = strokeW, cap = StrokeCap.Round)
                        )
                    }
                    Text(
                        text = if (state.isWaitingForImageRender) "…" else "${state.secondsRemaining}s",
                        style = MonoCounterStyle.copy(
                            fontSize = 14.sp,
                            color = if (!state.isWaitingForImageRender && state.secondsRemaining <= 5) ErrorCoral else colors.textPrimary
                        )
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(22.dp))
                    .background(colors.stageBackdrop)
                    .border(1.dp, colors.cardBorderStrong, RoundedCornerShape(22.dp)),
                contentAlignment = Alignment.Center
            ) {
                val uri = round.localOrResolvedUri
                if (!uri.isNullOrBlank() && !state.imageFailedFallbackToHint) {
                    val modelData: Any = if (uri.startsWith("/")) File(uri) else uri
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(modelData)
                            .crossfade(true)
                            .build(),
                        contentDescription = "Sign demonstration quiz prompt",
                        contentScale = ContentScale.Crop,
                        onSuccess = { onImageLoaded(state.currentRoundIndex) },
                        onError = { onImageFailed(state.currentRoundIndex) },
                        modifier = Modifier.fillMaxSize()
                    )
                }

                if (state.isWaitingForImageRender) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MidnightObsidian.copy(alpha = 0.45f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CircularProgressIndicator(color = SkyCyan)
                            Text(
                                text = "Loading sign demonstration...",
                                style = MaterialTheme.typography.labelMedium.copy(color = Color.White)
                            )
                        }
                    }
                } else if (state.imageFailedFallbackToHint) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Movement Clue",
                            style = MaterialTheme.typography.labelLarge.copy(color = ElectricBlue)
                        )
                        Text(
                            text = round.hint ?: "Identify this ${EldoraxConstants.dialectShortCode(state.dialect)} sign from the options below.",
                            style = MaterialTheme.typography.titleMedium.copy(color = Color(0xFF0F172A)),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            Text(
                text = "Watch the sign. Guess the word.",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = OutfitFontFamily,
                    color = colors.textPrimary
                ),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                round.options.forEach { option ->
                    val isCorrectOption = option.equals(round.correctAnswer, ignoreCase = true)
                    val isSelected = option == state.selectedOption
                    val bgColor by animateColorAsState(
                        targetValue = when {
                            state.isAnswerRevealed && isCorrectOption -> NeonEmerald
                            state.isAnswerRevealed && isSelected && !isCorrectOption -> ErrorCoral
                            else -> colors.cardSurface
                        },
                        label = "option_bg"
                    )
                    val borderColor by animateColorAsState(
                        targetValue = when {
                            state.isAnswerRevealed && isCorrectOption -> Color.White.copy(alpha = 0.7f)
                            state.isAnswerRevealed && isSelected && !isCorrectOption -> ErrorCoral
                            else -> colors.cardBorderStrong
                        },
                        label = "option_border"
                    )

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .then(
                                if (state.isAnswerRevealed && isCorrectOption) {
                                    Modifier.shadow(14.dp, RoundedCornerShape(16.dp), ambientColor = NeonEmerald, spotColor = NeonEmerald)
                                } else Modifier
                            )
                            .clip(RoundedCornerShape(16.dp))
                            .clickable(
                                enabled = !state.isAnswerRevealed && !state.isWaitingForImageRender
                            ) {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onSelectOption(option)
                            }
                            .testTag("quiz_option_$option"),
                        shape = RoundedCornerShape(16.dp),
                        color = bgColor,
                        border = BorderStroke(1.dp, borderColor)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Spacer(modifier = Modifier.size(24.dp))
                            Text(
                                text = option,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    color = if (state.isAnswerRevealed && (isCorrectOption || isSelected)) Color.White else colors.textPrimary,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                textAlign = TextAlign.Center,
                                modifier = Modifier.weight(1f)
                            )
                            Box(
                                modifier = Modifier.size(24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                if (state.isAnswerRevealed && isCorrectOption) {
                                    Box(
                                        modifier = Modifier
                                            .size(22.dp)
                                            .clip(CircleShape)
                                            .background(Color.White),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = "Correct answer",
                                            tint = NeonEmerald,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                } else if (state.isAnswerRevealed && isSelected) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Incorrect answer",
                                        tint = Color.White,
                                        modifier = Modifier.size(20.dp)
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

@Composable
private fun QuizSummaryView(
    state: GameUiState,
    onPlayAgain: () -> Unit,
    onBackToLobby: () -> Unit
) {
    val colors = LocalEldoraxColors.current
    val total = state.rounds.size.coerceAtLeast(1)
    val pct = (state.scoreCount * 100) / total
    val passed = pct >= 60

    MidnightAmbientBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(92.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            if (passed) listOf(NeonEmerald, SkyCyan) else listOf(IndigoAccent, NeonViolet)
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.EmojiEvents,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(48.dp)
                )
            }
            Spacer(modifier = Modifier.height(18.dp))
            Text(
                text = if (passed) "Great Signing!" else "Keep Practicing!",
                style = MaterialTheme.typography.displayMedium.copy(color = colors.textPrimary)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "You scored ${state.scoreCount} out of $total ($pct%) · +${state.xpEarned} XP",
                style = MaterialTheme.typography.titleMedium.copy(color = colors.skyCyan)
            )

            Spacer(modifier = Modifier.height(24.dp))

            FrostedGlassCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 20.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    SummaryStat("Score", "${state.scoreCount}/$total", NeonEmerald)
                    SummaryStat("Accuracy", "$pct%", SkyCyan)
                    SummaryStat("Best Streak", "${state.bestStreak}", RewardAmber)
                }
            }

            Spacer(modifier = Modifier.height(26.dp))

            GradientPillButton(
                text = "Play Again",
                icon = Icons.Default.Replay,
                isLoading = state.isLoadingRounds,
                onClick = onPlayAgain,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("quiz_play_again")
            )
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedButton(
                onClick = onBackToLobby,
                shape = RoundedCornerShape(999.dp),
                border = BorderStroke(1.dp, colors.cardBorderStrong),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp)
            ) {
                Text("Back to Lobby", color = colors.textPrimary)
            }
        }
    }
}

@Composable
private fun SummaryStat(label: String, value: String, accent: Color) {
    val colors = LocalEldoraxColors.current
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MonoCounterStyle.copy(fontSize = 24.sp, color = accent)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall.copy(color = colors.textSecondary)
        )
    }
}

package com.example.ui.screens.live

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.data.model.EldoraxConstants
import com.example.media.FrontCameraPreview
import com.example.ui.components.EldoraxLogoMark
import com.example.ui.components.FrostedGlassCard
import com.example.ui.components.MidnightAmbientBackground
import com.example.ui.components.PersonaAvatarBadge
import com.example.ui.components.PulsingAuraRing
import com.example.ui.components.WaveformVisualizer
import com.example.ui.screens.emergency.EmergencySosDialog
import com.example.ui.theme.*
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LiveSessionScreen(
    viewModel: LiveSessionViewModel,
    initialScenarioId: String? = null,
    initialPhrase: String? = null,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = LocalEldoraxColors.current
    val context = LocalContext.current

    LaunchedEffect(initialScenarioId, initialPhrase) {
        if (initialScenarioId != null || initialPhrase != null) {
            viewModel.applyInitialArgs(initialScenarioId, initialPhrase)
        }
    }

    var hasAudioPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var permissionDeniedHint by remember { mutableStateOf<String?>(null) }

    val audioLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasAudioPermission = granted
        if (granted) {
            permissionDeniedHint = null
            viewModel.toggleAudioRecording()
        } else {
            permissionDeniedHint = context.getString(R.string.error_mic_permission)
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
        if (!granted) {
            permissionDeniedHint = context.getString(R.string.error_camera_permission)
        } else {
            permissionDeniedHint = null
        }
    }

    LaunchedEffect(state.direction) {
        if (state.direction == BridgeDirection.SIGNS_TO_SPEECH && !hasCameraPermission) {
            cameraLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    val activeScenario = state.scenarios.find { it.id == state.selectedScenarioId }
        ?: state.scenarios.firstOrNull()
    val isCurrentBookmarked = state.activeSentence.trim().lowercase() in state.savedPhraseTexts

    MidnightAmbientBackground(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("live_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                            tint = colors.textPrimary
                        )
                    }
                    EldoraxLogoMark(size = 32.dp)
                    Column {
                        Text(
                            text = "Eldorax Plus",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = OutfitFontFamily,
                                color = colors.textPrimary
                            )
                        )
                        Text(
                            text = "${state.direction.label} · ${EldoraxConstants.dialectShortCode(state.dialect)}",
                            style = MaterialTheme.typography.labelSmall.copy(color = colors.skyCyan),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    IconButton(
                        onClick = { viewModel.setEmergencySosOpen(true) },
                        modifier = Modifier.size(44.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = "Emergency SOS",
                            tint = ErrorCoral
                        )
                    }
                    BadgedBox(
                        badge = {
                            if (state.turns.isNotEmpty()) {
                                Badge(containerColor = ElectricBlue) {
                                    Text(state.turns.size.toString(), color = Color.White, fontSize = 10.sp)
                                }
                            }
                        }
                    ) {
                        IconButton(
                            onClick = { viewModel.toggleTurnLog(true) },
                            modifier = Modifier
                                .size(44.dp)
                                .testTag("live_turn_log_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Forum,
                                contentDescription = "Open live session turn log",
                                tint = colors.textPrimary
                            )
                        }
                    }
                    IconButton(
                        onClick = viewModel::toggleStageExpanded,
                        modifier = Modifier
                            .size(44.dp)
                            .testTag("live_expand_stage")
                    ) {
                        Icon(
                            imageVector = if (state.isStageExpanded) Icons.Default.FullscreenExit else Icons.Default.Fullscreen,
                            contentDescription = stringResource(R.string.cd_expand_stage),
                            tint = colors.textPrimary
                        )
                    }
                }
            }

            // Context Scenario Switcher Chips (when not expanded)
            AnimatedVisibility(visible = !state.isStageExpanded) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    state.scenarios.forEach { scenario ->
                        val selected = scenario.id == state.selectedScenarioId
                        val isSos = scenario.id.equals("emergency", true)
                        Surface(
                            onClick = { viewModel.selectScenario(scenario.id) },
                            shape = RoundedCornerShape(999.dp),
                            color = when {
                                selected && isSos -> ErrorCoral
                                selected -> ElectricBlue
                                else -> colors.cardSurface
                            },
                            border = BorderStroke(
                                1.dp,
                                when {
                                    selected -> Color.White.copy(alpha = 0.4f)
                                    isSos -> ErrorCoral.copy(alpha = 0.5f)
                                    else -> colors.cardBorder
                                }
                            ),
                            modifier = Modifier.heightIn(min = 34.dp)
                        ) {
                            Text(
                                text = scenario.name,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    color = if (selected) Color.White else colors.textSecondary,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                ),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            )
                        }
                    }
                }
            }

            // Status / Error Banner
            AnimatedVisibility(visible = !state.statusBanner.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = NeonEmerald.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, NeonEmerald.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = state.statusBanner.orEmpty(),
                            style = MaterialTheme.typography.bodySmall.copy(color = colors.textPrimary),
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = viewModel::clearStatusBanner) {
                            Text("OK", color = NeonEmerald)
                        }
                    }
                }
            }

            AnimatedVisibility(visible = !state.errorMessage.isNullOrBlank() || !permissionDeniedHint.isNullOrBlank()) {
                val msg = permissionDeniedHint ?: state.errorMessage.orEmpty()
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = colors.errorCoral.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, colors.errorCoral.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.bodySmall.copy(color = colors.textPrimary),
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = {
                            permissionDeniedHint = null
                            viewModel.dismissError()
                        }) {
                            Text("Dismiss", color = colors.skyCyan)
                        }
                    }
                }
            }

            // Waveform & Active Sentence Card with Bookmark + Speak Aloud
            AnimatedVisibility(visible = !state.isStageExpanded) {
                FrostedGlassCard(cornerRadius = 18.dp) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        WaveformVisualizer(
                            isActive = state.isRecordingAudio || state.isStagePlaying || state.isTranslating,
                            amplitude = if (state.isRecordingAudio) state.micAmplitude else 0.72f,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = state.activeSentence,
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        color = colors.textPrimary,
                                        fontWeight = FontWeight.Medium
                                    ),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (state.lastConfidence != null && state.direction == BridgeDirection.SIGNS_TO_SPEECH) {
                                    Text(
                                        text = "Confidence: ${(state.lastConfidence!! * 100).toInt().coerceIn(0, 100)}%",
                                        style = MonoCounterStyle.copy(fontSize = 11.sp, color = NeonEmerald)
                                    )
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                IconButton(
                                    onClick = viewModel::toggleBookmarkActiveSentence,
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(colors.cardElevated)
                                ) {
                                    Icon(
                                        imageVector = if (isCurrentBookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                                        contentDescription = "Bookmark phrase",
                                        tint = if (isCurrentBookmarked) RewardAmber else colors.textSecondary
                                    )
                                }
                                IconButton(
                                    onClick = { viewModel.speakTextAloud(state.activeSentence) },
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(colors.cardElevated)
                                        .testTag("live_speak_aloud")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                        contentDescription = stringResource(R.string.cd_speak_aloud),
                                        tint = colors.skyCyan
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Main Stage
            val activeStep = state.glossSteps.getOrNull(state.currentStepIndex)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(22.dp))
                    .background(
                        if (state.direction == BridgeDirection.SPEECH_TO_SIGNS) colors.stageBackdrop
                        else colors.cardSurface
                    )
                    .border(1.dp, colors.cardBorderStrong, RoundedCornerShape(22.dp))
            ) {
                if (state.direction == BridgeDirection.SPEECH_TO_SIGNS) {
                    SpeechToSignsStage(
                        state = state,
                        activeStep = activeStep,
                        onTogglePlay = viewModel::togglePlayPause,
                        onToggleExpand = viewModel::toggleStageExpanded
                    )
                } else {
                    SignsToSpeechStage(
                        hasCameraPermission = hasCameraPermission,
                        state = state,
                        controller = viewModel.frameBurstController,
                        onRequestCamera = { cameraLauncher.launch(Manifest.permission.CAMERA) }
                    )
                }
            }

            // Speed Slider & Step Scrubber
            AnimatedVisibility(
                visible = !state.isStageExpanded && state.direction == BridgeDirection.SPEECH_TO_SIGNS
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (state.glossSteps.isNotEmpty()) {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            itemsIndexed(state.glossSteps) { index, step ->
                                val selected = index == state.currentStepIndex
                                Surface(
                                    onClick = { viewModel.selectGlossStep(index) },
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (selected) ElectricBlue else colors.cardSurface,
                                    border = BorderStroke(
                                        1.dp,
                                        if (selected) SkyCyan else colors.cardBorder
                                    ),
                                    modifier = Modifier.heightIn(min = 34.dp)
                                ) {
                                    Text(
                                        text = step.token,
                                        style = MonoGlossStyle.copy(
                                            fontSize = 12.sp,
                                            color = if (selected) Color.White else colors.textSecondary
                                        ),
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        IconButton(
                            onClick = viewModel::stepSpeedDown,
                            modifier = Modifier
                                .size(46.dp)
                                .clip(CircleShape)
                                .background(colors.cardSurface)
                                .border(1.dp, colors.cardBorder, CircleShape)
                        ) {
                            Icon(Icons.Default.Remove, contentDescription = "Decrease speed", tint = colors.textPrimary)
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = when (state.playbackSpeed) {
                                    0.5f -> "0.5x"
                                    1.5f -> "1.5x"
                                    else -> "1x"
                                },
                                style = MonoCounterStyle.copy(fontSize = 12.sp, color = colors.textPrimary)
                            )
                            Slider(
                                value = state.playbackSpeed,
                                onValueChange = viewModel::setPlaybackSpeed,
                                valueRange = 0.5f..1.5f,
                                steps = 1,
                                colors = SliderDefaults.colors(
                                    thumbColor = SkyCyan,
                                    activeTrackColor = ElectricBlue,
                                    inactiveTrackColor = colors.cardElevated
                                ),
                                modifier = Modifier.height(24.dp)
                            )
                        }

                        IconButton(
                            onClick = viewModel::stepSpeedUp,
                            modifier = Modifier
                                .size(46.dp)
                                .clip(CircleShape)
                                .background(colors.cardSurface)
                                .border(1.dp, colors.cardBorder, CircleShape)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = "Increase speed", tint = colors.textPrimary)
                        }
                    }
                }
            }

            // Scenario-Aware Quick Phrase Chips
            AnimatedVisibility(visible = !state.isStageExpanded) {
                val phrases = activeScenario?.phrases?.map { it.text }.orEmpty()
                    .ifEmpty { listOf("Please", "Thank you", "Hello", "Goodbye") }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    phrases.forEach { phrase ->
                        Surface(
                            onClick = { viewModel.translateTextInput(phrase) },
                            shape = RoundedCornerShape(999.dp),
                            color = colors.cardSurface,
                            border = BorderStroke(1.dp, colors.cardBorder),
                            modifier = Modifier
                                .heightIn(min = 40.dp)
                                .testTag("quick_phrase_${phrase.lowercase().replace(" ", "_")}")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = phrase,
                                    style = MaterialTheme.typography.labelLarge.copy(color = colors.textPrimary),
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            // Bottom Control Dock: Keyboard | Pulsing Mic/Camera CTA | Swap Direction
            val swapRotation by animateFloatAsState(
                targetValue = if (state.direction == BridgeDirection.SPEECH_TO_SIGNS) 0f else 180f,
                label = "swap_rot"
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { viewModel.setKeyboardDrawerOpen(true) },
                    modifier = Modifier
                        .size(54.dp)
                        .clip(CircleShape)
                        .background(colors.cardSurface)
                        .border(1.dp, colors.cardBorderStrong, CircleShape)
                        .testTag("live_keyboard_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Keyboard,
                        contentDescription = "Type message to sign",
                        tint = colors.textPrimary
                    )
                }

                val isSignMode = state.direction == BridgeDirection.SIGNS_TO_SPEECH
                val isBusy = state.isRecordingAudio || state.isCapturingFrames
                val ctaDesc = if (isSignMode) "Capture 5 sign frames" else "Record speech to translate"
                Box(contentAlignment = Alignment.Center) {
                    PulsingAuraRing(
                        isActive = isBusy || state.isTranslating,
                        color = if (isBusy) ErrorCoral else SkyCyan,
                        size = 92.dp
                    )
                    Box(
                        modifier = Modifier
                            .size(70.dp)
                            .shadow(
                                elevation = 18.dp,
                                shape = CircleShape,
                                ambientColor = if (isBusy) ErrorCoral else ElectricBlue,
                                spotColor = if (isBusy) ErrorCoral else NeonViolet
                            )
                            .clip(CircleShape)
                            .background(
                                if (isBusy) Brush.linearGradient(listOf(ErrorCoral, NeonViolet))
                                else Brush.linearGradient(listOf(SkyCyan, ElectricBlue, NeonViolet))
                            )
                            .border(2.dp, Color.White.copy(alpha = 0.55f), CircleShape)
                            .clickable {
                                if (isSignMode) {
                                    if (hasCameraPermission) {
                                        viewModel.captureAndRecognizeSign()
                                    } else {
                                        cameraLauncher.launch(Manifest.permission.CAMERA)
                                    }
                                } else {
                                    if (hasAudioPermission) {
                                        viewModel.toggleAudioRecording()
                                    } else {
                                        audioLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    }
                                }
                            }
                            .semantics { contentDescription = ctaDesc }
                            .testTag("live_primary_capture_cta"),
                        contentAlignment = Alignment.Center
                    ) {
                        if (state.isTranslating) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(28.dp),
                                color = Color.White,
                                strokeWidth = 3.dp
                            )
                        } else {
                            Icon(
                                imageVector = when {
                                    state.isRecordingAudio -> Icons.Default.Stop
                                    isSignMode -> Icons.Default.PhotoCamera
                                    else -> Icons.Default.Mic
                                },
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                    }
                }

                IconButton(
                    onClick = viewModel::swapDirection,
                    modifier = Modifier
                        .size(54.dp)
                        .clip(CircleShape)
                        .background(colors.cardSurface)
                        .border(1.dp, colors.cardBorderStrong, CircleShape)
                        .testTag("live_swap_direction")
                ) {
                    Icon(
                        imageVector = Icons.Default.SwapHoriz,
                        contentDescription = stringResource(R.string.cd_swap_direction),
                        tint = colors.skyCyan,
                        modifier = Modifier.rotate(swapRotation)
                    )
                }
            }
        }
    }

    if (state.isKeyboardDrawerOpen) {
        ModalBottomSheet(
            onDismissRequest = { viewModel.setKeyboardDrawerOpen(false) },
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
                Text(
                    text = "Type a phrase to sign",
                    style = MaterialTheme.typography.titleLarge.copy(color = colors.textPrimary)
                )
                OutlinedTextField(
                    value = state.draftText,
                    onValueChange = viewModel::updateDraftText,
                    placeholder = { Text("e.g., The doctor will see you in room 3") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(
                        onSend = { viewModel.translateTextInput(state.draftText) }
                    ),
                    trailingIcon = {
                        IconButton(
                            onClick = { viewModel.translateTextInput(state.draftText) },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = "Translate text to sign",
                                tint = colors.skyCyan
                            )
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("live_keyboard_input")
                )
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }

    if (state.isTurnLogOpen) {
        ModalBottomSheet(
            onDismissRequest = { viewModel.toggleTurnLog(false) },
            containerColor = colors.cardSurface,
            contentColor = colors.textPrimary
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp)
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Session Turn Log",
                    style = MaterialTheme.typography.titleLarge.copy(color = colors.textPrimary)
                )
                if (state.turns.isEmpty()) {
                    Text(
                        text = "No turns logged yet. Speak, type, or capture signs to log conversation turns.",
                        style = MaterialTheme.typography.bodyMedium.copy(color = colors.textSecondary),
                        modifier = Modifier.padding(vertical = 20.dp)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 320.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(state.turns, key = { it.id }) { turn ->
                            val isHearing = turn.speaker == "hearing"
                            FrostedGlassCard(cornerRadius = 14.dp) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (isHearing) "Hearing Speaker" else "Deaf Signer",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                color = if (isHearing) SkyCyan else NeonEmerald
                                            )
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = turn.text,
                                            style = MaterialTheme.typography.bodyMedium.copy(color = colors.textPrimary)
                                        )
                                    }
                                    IconButton(
                                        onClick = { viewModel.speakTextAloud(turn.text) },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                            contentDescription = "Replay turn audio",
                                            tint = colors.skyCyan
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
            }
        }
    }

    if (state.isEmergencySosOpen) {
        EmergencySosDialog(
            dialectShortCode = EldoraxConstants.dialectShortCode(state.dialect),
            onDismiss = { viewModel.setEmergencySosOpen(false) },
            onSpeakPhrase = viewModel::speakTextAloud,
            onSignPhrase = viewModel::translateTextInput
        )
    }
}

@Composable
private fun SpeechToSignsStage(
    state: LiveSessionUiState,
    activeStep: LiveGlossStepUi?,
    onTogglePlay: () -> Unit,
    onToggleExpand: () -> Unit
) {
    val context = LocalContext.current
    val reduceMotion = LocalReduceMotion.current
    val personaOption = EldoraxConstants.PERSONAS.find { it.uiId == state.personaUiId }
        ?: EldoraxConstants.PERSONAS.first()

    Box(modifier = Modifier.fillMaxSize()) {
        AnimatedContent(
            targetState = activeStep,
            transitionSpec = {
                if (reduceMotion) fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                else (fadeIn(tween(240)) + scaleIn(initialScale = 0.96f)) togetherWith fadeOut(tween(180))
            },
            label = "sign_step_transition"
        ) { step ->
            if (step?.imageUri != null) {
                val modelData: Any = if (step.imageUri.startsWith("/")) {
                    File(step.imageUri)
                } else {
                    step.imageUri
                }
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(modelData)
                        .crossfade(true)
                        .build(),
                    contentDescription = "Sign demonstration for ${step.token}",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    PersonaAvatarBadge(
                        name = personaOption.displayName,
                        accentColor = Color(personaOption.accentHex),
                        size = 84.dp
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = if (step != null) "Signing ${step.token}" else "${personaOption.displayName} is ready",
                        style = MaterialTheme.typography.titleMedium.copy(
                            color = Color(0xFF0F172A),
                            fontFamily = OutfitFontFamily
                        ),
                        textAlign = TextAlign.Center
                    )
                    if (step == null) {
                        Text(
                            text = "Tap Quick Phrases, Mic, or Keyboard below",
                            style = MaterialTheme.typography.bodySmall.copy(color = Color(0xFF334155)),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }

        if (activeStep?.isLoadingImage == true || state.isTranslating) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.25f)),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = SkyCyan, strokeWidth = 3.dp)
            }
        }

        if (state.glossSteps.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MidnightObsidian.copy(alpha = 0.78f),
                    border = BorderStroke(1.dp, IndigoBorderStrongDark)
                ) {
                    Text(
                        text = "${state.currentStepIndex + 1}/${state.glossSteps.size}",
                        style = MonoCounterStyle.copy(fontSize = 12.sp, color = Color.White),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
                IconButton(
                    onClick = onTogglePlay,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(MidnightObsidian.copy(alpha = 0.78f))
                        .border(1.dp, IndigoBorderStrongDark, CircleShape)
                ) {
                    Icon(
                        imageVector = if (state.isStagePlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = if (state.isStagePlaying) "Pause sign sequence" else "Play sign sequence",
                        tint = Color.White
                    )
                }
            }
        }

        IconButton(
            onClick = onToggleExpand,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(10.dp)
                .size(44.dp)
                .clip(CircleShape)
                .background(MidnightObsidian.copy(alpha = 0.65f))
        ) {
            Icon(
                imageVector = if (state.isStageExpanded) Icons.Default.FullscreenExit else Icons.Default.Fullscreen,
                contentDescription = stringResource(R.string.cd_expand_stage),
                tint = Color.White
            )
        }

        if (activeStep != null) {
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (!activeStep.hint.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MidnightObsidian.copy(alpha = 0.76f)
                    ) {
                        Text(
                            text = activeStep.hint,
                            style = MaterialTheme.typography.bodySmall.copy(color = Color.White),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MidnightObsidian.copy(alpha = 0.88f),
                    border = BorderStroke(1.dp, SkyCyan.copy(alpha = 0.65f))
                ) {
                    Text(
                        text = activeStep.token.uppercase(),
                        style = MonoGlossStyle.copy(fontSize = 15.sp, color = Color.White),
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 7.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SignsToSpeechStage(
    hasCameraPermission: Boolean,
    state: LiveSessionUiState,
    controller: com.example.media.FrameBurstController,
    onRequestCamera: () -> Unit
) {
    val colors = LocalEldoraxColors.current
    Box(modifier = Modifier.fillMaxSize()) {
        if (hasCameraPermission) {
            FrontCameraPreview(
                controller = controller,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Videocam,
                    contentDescription = null,
                    tint = colors.skyCyan,
                    modifier = Modifier.size(48.dp)
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Front Camera Required for Sign Recognition",
                    style = MaterialTheme.typography.titleMedium.copy(color = colors.textPrimary),
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(10.dp))
                Button(onClick = onRequestCamera) {
                    Text("Grant Camera Permission")
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(999.dp),
            color = MidnightObsidian.copy(alpha = 0.78f),
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(12.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(NeonEmerald)
                )
                Text(
                    text = "LIVE SIGN CAMERA",
                    style = MonoCounterStyle.copy(fontSize = 11.sp, color = Color.White)
                )
            }
        }

        if (state.isCapturingFrames) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(16.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MidnightObsidian.copy(alpha = 0.88f),
                    border = BorderStroke(1.dp, SkyCyan)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), color = SkyCyan, strokeWidth = 2.dp)
                        Text(
                            text = "Capturing ${state.captureProgress.first}/${state.captureProgress.second} frames...",
                            style = MonoCounterStyle.copy(fontSize = 13.sp, color = Color.White)
                        )
                    }
                }
            }
        }
    }
}

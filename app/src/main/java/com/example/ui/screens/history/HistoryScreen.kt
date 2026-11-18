package com.example.ui.screens.history

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.EldoraxConstants
import com.example.ui.components.FrostedGlassCard
import com.example.ui.components.MidnightAmbientBackground
import com.example.ui.components.ShimmerPlaceholder
import com.example.ui.components.StaggeredReveal
import com.example.ui.theme.*

@Composable
fun HistoryListScreen(
    viewModel: HistoryViewModel,
    onBack: () -> Unit,
    onOpenDetail: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.listState.collectAsStateWithLifecycle()
    val colors = LocalEldoraxColors.current

    LaunchedEffect(Unit) {
        viewModel.refreshSessions()
    }

    MidnightAmbientBackground(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                            tint = colors.textPrimary
                        )
                    }
                    Text(
                        text = "Session History",
                        style = MaterialTheme.typography.headlineMedium.copy(color = colors.textPrimary)
                    )
                }
                IconButton(
                    onClick = viewModel::refreshSessions,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = "Refresh history", tint = colors.skyCyan)
                }
            }

            if (state.isLoading && state.sessions.isEmpty()) {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(5) {
                        ShimmerPlaceholder(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(74.dp),
                            cornerRadius = 18.dp
                        )
                    }
                }
            } else if (state.sessions.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    FrostedGlassCard(cornerRadius = 20.dp) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.History, contentDescription = null, tint = colors.skyCyan, modifier = Modifier.size(40.dp))
                            Text(
                                text = "No saved sessions yet",
                                style = MaterialTheme.typography.titleMedium.copy(color = colors.textPrimary)
                            )
                            Text(
                                text = state.errorMessage ?: "Your live bridge conversations will appear here.",
                                style = MaterialTheme.typography.bodySmall.copy(color = colors.textSecondary)
                            )
                        }
                    }
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    itemsIndexed(state.sessions, key = { _, it -> it.id }) { index, session ->
                        StaggeredReveal(index = index) {
                            FrostedGlassCard(
                                onClick = { onOpenDetail(session.id) },
                                cornerRadius = 18.dp,
                                modifier = Modifier.testTag("history_item_${session.id}")
                            ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 16.dp, top = 12.dp, bottom = 12.dp, end = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = session.title ?: "Live Bridge Session",
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            color = colors.textPrimary,
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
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
                                                text = EldoraxConstants.dialectShortCode(session.dialect ?: "NSL"),
                                                style = MonoCounterStyle.copy(fontSize = 11.sp, color = SkyCyan),
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                            )
                                        }
                                        Text(
                                            text = session.createdAt?.take(16)?.replace("T", " ") ?: "",
                                            style = MaterialTheme.typography.bodySmall.copy(color = colors.textMuted)
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = { viewModel.askDeleteSession(session) },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.DeleteOutline,
                                        contentDescription = "Delete session",
                                        tint = colors.errorCoral
                                    )
                                }
                            }
                        }
                        }
                    }

                    if (state.sessions.size < state.total) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                OutlinedButton(
                                    onClick = viewModel::loadMoreSessions,
                                    enabled = !state.isLoadingMore
                                ) {
                                    if (state.isLoadingMore) {
                                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                    } else {
                                        Text("Load More (${state.sessions.size}/${state.total})")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    state.pendingDeleteSession?.let { target ->
        AlertDialog(
            onDismissRequest = viewModel::dismissDeleteDialog,
            containerColor = colors.cardSurface,
            title = { Text("Delete Session?", color = colors.textPrimary) },
            text = {
                Text(
                    "Remove \"${target.title ?: "Live Bridge Session"}\" permanently?",
                    color = colors.textSecondary
                )
            },
            confirmButton = {
                TextButton(onClick = viewModel::confirmDeleteSession) {
                    Text("Delete", color = colors.errorCoral)
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::dismissDeleteDialog) {
                    Text("Cancel", color = colors.textSecondary)
                }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HistoryDetailScreen(
    sessionId: String,
    viewModel: HistoryViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.detailState.collectAsStateWithLifecycle()
    val colors = LocalEldoraxColors.current
    val context = LocalContext.current

    LaunchedEffect(sessionId) {
        viewModel.loadSessionDetail(sessionId)
    }

    MidnightAmbientBackground(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                            tint = colors.textPrimary
                        )
                    }
                    Column {
                        Text(
                            text = state.title,
                            style = MaterialTheme.typography.titleLarge.copy(color = colors.textPrimary),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (state.dialect.isNotBlank()) {
                            Text(
                                text = "${state.dialect} · ${state.createdAt.take(10)}",
                                style = MaterialTheme.typography.bodySmall.copy(color = colors.skyCyan)
                            )
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    IconButton(
                        onClick = viewModel::generateSummary,
                        enabled = !state.isLoading && !state.isGeneratingSummary,
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(colors.cardSurface)
                            .testTag("history_ai_summary_button")
                    ) {
                        if (state.isGeneratingSummary) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = SkyCyan)
                        } else {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = "AI Summary",
                                tint = NeonViolet
                            )
                        }
                    }
                    IconButton(
                        onClick = {
                            val shareText = viewModel.buildShareTranscriptText()
                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, state.title)
                                putExtra(Intent.EXTRA_TEXT, shareText)
                            }
                            context.startActivity(Intent.createChooser(sendIntent, "Share Session Transcript"))
                        },
                        enabled = !state.isLoading && state.turns.isNotEmpty(),
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(colors.cardSurface)
                            .testTag("history_share_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = "Share transcript",
                            tint = colors.skyCyan
                        )
                    }
                }
            }

            if (state.isLoading) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = colors.skyCyan)
                }
            } else if (!state.errorMessage.isNullOrBlank()) {
                FrostedGlassCard(cornerRadius = 18.dp) {
                    Text(
                        text = state.errorMessage.orEmpty(),
                        color = colors.errorCoral,
                        modifier = Modifier.padding(18.dp)
                    )
                }
            } else {
                AnimatedVisibility(
                    visible = state.summaryState != null,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    state.summaryState?.let { summary ->
                        FrostedGlassCard(
                            cornerRadius = 20.dp,
                            borderColor = NeonViolet.copy(alpha = 0.55f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 12.dp)
                                .testTag("history_summary_card")
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = NeonViolet, modifier = Modifier.size(18.dp))
                                    Text(
                                        text = "AI SESSION SUMMARY",
                                        style = MonoGlossStyle.copy(fontSize = 11.sp, color = SkyCyan)
                                    )
                                }
                                Text(
                                    text = summary.summary,
                                    style = MaterialTheme.typography.bodyMedium.copy(color = colors.textPrimary)
                                )
                                if (summary.keyPhrases.isNotEmpty()) {
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        summary.keyPhrases.forEach { phrase ->
                                            Surface(
                                                shape = RoundedCornerShape(999.dp),
                                                color = ElectricBlue.copy(alpha = 0.16f),
                                                border = BorderStroke(1.dp, ElectricBlue.copy(alpha = 0.4f))
                                            ) {
                                                Text(
                                                    text = phrase,
                                                    style = MaterialTheme.typography.labelSmall.copy(color = colors.textPrimary),
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                                summary.actionItems.forEach { action ->
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = NeonEmerald, modifier = Modifier.size(15.dp))
                                        Text(
                                            text = action,
                                            style = MaterialTheme.typography.bodySmall.copy(color = colors.textSecondary)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (state.turns.isEmpty()) {
                    FrostedGlassCard(cornerRadius = 18.dp) {
                        Text(
                            text = "No conversation turns recorded in this session.",
                            color = colors.textSecondary,
                            modifier = Modifier.padding(18.dp)
                        )
                    }
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(bottom = 24.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(state.turns, key = { it.id }) { turn ->
                            val isHearing = turn.speaker == "hearing"
                        FrostedGlassCard(
                            cornerRadius = 18.dp,
                            borderColor = if (isHearing) ElectricBlue.copy(alpha = 0.45f) else NeonEmerald.copy(alpha = 0.45f)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = if (isHearing) "Hearing" else "Deaf Signer",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                color = if (isHearing) SkyCyan else NeonEmerald,
                                                fontWeight = FontWeight.Bold
                                            )
                                        )
                                        turn.confidence?.let { conf ->
                                            Text(
                                                text = "${(conf * 100).toInt()}%",
                                                style = MonoCounterStyle.copy(fontSize = 11.sp, color = colors.textMuted)
                                            )
                                        }
                                    }
                                    Text(
                                        text = turn.text,
                                        style = MaterialTheme.typography.bodyLarge.copy(color = colors.textPrimary)
                                    )
                                }
                                IconButton(
                                    onClick = { viewModel.playTurnAudio(turn) },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                        contentDescription = "Play turn audio",
                                        tint = colors.skyCyan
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
}

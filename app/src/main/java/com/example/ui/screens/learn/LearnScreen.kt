package com.example.ui.screens.learn

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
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
import com.example.data.model.SignImageDto
import com.example.media.FrontCameraPreview
import com.example.ui.components.FrostedGlassCard
import com.example.ui.components.GradientPillButton
import com.example.ui.components.MidnightAmbientBackground
import com.example.ui.components.ShimmerPlaceholder
import com.example.ui.theme.*
import java.io.File

@Composable
fun LearnScreen(
    viewModel: LearnViewModel,
    onOpenDrawer: () -> Unit,
    onSignPhraseInLive: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    AnimatedContent(
        targetState = state.practicingWord != null,
        label = "learn_mode",
        modifier = modifier
    ) { isPracticing ->
        if (isPracticing && state.practicingWord != null) {
            BackHandler { viewModel.closePractice() }
            SignPracticeView(
                state = state,
                word = state.practicingWord!!,
                controller = viewModel.frameBurstController,
                onBack = viewModel::closePractice,
                onCheckHandshape = viewModel::checkHandshape
            )
        } else {
            LearnHubView(
                state = state,
                onOpenDrawer = onOpenDrawer,
                onSelectTab = viewModel::selectTab,
                onSearchChanged = viewModel::onSearchQueryChanged,
                onSelectCategory = viewModel::selectCategory,
                onRefresh = viewModel::refresh,
                onOpenWord = viewModel::openPractice,
                onFingerspellInput = viewModel::onFingerspellInputChanged,
                onStartFingerspell = viewModel::startFingerspelling,
                onSelectFingerspellStep = viewModel::selectFingerspellStep,
                onToggleFingerspellPlay = viewModel::toggleFingerspellPlay,
                onSpeakSaved = viewModel::speakSavedPhrase,
                onSignSaved = onSignPhraseInLive,
                onDeleteSaved = viewModel::deleteSavedPhrase
            )
        }
    }
}

@Composable
private fun LearnHubView(
    state: LearnUiState,
    onOpenDrawer: () -> Unit,
    onSelectTab: (LearnSubTab) -> Unit,
    onSearchChanged: (String) -> Unit,
    onSelectCategory: (String) -> Unit,
    onRefresh: () -> Unit,
    onOpenWord: (SignImageDto) -> Unit,
    onFingerspellInput: (String) -> Unit,
    onStartFingerspell: () -> Unit,
    onSelectFingerspellStep: (Int) -> Unit,
    onToggleFingerspellPlay: () -> Unit,
    onSpeakSaved: (String) -> Unit,
    onSignSaved: (String) -> Unit,
    onDeleteSaved: (String) -> Unit
) {
    val colors = LocalEldoraxColors.current
    var searchExpanded by remember { mutableStateOf(false) }

    MidnightAmbientBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Spacer(modifier = Modifier.height(6.dp))
            // Screen 3 Top Bar: Menu/Back | "Learning Hub" centered | Search Icon
            Box(modifier = Modifier.fillMaxWidth()) {
                IconButton(
                    onClick = onOpenDrawer,
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .size(48.dp)
                ) {
                    Icon(Icons.Default.Menu, contentDescription = "Menu", tint = colors.textPrimary)
                }
                Text(
                    text = "Learning Hub",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = OutfitFontFamily,
                        color = colors.textPrimary
                    ),
                    modifier = Modifier.align(Alignment.Center)
                )
                IconButton(
                    onClick = {
                        if (state.activeTab != LearnSubTab.DICTIONARY) {
                            onSelectTab(LearnSubTab.DICTIONARY)
                            searchExpanded = true
                        } else {
                            searchExpanded = !searchExpanded
                        }
                    },
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .size(48.dp)
                        .testTag("learn_toggle_search")
                ) {
                    Icon(
                        imageVector = if (searchExpanded) Icons.Default.Close else Icons.Default.Search,
                        contentDescription = "Search signs",
                        tint = colors.textPrimary
                    )
                }
            }

            // Screen 3 Segmented Filter Pills (Dictionary | Fingerspell | Saved)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LearnSubTab.entries.forEach { tab ->
                    val selected = state.activeTab == tab
                    val label = when {
                        tab == LearnSubTab.DICTIONARY -> "Basics & Signs"
                        tab == LearnSubTab.SAVED && state.savedPhrases.isNotEmpty() -> "Saved (${state.savedPhrases.size})"
                        else -> tab.label
                    }
                    Surface(
                        onClick = { onSelectTab(tab) },
                        shape = RoundedCornerShape(999.dp),
                        color = if (selected) ElectricBlue else colors.cardSurface,
                        border = BorderStroke(1.dp, if (selected) SkyCyan else colors.cardBorder),
                        modifier = Modifier
                            .heightIn(min = 40.dp)
                            .testTag("learn_tab_${tab.name.lowercase()}")
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    color = if (selected) Color.White else colors.textSecondary
                                ),
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            AnimatedContent(
                targetState = state.activeTab,
                label = "learn_subtab",
                modifier = Modifier.weight(1f)
            ) { tab ->
                when (tab) {
                    LearnSubTab.DICTIONARY -> DictionaryContent(
                        state = state,
                        searchExpanded = searchExpanded,
                        onSearchChanged = onSearchChanged,
                        onSelectCategory = onSelectCategory,
                        onRefresh = onRefresh,
                        onOpenWord = onOpenWord
                    )
                    LearnSubTab.FINGERSPELLING -> FingerspellingStudioContent(
                        state = state,
                        onInputChanged = onFingerspellInput,
                        onStartSpell = onStartFingerspell,
                        onSelectStep = onSelectFingerspellStep,
                        onTogglePlay = onToggleFingerspellPlay,
                        onPracticeLetter = onOpenWord
                    )
                    LearnSubTab.SAVED -> SavedPhrasesContent(
                        phrases = state.savedPhrases,
                        onSpeak = onSpeakSaved,
                        onSign = onSignSaved,
                        onDelete = onDeleteSaved
                    )
                }
            }
        }
    }
}

@Composable
private fun DictionaryContent(
    state: LearnUiState,
    searchExpanded: Boolean,
    onSearchChanged: (String) -> Unit,
    onSelectCategory: (String) -> Unit,
    onRefresh: () -> Unit,
    onOpenWord: (SignImageDto) -> Unit
) {
    val colors = LocalEldoraxColors.current
    val context = LocalContext.current

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        androidx.compose.animation.AnimatedVisibility(visible = searchExpanded || state.searchQuery.isNotBlank()) {
            OutlinedTextField(
                value = state.searchQuery,
                onValueChange = onSearchChanged,
                placeholder = { Text("Search signs (e.g., DOCTOR, HELLO)...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = colors.skyCyan) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = colors.skyCyan,
                    unfocusedBorderColor = colors.cardBorder,
                    focusedContainerColor = colors.cardSurface,
                    unfocusedContainerColor = colors.cardSurface,
                    focusedTextColor = colors.textPrimary,
                    unfocusedTextColor = colors.textPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("learn_search_input")
            )
        }

        if (state.isOfflineCache) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = RewardAmber.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, RewardAmber.copy(alpha = 0.45f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.CloudOff, contentDescription = null, tint = RewardAmber, modifier = Modifier.size(18.dp))
                    Text(
                        text = "Offline mode: showing locally cached signs",
                        style = MaterialTheme.typography.bodySmall.copy(color = colors.textPrimary)
                    )
                }
            }
        }

        // Dynamic Category Chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            state.categories.forEach { cat ->
                val selected = state.selectedCategory == cat
                Surface(
                    onClick = { onSelectCategory(cat) },
                    shape = RoundedCornerShape(999.dp),
                    color = if (selected) IndigoAccent else colors.cardSurface,
                    border = BorderStroke(1.dp, if (selected) SkyCyan else colors.cardBorder),
                    modifier = Modifier.heightIn(min = 36.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = cat.replaceFirstChar { it.uppercase() },
                            style = MaterialTheme.typography.labelMedium.copy(
                                color = if (selected) Color.White else colors.textSecondary
                            )
                        )
                    }
                }
            }
        }

        if (state.isLoadingWords && state.filteredWords.isEmpty()) {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 156.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 96.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(6) {
                    ShimmerPlaceholder(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(190.dp),
                        cornerRadius = 18.dp
                    )
                }
            }
        } else if (!state.errorMessage.isNullOrBlank() && state.filteredWords.isEmpty()) {
            FrostedGlassCard(cornerRadius = 18.dp) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = state.errorMessage,
                        style = MaterialTheme.typography.bodyMedium.copy(color = colors.textSecondary),
                        textAlign = TextAlign.Center
                    )
                    Button(onClick = onRefresh) { Text("Retry") }
                }
            }
        } else if (state.filteredWords.isEmpty()) {
            FrostedGlassCard(cornerRadius = 18.dp) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("No matching signs found", style = MaterialTheme.typography.titleMedium.copy(color = colors.textPrimary))
                    Text("Try clearing your search or switching category filters.", style = MaterialTheme.typography.bodySmall.copy(color = colors.textSecondary))
                }
            }
        } else {
            val featuredWord = state.filteredWords.firstOrNull()
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 156.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 96.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                // Screen 3 Featured Hero Card: "Getting Started"
                if (featuredWord != null && state.searchQuery.isBlank()) {
                    item(span = { androidx.compose.foundation.lazy.grid.GridItemSpan(maxLineSpan) }) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(168.dp)
                                .clip(RoundedCornerShape(22.dp))
                                .background(
                                    Brush.linearGradient(
                                        listOf(Color(0xFF0B1F4F), ElectricBlue.copy(alpha = 0.72f), NeonViolet.copy(alpha = 0.7f))
                                    )
                                )
                                .border(1.dp, SkyCyan.copy(alpha = 0.45f), RoundedCornerShape(22.dp))
                                .clickable { onOpenWord(featuredWord) }
                                .testTag("learn_featured_card")
                        ) {
                            if (!featuredWord.image.isNullOrBlank()) {
                                AsyncImage(
                                    model = ImageRequest.Builder(context).data(featuredWord.image).crossfade(true).build(),
                                    contentDescription = featuredWord.token,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .align(Alignment.CenterEnd)
                                        .fillMaxHeight()
                                        .fillMaxWidth(0.55f)
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.horizontalGradient(
                                                listOf(Color(0xFF0B1F4F).copy(alpha = 0.96f), Color.Transparent)
                                            )
                                        )
                                )
                            }
                            Column(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "Getting\nStarted",
                                    style = MaterialTheme.typography.headlineMedium.copy(
                                        fontFamily = OutfitFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        lineHeight = 28.sp
                                    )
                                )
                                Text(
                                    text = "Practice \"${featuredWord.token}\" · Beginner",
                                    style = MaterialTheme.typography.bodySmall.copy(color = Color.White.copy(alpha = 0.85f))
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(14.dp)
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(ElectricBlue)
                                    .border(1.5.dp, Color.White.copy(alpha = 0.6f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.PlayArrow, contentDescription = "Start practice", tint = Color.White)
                            }
                        }
                    }

                    item(span = { androidx.compose.foundation.lazy.grid.GridItemSpan(maxLineSpan) }) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Popular Lessons",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = OutfitFontFamily,
                                    color = colors.textPrimary
                                )
                            )
                            Text(
                                text = "${state.filteredWords.size} signs",
                                style = MaterialTheme.typography.labelMedium.copy(color = SkyCyan)
                            )
                        }
                    }
                }

                items(state.filteredWords, key = { "${it.token}_${it.kind}" }) { word ->
                    FrostedGlassCard(
                        onClick = { onOpenWord(word) },
                        cornerRadius = 18.dp,
                        modifier = Modifier.testTag("learn_word_${word.token}")
                    ) {
                        Column {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(126.dp)
                                    .background(colors.stageBackdrop)
                            ) {
                                if (!word.image.isNullOrBlank()) {
                                    AsyncImage(
                                        model = ImageRequest.Builder(context)
                                            .data(word.image)
                                            .crossfade(true)
                                            .build(),
                                        contentDescription = "Sign for ${word.token}",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(8.dp)
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(MidnightObsidian.copy(alpha = 0.78f))
                                        .border(1.dp, SkyCyan.copy(alpha = 0.55f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Default.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                }
                            }
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = word.token,
                                    style = MonoGlossStyle.copy(color = colors.textPrimary, fontSize = 14.sp),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = word.hint ?: "Tap to practice",
                                    style = MaterialTheme.typography.bodySmall.copy(color = colors.textSecondary),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FingerspellingStudioContent(
    state: LearnUiState,
    onInputChanged: (String) -> Unit,
    onStartSpell: () -> Unit,
    onSelectStep: (Int) -> Unit,
    onTogglePlay: () -> Unit,
    onPracticeLetter: (SignImageDto) -> Unit
) {
    val colors = LocalEldoraxColors.current
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 128.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        FrostedGlassCard(cornerRadius = 20.dp) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Fingerspelling Studio",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = OutfitFontFamily,
                        color = colors.textPrimary
                    )
                )
                Text(
                    text = "Spell any name, room code, or medical term letter by letter.",
                    style = MaterialTheme.typography.bodySmall.copy(color = colors.textSecondary)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = state.fingerspellInput,
                        onValueChange = onInputChanged,
                        placeholder = { Text("e.g., AMARA or ROOM 3") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { onStartSpell() }),
                        modifier = Modifier.weight(1f)
                    )
                    GradientPillButton(
                        text = "Spell",
                        onClick = onStartSpell,
                        enabled = state.fingerspellInput.any { it.isLetterOrDigit() }
                    )
                }

                if (state.fingerspellSteps.isNotEmpty()) {
                    val active = state.fingerspellSteps.getOrNull(state.activeFingerspellIndex)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(210.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(colors.stageBackdrop)
                            .border(1.dp, colors.cardBorderStrong, RoundedCornerShape(18.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (active?.imageUri != null) {
                            val data: Any = if (active.imageUri.startsWith("/")) File(active.imageUri) else active.imageUri
                            AsyncImage(
                                model = ImageRequest.Builder(context).data(data).crossfade(true).build(),
                                contentDescription = "Fingerspell letter ${active.letter}",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else if (active?.isLoading == true) {
                            CircularProgressIndicator(color = SkyCyan)
                        } else if (active != null) {
                            Text(
                                text = active.letter,
                                style = MaterialTheme.typography.displayLarge.copy(
                                    fontSize = 64.sp,
                                    color = ElectricBlue
                                )
                            )
                        }

                        if (active != null) {
                            Row(
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(10.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                IconButton(
                                    onClick = onTogglePlay,
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(MidnightObsidian.copy(alpha = 0.78f))
                                ) {
                                    Icon(
                                        imageVector = if (state.isFingerspellPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                        contentDescription = "Play or pause fingerspelling",
                                        tint = Color.White
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = MidnightObsidian.copy(alpha = 0.85f),
                                border = BorderStroke(1.dp, SkyCyan),
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(10.dp)
                            ) {
                                Text(
                                    text = "LETTER ${active.letter}",
                                    style = MonoGlossStyle.copy(color = Color.White, fontSize = 14.sp),
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        itemsIndexed(state.fingerspellSteps) { idx, step ->
                            val selected = idx == state.activeFingerspellIndex
                            Surface(
                                onClick = { onSelectStep(idx) },
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) ElectricBlue else colors.cardElevated,
                                border = BorderStroke(1.dp, if (selected) SkyCyan else colors.cardBorder),
                                modifier = Modifier.size(44.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = step.letter,
                                        style = MonoCounterStyle.copy(
                                            fontSize = 16.sp,
                                            color = if (selected) Color.White else colors.textPrimary
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Text(
            text = "Alphabet Lab · Tap any letter to practice",
            style = MaterialTheme.typography.titleMedium.copy(
                fontFamily = OutfitFontFamily,
                color = colors.textPrimary
            )
        )

        // Interactive A-Z Grid
        val rows = state.alphabetItems.chunked(5)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            rows.forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    rowItems.forEach { item ->
                        FrostedGlassCard(
                            onClick = { onPracticeLetter(item) },
                            cornerRadius = 14.dp,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = item.token,
                                    style = MonoCounterStyle.copy(fontSize = 18.sp, color = colors.skyCyan)
                                )
                            }
                        }
                    }
                    repeat(5 - rowItems.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun SavedPhrasesContent(
    phrases: List<com.example.data.model.SavedPhraseDto>,
    onSpeak: (String) -> Unit,
    onSign: (String) -> Unit,
    onDelete: (String) -> Unit
) {
    val colors = LocalEldoraxColors.current
    if (phrases.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            FrostedGlassCard(cornerRadius = 20.dp) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.BookmarkBorder, contentDescription = null, tint = RewardAmber, modifier = Modifier.size(40.dp))
                    Text("No Saved Phrases Yet", style = MaterialTheme.typography.titleMedium.copy(color = colors.textPrimary))
                    Text(
                        text = "Tap the Bookmark icon inside any Live Bridge session to save phrases here for instant offline access.",
                        style = MaterialTheme.typography.bodySmall.copy(color = colors.textSecondary),
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    } else {
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = 128.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(phrases, key = { it.id }) { phrase ->
                FrostedGlassCard(cornerRadius = 18.dp) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, top = 12.dp, bottom = 12.dp, end = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = phrase.scenario.uppercase(),
                                style = MonoGlossStyle.copy(fontSize = 10.sp, color = SkyCyan)
                            )
                            Text(
                                text = phrase.text,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    color = colors.textPrimary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            )
                        }
                        Row {
                            IconButton(
                                onClick = { onSpeak(phrase.text) },
                                modifier = Modifier.size(44.dp)
                            ) {
                                Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Speak phrase", tint = colors.skyCyan)
                            }
                            IconButton(
                                onClick = { onSign(phrase.text) },
                                modifier = Modifier.size(44.dp)
                            ) {
                                Icon(Icons.Default.BackHand, contentDescription = "Sign phrase", tint = NeonEmerald)
                            }
                            IconButton(
                                onClick = { onDelete(phrase.id) },
                                modifier = Modifier.size(44.dp)
                            ) {
                                Icon(Icons.Default.DeleteOutline, contentDescription = "Remove saved phrase", tint = colors.errorCoral)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SignPracticeView(
    state: LearnUiState,
    word: SignImageDto,
    controller: com.example.media.FrameBurstController,
    onBack: () -> Unit,
    onCheckHandshape: () -> Unit
) {
    val colors = LocalEldoraxColors.current
    val context = LocalContext.current

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    val cameraLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            cameraLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    val animatedMatch by animateFloatAsState(
        targetValue = (state.matchPercent ?: 0) / 100f,
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "match_ring"
    )

    MidnightAmbientBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("practice_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back),
                        tint = colors.textPrimary
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "Sign Practice",
                        style = MaterialTheme.typography.titleLarge.copy(color = colors.textPrimary)
                    )
                    Text(
                        text = "${word.token} · ${EldoraxConstants.dialectShortCode(state.dialect)}",
                        style = MonoGlossStyle.copy(fontSize = 12.sp, color = colors.skyCyan)
                    )
                }
                Spacer(modifier = Modifier.size(48.dp))
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(248.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(20.dp))
                        .background(colors.cardSurface)
                        .border(1.dp, SkyCyan.copy(alpha = 0.5f), RoundedCornerShape(20.dp))
                ) {
                    if (hasCameraPermission) {
                        FrontCameraPreview(
                            controller = controller,
                            modifier = Modifier.fillMaxSize()
                        )
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val cx = size.width * 0.5f
                            val cy = size.height * 0.68f
                            val joints = listOf(
                                Offset(cx - 28f, cy + 28f),
                                Offset(cx - 38f, cy - 12f),
                                Offset(cx - 18f, cy - 38f),
                                Offset(cx + 6f, cy - 42f),
                                Offset(cx + 28f, cy - 28f),
                                Offset(cx + 22f, cy + 22f)
                            )
                            for (i in 0 until joints.size - 1) {
                                drawLine(
                                    color = SkyCyan.copy(alpha = 0.55f),
                                    start = joints[0],
                                    end = joints[i + 1],
                                    strokeWidth = 2.dp.toPx()
                                )
                            }
                            joints.forEach { pt ->
                                drawCircle(color = SkyCyan.copy(alpha = 0.85f), radius = 4.dp.toPx(), center = pt)
                            }
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(Icons.Default.CameraAlt, contentDescription = null, tint = colors.skyCyan)
                            Spacer(modifier = Modifier.height(6.dp))
                            TextButton(onClick = { cameraLauncher.launch(Manifest.permission.CAMERA) }) {
                                Text("Enable Camera", textAlign = TextAlign.Center)
                            }
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MidnightObsidian.copy(alpha = 0.78f),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(NeonEmerald)
                            )
                            Text(
                                text = "LIVE",
                                style = MonoCounterStyle.copy(fontSize = 10.sp, color = Color.White)
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(20.dp))
                        .background(colors.stageBackdrop)
                        .border(1.dp, colors.cardBorderStrong, RoundedCornerShape(20.dp))
                ) {
                    val uri = state.referenceImageUri
                    if (!uri.isNullOrBlank()) {
                        val modelData: Any = if (uri.startsWith("/")) File(uri) else uri
                        AsyncImage(
                            model = ImageRequest.Builder(context).data(modelData).crossfade(true).build(),
                            contentDescription = "Reference sign for ${word.token}",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MidnightObsidian.copy(alpha = 0.78f),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                    ) {
                        Text(
                            text = "GUIDE",
                            style = MonoCounterStyle.copy(fontSize = 10.sp, color = SkyCyan),
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier.size(144.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val strokeW = 12.dp.toPx()
                        drawArc(
                            color = colors.cardElevated,
                            startAngle = 0f,
                            sweepAngle = 360f,
                            useCenter = false,
                            style = Stroke(width = strokeW)
                        )
                        drawArc(
                            brush = Brush.sweepGradient(listOf(NeonEmerald, SkyCyan, NeonEmerald)),
                            startAngle = -90f,
                            sweepAngle = 360f * animatedMatch,
                            useCenter = false,
                            style = Stroke(width = strokeW, cap = StrokeCap.Round)
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "Match:",
                            style = MaterialTheme.typography.labelMedium.copy(color = colors.textSecondary)
                        )
                        Text(
                            text = if (state.matchPercent != null) "${state.matchPercent}%" else "--%",
                            style = MonoCounterStyle.copy(fontSize = 30.sp, color = colors.textPrimary)
                        )
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if ((state.matchPercent ?: 0) >= 80) NeonEmerald.copy(alpha = 0.16f) else colors.cardSurface,
                border = BorderStroke(
                    1.dp,
                    if ((state.matchPercent ?: 0) >= 80) NeonEmerald.copy(alpha = 0.6f) else colors.cardBorder
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = if ((state.matchPercent ?: 0) >= 80) NeonEmerald else colors.skyCyan
                    )
                    Text(
                        text = state.practiceFeedback ?: word.hint ?: "Follow the pose guide and tap Check Handshape",
                        style = MaterialTheme.typography.bodyMedium.copy(color = colors.textPrimary)
                    )
                }
            }

            FrostedGlassCard(cornerRadius = 18.dp) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Pose Instructions",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = OutfitFontFamily,
                            color = colors.textPrimary
                        )
                    )
                    val pose = state.poseGuide
                    if (state.isLoadingPose) {
                        LinearProgressIndicator(
                            modifier = Modifier.fillMaxWidth(),
                            color = colors.skyCyan,
                            trackColor = colors.cardElevated
                        )
                    } else if (pose != null) {
                        pose.hands?.let { PoseDetailRow("Hands", it) }
                        pose.shape?.let { PoseDetailRow("Shape", it) }
                        pose.location?.let { PoseDetailRow("Location", it) }
                        pose.movement?.let { PoseDetailRow("Movement", it) }
                        pose.face?.let { PoseDetailRow("Expression", it) }
                    } else {
                        PoseDetailRow("Tip", word.hint ?: "Mirror the demonstrator's handshape and motion clearly.")
                    }
                }
            }

            GradientPillButton(
                text = if (state.isCheckingHandshape) "Checking Handshape..." else "Check Handshape",
                icon = Icons.Default.CameraAlt,
                isLoading = state.isCheckingHandshape,
                onClick = {
                    if (hasCameraPermission) {
                        onCheckHandshape()
                    } else {
                        cameraLauncher.launch(Manifest.permission.CAMERA)
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("practice_check_handshape")
            )

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun PoseDetailRow(label: String, value: String) {
    val colors = LocalEldoraxColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "$label:",
            style = MaterialTheme.typography.labelMedium.copy(
                color = colors.skyCyan,
                fontWeight = FontWeight.SemiBold
            ),
            modifier = Modifier.width(86.dp)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall.copy(color = colors.textSecondary),
            modifier = Modifier.weight(1f)
        )
    }
}

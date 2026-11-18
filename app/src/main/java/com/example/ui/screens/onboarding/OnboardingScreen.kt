package com.example.ui.screens.onboarding

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.BackHand
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PanTool
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.EldoraxLogoMark
import com.example.ui.components.FrostedGlassCard
import com.example.ui.components.GradientPillButton
import com.example.ui.components.MidnightAmbientBackground
import com.example.ui.components.PersonaAvatarBadge
import com.example.ui.theme.*
import kotlinx.coroutines.launch

@Composable
fun OnboardingScreen(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pagerState = rememberPagerState(pageCount = { 4 })
    val scope = rememberCoroutineScope()
    val colors = LocalEldoraxColors.current

    MidnightAmbientBackground(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) { page ->
                when (page) {
                    0 -> SlideOneHero()
                    1 -> SlideTwoTranslation()
                    2 -> SlideThreePlay()
                    else -> SlideFourChecklist()
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Pagination Dots
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(4) { index ->
                    val selected = pagerState.currentPage == index
                    val width by animateDpAsState(
                        targetValue = if (selected) 26.dp else 8.dp,
                        label = "dot_w"
                    )
                    Box(
                        modifier = Modifier
                            .height(8.dp)
                            .width(width)
                            .clip(CircleShape)
                            .background(
                                if (selected) Brush.horizontalGradient(listOf(SkyCyan, IndigoAccent))
                                else Brush.horizontalGradient(
                                    listOf(colors.textMuted.copy(alpha = 0.45f), colors.textMuted.copy(alpha = 0.45f))
                                )
                            )
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            val ctaText = when (pagerState.currentPage) {
                0 -> "Get Started"
                3 -> "Continue"
                else -> "Next"
            }

            GradientPillButton(
                text = ctaText,
                trailingIcon = Icons.AutoMirrored.Filled.ArrowForward,
                onClick = {
                    if (pagerState.currentPage < 3) {
                        scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                    } else {
                        onFinished()
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 420.dp)
                    .testTag("onboarding_next_button")
            )

            Box(
                modifier = Modifier.height(48.dp),
                contentAlignment = Alignment.Center
            ) {
                if (pagerState.currentPage in 1..2) {
                    TextButton(
                        onClick = onFinished,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("onboarding_skip_button")
                    ) {
                        Text(
                            text = "Skip",
                            style = MaterialTheme.typography.labelLarge.copy(color = colors.textSecondary)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TopBadge(icon: ImageVector) {
    val colors = LocalEldoraxColors.current
    Box(
        modifier = Modifier
            .size(52.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(
                Brush.linearGradient(
                    listOf(
                        colors.electricBlue.copy(alpha = 0.35f),
                        colors.neonViolet.copy(alpha = 0.25f)
                    )
                )
            )
            .border(1.dp, colors.skyCyan.copy(alpha = 0.45f), RoundedCornerShape(16.dp)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = SkyCyan,
            modifier = Modifier.size(26.dp)
        )
    }
}

@Composable
private fun SlideOneHero() {
    val colors = LocalEldoraxColors.current
    val reduceMotion = LocalReduceMotion.current
    val floatAnim = rememberInfiniteTransition(label = "slide1")
    val dy by floatAnim.animateFloat(
        initialValue = -4f,
        targetValue = 4f,
        animationSpec = infiniteRepeatable(tween(2600, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "float_y"
    )
    val offsetY = if (reduceMotion) 0.dp else dy.dp

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        EldoraxLogoMark(size = 78.dp)
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = buildAnnotatedString {
                withStyle(SpanStyle(color = colors.textPrimary)) { append("Eldorax ") }
                withStyle(
                    SpanStyle(
                        brush = Brush.horizontalGradient(listOf(SkyCyan, ElectricBlue, NeonViolet))
                    )
                ) { append("Plus") }
            },
            style = MaterialTheme.typography.displayLarge.copy(fontSize = 36.sp),
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "See. Sign. Connect.",
            style = MaterialTheme.typography.titleMedium.copy(color = colors.textSecondary),
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(26.dp))

        // Glowing arched demonstrator showcase card (Amara)
        Box(
            modifier = Modifier
                .offset(y = offsetY)
                .fillMaxWidth()
                .widthIn(max = 320.dp),
            contentAlignment = Alignment.Center
        ) {
            FrostedGlassCard(
                cornerRadius = 28.dp,
                borderColor = SkyCyan.copy(alpha = 0.4f),
                backgroundColor = colors.cardElevated.copy(alpha = 0.72f)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 26.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(96.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(
                                    listOf(SkyCyan.copy(alpha = 0.35f), ElectricBlue.copy(alpha = 0.25f), Color.Transparent)
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        PersonaAvatarBadge(
                            name = "Amara",
                            accentColor = SkyCyan,
                            size = 76.dp
                        )
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "Amara · AI Sign Guide",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = OutfitFontFamily,
                            color = colors.textPrimary
                        )
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = ElectricBlue.copy(alpha = 0.22f),
                        border = BorderStroke(1.dp, SkyCyan.copy(alpha = 0.45f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.PanTool,
                                contentDescription = null,
                                tint = SkyCyan,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "HELLO · NSL / ASL",
                                style = MonoGlossStyle.copy(fontSize = 12.sp, color = SkyCyan)
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(22.dp))
        Text(
            text = "AI-Powered Sign Language\nTranslation and Learning",
            style = MaterialTheme.typography.bodyLarge.copy(
                color = colors.textSecondary,
                fontWeight = FontWeight.Medium
            ),
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun SlideTwoTranslation() {
    val colors = LocalEldoraxColors.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        TopBadge(Icons.Default.Mic)
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = buildAnnotatedString {
                withStyle(SpanStyle(color = colors.textPrimary)) { append("Two-Way\n") }
                withStyle(
                    SpanStyle(brush = Brush.horizontalGradient(listOf(SkyCyan, ElectricBlue, NeonViolet)))
                ) { append("Translation") }
            },
            style = MaterialTheme.typography.displayMedium.copy(fontSize = 32.sp),
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = "Speak or sign — get instant translation in both directions.",
            style = MaterialTheme.typography.bodyLarge.copy(color = colors.textSecondary),
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(26.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .shadow(14.dp, CircleShape, ambientColor = ElectricBlue, spotColor = ElectricBlue)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(SkyCyan, ElectricBlue)))
                    .border(1.5.dp, Color.White.copy(alpha = 0.4f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.GraphicEq, contentDescription = null, tint = Color.White, modifier = Modifier.size(34.dp))
            }

            Icon(
                imageVector = Icons.Default.SwapHoriz,
                contentDescription = null,
                tint = SkyCyan,
                modifier = Modifier.size(30.dp)
            )

            Box(
                modifier = Modifier
                    .size(72.dp)
                    .shadow(14.dp, CircleShape, ambientColor = NeonViolet, spotColor = NeonViolet)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(IndigoAccent, NeonViolet)))
                    .border(1.5.dp, Color.White.copy(alpha = 0.4f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.BackHand, contentDescription = null, tint = Color.White, modifier = Modifier.size(32.dp))
            }
        }

        Spacer(modifier = Modifier.height(22.dp))

        // Marcus orbital bridge card
        FrostedGlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 310.dp),
            cornerRadius = 24.dp,
            borderColor = IndigoAccent.copy(alpha = 0.45f)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                PersonaAvatarBadge(name = "Marcus", accentColor = IndigoAccent, size = 56.dp)
                Column {
                    Text(
                        text = "Marcus · Bridge Pro",
                        style = MaterialTheme.typography.titleMedium.copy(color = colors.textPrimary)
                    )
                    Text(
                        text = "Hospital, Classroom & Bank ready",
                        style = MaterialTheme.typography.bodySmall.copy(color = colors.textSecondary)
                    )
                }
            }
        }
    }
}

@Composable
private fun SlideThreePlay() {
    val colors = LocalEldoraxColors.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        TopBadge(Icons.Default.SportsEsports)
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = buildAnnotatedString {
                withStyle(SpanStyle(color = colors.textPrimary)) { append("Learn\n") }
                withStyle(
                    SpanStyle(brush = Brush.horizontalGradient(listOf(SkyCyan, ElectricBlue, NeonViolet)))
                ) { append("Through Play") }
            },
            style = MaterialTheme.typography.displayMedium.copy(fontSize = 32.sp),
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = "Fun quizzes and interactive games to master sign language.",
            style = MaterialTheme.typography.bodyLarge.copy(color = colors.textSecondary),
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(28.dp))

        // 3D-styled tilted quiz cards over glowing controller
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(176.dp),
            contentAlignment = Alignment.Center
        ) {
            // Left tilted ? card
            FrostedGlassCard(
                modifier = Modifier
                    .offset(x = (-78).dp, y = 8.dp)
                    .rotate(-12f)
                    .size(width = 86.dp, height = 112.dp),
                cornerRadius = 18.dp,
                borderColor = SkyCyan.copy(alpha = 0.35f)
            ) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = "?",
                        style = MaterialTheme.typography.displayMedium.copy(
                            color = SkyCyan,
                            fontFamily = OutfitFontFamily
                        )
                    )
                }
            }

            // Right tilted ? card
            FrostedGlassCard(
                modifier = Modifier
                    .offset(x = 78.dp, y = 8.dp)
                    .rotate(12f)
                    .size(width = 86.dp, height = 112.dp),
                cornerRadius = 18.dp,
                borderColor = NeonViolet.copy(alpha = 0.45f)
            ) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = "?",
                        style = MaterialTheme.typography.displayMedium.copy(
                            color = NeonViolet,
                            fontFamily = OutfitFontFamily
                        )
                    )
                }
            }

            // Center hero hand sign card
            Box(
                modifier = Modifier
                    .offset(y = (-8).dp)
                    .size(width = 108.dp, height = 134.dp)
                    .shadow(18.dp, RoundedCornerShape(22.dp), ambientColor = ElectricBlue, spotColor = NeonViolet)
                    .clip(RoundedCornerShape(22.dp))
                    .background(Brush.linearGradient(listOf(SkyCyan, ElectricBlue, NeonViolet)))
                    .border(1.5.dp, Color.White.copy(alpha = 0.55f), RoundedCornerShape(22.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.BackHand,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(54.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = colors.cardElevated,
            border = BorderStroke(1.dp, colors.cardBorderStrong)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Default.SportsEsports, contentDescription = null, tint = SkyCyan, modifier = Modifier.size(20.dp))
                Text(
                    text = "Timed Streaks & Camera Practice",
                    style = MaterialTheme.typography.labelLarge.copy(color = colors.textPrimary)
                )
            }
        }
    }
}

@Composable
private fun SlideFourChecklist() {
    val colors = LocalEldoraxColors.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        TopBadge(Icons.Default.Star)
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = buildAnnotatedString {
                withStyle(SpanStyle(color = colors.textPrimary)) { append("Let's Get\n") }
                withStyle(
                    SpanStyle(brush = Brush.horizontalGradient(listOf(SkyCyan, ElectricBlue, NeonViolet)))
                ) { append("Started!") }
            },
            style = MaterialTheme.typography.displayMedium.copy(fontSize = 32.sp),
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Join a growing community building a more inclusive world.",
            style = MaterialTheme.typography.bodyLarge.copy(color = colors.textSecondary),
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(20.dp))

        // Community globe orbital visual
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(150.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(140.dp)) {
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(ElectricBlue.copy(alpha = 0.45f), NeonViolet.copy(alpha = 0.16f), Color.Transparent)
                    )
                )
                drawCircle(
                    color = SkyCyan.copy(alpha = 0.45f),
                    radius = size.minDimension * 0.44f,
                    style = Stroke(width = 1.5.dp.toPx())
                )
                val arc = Path().apply {
                    moveTo(size.width * 0.12f, size.height * 0.55f)
                    cubicTo(
                        size.width * 0.35f, size.height * 0.25f,
                        size.width * 0.65f, size.height * 0.75f,
                        size.width * 0.88f, size.height * 0.45f
                    )
                }
                drawPath(arc, color = IndigoAccent.copy(alpha = 0.7f), style = Stroke(1.5.dp.toPx(), cap = StrokeCap.Round))
            }
            Icon(
                imageVector = Icons.Default.Public,
                contentDescription = null,
                tint = SkyCyan.copy(alpha = 0.85f),
                modifier = Modifier.size(56.dp)
            )
            PersonaAvatarBadge("Amara", SkyCyan, size = 38.dp, modifier = Modifier.offset(x = (-64).dp, y = (-32).dp))
            PersonaAvatarBadge("Marcus", IndigoAccent, size = 38.dp, modifier = Modifier.offset(x = 64.dp, y = (-26).dp))
            PersonaAvatarBadge("Elena", NeonEmerald, size = 36.dp, modifier = Modifier.offset(x = (-58).dp, y = 34.dp))
            PersonaAvatarBadge("John", RewardAmber, size = 36.dp, modifier = Modifier.offset(x = 60.dp, y = 32.dp))
        }

        Spacer(modifier = Modifier.height(14.dp))

        FrostedGlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 380.dp),
            cornerRadius = 20.dp
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ChecklistRow("Live Two-Way Translation")
                ChecklistRow("Interactive Sign Learning Games")
                ChecklistRow("Track Your Progress & History")
            }
        }
    }
}

@Composable
private fun ChecklistRow(text: String) {
    val colors = LocalEldoraxColors.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(26.dp)
                .clip(CircleShape)
                .background(NeonEmerald),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(16.dp)
            )
        }
        Text(
            text = text,
            style = MaterialTheme.typography.titleSmall.copy(
                color = colors.textPrimary,
                fontWeight = FontWeight.Medium
            )
        )
    }
}

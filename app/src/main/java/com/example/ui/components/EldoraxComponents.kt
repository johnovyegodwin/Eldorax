package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.*
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun MidnightAmbientBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val colors = LocalEldoraxColors.current
    val reduceMotion = LocalReduceMotion.current
    val infiniteTransition = rememberInfiniteTransition(label = "ambient_glow")
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 7000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow_pulse"
    )
    val effectivePulse = if (reduceMotion) 0.35f else pulse

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.canvas)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val alphaMultiplier = if (colors.isDark) 1f else 0.35f
            val blueCenter = Offset(
                x = size.width * (0.18f + 0.08f * effectivePulse),
                y = size.height * (0.14f + 0.04f * effectivePulse)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        colors.electricBlue.copy(alpha = 0.24f * alphaMultiplier),
                        Color.Transparent
                    ),
                    center = blueCenter,
                    radius = size.width * 0.72f
                ),
                center = blueCenter,
                radius = size.width * 0.72f
            )

            val violetCenter = Offset(
                x = size.width * (0.86f - 0.08f * effectivePulse),
                y = size.height * (0.42f + 0.06f * (1f - effectivePulse))
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        colors.neonViolet.copy(alpha = 0.20f * alphaMultiplier),
                        Color.Transparent
                    ),
                    center = violetCenter,
                    radius = size.width * 0.68f
                ),
                center = violetCenter,
                radius = size.width * 0.68f
            )

            val cyanCenter = Offset(
                x = size.width * 0.5f,
                y = size.height * 0.92f
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        colors.skyCyan.copy(alpha = 0.10f * alphaMultiplier),
                        Color.Transparent
                    ),
                    center = cyanCenter,
                    radius = size.width * 0.65f
                ),
                center = cyanCenter,
                radius = size.width * 0.65f
            )
        }
        content()
    }
}

@Composable
fun EldoraxLogoMark(
    modifier: Modifier = Modifier,
    size: Dp = 44.dp
) {
    val desc = stringResource(R.string.cd_app_logo)
    Canvas(
        modifier = modifier
            .size(size)
            .semantics { contentDescription = desc }
    ) {
        val w = this.size.width
        val h = this.size.height

        // Glowing connection arc above hands
        val arcPath = Path().apply {
            moveTo(w * 0.22f, h * 0.28f)
            cubicTo(
                w * 0.34f, h * 0.09f,
                w * 0.66f, h * 0.09f,
                w * 0.78f, h * 0.28f
            )
        }
        drawPath(
            path = arcPath,
            brush = Brush.horizontalGradient(listOf(SkyCyan, IndigoAccent, NeonViolet)),
            style = Stroke(width = w * 0.06f, cap = StrokeCap.Round)
        )
        // Apex spark dot
        drawCircle(
            color = SkyCyan,
            radius = w * 0.045f,
            center = Offset(w * 0.50f, h * 0.13f)
        )

        // Back hand (Blue -> Violet gradient)
        val backFingerCoords = listOf(0.24f, 0.34f, 0.44f, 0.54f)
        val backHandBrush = Brush.linearGradient(
            colors = listOf(SkyCyan, ElectricBlue, NeonViolet),
            start = Offset(w * 0.2f, h * 0.25f),
            end = Offset(w * 0.65f, h * 0.85f)
        )
        backFingerCoords.forEachIndexed { idx, xFrac ->
            val topY = when (idx) {
                0 -> h * 0.35f
                1 -> h * 0.28f
                2 -> h * 0.26f
                else -> h * 0.32f
            }
            drawRoundRect(
                brush = backHandBrush,
                topLeft = Offset(w * xFrac, topY),
                size = Size(w * 0.085f, h * 0.34f),
                cornerRadius = CornerRadius(w * 0.045f, w * 0.045f)
            )
        }
        drawRoundRect(
            brush = backHandBrush,
            topLeft = Offset(w * 0.23f, h * 0.48f),
            size = Size(w * 0.41f, h * 0.34f),
            cornerRadius = CornerRadius(w * 0.14f, w * 0.14f)
        )

        // Foreground hand (Crisp White overlapping right)
        val frontFingerCoords = listOf(0.41f, 0.51f, 0.61f, 0.71f)
        frontFingerCoords.forEachIndexed { idx, xFrac ->
            val topY = when (idx) {
                0 -> h * 0.40f
                1 -> h * 0.33f
                2 -> h * 0.35f
                else -> h * 0.42f
            }
            drawRoundRect(
                color = Color.White,
                topLeft = Offset(w * xFrac, topY),
                size = Size(w * 0.085f, h * 0.34f),
                cornerRadius = CornerRadius(w * 0.045f, w * 0.045f)
            )
        }
        // Thumb on left of foreground hand
        drawRoundRect(
            color = Color.White,
            topLeft = Offset(w * 0.31f, h * 0.59f),
            size = Size(w * 0.16f, h * 0.10f),
            cornerRadius = CornerRadius(w * 0.05f, w * 0.05f)
        )
        drawRoundRect(
            color = Color.White,
            topLeft = Offset(w * 0.40f, h * 0.54f),
            size = Size(w * 0.41f, h * 0.34f),
            cornerRadius = CornerRadius(w * 0.14f, w * 0.14f)
        )
    }
}

@Composable
fun FrostedGlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 20.dp,
    borderColor: Color? = null,
    backgroundColor: Color? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = LocalEldoraxColors.current
    val reduceMotion = LocalReduceMotion.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && onClick != null && !reduceMotion) 0.98f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "card_press"
    )

    val shape = RoundedCornerShape(cornerRadius)
    Surface(
        modifier = modifier
            .scale(scale)
            .shadow(
                elevation = if (colors.isDark) 10.dp else 4.dp,
                shape = shape,
                ambientColor = colors.electricBlue.copy(alpha = 0.18f),
                spotColor = colors.neonViolet.copy(alpha = 0.20f)
            )
            .clip(shape)
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = LocalIndicationFallback(),
                        onClick = onClick
                    )
                } else Modifier
            ),
        shape = shape,
        color = backgroundColor ?: colors.cardSurface.copy(alpha = if (colors.isDark) 0.88f else 0.96f),
        border = BorderStroke(1.dp, borderColor ?: colors.cardBorder)
    ) {
        Column(content = content)
    }
}

@Composable
private fun LocalIndicationFallback() = ripple(color = IndigoAccent)

@Composable
fun GradientPillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isLoading: Boolean = false,
    icon: ImageVector? = null,
    trailingIcon: ImageVector? = null,
    gradient: Brush? = null
) {
    val colors = LocalEldoraxColors.current
    val reduceMotion = LocalReduceMotion.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled && !reduceMotion) 0.97f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "cta_scale"
    )

    val activeBrush = gradient ?: colors.primaryGradient
    val shape = RoundedCornerShape(999.dp)

    Box(
        modifier = modifier
            .scale(scale)
            .heightIn(min = 52.dp)
            .shadow(
                elevation = if (enabled) 12.dp else 0.dp,
                shape = shape,
                ambientColor = colors.electricBlue.copy(alpha = 0.45f),
                spotColor = colors.neonViolet.copy(alpha = 0.45f)
            )
            .clip(shape)
            .background(
                brush = if (enabled) activeBrush else Brush.horizontalGradient(
                    listOf(colors.textMuted.copy(alpha = 0.35f), colors.textMuted.copy(alpha = 0.25f))
                )
            )
            .clickable(
                enabled = enabled && !isLoading,
                interactionSource = interactionSource,
                indication = ripple(color = Color.White),
                onClick = onClick
            )
            .padding(horizontal = 24.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(22.dp),
                color = Color.White,
                strokeWidth = 2.5.dp
            )
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Text(
                    text = text,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = OutfitFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (trailingIcon != null) {
                    Icon(
                        imageVector = trailingIcon,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun EldoraxTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    errorMessage: String? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    singleLine: Boolean = true,
    enabled: Boolean = true,
    testTag: String = ""
) {
    val colors = LocalEldoraxColors.current
    Column(modifier = modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            label = { Text(label) },
            leadingIcon = leadingIcon?.let {
                { Icon(imageVector = it, contentDescription = null, tint = colors.skyCyan) }
            },
            isError = !errorMessage.isNullOrBlank(),
            singleLine = singleLine,
            enabled = enabled,
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = colors.skyCyan,
                unfocusedBorderColor = colors.cardBorderStrong,
                focusedContainerColor = colors.cardElevated.copy(alpha = 0.6f),
                unfocusedContainerColor = colors.cardSurface.copy(alpha = 0.7f),
                errorBorderColor = colors.errorCoral,
                focusedLabelColor = colors.skyCyan,
                unfocusedLabelColor = colors.textSecondary,
                focusedTextColor = colors.textPrimary,
                unfocusedTextColor = colors.textPrimary
            ),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .then(if (testTag.isNotEmpty()) Modifier.testTag(testTag) else Modifier)
        )
        AnimatedVisibility(
            visible = !errorMessage.isNullOrBlank(),
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            Text(
                text = errorMessage.orEmpty(),
                color = colors.errorCoral,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(start = 12.dp, top = 4.dp)
            )
        }
    }
}

@Composable
fun PasswordTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    errorMessage: String? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    enabled: Boolean = true,
    testTag: String = ""
) {
    val colors = LocalEldoraxColors.current
    var passwordVisible by remember { mutableStateOf(false) }
    val toggleDesc = stringResource(R.string.cd_toggle_password)

    Column(modifier = modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            label = { Text(label) },
            leadingIcon = leadingIcon?.let {
                { Icon(imageVector = it, contentDescription = null, tint = colors.skyCyan) }
            },
            trailingIcon = {
                IconButton(
                    onClick = { passwordVisible = !passwordVisible },
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = if (passwordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                        contentDescription = toggleDesc,
                        tint = colors.textSecondary
                    )
                }
            },
            visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
            isError = !errorMessage.isNullOrBlank(),
            singleLine = true,
            enabled = enabled,
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = colors.skyCyan,
                unfocusedBorderColor = colors.cardBorderStrong,
                focusedContainerColor = colors.cardElevated.copy(alpha = 0.6f),
                unfocusedContainerColor = colors.cardSurface.copy(alpha = 0.7f),
                errorBorderColor = colors.errorCoral,
                focusedLabelColor = colors.skyCyan,
                unfocusedLabelColor = colors.textSecondary,
                focusedTextColor = colors.textPrimary,
                unfocusedTextColor = colors.textPrimary
            ),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .then(if (testTag.isNotEmpty()) Modifier.testTag(testTag) else Modifier)
        )
        AnimatedVisibility(
            visible = !errorMessage.isNullOrBlank(),
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            Text(
                text = errorMessage.orEmpty(),
                color = colors.errorCoral,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(start = 12.dp, top = 4.dp)
            )
        }
    }
}

@Composable
fun WaveformVisualizer(
    isActive: Boolean,
    amplitude: Float,
    modifier: Modifier = Modifier,
    barColor: Color = SkyCyan,
    secondaryColor: Color = ElectricBlue
) {
    val reduceMotion = LocalReduceMotion.current
    val infiniteTransition = rememberInfiniteTransition(label = "waveform")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wave_phase"
    )
    val smoothAmp by animateFloatAsState(
        targetValue = if (isActive) amplitude.coerceIn(0.22f, 1f) else 0.14f,
        animationSpec = tween(120),
        label = "wave_amp"
    )

    Canvas(modifier = modifier.height(34.dp)) {
        val barCount = 36
        val spacing = size.width / barCount
        val barWidth = (spacing * 0.48f).coerceAtLeast(2.dp.toPx())
        val midY = size.height / 2f

        for (i in 0 until barCount) {
            val normalizedPos = i.toFloat() / barCount
            val envelope = sin(normalizedPos * PI).toFloat().coerceAtLeast(0.15f)
            val waveOffset = if (isActive && !reduceMotion) {
                (0.55f + 0.45f * sin(phase + i * 0.55f))
            } else {
                0.45f + 0.35f * sin(i * 0.7f)
            }
            val barH = (size.height * envelope * waveOffset * smoothAmp).coerceAtLeast(4.dp.toPx())
            val x = i * spacing + (spacing - barWidth) / 2f
            val tint = lerpColor(secondaryColor, barColor, envelope)
            drawRoundRect(
                color = tint.copy(alpha = if (isActive) 0.95f else 0.45f),
                topLeft = Offset(x, midY - barH / 2f),
                size = Size(barWidth, barH),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
            )
        }
    }
}

private fun lerpColor(start: Color, stop: Color, fraction: Float): Color {
    val t = fraction.coerceIn(0f, 1f)
    return Color(
        red = start.red + (stop.red - start.red) * t,
        green = start.green + (stop.green - start.green) * t,
        blue = start.blue + (stop.blue - start.blue) * t,
        alpha = start.alpha + (stop.alpha - start.alpha) * t
    )
}

@Composable
fun SparklineKpiCard(
    title: String,
    value: String,
    icon: ImageVector,
    accentColor: Color,
    sparklinePoints: List<Float>,
    modifier: Modifier = Modifier
) {
    val colors = LocalEldoraxColors.current
    FrostedGlassCard(
        modifier = modifier,
        cornerRadius = 18.dp
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(accentColor.copy(alpha = 0.16f))
                    .border(1.dp, accentColor.copy(alpha = 0.45f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(18.dp)
                )
            }

            Column {
                val numericValue = value.toIntOrNull()
                if (numericValue != null) {
                    AnimatedNumericRollup(
                        targetValue = numericValue,
                        style = MonoCounterStyle.copy(
                            fontSize = 22.sp,
                            color = colors.textPrimary
                        )
                    )
                } else {
                    Text(
                        text = value,
                        style = MonoCounterStyle.copy(
                            fontSize = 22.sp,
                            color = colors.textPrimary
                        ),
                        maxLines = 1
                    )
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodySmall.copy(color = colors.textSecondary),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Smooth cubic sparkline curve
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(28.dp)
            ) {
                val pts = if (sparklinePoints.size >= 2) sparklinePoints else listOf(0.2f, 0.4f, 0.35f, 0.65f, 0.85f)
                val maxVal = (pts.maxOrNull() ?: 1f).coerceAtLeast(1f)
                val stepX = size.width / (pts.size - 1).coerceAtLeast(1)
                val coords = pts.mapIndexed { idx, v ->
                    Offset(
                        x = idx * stepX,
                        y = size.height - (v / maxVal) * (size.height * 0.8f) - size.height * 0.1f
                    )
                }

                val strokePath = Path().apply {
                    moveTo(coords.first().x, coords.first().y)
                    for (i in 0 until coords.size - 1) {
                        val p0 = coords[i]
                        val p1 = coords[i + 1]
                        val cx = (p0.x + p1.x) / 2f
                        cubicTo(cx, p0.y, cx, p1.y, p1.x, p1.y)
                    }
                }
                val fillPath = Path().apply {
                    addPath(strokePath)
                    lineTo(coords.last().x, size.height)
                    lineTo(coords.first().x, size.height)
                    close()
                }
                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(accentColor.copy(alpha = 0.28f), Color.Transparent)
                    )
                )
                drawPath(
                    path = strokePath,
                    color = accentColor,
                    style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round)
                )
            }
        }
    }
}

@Composable
fun WeeklyProgressChart(
    dayValues: List<Pair<String, Int>>,
    modifier: Modifier = Modifier
) {
    val colors = LocalEldoraxColors.current
    val maxVal = (dayValues.maxOfOrNull { it.second } ?: 1).coerceAtLeast(1)

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(110.dp)
        ) {
            if (dayValues.isEmpty()) return@Canvas
            val padX = 14.dp.toPx()
            val padTop = 18.dp.toPx()
            val padBottom = 10.dp.toPx()
            val usableW = (size.width - padX * 2).coerceAtLeast(1f)
            val usableH = (size.height - padTop - padBottom).coerceAtLeast(1f)
            val stepX = usableW / (dayValues.size - 1).coerceAtLeast(1)

            // Subtle horizontal grid lines
            for (g in 0..2) {
                val y = padTop + usableH * (g / 2f)
                drawLine(
                    color = colors.cardBorder,
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1.dp.toPx()
                )
            }

            val points = dayValues.mapIndexed { idx, (_, value) ->
                val norm = value.toFloat() / maxVal.toFloat()
                Offset(
                    x = padX + idx * stepX,
                    y = padTop + usableH * (1f - norm)
                )
            }

            val linePath = Path().apply {
                moveTo(points.first().x, points.first().y)
                for (i in 0 until points.size - 1) {
                    val p0 = points[i]
                    val p1 = points[i + 1]
                    val cx = (p0.x + p1.x) / 2f
                    cubicTo(cx, p0.y, cx, p1.y, p1.x, p1.y)
                }
            }

            val areaPath = Path().apply {
                addPath(linePath)
                lineTo(points.last().x, size.height)
                lineTo(points.first().x, size.height)
                close()
            }

            drawPath(
                path = areaPath,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        colors.indigoAccent.copy(alpha = 0.36f),
                        colors.electricBlue.copy(alpha = 0.08f),
                        Color.Transparent
                    )
                )
            )
            drawPath(
                path = linePath,
                brush = Brush.horizontalGradient(listOf(SkyCyan, ElectricBlue, NeonViolet)),
                style = Stroke(width = 2.8.dp.toPx(), cap = StrokeCap.Round)
            )

            points.forEachIndexed { idx, pt ->
                val isPeak = dayValues[idx].second == maxVal && maxVal > 0
                drawCircle(
                    color = (if (isPeak) NeonViolet else SkyCyan).copy(alpha = 0.35f),
                    radius = if (isPeak) 8.dp.toPx() else 5.dp.toPx(),
                    center = pt
                )
                drawCircle(
                    color = Color.White,
                    radius = if (isPeak) 4.dp.toPx() else 3.dp.toPx(),
                    center = pt
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            dayValues.forEach { (day, _) ->
                Text(
                    text = day,
                    style = MaterialTheme.typography.labelSmall.copy(color = colors.textMuted)
                )
            }
        }
    }
}

private data class ConfettiParticle(
    val xFrac: Float,
    val speed: Float,
    val drift: Float,
    val sizeDp: Float,
    val color: Color,
    val rotationSpeed: Float
)

@Composable
fun ConfettiOverlay(
    triggerKey: Int,
    modifier: Modifier = Modifier
) {
    val reduceMotion = LocalReduceMotion.current
    if (triggerKey <= 0 || reduceMotion) return

    val particles = remember(triggerKey) {
        val palette = listOf(SkyCyan, ElectricBlue, NeonViolet, NeonEmerald, RewardAmber, Color.White)
        val rand = Random(triggerKey)
        List(44) {
            ConfettiParticle(
                xFrac = rand.nextFloat(),
                speed = 0.65f + rand.nextFloat() * 0.7f,
                drift = (rand.nextFloat() - 0.5f) * 0.18f,
                sizeDp = 5f + rand.nextFloat() * 6f,
                color = palette[idxMod(it, palette.size)],
                rotationSpeed = (rand.nextFloat() - 0.5f) * 360f
            )
        }
    }

    val progress = remember(triggerKey) { androidx.compose.animation.core.Animatable(0f) }
    LaunchedEffect(triggerKey) {
        progress.snapTo(0f)
        progress.animateTo(1f, animationSpec = tween(1800, easing = FastOutSlowInEasing))
    }

    if (progress.value < 0.99f) {
        Canvas(modifier = modifier.fillMaxSize()) {
            val t = progress.value
            val alpha = (1f - t).coerceIn(0f, 1f)
            particles.forEach { p ->
                val x = (p.xFrac + p.drift * t) * size.width
                val y = (t * p.speed) * size.height * 0.95f
                val s = p.sizeDp.dp.toPx()
                val angle = p.rotationSpeed * t
                val rad = angle * (PI / 180.0).toFloat()
                drawRect(
                    color = p.color.copy(alpha = alpha),
                    topLeft = Offset(x + cos(rad) * 4f, y + sin(rad) * 4f),
                    size = Size(s, s * 0.65f)
                )
            }
        }
    }
}

private fun idxMod(i: Int, m: Int): Int = ((i % m) + m) % m

@Composable
fun PersonaAvatarBadge(
    name: String,
    accentColor: Color,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp
) {
    val initial = name.trim().firstOrNull()?.uppercase() ?: "E"
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(
                Brush.linearGradient(
                    listOf(accentColor, IndigoAccent, NeonViolet)
                )
            )
            .border(1.5.dp, Color.White.copy(alpha = 0.35f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = initial,
            style = MaterialTheme.typography.titleLarge.copy(
                fontFamily = OutfitFontFamily,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
        )
    }
}

@Composable
fun ShimmerPlaceholder(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 16.dp
) {
    val colors = LocalEldoraxColors.current
    val reduceMotion = LocalReduceMotion.current
    val infiniteTransition = rememberInfiniteTransition(label = "shimmer")
    val shift by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1000f,
        animationSpec = infiniteRepeatable(
            animation = tween(1350, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer_x"
    )
    val base = colors.cardElevated
    val highlight = colors.indigoAccent.copy(alpha = 0.25f)
    val brush = if (reduceMotion) {
        Brush.linearGradient(listOf(base, base))
    } else {
        Brush.linearGradient(
            colors = listOf(base, highlight, base),
            start = Offset(shift - 400f, 0f),
            end = Offset(shift, 300f)
        )
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadius))
            .background(brush)
    )
}

@Composable
fun AnimatedNumericRollup(
    targetValue: Int,
    modifier: Modifier = Modifier,
    style: androidx.compose.ui.text.TextStyle = MonoCounterStyle,
    suffix: String = ""
) {
    val reduceMotion = LocalReduceMotion.current
    val animatedInt by androidx.compose.animation.core.animateIntAsState(
        targetValue = targetValue,
        animationSpec = if (reduceMotion) tween(0) else spring(stiffness = Spring.StiffnessLow),
        label = "num_rollup"
    )
    Text(
        text = "$animatedInt$suffix",
        style = style,
        modifier = modifier
    )
}

@Composable
fun StaggeredReveal(
    index: Int,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val reduceMotion = LocalReduceMotion.current
    var visible by remember { mutableStateOf(reduceMotion) }
    LaunchedEffect(Unit) {
        if (!reduceMotion) {
            kotlinx.coroutines.delay((index * 55L).coerceAtMost(320L))
            visible = true
        }
    }
    val alpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(durationMillis = if (reduceMotion) 0 else 320),
        label = "stagger_alpha"
    )
    val offsetY by animateFloatAsState(
        targetValue = if (visible) 0f else 18f,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow),
        label = "stagger_y"
    )
    Box(
        modifier = modifier
            .graphicsLayer {
                this.alpha = alpha
                translationY = if (reduceMotion) 0f else offsetY
            }
    ) {
        content()
    }
}

@Composable
fun PulsingAuraRing(
    isActive: Boolean,
    color: Color,
    modifier: Modifier = Modifier,
    size: Dp = 88.dp
) {
    val reduceMotion = LocalReduceMotion.current
    if (!isActive || reduceMotion) return

    val infiniteTransition = rememberInfiniteTransition(label = "aura_ring")
    val scale by infiniteTransition.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.32f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "aura_scale"
    )
    val alpha by infiniteTransition.animateFloat(
        initialValue = 0.65f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "aura_alpha"
    )
    Box(
        modifier = modifier
            .size(size)
            .scale(scale)
            .border(2.5.dp, color.copy(alpha = alpha), CircleShape)
    )
}


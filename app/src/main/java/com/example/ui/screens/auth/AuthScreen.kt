package com.example.ui.screens.auth

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayCircleOutline
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.EldoraxLogoMark
import com.example.ui.components.EldoraxTextField
import com.example.ui.components.FrostedGlassCard
import com.example.ui.components.GradientPillButton
import com.example.ui.components.MidnightAmbientBackground
import com.example.ui.components.PasswordTextField
import com.example.ui.theme.*

@Composable
fun AuthScreen(
    viewModel: AuthViewModel,
    onReplayIntro: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = LocalEldoraxColors.current

    MidnightAmbientBackground(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(12.dp))
            EldoraxLogoMark(size = 64.dp)
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = buildAnnotatedString {
                    withStyle(SpanStyle(color = colors.textPrimary)) { append("Eldorax ") }
                    withStyle(
                        SpanStyle(brush = Brush.horizontalGradient(listOf(SkyCyan, ElectricBlue, NeonViolet)))
                    ) { append("Plus") }
                },
                style = MaterialTheme.typography.displayMedium
            )
            Text(
                text = "See. Sign. Connect.",
                style = MaterialTheme.typography.bodyMedium.copy(color = colors.textSecondary)
            )

            Spacer(modifier = Modifier.height(22.dp))

            // Banner for email confirmation or session expiry
            AnimatedVisibility(visible = !state.bannerMessage.isNullOrBlank()) {
                val accent = if (state.bannerIsPositive) colors.neonEmerald else colors.rewardAmber
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 520.dp)
                        .padding(bottom = 16.dp),
                    shape = RoundedCornerShape(16.dp),
                    color = accent.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.55f))
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (state.bannerIsPositive) Icons.Default.CheckCircle else Icons.Default.Info,
                            contentDescription = null,
                            tint = accent
                        )
                        Text(
                            text = state.bannerMessage.orEmpty(),
                            style = MaterialTheme.typography.bodyMedium.copy(color = colors.textPrimary)
                        )
                    }
                }
            }

            FrostedGlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp),
                cornerRadius = 24.dp
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    if (state.mode != AuthMode.FORGOT_PASSWORD) {
                        // Segmented tabs: Sign In | Create Account
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(colors.cardElevated)
                                .padding(4.dp)
                        ) {
                            AuthSegmentedTab(
                                label = "Sign In",
                                selected = state.mode == AuthMode.SIGN_IN,
                                onClick = { viewModel.setMode(AuthMode.SIGN_IN) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("tab_sign_in")
                            )
                            AuthSegmentedTab(
                                label = "Create Account",
                                selected = state.mode == AuthMode.CREATE_ACCOUNT,
                                onClick = { viewModel.setMode(AuthMode.CREATE_ACCOUNT) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("tab_create_account")
                            )
                        }
                    } else {
                        Text(
                            text = "Reset Password",
                            style = MaterialTheme.typography.headlineMedium.copy(color = colors.textPrimary)
                        )
                        Text(
                            text = "Enter your email address and we will send password reset instructions.",
                            style = MaterialTheme.typography.bodyMedium.copy(color = colors.textSecondary)
                        )
                    }

                    AnimatedVisibility(visible = state.mode == AuthMode.CREATE_ACCOUNT) {
                        EldoraxTextField(
                            value = state.displayName,
                            onValueChange = viewModel::onDisplayNameChanged,
                            label = "Full Name",
                            leadingIcon = Icons.Default.Person,
                            errorMessage = state.fieldErrors["displayName"],
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                            testTag = "input_display_name"
                        )
                    }

                    EldoraxTextField(
                        value = state.email,
                        onValueChange = viewModel::onEmailChanged,
                        label = "Email Address",
                        leadingIcon = Icons.Default.Email,
                        errorMessage = state.fieldErrors["email"],
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Email,
                            imeAction = if (state.mode == AuthMode.FORGOT_PASSWORD) ImeAction.Done else ImeAction.Next
                        ),
                        keyboardActions = KeyboardActions(
                            onDone = { if (state.mode == AuthMode.FORGOT_PASSWORD) viewModel.submit() }
                        ),
                        testTag = "input_email"
                    )

                    AnimatedVisibility(visible = state.mode != AuthMode.FORGOT_PASSWORD) {
                        PasswordTextField(
                            value = state.password,
                            onValueChange = viewModel::onPasswordChanged,
                            label = "Password",
                            leadingIcon = Icons.Default.Lock,
                            errorMessage = state.fieldErrors["password"],
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Password,
                                imeAction = ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(onDone = { viewModel.submit() }),
                            testTag = "input_password"
                        )
                    }

                    AnimatedVisibility(visible = !state.errorMessage.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = colors.errorCoral.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, colors.errorCoral.copy(alpha = 0.5f))
                        ) {
                            Text(
                                text = state.errorMessage.orEmpty(),
                                color = colors.errorCoral,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp)
                            )
                        }
                    }

                    GradientPillButton(
                        text = when (state.mode) {
                            AuthMode.SIGN_IN -> "Sign In"
                            AuthMode.CREATE_ACCOUNT -> "Create Account"
                            AuthMode.FORGOT_PASSWORD -> "Send Reset Link"
                        },
                        trailingIcon = Icons.AutoMirrored.Filled.ArrowForward,
                        isLoading = state.isLoading,
                        onClick = viewModel::submit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("auth_submit_button")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center
                    ) {
                        if (state.mode == AuthMode.FORGOT_PASSWORD) {
                            TextButton(
                                onClick = { viewModel.setMode(AuthMode.SIGN_IN) },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Text("Back to Sign In", color = colors.skyCyan)
                            }
                        } else {
                            TextButton(
                                onClick = { viewModel.setMode(AuthMode.FORGOT_PASSWORD) },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Text("Forgot Password?", color = colors.skyCyan)
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            TextButton(
                onClick = onReplayIntro,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("replay_intro_button")
            ) {
                Icon(
                    imageVector = Icons.Default.PlayCircleOutline,
                    contentDescription = null,
                    tint = colors.textSecondary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Replay App Intro",
                    style = MaterialTheme.typography.labelLarge.copy(color = colors.textSecondary),
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun AuthSegmentedTab(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalEldoraxColors.current
    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(11.dp))
            .background(
                if (selected) Brush.horizontalGradient(listOf(ElectricBlue, IndigoAccent))
                else Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(
                color = if (selected) Color.White else colors.textSecondary,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
            )
        )
    }
}

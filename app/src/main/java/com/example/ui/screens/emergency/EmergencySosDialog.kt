package com.example.ui.screens.emergency

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.BackHand
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.components.FrostedGlassCard
import com.example.ui.components.PulsingAuraRing
import com.example.ui.theme.*

@Composable
fun EmergencySosDialog(
    dialectShortCode: String,
    onDismiss: () -> Unit,
    onSpeakPhrase: (String) -> Unit,
    onSignPhrase: (String) -> Unit
) {
    val colors = LocalEldoraxColors.current
    val urgentCards = remember {
        listOf(
            "I am Deaf. Please look at me when speaking or use Eldorax Plus to type.",
            "I need urgent medical help right now.",
            "Please call an ambulance or emergency services immediately.",
            "Please contact a sign language interpreter or family member."
        )
    }
    var activeMessage by remember { mutableStateOf(urgentCards.first()) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xFF1A060B),
                            MidnightObsidian,
                            Color(0xFF0A0F24)
                        )
                    )
                )
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 14.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            PulsingAuraRing(isActive = true, color = ErrorCoral, size = 48.dp)
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(ErrorCoral),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.Warning, contentDescription = null, tint = Color.White)
                            }
                        }
                        Column {
                            Text(
                                text = "EMERGENCY SOS BRIDGE",
                                style = MonoGlossStyle.copy(color = ErrorCoral, fontSize = 13.sp)
                            )
                            Text(
                                text = "High-Contrast Deaf Alert Card · $dialectShortCode",
                                style = MaterialTheme.typography.bodySmall.copy(color = TextSecondaryDark)
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(SurfaceDarkElevated)
                            .testTag("sos_close_button")
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Close SOS", tint = Color.White)
                    }
                }

                // Giant readable billboard for hearing responders
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = Color.White,
                    border = BorderStroke(3.dp, ErrorCoral),
                    shadowElevation = 18.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.LocalHospital,
                            contentDescription = null,
                            tint = ErrorCoral,
                            modifier = Modifier.size(36.dp)
                        )
                        Text(
                            text = activeMessage,
                            style = MaterialTheme.typography.headlineLarge.copy(
                                fontFamily = OutfitFontFamily,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF0F172A),
                                lineHeight = 32.sp
                            ),
                            textAlign = TextAlign.Center
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = { onSpeakPhrase(activeMessage) },
                                colors = ButtonDefaults.buttonColors(containerColor = ErrorCoral),
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 50.dp)
                                    .testTag("sos_speak_button")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, tint = Color.White)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Speak Aloud", color = Color.White, fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = {
                                    onDismiss()
                                    onSignPhrase(activeMessage)
                                },
                                border = BorderStroke(1.5.dp, ElectricBlue),
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 50.dp)
                            ) {
                                Icon(Icons.Default.BackHand, contentDescription = null, tint = ElectricBlue)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Sign This", color = ElectricBlue, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                Text(
                    text = "Tap an urgent card to display & broadcast:",
                    style = MaterialTheme.typography.labelLarge.copy(color = TextSecondaryDark)
                )

                urgentCards.forEach { cardText ->
                    val selected = activeMessage == cardText
                    FrostedGlassCard(
                        onClick = {
                            activeMessage = cardText
                            onSpeakPhrase(cardText)
                        },
                        cornerRadius = 16.dp,
                        borderColor = if (selected) ErrorCoral else colors.cardBorder,
                        backgroundColor = if (selected) ErrorCoral.copy(alpha = 0.22f) else SurfaceDarkPrimary
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = cardText,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    color = Color.White,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                                ),
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                contentDescription = "Speak card",
                                tint = ErrorCoral
                            )
                        }
                    }
                }
            }
        }
    }
}

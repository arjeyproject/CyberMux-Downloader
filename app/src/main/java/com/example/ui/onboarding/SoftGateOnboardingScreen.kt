package com.example.ui.onboarding

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.domain.model.AppLanguage
import com.example.ui.components.CyberGlassCard
import com.example.ui.components.CyberGradientButton
import com.example.ui.components.CyberLottieBadge
import com.example.ui.components.CyberMuxMotion
import com.example.ui.components.CyberParticleBurst
import com.example.ui.components.TechnicalMetricText
import com.example.ui.components.animatedOrangeGlowBorder
import com.example.ui.theme.AmberGlow
import com.example.ui.theme.CyberOrange
import com.example.ui.theme.DeepEmber
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.SuccessEmerald
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun SoftGateOnboardingScreen(
    viewModel: OnboardingViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val isPersian = uiState.language == AppLanguage.PERSIAN

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.onHostResumed()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(uiState.showCelebration) {
        if (uiState.showCelebration) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .testTag("soft_gate_onboarding_screen")
    ) {
        // Animated Obsidian & Cyber Orange Mesh Aura Canvas
        ObsidianMeshAuraBackground(
            isVerifying = uiState.gateState is SoftGateState.Verifying,
            isUnlocked = uiState.gateState is SoftGateState.Unlocked
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top bar with Brand pill & Bilingual Language Switcher
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color(0xFF141418),
                    border = BorderStroke(1.dp, CyberOrange.copy(alpha = 0.35f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Bolt,
                            contentDescription = "CyberMux",
                            tint = CyberOrange,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "CyberMux",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }

                LanguageTogglePill(
                    current = uiState.language,
                    onSelect = viewModel::onLanguageSelected
                )
            }

            Spacer(modifier = Modifier.weight(1f, fill = true))
            Spacer(modifier = Modifier.height(24.dp))

            // Centered Glassmorphic Soft-Gate Card
            Box(
                modifier = Modifier
                    .widthIn(max = 460.dp)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                CyberGlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .animatedOrangeGlowBorder(
                            isActive = uiState.gateState is SoftGateState.Verifying ||
                                uiState.gateState is SoftGateState.Locked,
                            cornerRadius = 26.dp,
                            strokeWidth = 2.dp
                        ),
                    shape = RoundedCornerShape(26.dp),
                    containerColor = Color(0xE60D0D10),
                    borderColor = Color.Transparent,
                    contentPadding = PaddingValues(horizontal = 24.dp, vertical = 28.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // Animated 3D-style Pulsing Lock / Scanning / Lottie Unlock Hero
                        PulsingLockEmblem(
                            gateState = uiState.gateState,
                            scanProgress = uiState.scanProgress
                        )

                        Spacer(modifier = Modifier.height(22.dp))

                        // Title
                        Text(
                            text = when (uiState.gateState) {
                                is SoftGateState.Verifying ->
                                    if (isPersian) "در حال تأیید عضویت..." else "Verifying Subscription..."
                                is SoftGateState.Unlocked ->
                                    if (isPersian) "قفل با موفقیت باز شد!" else "Access Unlocked!"
                                else ->
                                    if (isPersian) "باز کردن قفل CyberMux" else "Unlock Unlimited Downloads"
                            },
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        // Subtitle
                        Text(
                            text = when (uiState.gateState) {
                                is SoftGateState.Verifying ->
                                    if (isPersian) {
                                        "در حال بررسی عضویت در کانال رسمی یوتیوب CyberMux..."
                                    } else {
                                        "Syncing with the official CyberMux YouTube community..."
                                    }
                                is SoftGateState.Unlocked ->
                                    if (isPersian) {
                                        "به CyberMux خوش آمدید! دانلود پرسرعت از بیش از ۱۰۰۰ سایت فعال شد."
                                    } else {
                                        "Welcome to CyberMux! High-speed downloads from 1,000+ sites are ready."
                                    }
                                else ->
                                    if (isPersian) {
                                        "برای فعال‌سازی رایگان و نامحدود موتور دانلود 4K، در کانال رسمی یوتیوب CyberMux عضو شوید."
                                    } else {
                                        "Join the official CyberMux YouTube channel to unlock unlimited 4K video & lossless audio downloads for free."
                                    }
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFFB2B2C0),
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(20.dp))

                        // YouTube Channel Preview Banner
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            color = Color(0xFF141419),
                            border = BorderStroke(1.dp, CyberOrange.copy(alpha = 0.28f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(46.dp)
                                        .clip(CircleShape)
                                        .background(
                                            Brush.linearGradient(listOf(Color(0xFFFF0033), CyberOrange))
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.PlayArrow,
                                        contentDescription = "YouTube Channel",
                                        tint = Color.White,
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = "CyberMux Official",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
                                        )
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Icon(
                                            imageVector = Icons.Rounded.Verified,
                                            contentDescription = "Verified",
                                            tint = CyberOrange,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(2.dp))
                                    TechnicalMetricText(
                                        text = "youtube.com/@cybermux",
                                        color = AmberGlow
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(22.dp))

                        // Verification Progress Bar OR Action Button
                        AnimatedContent(
                            targetState = uiState.gateState,
                            transitionSpec = {
                                (fadeIn(tween(240)) + scaleIn(initialScale = 0.94f)) togetherWith
                                    (fadeOut(tween(180)) + scaleOut(targetScale = 0.94f))
                            },
                            label = "gate_cta_transition"
                        ) { state ->
                            when (state) {
                                is SoftGateState.Verifying -> {
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        LinearProgressIndicator(
                                            progress = { uiState.scanProgress },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(8.dp)
                                                .clip(CircleShape)
                                                .testTag("soft_gate_verify_progress"),
                                            color = CyberOrange,
                                            trackColor = Color(0xFF22222B),
                                            strokeCap = StrokeCap.Round
                                        )
                                        Spacer(modifier = Modifier.height(10.dp))
                                        TechnicalMetricText(
                                            text = "${(uiState.scanProgress * 100).toInt()}% • SCANNING",
                                            color = AmberGlow
                                        )
                                    }
                                }

                                is SoftGateState.Unlocked -> {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(SuccessEmerald.copy(alpha = 0.16f))
                                            .padding(vertical = 14.dp, horizontal = 16.dp),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = "Unlocked",
                                            tint = SuccessEmerald,
                                            modifier = Modifier.size(22.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = if (isPersian) "ورود به داشبورد..." else "Entering Dashboard...",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = SuccessEmerald,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }

                                else -> {
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        AnimatedVisibility(
                                            visible = state is SoftGateState.AwaitingReturn && state.returnedTooEarly
                                        ) {
                                            Text(
                                                text = if (isPersian) {
                                                    "لطفاً دکمه سابسکرایب را در یوتیوب بزنید و سپس به برنامه برگردید."
                                                } else {
                                                    "Tap Subscribe on YouTube, then return here to unlock."
                                                },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = AmberGlow,
                                                textAlign = TextAlign.Center,
                                                modifier = Modifier.padding(bottom = 12.dp)
                                            )
                                        }

                                        CyberGradientButton(
                                            onClick = {
                                                val launched = launchCyberMuxYouTube(context)
                                                viewModel.onSubscribeClicked(launched)
                                            },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("subscribe_unlock_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.PlayArrow,
                                                contentDescription = null,
                                                tint = Color.Black,
                                                modifier = Modifier.size(22.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = if (isPersian) {
                                                    "سابسکرایب و باز کردن قفل"
                                                } else {
                                                    "Subscribe & Unlock"
                                                },
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = Color.Black
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Confetti / Particle burst overlay when unlocked
                CyberParticleBurst(
                    trigger = uiState.showCelebration,
                    modifier = Modifier.matchParentSize()
                )
            }

            Spacer(modifier = Modifier.height(24.dp))
            Spacer(modifier = Modifier.weight(1f, fill = true))

            Text(
                text = if (isPersian) {
                    "بدون نیاز به ورود حساب گوگل • فقط یک‌بار هنگام نصب"
                } else {
                    "No Google Sign-In required • One-time community unlock"
                },
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFF70707E),
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun PulsingLockEmblem(
    gateState: SoftGateState,
    scanProgress: Float
) {
    val infiniteTransition = rememberInfiniteTransition(label = "lock_pulse")
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_scale"
    )
    val radarAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1100, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "radar_angle"
    )

    val unlockRotation by animateFloatAsState(
        targetValue = if (gateState is SoftGateState.Unlocked) -12f else 0f,
        animationSpec = CyberMuxMotion.bouncySpring(),
        label = "unlock_rotation"
    )

    Box(
        modifier = Modifier.size(116.dp),
        contentAlignment = Alignment.Center
    ) {
        if (gateState is SoftGateState.Unlocked) {
            CyberLottieBadge(
                rawRes = R.raw.lottie_unlock_success,
                modifier = Modifier.size(116.dp),
                iterations = 1
            )
        } else {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val outerR = (size.minDimension / 2f) * pulse
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            CyberOrange.copy(alpha = 0.34f),
                            DeepEmber.copy(alpha = 0.08f),
                            Color.Transparent
                        ),
                        center = center,
                        radius = outerR
                    ),
                    radius = outerR,
                    center = center
                )

                if (gateState is SoftGateState.Verifying) {
                    // Neon orange radar sweep ring
                    val sweep = 110f + (scanProgress * 180f)
                    drawArc(
                        brush = Brush.sweepGradient(
                            colors = listOf(Color.Transparent, CyberOrange, AmberGlow)
                        ),
                        startAngle = radarAngle,
                        sweepAngle = sweep,
                        useCenter = false,
                        style = androidx.compose.ui.graphics.drawscope.Stroke(
                            width = 4.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    )
                }
            }

            Surface(
                modifier = Modifier
                    .size(76.dp)
                    .graphicsLayer {
                        scaleX = if (gateState is SoftGateState.Verifying) 1.04f else pulse
                        scaleY = if (gateState is SoftGateState.Verifying) 1.04f else pulse
                        rotationZ = unlockRotation
                    },
                shape = RoundedCornerShape(24.dp),
                color = Color(0xFF19120D),
                border = BorderStroke(
                    width = 1.5.dp,
                    brush = Brush.linearGradient(listOf(AmberGlow, CyberOrange, DeepEmber))
                )
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (gateState is SoftGateState.Verifying) {
                            Icons.Rounded.LockOpen
                        } else {
                            Icons.Rounded.Lock
                        },
                        contentDescription = "Lock Status",
                        tint = CyberOrange,
                        modifier = Modifier.size(36.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ObsidianMeshAuraBackground(
    isVerifying: Boolean,
    isUnlocked: Boolean
) {
    val infiniteTransition = rememberInfiniteTransition(label = "mesh_aura")
    val drift by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 9000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "aura_drift"
    )

    Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val primaryAccent = if (isUnlocked) SuccessEmerald else CyberOrange
        val secondaryAccent = if (isVerifying) AmberGlow else DeepEmber

        val orb1 = Offset(
            x = w * (0.28f + 0.12f * cos(drift)),
            y = h * (0.22f + 0.08f * sin(drift))
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    primaryAccent.copy(alpha = if (isVerifying) 0.34f else 0.24f),
                    Color.Transparent
                ),
                center = orb1,
                radius = w * 0.72f
            ),
            radius = w * 0.72f,
            center = orb1
        )

        val orb2 = Offset(
            x = w * (0.78f - 0.14f * sin(drift)),
            y = h * (0.76f + 0.09f * cos(drift))
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    secondaryAccent.copy(alpha = 0.20f),
                    Color.Transparent
                ),
                center = orb2,
                radius = w * 0.68f
            ),
            radius = w * 0.68f,
            center = orb2
        )
    }
}

@Composable
private fun LanguageTogglePill(
    current: AppLanguage,
    onSelect: (AppLanguage) -> Unit
) {
    Surface(
        shape = CircleShape,
        color = Color(0xFF141418),
        border = BorderStroke(1.dp, CyberOrange.copy(alpha = 0.25f))
    ) {
        Row(
            modifier = Modifier.padding(3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            listOf(AppLanguage.ENGLISH to "EN", AppLanguage.PERSIAN to "فا").forEach { (lang, label) ->
                val selected = current == lang
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(if (selected) CyberOrange else Color.Transparent)
                        .clickable { onSelect(lang) }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                        .testTag("onboarding_lang_${lang.tag}"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (selected) Color.Black else Color(0xFFB4B4C2)
                    )
                }
            }
        }
    }
}

private fun launchCyberMuxYouTube(context: Context): Boolean {
    val uri = Uri.parse(OnboardingViewModel.CYBERMUX_YOUTUBE_URL)
    val youtubeIntent = Intent(Intent.ACTION_VIEW, uri).apply {
        setPackage("com.google.android.youtube")
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    return try {
        context.startActivity(youtubeIntent)
        true
    } catch (_: ActivityNotFoundException) {
        val browserIntent = Intent(Intent.ACTION_VIEW, uri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(browserIntent)
            true
        } catch (_: ActivityNotFoundException) {
            false
        }
    }
}

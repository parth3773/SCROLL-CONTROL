package com.example.service

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ScrollControlApp
import com.example.domain.model.BlockReason
import com.example.domain.model.ThemeMode
import com.example.system.TimeUtils
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.ScrollControlTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class LockScreenActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val title = intent.getStringExtra(EXTRA_TITLE) ?: "Daily Limit Reached"
        val subtitle = intent.getStringExtra(EXTRA_SUBTITLE) ?: "This app is currently paused."
        val statSummary = intent.getStringExtra(EXTRA_STAT_SUMMARY) ?: ""
        val accentArgb = intent.getIntExtra(EXTRA_ACCENT_COLOR, 0xFFEF4444.toInt())
        val resetEpochMs = intent.getLongExtra(EXTRA_RESET_EPOCH_MS, 0L)
        val allowEmergencyUnlock = intent.getBooleanExtra(EXTRA_ALLOW_EMERGENCY_UNLOCK, false)

        setContent {
            ScrollControlTheme(themeMode = ThemeMode.DARK) {
                BackHandler {
                    navigateHome()
                }
                LockOverlayContent(
                    title = title,
                    subtitle = subtitle,
                    statSummary = statSummary,
                    accentColor = Color(accentArgb),
                    resetEpochMs = resetEpochMs,
                    allowEmergencyUnlock = allowEmergencyUnlock,
                    onGoHome = { navigateHome() },
                    onEmergencyUnlock = {
                        val app = applicationContext as? ScrollControlApp
                        if (app != null) {
                            app.applicationScope.launch {
                                app.repository.stopFocusSession(wasEmergencyUnlocked = true)
                            }
                        }
                        finish()
                    }
                )
            }
        }
    }

    private fun navigateHome() {
        val homeIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_HOME)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        startActivity(homeIntent)
        finish()
    }

    companion object {
        private const val EXTRA_TITLE = "extra_title"
        private const val EXTRA_SUBTITLE = "extra_subtitle"
        private const val EXTRA_STAT_SUMMARY = "extra_stat_summary"
        private const val EXTRA_ACCENT_COLOR = "extra_accent_color"
        private const val EXTRA_RESET_EPOCH_MS = "extra_reset_epoch_ms"
        private const val EXTRA_ALLOW_EMERGENCY_UNLOCK = "extra_allow_emergency_unlock"

        fun createIntent(context: Context, reason: BlockReason): Intent {
            val (title, subtitle, stat, accent, resetAt, emergency) = when (reason) {
                is BlockReason.CategoryLimitReached -> LockPayload(
                    title = "${reason.category.displayName} Limit Reached",
                    subtitle = "You reached your daily ${reason.category.displayName} allowance. Take a mindful break.",
                    stat = "${reason.currentCount} / ${reason.limit} ${reason.category.unitLabel} today",
                    accentColor = reason.category.color.toArgb(),
                    resetEpochMs = System.currentTimeMillis() + TimeUtils.millisUntilMidnight(),
                    allowEmergencyUnlock = false
                )
                is BlockReason.AppDailyLimitReached -> LockPayload(
                    title = "${reason.appName} Locked",
                    subtitle = "You reached your daily time limit for ${reason.appName}.",
                    stat = "${reason.usedMinutes}m / ${reason.limitMinutes}m used today",
                    accentColor = 0xFFEF4444.toInt(),
                    resetEpochMs = System.currentTimeMillis() + TimeUtils.millisUntilMidnight(),
                    allowEmergencyUnlock = false
                )
                is BlockReason.AppOutsideSchedule -> LockPayload(
                    title = "${reason.appName} Outside Schedule",
                    subtitle = "${reason.appName} is only allowed during ${reason.allowedWindowText}.",
                    stat = "Allowed window: ${reason.allowedWindowText}",
                    accentColor = 0xFF06B6D4.toInt(),
                    resetEpochMs = System.currentTimeMillis() + TimeUtils.millisUntilMidnight(),
                    allowEmergencyUnlock = false
                )
                is BlockReason.FocusModeBlocked -> LockPayload(
                    title = "${reason.focusModeName} Active",
                    subtitle = "${reason.appName} is paused while you focus.",
                    stat = "Stay present — session unlocks when timer finishes.",
                    accentColor = 0xFF10B981.toInt(),
                    resetEpochMs = reason.endsAtMillis,
                    allowEmergencyUnlock = true
                )
            }

            return Intent(context, LockScreenActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra(EXTRA_TITLE, title)
                putExtra(EXTRA_SUBTITLE, subtitle)
                putExtra(EXTRA_STAT_SUMMARY, stat)
                putExtra(EXTRA_ACCENT_COLOR, accent)
                putExtra(EXTRA_RESET_EPOCH_MS, resetAt)
                putExtra(EXTRA_ALLOW_EMERGENCY_UNLOCK, emergency)
            }
        }

        private data class LockPayload(
            val title: String,
            val subtitle: String,
            val stat: String,
            val accentColor: Int,
            val resetEpochMs: Long,
            val allowEmergencyUnlock: Boolean
        )
    }
}

@Composable
private fun LockOverlayContent(
    title: String,
    subtitle: String,
    statSummary: String,
    accentColor: Color,
    resetEpochMs: Long,
    allowEmergencyUnlock: Boolean,
    onGoHome: () -> Unit,
    onEmergencyUnlock: () -> Unit
) {
    var remainingMs by remember(resetEpochMs) {
        mutableLongStateOf((resetEpochMs - System.currentTimeMillis()).coerceAtLeast(0L))
    }
    var emergencyStepActive by remember { mutableStateOf(false) }
    var reflectionSeconds by remember { mutableIntStateOf(10) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(resetEpochMs) {
        while (true) {
            remainingMs = (resetEpochMs - System.currentTimeMillis()).coerceAtLeast(0L)
            delay(1000L)
        }
    }

    LaunchedEffect(emergencyStepActive) {
        if (emergencyStepActive) {
            reflectionSeconds = 10
            while (reflectionSeconds > 0) {
                delay(1000L)
                reflectionSeconds--
            }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            accentColor.copy(alpha = 0.22f),
                            MaterialTheme.colorScheme.background,
                            MaterialTheme.colorScheme.background
                        )
                    )
                )
                .padding(innerPadding)
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier.widthIn(max = 520.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(88.dp)
                        .clip(CircleShape)
                        .background(accentColor.copy(alpha = 0.16f))
                        .border(2.dp, accentColor.copy(alpha = 0.6f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = "Locked",
                        tint = accentColor,
                        modifier = Modifier.size(40.dp)
                    )
                }

                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (statSummary.isNotBlank()) {
                            Surface(
                                color = accentColor.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(
                                    text = statSummary,
                                    color = accentColor,
                                    style = MaterialTheme.typography.labelLarge,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Timer,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = if (allowEmergencyUnlock) "Unlocks in" else "Daily reset in",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Text(
                            text = TimeUtils.formatCountdownMillis(remainingMs),
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 34.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                Button(
                    onClick = onGoHome,
                    colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .testTag("lock_go_home_button")
                ) {
                    Icon(Icons.Rounded.Home, contentDescription = null)
                    Spacer(Modifier.size(8.dp))
                    Text("Return to Home", style = MaterialTheme.typography.titleMedium)
                }

                if (allowEmergencyUnlock) {
                    if (!emergencyStepActive) {
                        OutlinedButton(
                            onClick = { emergencyStepActive = true },
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("emergency_unlock_request_button")
                        ) {
                            Icon(Icons.Rounded.LockOpen, contentDescription = null)
                            Spacer(Modifier.size(8.dp))
                            Text("Emergency Unlock")
                        }
                    } else {
                        AnimatedVisibility(visible = true) {
                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                                ),
                                shape = RoundedCornerShape(20.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = if (reflectionSeconds > 0) {
                                            "Take a breath ($reflectionSeconds s)... Are you sure you want to end your focus session early?"
                                        } else {
                                            "Confirm Emergency Unlock"
                                        },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    LinearProgressIndicator(
                                        progress = { (10 - reflectionSeconds) / 10f },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        OutlinedButton(
                                            onClick = { emergencyStepActive = false },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text("Stay Focused")
                                        }
                                        Button(
                                            onClick = { scope.launch { onEmergencyUnlock() } },
                                            enabled = reflectionSeconds == 0,
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = MaterialTheme.colorScheme.error
                                            ),
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("emergency_unlock_confirm_button")
                                        ) {
                                            Text("Unlock Now")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Text(
                    text = "Enforced locally via Scroll Control AI Accessibility Protection.",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

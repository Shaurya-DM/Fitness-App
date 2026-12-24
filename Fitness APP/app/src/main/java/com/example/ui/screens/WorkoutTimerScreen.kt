package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.DateUtils
import com.example.data.WorkoutCategory
import com.example.data.WorkoutTemplate
import com.example.ui.theme.Obsidian
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.SolarCoral
import com.example.ui.theme.TimerDisplayStyle
import com.example.ui.theme.VoltLime
import kotlinx.coroutines.delay
import kotlin.math.max

private enum class TimerMode(val label: String) {
    STOPWATCH("Stopwatch"),
    INTERVALS("HIIT"),
}

private enum class IntervalPhase(val label: String) {
    WORK("WORK"),
    REST("REST"),
    COMPLETE("DONE"),
}

@Composable
fun WorkoutTimerScreen(
    template: WorkoutTemplate?,
    onBack: () -> Unit,
    onFinishAndLog: (title: String, category: WorkoutCategory, durationMinutes: Int, caloriesBurned: Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)

    val haptics = LocalHapticFeedback.current
    var mode by remember { mutableStateOf(if (template != null) TimerMode.INTERVALS else TimerMode.STOPWATCH) }
    var running by remember { mutableStateOf(false) }

    // Stopwatch state
    var elapsedSec by remember { mutableLongStateOf(0L) }

    // HIIT Interval state
    var workDurationSec by remember { mutableIntStateOf(template?.defaultWorkSec ?: 45) }
    var restDurationSec by remember { mutableIntStateOf(template?.defaultRestSec ?: 15) }
    var totalRounds by remember { mutableIntStateOf(template?.defaultRounds ?: 8) }
    var currentRound by remember { mutableIntStateOf(1) }
    var phase by remember { mutableStateOf(IntervalPhase.WORK) }
    var remainingSec by remember { mutableIntStateOf(workDurationSec) }
    var intervalTotalElapsedSec by remember { mutableLongStateOf(0L) }

    LaunchedEffect(running, mode, phase, currentRound, workDurationSec, restDurationSec, totalRounds) {
        while (running) {
            delay(1000L)
            if (mode == TimerMode.STOPWATCH) {
                elapsedSec++
            } else {
                if (phase == IntervalPhase.COMPLETE) {
                    running = false
                    break
                }
                intervalTotalElapsedSec++
                if (remainingSec > 1) {
                    remainingSec--
                } else {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    if (phase == IntervalPhase.WORK) {
                        if (currentRound >= totalRounds) {
                            phase = IntervalPhase.COMPLETE
                            remainingSec = 0
                            running = false
                        } else {
                            phase = IntervalPhase.REST
                            remainingSec = restDurationSec
                        }
                    } else {
                        currentRound++
                        phase = IntervalPhase.WORK
                        remainingSec = workDurationSec
                    }
                }
            }
        }
    }

    val arcProgressTarget = when (mode) {
        TimerMode.STOPWATCH -> (elapsedSec % 60L) / 60f
        TimerMode.INTERVALS -> when (phase) {
            IntervalPhase.WORK -> remainingSec.toFloat() / max(1, workDurationSec)
            IntervalPhase.REST -> remainingSec.toFloat() / max(1, restDurationSec)
            IntervalPhase.COMPLETE -> 1f
        }
    }
    val arcProgress by animateFloatAsState(
        targetValue = arcProgressTarget.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 320),
        label = "timerArc",
    )

    val phaseColor = when {
        mode == TimerMode.STOPWATCH -> VoltLime
        phase == IntervalPhase.WORK -> VoltLime
        phase == IntervalPhase.REST -> SolarCoral
        else -> Color(0xFF4CA6F8)
    }

    val totalSessionSeconds = if (mode == TimerMode.STOPWATCH) elapsedSec else intervalTotalElapsedSec
    val sessionCategory = template?.category ?: if (mode == TimerMode.INTERVALS) WorkoutCategory.HIIT else WorkoutCategory.STRENGTH
    val sessionTitle = template?.title ?: if (mode == TimerMode.INTERVALS) "HIIT Interval Session" else "Timed Workout"

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Obsidian)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 560.dp)
                .padding(horizontal = 24.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Top bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("timer_back_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back),
                        tint = Color.White,
                    )
                }
                Text(
                    text = sessionTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    maxLines = 1,
                )
                Spacer(modifier = Modifier.size(48.dp))
            }

            // Mode selector
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                TimerMode.entries.forEachIndexed { index, item ->
                    SegmentedButton(
                        selected = mode == item,
                        onClick = {
                            if (!running) {
                                mode = item
                            }
                        },
                        shape = SegmentedButtonDefaults.itemShape(index, TimerMode.entries.size),
                        colors = SegmentedButtonDefaults.colors(
                            activeContainerColor = VoltLime,
                            activeContentColor = Obsidian,
                            inactiveContainerColor = ObsidianElevated,
                            inactiveContentColor = Color.White.copy(alpha = 0.78f),
                            activeBorderColor = VoltLime,
                            inactiveBorderColor = Color.White.copy(alpha = 0.16f),
                        ),
                    ) {
                        Text(item.label)
                    }
                }
            }

            // Center Circular Gauge
            Box(
                modifier = Modifier.size(276.dp),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val stroke = 16.dp.toPx()
                    drawArc(
                        color = Color.White.copy(alpha = 0.1f),
                        startAngle = -90f,
                        sweepAngle = 360f,
                        useCenter = false,
                        style = Stroke(width = stroke, cap = StrokeCap.Round),
                    )
                    drawArc(
                        color = phaseColor,
                        startAngle = -90f,
                        sweepAngle = arcProgress * 360f,
                        useCenter = false,
                        style = Stroke(width = stroke, cap = StrokeCap.Round),
                    )
                }
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(100.dp),
                        color = phaseColor.copy(alpha = 0.18f),
                    ) {
                        Text(
                            text = if (mode == TimerMode.STOPWATCH) {
                                if (running) "ACTIVE" else "READY"
                            } else {
                                "${phase.label} • ROUND $currentRound/$totalRounds"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = phaseColor,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                        )
                    }
                    Text(
                        text = DateUtils.formatTimer(
                            if (mode == TimerMode.STOPWATCH) elapsedSec else remainingSec.toLong()
                        ),
                        style = TimerDisplayStyle,
                        color = Color.White,
                    )
                    Text(
                        text = "Total ${DateUtils.formatTimer(totalSessionSeconds)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.65f),
                    )
                }
            }

            // HIIT Interval Adjusters (visible when paused in HIIT mode)
            if (mode == TimerMode.INTERVALS) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    IntervalSettingPill(
                        label = "WORK",
                        valueText = "${workDurationSec}s",
                        enabled = !running,
                        onMinus = {
                            workDurationSec = (workDurationSec - 5).coerceAtLeast(10)
                            if (phase == IntervalPhase.WORK) remainingSec = workDurationSec
                        },
                        onPlus = {
                            workDurationSec = (workDurationSec + 5).coerceAtMost(180)
                            if (phase == IntervalPhase.WORK) remainingSec = workDurationSec
                        },
                        modifier = Modifier.weight(1f),
                    )
                    IntervalSettingPill(
                        label = "REST",
                        valueText = "${restDurationSec}s",
                        enabled = !running,
                        onMinus = {
                            restDurationSec = (restDurationSec - 5).coerceAtLeast(5)
                            if (phase == IntervalPhase.REST) remainingSec = restDurationSec
                        },
                        onPlus = {
                            restDurationSec = (restDurationSec + 5).coerceAtMost(120)
                            if (phase == IntervalPhase.REST) remainingSec = restDurationSec
                        },
                        modifier = Modifier.weight(1f),
                    )
                    IntervalSettingPill(
                        label = "ROUNDS",
                        valueText = "$totalRounds",
                        enabled = !running,
                        onMinus = { totalRounds = (totalRounds - 1).coerceAtLeast(1) },
                        onPlus = { totalRounds = (totalRounds + 1).coerceAtMost(30) },
                        modifier = Modifier.weight(1f),
                    )
                }
            } else {
                Spacer(modifier = Modifier.height(64.dp))
            }

            // Primary Controls
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = ObsidianElevated,
                        modifier = Modifier.size(56.dp),
                    ) {
                        IconButton(
                            onClick = {
                                running = false
                                elapsedSec = 0L
                                intervalTotalElapsedSec = 0L
                                currentRound = 1
                                phase = IntervalPhase.WORK
                                remainingSec = workDurationSec
                            },
                            modifier = Modifier.testTag("timer_reset_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = "Reset timer",
                                tint = Color.White,
                            )
                        }
                    }

                    Surface(
                        shape = CircleShape,
                        color = phaseColor,
                        modifier = Modifier.size(80.dp),
                    ) {
                        IconButton(
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                if (mode == TimerMode.INTERVALS && phase == IntervalPhase.COMPLETE) {
                                    currentRound = 1
                                    phase = IntervalPhase.WORK
                                    remainingSec = workDurationSec
                                    running = true
                                } else {
                                    running = !running
                                }
                            },
                            modifier = Modifier.testTag("timer_play_pause_button"),
                        ) {
                            Icon(
                                imageVector = if (running) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (running) "Pause timer" else "Start timer",
                                tint = Obsidian,
                                modifier = Modifier.size(40.dp),
                            )
                        }
                    }

                    Spacer(modifier = Modifier.size(56.dp))
                }

                Button(
                    onClick = {
                        running = false
                        val minutes = max(1, ((totalSessionSeconds + 30L) / 60L).toInt())
                        val estCals = template?.estimatedCalories?.takeIf { totalSessionSeconds >= (template.durationMinutes * 30L) }
                            ?: DateUtils.estimateCalories(sessionCategory, minutes)
                        onFinishAndLog(sessionTitle, sessionCategory, minutes, estCals)
                    },
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White,
                        contentColor = Obsidian,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("finish_and_log_button"),
                ) {
                    Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Finish & Log Session", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun IntervalSettingPill(
    label: String,
    valueText: String,
    enabled: Boolean,
    onMinus: () -> Unit,
    onPlus: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = ObsidianElevated,
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.6f),
            )
            Text(
                text = valueText,
                style = MaterialTheme.typography.titleMedium,
                color = Color.White,
            )
            Row {
                IconButton(onClick = onMinus, enabled = enabled) {
                    Text(
                        text = "−",
                        style = MaterialTheme.typography.titleLarge,
                        color = if (enabled) VoltLime else Color.White.copy(alpha = 0.3f),
                    )
                }
                IconButton(onClick = onPlus, enabled = enabled) {
                    Text(
                        text = "+",
                        style = MaterialTheme.typography.titleLarge,
                        color = if (enabled) VoltLime else Color.White.copy(alpha = 0.3f),
                    )
                }
            }
        }
    }
}

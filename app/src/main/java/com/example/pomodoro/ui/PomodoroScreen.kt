package com.example.pomodoro.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.pomodoro.model.PomodoroSettings
import com.example.pomodoro.model.PomodoroUiState
import com.example.pomodoro.model.TimerPhase
import com.example.pomodoro.ui.theme.phaseColorsFor

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PomodoroScreen(
    uiState: PomodoroUiState,
    onToggleStartPause: () -> Unit,
    onReset: () -> Unit,
    onSkip: () -> Unit,
    onSelectPhase: (TimerPhase) -> Unit,
    onUpdateSettings: (PomodoroSettings) -> Unit
) {
    var showSettings by remember { mutableStateOf(false) }

    val targetColors = phaseColorsFor(uiState.phase)
    val accentColor by animateColorAsState(
        targetValue = targetColors.accent,
        animationSpec = tween(durationMillis = 400),
        label = "accentColor"
    )
    val containerColor by animateColorAsState(
        targetValue = targetColors.container,
        animationSpec = tween(durationMillis = 400),
        label = "containerColor"
    )

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = "番茄鐘",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                    )
                },
                actions = {
                    IconButton(onClick = { showSettings = true }) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = "設定"
                        )
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Phase selector
            PhaseSelector(
                selectedPhase = uiState.phase,
                accentColor = accentColor,
                containerColor = containerColor,
                onSelectPhase = onSelectPhase
            )

            // Circular timer dial
            Column(
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                TimerDial(
                    progress = uiState.progress,
                    formattedTime = uiState.formattedTime,
                    phase = uiState.phase,
                    accentColor = accentColor,
                    trackColor = containerColor
                )

                Spacer(modifier = Modifier.height(24.dp))

                // Cycle indicator dots & completed count
                CycleStatusCard(
                    completedInCycle = uiState.completedInCurrentCycle,
                    totalCycles = uiState.settings.cyclesBeforeLongBreak,
                    totalCompleted = uiState.completedFocusSessions,
                    accentColor = accentColor,
                    containerColor = containerColor
                )
            }

            // Playback controls
            ControlButtons(
                isRunning = uiState.isRunning,
                accentColor = accentColor,
                onAccentColor = targetColors.onAccent,
                containerColor = containerColor,
                onToggleStartPause = onToggleStartPause,
                onReset = onReset,
                onSkip = onSkip
            )
        }
    }

    if (showSettings) {
        SettingsBottomSheet(
            settings = uiState.settings,
            onUpdateSettings = onUpdateSettings,
            onDismiss = { showSettings = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PhaseSelector(
    selectedPhase: TimerPhase,
    accentColor: Color,
    containerColor: Color,
    onSelectPhase: (TimerPhase) -> Unit
) {
    val phases = TimerPhase.entries
    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        phases.forEachIndexed { index, phase ->
            SegmentedButton(
                shape = SegmentedButtonDefaults.itemShape(index = index, count = phases.size),
                onClick = { onSelectPhase(phase) },
                selected = selectedPhase == phase,
                colors = SegmentedButtonDefaults.colors(
                    activeContainerColor = containerColor,
                    activeContentColor = accentColor,
                    activeBorderColor = accentColor.copy(alpha = 0.4f)
                ),
                label = {
                    Text(
                        text = phase.label,
                        fontWeight = if (selectedPhase == phase) FontWeight.SemiBold else FontWeight.Normal
                    )
                }
            )
        }
    }
}

@Composable
private fun TimerDial(
    progress: Float,
    formattedTime: String,
    phase: TimerPhase,
    accentColor: Color,
    trackColor: Color
) {
    val animatedProgress by animateFloatAsState(
        targetValue = progress,
        animationSpec = tween(durationMillis = 200),
        label = "timerProgress"
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.size(280.dp)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokeWidth = 16.dp.toPx()
            val diameter = size.minDimension - strokeWidth
            val topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f)
            val arcSize = Size(diameter, diameter)

            drawArc(
                color = trackColor,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )

            drawArc(
                color = accentColor,
                startAngle = -90f,
                sweepAngle = 360f * animatedProgress,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 24.dp)
        ) {
            Text(
                text = formattedTime,
                style = MaterialTheme.typography.displayLarge.copy(
                    fontSize = 60.sp,
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum"
                ),
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = phase.subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun CycleStatusCard(
    completedInCycle: Int,
    totalCycles: Int,
    totalCompleted: Int,
    accentColor: Color,
    containerColor: Color
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(totalCycles.coerceAtLeast(1)) { index ->
                    val filled = index < completedInCycle
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(if (filled) accentColor else containerColor)
                    )
                }
            }

            Text(
                text = "已完成 $totalCompleted 顆番茄",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ControlButtons(
    isRunning: Boolean,
    accentColor: Color,
    onAccentColor: Color,
    containerColor: Color,
    onToggleStartPause: () -> Unit,
    onReset: () -> Unit,
    onSkip: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 16.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        FilledTonalIconButton(
            onClick = onReset,
            modifier = Modifier.size(56.dp),
            colors = IconButtonDefaults.filledTonalIconButtonColors(
                containerColor = containerColor,
                contentColor = accentColor
            )
        ) {
            Icon(
                imageVector = Icons.Rounded.Refresh,
                contentDescription = "重設"
            )
        }

        Spacer(modifier = Modifier.width(24.dp))

        FilledIconButton(
            onClick = onToggleStartPause,
            modifier = Modifier.size(80.dp),
            colors = IconButtonDefaults.filledIconButtonColors(
                containerColor = accentColor,
                contentColor = onAccentColor
            )
        ) {
            Icon(
                imageVector = if (isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                contentDescription = if (isRunning) "暫停" else "開始",
                modifier = Modifier.size(40.dp)
            )
        }

        Spacer(modifier = Modifier.width(24.dp))

        FilledTonalIconButton(
            onClick = onSkip,
            modifier = Modifier.size(56.dp),
            colors = IconButtonDefaults.filledTonalIconButtonColors(
                containerColor = containerColor,
                contentColor = accentColor
            )
        ) {
            Icon(
                imageVector = Icons.Rounded.SkipNext,
                contentDescription = "跳至下一階段"
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SettingsBottomSheet(
    settings: PomodoroSettings,
    onUpdateSettings: (PomodoroSettings) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "計時設定",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
            )

            StepperRow(
                label = "專注時間（分鐘）",
                value = settings.focusMinutes,
                min = 1,
                max = 120,
                onValueChange = { onUpdateSettings(settings.copy(focusMinutes = it)) }
            )

            StepperRow(
                label = "短休息時間（分鐘）",
                value = settings.shortBreakMinutes,
                min = 1,
                max = 60,
                onValueChange = { onUpdateSettings(settings.copy(shortBreakMinutes = it)) }
            )

            StepperRow(
                label = "長休息時間（分鐘）",
                value = settings.longBreakMinutes,
                min = 1,
                max = 90,
                onValueChange = { onUpdateSettings(settings.copy(longBreakMinutes = it)) }
            )

            StepperRow(
                label = "長休息間隔（番茄數）",
                value = settings.cyclesBeforeLongBreak,
                min = 1,
                max = 10,
                onValueChange = { onUpdateSettings(settings.copy(cyclesBeforeLongBreak = it)) }
            )

            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

            ToggleRow(
                label = "自動開始下一階段",
                checked = settings.autoStartNextPhase,
                onCheckedChange = { onUpdateSettings(settings.copy(autoStartNextPhase = it)) }
            )

            ToggleRow(
                label = "結束提示音效",
                checked = settings.soundEnabled,
                onCheckedChange = { onUpdateSettings(settings.copy(soundEnabled = it)) }
            )

            ToggleRow(
                label = "結束震動提醒",
                checked = settings.vibrationEnabled,
                onCheckedChange = { onUpdateSettings(settings.copy(vibrationEnabled = it)) }
            )
        }
    }
}

@Composable
private fun StepperRow(
    label: String,
    value: Int,
    min: Int,
    max: Int,
    onValueChange: (Int) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyLarge)
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = { if (value > min) onValueChange(value - 1) },
                enabled = value > min
            ) {
                Icon(Icons.Rounded.Remove, contentDescription = "減少")
            }
            Text(
                text = value.toString(),
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontFeatureSettings = "tnum"
                ),
                modifier = Modifier.width(36.dp),
                textAlign = TextAlign.Center
            )
            IconButton(
                onClick = { if (value < max) onValueChange(value + 1) },
                enabled = value < max
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "增加")
            }
        }
    }
}

@Composable
private fun ToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyLarge)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

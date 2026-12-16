package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.geometry.AutoCandidate
import com.example.geometry.MirrorShotSolution
import com.example.geometry.PocketId
import com.example.geometry.RailId
import com.example.geometry.ShotMode
import com.example.geometry.ShotWarning
import com.example.ui.SelectedBall
import com.example.ui.theme.CueIceBlue
import com.example.ui.theme.LaserEmerald
import com.example.ui.theme.ShotAlertCoral
import com.example.ui.theme.TournamentGold
import kotlin.math.roundToInt

@Composable
fun ShotTelemetrySection(
    solution: MirrorShotSolution,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // Primary Bounce Readout Row
        if (solution.bounces.isEmpty()) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                shape = MaterialTheme.shapes.small,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = "Direct shot (0 rails). Tap TOP, BOT, L, or R below to calculate mirror bounces.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                )
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                solution.bounces.forEach { bounce ->
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = MaterialTheme.shapes.small,
                        border = BorderStroke(1.dp, TournamentGold.copy(alpha = 0.45f)),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Surface(
                                color = TournamentGold,
                                shape = CircleShape,
                                modifier = Modifier.size(20.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "${bounce.index}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSecondary,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                            Column {
                                Text(
                                    text = "${bounce.rail.label.uppercase()}  ◆ ${"%.2f".format(bounce.diamond)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = "(${bounce.point.x.roundToInt()}, ${bounce.point.y.roundToInt()})",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Compact Metrics Strip
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            MetricPill(
                label = "CUT",
                value = "${"%.1f".format(solution.cutAngleDeg)}°",
                accent = if (solution.cutAngleDeg > 80.0) ShotAlertCoral else LaserEmerald,
                modifier = Modifier.weight(1f),
            )
            MetricPill(
                label = "GHOST",
                value = "${solution.ghostBall.x.roundToInt()},${solution.ghostBall.y.roundToInt()}",
                accent = CueIceBlue,
                modifier = Modifier.weight(1.15f),
            )
            MetricPill(
                label = "POCKET",
                value = solution.pocket.label,
                accent = TournamentGold,
                modifier = Modifier.weight(0.85f),
            )
        }

        // Actionable Warning Banner (if geometry flags an issue)
        val primaryWarning = solution.warnings.firstOrNull { it != ShotWarning.NO_RAILS }
        AnimatedVisibility(visible = primaryWarning != null) {
            primaryWarning?.let { warning ->
                val message = when (warning) {
                    ShotWarning.SEQUENCE_MISMATCH ->
                        "Ray hits a different rail before completing this sequence. Try Auto Best."
                    ShotWarning.SEVERE_CUT_ANGLE ->
                        "Extreme cut (${"%.0f".format(solution.cutAngleDeg)}°)—almost impossible without throw."
                    ShotWarning.GHOST_OUT_OF_BOUNDS ->
                        "Ghost ball clips behind a rail—reposition object ball or pick another pocket."
                    ShotWarning.PATH_OBSTRUCTED ->
                        "Cue ball clips the object ball before reaching the target line."
                    ShotWarning.NO_RAILS -> ""
                }
                if (message.isNotEmpty()) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = MaterialTheme.shapes.small,
                        border = BorderStroke(1.dp, ShotAlertCoral.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.WarningAmber,
                                contentDescription = null,
                                tint = ShotAlertCoral,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = message,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricPill(
    label: String,
    value: String,
    accent: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = MaterialTheme.shapes.small,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelMedium,
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun ShotControlsPanel(
    mode: ShotMode,
    pocket: PocketId,
    rails: List<RailId>,
    selectedBall: SelectedBall,
    cueBallLabel: String,
    objectBallLabel: String,
    autoCandidates: List<AutoCandidate>,
    onSelectPocket: (PocketId) -> Unit,
    onAddRail: (RailId) -> Unit,
    onUndoRail: () -> Unit,
    onClearRails: () -> Unit,
    onSetRails: (List<RailId>) -> Unit,
    onApplyBest: () -> Unit,
    onSelectBall: (SelectedBall) -> Unit,
    onNudge: (Double, Double) -> Unit,
    modifier: Modifier = Modifier,
) {
    var showNudgePad by remember { mutableStateOf(false) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Rail Sequence Header + Auto Best
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f),
            ) {
                Text(
                    text = if (mode == ShotMode.BANK) "BANK RAILS" else "KICK RAILS",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (rails.isNotEmpty()) {
                    Text(
                        text = rails.joinToString(" → ") { it.shortLabel },
                        style = MaterialTheme.typography.labelMedium,
                        color = LaserEmerald,
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                if (autoCandidates.isNotEmpty()) {
                    FilledTonalButton(
                        onClick = onApplyBest,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.primary,
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("auto_best_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Auto Best",
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }
                IconButton(
                    onClick = onUndoRail,
                    enabled = rails.isNotEmpty(),
                    modifier = Modifier.testTag("undo_rail_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Undo,
                        contentDescription = "Undo last rail",
                        modifier = Modifier.size(20.dp),
                    )
                }
                IconButton(
                    onClick = onClearRails,
                    enabled = rails.isNotEmpty(),
                    modifier = Modifier.testTag("clear_rails_button"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Clear,
                        contentDescription = "Clear rails",
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }

        // 4 Rail Add Buttons
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            RailId.entries.forEach { rail ->
                val count = rails.count { it == rail }
                val isLast = rails.lastOrNull() == rail
                OutlinedButton(
                    onClick = { onAddRail(rail) },
                    enabled = rails.size < 3 && !isLast,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 10.dp),
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (count > 0) LaserEmerald.copy(alpha = 0.7f) else MaterialTheme.colorScheme.outline,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("rail_button_${rail.name.lowercase()}"),
                ) {
                    Text(
                        text = if (count > 0) "+${rail.label} ($count)" else "+${rail.label}",
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                    )
                }
            }
        }

        // Suggested Valid Mirror Paths
        if (autoCandidates.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "LINES",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                autoCandidates.forEach { candidate ->
                    val isCurrent = candidate.rails == rails
                    Surface(
                        onClick = { onSetRails(candidate.rails) },
                        color = if (isCurrent) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surface
                        },
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(
                            1.dp,
                            if (isCurrent) LaserEmerald else MaterialTheme.colorScheme.outlineVariant,
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("candidate_${candidate.rails.joinToString("_") { it.shortLabel }}"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = candidate.rails.joinToString("→") { it.shortLabel },
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isCurrent) LaserEmerald else MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "${candidate.solution.cutAngleDeg.roundToInt()}°",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }

        // Pocket Picker + Precision Nudge Toggle Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            PocketId.entries.forEach { p ->
                val isSelected = p == pocket
                Surface(
                    onClick = { onSelectPocket(p) },
                    color = if (isSelected) {
                        MaterialTheme.colorScheme.secondaryContainer
                    } else {
                        MaterialTheme.colorScheme.surface
                    },
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(
                        1.dp,
                        if (isSelected) TournamentGold else MaterialTheme.colorScheme.outlineVariant,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("pocket_chip_${p.label.lowercase()}"),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = p.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isSelected) TournamentGold else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        )
                    }
                }
            }

            Surface(
                onClick = { showNudgePad = !showNudgePad },
                color = if (showNudgePad) {
                    MaterialTheme.colorScheme.tertiaryContainer
                } else {
                    MaterialTheme.colorScheme.surface
                },
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(
                    1.dp,
                    if (showNudgePad) CueIceBlue else MaterialTheme.colorScheme.outlineVariant,
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("toggle_nudge_button"),
            ) {
                Box(
                    modifier = Modifier.padding(horizontal = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Filled.Tune,
                        contentDescription = "Precision Nudge",
                        tint = if (showNudgePad) CueIceBlue else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }

        // Expandable Precision Nudge Pad for Exact Coordinate Tuning
        AnimatedVisibility(visible = showNudgePad) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                shape = MaterialTheme.shapes.medium,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "FINE-TUNE (±3px)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            BallSelectorChip(
                                label = "Cue $cueBallLabel",
                                selected = selectedBall == SelectedBall.CUE,
                                accent = CueIceBlue,
                                onClick = { onSelectBall(SelectedBall.CUE) },
                                tag = "select_cue_ball",
                            )
                            BallSelectorChip(
                                label = "Obj $objectBallLabel",
                                selected = selectedBall == SelectedBall.OBJECT,
                                accent = TournamentGold,
                                onClick = { onSelectBall(SelectedBall.OBJECT) },
                                tag = "select_object_ball",
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { onNudge(-3.0, 0.0) },
                            modifier = Modifier.testTag("nudge_left"),
                        ) {
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Nudge Left")
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            IconButton(
                                onClick = { onNudge(0.0, -3.0) },
                                modifier = Modifier.testTag("nudge_up"),
                            ) {
                                Icon(Icons.Filled.KeyboardArrowUp, contentDescription = "Nudge Up")
                            }
                            IconButton(
                                onClick = { onNudge(0.0, 3.0) },
                                modifier = Modifier.testTag("nudge_down"),
                            ) {
                                Icon(Icons.Filled.KeyboardArrowDown, contentDescription = "Nudge Down")
                            }
                        }
                        IconButton(
                            onClick = { onNudge(3.0, 0.0) },
                            modifier = Modifier.testTag("nudge_right"),
                        ) {
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Nudge Right")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BallSelectorChip(
    label: String,
    selected: Boolean,
    accent: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit,
    tag: String,
) {
    Surface(
        onClick = onClick,
        color = if (selected) accent.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(
            1.dp,
            if (selected) accent else MaterialTheme.colorScheme.outlineVariant,
        ),
        modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag(tag),
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 10.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

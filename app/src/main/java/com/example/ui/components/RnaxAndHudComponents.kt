package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Adjust
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Flip
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.RadioButtonChecked
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.TableSizeProfile
import com.example.geometry.CueSpin
import com.example.geometry.LineStyle
import com.example.geometry.PocketId
import com.example.geometry.TableBall
import com.example.ui.MirrorUiState
import com.example.ui.theme.CueBallIvory
import com.example.ui.theme.CueIceBlue
import com.example.ui.theme.LaserEmerald
import com.example.ui.theme.ObjectBallCrimson
import com.example.ui.theme.ShotAlertCoral
import com.example.ui.theme.TournamentGold
import com.example.ui.theme.poolBallColor
import kotlin.math.hypot
import kotlin.math.roundToInt

/**
 * Menu 2 (Left Side): Compact Hide/Show + Auto Ball Detect + Auto Aim Lock + Aim Wheel toggle.
 */
@Composable
fun LeftHudControlRail(
    isHudVisible: Boolean,
    autoBallDetect: Boolean,
    autoAimLock: Boolean,
    showAimWheel: Boolean,
    showAimOverlay: Boolean,
    onToggleHud: () -> Unit,
    onToggleAutoBall: () -> Unit,
    onToggleAutoAimLock: () -> Unit,
    onToggleAimWheel: () -> Unit,
    onToggleAimOverlay: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = MaterialTheme.colorScheme.background.copy(alpha = 0.84f),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            LeftRailActionButton(
                icon = if (isHudVisible) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                label = if (isHudVisible) "Hide" else "Show",
                active = isHudVisible,
                activeColor = LaserEmerald,
                onClick = onToggleHud,
                tag = "left_menu_hide_show",
            )

            if (isHudVisible) {
                LeftRailActionButton(
                    icon = Icons.Filled.Layers,
                    label = "Overly",
                    active = showAimOverlay,
                    activeColor = LaserEmerald,
                    onClick = onToggleAimOverlay,
                    tag = "left_menu_aim_overlay",
                )
                LeftRailActionButton(
                    icon = Icons.Filled.AutoAwesome,
                    label = "Auto",
                    active = autoBallDetect,
                    activeColor = TournamentGold,
                    onClick = onToggleAutoBall,
                    tag = "left_menu_auto_ball",
                )
                LeftRailActionButton(
                    icon = Icons.Filled.CenterFocusStrong,
                    label = "Lock",
                    active = autoAimLock,
                    activeColor = CueIceBlue,
                    onClick = onToggleAutoAimLock,
                    tag = "left_menu_aim_lock",
                )
                LeftRailActionButton(
                    icon = Icons.Filled.Adjust,
                    label = "Wheel",
                    active = showAimWheel,
                    activeColor = LaserEmerald,
                    onClick = onToggleAimWheel,
                    tag = "left_menu_aim_wheel_toggle",
                )
            }
        }
    }
}

@Composable
private fun LeftRailActionButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    active: Boolean,
    activeColor: Color,
    onClick: () -> Unit,
    tag: String,
) {
    Surface(
        onClick = onClick,
        color = if (active) activeColor.copy(alpha = 0.18f) else Color.Transparent,
        shape = RoundedCornerShape(10.dp),
        border = if (active) BorderStroke(1.dp, activeColor.copy(alpha = 0.7f)) else null,
        modifier = Modifier
            .size(width = 48.dp, height = 48.dp)
            .testTag(tag),
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (active) activeColor else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (active) activeColor else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}

/**
 * Right-side outside Horizontal-Lines Aim Wheel dial for fine cue aim angle rotation.
 */
@Composable
fun OutsideRightAimWheel(
    aimAngleDeg: Double,
    isAutoAimLocked: Boolean,
    onAdjustAngle: (Double) -> Unit,
    modifier: Modifier = Modifier,
) {
    var tickPhase by remember { mutableFloatStateOf(0f) }

    Surface(
        color = MaterialTheme.colorScheme.background.copy(alpha = 0.86f),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(
            1.dp,
            if (isAutoAimLocked) CueIceBlue else MaterialTheme.colorScheme.outline,
        ),
        modifier = modifier
            .width(52.dp)
            .testTag("outside_aim_wheel"),
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = "${aimAngleDeg.roundToInt()}°",
                style = MaterialTheme.typography.labelSmall,
                color = if (isAutoAimLocked) CueIceBlue else TournamentGold,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
            )

            Canvas(
                modifier = Modifier
                    .width(44.dp)
                    .height(176.dp)
                    .pointerInput(Unit) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            tickPhase = (tickPhase + dragAmount.y) % 14f
                            onAdjustAngle(dragAmount.y * 0.16)
                        }
                    },
            ) {
                val step = 12.dp.toPx()
                val offset = ((tickPhase % step) + step) % step
                var y = offset
                var idx = 0
                while (y < size.height) {
                    val isCenterBand = kotlin.math.abs(y - size.height / 2f) < step * 1.3f
                    val lineLen = if (idx % 2 == 0) size.width * 0.72f else size.width * 0.46f
                    val startX = (size.width - lineLen) / 2f
                    drawLine(
                        color = if (isCenterBand) LaserEmerald else Color.White.copy(alpha = 0.42f),
                        start = Offset(startX, y),
                        end = Offset(startX + lineLen, y),
                        strokeWidth = if (isCenterBand) 2.5.dp.toPx() else 1.5.dp.toPx(),
                    )
                    y += step
                    idx++
                }
                // Center aim indicator notch
                drawLine(
                    color = TournamentGold,
                    start = Offset(0f, size.height / 2f),
                    end = Offset(size.width, size.height / 2f),
                    strokeWidth = 2.dp.toPx(),
                )
            }

            Text(
                text = "AIM",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/**
 * Menu 1 (Right Side): RNAX107 Tactical Control Panel with Freeze/Unfreeze, Spin,
 * 16-Ball Rack & Locations, Auto Detection, Line Style/Range, and Cue Force Power Bar.
 */
@Composable
fun Rnax107Panel(
    uiState: MirrorUiState,
    onClose: () -> Unit,
    onToggleFreeze: () -> Unit,
    onToggle16BallRack: () -> Unit,
    onToggleAutoBallDetect: () -> Unit,
    onToggleAutoCushion: () -> Unit,
    onToggleAutoAimLock: () -> Unit,
    onSnapAimLock: () -> Unit,
    onToggleRangeOverlay: () -> Unit,
    onToggleDiamondLabels: () -> Unit,
    onSetTableProfile: (TableSizeProfile) -> Unit,
    onSetPhoneScaleFactor: (Float) -> Unit,
    onSelectBall: (Int) -> Unit,
    onSetSpin: (Double, Double) -> Unit,
    onSetForcePercent: (Float) -> Unit,
    onSetFineForceTune: (Float) -> Unit,
    onSetLineStyle: (LineStyle) -> Unit,
    onSetLineThickness: (Float) -> Unit,
    onSetAimRange: (Float) -> Unit,
    onToggleLinesAlways: () -> Unit,
    onToggleMirrorTable: () -> Unit,
    onToggleAimWheel: () -> Unit,
    onToggleAimOverlay: () -> Unit,
    onSetOverlayOpacity: (Float) -> Unit,
    onOpenDrills: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = MaterialTheme.colorScheme.surface.copy(alpha = uiState.displayPrefs.overlayOpacity),
        shape = RoundedCornerShape(topStart = 20.dp, bottomStart = 20.dp),
        border = BorderStroke(1.dp, LaserEmerald.copy(alpha = 0.45f)),
        tonalElevation = 8.dp,
        modifier = modifier
            .widthIn(min = 264.dp, max = 304.dp)
            .fillMaxHeight(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 12.dp),
        ) {
            // Header: RNAX107 + Freeze/Unfreeze + Close
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .background(
                                if (uiState.isFrozen) TournamentGold else LaserEmerald,
                                CircleShape,
                            ),
                    )
                    Text(
                        text = "RNAX107",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold,
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    FilledTonalButton(
                        onClick = onToggleFreeze,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = if (uiState.isFrozen) {
                                MaterialTheme.colorScheme.secondaryContainer
                            } else {
                                MaterialTheme.colorScheme.primaryContainer
                            },
                            contentColor = if (uiState.isFrozen) TournamentGold else LaserEmerald,
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("rnax_freeze_button"),
                    ) {
                        Icon(
                            imageVector = if (uiState.isFrozen) Icons.Filled.Lock else Icons.Filled.LockOpen,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (uiState.isFrozen) "Unfreeze" else "Freeze",
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }

                    IconButton(
                        onClick = onClose,
                        modifier = Modifier.testTag("rnax_close_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Close RNAX107",
                        )
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(top = 10.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // 1. Auto Ball / Auto Cushion / 16-Ball Rack / Drills
                SectionLabel("AUTO & TABLE")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ToggleChipButton(
                        label = "16 Balls",
                        selected = uiState.is16BallRack,
                        icon = Icons.Filled.GridView,
                        onClick = onToggle16BallRack,
                        tag = "rnax_16_ball_toggle",
                        modifier = Modifier.weight(1f),
                    )
                    ToggleChipButton(
                        label = "Drills",
                        selected = false,
                        icon = Icons.Filled.Bookmarks,
                        onClick = onOpenDrills,
                        tag = "rnax_drills_button",
                        modifier = Modifier.weight(1f),
                    )
                }

                SwitchRow(
                    label = "Auto Ball Detected",
                    checked = uiState.autoBallDetect,
                    onCheckedChange = { onToggleAutoBallDetect() },
                    tag = "rnax_auto_ball_switch",
                )
                SwitchRow(
                    label = "Auto Cushion Shot",
                    checked = uiState.autoCushionShot,
                    onCheckedChange = { onToggleAutoCushion() },
                    tag = "rnax_auto_cushion_switch",
                )
                SwitchRow(
                    label = "Auto Aim Lock",
                    checked = uiState.autoAimLock,
                    onCheckedChange = { onToggleAutoAimLock() },
                    tag = "rnax_auto_aim_lock_switch",
                )
                OutlinedButton(
                    onClick = onSnapAimLock,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("rnax_snap_lock_button"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.CenterFocusStrong,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Lock Aim Line onto #${uiState.targetBallId}",
                        style = MaterialTheme.typography.labelLarge,
                    )
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                // 2. Cue Force, Match Start 1%-11% Stat & Fine Negative-to-Positive Power Bar
                SectionLabel("CUE FORCE (${uiState.effectiveForcePercent.roundToInt()}%)")
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(10.dp),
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
                        Column {
                            Text(
                                text = uiState.matchForceZoneLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (uiState.effectiveForcePercent <= 11f) TournamentGold else LaserEmerald,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "Est. Reach: ${"%.1f".format(uiState.estimatedTravelDiamonds)} ◆",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text(
                            text = "${uiState.effectiveForcePercent.roundToInt()}%",
                            style = MaterialTheme.typography.titleMedium,
                            color = LaserEmerald,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    listOf(1f, 5f, 11f, 50f, 100f).forEach { pct ->
                        val active = kotlin.math.abs(uiState.cueForcePercent - pct) < 0.6f
                        Surface(
                            onClick = { onSetForcePercent(pct) },
                            color = if (active) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant
                            },
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(
                                1.dp,
                                if (active) LaserEmerald else MaterialTheme.colorScheme.outlineVariant,
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("force_preset_${pct.roundToInt()}"),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "${pct.roundToInt()}%",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (active) LaserEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                }

                Slider(
                    value = uiState.cueForcePercent,
                    onValueChange = onSetForcePercent,
                    valueRange = 1f..100f,
                    colors = SliderDefaults.colors(
                        thumbColor = LaserEmerald,
                        activeTrackColor = LaserEmerald,
                    ),
                    modifier = Modifier.testTag("cue_force_slider"),
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Negative / Fine Force Tune",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = "${if (uiState.fineForceTune >= 0) "+" else ""}${uiState.fineForceTune.roundToInt()}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (uiState.fineForceTune < 0) ShotAlertCoral else TournamentGold,
                    )
                }
                Slider(
                    value = uiState.fineForceTune,
                    onValueChange = onSetFineForceTune,
                    valueRange = -25f..25f,
                    colors = SliderDefaults.colors(
                        thumbColor = TournamentGold,
                        activeTrackColor = TournamentGold,
                    ),
                    modifier = Modifier.testTag("fine_force_slider"),
                )

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                // 3. Spinning / English Pad
                SectionLabel("SPINNING (ENGLISH)")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    SpinPadControl(
                        spin = uiState.cueSpin,
                        onSpinChange = onSetSpin,
                    )
                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(
                            text = "Side: ${"%.2f".format(uiState.cueSpin.sideEnglish)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = CueIceBlue,
                        )
                        Text(
                            text = "Top/Draw: ${"%.2f".format(uiState.cueSpin.verticalSpin)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = TournamentGold,
                        )
                        OutlinedButton(
                            onClick = { onSetSpin(0.0, 0.0) },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("reset_spin_button"),
                        ) {
                            Text("Center Spin", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                // 4. Line Style, Thickness, Range & Mirror Ghost Toggles
                SectionLabel("LINE STYLE & MIRROR OVERLAY")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    LineStyle.entries.forEach { style ->
                        val active = uiState.displayPrefs.lineStyle == style
                        Surface(
                            onClick = { onSetLineStyle(style) },
                            color = if (active) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant
                            },
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(
                                1.dp,
                                if (active) LaserEmerald else MaterialTheme.colorScheme.outlineVariant,
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("line_style_${style.name.lowercase()}"),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = style.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (active) LaserEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }

                Text(
                    text = "Aim Range: ${uiState.displayPrefs.aimRange.roundToInt()} px",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Slider(
                    value = uiState.displayPrefs.aimRange,
                    onValueChange = onSetAimRange,
                    valueRange = 300f..1400f,
                    modifier = Modifier.testTag("aim_range_slider"),
                )

                Text(
                    text = "Line Thickness: ${"%.1f".format(uiState.displayPrefs.lineThicknessDp)} dp",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Slider(
                    value = uiState.displayPrefs.lineThicknessDp,
                    onValueChange = onSetLineThickness,
                    valueRange = 1.5f..4.5f,
                    modifier = Modifier.testTag("line_thickness_slider"),
                )

                SwitchRow(
                    label = "Show Aim & Line Overlay",
                    checked = uiState.displayPrefs.showAimOverlay,
                    onCheckedChange = { onToggleAimOverlay() },
                    tag = "rnax_aim_overlay_switch",
                )
                Text(
                    text = "Overlay Opacity: ${(uiState.displayPrefs.overlayOpacity * 100).roundToInt()}%",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Slider(
                    value = uiState.displayPrefs.overlayOpacity,
                    onValueChange = onSetOverlayOpacity,
                    valueRange = 0.45f..0.98f,
                    modifier = Modifier.testTag("overlay_opacity_slider"),
                )
                SwitchRow(
                    label = "Show Mirror Ghost Table",
                    checked = uiState.displayPrefs.showMirrorTable,
                    onCheckedChange = { onToggleMirrorTable() },
                    tag = "rnax_mirror_ghost_switch",
                )
                SwitchRow(
                    label = "Mirror Diamond Numbers",
                    checked = uiState.displayPrefs.showDiamondLabels,
                    onCheckedChange = { onToggleDiamondLabels() },
                    tag = "rnax_diamond_labels_switch",
                )
                SwitchRow(
                    label = "Destination Range Ring",
                    checked = uiState.showRangeOverlay,
                    onCheckedChange = { onToggleRangeOverlay() },
                    tag = "rnax_range_overlay_switch",
                )
                SwitchRow(
                    label = "Lines Show All Time",
                    checked = uiState.displayPrefs.showLinesAlways,
                    onCheckedChange = { onToggleLinesAlways() },
                    tag = "rnax_lines_always_switch",
                )
                SwitchRow(
                    label = "Right Aim Wheel",
                    checked = uiState.displayPrefs.showAimWheel,
                    onCheckedChange = { onToggleAimWheel() },
                    tag = "rnax_aim_wheel_switch",
                )

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                // 4b. Auto Table Profile & Customize Phone Fit
                SectionLabel("TABLE CALIBRATION & PHONE FIT")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    TableSizeProfile.entries.forEach { profile ->
                        val active = uiState.displayPrefs.tableProfile == profile
                        Surface(
                            onClick = { onSetTableProfile(profile) },
                            color = if (active) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant
                            },
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(
                                1.dp,
                                if (active) LaserEmerald else MaterialTheme.colorScheme.outlineVariant,
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("table_profile_${profile.label}"),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = profile.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (active) LaserEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                }
                Text(
                    text = "Phone Cushion Scale: ${(uiState.displayPrefs.phoneScaleFactor * 100).roundToInt()}%",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Slider(
                    value = uiState.displayPrefs.phoneScaleFactor,
                    onValueChange = onSetPhoneScaleFactor,
                    valueRange = 0.8f..1.15f,
                    modifier = Modifier.testTag("phone_scale_slider"),
                )

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                // 5. 16-Ball Locations & Destination Telemetry
                val destLabel = uiState.solution.predictedDestinationPocket?.label
                    ?: uiState.solution.pocket.label
                SectionLabel("BALL LOCATIONS (DEST → $destLabel)")
                BallLocationGrid(
                    balls = uiState.balls,
                    selectedBallId = uiState.selectedBallId,
                    targetBallId = uiState.targetBallId,
                    destPocket = uiState.solution.predictedDestinationPocket ?: uiState.pocket,
                    onSelectBall = onSelectBall,
                )
            }
        }
    }
}

@Composable
private fun SpinPadControl(
    spin: CueSpin,
    onSpinChange: (Double, Double) -> Unit,
) {
    Canvas(
        modifier = Modifier
            .size(92.dp)
            .testTag("cue_spin_pad")
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val r = (size.width / 2f) * 0.85f
                    val sx = ((offset.x - cx) / r).toDouble().coerceIn(-1.0, 1.0)
                    val sy = ((cy - offset.y) / r).toDouble().coerceIn(-1.0, 1.0)
                    onSpinChange(sx, sy)
                }
            }
            .pointerInput(Unit) {
                detectDragGestures { change, _ ->
                    change.consume()
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val r = (size.width / 2f) * 0.85f
                    val sx = ((change.position.x - cx) / r).toDouble()
                    val sy = ((cy - change.position.y) / r).toDouble()
                    val mag = hypot(sx, sy)
                    if (mag > 1.0) {
                        onSpinChange(sx / mag, sy / mag)
                    } else {
                        onSpinChange(sx, sy)
                    }
                }
            },
    ) {
        val radius = size.minDimension * 0.44f
        drawCircle(
            color = CueBallIvory,
            radius = radius,
            center = center,
        )
        drawCircle(
            color = TournamentGold.copy(alpha = 0.7f),
            radius = radius,
            center = center,
            style = Stroke(width = 2.dp.toPx()),
        )
        drawLine(
            color = Color.Black.copy(alpha = 0.2f),
            start = Offset(center.x - radius, center.y),
            end = Offset(center.x + radius, center.y),
            strokeWidth = 1.dp.toPx(),
        )
        drawLine(
            color = Color.Black.copy(alpha = 0.2f),
            start = Offset(center.x, center.y - radius),
            end = Offset(center.x, center.y + radius),
            strokeWidth = 1.dp.toPx(),
        )
        val dotX = center.x + (spin.sideEnglish.toFloat() * radius * 0.85f)
        val dotY = center.y - (spin.verticalSpin.toFloat() * radius * 0.85f)
        drawCircle(
            color = ObjectBallCrimson,
            radius = 6.dp.toPx(),
            center = Offset(dotX, dotY),
        )
    }
}

@Composable
private fun BallLocationGrid(
    balls: List<TableBall>,
    selectedBallId: Int,
    targetBallId: Int,
    destPocket: PocketId,
    onSelectBall: (Int) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        balls.chunked(2).forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                pair.forEach { ball ->
                    val isSelected = ball.id == selectedBallId
                    val isTarget = ball.id == targetBallId
                    val accent = when {
                        ball.id == 0 -> CueIceBlue
                        isTarget -> LaserEmerald
                        else -> poolBallColor(ball.id)
                    }
                    Surface(
                        onClick = { onSelectBall(ball.id) },
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        },
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(
                            1.dp,
                            if (isSelected || isTarget) accent else MaterialTheme.colorScheme.outlineVariant,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("ball_loc_${ball.id}"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(16.dp)
                                    .background(
                                        if (ball.id == 0) CueBallIvory else poolBallColor(ball.id),
                                        CircleShape,
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = if (ball.id == 0) "C" else "${ball.id}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (ball.id == 0 || ball.id == 1 || ball.id == 9) Color.Black else Color.White,
                                )
                            }
                            Column {
                                Text(
                                    text = "${ball.position.x.roundToInt()},${ball.position.y.roundToInt()}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (isTarget) {
                                    Text(
                                        text = "→ ${destPocket.label}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = LaserEmerald,
                                    )
                                }
                            }
                        }
                    }
                }
                if (pair.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = TournamentGold,
        fontWeight = FontWeight.Bold,
    )
}

@Composable
private fun SwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    tag: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                checkedTrackColor = LaserEmerald,
            ),
            modifier = Modifier.testTag(tag),
        )
    }
}

@Composable
private fun ToggleChipButton(
    label: String,
    selected: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    tag: String,
    modifier: Modifier = Modifier,
) {
    OutlinedButton(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(
            1.dp,
            if (selected) LaserEmerald else MaterialTheme.colorScheme.outline,
        ),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
            contentColor = if (selected) LaserEmerald else MaterialTheme.colorScheme.onSurface,
        ),
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
        modifier = modifier
            .heightIn(min = 48.dp)
            .testTag(tag),
    ) {
        Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text(text = label, style = MaterialTheme.typography.labelLarge, maxLines = 1)
    }
}

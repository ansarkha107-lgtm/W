package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Flip
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.Flip
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.geometry.ShotMode
import com.example.geometry.ShotPresets
import com.example.ui.components.LeftHudControlRail
import com.example.ui.components.OutsideRightAimWheel
import com.example.ui.components.PoolTableCanvas
import com.example.ui.components.Rnax107Panel
import com.example.ui.components.ShotControlsPanel
import com.example.ui.components.ShotTelemetrySection
import com.example.ui.theme.CueIceBlue
import com.example.ui.theme.LaserEmerald
import com.example.ui.theme.TournamentGold
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MirrorShotScreen(
    viewModel: MirrorViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var showPresetsSheet by remember { mutableStateOf(false) }
    var showRnaxMenu by remember { mutableStateOf(false) }

    if (showRnaxMenu) {
        BackHandler { showRnaxMenu = false }
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = MaterialTheme.colorScheme.background,
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val isWideScreen = maxWidth >= 720.dp
                val isVerticalTable = if (isWideScreen) false else uiState.displayPrefs.verticalTableInPortrait

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (uiState.isHudVisible) {
                        TopToolHeader(
                            mode = uiState.mode,
                            showMirrorTable = uiState.displayPrefs.showMirrorTable,
                            isFrozen = uiState.isFrozen,
                            isWideScreen = isWideScreen,
                            onModeChange = viewModel::setMode,
                            onToggleMirror = viewModel::toggleMirrorTable,
                            onToggleRotate = viewModel::toggleTableOrientation,
                            onOpenPresets = { showPresetsSheet = true },
                            onOpenRnax = { showRnaxMenu = !showRnaxMenu },
                        )
                    }

                    if (isWideScreen) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            TableViewportCard(
                                uiState = uiState,
                                isVerticalTable = isVerticalTable,
                                viewModel = viewModel,
                                showRnaxMenu = showRnaxMenu,
                                onToggleRnax = { showRnaxMenu = !showRnaxMenu },
                                modifier = Modifier
                                    .weight(1.35f)
                                    .fillMaxHeight(),
                            )

                            if (uiState.isHudVisible) {
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .verticalScroll(rememberScrollState()),
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    ShotTelemetrySection(solution = uiState.solution)
                                    ShotControlsPanel(
                                        mode = uiState.mode,
                                        pocket = uiState.pocket,
                                        rails = uiState.rails,
                                        selectedBall = if (uiState.selectedBallId == 0) SelectedBall.CUE else SelectedBall.OBJECT,
                                        cueBallLabel = "(${uiState.cueBall.x.roundToInt()},${uiState.cueBall.y.roundToInt()})",
                                        objectBallLabel = "#${uiState.targetBallId}(${uiState.targetObjectBall.x.roundToInt()},${uiState.targetObjectBall.y.roundToInt()})",
                                        autoCandidates = uiState.autoCandidates,
                                        onSelectPocket = viewModel::selectPocket,
                                        onAddRail = viewModel::addRail,
                                        onUndoRail = viewModel::undoRail,
                                        onClearRails = viewModel::clearRails,
                                        onSetRails = viewModel::setRails,
                                        onApplyBest = viewModel::applyBestCandidate,
                                        onSelectBall = { sel ->
                                            viewModel.selectBall(if (sel == SelectedBall.CUE) 0 else uiState.targetBallId)
                                        },
                                        onNudge = viewModel::nudgeSelectedBall,
                                    )
                                }
                            }
                        }
                    } else {
                        TableViewportCard(
                            uiState = uiState,
                            isVerticalTable = isVerticalTable,
                            viewModel = viewModel,
                            showRnaxMenu = showRnaxMenu,
                            onToggleRnax = { showRnaxMenu = !showRnaxMenu },
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                        )

                        if (uiState.isHudVisible) {
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                shape = MaterialTheme.shapes.large,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    ShotTelemetrySection(solution = uiState.solution)
                                    ShotControlsPanel(
                                        mode = uiState.mode,
                                        pocket = uiState.pocket,
                                        rails = uiState.rails,
                                        selectedBall = if (uiState.selectedBallId == 0) SelectedBall.CUE else SelectedBall.OBJECT,
                                        cueBallLabel = "(${uiState.cueBall.x.roundToInt()},${uiState.cueBall.y.roundToInt()})",
                                        objectBallLabel = "#${uiState.targetBallId}(${uiState.targetObjectBall.x.roundToInt()},${uiState.targetObjectBall.y.roundToInt()})",
                                        autoCandidates = uiState.autoCandidates,
                                        onSelectPocket = viewModel::selectPocket,
                                        onAddRail = viewModel::addRail,
                                        onUndoRail = viewModel::undoRail,
                                        onClearRails = viewModel::clearRails,
                                        onSetRails = viewModel::setRails,
                                        onApplyBest = viewModel::applyBestCandidate,
                                        onSelectBall = { sel ->
                                            viewModel.selectBall(if (sel == SelectedBall.CUE) 0 else uiState.targetBallId)
                                        },
                                        onNudge = viewModel::nudgeSelectedBall,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Menu 1: Right-Side RNAX107 Tactical Panel Overlay
            AnimatedVisibility(
                visible = showRnaxMenu,
                enter = slideInHorizontally(initialOffsetX = { it }) + fadeIn(),
                exit = slideOutHorizontally(targetOffsetX = { it }) + fadeOut(),
                modifier = Modifier.align(Alignment.CenterEnd),
            ) {
                Rnax107Panel(
                    uiState = uiState,
                    onClose = { showRnaxMenu = false },
                    onToggleFreeze = viewModel::toggleFreeze,
                    onToggle16BallRack = viewModel::toggle16BallRack,
                    onToggleAutoBallDetect = viewModel::toggleAutoBallDetect,
                    onToggleAutoCushion = viewModel::toggleAutoCushionShot,
                    onToggleAutoAimLock = viewModel::toggleAutoAimLock,
                    onSnapAimLock = viewModel::snapAimLockToTargetBall,
                    onToggleRangeOverlay = viewModel::toggleRangeOverlay,
                    onToggleDiamondLabels = viewModel::toggleDiamondLabels,
                    onSetTableProfile = viewModel::setTableProfile,
                    onSetPhoneScaleFactor = viewModel::setPhoneScaleFactor,
                    onSelectBall = viewModel::selectBall,
                    onSetSpin = viewModel::setCueSpin,
                    onSetForcePercent = viewModel::setCueForcePercent,
                    onSetFineForceTune = viewModel::setFineForceTune,
                    onSetLineStyle = viewModel::setLineStyle,
                    onSetLineThickness = viewModel::setLineThickness,
                    onSetAimRange = viewModel::setAimRange,
                    onToggleLinesAlways = viewModel::toggleLinesAlways,
                    onToggleMirrorTable = viewModel::toggleMirrorTable,
                    onToggleAimWheel = viewModel::toggleAimWheel,
                    onToggleAimOverlay = viewModel::toggleAimOverlay,
                    onSetOverlayOpacity = viewModel::setOverlayOpacity,
                    onOpenDrills = {
                        showRnaxMenu = false
                        showPresetsSheet = true
                    },
                )
            }
        }
    }

    if (showPresetsSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showPresetsSheet = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = stringResource(R.string.presets_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                ShotPresets.all.forEach { preset ->
                    val isActive = preset.id == uiState.activePresetId
                    Surface(
                        onClick = {
                            viewModel.applyPreset(preset)
                            showPresetsSheet = false
                        },
                        color = if (isActive) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        },
                        shape = MaterialTheme.shapes.medium,
                        border = BorderStroke(
                            1.dp,
                            if (isActive) LaserEmerald else MaterialTheme.colorScheme.outlineVariant,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .testTag("preset_${preset.id}"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Text(
                                    text = preset.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = preset.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(8.dp),
                            ) {
                                Text(
                                    text = "${preset.mode.name} • ${preset.rails.joinToString("→") { it.shortLabel }} → ${preset.pocket.label}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TournamentGold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

enum class SelectedBall {
    CUE,
    OBJECT,
}

@Composable
private fun TopToolHeader(
    mode: ShotMode,
    showMirrorTable: Boolean,
    isFrozen: Boolean,
    isWideScreen: Boolean,
    onModeChange: (ShotMode) -> Unit,
    onToggleMirror: () -> Unit,
    onToggleRotate: () -> Unit,
    onOpenPresets: () -> Unit,
    onOpenRnax: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        SingleChoiceSegmentedButtonRow(
            modifier = Modifier.height(40.dp),
        ) {
            ShotMode.entries.forEachIndexed { index, shotMode ->
                SegmentedButton(
                    selected = mode == shotMode,
                    onClick = { onModeChange(shotMode) },
                    shape = SegmentedButtonDefaults.itemShape(
                        index = index,
                        count = ShotMode.entries.size,
                    ),
                    colors = SegmentedButtonDefaults.colors(
                        activeContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        activeContentColor = LaserEmerald,
                        inactiveContainerColor = MaterialTheme.colorScheme.surface,
                        inactiveContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    ),
                    modifier = Modifier.testTag("mode_${shotMode.name.lowercase()}"),
                ) {
                    Text(
                        text = if (shotMode == ShotMode.BANK) "Bank" else "Kick",
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            IconButton(
                onClick = onToggleMirror,
                modifier = Modifier.testTag("toggle_mirror_button"),
            ) {
                Icon(
                    imageVector = if (showMirrorTable) Icons.Filled.Flip else Icons.Outlined.Flip,
                    contentDescription = stringResource(R.string.toggle_mirror_ghost),
                    tint = if (showMirrorTable) TournamentGold else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (!isWideScreen) {
                IconButton(
                    onClick = onToggleRotate,
                    modifier = Modifier.testTag("toggle_rotate_button"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.ScreenRotation,
                        contentDescription = stringResource(R.string.toggle_rotate_table),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            IconButton(
                onClick = onOpenPresets,
                modifier = Modifier.testTag("open_presets_button"),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Bookmarks,
                    contentDescription = stringResource(R.string.presets_title),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            FilledTonalButton(
                onClick = onOpenRnax,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = if (isFrozen) {
                        MaterialTheme.colorScheme.secondaryContainer
                    } else {
                        MaterialTheme.colorScheme.primaryContainer
                    },
                    contentColor = if (isFrozen) TournamentGold else LaserEmerald,
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("open_rnax_button"),
            ) {
                if (isFrozen) {
                    Icon(
                        imageVector = Icons.Filled.Lock,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                } else {
                    Icon(
                        imageVector = Icons.Filled.Tune,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                }
                Text(
                    text = "RNAX107",
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
    }
}

@Composable
private fun TableViewportCard(
    uiState: MirrorUiState,
    isVerticalTable: Boolean,
    viewModel: MirrorViewModel,
    showRnaxMenu: Boolean,
    onToggleRnax: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.surface,
                            MaterialTheme.colorScheme.background,
                        ),
                    ),
                ),
        ) {
            PoolTableCanvas(
                balls = uiState.balls,
                solution = uiState.solution,
                selectedBallId = uiState.selectedBallId,
                targetBallId = uiState.targetBallId,
                ballRadius = uiState.displayPrefs.tableProfile.ballRadius,
                phoneScaleFactor = uiState.displayPrefs.phoneScaleFactor,
                aimRange = uiState.displayPrefs.aimRange,
                isVertical = isVerticalTable,
                isFrozen = uiState.isFrozen,
                autoAimLock = uiState.autoAimLock,
                showAimOverlay = uiState.displayPrefs.showAimOverlay,
                showRangeOverlay = uiState.showRangeOverlay,
                showMirrorTable = uiState.displayPrefs.showMirrorTable,
                showDiamondLabels = uiState.displayPrefs.showDiamondLabels,
                showLinesAlways = uiState.displayPrefs.showLinesAlways,
                lineStyle = uiState.displayPrefs.lineStyle,
                lineThicknessDp = uiState.displayPrefs.lineThicknessDp,
                cueForcePercent = uiState.effectiveForcePercent,
                isPreviewPlaying = uiState.isPreviewPlaying,
                onDragBall = viewModel::updateBallPosition,
                onSelectBall = viewModel::selectBall,
                onSelectPocket = viewModel::selectPocket,
                onPreviewFinished = { viewModel.setPreviewPlaying(false) },
                modifier = Modifier.fillMaxSize(),
            )

            // Menu 2 (Left Side): Hide/Show + Overly + Auto Ball + Auto Aim Lock + Aim Wheel Toggle
            LeftHudControlRail(
                isHudVisible = uiState.isHudVisible,
                autoBallDetect = uiState.autoBallDetect,
                autoAimLock = uiState.autoAimLock,
                showAimWheel = uiState.displayPrefs.showAimWheel,
                showAimOverlay = uiState.displayPrefs.showAimOverlay,
                onToggleHud = viewModel::toggleHudVisible,
                onToggleAutoBall = viewModel::toggleAutoBallDetect,
                onToggleAutoAimLock = viewModel::toggleAutoAimLock,
                onToggleAimWheel = viewModel::toggleAimWheel,
                onToggleAimOverlay = viewModel::toggleAimOverlay,
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 6.dp),
            )

            // Top-Left Status Strip: Cue / Target / Destination / Force
            if (uiState.isHudVisible) {
                Surface(
                    color = MaterialTheme.colorScheme.background.copy(alpha = 0.80f),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "CUE ${uiState.cueBall.x.roundToInt()},${uiState.cueBall.y.roundToInt()}",
                            style = MaterialTheme.typography.labelSmall,
                            color = CueIceBlue,
                            fontWeight = if (uiState.selectedBallId == 0) FontWeight.Bold else FontWeight.Normal,
                        )
                        val dest = uiState.solution.predictedDestinationPocket?.label ?: uiState.pocket.label
                        val lockTag = if (uiState.autoAimLock) "LOCK " else ""
                        Text(
                            text = "$lockTag#${uiState.targetBallId}→$dest",
                            style = MaterialTheme.typography.labelSmall,
                            color = TournamentGold,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "${uiState.effectiveForcePercent.roundToInt()}% (${uiState.displayPrefs.tableProfile.label})",
                            style = MaterialTheme.typography.labelSmall,
                            color = LaserEmerald,
                        )
                    }
                }
            }

            // Always-accessible Floating RNAX107 Overlay Pill (Top-Right of Table)
            if (!showRnaxMenu) {
                Surface(
                    onClick = onToggleRnax,
                    color = MaterialTheme.colorScheme.background.copy(alpha = 0.84f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(
                        1.dp,
                        if (uiState.isFrozen) TournamentGold else LaserEmerald.copy(alpha = 0.7f),
                    ),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .heightIn(min = 48.dp)
                        .testTag("floating_rnax_button"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .background(
                                    if (uiState.isFrozen) TournamentGold else LaserEmerald,
                                    CircleShape,
                                ),
                        )
                        Text(
                            text = if (uiState.displayPrefs.showAimOverlay) "RNAX107 • OVERLY" else "RNAX107",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (uiState.isFrozen) TournamentGold else LaserEmerald,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }

            // Outside Right Aim Wheel (when enabled and RNAX107 panel is closed)
            if (uiState.displayPrefs.showAimWheel && !showRnaxMenu) {
                OutsideRightAimWheel(
                    aimAngleDeg = uiState.aimAngleDeg,
                    isAutoAimLocked = uiState.autoAimLock,
                    onAdjustAngle = viewModel::adjustAimAngle,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 6.dp),
                )
            }

            // Shot Preview FAB (Bottom-Right)
            FloatingActionButton(
                onClick = { viewModel.setPreviewPlaying(!uiState.isPreviewPlaying) },
                containerColor = if (uiState.isPreviewPlaying) TournamentGold else LaserEmerald,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 4.dp),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(10.dp)
                    .size(48.dp)
                    .testTag("preview_shot_fab"),
            ) {
                Icon(
                    imageVector = if (uiState.isPreviewPlaying) Icons.Filled.Refresh else Icons.Filled.PlayArrow,
                    contentDescription = if (uiState.isPreviewPlaying) {
                        stringResource(R.string.stop_preview)
                    } else {
                        stringResource(R.string.preview_shot)
                    },
                )
            }
        }
    }
}

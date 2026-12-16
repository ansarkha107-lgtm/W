package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.MirrorDisplayPrefs
import com.example.data.MirrorSettingsRepository
import com.example.data.TableSizeProfile
import com.example.geometry.AutoCandidate
import com.example.geometry.CueSpin
import com.example.geometry.LineStyle
import com.example.geometry.MirrorGeometrySolver
import com.example.geometry.MirrorShotSolution
import com.example.geometry.PocketId
import com.example.geometry.RailId
import com.example.geometry.ShotMode
import com.example.geometry.ShotPreset
import com.example.geometry.ShotPresets
import com.example.geometry.TABLE_W
import com.example.geometry.TableBall
import com.example.geometry.Vec2
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.atan2

data class MirrorUiState(
    val mode: ShotMode = ShotMode.BANK,
    val is16BallRack: Boolean = false,
    val balls: List<TableBall> = listOf(
        TableBall(0, ShotPresets.all.first().cueBall),
        TableBall(8, ShotPresets.all.first().objectBall),
    ),
    val selectedBallId: Int = 8,
    val targetBallId: Int = 8,
    val pocket: PocketId = ShotPresets.all.first().pocket,
    val rails: List<RailId> = ShotPresets.all.first().rails,
    val cueSpin: CueSpin = CueSpin(),
    val cueForcePercent: Float = 11f,
    val fineForceTune: Float = 0f,
    val isFrozen: Boolean = false,
    val isHudVisible: Boolean = true,
    val autoBallDetect: Boolean = false,
    val autoCushionShot: Boolean = false,
    val autoAimLock: Boolean = false,
    val showRangeOverlay: Boolean = true,
    val aimAngleDeg: Double = -22.0,
    val solution: MirrorShotSolution = MirrorGeometrySolver.solve(
        mode = ShotMode.BANK,
        cueBall = ShotPresets.all.first().cueBall,
        objectBall = ShotPresets.all.first().objectBall,
        pocket = ShotPresets.all.first().pocket,
        rails = ShotPresets.all.first().rails,
    ),
    val autoCandidates: List<AutoCandidate> = emptyList(),
    val displayPrefs: MirrorDisplayPrefs = MirrorDisplayPrefs(),
    val isPreviewPlaying: Boolean = false,
    val activePresetId: String? = ShotPresets.all.first().id,
) {
    val cueBall: Vec2
        get() = balls.firstOrNull { it.id == 0 }?.position ?: Vec2(200.0, 200.0)

    val targetObjectBall: Vec2
        get() = balls.firstOrNull { it.id == targetBallId }?.position
            ?: balls.firstOrNull { it.id != 0 }?.position
            ?: Vec2(400.0, 200.0)

    val effectiveForcePercent: Float
        get() = (cueForcePercent + fineForceTune).coerceIn(1f, 100f)

    val matchForceZoneLabel: String
        get() = when {
            effectiveForcePercent <= 11f -> "Match Start (1–11%)"
            effectiveForcePercent <= 45f -> "Touch Control"
            effectiveForcePercent <= 80f -> "Power Shot"
            else -> "Max Break"
        }

    val estimatedTravelDiamonds: Double
        get() = ((effectiveForcePercent / 100.0) * (displayPrefs.aimRange / TABLE_W) * 8.0)
}

class MirrorViewModel(application: Application) : AndroidViewModel(application) {

    private val settingsRepo = MirrorSettingsRepository(application.applicationContext)

    private data class CoreBoardState(
        val mode: ShotMode = ShotMode.BANK,
        val is16BallRack: Boolean = false,
        val balls: List<TableBall> = listOf(
            TableBall(0, ShotPresets.all.first().cueBall),
            TableBall(8, ShotPresets.all.first().objectBall),
        ),
        val selectedBallId: Int = 8,
        val targetBallId: Int = 8,
        val pocket: PocketId = ShotPresets.all.first().pocket,
        val rails: List<RailId> = ShotPresets.all.first().rails,
        val cueSpin: CueSpin = CueSpin(),
        val cueForcePercent: Float = 11f,
        val fineForceTune: Float = 0f,
        val isFrozen: Boolean = false,
        val isHudVisible: Boolean = true,
        val autoBallDetect: Boolean = false,
        val autoCushionShot: Boolean = false,
        val autoAimLock: Boolean = false,
        val showRangeOverlay: Boolean = true,
        val aimAngleDeg: Double = -22.0,
        val isPreviewPlaying: Boolean = false,
        val activePresetId: String? = ShotPresets.all.first().id,
    )

    private val boardState = MutableStateFlow(CoreBoardState())

    val uiState: StateFlow<MirrorUiState> = combine(
        boardState,
        settingsRepo.prefsFlow,
    ) { board, prefs ->
        val ballR = prefs.tableProfile.ballRadius
        val cuePos = board.balls.firstOrNull { it.id == 0 }?.position ?: Vec2(200.0, 200.0)

        var resolvedTargetId = board.targetBallId
        var resolvedPocket = board.pocket
        var resolvedRails = board.rails

        if (board.autoBallDetect && !board.autoAimLock) {
            val autoPick = MirrorGeometrySolver.autoDetectBestShot(
                mode = board.mode,
                cueBall = cuePos,
                balls = board.balls,
                preferredPocket = if (board.autoCushionShot) null else board.pocket,
                spin = board.cueSpin,
                ballR = ballR,
            )
            if (autoPick != null) {
                resolvedTargetId = autoPick.first
                if (board.autoCushionShot) {
                    resolvedPocket = autoPick.second.solution.pocket
                    resolvedRails = autoPick.second.rails
                }
            }
        } else if (board.autoCushionShot && !board.autoAimLock) {
            val targetPos = board.balls.firstOrNull { it.id == resolvedTargetId }?.position
                ?: board.balls.firstOrNull { it.id != 0 }?.position
                ?: Vec2(400.0, 200.0)
            val obstacles = board.balls.filter { it.id != 0 && it.id != resolvedTargetId && !it.isPocketed }
                .map { it.position }
            val best = MirrorGeometrySolver.findBestCandidates(
                mode = board.mode,
                cueBall = cuePos,
                objectBall = targetPos,
                pocket = board.pocket,
                targetBallId = resolvedTargetId,
                obstacleBalls = obstacles,
                spin = board.cueSpin,
                ballR = ballR,
                maxResults = 1,
            ).firstOrNull()
            if (best != null) {
                resolvedRails = best.rails
            }
        }

        val targetBall = board.balls.firstOrNull { it.id == resolvedTargetId }
            ?: board.balls.firstOrNull { it.id != 0 }
            ?: TableBall(8, Vec2(400.0, 200.0))

        val obstacles = board.balls
            .filter { it.id != 0 && it.id != targetBall.id && !it.isPocketed }
            .map { it.position }

        val solution = if (board.autoAimLock) {
            MirrorGeometrySolver.solveFromAimAngle(
                cueBall = cuePos,
                aimAngleDeg = board.aimAngleDeg,
                balls = board.balls,
                maxBounces = resolvedRails.size.coerceIn(1, 3),
                rangeDistance = prefs.aimRange.toDouble(),
                spin = board.cueSpin,
                ballR = ballR,
            )
        } else {
            MirrorGeometrySolver.solve(
                mode = board.mode,
                cueBall = cuePos,
                objectBall = targetBall.position,
                pocket = resolvedPocket,
                rails = resolvedRails,
                targetBallId = targetBall.id,
                obstacleBalls = obstacles,
                spin = board.cueSpin,
                ballR = ballR,
            )
        }

        val candidates = MirrorGeometrySolver.findBestCandidates(
            mode = board.mode,
            cueBall = cuePos,
            objectBall = targetBall.position,
            pocket = resolvedPocket,
            targetBallId = targetBall.id,
            obstacleBalls = obstacles,
            spin = board.cueSpin,
            ballR = ballR,
            maxResults = 4,
        )

        MirrorUiState(
            mode = board.mode,
            is16BallRack = board.is16BallRack,
            balls = board.balls,
            selectedBallId = board.selectedBallId,
            targetBallId = solution.targetBallId,
            pocket = solution.pocket,
            rails = if (board.autoAimLock) solution.requestedRails else resolvedRails,
            cueSpin = board.cueSpin,
            cueForcePercent = board.cueForcePercent,
            fineForceTune = board.fineForceTune,
            isFrozen = board.isFrozen,
            isHudVisible = board.isHudVisible,
            autoBallDetect = board.autoBallDetect,
            autoCushionShot = board.autoCushionShot,
            autoAimLock = board.autoAimLock,
            showRangeOverlay = board.showRangeOverlay,
            aimAngleDeg = if (board.autoAimLock) board.aimAngleDeg else solution.aimAngleDeg,
            solution = solution,
            autoCandidates = candidates,
            displayPrefs = prefs,
            isPreviewPlaying = board.isPreviewPlaying,
            activePresetId = board.activePresetId,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MirrorUiState(),
    )

    fun setMode(mode: ShotMode) {
        boardState.update {
            it.copy(mode = mode, autoAimLock = false, isPreviewPlaying = false, activePresetId = null)
        }
    }

    fun toggleFreeze() {
        boardState.update { it.copy(isFrozen = !it.isFrozen) }
    }

    fun toggleHudVisible() {
        boardState.update { it.copy(isHudVisible = !it.isHudVisible) }
    }

    fun toggleRangeOverlay() {
        boardState.update { it.copy(showRangeOverlay = !it.showRangeOverlay) }
    }

    fun toggle16BallRack() {
        boardState.update { cur ->
            val nextRack = !cur.is16BallRack
            val cuePos = cur.balls.firstOrNull { it.id == 0 }?.position ?: Vec2(200.0, 200.0)
            val newBalls = if (nextRack) {
                MirrorGeometrySolver.createStandard16BallRack(cuePos)
            } else {
                val objPos = cur.balls.firstOrNull { it.id == cur.targetBallId }?.position
                    ?: ShotPresets.all.first().objectBall
                listOf(TableBall(0, cuePos), TableBall(8, objPos))
            }
            cur.copy(
                is16BallRack = nextRack,
                balls = newBalls,
                selectedBallId = if (nextRack) 1 else 8,
                targetBallId = if (nextRack) 1 else 8,
                isPreviewPlaying = false,
                activePresetId = null,
            )
        }
    }

    fun selectBall(ballId: Int) {
        boardState.update { cur ->
            cur.copy(
                selectedBallId = ballId,
                targetBallId = if (ballId != 0) ballId else cur.targetBallId,
            )
        }
    }

    fun updateBallPosition(ballId: Int, rawPosition: Vec2) {
        if (boardState.value.isFrozen) return
        val ballR = uiState.value.displayPrefs.tableProfile.ballRadius
        boardState.update { cur ->
            val others = cur.balls.filter { it.id != ballId && !it.isPocketed }.map { it.position }
            val clamped = clampWithoutAnyOverlap(rawPosition, others, ballR)
            val updated = cur.balls.map { b ->
                if (b.id == ballId) b.copy(position = clamped) else b
            }
            cur.copy(
                balls = updated,
                selectedBallId = ballId,
                targetBallId = if (ballId != 0) ballId else cur.targetBallId,
                isPreviewPlaying = false,
                activePresetId = null,
            )
        }
    }

    fun nudgeSelectedBall(dx: Double, dy: Double) {
        if (boardState.value.isFrozen) return
        val cur = boardState.value
        val target = cur.balls.firstOrNull { it.id == cur.selectedBallId } ?: return
        updateBallPosition(target.id, Vec2(target.position.x + dx, target.position.y + dy))
    }

    fun selectPocket(pocket: PocketId) {
        boardState.update {
            it.copy(
                pocket = pocket,
                autoAimLock = false,
                isPreviewPlaying = false,
                activePresetId = null,
            )
        }
    }

    fun addRail(rail: RailId) {
        boardState.update { current ->
            if (current.rails.size >= 3) return@update current
            if (current.rails.lastOrNull() == rail) return@update current
            current.copy(
                rails = current.rails + rail,
                autoCushionShot = false,
                isPreviewPlaying = false,
                activePresetId = null,
            )
        }
    }

    fun setRails(rails: List<RailId>) {
        boardState.update {
            it.copy(
                rails = rails,
                autoCushionShot = false,
                autoAimLock = false,
                isPreviewPlaying = false,
                activePresetId = null,
            )
        }
    }

    fun undoRail() {
        boardState.update { current ->
            if (current.rails.isEmpty()) return@update current
            current.copy(
                rails = current.rails.dropLast(1),
                autoCushionShot = false,
                isPreviewPlaying = false,
                activePresetId = null,
            )
        }
    }

    fun clearRails() {
        boardState.update {
            it.copy(rails = emptyList(), autoCushionShot = false, isPreviewPlaying = false, activePresetId = null)
        }
    }

    fun applyBestCandidate() {
        val best = uiState.value.autoCandidates.firstOrNull() ?: return
        boardState.update {
            it.copy(rails = best.rails, autoAimLock = false, isPreviewPlaying = false, activePresetId = null)
        }
    }

    fun toggleAutoBallDetect() {
        boardState.update { it.copy(autoBallDetect = !it.autoBallDetect) }
    }

    fun toggleAutoCushionShot() {
        boardState.update { it.copy(autoCushionShot = !it.autoCushionShot, autoAimLock = false) }
    }

    fun toggleAutoAimLock() {
        boardState.update { cur ->
            val next = !cur.autoAimLock
            val currentAngle = uiState.value.solution.aimAngleDeg
            cur.copy(autoAimLock = next, aimAngleDeg = currentAngle)
        }
    }

    fun snapAimLockToTargetBall() {
        val state = uiState.value
        val dir = state.targetObjectBall - state.cueBall
        val deg = Math.toDegrees(atan2(dir.y, dir.x))
        boardState.update {
            it.copy(autoAimLock = true, aimAngleDeg = deg, isPreviewPlaying = false)
        }
    }

    fun adjustAimAngle(deltaDeg: Double) {
        boardState.update { cur ->
            val base = if (cur.autoAimLock) cur.aimAngleDeg else uiState.value.solution.aimAngleDeg
            var nextAngle = (base + deltaDeg) % 360.0
            if (nextAngle > 180.0) nextAngle -= 360.0
            if (nextAngle < -180.0) nextAngle += 360.0
            cur.copy(autoAimLock = true, aimAngleDeg = nextAngle, isPreviewPlaying = false)
        }
    }

    fun setCueSpin(side: Double, vertical: Double) {
        boardState.update {
            it.copy(
                cueSpin = CueSpin(
                    sideEnglish = side.coerceIn(-1.0, 1.0),
                    verticalSpin = vertical.coerceIn(-1.0, 1.0),
                ),
            )
        }
    }

    fun setCueForcePercent(percent: Float) {
        boardState.update { it.copy(cueForcePercent = percent.coerceIn(1f, 100f)) }
    }

    fun setFineForceTune(delta: Float) {
        boardState.update { it.copy(fineForceTune = delta.coerceIn(-25f, 25f)) }
    }

    fun applyPreset(preset: ShotPreset) {
        boardState.update {
            it.copy(
                mode = preset.mode,
                is16BallRack = false,
                balls = listOf(
                    TableBall(0, preset.cueBall),
                    TableBall(8, preset.objectBall),
                ),
                selectedBallId = 8,
                targetBallId = 8,
                pocket = preset.pocket,
                rails = preset.rails,
                autoAimLock = false,
                autoBallDetect = false,
                autoCushionShot = false,
                isFrozen = false,
                isPreviewPlaying = false,
                activePresetId = preset.id,
            )
        }
    }

    fun setPreviewPlaying(playing: Boolean) {
        boardState.update { it.copy(isPreviewPlaying = playing) }
    }

    fun toggleMirrorTable() {
        val next = !uiState.value.displayPrefs.showMirrorTable
        viewModelScope.launch { settingsRepo.setShowMirrorTable(next) }
    }

    fun toggleDiamondLabels() {
        val next = !uiState.value.displayPrefs.showDiamondLabels
        viewModelScope.launch { settingsRepo.setShowDiamondLabels(next) }
    }

    fun toggleTableOrientation() {
        val next = !uiState.value.displayPrefs.verticalTableInPortrait
        viewModelScope.launch { settingsRepo.setVerticalTableInPortrait(next) }
    }

    fun setLineStyle(style: LineStyle) {
        viewModelScope.launch { settingsRepo.setLineStyle(style) }
    }

    fun setLineThickness(thickness: Float) {
        viewModelScope.launch { settingsRepo.setLineThickness(thickness) }
    }

    fun setAimRange(range: Float) {
        viewModelScope.launch { settingsRepo.setAimRange(range) }
    }

    fun toggleLinesAlways() {
        val next = !uiState.value.displayPrefs.showLinesAlways
        viewModelScope.launch { settingsRepo.setShowLinesAlways(next) }
    }

    fun toggleAimWheel() {
        val next = !uiState.value.displayPrefs.showAimWheel
        viewModelScope.launch { settingsRepo.setShowAimWheel(next) }
    }

    fun toggleAimOverlay() {
        val next = !uiState.value.displayPrefs.showAimOverlay
        viewModelScope.launch { settingsRepo.setShowAimOverlay(next) }
    }

    fun setOverlayOpacity(opacity: Float) {
        viewModelScope.launch { settingsRepo.setOverlayOpacity(opacity) }
    }

    fun setPhoneScaleFactor(scale: Float) {
        viewModelScope.launch { settingsRepo.setPhoneScaleFactor(scale) }
    }

    fun setTableProfile(profile: TableSizeProfile) {
        viewModelScope.launch { settingsRepo.setTableProfile(profile) }
    }

    private fun clampWithoutAnyOverlap(candidate: Vec2, others: List<Vec2>, ballR: Double): Vec2 {
        var pos = MirrorGeometrySolver.clampBall(candidate, ballR)
        val minDist = ballR * 2.04
        for (other in others) {
            val delta = pos - other
            val dist = delta.length()
            if (dist < minDist) {
                val pushDir = if (dist > 1e-4) delta.normalized() else Vec2(1.0, 0.0)
                pos = MirrorGeometrySolver.clampBall(other + pushDir * minDist, ballR)
            }
        }
        return pos
    }
}

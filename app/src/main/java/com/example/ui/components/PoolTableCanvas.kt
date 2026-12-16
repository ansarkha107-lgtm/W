package com.example.ui.components

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.geometry.BALL_R
import com.example.geometry.LineStyle
import com.example.geometry.MirrorShotSolution
import com.example.geometry.PocketId
import com.example.geometry.RailId
import com.example.geometry.ShotMode
import com.example.geometry.ShotWarning
import com.example.geometry.TABLE_H
import com.example.geometry.TABLE_W
import com.example.geometry.TableBall
import com.example.geometry.Vec2
import com.example.ui.theme.CueBallIvory
import com.example.ui.theme.CueBallShadow
import com.example.ui.theme.CueIceBlue
import com.example.ui.theme.CushionLip
import com.example.ui.theme.FeltCenter
import com.example.ui.theme.FeltEdge
import com.example.ui.theme.GhostTableOverlay
import com.example.ui.theme.LaserEmerald
import com.example.ui.theme.MutedSlateText
import com.example.ui.theme.ObjectBallCrimson
import com.example.ui.theme.PocketRing
import com.example.ui.theme.PocketWell
import com.example.ui.theme.RailTrimGold
import com.example.ui.theme.RailWoodDark
import com.example.ui.theme.RailWoodLight
import com.example.ui.theme.ShotAlertCoral
import com.example.ui.theme.TournamentGold
import com.example.ui.theme.poolBallColor
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

private class TableViewportMapper(
    val isVertical: Boolean,
    val scale: Float,
    private val originScreenX: Float,
    private val originScreenY: Float,
) {
    fun toScreen(pt: Vec2): Offset {
        return if (!isVertical) {
            Offset(
                x = originScreenX + (pt.x * scale).toFloat(),
                y = originScreenY + (pt.y * scale).toFloat(),
            )
        } else {
            Offset(
                x = originScreenX + ((TABLE_H - pt.y) * scale).toFloat(),
                y = originScreenY + (pt.x * scale).toFloat(),
            )
        }
    }

    fun toLogical(screen: Offset): Vec2 {
        return if (!isVertical) {
            Vec2(
                x = ((screen.x - originScreenX) / scale).toDouble(),
                y = ((screen.y - originScreenY) / scale).toDouble(),
            )
        } else {
            val rx = (screen.x - originScreenX) / scale
            val ry = (screen.y - originScreenY) / scale
            Vec2(
                x = ry.toDouble(),
                y = (TABLE_H - rx),
            )
        }
    }

    fun toScreenRect(left: Double, top: Double, right: Double, bottom: Double): Rect {
        val p1 = toScreen(Vec2(left, top))
        val p2 = toScreen(Vec2(right, bottom))
        return Rect(
            left = min(p1.x, p2.x),
            top = min(p1.y, p2.y),
            right = max(p1.x, p2.x),
            bottom = max(p1.y, p2.y),
        )
    }

    companion object {
        fun create(
            canvasSize: Size,
            isVertical: Boolean,
            solution: MirrorShotSolution,
            showMirrorTable: Boolean,
            railPaddingPx: Float,
            phoneScaleFactor: Float = 1.0f,
        ): TableViewportMapper {
            var minX = 0.0
            var minY = 0.0
            var maxX = TABLE_W
            var maxY = TABLE_H

            if (showMirrorTable && solution.unfoldedRooms.isNotEmpty()) {
                val room = solution.unfoldedRooms.first()
                minX = min(minX, min(room.bounds.left, room.bounds.right))
                maxX = max(maxX, max(room.bounds.left, room.bounds.right))
                minY = min(minY, min(room.bounds.top, room.bounds.bottom))
                maxY = max(maxY, max(room.bounds.top, room.bounds.bottom))
            }

            val availW = (canvasSize.width - railPaddingPx * 2f).coerceAtLeast(100f)
            val availH = (canvasSize.height - railPaddingPx * 2f).coerceAtLeast(100f)

            val spanLogicalW = if (!isVertical) (maxX - minX) else (maxY - minY)
            val spanLogicalH = if (!isVertical) (maxY - minY) else (maxX - minX)

            val fitScale = min(availW / spanLogicalW.toFloat(), availH / spanLogicalH.toFloat())
            val singleTableW = if (!isVertical) TABLE_W.toFloat() else TABLE_H.toFloat()
            val singleTableH = if (!isVertical) TABLE_H.toFloat() else TABLE_W.toFloat()
            val fullScale = min(availW / singleTableW, availH / singleTableH)
            val scale = max(fitScale, fullScale * 0.56f) * phoneScaleFactor.coerceIn(0.8f, 1.15f)

            val totalDrawW = spanLogicalW.toFloat() * scale
            val totalDrawH = spanLogicalH.toFloat() * scale
            val startX = (canvasSize.width - totalDrawW) / 2f
            val startY = (canvasSize.height - totalDrawH) / 2f

            val originScreenX = if (!isVertical) {
                startX - (minX.toFloat() * scale)
            } else {
                startX + (maxY.toFloat() - TABLE_H.toFloat()) * scale
            }
            val originScreenY = if (!isVertical) {
                startY - (minY.toFloat() * scale)
            } else {
                startY - (minX.toFloat() * scale)
            }

            return TableViewportMapper(
                isVertical = isVertical,
                scale = scale,
                originScreenX = originScreenX,
                originScreenY = originScreenY,
            )
        }
    }
}

@Composable
fun PoolTableCanvas(
    balls: List<TableBall>,
    solution: MirrorShotSolution,
    selectedBallId: Int,
    targetBallId: Int,
    ballRadius: Double,
    phoneScaleFactor: Float,
    aimRange: Float,
    isVertical: Boolean,
    isFrozen: Boolean,
    autoAimLock: Boolean,
    showAimOverlay: Boolean,
    showRangeOverlay: Boolean,
    showMirrorTable: Boolean,
    showDiamondLabels: Boolean,
    showLinesAlways: Boolean,
    lineStyle: LineStyle,
    lineThicknessDp: Float,
    cueForcePercent: Float,
    isPreviewPlaying: Boolean,
    onDragBall: (Int, Vec2) -> Unit,
    onSelectBall: (Int) -> Unit,
    onSelectPocket: (PocketId) -> Unit,
    onPreviewFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val latestBalls by rememberUpdatedState(balls)
    val latestSolution by rememberUpdatedState(solution)
    val latestVertical by rememberUpdatedState(isVertical)
    val latestShowMirror by rememberUpdatedState(showAimOverlay && showMirrorTable)
    val latestFrozen by rememberUpdatedState(isFrozen)
    val latestPhoneScale by rememberUpdatedState(phoneScaleFactor)
    val latestBallRadius by rememberUpdatedState(ballRadius)

    val animProgress = remember { Animatable(0f) }
    LaunchedEffect(isPreviewPlaying, solution, cueForcePercent) {
        if (isPreviewPlaying) {
            animProgress.snapTo(0f)
            // Higher cue force plays faster!
            val duration = (2200 - (cueForcePercent * 12)).toInt().coerceIn(850, 2200)
            animProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = duration, easing = FastOutSlowInEasing),
            )
            onPreviewFinished()
        } else {
            animProgress.snapTo(0f)
        }
    }

    val pulseTransition = rememberInfiniteTransition(label = "pocket_pulse")
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.9f,
        animationSpec = infiniteRepeatable(
            animation = tween(1100, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulse_alpha",
    )

    val railTextPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }
    }

    val badgeTextPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }
    }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .testTag("pool_table_canvas")
            .pointerInput(Unit) {
                detectTapGestures { tapOffset ->
                    val railPad = 24.dp.toPx()
                    val mapper = TableViewportMapper.create(
                        canvasSize = Size(size.width.toFloat(), size.height.toFloat()),
                        isVertical = latestVertical,
                        solution = latestSolution,
                        showMirrorTable = latestShowMirror,
                        railPaddingPx = railPad,
                        phoneScaleFactor = latestPhoneScale,
                    )
                    val ballTapThreshold = max(24.dp.toPx(), (latestBallRadius * 2.1).toFloat() * mapper.scale)
                    val hitBall = latestBalls
                        .filter { !it.isPocketed }
                        .minByOrNull { b ->
                            val bs = mapper.toScreen(b.position)
                            hypot(tapOffset.x - bs.x, tapOffset.y - bs.y)
                        }

                    if (hitBall != null) {
                        val bs = mapper.toScreen(hitBall.position)
                        if (hypot(tapOffset.x - bs.x, tapOffset.y - bs.y) <= ballTapThreshold) {
                            onSelectBall(hitBall.id)
                            return@detectTapGestures
                        }
                    }

                    if (!latestFrozen) {
                        val pocketTapThreshold = 30.dp.toPx()
                        val hitPocket = PocketId.entries.minByOrNull { pocket ->
                            val ps = mapper.toScreen(pocket.position)
                            hypot(tapOffset.x - ps.x, tapOffset.y - ps.y)
                        }
                        if (hitPocket != null) {
                            val ps = mapper.toScreen(hitPocket.position)
                            if (hypot(tapOffset.x - ps.x, tapOffset.y - ps.y) <= pocketTapThreshold) {
                                onSelectPocket(hitPocket)
                            }
                        }
                    }
                }
            }
            .pointerInput(Unit) {
                var activeDragBallId: Int? = null
                detectDragGestures(
                    onDragStart = { startOffset ->
                        if (latestFrozen) {
                            activeDragBallId = null
                            return@detectDragGestures
                        }
                        val railPad = 24.dp.toPx()
                        val mapper = TableViewportMapper.create(
                            canvasSize = Size(size.width.toFloat(), size.height.toFloat()),
                            isVertical = latestVertical,
                            solution = latestSolution,
                            showMirrorTable = latestShowMirror,
                            railPaddingPx = railPad,
                            phoneScaleFactor = latestPhoneScale,
                        )
                        val threshold = max(32.dp.toPx(), (latestBallRadius * 2.8).toFloat() * mapper.scale)
                        val closest = latestBalls
                            .filter { !it.isPocketed }
                            .minByOrNull { b ->
                                val bs = mapper.toScreen(b.position)
                                hypot(startOffset.x - bs.x, startOffset.y - bs.y)
                            }
                        if (closest != null) {
                            val bs = mapper.toScreen(closest.position)
                            if (hypot(startOffset.x - bs.x, startOffset.y - bs.y) <= threshold) {
                                activeDragBallId = closest.id
                                onSelectBall(closest.id)
                            } else {
                                activeDragBallId = null
                            }
                        }
                    },
                    onDragEnd = { activeDragBallId = null },
                    onDragCancel = { activeDragBallId = null },
                    onDrag = { change, _ ->
                        if (latestFrozen) return@detectDragGestures
                        val dragId = activeDragBallId ?: return@detectDragGestures
                        change.consume()
                        val railPad = 24.dp.toPx()
                        val mapper = TableViewportMapper.create(
                            canvasSize = Size(size.width.toFloat(), size.height.toFloat()),
                            isVertical = latestVertical,
                            solution = latestSolution,
                            showMirrorTable = latestShowMirror,
                            railPaddingPx = railPad,
                            phoneScaleFactor = latestPhoneScale,
                        )
                        val logicalPt = mapper.toLogical(change.position)
                        onDragBall(dragId, logicalPt)
                    },
                )
            },
    ) {
        val railPad = 24.dp.toPx()
        val mapper = TableViewportMapper.create(
            canvasSize = size,
            isVertical = isVertical,
            solution = solution,
            showMirrorTable = showAimOverlay && showMirrorTable,
            railPaddingPx = railPad,
            phoneScaleFactor = phoneScaleFactor,
        )

        clipRect {
            if (showAimOverlay && showMirrorTable && solution.unfoldedRooms.isNotEmpty() && (showLinesAlways || !isPreviewPlaying)) {
                drawUnfoldedMirrorRooms(mapper, solution)
            }

            drawRealPoolTable(
                mapper = mapper,
                solution = solution,
                ballRadius = ballRadius,
                pulseAlpha = pulseAlpha,
                showDiamondLabels = showDiamondLabels,
                railTextPaint = railTextPaint,
            )

            if (showAimOverlay && showRangeOverlay && (showLinesAlways || !isPreviewPlaying)) {
                val cueScreen = mapper.toScreen(solution.cueBall)
                val rangeRadiusPx = ((cueForcePercent / 100f) * aimRange * 0.45f * mapper.scale)
                    .coerceAtLeast((ballRadius * 2.2).toFloat() * mapper.scale)
                drawCircle(
                    color = CueIceBlue.copy(alpha = 0.22f),
                    radius = rangeRadiusPx,
                    center = cueScreen,
                    style = Stroke(
                        width = 1.2.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f),
                    ),
                )
            }

            if (showAimOverlay && (showLinesAlways || !isPreviewPlaying)) {
                drawShotGeometry(
                    mapper = mapper,
                    solution = solution,
                    ballRadius = ballRadius,
                    lineStyle = lineStyle,
                    lineThicknessDp = lineThicknessDp,
                    cueForcePercent = cueForcePercent,
                    badgeTextPaint = badgeTextPaint,
                )
            }

            val (animCue, animTargetObj, contactFlash) = if (isPreviewPlaying) {
                computeAnimatedPositions(solution, animProgress.value)
            } else {
                Triple(solution.cueBall, solution.objectBall, 0f)
            }

            if (contactFlash > 0f) {
                val contactPt = mapper.toScreen(solution.ghostBall)
                drawCircle(
                    color = TournamentGold.copy(alpha = contactFlash * 0.85f),
                    radius = (ballRadius * (1.2 + (1f - contactFlash) * 2.2)).toFloat() * mapper.scale,
                    center = contactPt,
                    style = Stroke(width = 2.5.dp.toPx()),
                )
            }

            val ballRadiusPx = (ballRadius * mapper.scale).toFloat()

            // Draw all object balls (1..15)
            balls.filter { it.id != 0 && !it.isPocketed }.forEach { ball ->
                val pos = if (isPreviewPlaying && ball.id == targetBallId) animTargetObj else ball.position
                val isSelected = !isPreviewPlaying && ball.id == selectedBallId
                val isTargeted = ball.id == targetBallId
                val screenPos = mapper.toScreen(pos)
                drawNumberedBall(
                    ballId = ball.id,
                    center = screenPos,
                    radius = ballRadiusPx,
                    isSelected = isSelected,
                    isTargeted = isTargeted,
                    isFrozen = isFrozen,
                    badgeTextPaint = badgeTextPaint,
                )
                if (autoAimLock && isTargeted) {
                    drawLockReticle(center = screenPos, radius = ballRadiusPx * 1.65f, color = CueIceBlue)
                }
            }

            // Draw Cue Ball on top
            drawCueBall(
                center = mapper.toScreen(animCue),
                radius = ballRadiusPx,
                isSelected = !isPreviewPlaying && selectedBallId == 0,
                isFrozen = isFrozen,
            )
        }
    }
}

private fun DrawScope.drawUnfoldedMirrorRooms(
    mapper: TableViewportMapper,
    solution: MirrorShotSolution,
) {
    solution.unfoldedRooms.forEachIndexed { idx, room ->
        val rect = mapper.toScreenRect(
            room.bounds.left,
            room.bounds.top,
            room.bounds.right,
            room.bounds.bottom,
        )
        val alpha = (0.36f - idx * 0.1f).coerceAtLeast(0.14f)
        drawRect(
            color = GhostTableOverlay.copy(alpha = alpha),
            topLeft = rect.topLeft,
            size = rect.size,
        )
        drawRect(
            color = TournamentGold.copy(alpha = 0.45f),
            topLeft = rect.topLeft,
            size = rect.size,
            style = Stroke(
                width = 1.5.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f),
            ),
        )
    }

    val originPx = mapper.toScreen(solution.origin)
    val virtualPx = mapper.toScreen(solution.virtualTarget)
    drawLine(
        color = TournamentGold.copy(alpha = 0.65f),
        start = originPx,
        end = virtualPx,
        strokeWidth = 1.75.dp.toPx(),
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), 0f),
        cap = StrokeCap.Round,
    )
    drawCircle(
        color = TournamentGold.copy(alpha = 0.25f),
        radius = (BALL_R * 1.45f).toFloat() * mapper.scale,
        center = virtualPx,
    )
    drawCircle(
        color = TournamentGold,
        radius = (BALL_R * 0.7f).toFloat() * mapper.scale,
        center = virtualPx,
        style = Stroke(width = 2.dp.toPx()),
    )
}

private fun DrawScope.drawRealPoolTable(
    mapper: TableViewportMapper,
    solution: MirrorShotSolution,
    ballRadius: Double,
    pulseAlpha: Float,
    showDiamondLabels: Boolean,
    railTextPaint: Paint,
) {
    val feltRect = mapper.toScreenRect(0.0, 0.0, TABLE_W, TABLE_H)
    val frameThickness = (18.dp.toPx()).coerceAtMost(feltRect.width * 0.09f).coerceAtLeast(12.dp.toPx())
    val outerRect = Rect(
        left = feltRect.left - frameThickness,
        top = feltRect.top - frameThickness,
        right = feltRect.right + frameThickness,
        bottom = feltRect.bottom + frameThickness,
    )

    drawRoundRect(
        brush = Brush.linearGradient(
            colors = listOf(RailWoodLight, RailWoodDark),
            start = outerRect.topLeft,
            end = outerRect.bottomRight,
        ),
        topLeft = outerRect.topLeft,
        size = outerRect.size,
        cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx()),
    )
    drawRoundRect(
        color = RailTrimGold.copy(alpha = 0.28f),
        topLeft = outerRect.topLeft,
        size = outerRect.size,
        cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx()),
        style = Stroke(width = 1.2.dp.toPx()),
    )

    drawRect(
        brush = Brush.radialGradient(
            colors = listOf(FeltCenter, FeltEdge),
            center = feltRect.center,
            radius = max(feltRect.width, feltRect.height) * 0.72f,
        ),
        topLeft = feltRect.topLeft,
        size = feltRect.size,
    )

    val cushionRect = mapper.toScreenRect(ballRadius, ballRadius, TABLE_W - ballRadius, TABLE_H - ballRadius)
    drawRect(
        color = CushionLip.copy(alpha = 0.65f),
        topLeft = feltRect.topLeft,
        size = feltRect.size,
        style = Stroke(width = 2.dp.toPx()),
    )
    drawRect(
        color = LaserEmerald.copy(alpha = 0.14f),
        topLeft = cushionRect.topLeft,
        size = cushionRect.size,
        style = Stroke(
            width = 1.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f),
        ),
    )

    val headTop = mapper.toScreen(Vec2(TABLE_W * 0.25, 0.0))
    val headBot = mapper.toScreen(Vec2(TABLE_W * 0.25, TABLE_H))
    drawLine(
        color = Color.White.copy(alpha = 0.10f),
        start = headTop,
        end = headBot,
        strokeWidth = 1.dp.toPx(),
    )
    val footSpot = mapper.toScreen(Vec2(TABLE_W * 0.75, TABLE_H * 0.5))
    drawCircle(
        color = Color.White.copy(alpha = 0.18f),
        radius = 2.5.dp.toPx(),
        center = footSpot,
    )

    val diamondColor = RailTrimGold.copy(alpha = 0.85f)
    val railOffsetPx = frameThickness * 0.5f

    railTextPaint.color = RailTrimGold.copy(alpha = 0.85f).toArgb()
    railTextPaint.textSize = (frameThickness * 0.44f).coerceIn(16f, 26f)

    for (d in 1..7) {
        if (d == 4) continue
        val lx = (d / 8.0) * TABLE_W
        drawDiamondInlay(mapper, Vec2(lx, 0.0), RailId.TOP, railOffsetPx, diamondColor)
        drawDiamondInlay(mapper, Vec2(lx, TABLE_H), RailId.BOTTOM, railOffsetPx, diamondColor)
        if (showDiamondLabels) {
            drawRailNumber(mapper, Vec2(lx, 0.0), RailId.TOP, railOffsetPx * 1.4f, "$d", railTextPaint)
            drawRailNumber(mapper, Vec2(lx, TABLE_H), RailId.BOTTOM, railOffsetPx * 1.4f, "$d", railTextPaint)
        }
    }
    for (d in 1..3) {
        val ly = (d / 4.0) * TABLE_H
        drawDiamondInlay(mapper, Vec2(0.0, ly), RailId.LEFT, railOffsetPx, diamondColor)
        drawDiamondInlay(mapper, Vec2(TABLE_W, ly), RailId.RIGHT, railOffsetPx, diamondColor)
        if (showDiamondLabels) {
            drawRailNumber(mapper, Vec2(0.0, ly), RailId.LEFT, railOffsetPx * 1.35f, "$d", railTextPaint)
            drawRailNumber(mapper, Vec2(TABLE_W, ly), RailId.RIGHT, railOffsetPx * 1.35f, "$d", railTextPaint)
        }
    }

    railTextPaint.color = MutedSlateText.copy(alpha = 0.72f).toArgb()
    railTextPaint.textSize = (frameThickness * 0.48f).coerceIn(18f, 28f)
    drawRailLabel(mapper, Vec2(TABLE_W * 0.375, 0.0), RailId.TOP, railOffsetPx * 0.1f, "TOP", railTextPaint)
    drawRailLabel(mapper, Vec2(TABLE_W * 0.375, TABLE_H), RailId.BOTTOM, railOffsetPx * 0.1f, "BOT", railTextPaint)
    drawRailLabel(mapper, Vec2(0.0, TABLE_H * 0.5), RailId.LEFT, railOffsetPx * 0.1f, "L", railTextPaint)
    drawRailLabel(mapper, Vec2(TABLE_W, TABLE_H * 0.5), RailId.RIGHT, railOffsetPx * 0.1f, "R", railTextPaint)

    val pocketRadius = (ballRadius * 1.62).toFloat() * mapper.scale
    PocketId.entries.forEach { pocket ->
        val center = mapper.toScreen(pocket.position)
        val isTarget = pocket == solution.pocket || pocket == solution.predictedDestinationPocket
        if (isTarget) {
            drawCircle(
                color = LaserEmerald.copy(alpha = pulseAlpha * 0.35f),
                radius = pocketRadius * 1.5f,
                center = center,
            )
            drawCircle(
                color = LaserEmerald.copy(alpha = pulseAlpha),
                radius = pocketRadius * 1.2f,
                center = center,
                style = Stroke(width = 2.2.dp.toPx()),
            )
        }
        drawCircle(
            color = PocketRing,
            radius = pocketRadius * 1.08f,
            center = center,
        )
        drawCircle(
            color = PocketWell,
            radius = pocketRadius * 0.92f,
            center = center,
        )
    }
}

private fun DrawScope.drawDiamondInlay(
    mapper: TableViewportMapper,
    edgeLogical: Vec2,
    rail: RailId,
    offsetPx: Float,
    color: Color,
) {
    val edgePx = mapper.toScreen(edgeLogical)
    val center = offsetOutsideRail(edgePx, rail, mapper.isVertical, offsetPx)
    val r = 2.8.dp.toPx()
    val path = Path().apply {
        moveTo(center.x, center.y - r)
        lineTo(center.x + r, center.y)
        lineTo(center.x, center.y + r)
        lineTo(center.x - r, center.y)
        close()
    }
    drawPath(path = path, color = color)
}

private fun DrawScope.drawRailNumber(
    mapper: TableViewportMapper,
    edgeLogical: Vec2,
    rail: RailId,
    offsetPx: Float,
    text: String,
    paint: Paint,
) {
    val edgePx = mapper.toScreen(edgeLogical)
    val pos = offsetOutsideRail(edgePx, rail, mapper.isVertical, offsetPx)
    val baseline = pos.y - (paint.descent() + paint.ascent()) / 2f
    drawContext.canvas.nativeCanvas.drawText(text, pos.x, baseline, paint)
}

private fun DrawScope.drawRailLabel(
    mapper: TableViewportMapper,
    edgeLogical: Vec2,
    rail: RailId,
    offsetPx: Float,
    text: String,
    paint: Paint,
) {
    val edgePx = mapper.toScreen(edgeLogical)
    val insetPos = offsetOutsideRail(edgePx, rail, mapper.isVertical, -12.dp.toPx() - offsetPx)
    val baseline = insetPos.y - (paint.descent() + paint.ascent()) / 2f
    drawContext.canvas.nativeCanvas.drawText(text, insetPos.x, baseline, paint)
}

private fun offsetOutsideRail(
    edgePx: Offset,
    rail: RailId,
    isVertical: Boolean,
    dist: Float,
): Offset {
    return if (!isVertical) {
        when (rail) {
            RailId.TOP -> Offset(edgePx.x, edgePx.y - dist)
            RailId.BOTTOM -> Offset(edgePx.x, edgePx.y + dist)
            RailId.LEFT -> Offset(edgePx.x - dist, edgePx.y)
            RailId.RIGHT -> Offset(edgePx.x + dist, edgePx.y)
        }
    } else {
        when (rail) {
            RailId.TOP -> Offset(edgePx.x + dist, edgePx.y)
            RailId.BOTTOM -> Offset(edgePx.x - dist, edgePx.y)
            RailId.LEFT -> Offset(edgePx.x, edgePx.y - dist)
            RailId.RIGHT -> Offset(edgePx.x, edgePx.y + dist)
        }
    }
}

private fun DrawScope.drawShotGeometry(
    mapper: TableViewportMapper,
    solution: MirrorShotSolution,
    ballRadius: Double,
    lineStyle: LineStyle,
    lineThicknessDp: Float,
    cueForcePercent: Float,
    badgeTextPaint: Paint,
) {
    val hasIssue = ShotWarning.SEQUENCE_MISMATCH in solution.warnings ||
        ShotWarning.SEVERE_CUT_ANGLE in solution.warnings ||
        ShotWarning.GHOST_OUT_OF_BOUNDS in solution.warnings

    val primaryRayColor = if (hasIssue) ShotAlertCoral else LaserEmerald
    val cueRayColor = if (solution.mode == ShotMode.KICK) primaryRayColor else CueIceBlue
    val objRayColor = if (solution.mode == ShotMode.BANK) primaryRayColor else TournamentGold

    val pathEffect = when (lineStyle) {
        LineStyle.SOLID -> null
        LineStyle.DASHED -> PathEffect.dashPathEffect(floatArrayOf(18f, 10f), 0f)
        LineStyle.DOTTED -> PathEffect.dashPathEffect(floatArrayOf(5f, 9f), 0f)
    }

    val strokePx = lineThicknessDp.dp.toPx()
    val forceAlpha = (0.55f + (cueForcePercent / 100f) * 0.45f).coerceIn(0.5f, 1f)

    if (solution.cuePath.size >= 2) {
        val cuePathCompose = Path().apply {
            val start = mapper.toScreen(solution.cuePath.first())
            moveTo(start.x, start.y)
            solution.cuePath.drop(1).forEach { pt ->
                val s = mapper.toScreen(pt)
                lineTo(s.x, s.y)
            }
        }
        drawPath(
            path = cuePathCompose,
            color = cueRayColor.copy(alpha = 0.22f * forceAlpha),
            style = Stroke(width = strokePx * 2.5f, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
        drawPath(
            path = cuePathCompose,
            color = cueRayColor.copy(alpha = forceAlpha),
            style = Stroke(
                width = strokePx,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round,
                pathEffect = pathEffect,
            ),
        )
    }

    if (solution.objectPath.size >= 2) {
        val objPathCompose = Path().apply {
            val start = mapper.toScreen(solution.objectPath.first())
            moveTo(start.x, start.y)
            solution.objectPath.drop(1).forEach { pt ->
                val s = mapper.toScreen(pt)
                lineTo(s.x, s.y)
            }
        }
        drawPath(
            path = objPathCompose,
            color = objRayColor.copy(alpha = 0.22f * forceAlpha),
            style = Stroke(width = strokePx * 2.5f, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
        drawPath(
            path = objPathCompose,
            color = objRayColor.copy(alpha = forceAlpha),
            style = Stroke(
                width = strokePx,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round,
                pathEffect = pathEffect,
            ),
        )
    }

    val ghostScreen = mapper.toScreen(solution.ghostBall)
    val ghostRadius = (ballRadius * mapper.scale).toFloat()
    drawCircle(
        color = LaserEmerald.copy(alpha = 0.14f),
        radius = ghostRadius,
        center = ghostScreen,
    )
    drawCircle(
        color = LaserEmerald.copy(alpha = 0.85f),
        radius = ghostRadius,
        center = ghostScreen,
        style = Stroke(
            width = 1.6.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 5f), 0f),
        ),
    )

    // Draw cue direction line extending gently when Aim Lock is active
    if (solution.objectPath.isNotEmpty() && solution.cuePath.size >= 2) {
        val lastEnd = mapper.toScreen(solution.objectPath.last())
        drawCircle(
            color = TournamentGold.copy(alpha = 0.85f),
            radius = 4.dp.toPx(),
            center = lastEnd,
        )
    }

    solution.bounces.forEach { bounce ->
        val bp = mapper.toScreen(bounce.point)
        drawCircle(
            color = TournamentGold.copy(alpha = 0.30f),
            radius = 12.dp.toPx(),
            center = bp,
        )
        drawCircle(
            color = TournamentGold,
            radius = 7.5.dp.toPx(),
            center = bp,
        )
        badgeTextPaint.color = Color.Black.toArgb()
        badgeTextPaint.textSize = 9.5.dp.toPx()
        val baseline = bp.y - (badgeTextPaint.descent() + badgeTextPaint.ascent()) / 2f
        drawContext.canvas.nativeCanvas.drawText("${bounce.index}", bp.x, baseline, badgeTextPaint)
    }

    if (solution.objectPath.size >= 2) {
        val a = mapper.toScreen(solution.objectPath[0])
        val b = mapper.toScreen(solution.objectPath[1])
        val mid = Offset((a.x + b.x) * 0.5f, (a.y + b.y) * 0.5f)
        drawArrowHead(mid, atan2(b.y - a.y, b.x - a.x), objRayColor, 7.dp.toPx())
    }
}

private fun DrawScope.drawLockReticle(center: Offset, radius: Float, color: Color) {
    val bracket = radius * 0.42f
    val path = Path().apply {
        // Top-left
        moveTo(center.x - radius, center.y - radius + bracket)
        lineTo(center.x - radius, center.y - radius)
        lineTo(center.x - radius + bracket, center.y - radius)
        // Top-right
        moveTo(center.x + radius - bracket, center.y - radius)
        lineTo(center.x + radius, center.y - radius)
        lineTo(center.x + radius, center.y - radius + bracket)
        // Bottom-right
        moveTo(center.x + radius, center.y + radius - bracket)
        lineTo(center.x + radius, center.y + radius)
        lineTo(center.x + radius - bracket, center.y + radius)
        // Bottom-left
        moveTo(center.x - radius + bracket, center.y + radius)
        lineTo(center.x - radius, center.y + radius)
        lineTo(center.x - radius, center.y + radius - bracket)
    }
    drawPath(path = path, color = color, style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round))
}

private fun DrawScope.drawArrowHead(tip: Offset, angleRad: Float, color: Color, size: Float) {
    val wingAngle = 0.55f
    val x1 = tip.x - size * cos(angleRad - wingAngle)
    val y1 = tip.y - size * sin(angleRad - wingAngle)
    val x2 = tip.x - size * cos(angleRad + wingAngle)
    val y2 = tip.y - size * sin(angleRad + wingAngle)
    val path = Path().apply {
        moveTo(tip.x, tip.y)
        lineTo(x1, y1)
        moveTo(tip.x, tip.y)
        lineTo(x2, y2)
    }
    drawPath(path, color = color, style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round))
}

private fun DrawScope.drawCueBall(
    center: Offset,
    radius: Float,
    isSelected: Boolean,
    isFrozen: Boolean,
) {
    if (isSelected) {
        drawCircle(
            color = CueIceBlue.copy(alpha = 0.32f),
            radius = radius * 1.48f,
            center = center,
        )
        drawCircle(
            color = if (isFrozen) TournamentGold else CueIceBlue,
            radius = radius * 1.32f,
            center = center,
            style = Stroke(width = 1.8.dp.toPx()),
        )
    }
    drawCircle(
        color = Color.Black.copy(alpha = 0.42f),
        radius = radius * 1.05f,
        center = Offset(center.x + 2.dp.toPx(), center.y + 3.dp.toPx()),
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(CueBallIvory, CueBallShadow),
            center = Offset(center.x - radius * 0.28f, center.y - radius * 0.28f),
            radius = radius * 1.35f,
        ),
        radius = radius,
        center = center,
    )
    drawCircle(
        color = ObjectBallCrimson,
        radius = radius * 0.2f,
        center = Offset(center.x - radius * 0.22f, center.y - radius * 0.22f),
    )
}

private fun DrawScope.drawNumberedBall(
    ballId: Int,
    center: Offset,
    radius: Float,
    isSelected: Boolean,
    isTargeted: Boolean,
    isFrozen: Boolean,
    badgeTextPaint: Paint,
) {
    if (isSelected || isTargeted) {
        val ringColor = when {
            isFrozen && isSelected -> TournamentGold
            isTargeted -> LaserEmerald
            else -> TournamentGold
        }
        drawCircle(
            color = ringColor.copy(alpha = 0.26f),
            radius = radius * 1.44f,
            center = center,
        )
        drawCircle(
            color = ringColor,
            radius = radius * 1.28f,
            center = center,
            style = Stroke(width = 1.6.dp.toPx()),
        )
    }

    drawCircle(
        color = Color.Black.copy(alpha = 0.44f),
        radius = radius * 1.04f,
        center = Offset(center.x + 1.8.dp.toPx(), center.y + 2.6.dp.toPx()),
    )

    val baseColor = poolBallColor(ballId)
    val isStripe = ballId >= 9

    if (isStripe) {
        val spherePath = Path().apply {
            addOval(Rect(center.x - radius, center.y - radius, center.x + radius, center.y + radius))
        }
        clipPath(spherePath) {
            drawCircle(
                color = CueBallIvory,
                radius = radius,
                center = center,
            )
            drawRect(
                color = baseColor,
                topLeft = Offset(center.x - radius, center.y - radius * 0.48f),
                size = Size(radius * 2f, radius * 0.96f),
            )
        }
        drawCircle(
            color = Color.Black.copy(alpha = 0.28f),
            radius = radius,
            center = center,
            style = Stroke(width = 0.8.dp.toPx()),
        )
    } else {
        drawCircle(
            color = baseColor,
            radius = radius,
            center = center,
        )
    }

    drawCircle(
        color = CueBallIvory,
        radius = radius * 0.46f,
        center = center,
    )
    badgeTextPaint.color = Color.Black.toArgb()
    badgeTextPaint.textSize = radius * 0.66f
    val baseline = center.y - (badgeTextPaint.descent() + badgeTextPaint.ascent()) / 2f
    drawContext.canvas.nativeCanvas.drawText("$ballId", center.x, baseline, badgeTextPaint)
}

private fun computeAnimatedPositions(
    solution: MirrorShotSolution,
    t: Float,
): Triple<Vec2, Vec2, Float> {
    val cueLen = polylineLength(solution.cuePath).coerceAtLeast(1.0)
    val objLen = polylineLength(solution.objectPath)
    if (objLen <= 1.0) {
        val cuePos = samplePolyline(solution.cuePath, t.toDouble())
        return Triple(cuePos, solution.objectBall, 0f)
    }
    val split = (cueLen / (cueLen + objLen)).toFloat().coerceIn(0.22f, 0.78f)

    return if (t <= split) {
        val localT = (t / split).coerceIn(0f, 1f)
        val cuePos = samplePolyline(solution.cuePath, localT.toDouble())
        val flash = if (localT > 0.92f) (localT - 0.92f) / 0.08f else 0f
        Triple(cuePos, solution.objectBall, flash)
    } else {
        val localT = ((t - split) / (1f - split)).coerceIn(0f, 1f)
        val objPos = samplePolyline(solution.objectPath, localT.toDouble())
        val flash = if (localT < 0.14f) 1f - (localT / 0.14f) else 0f
        Triple(solution.ghostBall, objPos, flash)
    }
}

private fun polylineLength(points: List<Vec2>): Double {
    var total = 0.0
    for (i in 0 until points.size - 1) {
        total += (points[i + 1] - points[i]).length()
    }
    return total
}

private fun samplePolyline(points: List<Vec2>, fraction: Double): Vec2 {
    if (points.isEmpty()) return Vec2(0.0, 0.0)
    if (points.size == 1) return points.first()
    val total = polylineLength(points)
    if (total <= 1e-6) return points.last()
    var remaining = fraction.coerceIn(0.0, 1.0) * total
    for (i in 0 until points.size - 1) {
        val seg = points[i + 1] - points[i]
        val len = seg.length()
        if (remaining <= len || i == points.lastIndex - 1) {
            val alpha = if (len > 1e-6) (remaining / len).coerceIn(0.0, 1.0) else 0.0
            return points[i] + seg * alpha
        }
        remaining -= len
    }
    return points.last()
}

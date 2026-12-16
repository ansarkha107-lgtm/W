package com.example.geometry

import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

enum class RailId(val label: String, val shortLabel: String) {
    TOP("Top", "T"),
    BOTTOM("Bottom", "B"),
    LEFT("Left", "L"),
    RIGHT("Right", "R"),
}

enum class PocketId(val label: String, val position: Vec2) {
    TL("TL", Vec2(0.0, 0.0)),
    TM("TM", Vec2(TABLE_W / 2.0, 0.0)),
    TR("TR", Vec2(TABLE_W, 0.0)),
    BL("BL", Vec2(0.0, TABLE_H)),
    BM("BM", Vec2(TABLE_W / 2.0, TABLE_H)),
    BR("BR", Vec2(TABLE_W, TABLE_H)),
}

enum class ShotMode {
    BANK,
    KICK,
}

enum class LineStyle(val label: String) {
    SOLID("Solid"),
    DASHED("Dashed"),
    DOTTED("Dotted"),
}

data class Vec2(val x: Double, val y: Double) {
    operator fun plus(other: Vec2) = Vec2(x + other.x, y + other.y)
    operator fun minus(other: Vec2) = Vec2(x - other.x, y - other.y)
    operator fun times(scalar: Double) = Vec2(x * scalar, y * scalar)

    fun length(): Double = hypot(x, y)

    fun normalized(): Vec2 {
        val mag = length()
        return if (mag > 1e-9) Vec2(x / mag, y / mag) else Vec2(0.0, 0.0)
    }

    fun dot(other: Vec2): Double = x * other.x + y * other.y

    fun rotated(radians: Double): Vec2 {
        val c = cos(radians)
        val s = sin(radians)
        return Vec2(x * c - y * s, x * s + y * c)
    }
}

data class TableBall(
    val id: Int, // 0 = cue, 1..15 = object balls
    val position: Vec2,
    val isPocketed: Boolean = false,
)

data class CueSpin(
    val sideEnglish: Double = 0.0, // -1.0 (left) .. +1.0 (right)
    val verticalSpin: Double = 0.0, // -1.0 (draw/back) .. +1.0 (follow/top)
)

data class MirrorBounce(
    val index: Int,
    val rail: RailId,
    val point: Vec2,
    val diamond: Double,
)

data class RectBounds(
    val left: Double,
    val top: Double,
    val right: Double,
    val bottom: Double,
)

data class UnfoldedRoom(
    val bounds: RectBounds,
    val reflectedTarget: Vec2?,
)

enum class ShotWarning {
    NO_RAILS,
    SEQUENCE_MISMATCH,
    SEVERE_CUT_ANGLE,
    GHOST_OUT_OF_BOUNDS,
    PATH_OBSTRUCTED,
}

data class MirrorShotSolution(
    val mode: ShotMode,
    val cueBall: Vec2,
    val objectBall: Vec2,
    val targetBallId: Int,
    val pocket: PocketId,
    val predictedDestinationPocket: PocketId?,
    val requestedRails: List<RailId>,
    val origin: Vec2,
    val directTarget: Vec2,
    val virtualTarget: Vec2,
    val ghostBall: Vec2,
    val bounces: List<MirrorBounce>,
    val cuePath: List<Vec2>,
    val objectPath: List<Vec2>,
    val cutAngleDeg: Double,
    val aimAngleDeg: Double,
    val totalTravelDistance: Double,
    val unfoldedRooms: List<UnfoldedRoom>,
    val warnings: List<ShotWarning>,
) {
    val isPlayable: Boolean
        get() = warnings.none {
            it == ShotWarning.SEQUENCE_MISMATCH ||
                it == ShotWarning.SEVERE_CUT_ANGLE ||
                it == ShotWarning.GHOST_OUT_OF_BOUNDS
        }
}

data class AutoCandidate(
    val rails: List<RailId>,
    val solution: MirrorShotSolution,
    val score: Double,
)

const val TABLE_W = 800.0
const val TABLE_H = 400.0
const val BALL_R = 12.5

object MirrorGeometrySolver {

    fun createStandard16BallRack(cueBall: Vec2 = Vec2(200.0, 200.0)): List<TableBall> {
        val balls = mutableListOf(TableBall(id = 0, position = clampBall(cueBall)))
        val apexX = 585.0
        val apexY = TABLE_H / 2.0
        val spacing = BALL_R * 2.04
        val rowDx = spacing * 0.8660254
        // Order: 1 at apex, 8 in center of row 3, alternating solids & stripes
        val rackIds = listOf(
            1,
            9, 2,
            3, 8, 10,
            11, 4, 12, 5,
            6, 13, 7, 14, 15,
        )
        var idx = 0
        for (row in 0 until 5) {
            val x = apexX + row * rowDx
            val startY = apexY - (row * spacing) / 2.0
            for (col in 0..row) {
                val id = rackIds[idx++]
                val y = startY + col * spacing
                balls += TableBall(id = id, position = Vec2(x, y))
            }
        }
        return balls
    }

    fun clampBall(pt: Vec2, ballR: Double = BALL_R): Vec2 = Vec2(
        x = pt.x.coerceIn(ballR, TABLE_W - ballR),
        y = pt.y.coerceIn(ballR, TABLE_H - ballR),
    )

    fun reflectAcrossRail(pt: Vec2, rail: RailId, ballR: Double = BALL_R): Vec2 {
        val left = ballR
        val right = TABLE_W - ballR
        val top = ballR
        val bottom = TABLE_H - ballR
        return when (rail) {
            RailId.TOP -> Vec2(pt.x, 2.0 * top - pt.y)
            RailId.BOTTOM -> Vec2(pt.x, 2.0 * bottom - pt.y)
            RailId.LEFT -> Vec2(2.0 * left - pt.x, pt.y)
            RailId.RIGHT -> Vec2(2.0 * right - pt.x, pt.y)
        }
    }

    fun computeVirtualTarget(target: Vec2, rails: List<RailId>, ballR: Double = BALL_R): Vec2 {
        var virtualPt = Vec2(target.x, target.y)
        for (rail in rails.asReversed()) {
            virtualPt = reflectAcrossRail(virtualPt, rail, ballR)
        }
        return virtualPt
    }

    fun traceMirrorBounces(
        origin: Vec2,
        virtualTarget: Vec2,
        numRails: Int,
        sideEnglish: Double = 0.0,
        ballR: Double = BALL_R,
    ): List<MirrorBounce> {
        if (numRails <= 0) return emptyList()
        val left = ballR
        val right = TABLE_W - ballR
        val top = ballR
        val bottom = TABLE_H - ballR

        val rawDx = virtualTarget.x - origin.x
        val rawDy = virtualTarget.y - origin.y
        val mag = hypot(rawDx, rawDy).let { if (it < 1e-9) 1.0 else it }
        var dx = rawDx / mag
        var dy = rawDy / mag
        var cur = Vec2(origin.x, origin.y)
        val bounces = mutableListOf<MirrorBounce>()

        // Max +/- 9 degrees cushion throw on first bounce from side English
        val englishThrowRad = Math.toRadians(sideEnglish.coerceIn(-1.0, 1.0) * 9.0)

        for (step in 1..numRails) {
            val candidates = mutableListOf<Pair<RailId, Double>>()
            if (dy < -1e-6) candidates += RailId.TOP to ((top - cur.y) / dy)
            if (dy > 1e-6) candidates += RailId.BOTTOM to ((bottom - cur.y) / dy)
            if (dx < -1e-6) candidates += RailId.LEFT to ((left - cur.x) / dx)
            if (dx > 1e-6) candidates += RailId.RIGHT to ((right - cur.x) / dx)

            val best = candidates
                .filter { it.second > 1e-4 }
                .minByOrNull { it.second }
                ?: break

            val (rail, bestT) = best
            cur = Vec2(cur.x + dx * bestT, cur.y + dy * bestT)
            val rawDiamond = if (rail == RailId.TOP || rail == RailId.BOTTOM) {
                (cur.x / TABLE_W) * 8.0
            } else {
                (cur.y / TABLE_H) * 4.0
            }
            val roundedDiamond = (rawDiamond * 100.0).roundToInt() / 100.0
            bounces += MirrorBounce(
                index = step,
                rail = rail,
                point = cur,
                diamond = roundedDiamond,
            )

            if (rail == RailId.TOP || rail == RailId.BOTTOM) {
                dy = -dy
            } else {
                dx = -dx
            }

            if (step == 1 && abs(englishThrowRad) > 1e-4) {
                val thrown = Vec2(dx, dy).rotated(englishThrowRad).normalized()
                dx = thrown.x
                dy = thrown.y
            }
        }
        return bounces
    }

    /**
     * Solves a mirror Bank or Kick shot for a target object ball, taking optional obstacle balls
     * and cue English spin into account.
     */
    fun solve(
        mode: ShotMode,
        cueBall: Vec2,
        objectBall: Vec2,
        pocket: PocketId,
        rails: List<RailId>,
        targetBallId: Int = 8,
        obstacleBalls: List<Vec2> = emptyList(),
        spin: CueSpin = CueSpin(),
        ballR: Double = BALL_R,
    ): MirrorShotSolution {
        val pocketPos = pocket.position
        val warnings = mutableSetOf<ShotWarning>()

        if (rails.isEmpty()) {
            warnings += ShotWarning.NO_RAILS
        }

        return when (mode) {
            ShotMode.BANK -> {
                val virtualTarget = computeVirtualTarget(pocketPos, rails, ballR)
                val bounces = traceMirrorBounces(
                    origin = objectBall,
                    virtualTarget = virtualTarget,
                    numRails = rails.size,
                    sideEnglish = spin.sideEnglish * 0.35,
                    ballR = ballR,
                )
                if (rails.isNotEmpty() && bounces.map { it.rail } != rails) {
                    warnings += ShotWarning.SEQUENCE_MISMATCH
                }

                val firstAimTarget = bounces.firstOrNull()?.point ?: pocketPos
                val objOutDir = (firstAimTarget - objectBall).normalized()
                val ghostBall = objectBall - (objOutDir * (2.0 * ballR))
                val cueInDir = (ghostBall - cueBall).normalized()

                val cutAngle = angleBetweenDegrees(cueInDir, objOutDir)
                if (cutAngle > 85.0) warnings += ShotWarning.SEVERE_CUT_ANGLE
                if (!isInsidePlayfield(ghostBall, ballR)) warnings += ShotWarning.GHOST_OUT_OF_BOUNDS

                val cuePath = listOf(cueBall, ghostBall)
                val objectPath = buildList {
                    add(objectBall)
                    bounces.forEach { add(it.point) }
                    if (abs(spin.sideEnglish) > 0.05 && bounces.isNotEmpty()) {
                        // Extend final segment along thrown angle to nearest rail/pocket
                        val lastPt = bounces.last().point
                        val prevPt = if (bounces.size >= 2) bounces[bounces.size - 2].point else objectBall
                        val outRay = traceRayToBoundary(lastPt, (lastPt - prevPt).normalized(), pocketPos)
                        add(outRay)
                    } else {
                        add(pocketPos)
                    }
                }

                val distCueToObj = (objectBall - cueBall).length()
                val distCueToGhost = (ghostBall - cueBall).length()
                if (segmentIntersectsBall(cueBall, ghostBall, objectBall, ballR * 1.95) &&
                    distCueToObj + 1e-2 < distCueToGhost &&
                    cutAngle > 5.0
                ) {
                    warnings += ShotWarning.PATH_OBSTRUCTED
                }
                if (hasObstacleCollision(cuePath, obstacleBalls, ballR) || hasObstacleCollision(objectPath, obstacleBalls, ballR)) {
                    warnings += ShotWarning.PATH_OBSTRUCTED
                }

                val aimDeg = Math.toDegrees(atan2(cueInDir.y, cueInDir.x))
                val destPocket = detectDestinationPocket(objectPath, ballR)

                MirrorShotSolution(
                    mode = mode,
                    cueBall = cueBall,
                    objectBall = objectBall,
                    targetBallId = targetBallId,
                    pocket = pocket,
                    predictedDestinationPocket = destPocket,
                    requestedRails = rails,
                    origin = objectBall,
                    directTarget = pocketPos,
                    virtualTarget = virtualTarget,
                    ghostBall = ghostBall,
                    bounces = bounces,
                    cuePath = cuePath,
                    objectPath = objectPath,
                    cutAngleDeg = cutAngle,
                    aimAngleDeg = aimDeg,
                    totalTravelDistance = polylineLength(cuePath) + polylineLength(objectPath),
                    unfoldedRooms = computeUnfoldedRooms(pocketPos, rails, ballR),
                    warnings = warnings.toList(),
                )
            }

            ShotMode.KICK -> {
                val objToPocketDir = (pocketPos - objectBall).normalized()
                val ghostBall = objectBall - (objToPocketDir * (2.0 * ballR))
                if (!isInsidePlayfield(ghostBall, ballR)) warnings += ShotWarning.GHOST_OUT_OF_BOUNDS

                val virtualTarget = computeVirtualTarget(ghostBall, rails, ballR)
                val bounces = traceMirrorBounces(
                    origin = cueBall,
                    virtualTarget = virtualTarget,
                    numRails = rails.size,
                    sideEnglish = spin.sideEnglish,
                    ballR = ballR,
                )
                if (rails.isNotEmpty() && bounces.map { it.rail } != rails) {
                    warnings += ShotWarning.SEQUENCE_MISMATCH
                }

                val lastCueOrigin = bounces.lastOrNull()?.point ?: cueBall
                val cueInDir = (ghostBall - lastCueOrigin).normalized()
                val cutAngle = angleBetweenDegrees(cueInDir, objToPocketDir)
                if (cutAngle > 85.0) warnings += ShotWarning.SEVERE_CUT_ANGLE

                val cuePath = buildList {
                    add(cueBall)
                    bounces.forEach { add(it.point) }
                    add(ghostBall)
                }
                val objectPath = listOf(objectBall, pocketPos)

                for (i in 0 until cuePath.size - 2) {
                    if (segmentIntersectsBall(cuePath[i], cuePath[i + 1], objectBall, ballR * 1.9)) {
                        warnings += ShotWarning.PATH_OBSTRUCTED
                        break
                    }
                }
                if (hasObstacleCollision(cuePath, obstacleBalls, ballR) || hasObstacleCollision(objectPath, obstacleBalls, ballR)) {
                    warnings += ShotWarning.PATH_OBSTRUCTED
                }

                val firstCueDir = if (cuePath.size >= 2) (cuePath[1] - cuePath[0]).normalized() else cueInDir
                val aimDeg = Math.toDegrees(atan2(firstCueDir.y, firstCueDir.x))
                val destPocket = detectDestinationPocket(objectPath, ballR)

                MirrorShotSolution(
                    mode = mode,
                    cueBall = cueBall,
                    objectBall = objectBall,
                    targetBallId = targetBallId,
                    pocket = pocket,
                    predictedDestinationPocket = destPocket,
                    requestedRails = rails,
                    origin = cueBall,
                    directTarget = ghostBall,
                    virtualTarget = virtualTarget,
                    ghostBall = ghostBall,
                    bounces = bounces,
                    cuePath = cuePath,
                    objectPath = objectPath,
                    cutAngleDeg = cutAngle,
                    aimAngleDeg = aimDeg,
                    totalTravelDistance = polylineLength(cuePath) + polylineLength(objectPath),
                    unfoldedRooms = computeUnfoldedRooms(ghostBall, rails, ballR),
                    warnings = warnings.toList(),
                )
            }
        }
    }

    /**
     * Free-aim solver driven by the Aim Wheel angle (degrees).
     * Automatically detects the first struck ball among all active balls (1..15),
     * computes the ghost-ball impact point, resulting object-ball trajectory with cushion bounces,
     * and predicts whether the object ball heads toward one of the 6 pockets.
     */
    fun solveFromAimAngle(
        cueBall: Vec2,
        aimAngleDeg: Double,
        balls: List<TableBall>,
        maxBounces: Int = 2,
        rangeDistance: Double = 900.0,
        spin: CueSpin = CueSpin(),
        ballR: Double = BALL_R,
    ): MirrorShotSolution {
        val rad = Math.toRadians(aimAngleDeg)
        val dir = Vec2(cos(rad), sin(rad)).normalized()
        val activeTargets = balls.filter { it.id != 0 && !it.isPocketed }

        var hitBall: TableBall? = null
        var bestT = Double.MAX_VALUE
        for (ball in activeTargets) {
            val t = raySphereHitDistance(cueBall, dir, ball.position, ballR * 2.0)
            if (t != null && t > 1e-3 && t < bestT) {
                bestT = t
                hitBall = ball
            }
        }

        if (hitBall == null) {
            val cueTrace = tracePolylineBounces(
                start = cueBall,
                initialDir = dir,
                maxBounces = maxBounces.coerceAtLeast(1),
                maxDistance = rangeDistance,
                sideEnglish = spin.sideEnglish,
                ballR = ballR,
            )
            val fallbackObj = activeTargets.firstOrNull() ?: TableBall(8, Vec2(TABLE_W / 2.0, TABLE_H / 2.0))
            return MirrorShotSolution(
                mode = ShotMode.KICK,
                cueBall = cueBall,
                objectBall = fallbackObj.position,
                targetBallId = fallbackObj.id,
                pocket = PocketId.BM,
                predictedDestinationPocket = null,
                requestedRails = cueTrace.bounces.map { it.rail },
                origin = cueBall,
                directTarget = cueTrace.points.last(),
                virtualTarget = cueTrace.points.last(),
                ghostBall = cueTrace.points.last(),
                bounces = cueTrace.bounces,
                cuePath = cueTrace.points,
                objectPath = emptyList(),
                cutAngleDeg = 0.0,
                aimAngleDeg = aimAngleDeg,
                totalTravelDistance = polylineLength(cueTrace.points),
                unfoldedRooms = emptyList(),
                warnings = emptyList(),
            )
        }

        val ghostBall = cueBall + dir * bestT
        val objOutDir = (hitBall.position - ghostBall).normalized()
        val cutAngle = angleBetweenDegrees(dir, objOutDir)

        val objTrace = tracePolylineBounces(
            start = hitBall.position,
            initialDir = objOutDir,
            maxBounces = maxBounces,
            maxDistance = rangeDistance,
            sideEnglish = spin.sideEnglish * 0.35,
            stopOnPocket = true,
            ballR = ballR,
        )
        val destPocket = detectDestinationPocket(objTrace.points, ballR)
        val chosenPocket = destPocket ?: PocketId.entries.minBy {
            (it.position - objTrace.points.last()).length()
        }

        val warnings = mutableListOf<ShotWarning>()
        if (cutAngle > 85.0) warnings += ShotWarning.SEVERE_CUT_ANGLE

        return MirrorShotSolution(
            mode = ShotMode.BANK,
            cueBall = cueBall,
            objectBall = hitBall.position,
            targetBallId = hitBall.id,
            pocket = chosenPocket,
            predictedDestinationPocket = destPocket,
            requestedRails = objTrace.bounces.map { it.rail },
            origin = hitBall.position,
            directTarget = objTrace.points.last(),
            virtualTarget = objTrace.points.last(),
            ghostBall = ghostBall,
            bounces = objTrace.bounces,
            cuePath = listOf(cueBall, ghostBall),
            objectPath = objTrace.points,
            cutAngleDeg = cutAngle,
            aimAngleDeg = aimAngleDeg,
            totalTravelDistance = bestT + polylineLength(objTrace.points),
            unfoldedRooms = emptyList(),
            warnings = warnings,
        )
    }

    fun autoDetectBestShot(
        mode: ShotMode,
        cueBall: Vec2,
        balls: List<TableBall>,
        preferredPocket: PocketId? = null,
        spin: CueSpin = CueSpin(),
        ballR: Double = BALL_R,
    ): Pair<Int, AutoCandidate>? {
        val activeTargets = balls.filter { it.id != 0 && !it.isPocketed }
        var globalBest: Pair<Int, AutoCandidate>? = null

        for (target in activeTargets) {
            val obstacles = activeTargets.filter { it.id != target.id }.map { it.position }
            val pocketsToTest = if (preferredPocket != null) listOf(preferredPocket) else PocketId.entries
            for (pocket in pocketsToTest) {
                val candidates = findBestCandidates(
                    mode = mode,
                    cueBall = cueBall,
                    objectBall = target.position,
                    pocket = pocket,
                    targetBallId = target.id,
                    obstacleBalls = obstacles,
                    spin = spin,
                    ballR = ballR,
                    maxResults = 1,
                )
                val top = candidates.firstOrNull() ?: continue
                if (globalBest == null || top.score < globalBest.second.score) {
                    globalBest = target.id to top
                }
            }
        }
        return globalBest
    }

    fun findBestCandidates(
        mode: ShotMode,
        cueBall: Vec2,
        objectBall: Vec2,
        pocket: PocketId,
        targetBallId: Int = 8,
        obstacleBalls: List<Vec2> = emptyList(),
        spin: CueSpin = CueSpin(),
        ballR: Double = BALL_R,
        maxResults: Int = 5,
    ): List<AutoCandidate> {
        val allSequences = buildList {
            RailId.entries.forEach { add(listOf(it)) }
            RailId.entries.forEach { r1 ->
                RailId.entries.forEach { r2 ->
                    if (r1 != r2) add(listOf(r1, r2))
                }
            }
        }

        return allSequences.mapNotNull { rails ->
            val sol = solve(
                mode = mode,
                cueBall = cueBall,
                objectBall = objectBall,
                pocket = pocket,
                rails = rails,
                targetBallId = targetBallId,
                obstacleBalls = obstacleBalls,
                spin = spin,
                ballR = ballR,
            )
            val seqOk = sol.bounces.map { it.rail } == rails
            if (!seqOk) return@mapNotNull null
            if (ShotWarning.GHOST_OUT_OF_BOUNDS in sol.warnings) return@mapNotNull null
            if (sol.cutAngleDeg > 78.0) return@mapNotNull null

            val obstructionPenalty = if (ShotWarning.PATH_OBSTRUCTED in sol.warnings) 5000.0 else 0.0
            val score = (rails.size * 1000.0) + (sol.cutAngleDeg * 8.0) + (sol.totalTravelDistance * 0.15) + obstructionPenalty
            AutoCandidate(rails = rails, solution = sol, score = score)
        }.sortedBy { it.score }
            .take(maxResults)
    }

    private data class TraceResult(
        val points: List<Vec2>,
        val bounces: List<MirrorBounce>,
    )

    private fun tracePolylineBounces(
        start: Vec2,
        initialDir: Vec2,
        maxBounces: Int,
        maxDistance: Double,
        sideEnglish: Double = 0.0,
        stopOnPocket: Boolean = false,
        ballR: Double = BALL_R,
    ): TraceResult {
        val left = ballR
        val right = TABLE_W - ballR
        val top = ballR
        val bottom = TABLE_H - ballR

        var cur = start
        var dir = initialDir.normalized()
        var remaining = maxDistance.coerceAtLeast(40.0)
        val points = mutableListOf(cur)
        val bounces = mutableListOf<MirrorBounce>()
        val englishThrowRad = Math.toRadians(sideEnglish.coerceIn(-1.0, 1.0) * 9.0)

        for (step in 1..(maxBounces + 1)) {
            if (remaining <= 1e-3) break

            if (stopOnPocket) {
                var pocketHitDist: Double? = null
                var hitPocketPos: Vec2? = null
                for (p in PocketId.entries) {
                    val tPocket = raySphereHitDistance(cur, dir, p.position, BALL_R * 2.1)
                    if (tPocket != null && tPocket > 1e-3 && tPocket <= remaining) {
                        if (pocketHitDist == null || tPocket < pocketHitDist) {
                            pocketHitDist = tPocket
                            hitPocketPos = p.position
                        }
                    }
                }
                if (hitPocketPos != null && pocketHitDist != null) {
                    points += hitPocketPos
                    break
                }
            }

            val candidates = mutableListOf<Pair<RailId, Double>>()
            if (dir.y < -1e-6) candidates += RailId.TOP to ((top - cur.y) / dir.y)
            if (dir.y > 1e-6) candidates += RailId.BOTTOM to ((bottom - cur.y) / dir.y)
            if (dir.x < -1e-6) candidates += RailId.LEFT to ((left - cur.x) / dir.x)
            if (dir.x > 1e-6) candidates += RailId.RIGHT to ((right - cur.x) / dir.x)

            val best = candidates.filter { it.second > 1e-4 }.minByOrNull { it.second } ?: break
            val (rail, tHit) = best

            if (tHit >= remaining || step > maxBounces) {
                points += cur + dir * minOf(tHit, remaining)
                break
            }

            cur = cur + dir * tHit
            remaining -= tHit
            points += cur

            val rawDiamond = if (rail == RailId.TOP || rail == RailId.BOTTOM) {
                (cur.x / TABLE_W) * 8.0
            } else {
                (cur.y / TABLE_H) * 4.0
            }
            val roundedDiamond = (rawDiamond * 100.0).roundToInt() / 100.0
            bounces += MirrorBounce(
                index = bounces.size + 1,
                rail = rail,
                point = cur,
                diamond = roundedDiamond,
            )

            dir = if (rail == RailId.TOP || rail == RailId.BOTTOM) {
                Vec2(dir.x, -dir.y)
            } else {
                Vec2(-dir.x, dir.y)
            }
            if (bounces.size == 1 && abs(englishThrowRad) > 1e-4) {
                dir = dir.rotated(englishThrowRad).normalized()
            }
        }
        return TraceResult(points = points, bounces = bounces)
    }

    private fun traceRayToBoundary(start: Vec2, dir: Vec2, fallback: Vec2): Vec2 {
        val candidates = mutableListOf<Double>()
        if (dir.y < -1e-6) candidates += (0.0 - start.y) / dir.y
        if (dir.y > 1e-6) candidates += (TABLE_H - start.y) / dir.y
        if (dir.x < -1e-6) candidates += (0.0 - start.x) / dir.x
        if (dir.x > 1e-6) candidates += (TABLE_W - start.x) / dir.x
        val t = candidates.filter { it > 1e-3 }.minOrNull() ?: return fallback
        return start + dir * t
    }

    private fun detectDestinationPocket(path: List<Vec2>, ballR: Double = BALL_R): PocketId? {
        if (path.isEmpty()) return null
        val endPt = path.last()
        return PocketId.entries.firstOrNull { (it.position - endPt).length() <= ballR * 2.5 }
    }

    private fun raySphereHitDistance(
        origin: Vec2,
        dir: Vec2,
        center: Vec2,
        hitRadius: Double,
    ): Double? {
        val oc = origin - center
        val b = oc.dot(dir)
        val c = oc.dot(oc) - hitRadius * hitRadius
        val disc = b * b - c
        if (disc < 0.0) return null
        val t = -b - sqrt(disc)
        return if (t > 1e-4) t else null
    }

    private fun computeUnfoldedRooms(target: Vec2, rails: List<RailId>, ballR: Double = BALL_R): List<UnfoldedRoom> {
        if (rails.isEmpty()) return emptyList()
        val rooms = mutableListOf<UnfoldedRoom>()
        var currentBounds = RectBounds(0.0, 0.0, TABLE_W, TABLE_H)
        var flippedX = false
        var flippedY = false

        for ((index, rail) in rails.withIndex()) {
            val effectiveRail = when (rail) {
                RailId.TOP -> if (flippedY) RailId.BOTTOM else RailId.TOP
                RailId.BOTTOM -> if (flippedY) RailId.TOP else RailId.BOTTOM
                RailId.LEFT -> if (flippedX) RailId.RIGHT else RailId.LEFT
                RailId.RIGHT -> if (flippedX) RailId.LEFT else RailId.RIGHT
            }

            currentBounds = when (effectiveRail) {
                RailId.TOP -> {
                    val axis = currentBounds.top + ballR
                    val newTop = 2.0 * axis - currentBounds.bottom
                    val newBottom = 2.0 * axis - currentBounds.top
                    flippedY = !flippedY
                    currentBounds.copy(top = newTop, bottom = newBottom)
                }
                RailId.BOTTOM -> {
                    val axis = currentBounds.bottom - ballR
                    val newTop = 2.0 * axis - currentBounds.bottom
                    val newBottom = 2.0 * axis - currentBounds.top
                    flippedY = !flippedY
                    currentBounds.copy(top = newTop, bottom = newBottom)
                }
                RailId.LEFT -> {
                    val axis = currentBounds.left + ballR
                    val newLeft = 2.0 * axis - currentBounds.right
                    val newRight = 2.0 * axis - currentBounds.left
                    flippedX = !flippedX
                    currentBounds.copy(left = newLeft, right = newRight)
                }
                RailId.RIGHT -> {
                    val axis = currentBounds.right - ballR
                    val newLeft = 2.0 * axis - currentBounds.right
                    val newRight = 2.0 * axis - currentBounds.left
                    flippedX = !flippedX
                    currentBounds.copy(left = newLeft, right = newRight)
                }
            }

            val reflectedPt = if (index == rails.lastIndex) {
                computeVirtualTarget(target, rails, ballR)
            } else {
                null
            }
            rooms += UnfoldedRoom(bounds = currentBounds, reflectedTarget = reflectedPt)
        }
        return rooms
    }

    private fun hasObstacleCollision(path: List<Vec2>, obstacles: List<Vec2>, ballR: Double = BALL_R): Boolean {
        if (path.size < 2 || obstacles.isEmpty()) return false
        for (i in 0 until path.size - 1) {
            for (obs in obstacles) {
                if (segmentIntersectsBall(path[i], path[i + 1], obs, ballR * 1.92)) {
                    return true
                }
            }
        }
        return false
    }

    private fun isInsidePlayfield(pt: Vec2, ballR: Double = BALL_R): Boolean {
        return pt.x >= ballR - 0.5 && pt.x <= TABLE_W - ballR + 0.5 &&
            pt.y >= ballR - 0.5 && pt.y <= TABLE_H - ballR + 0.5
    }

    private fun angleBetweenDegrees(a: Vec2, b: Vec2): Double {
        val na = a.normalized()
        val nb = b.normalized()
        if (na.length() < 1e-6 || nb.length() < 1e-6) return 0.0
        val cosVal = na.dot(nb).coerceIn(-1.0, 1.0)
        return Math.toDegrees(acos(cosVal))
    }

    private fun polylineLength(points: List<Vec2>): Double {
        var total = 0.0
        for (i in 0 until points.size - 1) {
            total += (points[i + 1] - points[i]).length()
        }
        return total
    }

    private fun segmentIntersectsBall(a: Vec2, b: Vec2, center: Vec2, radius: Double): Boolean {
        val ab = b - a
        val abLenSq = ab.dot(ab)
        if (abLenSq < 1e-6) return false
        val t = ((center - a).dot(ab) / abLenSq).coerceIn(0.0, 1.0)
        val closest = a + ab * t
        return (closest - center).length() < radius && abs(t - 1.0) > 1e-2 && t > 1e-2
    }
}

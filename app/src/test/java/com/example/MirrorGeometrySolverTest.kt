package com.example

import com.example.geometry.BALL_R
import com.example.geometry.CueSpin
import com.example.geometry.MirrorGeometrySolver
import com.example.geometry.PocketId
import com.example.geometry.RailId
import com.example.geometry.ShotMode
import com.example.geometry.ShotPresets
import com.example.geometry.TABLE_H
import com.example.geometry.TABLE_W
import com.example.geometry.TableBall
import com.example.geometry.Vec2
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MirrorGeometrySolverTest {

    @Test
    fun referenceBankShotMatchesPythonSolver() {
        val solution = MirrorGeometrySolver.solve(
            mode = ShotMode.BANK,
            cueBall = Vec2(240.0, 295.0),
            objectBall = Vec2(355.0, 185.0),
            pocket = PocketId.BM,
            rails = listOf(RailId.TOP),
        )

        assertEquals(Vec2(400.0, -375.0), solution.virtualTarget)
        assertEquals(1, solution.bounces.size)
        val bounce = solution.bounces.first()
        assertEquals(RailId.TOP, bounce.rail)
        assertEquals(368.86, bounce.point.x, 0.05)
        assertEquals(BALL_R, bounce.point.y, 1e-4)
        assertEquals(3.69, bounce.diamond, 0.01)
        assertTrue(solution.isPlayable)
    }

    @Test
    fun twoRailUnfoldedRoomMatchesVirtualTarget() {
        val rails = listOf(RailId.TOP, RailId.BOTTOM)
        val solution = MirrorGeometrySolver.solve(
            mode = ShotMode.BANK,
            cueBall = Vec2(160.0, 240.0),
            objectBall = Vec2(250.0, 175.0),
            pocket = PocketId.BM,
            rails = rails,
        )

        assertEquals(2, solution.bounces.size)
        assertEquals(rails, solution.bounces.map { it.rail })
        val lastRoom = solution.unfoldedRooms.last()
        val vt = solution.virtualTarget
        val minX = minOf(lastRoom.bounds.left, lastRoom.bounds.right)
        val maxX = maxOf(lastRoom.bounds.left, lastRoom.bounds.right)
        val minY = minOf(lastRoom.bounds.top, lastRoom.bounds.bottom)
        val maxY = maxOf(lastRoom.bounds.top, lastRoom.bounds.bottom)
        assertTrue(vt.x in (minX - 1e-3)..(maxX + 1e-3))
        assertTrue(vt.y in (minY - 1e-3)..(maxY + 1e-3))
    }

    @Test
    fun allPresetsArePlayableAndMatchSequence() {
        ShotPresets.all.forEach { preset ->
            val sol = MirrorGeometrySolver.solve(
                mode = preset.mode,
                cueBall = preset.cueBall,
                objectBall = preset.objectBall,
                pocket = preset.pocket,
                rails = preset.rails,
            )
            assertEquals("Preset ${preset.id} sequence mismatch", preset.rails, sol.bounces.map { it.rail })
            assertTrue("Preset ${preset.id} not playable: ${sol.warnings}", sol.isPlayable)
        }
    }

    @Test
    fun kickShotComputesGhostBallAndAutoCandidates() {
        val cue = Vec2(170.0, 270.0)
        val obj = Vec2(590.0, 250.0)
        val solution = MirrorGeometrySolver.solve(
            mode = ShotMode.KICK,
            cueBall = cue,
            objectBall = obj,
            pocket = PocketId.BR,
            rails = listOf(RailId.TOP),
        )

        assertEquals(1, solution.bounces.size)
        assertEquals(RailId.TOP, solution.bounces.first().rail)
        val distObjToPocket = (PocketId.BR.position - obj).length()
        val distGhostToPocket = (PocketId.BR.position - solution.ghostBall).length()
        assertEquals(2.0 * BALL_R, distGhostToPocket - distObjToPocket, 0.05)

        val candidates = MirrorGeometrySolver.findBestCandidates(
            mode = ShotMode.KICK,
            cueBall = cue,
            objectBall = obj,
            pocket = PocketId.BR,
        )
        assertTrue(candidates.isNotEmpty())
        assertTrue(candidates.first().solution.isPlayable)
    }

    @Test
    fun standard16BallRackIsValidAndNonOverlapping() {
        val balls = MirrorGeometrySolver.createStandard16BallRack()
        assertEquals(16, balls.size)
        assertEquals((0..15).toSet(), balls.map { it.id }.toSet())
        for (i in balls.indices) {
            for (j in i + 1 until balls.size) {
                val dist = (balls[i].position - balls[j].position).length()
                assertTrue("Balls ${balls[i].id} and ${balls[j].id} overlap: $dist", dist >= BALL_R * 1.99)
            }
        }
    }

    @Test
    fun aimAngleRaycastDetectsStruckBallAndSpinAffectsBounce() {
        val balls = listOf(
            TableBall(0, Vec2(200.0, 200.0)),
            TableBall(3, Vec2(450.0, 200.0)),
            TableBall(8, Vec2(520.0, 310.0)),
        )
        val hit = MirrorGeometrySolver.solveFromAimAngle(
            cueBall = Vec2(200.0, 200.0),
            aimAngleDeg = 0.0,
            balls = balls,
            maxBounces = 2,
        )
        assertEquals(3, hit.targetBallId)
        assertEquals(2, hit.cuePath.size)

        val auto = MirrorGeometrySolver.autoDetectBestShot(
            mode = ShotMode.BANK,
            cueBall = Vec2(200.0, 200.0),
            balls = balls,
        )
        assertNotNull(auto)

        val noSpin = MirrorGeometrySolver.traceMirrorBounces(
            origin = Vec2(355.0, 185.0),
            virtualTarget = Vec2(400.0, -375.0),
            numRails = 2,
            sideEnglish = 0.0,
        )
        val rightSpin = MirrorGeometrySolver.traceMirrorBounces(
            origin = Vec2(355.0, 185.0),
            virtualTarget = Vec2(400.0, -375.0),
            numRails = 2,
            sideEnglish = 1.0,
        )
        assertEquals(2, noSpin.size)
        assertEquals(2, rightSpin.size)
        assertNotEquals(noSpin[1].diamond, rightSpin[1].diamond)
        assertEquals(0.0, CueSpin().sideEnglish, 1e-6)
    }

    @Test
    fun clampingKeepsBallsInsideCushionBoundary() {
        val clamped = MirrorGeometrySolver.clampBall(Vec2(-50.0, TABLE_H + 100.0))
        assertEquals(BALL_R, clamped.x, 1e-6)
        assertEquals(TABLE_H - BALL_R, clamped.y, 1e-6)
        val clampedMax = MirrorGeometrySolver.clampBall(Vec2(TABLE_W + 20.0, -10.0))
        assertEquals(TABLE_W - BALL_R, clampedMax.x, 1e-6)
        assertEquals(BALL_R, clampedMax.y, 1e-6)
    }
}

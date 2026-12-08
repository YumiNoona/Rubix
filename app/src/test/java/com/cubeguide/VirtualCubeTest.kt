package com.cubeguide

import com.cubeguide.core.Face
import com.cubeguide.core.Move
import com.cubeguide.play.VirtualCube
import com.cubeguide.play.VirtualMove
import com.cubeguide.play.virtualScramble
import com.cubeguide.vision.Sample
import com.cubeguide.vision.Stability
import com.cubeguide.ui.smartHintPlan
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VirtualCubeTest {
    @Test fun scannerStabilitySupportsEveryRegularCubeGrid() {
        val sample=Sample(55.0,20.0,30.0,40.0,180.0,220.0)
        listOf(4,9,16,25,36,49).forEach { count ->
            val stability=Stability(count)
            repeat(7) { frame -> stability.accept(List(count) { sample },frame*150L) }
            assertEquals(count,stability.stableSamples.size)
            assertEquals(1f,stability.accept(List(count) { sample },1050L))
        }
    }
    @Test fun everySupportedCubeReturnsToSolvedAfterMoveAndInverse() {
        for (size in 2..7) {
            for (face in Face.entries) {
                val moved = VirtualCube.solved(size).apply(Move(face, 1))
                assertFalse("$size x $size $face should move", moved.solved)
                assertTrue("$size x $size $face inverse should restore", moved.apply(Move(face, 3)).solved)
            }
        }
    }

    @Test fun fourQuarterTurnsAreIdentityForEverySupportedSize() {
        for (size in 2..7) {
            for (face in Face.entries) {
                var cube = VirtualCube.solved(size)
                repeat(4) { cube = cube.apply(Move(face, 1)) }
                assertEquals(VirtualCube.solved(size).stickers, cube.stickers)
            }
        }
    }

    @Test fun scrambleAvoidsRepeatedFacesAndCanBeUndone() {
        for (size in 2..7) {
            val moves = virtualScramble(size, 30)
            assertTrue(moves.zipWithNext().all { (a, b) -> a.face != b.face })
            var cube = moves.fold(VirtualCube.solved(size)) { state, move -> state.apply(move) }
            assertFalse(cube.solved)
            moves.asReversed().forEach { cube = cube.apply(it.inverse(), record = false) }
            assertTrue(cube.solved)
        }
    }

    @Test fun encodedCubeRestoresItsStickersAndUndoHistory() {
        val cube = virtualScramble(4, 12).fold(VirtualCube.solved(4)) { state, move -> state.apply(move) }
        assertEquals(cube, VirtualCube.decode(cube.encode()))
    }

    @Test fun innerLayersAndWideTurnsRoundTripOnLargeCubes() {
        for (size in 4..7) {
            for (face in Face.entries) {
                val inner = VirtualMove(face, depth = 1)
                val wide = VirtualMove(face, width = 2, turns = 3)
                val start = VirtualCube.solved(size)
                assertEquals(start.stickers, start.apply(inner).apply(inner.inverse()).stickers)
                assertEquals(start.stickers, start.apply(wide).apply(wide.inverse()).stickers)
            }
        }
    }

    @Test fun encodedCubePreservesLayerAwareMoveHistory() {
        val cube = VirtualCube.solved(7)
            .apply(VirtualMove(Face.R, depth = 2, turns = 3))
            .apply(VirtualMove(Face.U, width = 3, turns = 2))
        assertEquals(cube, VirtualCube.decode(cube.encode()))
    }

    @Test fun smartHintPlanSolvesCurrentThreeByThreeState() {
        val scrambled=virtualScramble(3,12).fold(VirtualCube.solved(3)) { state,move -> state.apply(move) }
        val plan=smartHintPlan(scrambled)
        assertTrue(plan.isNotEmpty())
        assertTrue(plan.fold(scrambled) { state,move -> state.apply(move,record=false) }.solved)
    }

    @Test fun pocketHintsSolveStickersWithoutRecordedHistory() {
        val stickers=VirtualCube.solved(2).apply(Move.parse("R U F2 L'").first())
        val scrambled=Move.parse("U F2 L'").fold(stickers) { cube,move -> cube.apply(move) }.copy(history=emptyList())
        val plan=smartHintPlan(scrambled)
        assertTrue(plan.isNotEmpty())
        assertTrue(plan.fold(scrambled) { cube,move -> cube.apply(move,record=false) }.solved)
    }

    @Test fun smartHintPlanFallsBackToExactHistoryForLargeCubes() {
        val scrambled=virtualScramble(5,10).fold(VirtualCube.solved(5)) { state,move -> state.apply(move) }
        val plan=smartHintPlan(scrambled)
        assertTrue(plan.fold(scrambled) { state,move -> state.apply(move,record=false) }.solved)
    }

    @Test fun smartHintPlanRemovesRedundantLargeCubeTurns() {
        val start=VirtualCube.solved(7)
        val moved=start.apply(VirtualMove(Face.R)).apply(VirtualMove(Face.R,turns=3)).apply(VirtualMove(Face.F))
        val plan=smartHintPlan(moved)
        assertEquals(1,plan.size)
        assertTrue(plan.fold(moved) { state,move -> state.apply(move,record=false) }.solved)
    }
}
